package com.voidmusic.player.ui.viewmodel

import android.content.IntentSender
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.voidmusic.player.data.DeleteSongsResult
import com.voidmusic.player.data.MusicRepository
import com.voidmusic.player.domain.model.Album
import com.voidmusic.player.domain.model.Artist
import com.voidmusic.player.domain.model.AudioFileMetadata
import com.voidmusic.player.domain.model.Genre
import com.voidmusic.player.domain.model.LibraryTab
import com.voidmusic.player.domain.model.MusicFolder
import com.voidmusic.player.domain.model.Song
import com.voidmusic.player.domain.model.SortDirection
import com.voidmusic.player.domain.model.SortOption
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DeleteEvent {
    data class LaunchIntentSender(
        val intentSender: IntentSender,
        val pendingSongIds: List<Long>
    ) : DeleteEvent
    data class ShowMessage(val message: String) : DeleteEvent
}

class LibraryViewModel(
    private val repository: MusicRepository
) : ViewModel() {

    private val _activeTab = MutableStateFlow(LibraryTab.SONGS)
    val activeTab: StateFlow<LibraryTab> = _activeTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.TITLE)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _sortDirection = MutableStateFlow(SortDirection.ASC)
    val sortDirection: StateFlow<SortDirection> = _sortDirection.asStateFlow()

    private val _selectedSongIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedSongIds: StateFlow<Set<Long>> = _selectedSongIds.asStateFlow()

    private val _isSelectionMode = MutableStateFlow(false)
    val isSelectionMode: StateFlow<Boolean> = _isSelectionMode.asStateFlow()

    private val _inspectedMetadata = MutableStateFlow<AudioFileMetadata?>(null)
    val inspectedMetadata: StateFlow<AudioFileMetadata?> = _inspectedMetadata.asStateFlow()

    private val _deleteEvents = MutableSharedFlow<DeleteEvent>()
    val deleteEvents: SharedFlow<DeleteEvent> = _deleteEvents.asSharedFlow()

    val isScanning: StateFlow<Boolean> = repository.isScanning

    val allSongs: StateFlow<List<Song>> = repository.songs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyAdded: StateFlow<List<Song>> = repository.recentlyAdded
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredSongs: StateFlow<List<Song>> = combine(
        repository.songs,
        _searchQuery,
        _sortOption,
        _sortDirection
    ) { songs, query, sort, dir ->
        val q = query.trim().lowercase()
        val matching = if (q.isEmpty()) {
            songs
        } else {
            songs.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q) ||
                    it.genre.lowercase().contains(q) ||
                    it.folderName.lowercase().contains(q)
            }
        }

        val comparator: Comparator<Song> = when (sort) {
            SortOption.TITLE -> compareBy { it.title.lowercase() }
            SortOption.ARTIST -> compareBy<Song> { it.artist.lowercase() }.thenBy { it.title.lowercase() }
            SortOption.DURATION -> compareBy { it.durationMs }
            SortOption.DATE_ADDED -> compareBy { it.dateAddedSec }
            SortOption.FILE_SIZE -> compareBy { it.sizeBytes }
        }
        val sorted = matching.sortedWith(comparator)
        if (dir == SortDirection.DESC) sorted.reversed() else sorted
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<Album>> = combine(repository.albums, _searchQuery) { list, query ->
        val q = query.trim().lowercase()
        if (q.isEmpty()) list else list.filter {
            it.name.lowercase().contains(q) || it.artist.lowercase().contains(q)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<Artist>> = combine(repository.artists, _searchQuery) { list, query ->
        val q = query.trim().lowercase()
        if (q.isEmpty()) list else list.filter { it.name.lowercase().contains(q) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<MusicFolder>> = combine(repository.folders, _searchQuery) { list, query ->
        val q = query.trim().lowercase()
        if (q.isEmpty()) list else list.filter {
            it.name.lowercase().contains(q) || it.path.lowercase().contains(q)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val genres: StateFlow<List<Genre>> = combine(repository.genres, _searchQuery) { list, query ->
        val q = query.trim().lowercase()
        if (q.isEmpty()) list else list.filter { it.name.lowercase().contains(q) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setActiveTab(tab: LibraryTab) {
        _activeTab.value = tab
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOption(option: SortOption) {
        if (_sortOption.value == option) {
            _sortDirection.value = if (_sortDirection.value == SortDirection.ASC) {
                SortDirection.DESC
            } else {
                SortDirection.ASC
            }
        } else {
            _sortOption.value = option
            _sortDirection.value = if (option == SortOption.DATE_ADDED || option == SortOption.FILE_SIZE) {
                SortDirection.DESC
            } else {
                SortDirection.ASC
            }
        }
    }

    fun enterSelectionMode(initialSongId: Long) {
        _isSelectionMode.value = true
        _selectedSongIds.value = setOf(initialSongId)
    }

    fun toggleSongSelection(songId: Long) {
        val current = _selectedSongIds.value.toMutableSet()
        if (!current.add(songId)) {
            current.remove(songId)
        }
        _selectedSongIds.value = current
        if (current.isEmpty()) {
            _isSelectionMode.value = false
        }
    }

    fun selectAllFiltered() {
        val allIds = filteredSongs.value.map { it.id }.toSet()
        if (allIds.isNotEmpty()) {
            _isSelectionMode.value = true
            _selectedSongIds.value = allIds
        }
    }

    fun clearSelection() {
        _selectedSongIds.value = emptySet()
        _isSelectionMode.value = false
    }

    fun getSelectedSongs(): List<Song> {
        val ids = _selectedSongIds.value
        return allSongs.value.filter { it.id in ids }
    }

    fun refreshLibrary() {
        viewModelScope.launch {
            repository.scanLibrary()
        }
    }

    fun inspectSongMetadata(song: Song) {
        viewModelScope.launch {
            _inspectedMetadata.value = repository.getSongMetadata(song)
        }
    }

    fun clearInspectedMetadata() {
        _inspectedMetadata.value = null
    }

    fun deleteSongs(songs: List<Song>) {
        if (songs.isEmpty()) return
        viewModelScope.launch {
            when (val result = repository.deleteSongsFromDevice(songs)) {
                is DeleteSongsResult.Deleted -> {
                    clearSelection()
                    _deleteEvents.emit(DeleteEvent.ShowMessage("Removed ${songs.size} track(s) from device"))
                }
                is DeleteSongsResult.RequiresConfirmation -> {
                    _deleteEvents.emit(
                        DeleteEvent.LaunchIntentSender(
                            intentSender = result.intentSender,
                            pendingSongIds = songs.map { it.id }
                        )
                    )
                }
                is DeleteSongsResult.Error -> {
                    _deleteEvents.emit(DeleteEvent.ShowMessage(result.message))
                }
            }
        }
    }

    fun onDeviceDeleteConfirmed(songIds: List<Long>) {
        viewModelScope.launch {
            repository.cleanupDeletedSongIds(songIds)
            clearSelection()
            _deleteEvents.emit(DeleteEvent.ShowMessage("Deleted ${songIds.size} track(s)"))
        }
    }
}
