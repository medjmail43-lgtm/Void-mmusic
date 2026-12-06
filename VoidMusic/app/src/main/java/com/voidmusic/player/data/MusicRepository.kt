package com.voidmusic.player.data

import android.app.PendingIntent
import android.content.ContentResolver
import android.content.IntentSender
import android.os.Build
import android.provider.MediaStore
import com.voidmusic.player.database.EqualizerConfigEntity
import com.voidmusic.player.database.PlaylistEntity
import com.voidmusic.player.database.PlaylistSongEntity
import com.voidmusic.player.database.VoidDao
import com.voidmusic.player.domain.model.Album
import com.voidmusic.player.domain.model.Artist
import com.voidmusic.player.domain.model.AudioFileMetadata
import com.voidmusic.player.domain.model.Genre
import com.voidmusic.player.domain.model.MusicFolder
import com.voidmusic.player.domain.model.Playlist
import com.voidmusic.player.domain.model.Song
import com.voidmusic.player.domain.model.SongLyrics
import com.voidmusic.player.domain.model.SongWithPlayStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface DeleteSongsResult {
    data object Deleted : DeleteSongsResult
    data class RequiresConfirmation(val intentSender: IntentSender) : DeleteSongsResult
    data class Error(val message: String) : DeleteSongsResult
}

