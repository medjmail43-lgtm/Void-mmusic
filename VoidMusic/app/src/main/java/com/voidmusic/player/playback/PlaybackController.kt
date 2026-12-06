package com.voidmusic.player.playback

import android.content.ComponentName
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.concurrent.futures.await
import androidx.core.os.bundleOf
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.voidmusic.player.data.MusicRepository
import com.voidmusic.player.data.SettingsDataStore
import com.voidmusic.player.domain.model.RepeatModeOption
import com.voidmusic.player.domain.model.Song
import com.voidmusic.player.domain.model.SongLyrics
import com.voidmusic.player.service.VoidPlaybackService
import com.voidmusic.player.utils.PaletteExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PlaybackController(
    private val context: Context,
    private val repository: MusicRepository,
    private val settingsDataStore: SettingsDataStore,
    private val visualizerManager: WaveformVisualizerManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mediaController: MediaController? = null
    private var positionJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var connecting = false
    private var restoredInitialQueue = false

    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue: StateFlow<List<Song>> = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(-1)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _shuffleEnabled = MutableStateFlow(false)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(RepeatModeOption.OFF)
    val repeatMode: StateFlow<RepeatModeOption> = _repeatMode.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _artworkAccent = MutableStateFlow(Color(0xFF9D4EDD))
    val artworkAccent: StateFlow<Color> = _artworkAccent.asStateFlow()

    private val _currentLyrics = MutableStateFlow<SongLyrics?>(null)
    val currentLyrics: StateFlow<SongLyrics?> = _currentLyrics.asStateFlow()

    private val _sleepTimerRemainingMs = MutableStateFlow<Long?>(null)
    val sleepTimerRemainingMs: StateFlow<Long?> = _sleepTimerRemainingMs.asStateFlow()

    private val _sleepAtEndOfTrack = MutableStateFlow(false)
    val sleepAtEndOfTrack: StateFlow<Boolean> = _sleepAtEndOfTrack.asStateFlow()

    val hardwareWaveformBars: StateFlow<List<Float>> = visualizerManager.bars
    val isHardwareVisualizerActive: StateFlow<Boolean> = visualizerManager.isUsingHardwareFft

    fun connect() {
        if (mediaController != null || connecting) return
        connecting = true
        scope.launch {
            try {
                val token = SessionToken(
                    context,
                    ComponentName(context, VoidPlaybackService::class.java)
                )
                val controller = MediaController.Builder(context, token)
                    .buildAsync()
                    .await()
                mediaController = controller
                attachListener(controller)
                syncFromController(controller)

                val currentSettings = settingsDataStore.getCurrentSettings()
                setPlaybackSpeed(currentSettings.playbackSpeed)

                if (controller.mediaItemCount == 0 && !restoredInitialQueue) {
                    restoreSavedQueueIfNeeded(controller, currentSettings.resumeOnLaunch)
                }
                startPositionLoop()
            } catch (_: Exception) {
            } finally {
                connecting = false
            }
        }
    }

    fun disconnect() {
        persistQueueSnapshot()
        positionJob?.cancel()
        mediaController?.release()
        mediaController = null
    }

    private suspend fun restoreSavedQueueIfNeeded(
        controller: MediaController,
        resumeOnLaunch: Boolean
    ) {
        restoredInitialQueue = true
        if (!resumeOnLaunch) return
        val (songs, index, posMs) = repository.getSavedQueueSongs()
        if (songs.isNotEmpty()) {
            _queue.value = songs
            val items = songs.map { it.toMediaItem() }
            controller.setMediaItems(items, index, posMs)
            controller.prepare()
            syncFromController(controller)
        }
    }

    private fun attachListener(controller: MediaController) {
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (_sleepAtEndOfTrack.value && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    _sleepAtEndOfTrack.value = false
                    controller.pause()
                    controller.seekTo(0L)
                }
                syncFromController(controller)
                persistQueueSnapshot()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                syncFromController(controller)
                if (playbackState == Player.STATE_ENDED && _sleepAtEndOfTrack.value) {
                    _sleepAtEndOfTrack.value = false
                    controller.pause()
                }
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _shuffleEnabled.value = shuffleModeEnabled
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                _repeatMode.value = when (repeatMode) {
                    Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
                    Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
                    else -> RepeatModeOption.OFF
                }
            }

            override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
                _playbackSpeed.value = playbackParameters.speed
            }
        })
    }

    private fun syncFromController(controller: MediaController) {
        val prevSongId = _currentSong.value?.id
        _isPlaying.value = controller.isPlaying
        _shuffleEnabled.value = controller.shuffleModeEnabled
        _repeatMode.value = when (controller.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
            else -> RepeatModeOption.OFF
        }
        _playbackSpeed.value = controller.playbackParameters.speed

        val index = controller.currentMediaItemIndex
        _currentIndex.value = index

        if (controller.mediaItemCount > 0 && _queue.value.isEmpty()) {
            val allById = repository.songs.value.associateBy { it.id }
            val rebuilt = (0 until controller.mediaItemCount).mapNotNull { i ->
                val id = controller.getMediaItemAt(i).mediaId.toLongOrNull()
                id?.let { allById[it] }
            }
            if (rebuilt.isNotEmpty()) {
                _queue.value = rebuilt
            }
        }

        val currentList = _queue.value
        val activeSong = if (index in currentList.indices) {
            currentList[index]
        } else {
            val mediaId = controller.currentMediaItem?.mediaId?.toLongOrNull()
            mediaId?.let { id -> repository.songs.value.firstOrNull { it.id == id } }
        }

        _currentSong.value = activeSong
        val dur = controller.duration
        _durationMs.value = if (dur != C.TIME_UNSET && dur > 0L) dur else (activeSong?.durationMs ?: 0L)
        _positionMs.value = controller.currentPosition.coerceAtLeast(0L)

        if (activeSong != null && activeSong.id != prevSongId) {
            scope.launch {
                val color = PaletteExtractor.extractAccent(context, activeSong.artworkUri)
                _artworkAccent.value = color
            }
            scope.launch {
                _currentLyrics.value = repository.loadLyrics(activeSong)
            }
        } else if (activeSong == null) {
            _currentLyrics.value = null
        }
    }

    private fun startPositionLoop() {
        positionJob?.cancel()
        positionJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null) {
                    _positionMs.value = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration
                    if (dur != C.TIME_UNSET && dur > 0L) {
                        _durationMs.value = dur
                    }
                }
                delay(250L)
            }
        }
    }

    fun playSongs(songs: List<Song>, startIndex: Int = 0, shuffle: Boolean = false) {
        if (songs.isEmpty()) return
        val controller = mediaController ?: run {
            connect()
            return
        }
        val safeIndex = startIndex.coerceIn(0, songs.lastIndex)
        _queue.value = songs
        controller.shuffleModeEnabled = shuffle
        controller.setMediaItems(songs.map { it.toMediaItem() }, safeIndex, 0L)
        controller.prepare()
        controller.play()
        syncFromController(controller)
        persistQueueSnapshot()
    }

    fun playSongNext(song: Song) {
        val controller = mediaController ?: return
        val current = _queue.value.toMutableList()
        if (current.isEmpty()) {
            playSongs(listOf(song), 0)
            return
        }
        val existingIdx = current.indexOfFirst { it.id == song.id }
        val activeIdx = controller.currentMediaItemIndex.coerceAtLeast(0)
        if (existingIdx == activeIdx) return
        if (existingIdx >= 0) {
            current.removeAt(existingIdx)
            controller.removeMediaItem(existingIdx)
        }
        val insertIdx = (controller.currentMediaItemIndex + 1).coerceIn(0, current.size)
        current.add(insertIdx, song)
        _queue.value = current
        controller.addMediaItem(insertIdx, song.toMediaItem())
        persistQueueSnapshot()
    }

    fun addToQueue(song: Song) {
        val controller = mediaController ?: return
        val current = _queue.value.toMutableList()
        if (current.isEmpty()) {
            playSongs(listOf(song), 0)
            return
        }
        if (current.any { it.id == song.id }) return
        current.add(song)
        _queue.value = current
        controller.addMediaItem(song.toMediaItem())
        persistQueueSnapshot()
    }

    fun addSongsToQueue(songs: List<Song>) {
        if (songs.isEmpty()) return
        if (_queue.value.isEmpty()) {
            playSongs(songs, 0)
            return
        }
        songs.forEach { addToQueue(it) }
    }

    fun jumpToQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.seekToDefaultPosition(index)
            controller.play()
        }
    }

    fun removeFromQueue(index: Int) {
        val controller = mediaController ?: return
        val current = _queue.value.toMutableList()
        if (index !in current.indices) return
        current.removeAt(index)
        _queue.value = current
        controller.removeMediaItem(index)
        syncFromController(controller)
        persistQueueSnapshot()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val controller = mediaController ?: return
        val current = _queue.value.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        _queue.value = current
        controller.moveMediaItem(fromIndex, toIndex)
        syncFromController(controller)
        persistQueueSnapshot()
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_IDLE && controller.mediaItemCount > 0) {
                controller.prepare()
            }
            controller.play()
        }
    }

    fun skipNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
            controller.play()
        }
    }

    fun skipPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3000L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
            controller.play()
        } else {
            controller.seekTo(0L)
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val clamped = positionMs.coerceAtLeast(0L)
        controller.seekTo(clamped)
        _positionMs.value = clamped
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
        _shuffleEnabled.value = controller.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        val next = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        controller.repeatMode = next
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        mediaController?.setPlaybackSpeed(clamped)
        _playbackSpeed.value = clamped
        scope.launch {
            settingsDataStore.setPlaybackSpeed(clamped)
        }
    }

    fun startSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        _sleepAtEndOfTrack.value = false
        if (minutes <= 0) {
            _sleepTimerRemainingMs.value = null
            return
        }
        val totalMs = minutes * 60_000L
        _sleepTimerRemainingMs.value = totalMs
        sleepTimerJob = scope.launch {
            var remaining = totalMs
            while (remaining > 0L && isActive) {
                delay(1000L)
                remaining = (remaining - 1000L).coerceAtLeast(0L)
                _sleepTimerRemainingMs.value = remaining
            }
            if (isActive && remaining == 0L) {
                mediaController?.pause()
                _sleepTimerRemainingMs.value = null
            }
        }
    }

    fun startSleepAtEndOfTrack() {
        sleepTimerJob?.cancel()
        _sleepTimerRemainingMs.value = null
        _sleepAtEndOfTrack.value = true
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        _sleepTimerRemainingMs.value = null
        _sleepAtEndOfTrack.value = false
    }

    private fun persistQueueSnapshot() {
        val ids = _queue.value.map { it.id }
        val idx = _currentIndex.value.coerceAtLeast(0)
        val pos = _positionMs.value.coerceAtLeast(0L)
        scope.launch {
            repository.saveQueueState(ids, idx, pos)
        }
    }

    private fun Song.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setGenre(genre)
            .setArtworkUri(artworkUri)
            .setExtras(bundleOf("folder" to folderName))
            .build()

        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }
}
