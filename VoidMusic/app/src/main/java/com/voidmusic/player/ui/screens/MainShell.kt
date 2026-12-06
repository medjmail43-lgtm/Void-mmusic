package com.voidmusic.player.ui.screens

import android.Manifest
import android.app.Activity
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.voidmusic.player.R
import com.voidmusic.player.domain.model.Playlist
import com.voidmusic.player.domain.model.Song
import com.voidmusic.player.navigation.VoidRoute
import com.voidmusic.player.ui.components.AddToPlaylistDialog
import com.voidmusic.player.ui.components.ConfirmDeleteDialog
import com.voidmusic.player.ui.components.CreatePlaylistDialog
import com.voidmusic.player.ui.components.MetadataInfoDialog
import com.voidmusic.player.ui.components.MiniPlayer
import com.voidmusic.player.ui.components.SongOptionsSheet
import com.voidmusic.player.ui.viewmodel.DeleteEvent
import com.voidmusic.player.ui.viewmodel.EqualizerViewModel
import com.voidmusic.player.ui.viewmodel.LibraryViewModel
import com.voidmusic.player.ui.viewmodel.PlayerViewModel
import com.voidmusic.player.ui.viewmodel.PlaylistViewModel
import com.voidmusic.player.ui.viewmodel.SettingsViewModel
import com.voidmusic.player.utils.PermissionUtils
import kotlinx.coroutines.launch

private data class BottomNavItem(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector
)

