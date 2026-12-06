package com.voidmusic.player.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.voidmusic.player.MainActivity
import com.voidmusic.player.R
import com.voidmusic.player.VoidMusicApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class VoidPlaybackService : MediaSessionService() {

    companion object {
        const val CHANNEL_ID = "void_playback_channel"
        const val EXTRA_OPEN_NOW_PLAYING = "open_now_playing"
    }

    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var crossfadeSec: Int = 0
    private var crossfadeMonitorJob: Job? = null
    private var fadeInJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()

        val app = application as VoidMusicApplication

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build().apply {
                pauseAtEndOfMediaItems = false
            }

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                app.audioEffectsManager.attachToAudioSession(audioSessionId)
                app.visualizerManager.attachToSession(audioSessionId, player.isPlaying)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                app.visualizerManager.setPlaying(isPlaying)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val songId = mediaItem?.mediaId?.toLongOrNull()
                if (songId != null) {
                    serviceScope.launch {
                        app.repository.recordSongPlayed(songId)
                    }
                }
                if (crossfadeSec > 0 && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    triggerFadeIn(player, crossfadeSec)
                } else {
                    player.volume = 1f
                }
            }
        })

        serviceScope.launch {
            app.settingsDataStore.settingsFlow.collect { settings ->
                crossfadeSec = settings.crossfadeDurationSec
                player.setHandleAudioBecomingNoisy(settings.handleAudioBecomingNoisy)
                if (crossfadeSec == 0) {
                    player.volume = 1f
                }
            }
        }

        startCrossfadeMonitor(player)

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_NOW_PLAYING, true)
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val session = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .build()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(CHANNEL_ID)
            .setChannelName(R.string.playback_notification_channel_name)
            .build()
        notificationProvider.setSmallIcon(R.drawable.ic_void_note)
        setMediaNotificationProvider(notificationProvider)

        exoPlayer = player
        mediaSession = session

        if (player.audioSessionId != C.AUDIO_SESSION_ID_UNSET && player.audioSessionId > 0) {
            app.audioEffectsManager.attachToAudioSession(player.audioSessionId)
            app.visualizerManager.attachToSession(player.audioSessionId, player.isPlaying)
        }
    }

    private fun startCrossfadeMonitor(player: ExoPlayer) {
        crossfadeMonitorJob?.cancel()
        crossfadeMonitorJob = serviceScope.launch {
            while (isActive) {
                val cfSec = crossfadeSec
                if (cfSec > 0 && player.isPlaying && player.hasNextMediaItem()) {
                    val duration = player.duration
                    val position = player.currentPosition
                    if (duration > 0L && duration != C.TIME_UNSET) {
                        val remainingMs = duration - position
                        val fadeWindowMs = cfSec * 1000L
                        if (remainingMs in 1L..fadeWindowMs && fadeInJob?.isActive != true) {
                            val ratio = (remainingMs.toFloat() / fadeWindowMs.toFloat()).coerceIn(0.05f, 1f)
                            player.volume = ratio
                        }
                    }
                }
                delay(120L)
            }
        }
    }

    private fun triggerFadeIn(player: ExoPlayer, durationSec: Int) {
        fadeInJob?.cancel()
        fadeInJob = serviceScope.launch {
            val steps = (durationSec * 10).coerceAtLeast(8)
            val stepDelay = (durationSec * 1000L) / steps
            for (i in 1..steps) {
                player.volume = (i.toFloat() / steps.toFloat()).coerceIn(0.05f, 1f)
                delay(stepDelay)
            }
            player.volume = 1f
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            if (manager?.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.playback_notification_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.playback_notification_channel_desc)
                    setShowBadge(false)
                }
                manager?.createNotificationChannel(channel)
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        crossfadeMonitorJob?.cancel()
        fadeInJob?.cancel()
        val app = application as VoidMusicApplication
        app.visualizerManager.release()
        app.audioEffectsManager.releaseEffects()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        exoPlayer = null
        serviceScope.cancel()
        super.onDestroy()
    }
}
