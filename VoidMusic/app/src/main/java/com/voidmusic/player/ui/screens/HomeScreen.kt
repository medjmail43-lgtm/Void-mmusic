package com.voidmusic.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.voidmusic.player.domain.model.Playlist
import com.voidmusic.player.domain.model.Song
import com.voidmusic.player.domain.model.SongWithPlayStats
import com.voidmusic.player.ui.components.ArtworkImage
import com.voidmusic.player.ui.components.EmptyLibraryState
import com.voidmusic.player.ui.theme.ElectricViolet
import com.voidmusic.player.ui.theme.PhonkCrimson
import java.util.Calendar

@Composable
fun HomeScreen(
    allSongs: List<Song>,
    recentlyPlayed: List<SongWithPlayStats>,
    mostPlayed: List<SongWithPlayStats>,
    recentlyAdded: List<Song>,
    favoriteSongs: List<Song>,
    playlists: List<Playlist>,
    currentSong: Song?,
    isPlaying: Boolean,
    isScanning: Boolean,
    accentColor: Color,
    onPlaySongs: (List<Song>, Int, Boolean) -> Unit,
    onTogglePlayPause: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenRecentlyPlayed: () -> Unit,
    onOpenMostPlayed: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onRescanLibrary: () -> Unit,
    contentBottomPadding: PaddingValues
) {
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..21 -> "Good Evening"
            else -> "Late Night Drift"
        }
    }

    val phonkTracks = remember(allSongs) {
        allSongs.filter { it.isPhonkVibe }
    }
    val featuredSongs = remember(phonkTracks, recentlyAdded, allSongs) {
        when {
            phonkTracks.isNotEmpty() -> phonkTracks
            recentlyAdded.isNotEmpty() -> recentlyAdded
            else -> allSongs
        }
    }
    val isPhonkFeatured = phonkTracks.isNotEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = contentBottomPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Header: Personalized greeting & Rescan
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "VOID MUSIC",
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "${allSongs.size} offline tracks indexed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onRescanLibrary,
                    enabled = !isScanning
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Rescan library",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Quick access to currently playing track
        if (currentSong != null) {
            item {
                ActiveTrackBanner(
                    song = currentSong,
                    isPlaying = isPlaying,
                    accentColor = accentColor,
                    onClick = onOpenNowPlaying,
                    onTogglePlayPause = onTogglePlayPause
                )
            }
        }

        if (allSongs.isEmpty() && !isScanning) {
            item {
                EmptyLibraryState(
                    title = "Your Void is Silent",
                    subtitle = "No local audio files found yet. Add MP3, FLAC, WAV, AAC, or OGG files to your device and rescan.",
                    actionLabel = "Scan Device Audio",
                    onAction = onRescanLibrary
                )
            }
        } else if (featuredSongs.isNotEmpty()) {
            // Large Featured Music Section
            item {
                FeaturedSpotlightCard(
                    title = if (isPhonkFeatured) "PHONK & DRIFT FREQUENCY" else "VOID SPOTLIGHT MIX",
                    subtitle = if (isPhonkFeatured) {
                        "${featuredSongs.size} heavy bass & Memphis-inspired tracks ready"
                    } else {
                        "${featuredSongs.size} curated tracks from your local vault"
                    },
                    leadSong = featuredSongs.first(),
                    isPhonk = isPhonkFeatured,
                    accentColor = accentColor,
                    onPlayAll = { onPlaySongs(featuredSongs, 0, false) },
                    onShuffleAll = { onPlaySongs(featuredSongs, 0, true) }
                )
            }
        }

        // Recently Played
        if (recentlyPlayed.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Recently Played",
                    actionLabel = "See all",
                    onAction = onOpenRecentlyPlayed
                )
                Spacer(modifier = Modifier.height(10.dp))
                val songsList = recentlyPlayed.map { it.song }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(songsList, key = { _, s -> "recent_${s.id}" }) { index, song ->
                        HorizontalSongCard(
                            song = song,
                            accentColor = accentColor,
                            onClick = { onPlaySongs(songsList, index, false) }
                        )
                    }
                }
            }
        }

        // Most Played
        if (mostPlayed.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Most Played",
                    actionLabel = "See all",
                    onAction = onOpenMostPlayed
                )
                Spacer(modifier = Modifier.height(10.dp))
                val songsList = mostPlayed.map { it.song }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(mostPlayed, key = { _, item -> "most_${item.song.id}" }) { index, item ->
                        HorizontalSongCard(
                            song = item.song,
                            badge = "${item.playCount}x",
                            accentColor = accentColor,
                            onClick = { onPlaySongs(songsList, index, false) }
                        )
                    }
                }
            }
        }

        // Recently Added
        if (recentlyAdded.isNotEmpty()) {
            item {
                SectionHeader(title = "Recently Added")
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(recentlyAdded, key = { _, s -> "added_${s.id}" }) { index, song ->
                        HorizontalSongCard(
                            song = song,
                            accentColor = accentColor,
                            onClick = { onPlaySongs(recentlyAdded, index, false) }
                        )
                    }
                }
            }
        }

        // Favorite Tracks
        if (favoriteSongs.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Favorite Tracks",
                    actionLabel = "Open",
                    onAction = onOpenFavorites
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(favoriteSongs, key = { _, s -> "fav_${s.id}" }) { index, song ->
                        HorizontalSongCard(
                            song = song,
                            accentColor = PhonkCrimson,
                            onClick = { onPlaySongs(favoriteSongs, index, false) }
                        )
                    }
                }
            }
        }

        // Custom Playlists
        if (playlists.isNotEmpty()) {
            item {
                SectionHeader(title = "Custom Playlists")
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(playlists, key = { it.id }) { playlist ->
                        HorizontalPlaylistCard(
                            playlist = playlist,
                            accentColor = accentColor,
                            onClick = { onOpenPlaylist(playlist.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveTrackBanner(
    song: Song,
    isPlaying: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    onTogglePlayPause: () -> Unit
) {
    val edge = if (song.isPhonkVibe) PhonkCrimson else accentColor
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, edge.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtworkImage(
                artworkUri = song.artworkUri,
                contentDescription = song.album,
                shape = RoundedCornerShape(12.dp),
                accentColor = edge,
                modifier = Modifier.size(54.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = edge,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isPlaying) "NOW PLAYING" else "RESUME TRACK",
                        style = MaterialTheme.typography.labelSmall,
                        color = edge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(edge)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
private fun FeaturedSpotlightCard(
    title: String,
    subtitle: String,
    leadSong: Song,
    isPhonk: Boolean,
    accentColor: Color,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit
) {
    val primaryGlow = if (isPhonk) PhonkCrimson else accentColor
    val secondaryGlow = if (isPhonk) ElectricViolet else accentColor.copy(alpha = 0.6f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.28f),
                        secondaryGlow.copy(alpha = 0.16f),
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .border(
                width = 1.dp,
                color = primaryGlow.copy(alpha = 0.4f),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ArtworkImage(
                    artworkUri = leadSong.artworkUri,
                    contentDescription = title,
                    shape = RoundedCornerShape(16.dp),
                    iconSize = 36.dp,
                    accentColor = primaryGlow,
                    modifier = Modifier.size(84.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = primaryGlow,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isPhonk) "PHONK ENGINE" else "FEATURED MIX",
                            style = MaterialTheme.typography.labelSmall,
                            color = primaryGlow
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onPlayAll,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primaryGlow)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Play Mix", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onShuffleAll,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Shuffle")
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun HorizontalSongCard(
    song: Song,
    badge: String? = null,
    accentColor: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(142.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box {
            ArtworkImage(
                artworkUri = song.artworkUri,
                contentDescription = song.album,
                shape = RoundedCornerShape(16.dp),
                iconSize = 36.dp,
                accentColor = accentColor,
                modifier = Modifier.size(134.dp)
            )
            if (badge != null) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = song.title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = song.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HorizontalPlaylistCard(
    playlist: Playlist,
    accentColor: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(142.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(134.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.25f),
                            MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            val cover = playlist.songs.firstOrNull()?.artworkUri
            if (cover != null) {
                ArtworkImage(
                    artworkUri = cover,
                    contentDescription = playlist.name,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.PlaylistPlay,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(46.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = playlist.name,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${playlist.songs.size} tracks",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