@Composable
fun MainShell(
    libraryViewModel: LibraryViewModel,
    playerViewModel: PlayerViewModel,
    playlistViewModel: PlaylistViewModel,
    equalizerViewModel: EqualizerViewModel,
    settingsViewModel: SettingsViewModel,
    effectiveAccent: Color,
    openNowPlayingOnStart: Boolean,
    onConsumedOpenNowPlaying: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // State collections
    val allSongs by libraryViewModel.allSongs.collectAsStateWithLifecycle()
    val filteredSongs by libraryViewModel.filteredSongs.collectAsStateWithLifecycle()
    val recentlyAdded by libraryViewModel.recentlyAdded.collectAsStateWithLifecycle()
    val albums by libraryViewModel.albums.collectAsStateWithLifecycle()
    val artists by libraryViewModel.artists.collectAsStateWithLifecycle()
    val folders by libraryViewModel.folders.collectAsStateWithLifecycle()
    val genres by libraryViewModel.genres.collectAsStateWithLifecycle()
    val activeTab by libraryViewModel.activeTab.collectAsStateWithLifecycle()
    val searchQuery by libraryViewModel.searchQuery.collectAsStateWithLifecycle()
    val sortOption by libraryViewModel.sortOption.collectAsStateWithLifecycle()
    val sortDirection by libraryViewModel.sortDirection.collectAsStateWithLifecycle()
    val isScanning by libraryViewModel.isScanning.collectAsStateWithLifecycle()
    val isSelectionMode by libraryViewModel.isSelectionMode.collectAsStateWithLifecycle()
    val selectedSongIds by libraryViewModel.selectedSongIds.collectAsStateWithLifecycle()
    val inspectedMetadata by libraryViewModel.inspectedMetadata.collectAsStateWithLifecycle()

    val currentSong by playerViewModel.currentSong.collectAsStateWithLifecycle()
    val queue by playerViewModel.queue.collectAsStateWithLifecycle()
    val currentIndex by playerViewModel.currentIndex.collectAsStateWithLifecycle()
    val isPlaying by playerViewModel.isPlaying.collectAsStateWithLifecycle()
    val positionMs by playerViewModel.positionMs.collectAsStateWithLifecycle()
    val durationMs by playerViewModel.durationMs.collectAsStateWithLifecycle()
    val shuffleEnabled by playerViewModel.shuffleEnabled.collectAsStateWithLifecycle()
    val repeatMode by playerViewModel.repeatMode.collectAsStateWithLifecycle()
    val playbackSpeed by playerViewModel.playbackSpeed.collectAsStateWithLifecycle()
    val favoriteIds by playerViewModel.favoriteSongIds.collectAsStateWithLifecycle()
    val isVinylMode by playerViewModel.isVinylMode.collectAsStateWithLifecycle()
    val currentLyrics by playerViewModel.currentLyrics.collectAsStateWithLifecycle()
    val sleepRemainingMs by playerViewModel.sleepTimerRemainingMs.collectAsStateWithLifecycle()
    val sleepAtEndOfTrack by playerViewModel.sleepAtEndOfTrack.collectAsStateWithLifecycle()
    val hardwareBars by playerViewModel.hardwareWaveformBars.collectAsStateWithLifecycle()
    val isHardwareVisActive by playerViewModel.isHardwareVisualizerActive.collectAsStateWithLifecycle()

    val playlists by playlistViewModel.playlists.collectAsStateWithLifecycle()
    val favoriteSongs by playlistViewModel.favoriteSongs.collectAsStateWithLifecycle()
    val recentlyPlayed by playlistViewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val mostPlayed by playlistViewModel.mostPlayed.collectAsStateWithLifecycle()

    val eqState by equalizerViewModel.state.collectAsStateWithLifecycle()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()

    // Local UI modal states
    var optionSong by remember { mutableStateOf<Song?>(null) }
    var inspectedSong by remember { mutableStateOf<Song?>(null) }
    var pendingPlaylistSongIds by remember { mutableStateOf<List<Long>?>(null) }
    var pendingDeleteSongs by remember { mutableStateOf<List<Song>?>(null) }
    var pendingSystemDeleteIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var renamingPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var deletingPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var showQueueSheet by remember { mutableStateOf(false) }

    var hasNotifPermission by remember {
        mutableStateOf(PermissionUtils.hasNotificationPermission(context))
    }
    var hasVisualizerPermission by remember {
        mutableStateOf(PermissionUtils.hasRecordAudioPermission(context))
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    val visualizerPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasVisualizerPermission = granted
        if (granted) {
            scope.launch {
                snackbarHostState.showSnackbar("Live FFT audio waveform enabled")
            }
        }
    }

    val deleteSenderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && pendingSystemDeleteIds.isNotEmpty()) {
            libraryViewModel.onDeviceDeleteConfirmed(pendingSystemDeleteIds)
        }
        pendingSystemDeleteIds = emptyList()
    }

    LaunchedEffect(Unit) {
        libraryViewModel.deleteEvents.collect { event ->
            when (event) {
                is DeleteEvent.LaunchIntentSender -> {
                    pendingSystemDeleteIds = event.pendingSongIds
                    deleteSenderLauncher.launch(
                        IntentSenderRequest.Builder(event.intentSender).build()
                    )
                }
                is DeleteEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    LaunchedEffect(openNowPlayingOnStart, currentSong) {
        if (openNowPlayingOnStart && currentSong != null) {
            navController.navigate(VoidRoute.NowPlaying.route) {
                launchSingleTop = true
            }
            onConsumedOpenNowPlaying()
        }
    }

    val navItems = remember {
        listOf(
            BottomNavItem(VoidRoute.Home.route, R.string.nav_home, Icons.Rounded.Home),
            BottomNavItem(VoidRoute.Library.route, R.string.nav_library, Icons.Rounded.LibraryMusic),
            BottomNavItem(VoidRoute.Playlists.route, R.string.nav_playlists, Icons.AutoMirrored.Rounded.PlaylistPlay),
            BottomNavItem(VoidRoute.Equalizer.route, R.string.nav_equalizer, Icons.Rounded.Equalizer),
            BottomNavItem(VoidRoute.Settings.route, R.string.nav_settings, Icons.Rounded.Settings)
        )
    }

    val isFullPlayerOpen = currentRoute == VoidRoute.NowPlaying.route

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            AnimatedVisibility(
                visible = !isFullPlayerOpen,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    if (currentSong != null) {
                        val activeSong = currentSong!!
                        val progress = if (durationMs > 0L) {
                            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        MiniPlayer(
                            song = activeSong,
                            isPlaying = isPlaying,
                            progressFraction = progress,
                            accentColor = effectiveAccent,
                            onExpand = {
                                navController.navigate(VoidRoute.NowPlaying.route) {
                                    launchSingleTop = true
                                }
                            },
                            onTogglePlayPause = { playerViewModel.togglePlayPause() },
                            onSkipNext = { playerViewModel.skipNext() }
                        )
                    }

                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        tonalElevation = 0.dp
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = effectiveAccent,
                                    selectedTextColor = effectiveAccent,
                                    indicatorColor = effectiveAccent.copy(alpha = 0.16f)
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        val contentBottom = PaddingValues(bottom = innerPadding.calculateBottomPadding())

        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = VoidRoute.Home.route
            ) {
                composable(VoidRoute.Home.route) {
                    HomeScreen(
                        allSongs = allSongs,
                        recentlyPlayed = recentlyPlayed,
                        mostPlayed = mostPlayed,
                        recentlyAdded = recentlyAdded,
                        favoriteSongs = favoriteSongs,
                        playlists = playlists,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        isScanning = isScanning,
                        accentColor = effectiveAccent,
                        onPlaySongs = { list, idx, shuffle ->
                            playerViewModel.playSongs(list, idx, shuffle)
                        },
                        onTogglePlayPause = { playerViewModel.togglePlayPause() },
                        onOpenNowPlaying = {
                            navController.navigate(VoidRoute.NowPlaying.route) { launchSingleTop = true }
                        },
                        onOpenRecentlyPlayed = { navController.navigate(VoidRoute.RecentlyPlayed.route) },
                        onOpenMostPlayed = { navController.navigate(VoidRoute.MostPlayed.route) },
                        onOpenFavorites = { navController.navigate(VoidRoute.Favorites.route) },
                        onOpenPlaylist = { id -> navController.navigate(VoidRoute.PlaylistDetail.create(id)) },
                        onRescanLibrary = { libraryViewModel.refreshLibrary() },
                        contentBottomPadding = contentBottom
                    )
                }

                composable(VoidRoute.Library.route) {
                    LibraryHubScreen(
                        activeTab = activeTab,
                        searchQuery = searchQuery,
                        sortOption = sortOption,
                        sortDirection = sortDirection,
                        isScanning = isScanning,
                        songs = filteredSongs,
                        albums = albums,
                        artists = artists,
                        folders = folders,
                        playlists = playlists,
                        genres = genres,
                        currentSongId = currentSong?.id,
                        isPlaying = isPlaying,
                        isSelectionMode = isSelectionMode,
                        selectedSongIds = selectedSongIds,
                        onSelectTab = { libraryViewModel.setActiveTab(it) },
                        onSearchChange = { libraryViewModel.updateSearchQuery(it) },
                        onSortChange = { libraryViewModel.setSortOption(it) },
                        onRescan = { libraryViewModel.refreshLibrary() },
                        onPlaySongs = { list, idx, shuffle ->
                            playerViewModel.playSongs(list, idx, shuffle)
                        },
                        onSongMoreClick = { optionSong = it },
                        onEnterSelection = { libraryViewModel.enterSelectionMode(it) },
                        onToggleSelectSong = { libraryViewModel.toggleSongSelection(it) },
                        onSelectAll = { libraryViewModel.selectAllFiltered() },
                        onClearSelection = { libraryViewModel.clearSelection() },
                        onBatchAddToPlaylist = {
                            val selected = libraryViewModel.getSelectedSongs().map { it.id }
                            if (selected.isNotEmpty()) pendingPlaylistSongIds = selected
                        },
                        onBatchAddToQueue = {
                            val selected = libraryViewModel.getSelectedSongs()
                            if (selected.isNotEmpty()) {
                                playerViewModel.addSongsToQueue(selected)
                                libraryViewModel.clearSelection()
                                scope.launch {
                                    snackbarHostState.showSnackbar("Added ${selected.size} tracks to queue")
                                }
                            }
                        },
                        onBatchDelete = {
                            val selected = libraryViewModel.getSelectedSongs()
                            if (selected.isNotEmpty()) pendingDeleteSongs = selected
                        },
                        onAlbumClick = { id -> navController.navigate(VoidRoute.AlbumDetail.create(id)) },
                        onArtistClick = { name -> navController.navigate(VoidRoute.ArtistDetail.create(name)) },
                        onFolderClick = { path -> navController.navigate(VoidRoute.FolderDetail.create(path)) },
                        onGenreClick = { name -> navController.navigate(VoidRoute.GenreDetail.create(name)) },
                        onPlaylistClick = { id -> navController.navigate(VoidRoute.PlaylistDetail.create(id)) },
                        onCreatePlaylist = { showCreatePlaylist = true },
                        onRenamePlaylist = { renamingPlaylist = it },
                        onDeletePlaylist = { deletingPlaylist = it },
                        onOpenRecentlyPlayed = { navController.navigate(VoidRoute.RecentlyPlayed.route) },
                        onOpenMostPlayed = { navController.navigate(VoidRoute.MostPlayed.route) },
                        onOpenFavorites = { navController.navigate(VoidRoute.Favorites.route) },
                        contentBottomPadding = contentBottom
                    )
                }

                composable(VoidRoute.Playlists.route) {
                    PlaylistsTabScreen(
                        playlists = playlists,
                        onPlaylistClick = { id -> navController.navigate(VoidRoute.PlaylistDetail.create(id)) },
                        onCreatePlaylist = { showCreatePlaylist = true },
                        onRenamePlaylist = { renamingPlaylist = it },
                        onDeletePlaylist = { deletingPlaylist = it },
                        onOpenRecentlyPlayed = { navController.navigate(VoidRoute.RecentlyPlayed.route) },
                        onOpenMostPlayed = { navController.navigate(VoidRoute.MostPlayed.route) },
                        onOpenFavorites = { navController.navigate(VoidRoute.Favorites.route) },
                        contentBottomPadding = contentBottom
                    )
                }

                composable(VoidRoute.Equalizer.route) {
                    EqualizerScreen(
                        state = eqState,
                        onToggleEnabled = { equalizerViewModel.setEnabled(it) },
                        onSelectPreset = { equalizerViewModel.selectPreset(it) },
                        onBandLevelChange = { idx, level -> equalizerViewModel.setBandLevel(idx, level) },
                        onBassBoostChange = { equalizerViewModel.setBassBoostStrength(it) },
                        onVirtualizerChange = { equalizerViewModel.setVirtualizerStrength(it) },
                        onResetFlat = { equalizerViewModel.resetFlat() },
                        contentBottomPadding = contentBottom
                    )
                }

                composable(VoidRoute.Settings.route) {
                    SettingsScreen(
                        settings = settings,
                        isScanning = isScanning,
                        hasNotificationPermission = hasNotifPermission,
                        hasVisualizerPermission = hasVisualizerPermission,
                        onSelectThemePreset = { settingsViewModel.setThemePreset(it) },
                        onSelectCustomAccent = { hex, enabled -> settingsViewModel.setCustomAccent(hex, enabled) },
                        onSetMinDuration = { settingsViewModel.setMinDurationSec(it) },
                        onSetGapless = { settingsViewModel.setGaplessPlayback(it) },
                        onSetCrossfade = { settingsViewModel.setCrossfadeDurationSec(it) },
                        onSetNoisyHandling = { settingsViewModel.setHandleAudioBecomingNoisy(it) },
                        onSetResumeOnLaunch = { settingsViewModel.setResumeOnLaunch(it) },
                        onSetVinylModeDefault = { settingsViewModel.setVinylModeDefault(it) },
                        onSetPhonkReactiveGlow = { settingsViewModel.setPhonkReactiveGlow(it) },
                        onSetShowNotification = { settingsViewModel.setShowPlaybackNotification(it) },
                        onSelectLanguage = { settingsViewModel.setAppLanguage(it) },
                        onRescanLibrary = { settingsViewModel.rescanLibrary() },
                        onOpenEqualizer = {
                            navController.navigate(VoidRoute.Equalizer.route) { launchSingleTop = true }
                        },
                        onRequestNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onRequestVisualizerPermission = {
                            visualizerPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        contentBottomPadding = contentBottom
                    )
                }

                composable(VoidRoute.NowPlaying.route) {
                    FullPlayerScreen(
                        song = currentSong,
                        isPlaying = isPlaying,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        shuffleEnabled = shuffleEnabled,
                        repeatMode = repeatMode,
                        playbackSpeed = playbackSpeed,
                        isFavorite = currentSong?.id in favoriteIds,
                        isVinylMode = isVinylMode,
                        phonkReactiveGlow = settings.phonkReactiveGlow,
                        accentColor = effectiveAccent,
                        lyrics = currentLyrics,
                        sleepTimerRemainingMs = sleepRemainingMs,
                        sleepAtEndOfTrack = sleepAtEndOfTrack,
                        hardwareWaveformBars = hardwareBars,
                        isHardwareVisualizerActive = isHardwareVisActive,
                        onCollapse = { navController.popBackStack() },
                        onTogglePlayPause = { playerViewModel.togglePlayPause() },
                        onSkipNext = { playerViewModel.skipNext() },
                        onSkipPrevious = { playerViewModel.skipPrevious() },
                        onSeekTo = { playerViewModel.seekTo(it) },
                        onToggleShuffle = { playerViewModel.toggleShuffle() },
                        onCycleRepeat = { playerViewModel.cycleRepeatMode() },
                        onToggleFavorite = { currentSong?.let { playerViewModel.toggleFavorite(it.id) } },
                        onToggleVinylMode = { playerViewModel.toggleVinylMode() },
                        onSetPlaybackSpeed = { playerViewModel.setPlaybackSpeed(it) },
                        onStartSleepTimer = { playerViewModel.startSleepTimerMinutes(it) },
                        onStartSleepEndOfTrack = { playerViewModel.startSleepAtEndOfTrack() },
                        onCancelSleepTimer = { playerViewModel.cancelSleepTimer() },
                        onOpenQueue = { showQueueSheet = true },
                        onOpenEqualizer = {
                            navController.navigate(VoidRoute.Equalizer.route) { launchSingleTop = true }
                        },
                        onInspectMetadata = { song ->
                            inspectedSong = song
                            libraryViewModel.inspectSongMetadata(song)
                        }
                    )
                }

                composable(
                    route = VoidRoute.AlbumDetail.route,
                    arguments = listOf(navArgument("albumId") { type = NavType.LongType })
                ) { entry ->
                    val albumId = entry.arguments?.getLong("albumId") ?: -1L
                    val album = albums.firstOrNull { it.id == albumId }
                    AlbumDetailScreen(
                        album = album,
                        currentSongId = currentSong?.id,
                        isPlaying = isPlaying,
                        onBack = { navController.popBackStack() },
                        onPlaySongs = { list, idx, shuffle -> playerViewModel.playSongs(list, idx, shuffle) },
                        onSongMoreClick = { optionSong = it },
                        contentBottomPadding = contentBottom
                    )
                }

                composable(
                    route = VoidRoute.ArtistDetail.route,
                    arguments = listOf(navArgument("artistName") { type = NavType.StringType })
                ) { entry ->
                    val artistName = Uri.decode(entry.arguments?.getString("artistName").orEmpty())
                    val artist = artists.firstOrNull { it.name == artistName }
                    ArtistDetailScreen(
                        artist = artist,
                        currentSongId = currentSong?.id,
                        isPlaying = isPlaying,
                        onBack = { navController.popBackStack() },
                        onPlaySongs = { list, idx, shuffle -> playerViewModel.playSongs(list, idx, shuffle) },
                        onSongMoreClick = { optionSong = it },
                        contentBottomPadding = contentBottom
                    )
                }

                composable(
                    route = VoidRoute.FolderDetail.route,
                    arguments = listOf(navArgument("folderPath") { type = NavType.StringType })
                ) { entry ->
                    val folderPath = Uri.decode(entry.arguments?.getString("folderPath").orEmpty())
                    val folder = folders.firstOrNull { it.path == folderPath }
                    FolderDetailScreen(
                        folder = folder,
                        currentSongId = currentSong?.id,
                        isPlaying = isPlaying,
                        onBack = { navController.popBackStack() },
                        onPlaySongs = { list, idx, shuffle -> playerViewModel.playSongs(list, idx, shuffle) },
                        onSongMoreClick = { optionSong = it },
                        contentBottomPadding = contentBottom
                    )
                }

                composable(
                    route = VoidRoute.GenreDetail.route,
                    arguments = listOf(navArgument("genreName") { type = NavType.StringType })
                ) { entry ->
                    val genreName = Uri.decode(entry.arguments?.getString("genreName").orEmpty())
                    val genre = genres.firstOrNull { it.name == genreName }
                    GenreDetailScreen(
                        genre = genre,
                        currentSongId = currentSong?.id,
                        isPlaying = isPlaying,
                        onBack = { navController.popBackStack() },
                        onPlaySongs = { list, idx, shuffle -> playerViewModel.playSongs(list, idx, shuffle) },
                        onSongMoreClick = { optionSong = it },
                        contentBottomPadding = contentBottom
                    )
                }

                composable(
                    route = VoidRoute.PlaylistDetail.route,
                    arguments = listOf(navArgument("playlistId") { type = NavType.LongType })
                ) { entry ->
                    val playlistId = entry.arguments?.getLong("playlistId") ?: -1L
                    val playlist by playlistViewModel.observePlaylist(playlistId).collectAsStateWithLifecycle(initialValue = null)
                    PlaylistDetailScreen(
                        playlist = playlist,
                        currentSongId = currentSong?.id,
                        isPlaying = isPlaying,
                        onBack = { navController.popBackStack() },
                        onPlaySongs = { list, idx, shuffle -> playerViewModel.playSongs(list, idx, shuffle) },
                        onRename = { renamingPlaylist = it },
                        onDelete = { deletingPlaylist = it },
                        onMoveSong = { id, ordered -> playlistViewModel.moveSongInPlaylist(id, ordered) },
                        onRemoveSong = { pId, sId -> playlistViewModel.removeSongFromPlaylist(pId, sId) },
                        onSongMoreClick = { optionSong = it },
                        contentBottomPadding = contentBottom
                    )
                }

                composable(VoidRoute.RecentlyPlayed.route) {
                    RecentlyPlayedScreen(
                        items = recentlyPlayed,
                        currentSongId = currentSong?.id,
                        isPlaying = isPlaying,
                        onBack = { navController.popBackStack() },
                        onPlaySongs = { list, idx, shuffle -> playerViewModel.playSongs(list, idx, shuffle) },
                        onSongMoreClick = { optionSong = it },
                        contentBottomPadding = contentBottom
                    )
                }

                composable(VoidRoute.MostPlayed.route) {
                    MostPlayedScreen(
                        items = mostPlayed,
                        currentSongId = currentSong?.id,
                        isPlaying = isPlaying,
                        onBack = { navController.popBackStack() },
                        onPlaySongs = { list, idx, shuffle -> playerViewModel.playSongs(list, idx, shuffle) },
                        onSongMoreClick = { optionSong = it },
                        contentBottomPadding = contentBottom
                    )
                }

                composable(VoidRoute.Favorites.route) {
                    FavoritesScreen(
                        songs = favoriteSongs,
                        currentSongId = currentSong?.id,
                        isPlaying = isPlaying,
                        onBack = { navController.popBackStack() },
                        onPlaySongs = { list, idx, shuffle -> playerViewModel.playSongs(list, idx, shuffle) },
                        onSongMoreClick = { optionSong = it },
                        contentBottomPadding = contentBottom
                    )
                }
            }
        }
    }

    // Track Options Bottom Sheet
    optionSong?.let { song ->
        SongOptionsSheet(
            song = song,
            isFavorite = song.id in favoriteIds,
            onDismiss = { optionSong = null },
            onPlayNext = {
                playerViewModel.playSongNext(song)
                scope.launch { snackbarHostState.showSnackbar("Playing \"${song.title}\" next") }
            },
            onAddToQueue = {
                playerViewModel.addToQueue(song)
                scope.launch { snackbarHostState.showSnackbar("Added \"${song.title}\" to queue") }
            },
            onAddToPlaylist = {
                pendingPlaylistSongIds = listOf(song.id)
            },
            onToggleFavorite = { playerViewModel.toggleFavorite(song.id) },
            onViewMetadata = {
                inspectedSong = song
                libraryViewModel.inspectSongMetadata(song)
            },
            onDeleteSong = {
                pendingDeleteSongs = listOf(song)
            }
        )
    }

    // Audio Metadata Dialog
    if (inspectedSong != null && inspectedMetadata != null) {
        MetadataInfoDialog(
            song = inspectedSong!!,
            metadata = inspectedMetadata!!,
            onDismiss = {
                inspectedSong = null
                libraryViewModel.clearInspectedMetadata()
            }
        )
    }

    // Add to Playlist Dialog
    pendingPlaylistSongIds?.let { songIds ->
        AddToPlaylistDialog(
            playlists = playlists,
            onDismiss = { pendingPlaylistSongIds = null },
            onSelectPlaylist = { playlistId ->
                playlistViewModel.addSongsToPlaylist(playlistId, songIds)
                libraryViewModel.clearSelection()
                scope.launch {
                    snackbarHostState.showSnackbar("Added ${songIds.size} track(s) to playlist")
                }
            },
            onCreateNewPlaylist = { newName ->
                playlistViewModel.createPlaylist(newName) { createdId ->
                    playlistViewModel.addSongsToPlaylist(createdId, songIds)
                    libraryViewModel.clearSelection()
                }
            }
        )
    }

    // Confirm Delete Audio File(s) Dialog
    pendingDeleteSongs?.let { targets ->
        ConfirmDeleteDialog(
            title = if (targets.size == 1) "Delete Track" else "Delete ${targets.size} Tracks",
            message = if (targets.size == 1) {
                "Permanently delete \"${targets.first().title}\" from your device storage?"
            } else {
                "Permanently delete ${targets.size} selected audio files from your device storage?"
            },
            confirmText = "Delete",
            onDismiss = { pendingDeleteSongs = null },
            onConfirm = { libraryViewModel.deleteSongs(targets) }
        )
    }

    if (showCreatePlaylist) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylist = false },
            onConfirm = { name -> playlistViewModel.createPlaylist(name) }
        )
    }

    renamingPlaylist?.let { playlist ->
        CreatePlaylistDialog(
            initialName = playlist.name,
            title = "Rename Playlist",
            confirmLabel = "Save",
            onDismiss = { renamingPlaylist = null },
            onConfirm = { newName -> playlistViewModel.renamePlaylist(playlist.id, newName) }
        )
    }

    deletingPlaylist?.let { playlist ->
        ConfirmDeleteDialog(
            title = "Delete Playlist",
            message = "Delete playlist \"${playlist.name}\"? Your audio files on storage will not be affected.",
            onDismiss = { deletingPlaylist = null },
            onConfirm = {
                playlistViewModel.deletePlaylist(playlist.id)
                if (currentRoute?.startsWith("playlist/") == true) {
                    navController.popBackStack()
                }
            }
        )
    }

    if (showQueueSheet) {
        QueueSheet(
            queue = queue,
            currentIndex = currentIndex,
            onDismiss = { showQueueSheet = false },
            onJumpToIndex = { playerViewModel.jumpToQueueIndex(it) },
            onMoveItem = { from, to -> playerViewModel.moveQueueItem(from, to) },
            onRemoveItem = { playerViewModel.removeFromQueue(it) }
        )
    }
}
