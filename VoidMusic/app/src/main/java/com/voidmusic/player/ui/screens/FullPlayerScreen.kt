package com.voidmusic.player.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.voidmusic.player.domain.model.RepeatModeOption
import com.voidmusic.player.domain.model.SleepTimerOption
import com.voidmusic.player.domain.model.Song
import com.voidmusic.player.domain.model.SongLyrics
import com.voidmusic.player.ui.components.ArtworkImage
import com.voidmusic.player.ui.components.VinylDiscArtwork
import com.voidmusic.player.ui.components.WaveformVisualizer
import com.voidmusic.player.ui.theme.NeonPurple
import com.voidmusic.player.ui.theme.PhonkCrimson
import com.voidmusic.player.utils.TimeFormatter
import java.util.Locale

@Composable
fun FullPlayerScreen(
    song: Song?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    shuffleEnabled: Boolean,
    repeatMode: RepeatModeOption,
    playbackSpeed: Float,
    isFavorite: Boolean,
    isVinylMode: Boolean,
    phonkReactiveGlow: Boolean,
    accentColor: Color,
    lyrics: SongLyrics?,
    sleepTimerRemainingMs: Long?,
    sleepAtEndOfTrack: Boolean,
    hardwareWaveformBars: List<Float>,
    isHardwareVisualizerActive: Boolean,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleVinylMode: () -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onStartSleepEndOfTrack: () -> Unit,
    onCancelSleepTimer: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onInspectMetadata: (Song) -> Unit
) {
    if (song == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("No Track Active", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onCollapse) { Text("Back to Library") }
            }
        }
        return
    }

    val isPhonk = song.isPhonkVibe && phonkReactiveGlow
    val primaryGlow = if (isPhonk) PhonkCrimson else accentColor
    val secondaryGlow = if (isPhonk) NeonPurple else accentColor.copy(alpha = 0.7f)

    var showLyrics by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableFloatStateOf(0f) }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val displayedPosition = if (isScrubbing) scrubPositionMs.toLong() else positionMs.coerceIn(0L, safeDuration)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = if (isPhonk) 0.34f else 0.28f),
                        secondaryGlow.copy(alpha = 0.12f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCollapse) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize player",
                        modifier = Modifier.size(30.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isPhonk) "PHONK ENGINE ACTIVE" else "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        color = primaryGlow,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = song.album,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row {
                    IconButton(onClick = onToggleVinylMode) {
                        Icon(
                            imageVector = Icons.Rounded.Album,
                            contentDescription = "Toggle vinyl disc mode",
                            tint = if (isVinylMode) primaryGlow else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onInspectMetadata(song) }) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Track metadata",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Artwork / Vinyl / Lyrics switcher
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = Triple(showLyrics, isVinylMode, song.id),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "artworkDisplay"
                ) { (lyricsOpen, vinyl, _) ->
                    when {
                        lyricsOpen -> LyricsPanel(
                            lyrics = lyrics,
                            positionMs = displayedPosition,
                            accentColor = primaryGlow,
                            onSeekTo = onSeekTo,
                            onClose = { showLyrics = false }
                        )
                        vinyl -> VinylDiscArtwork(
                            artworkUri = song.artworkUri,
                            isPlaying = isPlaying,
                            accentColor = primaryGlow,
                            secondaryAccent = secondaryGlow,
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> ArtworkImage(
                            artworkUri = song.artworkUri,
                            contentDescription = song.album,
                            shape = RoundedCornerShape(26.dp),
                            iconSize = 84.dp,
                            accentColor = primaryGlow,
                            modifier = Modifier
                                .fillMaxSize()
                                .shadow(
                                    elevation = 24.dp,
                                    shape = RoundedCornerShape(26.dp),
                                    ambientColor = primaryGlow,
                                    spotColor = secondaryGlow
                                )
                                .border(
                                    width = 1.dp,
                                    color = primaryGlow.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(26.dp)
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Title, Artist & Favorite
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (song.isPhonkVibe) {
                            Text(
                                text = "PHONK",
                                style = MaterialTheme.typography.labelSmall,
                                color = PhonkCrimson,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(PhonkCrimson.copy(alpha = 0.16f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${song.artist} · ${song.genre}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) PhonkCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Animated Waveform Visualization
            WaveformVisualizer(
                isPlaying = isPlaying,
                hardwareBars = hardwareWaveformBars,
                isHardwareActive = isHardwareVisualizerActive,
                primaryAccent = primaryGlow,
                secondaryAccent = secondaryGlow
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Seek Bar with elapsed & remaining time
            Slider(
                value = displayedPosition.toFloat(),
                onValueChange = {
                    isScrubbing = true
                    scrubPositionMs = it
                },
                onValueChangeFinished = {
                    isScrubbing = false
                    onSeekTo(scrubPositionMs.toLong())
                },
                valueRange = 0f..safeDuration.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = primaryGlow,
                    activeTrackColor = primaryGlow,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = TimeFormatter.formatDuration(displayedPosition),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = TimeFormatter.formatRemaining(displayedPosition, safeDuration),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Primary Playback Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (shuffleEnabled) primaryGlow else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onSkipPrevious,
                    modifier = Modifier.size(50.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        modifier = Modifier.size(36.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .shadow(16.dp, CircleShape, ambientColor = primaryGlow, spotColor = primaryGlow)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(primaryGlow, secondaryGlow)
                            )
                        )
                        .clickable(onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }

                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier.size(50.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        modifier = Modifier.size(36.dp)
                    )
                }

                IconButton(onClick = onCycleRepeat) {
                    Icon(
                        imageVector = if (repeatMode == RepeatModeOption.ONE) {
                            Icons.Rounded.RepeatOne
                        } else {
                            Icons.Rounded.Repeat
                        },
                        contentDescription = "Repeat",
                        tint = if (repeatMode != RepeatModeOption.OFF) {
                            primaryGlow
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Secondary Feature Action Strip: Speed, Sleep Timer, Lyrics, Equalizer, Queue
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayerMiniAction(
                        icon = Icons.Rounded.Speed,
                        label = String.format(Locale.US, "%.2gx", playbackSpeed),
                        active = playbackSpeed != 1.0f,
                        accentColor = primaryGlow,
                        onClick = { showSpeedSheet = true }
                    )
                    PlayerMiniAction(
                        icon = Icons.Rounded.Bedtime,
                        label = when {
                            sleepAtEndOfTrack -> "Track End"
                            sleepTimerRemainingMs != null -> TimeFormatter.formatDuration(sleepTimerRemainingMs)
                            else -> "Timer"
                        },
                        active = sleepTimerRemainingMs != null || sleepAtEndOfTrack,
                        accentColor = primaryGlow,
                        onClick = { showSleepSheet = true }
                    )
                    PlayerMiniAction(
                        icon = Icons.Rounded.Lyrics,
                        label = if (lyrics != null) "Lyrics" else "No Lyrics",
                        active = showLyrics,
                        accentColor = primaryGlow,
                        onClick = { showLyrics = !showLyrics }
                    )
                    PlayerMiniAction(
                        icon = Icons.Rounded.Equalizer,
                        label = "EQ",
                        active = false,
                        accentColor = primaryGlow,
                        onClick = onOpenEqualizer
                    )
                    PlayerMiniAction(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        label = "Queue",
                        active = false,
                        accentColor = primaryGlow,
                        onClick = onOpenQueue
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showSpeedSheet) {
        PlaybackSpeedSheet(
            currentSpeed = playbackSpeed,
            accentColor = primaryGlow,
            onSelectSpeed = onSetPlaybackSpeed,
            onDismiss = { showSpeedSheet = false }
        )
    }

    if (showSleepSheet) {
        SleepTimerSheet(
            remainingMs = sleepTimerRemainingMs,
            atEndOfTrack = sleepAtEndOfTrack,
            onStartMinutes = onStartSleepTimer,
            onStartEndOfTrack = onStartSleepEndOfTrack,
            onCancel = onCancelSleepTimer,
            onDismiss = { showSleepSheet = false }
        )
    }
}

@Composable
private fun PlayerMiniAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LyricsPanel(
    lyrics: SongLyrics?,
    positionMs: Long,
    accentColor: Color,
    onSeekTo: (Long) -> Unit,
    onClose: () -> Unit
) {
    val listState = rememberLazyListState()

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        modifier = Modifier
            .fillMaxSize()
            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
    ) {
        if (lyrics == null || lyrics.lines.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lyrics,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text("No Lyrics Found", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Add a matching .lrc sidecar file next to the audio file or embed ID3 USLT lyrics to view them here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(onClick = onClose) {
                    Text("Back to Artwork")
                }
            }
        } else {
            val activeIndex = remember(lyrics, positionMs) {
                if (!lyrics.isSynced) -1
                else lyrics.lines.indexOfLast { (it.timestampMs ?: Long.MAX_VALUE) <= positionMs }
            }

            LaunchedEffect(activeIndex) {
                if (activeIndex >= 0) {
                    listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (lyrics.isSynced) "Synced Lyrics (${lyrics.source})" else "Lyrics (${lyrics.source})",
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor
                    )
                    TextButton(onClick = onClose) { Text("Artwork") }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(lyrics.lines) { idx, line ->
                        val isActive = idx == activeIndex
                        Text(
                            text = line.text,
                            style = if (isActive) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                            color = if (isActive) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = line.timestampMs != null) {
                                    line.timestampMs?.let(onSeekTo)
                                }
                                .padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PlaybackSpeedSheet(
    currentSpeed: Float,
    accentColor: Color,
    onSelectSpeed: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val presets = listOf(0.75f, 0.85f, 1.0f, 1.15f, 1.25f, 1.5f, 2.0f)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Playback Speed (${String.format(Locale.US, "%.2fx", currentSpeed)})",
                style = MaterialTheme.typography.titleLarge
            )
            Slider(
                value = currentSpeed,
                onValueChange = onSelectSpeed,
                valueRange = 0.5f..2.0f,
                colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { spd ->
                    FilterChip(
                        selected = kotlin.math.abs(currentSpeed - spd) < 0.02f,
                        onClick = { onSelectSpeed(spd) },
                        label = {
                            Text(
                                if (spd == 0.85f) "0.85x Slowed" else "${spd}x"
                            )
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SleepTimerSheet(
    remainingMs: Long?,
    atEndOfTrack: Boolean,
    onStartMinutes: (Int) -> Unit,
    onStartEndOfTrack: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Sleep Timer", style = MaterialTheme.typography.titleLarge)
            if (remainingMs != null) {
                Text(
                    text = "Playback stops in ${TimeFormatter.formatDuration(remainingMs)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            } else if (atEndOfTrack) {
                Text(
                    text = "Playback will stop at the end of the current track.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SleepTimerOption.entries.forEach { opt ->
                    FilterChip(
                        selected = when (opt) {
                            SleepTimerOption.OFF -> remainingMs == null && !atEndOfTrack
                            SleepTimerOption.END_OF_TRACK -> atEndOfTrack
                            else -> false
                        },
                        onClick = {
                            when (opt) {
                                SleepTimerOption.OFF -> onCancel()
                                SleepTimerOption.END_OF_TRACK -> onStartEndOfTrack()
                                else -> opt.minutes?.let(onStartMinutes)
                            }
                            onDismiss()
                        },
                        label = { Text(opt.label) }
                    )
                }
            }
        }
    }
}
