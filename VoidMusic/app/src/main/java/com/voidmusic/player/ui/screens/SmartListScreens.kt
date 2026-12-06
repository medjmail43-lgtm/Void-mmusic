package com.voidmusic.player.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.voidmusic.player.domain.model.Song
import com.voidmusic.player.domain.model.SongWithPlayStats
import com.voidmusic.player.ui.components.EmptyLibraryState
import com.voidmusic.player.ui.components.SongListItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartTrackListScreen(
    title: String,
    emptyTitle: String,
    emptySubtitle: String,
    songs: List<Song>,
    currentSongId: Long?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlaySongs: (List<Song>, Int, Boolean) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    contentBottomPadding: PaddingValues
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        TopAppBar(
            title = { Text(title) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        if (songs.isEmpty()) {
            EmptyLibraryState(emptyTitle, emptySubtitle)
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = contentBottomPadding.calculateBottomPadding() + 20.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onPlaySongs(songs, 0, false) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play All (${songs.size})")
                    }
                    OutlinedButton(
                        onClick = { onPlaySongs(songs, 0, true) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Shuffle")
                    }
                }
            }

            itemsIndexed(songs, key = { _, s -> s.id }) { index, song ->
                SongListItem(
                    song = song,
                    isCurrent = song.id == currentSongId,
                    isPlaying = isPlaying,
                    onClick = { onPlaySongs(songs, index, false) },
                    onMoreClick = { onSongMoreClick(song) }
                )
            }
        }
    }
}

@Composable
fun RecentlyPlayedScreen(
    items: List<SongWithPlayStats>,
    currentSongId: Long?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlaySongs: (List<Song>, Int, Boolean) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    contentBottomPadding: PaddingValues
) {
    SmartTrackListScreen(
        title = "Recently Played",
        emptyTitle = "No Playback History Yet",
        emptySubtitle = "Tracks you play automatically populate your Recently Played playlist.",
        songs = items.map { it.song },
        currentSongId = currentSongId,
        isPlaying = isPlaying,
        onBack = onBack,
        onPlaySongs = onPlaySongs,
        onSongMoreClick = onSongMoreClick,
        contentBottomPadding = contentBottomPadding
    )
}

@Composable
fun MostPlayedScreen(
    items: List<SongWithPlayStats>,
    currentSongId: Long?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlaySongs: (List<Song>, Int, Boolean) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    contentBottomPadding: PaddingValues
) {
    SmartTrackListScreen(
        title = "Most Played",
        emptyTitle = "No Play Counts Yet",
        emptySubtitle = "Your top rotated tracks will rank here automatically.",
        songs = items.map { it.song },
        currentSongId = currentSongId,
        isPlaying = isPlaying,
        onBack = onBack,
        onPlaySongs = onPlaySongs,
        onSongMoreClick = onSongMoreClick,
        contentBottomPadding = contentBottomPadding
    )
}

@Composable
fun FavoritesScreen(
    songs: List<Song>,
    currentSongId: Long?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlaySongs: (List<Song>, Int, Boolean) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    contentBottomPadding: PaddingValues
) {
    SmartTrackListScreen(
        title = "Favorite Tracks",
        emptyTitle = "No Favorites Yet",
        emptySubtitle = "Tap the heart icon on any track to keep it in your Favorites vault.",
        songs = songs,
        currentSongId = currentSongId,
        isPlaying = isPlaying,
        onBack = onBack,
        onPlaySongs = onPlaySongs,
        onSongMoreClick = onSongMoreClick,
        contentBottomPadding = contentBottomPadding
    )
}
