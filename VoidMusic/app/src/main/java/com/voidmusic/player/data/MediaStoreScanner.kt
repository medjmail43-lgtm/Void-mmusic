package com.voidmusic.player.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.voidmusic.player.domain.model.AudioFileMetadata
import com.voidmusic.player.domain.model.Song
import com.voidmusic.player.domain.model.SongLyrics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile

class MediaStoreScanner(
    private val context: Context,
    private val contentResolver: ContentResolver
) {

    suspend fun scanSongs(minDurationSec: Int = 5): List<Song> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()
        val minDurationMs = minDurationSec.coerceAtLeast(0) * 1000L

        val genreMap = buildGenreMap()

        val collection: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.YEAR)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.MIME_TYPE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.GENRE)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
                add(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Audio.Media.DATA)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
        val selectionArgs = arrayOf(minDurationMs.toString())
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        val albumArtBaseUri = Uri.parse("content://media/external/audio/albumart")

        contentResolver.query(
            collection,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val yearCol = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
            val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
            } else -1

            val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            } else -1

            val bucketCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
            } else -1

            @Suppress("DEPRECATION")
            val dataCol = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            } else -1

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Untitled"
                val rawArtist = cursor.getString(artistCol)
                val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") {
                    "Unknown Artist"
                } else {
                    rawArtist
                }
                val rawAlbum = cursor.getString(albumCol)
                val album = if (rawAlbum.isNullOrBlank() || rawAlbum == "<unknown>") {
                    "Unknown Album"
                } else {
                    rawAlbum
                }
                val albumId = cursor.getLong(albumIdCol)
                val durationMs = cursor.getLong(durationCol)
                val dateAddedSec = cursor.getLong(dateCol)
                val trackNumber = cursor.getInt(trackCol)
                val year = if (yearCol >= 0) cursor.getInt(yearCol) else 0
                val sizeBytes = cursor.getLong(sizeCol)
                val mimeType = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "audio/*" else "audio/*"

                val inlineGenre = if (genreCol >= 0) cursor.getString(genreCol) else null
                val genre = inlineGenre?.takeIf { it.isNotBlank() && it != "<unknown>" }
                    ?: genreMap[id]
                    ?: inferGenreFromHints(title, artist, album)

                val (folderName, folderPath) = resolveFolderInfo(
                    relativePath = if (relPathCol >= 0) cursor.getString(relPathCol) else null,
                    bucketName = if (bucketCol >= 0) cursor.getString(bucketCol) else null,
                    legacyDataPath = if (dataCol >= 0) cursor.getString(dataCol) else null
                )

                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    id
                )
                val artworkUri = ContentUris.withAppendedId(albumArtBaseUri, albumId)

                songs.add(
                    Song(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        albumId = albumId,
                        durationMs = durationMs,
                        uri = contentUri,
                        artworkUri = artworkUri,
                        folderName = folderName,
                        folderPath = folderPath,
                        genre = genre,
                        dateAddedSec = dateAddedSec,
                        trackNumber = trackNumber,
                        year = year,
                        sizeBytes = sizeBytes,
                        mimeType = mimeType
                    )
                )
            }
        }

        songs
    }

    private fun buildGenreMap(): Map<Long, String> {
        val result = mutableMapOf<Long, String>()
        try {
            val genresUri = MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI
            val genreProjection = arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME)
            contentResolver.query(genresUri, genreProjection, null, null, null)?.use { gCursor ->
                val idCol = gCursor.getColumnIndex(MediaStore.Audio.Genres._ID)
                val nameCol = gCursor.getColumnIndex(MediaStore.Audio.Genres.NAME)
                if (idCol < 0 || nameCol < 0) return@use

                while (gCursor.moveToNext()) {
                    val genreId = gCursor.getLong(idCol)
                    val genreName = gCursor.getString(nameCol)?.trim().orEmpty()
                    if (genreName.isBlank() || genreName == "<unknown>") continue

                    val membersUri = MediaStore.Audio.Genres.Members.getContentUri("external", genreId)
                    contentResolver.query(
                        membersUri,
                        arrayOf(MediaStore.Audio.Genres.Members.AUDIO_ID),
                        null,
                        null,
                        null
                    )?.use { mCursor ->
                        val audioIdCol = mCursor.getColumnIndex(MediaStore.Audio.Genres.Members.AUDIO_ID)
                        if (audioIdCol >= 0) {
                            while (mCursor.moveToNext()) {
                                val audioId = mCursor.getLong(audioIdCol)
                                result.putIfAbsent(audioId, genreName)
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Some OEM devices restrict Genres provider; fallback handled gracefully
        }
        return result
    }

    private fun inferGenreFromHints(title: String, artist: String, album: String): String {
        val text = "$title $artist $album".lowercase()
        return when {
            text.contains("phonk") || text.contains("drift") || text.contains("cowbell") -> "Phonk"
            text.contains("memphis") -> "Memphis Rap"
            else -> "Unknown Genre"
        }
    }

    suspend fun extractAudioMetadata(song: Song): AudioFileMetadata = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        var bitrateKbps = 0
        var sampleRateHz = 0
        var channels = 2
        var year = song.year
        var genre = song.genre
        var filePath = song.folderPath
        var lyrics: SongLyrics? = null

        try {
            retriever.setDataSource(context, song.uri)
            bitrateKbps = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0) / 1000
            sampleRateHz = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull() ?: 0
            } else 0
            val extractedGenre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
            if (!extractedGenre.isNullOrBlank()) genre = extractedGenre
            val extractedYear = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)?.toIntOrNull()
            if (extractedYear != null && extractedYear > 0) year = extractedYear
        } catch (_: Exception) {
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }

        // Resolve real filesystem path when available to read sidecar .lrc or embedded ID3 USLT lyrics
        val realPath = queryRealFilePath(song.id)
        if (!realPath.isNullOrBlank()) {
            filePath = realPath
            lyrics = findSidecarLrc(realPath) ?: extractId3UnsyncedLyrics(realPath)
        }

        val formatLabel = resolveFormatLabel(song.mimeType, filePath)
        AudioFileMetadata(
            songId = song.id,
            formatLabel = formatLabel,
            mimeType = song.mimeType,
            bitrateKbps = bitrateKbps,
            sampleRateHz = sampleRateHz,
            channels = channels,
            fileSizeBytes = song.sizeBytes,
            filePath = filePath,
            year = year,
            genre = genre,
            lyrics = lyrics
        )
    }

    suspend fun loadLyricsForSong(song: Song): SongLyrics? = withContext(Dispatchers.IO) {
        val realPath = queryRealFilePath(song.id) ?: return@withContext null
        findSidecarLrc(realPath) ?: extractId3UnsyncedLyrics(realPath)
    }

    @Suppress("DEPRECATION")
    private fun queryRealFilePath(songId: Long): String? {
        return try {
            val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, songId)
            contentResolver.query(uri, arrayOf(MediaStore.Audio.Media.DATA), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(MediaStore.Audio.Media.DATA)
                    if (idx >= 0) c.getString(idx) else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun findSidecarLrc(audioPath: String): SongLyrics? {
        return try {
            val audioFile = File(audioPath)
            val baseName = audioFile.nameWithoutExtension
            val lrcFile = File(audioFile.parentFile, "$baseName.lrc")
            if (lrcFile.exists() && lrcFile.canRead()) {
                LyricsParser.parse(lrcFile.readText(), "LRC Sidecar")
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun extractId3UnsyncedLyrics(audioPath: String): SongLyrics? {
        return try {
            val file = File(audioPath)
            if (!file.exists() || !file.canRead() || !audioPath.endsWith(".mp3", ignoreCase = true)) {
                return null
            }
            RandomAccessFile(file, "r").use { raf ->
                if (raf.length() < 10) return null
                val header = ByteArray(10)
                raf.readFully(header)
                if (String(header, 0, 3) != "ID3") return null

                val majorVersion = header[3].toInt() and 0xFF
                val tagSize = ((header[6].toInt() and 0x7F) shl 21) or
                    ((header[7].toInt() and 0x7F) shl 14) or
                    ((header[8].toInt() and 0x7F) shl 7) or
                    (header[9].toInt() and 0x7F)
                val limit = minOf(tagSize.toLong(), 512 * 1024L).toInt()
                val tagBytes = ByteArray(limit)
                raf.readFully(tagBytes)

                var offset = 0
                while (offset + 10 < tagBytes.size) {
                    val frameId = String(tagBytes, offset, 4, Charsets.ISO_8859_1)
                    if (frameId[0] == '\u0000') break
                    val frameSize = if (majorVersion >= 4) {
                        ((tagBytes[offset + 4].toInt() and 0x7F) shl 21) or
                            ((tagBytes[offset + 5].toInt() and 0x7F) shl 14) or
                            ((tagBytes[offset + 6].toInt() and 0x7F) shl 7) or
                            (tagBytes[offset + 7].toInt() and 0x7F)
                    } else {
                        ((tagBytes[offset + 4].toInt() and 0xFF) shl 24) or
                            ((tagBytes[offset + 5].toInt() and 0xFF) shl 16) or
                            ((tagBytes[offset + 6].toInt() and 0xFF) shl 8) or
                            (tagBytes[offset + 7].toInt() and 0xFF)
                    }
                    offset += 10
                    if (frameSize <= 0 || offset + frameSize > tagBytes.size) break
                    if (frameId == "USLT" && frameSize > 4) {
                        val encoding = tagBytes[offset].toInt() and 0xFF
                        val charset = when (encoding) {
                            1, 2 -> Charsets.UTF_16
                            3 -> Charsets.UTF_8
                            else -> Charsets.ISO_8859_1
                        }
                        // Skip encoding(1) + language(3) + content descriptor
                        val payload = String(tagBytes, offset + 4, frameSize - 4, charset)
                        val lyricsText = payload.substringAfter('\u0000', payload).trim()
                        return LyricsParser.parse(lyricsText, "Embedded ID3")
                    }
                    offset += frameSize
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveFormatLabel(mimeType: String, filePath: String): String {
        val ext = filePath.substringAfterLast('.', "").uppercase()
        return when {
            ext in setOf("MP3", "FLAC", "WAV", "AAC", "OGG", "M4A", "OPUS", "WMA", "ALAC") -> ext
            mimeType.contains("flac", true) -> "FLAC"
            mimeType.contains("mpeg", true) -> "MP3"
            mimeType.contains("mp4", true) || mimeType.contains("aac", true) -> "M4A / AAC"
            mimeType.contains("ogg", true) -> "OGG"
            mimeType.contains("wav", true) -> "WAV"
            mimeType.contains("opus", true) -> "OPUS"
            else -> mimeType.substringAfter('/').uppercase().ifBlank { "AUDIO" }
        }
    }

    private fun resolveFolderInfo(
        relativePath: String?,
        bucketName: String?,
        legacyDataPath: String?
    ): Pair<String, String> {
        if (!relativePath.isNullOrBlank()) {
            val trimmed = relativePath.trimEnd('/')
            val name = bucketName?.takeIf { it.isNotBlank() }
                ?: trimmed.substringAfterLast('/').ifBlank { "Internal Storage" }
            return name to (trimmed.ifBlank { "/" })
        }
        if (!legacyDataPath.isNullOrBlank()) {
            val parent = File(legacyDataPath).parentFile
            val path = parent?.absolutePath ?: "/"
            val name = parent?.name?.ifBlank { "Internal Storage" } ?: "Internal Storage"
            return name to path
        }
        return "Music" to "Music/"
    }
}
