package com.voidmusic.player

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.voidmusic.player.domain.model.VoidThemePreset
import com.voidmusic.player.service.VoidPlaybackService
import com.voidmusic.player.ui.screens.MainShell
import com.voidmusic.player.ui.screens.PermissionScreen
import com.voidmusic.player.ui.theme.ElectricViolet
import com.voidmusic.player.ui.theme.MidnightBlueAccent
import com.voidmusic.player.ui.theme.NeonPurple
import com.voidmusic.player.ui.theme.PhonkCrimson
import com.voidmusic.player.ui.theme.VoidMusicTheme
import com.voidmusic.player.ui.viewmodel.EqualizerViewModel
import com.voidmusic.player.ui.viewmodel.LibraryViewModel
import com.voidmusic.player.ui.viewmodel.PlayerViewModel
import com.voidmusic.player.ui.viewmodel.PlaylistViewModel
import com.voidmusic.player.ui.viewmodel.SettingsViewModel
import com.voidmusic.player.ui.viewmodel.VoidViewModelFactory
import com.voidmusic.player.utils.PermissionUtils

class MainActivity : AppCompatActivity() {

    private lateinit var app: VoidMusicApplication
    private var openNowPlayingTrigger by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        app = application as VoidMusicApplication
        openNowPlayingTrigger = intent?.getBooleanExtra(
            VoidPlaybackService.EXTRA_OPEN_NOW_PLAYING,
            false
        ) == true

        setContent {
            val factory = remember { VoidViewModelFactory(app) }
            val libraryViewModel: LibraryViewModel = viewModel(factory = factory)
            val playerViewModel: PlayerViewModel = viewModel(factory = factory)
            val playlistViewModel: PlaylistViewModel = viewModel(factory = factory)
            val equalizerViewModel: EqualizerViewModel = viewModel(factory = factory)
            val settingsViewModel: SettingsViewModel = viewModel(factory = factory)

            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
            val artworkAccent by playerViewModel.artworkAccent.collectAsStateWithLifecycle()

            var hasAudioPermission by remember {
                mutableStateOf(PermissionUtils.hasAudioPermission(this@MainActivity))
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                val granted = PermissionUtils.hasAudioPermission(this@MainActivity)
                hasAudioPermission = granted
                if (granted) {
                    libraryViewModel.refreshLibrary()
                }
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        val granted = PermissionUtils.hasAudioPermission(this@MainActivity)
                        if (granted != hasAudioPermission) {
                            hasAudioPermission = granted
                        }
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            LaunchedEffect(hasAudioPermission) {
                if (hasAudioPermission) {
                    libraryViewModel.refreshLibrary()
                    app.playbackController.connect()
                }
            }

            val themePreset = VoidThemePreset.fromKey(settings.themePreset)
            val effectiveAccent = when {
                settings.useCustomAccent -> Color(settings.customAccentHex)
                themePreset == VoidThemePreset.DYNAMIC_ARTWORK -> artworkAccent
                themePreset == VoidThemePreset.CRIMSON_NIGHT -> PhonkCrimson
                themePreset == VoidThemePreset.MIDNIGHT_BLUE -> MidnightBlueAccent
                themePreset == VoidThemePreset.PURPLE_NEON -> NeonPurple
                else -> ElectricViolet
            }

            VoidMusicTheme(
                themePreset = themePreset,
                accentColor = effectiveAccent
            ) {
                if (!hasAudioPermission) {
                    PermissionScreen(
                        onRequestPermission = {
                            permissionLauncher.launch(PermissionUtils.requiredRuntimePermissions())
                        },
                        onOpenSettings = {
                            PermissionUtils.openAppSettings(this@MainActivity)
                        }
                    )
                } else {
                    MainShell(
                        libraryViewModel = libraryViewModel,
                        playerViewModel = playerViewModel,
                        playlistViewModel = playlistViewModel,
                        equalizerViewModel = equalizerViewModel,
                        settingsViewModel = settingsViewModel,
                        effectiveAccent = effectiveAccent,
                        openNowPlayingOnStart = openNowPlayingTrigger,
                        onConsumedOpenNowPlaying = { openNowPlayingTrigger = false }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(VoidPlaybackService.EXTRA_OPEN_NOW_PLAYING, false)) {
            openNowPlayingTrigger = true
        }
    }

    override fun onStart() {
        super.onStart()
        if (PermissionUtils.hasAudioPermission(this)) {
            app.playbackController.connect()
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            app.playbackController.disconnect()
        }
        super.onDestroy()
    }
}
