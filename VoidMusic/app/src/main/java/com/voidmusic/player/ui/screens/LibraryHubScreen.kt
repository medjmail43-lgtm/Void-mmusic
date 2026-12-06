package com.voidmusic.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.voidmusic.player.domain.model.Album
import com.voidmusic.player.domain.model.Artist
import com.voidmusic.player.domain.model.Genre
import com.voidmusic.player.domain.model.LibraryTab
import com.voidmusic.player.domain.model.MusicFolder
import com.voidmusic.player.domain.model.Playlist
import com.voidmusic.player.domain.model.Song
import com.voidmusic.player.domain.model.SortDirection
import com.voidmusic.player.domain.model.SortOption
import com.voidmusic.player.ui.components.AlphabetFastScroller
import com.voidmusic.player.ui.components.EmptyLibraryState
import com.voidmusic.player.ui.components.SongListItem

@Composable
fun LibraryHubScreen(
    activeTab: LibraryTab,
    searchQuery: String,
    sortOption: SortOption,
    sortDirection: SortDirection,
    isScanning: Boolean,
    songs: List<Song>,
    albums: List<Album>,
    artists: List<Artist>,
    folders: List<MusicFolder>,
    playlists: List<Playlist>,
    genres: List<Genre>,
    currentSongId: Long?,
    isPlaying: Boolean,
    isSelectionMode: Boolean,
    selectedSongIds: Set<Long>,
    onSelectTab: (LibraryTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onSortChange: (SortOption) -> Unit,
    onRescan: () -> Unit,
    onPlaySongs: (List<Song>, Int, Boolean) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    onEnterSelection: (Long) -> Unit,
    onToggleSelectSong: (Long) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onBatchAddToPlaylist: () -> Unit,
    onBatchAddToQueue: () -> Unit,
    onBatchDelete: () -> Unit,
    onAlbumClick: (Long) -> Unit,
    onArtistClick: (String) -> Unit,
    onFolderClick: (String) -> Unit,
    onGenreClick: (String) -> Unit,
    onPlaylistClick: (Long) -> Unit,
    onCreatePlaylist: () -> Unit,
    onRenamePlaylist: (Playlist) -> Unit,
    onDeletePlaylist: (Playlist) -> Unit,
    onOpenRecentlyPlayed: () -> Unit,
    onOpenMostPlayed: () -> Unit,
    onOpenFavorites: () -> Unit,
    contentBottomPadding: PaddingValues
) {
    var showSortMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        if (isSelectionMode) {
            SelectionActionToolbar(
                selectedCount = selectedSongIds.size,
                onSelectAll = onSelectAll,
                onAddToPlaylist = onBatchAddToPlaylist,
                onAddToQueue = onBatchAddToQueue,
                onDelete = onBatchDelete,
                onClose = onClearSelection
            )
        } else {
            // Header + Sort + Rescan
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Library",
                    style = MaterialTheme.typography.headlineMedium
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (activeTab == LibraryTab.SONGS) {
                        Box {
                            IconButton(onClick = { showSortMenu = true }) {
                                Icon(Icons.Rounded.Sort, contentDescription = "Sort tracks")
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                SortOption.entries.forEach { option ->
                                    val selected = sortOption == option
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = option.label,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                                if (selected) {
                                                    Icon(
                                                        imageVector = if (sortDirection == SortDirection.ASC) {
                                                            Icons.Rounded.ArrowUpward
                                                        } else {
                                                            Icons.Rounded.ArrowDownward
                                                        },
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            onSortChange(option)
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    IconButton(onClick = onRescan, enabled = !isScanning) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Rescan library")
                    }
                }
            }
        }

        if (isScanning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        // Instant Search Field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search songs, albums, artists, genres...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 6 Functional Library Tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(LibraryTab.entries) { tab ->
                val selected = activeTab == tab
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.clickable { onSelectTab(tab) }
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.weight(1f)) {
            when (activeTab) {
                LibraryTab.SONGS -> SongsTabBody(
                    songs = songs,
                    currentSongId = currentSongId,
                    isPlaying = isPlaying,
                    isSelectionMode = isSelectionMode,
                    selectedSongIds = selectedSongIds,
                    sortOption = sortOption,
                    onPlaySongs = onPlaySongs,
                    onSongMoreClick = onSongMoreClick,
                    onEnterSelection = onEnterSelection,
                    onToggleSelectSong = onToggleSelectSong,
                    onRescan = onRescan,
                    contentBottomPadding = contentBottomPadding
                )
                LibraryTab.ALBUMS -> AlbumsGridContent(
                    albums = albums,
                    onAlbumClick = onAlbumClick,
                    contentBottomPadding = contentBottomPadding
                )
                LibraryTab.ARTISTS -> ArtistsListContent(
                    artists = artists,
                    onArtistClick = onArtistClick,
                    contentBottomPadding = contentBottomPadding
                )
                LibraryTab.FOLDERS -> FoldersListContent(
                    folders = folders,
                    onFolderClick = onFolderClick,
                    contentBottomPadding = contentBottomPadding
                )
                LibraryTab.PLAYLISTS -> PlaylistsContent(
                    playlists = playlists,
                    onPlaylistClick = onPlaylistClick,
                    onCreatePlaylist = onCreatePlaylist,
                    onRenamePlaylist = onRenamePlaylist,
                    onDeletePlaylist = onDeletePlaylist,
                    onOpenRecentlyPlayed = onOpenRecentlyPlayed,
                    onOpenMostPlayed = onOpenMostPlayed,
                    onOpenFavorites = onOpenFavorites,
                    contentBottomPadding = contentBottomPadding
                )
                LibraryTab.GENRES -> GenresListContent(
                    genres = genres,
                    onGenreClick = onGenreClick,
                    contentBottomPadding = contentBottomPadding
                )
            }
        }
    }
}

@Composable
private fun SelectionActionToolbar(
    selectedCount: Int,
    onSelectAll: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onAddToQueue: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Exit selection")
            }
            Text(
                text = "$selectedCount selected",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onSelectAll) {
                Icon(Icons.Rounded.SelectAll, contentDescription = "Select all")
            }
            IconButton(onClick = onAddToPlaylist) {
                Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = "Add selected to playlist")
            }
            IconButton(onClick = onAddToQueue) {
                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Queue selected")
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete selected",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun SongsTabBody(
    songs: List<Song>,
    currentSongId: Long?,
    isPlaying: Boolean,
    isSelectionMode: Boolean,
    selectedSongIds: Set<Long>,
    sortOption: SortOption,
    onPlaySongs: (List<Song>, Int, Boolean) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    onEnterSelection: (Long) -> Unit,
    onToggleSelectSong: (Long) -> Unit,
    onRescan: () -> Unit,
    contentBottomPadding: PaddingValues
) {
    if (songs.isEmpty()) {
        EmptyLibraryState(
            title = "No Tracks Found",
            subtitle = "Try clearing your search or rescanning device audio folders.",
            actionLabel = "Rescan",
            onAction = onRescan
        )
        return
    }

    val listState = rememberLazyListState()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 4.dp,
                bottom = contentBottomPadding.calculateBottomPadding() + 20.dp,
                end = if (sortOption == SortOption.TITLE) 26.dp else 0.dp
            )
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onPlaySongs(songs, 0, false) }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Play All (${songs.size})", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onPlaySongs(songs, 0, true) }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Shuffle", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            itemsIndexed(songs, key = { _, s -> s.id }) { index, song ->
                SongListItem(
                    song = song,
                    isCurrent = song.id == currentSongId,
                    isPlaying = isPlaying,
                    isSelectionMode = isSelectionMode,
                    isSelected = song.id in selectedSongIds,
                    onClick = {
                        if (isSelectionMode) {
                            onToggleSelectSong(song.id)
                        } else {
                            onPlaySongs(songs, index, false)
                        }
                    },
                    onLongClick = {
                        if (!isSelectionMode) {
                            onEnterSelection(song.id)
                        } else {
                            onToggleSelectSong(song.id)
                        }
                    },
                    onMoreClick = { onSongMoreClick(song) }
                )
            }
        }

        if (sortOption == SortOption.TITLE) {
            AlphabetFastScroller(
                songs = songs,
                listState = listState,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp, bottom = contentBottomPadding.calculateBottomPadding())
            )
        }
    }
}