class MusicRepository(
    private val scanner: MediaStoreScanner,
    private val dao: VoidDao,
    private val settingsDataStore: SettingsDataStore,
    private val contentResolver: ContentResolver
) {
    private val scanMutex = Mutex()

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    val settings: Flow<VoidSettings> = settingsDataStore.settingsFlow

    val albums: Flow<List<Album>> = songs.map { songList ->
        songList.groupBy { it.albumId }
            .values
            .map { albumSongs ->
                val sorted = albumSongs.sortedWith(
                    compareBy<Song> { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                        .thenBy { it.title.lowercase() }
                )
                val first = sorted.first()
                Album(
                    id = first.albumId,
                    name = first.album,
                    artist = first.artist,
                    artworkUri = first.artworkUri,
                    songCount = sorted.size,
                    songs = sorted
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    val artists: Flow<List<Artist>> = songs.map { songList ->
        songList.groupBy { it.artist }
            .entries
            .map { (artistName, artistSongs) ->
                val sorted = artistSongs.sortedBy { it.title.lowercase() }
                Artist(
                    name = artistName,
                    albumCount = sorted.map { it.albumId }.distinct().size,
                    songCount = sorted.size,
                    artworkUri = sorted.firstOrNull()?.artworkUri,
                    songs = sorted
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    val folders: Flow<List<MusicFolder>> = songs.map { songList ->
        songList.groupBy { it.folderPath }
            .entries
            .map { (path, folderSongs) ->
                val sorted = folderSongs.sortedBy { it.title.lowercase() }
                MusicFolder(
                    name = sorted.firstOrNull()?.folderName ?: path,
                    path = path,
                    songCount = sorted.size,
                    songs = sorted
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    val genres: Flow<List<Genre>> = songs.map { songList ->
        songList.groupBy { it.genre.ifBlank { "Unknown Genre" } }
            .entries
            .map { (genreName, genreSongs) ->
                val sorted = genreSongs.sortedBy { it.title.lowercase() }
                Genre(
                    name = genreName,
                    songCount = sorted.size,
                    artworkUri = sorted.firstOrNull()?.artworkUri,
                    songs = sorted
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    val favoriteSongIds: Flow<Set<Long>> =
        dao.observeFavoriteSongIds().map { it.toSet() }

    val favoriteSongs: Flow<List<Song>> =
        combine(songs, dao.observeFavoriteSongIds()) { allSongs, favIds ->
            val songMap = allSongs.associateBy { it.id }
            favIds.mapNotNull { songMap[it] }
        }

    val recentlyPlayed: Flow<List<SongWithPlayStats>> =
        combine(songs, dao.observeRecentlyPlayed()) { allSongs, statsList ->
            val songMap = allSongs.associateBy { it.id }
            statsList.mapNotNull { stat ->
                songMap[stat.songId]?.let { song ->
                    SongWithPlayStats(song, stat.playCount, stat.lastPlayedAt)
                }
            }
        }

    val mostPlayed: Flow<List<SongWithPlayStats>> =
        combine(songs, dao.observeMostPlayed()) { allSongs, statsList ->
            val songMap = allSongs.associateBy { it.id }
            statsList.mapNotNull { stat ->
                songMap[stat.songId]?.let { song ->
                    SongWithPlayStats(song, stat.playCount, stat.lastPlayedAt)
                }
            }
        }

    val recentlyAdded: Flow<List<Song>> = songs.map { list ->
        list.sortedByDescending { it.dateAddedSec }.take(30)
    }

    val playlists: Flow<List<Playlist>> =
        combine(
            songs,
            dao.observePlaylists(),
            dao.observeAllPlaylistSongs()
        ) { allSongs, playlistEntities, allEntries ->
            val songMap = allSongs.associateBy { it.id }
            val entriesByPlaylist = allEntries.groupBy { it.playlistId }
            playlistEntities.map { entity ->
                val playlistSongs = entriesByPlaylist[entity.id]
                    .orEmpty()
                    .sortedBy { it.position }
                    .mapNotNull { songMap[it.songId] }
                Playlist(
                    id = entity.id,
                    name = entity.name,
                    createdAt = entity.createdAt,
                    songs = playlistSongs
                )
            }
        }

    fun observePlaylist(playlistId: Long): Flow<Playlist?> =
        playlists.map { list -> list.firstOrNull { it.id == playlistId } }

    suspend fun scanLibrary() {
        scanMutex.withLock {
            _isScanning.value = true
            try {
                val currentSettings = settingsDataStore.getCurrentSettings()
                val scanned = scanner.scanSongs(minDurationSec = currentSettings.minDurationSec)
                _songs.value = scanned
            } finally {
                _isScanning.value = false
            }
        }
    }

    suspend fun getSongMetadata(song: Song): AudioFileMetadata =
        scanner.extractAudioMetadata(song)

    suspend fun loadLyrics(song: Song): SongLyrics? =
        scanner.loadLyricsForSong(song)

    suspend fun toggleFavorite(songId: Long): Boolean = dao.toggleFavorite(songId)

    suspend fun recordSongPlayed(songId: Long) = dao.recordSongPlayed(songId)

    suspend fun createPlaylist(name: String): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        return dao.insertPlaylist(PlaylistEntity(name = trimmed))
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            dao.renamePlaylist(playlistId, trimmed)
        }
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylist(playlistId)
    }

    suspend fun addSongToPlaylist(playlistId: Long, songId: Long) {
        val nextPosition = dao.getMaxPosition(playlistId) + 1
        dao.insertPlaylistSong(
            PlaylistSongEntity(
                playlistId = playlistId,
                songId = songId,
                position = nextPosition
            )
        )
    }

    suspend fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) {
        var nextPosition = dao.getMaxPosition(playlistId) + 1
        songIds.forEach { songId ->
            dao.insertPlaylistSong(
                PlaylistSongEntity(
                    playlistId = playlistId,
                    songId = songId,
                    position = nextPosition++
                )
            )
        }
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        dao.removeSongFromPlaylist(playlistId, songId)
    }

    suspend fun reorderPlaylistSongs(playlistId: Long, orderedSongIds: List<Long>) {
        dao.replacePlaylistOrder(playlistId, orderedSongIds)
    }

    suspend fun deleteSongsFromDevice(targetSongs: List<Song>): DeleteSongsResult = withContext(Dispatchers.IO) {
        if (targetSongs.isEmpty()) return@withContext DeleteSongsResult.Deleted
        try {
            val uris = targetSongs.map { it.uri }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val pendingIntent: PendingIntent = MediaStore.createDeleteRequest(contentResolver, uris)
                return@withContext DeleteSongsResult.RequiresConfirmation(pendingIntent.intentSender)
            } else {
                for (song in targetSongs) {
                    contentResolver.delete(song.uri, null, null)
                    dao.removeFavorite(song.id)
                    dao.deletePlayHistoryForSong(song.id)
                    dao.removeSongFromAllPlaylists(song.id)
                }
                scanLibrary()
                return@withContext DeleteSongsResult.Deleted
            }
        } catch (e: SecurityException) {
            DeleteSongsResult.Error(e.localizedMessage ?: "Permission required to delete audio files")
        } catch (e: Exception) {
            DeleteSongsResult.Error(e.localizedMessage ?: "Failed to delete audio files")
        }
    }

    suspend fun cleanupDeletedSongIds(songIds: List<Long>) {
        withContext(Dispatchers.IO) {
            songIds.forEach { id ->
                dao.removeFavorite(id)
                dao.deletePlayHistoryForSong(id)
                dao.removeSongFromAllPlaylists(id)
            }
        }
        scanLibrary()
    }

    suspend fun getSavedQueueSongs(): Triple<List<Song>, Int, Long> {
        val currentSettings = settingsDataStore.getCurrentSettings()
        if (currentSettings.lastQueueIdsCsv.isBlank()) {
            return Triple(emptyList(), 0, 0L)
        }
        val ids = currentSettings.lastQueueIdsCsv.split(",").mapNotNull { it.toLongOrNull() }
        val songMap = _songs.value.associateBy { it.id }
        val resolved = ids.mapNotNull { songMap[it] }
        return Triple(
            resolved,
            currentSettings.lastQueueIndex.coerceIn(0, (resolved.size - 1).coerceAtLeast(0)),
            currentSettings.lastPositionMs
        )
    }

    suspend fun saveQueueState(songIds: List<Long>, index: Int, positionMs: Long) {
        settingsDataStore.saveQueueState(songIds, index, positionMs)
    }

    val equalizerConfig: Flow<EqualizerConfigEntity> =
        dao.observeEqualizerConfig().map { it ?: EqualizerConfigEntity() }

    suspend fun getEqualizerConfig(): EqualizerConfigEntity =
        dao.getEqualizerConfig() ?: EqualizerConfigEntity()

    suspend fun saveEqualizerConfig(config: EqualizerConfigEntity) {
        dao.upsertEqualizerConfig(config)
    }
}
