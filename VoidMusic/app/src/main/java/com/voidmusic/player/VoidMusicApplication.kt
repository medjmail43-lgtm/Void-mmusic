package com.voidmusic.player

import android.app.Application
import com.voidmusic.player.data.MediaStoreScanner
import com.voidmusic.player.data.MusicRepository
import com.voidmusic.player.data.SettingsDataStore
import com.voidmusic.player.database.VoidDatabase
import com.voidmusic.player.playback.AudioEffectsManager
import com.voidmusic.player.playback.PlaybackController
import com.voidmusic.player.playback.WaveformVisualizerManager

class VoidMusicApplication : Application() {

    val database: VoidDatabase by lazy { VoidDatabase.getInstance(this) }

    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(applicationContext) }

    val repository: MusicRepository by lazy {
        MusicRepository(
            scanner = MediaStoreScanner(applicationContext, contentResolver),
            dao = database.voidDao(),
            settingsDataStore = settingsDataStore,
            contentResolver = contentResolver
        )
    }

    val audioEffectsManager: AudioEffectsManager by lazy {
        AudioEffectsManager(repository)
    }

    val visualizerManager: WaveformVisualizerManager by lazy {
        WaveformVisualizerManager(applicationContext)
    }

    val playbackController: PlaybackController by lazy {
        PlaybackController(
            context = applicationContext,
            repository = repository,
            settingsDataStore = settingsDataStore,
            visualizerManager = visualizerManager
        )
    }
}
