package com.voidmusic.player.ui.viewmodel

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.voidmusic.player.data.MusicRepository
import com.voidmusic.player.domain.model.RepeatModeOption
import com.voidmusic.player.domain.model.Song
import com.voidmusic.player.domain.model.SongLyrics
import com.voidmusic.player.playback.PlaybackController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlayerViewModel(
    private val playbackController: PlaybackController,
    private val repository: MusicRepository
) : ViewModel() {

    val queue: StateFlow<List<Song>> = playbackController.queue
    val currentIndex: StateFlow<Int> = playbackController.currentIndex
    val currentSong: StateFlow<Song?> = playbackController.currentSong
    val isPlaying: StateFlow<Boolean> = playbackController.isPlaying
    val positionMs: StateFlow<Long> = playbackController.positionMs
    val durationMs: StateFlow<Long> = playbackController.durationMs
    val shuffleEnabled: StateFlow<Boolean> = playbackController.shuffleEnabled
    val repeatMode: StateFlow<RepeatModeOption> = playbackController.repeatMode
    val playbackSpeed: StateFlow<Float> = playbackController.playbackSpeed
    val artworkAccent: StateFlow<Color> = playbackController.artworkAccent
    val currentLyrics: StateFlow<SongLyrics?> = playbackController.currentLyrics
    val sleepTimerRemainingMs: StateFlow<Long?> = playbackController.sleepTimerRemainingMs
    val sleepAtEndOfTrack: StateFlow<Boolean> = playbackController.sleepAtEndOfTrack
    val hardwareWaveformBars: StateFlow<List<Float>> = playbackController.hardwareWaveformBars
    val isHardwareVisualizerActive: StateFlow<Boolean> = playbackController.isHardwareVisualizerActive

    val favoriteSongIds: StateFlow<Set<Long>> = repository.favoriteSongIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val _isVinylMode = MutableStateFlow(false)
    val isVinylMode: StateFlow<Boolean> = _isVinylMode.asStateFlow()

    init {
        viewModelScope.launch {
            repository.settings.collect { settings ->
                _isVinylMode.value = settings.vinylModeDefault
            }
        }
    }

    fun toggleVinylMode() {
        _isVinylMode.value = !_isVinylMode.value
    }

    fun playSongs(songs: List<Song>, startIndex: Int = 0, shuffle: Boolean = false) =
        playbackController.playSongs(songs, startIndex, shuffle)

    fun playSongNext(song: Song) = playbackController.playSongNext(song)
    fun addToQueue(song: Song) = playbackController.addToQueue(song)
    fun addSongsToQueue(songs: List<Song>) = playbackController.addSongsToQueue(songs)
    fun jumpToQueueIndex(index: Int) = playbackController.jumpToQueueIndex(index)
    fun removeFromQueue(index: Int) = playbackController.removeFromQueue(index)
    fun moveQueueItem(from: Int, to: Int) = playbackController.moveQueueItem(from, to)
    fun togglePlayPause() = playbackController.togglePlayPause()
    fun skipNext() = playbackController.skipNext()
    fun skipPrevious() = playbackController.skipPrevious()
    fun seekTo(positionMs: Long) = playbackController.seekTo(positionMs)
    fun toggleShuffle() = playbackController.toggleShuffle()
    fun cycleRepeatMode() = playbackController.cycleRepeatMode()
    fun setPlaybackSpeed(speed: Float) = playbackController.setPlaybackSpeed(speed)
    fun startSleepTimerMinutes(minutes: Int) = playbackController.startSleepTimerMinutes(minutes)
    fun startSleepAtEndOfTrack() = playbackController.startSleepAtEndOfTrack()
    fun cancelSleepTimer() = playbackController.cancelSleepTimer()

    fun toggleFavorite(songId: Long) {
        viewModelScope.launch {
            repository.toggleFavorite(songId)
        }
    }
}
