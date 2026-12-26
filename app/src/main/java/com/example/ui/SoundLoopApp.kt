package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlin.math.sqrt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.CrashReportStore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.Track
import com.example.data.repository.authStateFlow
import com.example.ui.components.AllSingersDirectoryBottomSheet
import com.example.ui.components.AllSongsVaultBottomSheet
import com.example.ui.components.AudioOutputBottomSheet
import com.example.ui.components.ConnectedAccountsSheet
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.EqualizerBottomSheet
import com.example.ui.components.ExtensionCenterBottomSheet
import com.example.ui.components.FrostedGlassSurface
import com.example.ui.components.FullPlayerOverlay
import com.example.ui.components.ImportSpotifyPlaylistDialog
import com.example.ui.components.ListenTogetherBottomSheet
import com.example.ui.components.LiveTvPortalOverlay
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.PlaylistPickerDialog
import com.example.ui.components.QueueBottomSheet
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.components.SingerSongsBottomSheet
import com.example.ui.components.SleepTimerBottomSheet
import com.example.ui.components.StartupSplashLoader
import com.example.ui.components.StartupStorageSetupDialog
import com.example.ui.components.TrackOptionsBottomSheet
import com.example.ui.components.VideoDownloadDestinationSheet
import com.example.ui.components.WorldVideosOverlay
import com.example.ui.components.settings.PomodoroFocusDialog
import com.example.ui.components.settings.ProSettings2000BottomSheet
import com.example.ui.components.settings.SmartPlaylistsAndToolsDialog
import com.example.ui.components.settings.StatsAndWrappedDialog
import com.example.ui.components.settings.TrackEditorDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.SoundLoopTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable object HomeRoute
@Serializable object SearchRoute
@Serializable object LibraryRoute
@Serializable object StudioRoute

private data class NavTab<T : Any>(
    val route: T,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navTabs = listOf(
    NavTab(HomeRoute, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavTab(SearchRoute, "Search", Icons.Filled.Search, Icons.Outlined.Search, "nav_search"),
    NavTab(LibraryRoute, "Library", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library"),
    NavTab(StudioRoute, "Studio", Icons.Filled.Equalizer, Icons.Outlined.Equalizer, "nav_studio")
)

private val compactDockTabs = listOf(
    NavTab(HomeRoute, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavTab(LibraryRoute, "Library", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library"),
    NavTab(StudioRoute, "Studio", Icons.Filled.Equalizer, Icons.Outlined.Equalizer, "nav_studio")
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SoundLoopApp(viewModel: SoundLoopViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val audioOutputState by viewModel.audioOutputState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val glassEnabled = state.preferences.frostedGlassEnabled
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> viewModel.onAppBackgroundStateChanged(true)
                Lifecycle.Event.ON_START -> viewModel.onAppBackgroundStateChanged(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var askedNotifOnce by remember { mutableStateOf(false) }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )

    fun maybeRequestMediaNotificationPermission() {
        if (!askedNotifOnce && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            askedNotifOnce = true
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    fun playWithPermissionCheck(track: Track, queue: List<Track>) {
        maybeRequestMediaNotificationPermission()
        viewModel.playTrack(track, queue)
    }

    fun shareTrack(track: Track) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "Listening to \"${track.title}\" by ${track.artist} on SoundLoop"
            )
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, "Share song"))
        }
    }

    fun shareLyricCard(track: Track, lyricQuote: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "\"$lyricQuote\"\n— ${track.title} by ${track.artist} (SoundLoop)"
            )
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, "Share lyric"))
        }
    }

    var isFullPlayerOpen by rememberSaveable { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showAudioOutputSheet by remember { mutableStateOf(false) }
    var showConnectedAccountsSheet by remember { mutableStateOf(false) }
    val sharedAccountsStore = remember(context) { com.example.data.remote.ConnectedAccountsStore(context) }
    val sharedStorageStore = remember(context) { com.example.data.remote.VideoStorageStore(context) }
    var showStorageSetupDialog by remember { mutableStateOf(false) }
    var showVideoStorageSheet by remember { mutableStateOf(false) }
    val launchFolderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flags)
            }
            sharedStorageStore.saveCustomFolder(uri)
            showStorageSetupDialog = false
            android.widget.Toast.makeText(
                context,
                "Video folder saved: ${sharedStorageStore.customFolderLabel ?: "Selected folder"}",
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
        maybeRequestMediaNotificationPermission()
    }
    var showImportSpotifyDialog by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showPro2000SettingsSheet by remember { mutableStateOf(false) }
    var showExtensionSheet by remember { mutableStateOf(false) }
    var showAllSongsVault by remember { mutableStateOf(false) }
    var showAllSingersSheet by remember { mutableStateOf(false) }
    var showGroupListenSheet by remember { mutableStateOf(false) }
    var showStatsDialog by remember { mutableStateOf(false) }
    var showPomodoroDialog by remember { mutableStateOf(false) }
    var showSmartToolsDialog by remember { mutableStateOf(false) }
    var editingTrack by remember { mutableStateOf<Track?>(null) }
    var showTrackEditor by remember { mutableStateOf(false) }
    var optionsTrack by remember { mutableStateOf<Track?>(null) }
    var playlistPickerTrack by remember { mutableStateOf<Track?>(null) }
    var showCreatePlaylistForPicker by remember { mutableStateOf(false) }
    var showLiveTvPortal by remember { mutableStateOf(false) }
    var showWorldVideosPortal by remember { mutableStateOf(false) }
    var pendingCrashReport by remember { mutableStateOf(CrashReportStore.readPendingReport(context)) }

    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val prefs = state.preferences

    // Hardware Keep-Screen-On while Full Player / Car Mode / Playback active
    DisposableEffect(prefs.keepScreenOnPlayer, prefs.carModeLargeControls, isFullPlayerOpen, state.playback.isPlaying) {
        val window = (view.context as? Activity)?.window
        val keepAwake = (prefs.keepScreenOnPlayer || prefs.carModeLargeControls) &&
            (isFullPlayerOpen || state.playback.isPlaying)
        if (keepAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Real Accelerometer Shake-to-Skip listener
    DisposableEffect(prefs.shakeToSkipEnabled, prefs.shakeSensitivity, state.playback.isPlaying) {
        if (!prefs.shakeToSkipEnabled) {
            onDispose { }
        } else {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            var lastShakeMs = 0L
            val thresholdG = (2.9f - prefs.shakeSensitivity).coerceIn(1.3f, 2.8f)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    if (!state.playback.isPlaying) return
                    val gx = event.values[0] / SensorManager.GRAVITY_EARTH
                    val gy = event.values[1] / SensorManager.GRAVITY_EARTH
                    val gz = event.values[2] / SensorManager.GRAVITY_EARTH
                    val gForce = sqrt(gx * gx + gy * gy + gz * gz)
                    if (gForce > thresholdG) {
                        val now = System.currentTimeMillis()
                        if (now - lastShakeMs > 1800L) {
                            lastShakeMs = now
                            viewModel.skipNext()
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            if (accel != null) {
                sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
            }
            onDispose {
                sensorManager?.unregisterListener(listener)
            }
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val firebaseAuth = remember { runCatching { Firebase.auth }.getOrNull() }
    val currentUser by remember(firebaseAuth) {
        firebaseAuth?.authStateFlow() ?: flowOf(null)
    }.collectAsStateWithLifecycle(initialValue = firebaseAuth?.currentUser)
    var activeGroupRoomCode by remember { mutableStateOf<String?>(null) }
    var activeGroupMemberCount by remember { mutableStateOf(0) }
    var lastAppliedRoomCode by remember { mutableStateOf<String?>(null) }
    var lastAppliedSyncVersion by remember { mutableLongStateOf(0L) }

    val signedInUser = currentUser
    if (signedInUser != null) {
        key(signedInUser.uid) {
            val groupVm: GroupListenViewModel = viewModel(
                key = signedInUser.uid,
                factory = GroupListenViewModel.Factory
            )
            val groupState by groupVm.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(groupState.activeRoomCode, groupState.activeRoom?.memberCount) {
                activeGroupRoomCode = groupState.activeRoomCode
                activeGroupMemberCount = groupState.activeRoom?.memberCount ?: 0
                if (groupState.activeRoomCode == null) {
                    lastAppliedRoomCode = null
                    lastAppliedSyncVersion = 0L
                }
            }

            DisposableEffect(groupVm, viewModel) {
                viewModel.setOnLocalPlaybackSyncListener { track, posMs, playing ->
                    groupVm.syncPlaybackToRoom(track, posMs, playing)
                }
                onDispose {
                    viewModel.setOnLocalPlaybackSyncListener(null)
                }
            }

            LaunchedEffect(
                groupState.activeRoom?.roomCode,
                groupState.activeRoom?.syncVersion,
                groupState.activeRoom?.playingNow,
                groupState.activeRoom?.activeTrackId
            ) {
                val room = groupState.activeRoom ?: return@LaunchedEffect
                val isFreshRoomJoin = room.roomCode != lastAppliedRoomCode
                val isRemoteAdvance = room.syncVersion > maxOf(lastAppliedSyncVersion, groupVm.lastSelfPushedSyncVersion)
                if ((isFreshRoomJoin || isRemoteAdvance) && room.activeTrackStreamUrl.startsWith("http")) {
                    val syncedTrack = room.toTrack()
                    if (syncedTrack != null) {
                        lastAppliedRoomCode = room.roomCode
                        lastAppliedSyncVersion = room.syncVersion
                        if (!isFreshRoomJoin || room.lastChangedByUid != signedInUser.uid) {
                            viewModel.applyRemoteSyncedPlayback(
                                track = syncedTrack,
                                positionMs = room.playbackPositionMs,
                                shouldPlay = room.playingNow
                            )
                            if (room.lastChangedByUid != signedInUser.uid) {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(
                                        "${room.lastChangedByName} synced \"${syncedTrack.title}\""
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        LaunchedEffect(Unit) {
            activeGroupRoomCode = null
            activeGroupMemberCount = 0
            lastAppliedRoomCode = null
            lastAppliedSyncVersion = 0L
            viewModel.setOnLocalPlaybackSyncListener(null)
        }
    }

    val hasBlockingOverlay = showEqualizerSheet || showAudioOutputSheet || showConnectedAccountsSheet || showImportSpotifyDialog ||
        showQueueSheet || showSleepTimerSheet ||
        showSettingsSheet || showExtensionSheet || showAllSongsVault || showAllSingersSheet ||
        showGroupListenSheet || showStatsDialog || showPomodoroDialog || showSmartToolsDialog ||
        showTrackEditor || showPro2000SettingsSheet || showLiveTvPortal || showWorldVideosPortal ||
        state.selectedSingerName != null ||
        optionsTrack != null || playlistPickerTrack != null || showCreatePlaylistForPicker

    if (isFullPlayerOpen && !hasBlockingOverlay) {
        BackHandler {
            isFullPlayerOpen = false
        }
    }

    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(state.isReady) {
        if (state.isReady) {
            delay(450L)
            showSplash = false
        }
    }
    LaunchedEffect(Unit) {
        delay(1300L)
        showSplash = false
    }
    LaunchedEffect(showSplash) {
        if (!showSplash && !sharedStorageStore.hasCompletedLaunchPrompt) {
            delay(250L)
            showStorageSetupDialog = true
        }
    }

    SoundLoopTheme(
        darkTheme = state.preferences.darkTheme,
        dynamicColor = state.preferences.dynamicColor,
        accentColor = state.preferences.accentColor.color
    ) {
        val wallpaperTheme = state.preferences.liveWallpaperTheme
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentDest = backStackEntry?.destination

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (prefs.darkTheme) {
                        Modifier.background(Color.Black)
                    } else {
                        Modifier.background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    wallpaperTheme.topColor,
                                    wallpaperTheme.midColor,
                                    wallpaperTheme.bottomColor
                                )
                            )
                        )
                    }
                )
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 600.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .navigationBarsPadding()
                                .padding(bottom = if (state.playback.currentTrack != null) 148.dp else 82.dp)
                        )
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (isWideScreen) {
                            NavigationRail(
                                containerColor = if (glassEnabled) Color.Black.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ) {
                                Spacer(modifier = Modifier.weight(1f))
                                navTabs.forEach { tab ->
                                    val selected = currentDest?.hasRoute(tab.route::class) == true
                                    val isHomeTab = tab.route == HomeRoute
                                    val isLibraryTab = tab.route == LibraryRoute
                                    if (isHomeTab || isLibraryTab) {
                                        val railBg = if (selected) EmeraldPulse.copy(alpha = 0.2f) else Color.Transparent
                                        val railTint = if (selected) EmeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier
                                                .padding(vertical = 4.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .combinedClickable(
                                                    onClick = {
                                                        navController.navigate(tab.route) {
                                                            popUpTo(navController.graph.findStartDestination().id) {
                                                                saveState = true
                                                            }
                                                            launchSingleTop = true
                                                            restoreState = true
                                                        }
                                                    },
                                                    onLongClick = {
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        if (isHomeTab) showLiveTvPortal = true
                                                        else showWorldVideosPortal = true
                                                    },
                                                    onLongClickLabel = if (isHomeTab) "Open Worldwide Live HD TV" else "Open Worldwide HD Videos"
                                                )
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                                .testTag(tab.testTag)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(railBg)
                                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label,
                                                    tint = railTint
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = railTint
                                            )
                                        }
                                    } else {
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = {
                                                navController.navigate(tab.route) {
                                                    popUpTo(navController.graph.findStartDestination().id) {
                                                        saveState = true
                                                    }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label) },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = EmeraldPulse,
                                                selectedTextColor = EmeraldPulse,
                                                indicatorColor = EmeraldPulse.copy(alpha = 0.2f),
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            NavHost(
                                navController = navController,
                                startDestination = HomeRoute,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable<HomeRoute> {
                                    HomeScreen(
                                        state = state,
                                        onSelectGenre = viewModel::selectGenre,
                                        onPlayTrack = ::playWithPermissionCheck,
                                        onShuffleAll = {
                                            maybeRequestMediaNotificationPermission()
                                            viewModel.shuffleAll()
                                        },
                                        onPlayPlaylist = { pl ->
                                            maybeRequestMediaNotificationPermission()
                                            viewModel.playPlaylist(pl)
                                        },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onDownloadClick = { track ->
                                            if (track.isDownloaded) viewModel.removeDownload(track)
                                            else viewModel.downloadTrack(track)
                                        },
                                        onTrackMoreClick = { optionsTrack = it },
                                        onOpenEqualizer = { showEqualizerSheet = true },
                                        onOpenSleepTimer = { showSleepTimerSheet = true },
                                        onOpenSettings = { showSettingsSheet = true },
                                        onDisableOfflineMode = { viewModel.setOfflineMode(false) },
                                        onRefreshCharts = viewModel::refreshGlobalCharts,
                                        onRefreshSelectedGenre = viewModel::refreshSelectedGenre,
                                        onRetryLoadCatalog = viewModel::retryLoadVocalCatalog,
                                        onPlayRadioStation = { station ->
                                            maybeRequestMediaNotificationPermission()
                                            viewModel.playRadioStation(station)
                                        },
                                        onSelectRadioTag = viewModel::loadRadioByTag,
                                        onOpenExtensions = { showExtensionSheet = true },
                                        onLoadMoreSongs = viewModel::loadMoreSongsForCurrentGenre,
                                        onLoadMegaBatch = viewModel::loadMegaSongsBatch,
                                        onOpenAllSongsVault = { showAllSongsVault = true },
                                        onSearchQueryChange = viewModel::updateSearchQuery,
                                        onLoadMoreSearchResults = viewModel::loadMoreSearchResults,
                                        onOpenGroupListen = { showGroupListenSheet = true },
                                        onLoadHindiBatch = viewModel::loadHindiMegaBatch,
                                        onToggleHindiAutoSync = viewModel::toggleHindiAutoSync,
                                        onOpenAllSingers = { showAllSingersSheet = true },
                                        onSelectSinger = { singerName ->
                                            showAllSingersSheet = false
                                            viewModel.openSingerSongs(singerName)
                                        },
                                        onOpenLiveTv = { showLiveTvPortal = true },
                                        onRefreshPlatformTrending = viewModel::refreshPlatformTrending,
                                        onOpenCuratedSpotifyPlaylist = {
                                            maybeRequestMediaNotificationPermission()
                                            viewModel.openCuratedSpotifyPlaylist(it)
                                        },
                                        onOpenImportSpotifyDialog = { showImportSpotifyDialog = true },
                                        activeGroupRoomCode = activeGroupRoomCode,
                                        activeGroupMemberCount = activeGroupMemberCount
                                    )
                                }

                                composable<SearchRoute> {
                                    SearchScreen(
                                        state = state,
                                        onQueryChange = viewModel::updateSearchQuery,
                                        onPlayTrack = ::playWithPermissionCheck,
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onDownloadClick = { track ->
                                            if (track.isDownloaded) viewModel.removeDownload(track)
                                            else viewModel.downloadTrack(track)
                                        },
                                        onTrackMoreClick = { optionsTrack = it },
                                        onOpenSettings = { showSettingsSheet = true },
                                        onLoadMoreResults = viewModel::loadMoreSearchResults
                                    )
                                }

                                composable<LibraryRoute> {
                                    LibraryScreen(
                                        state = state,
                                        onPlayTrack = ::playWithPermissionCheck,
                                        onPlayPlaylist = { pl, shuffle ->
                                            maybeRequestMediaNotificationPermission()
                                            viewModel.playPlaylist(pl, shuffle)
                                        },
                                        onCreatePlaylist = viewModel::createPlaylist,
                                        onDeletePlaylist = viewModel::deletePlaylist,
                                        onRemoveFromPlaylist = viewModel::removeTrackFromPlaylist,
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onDownloadClick = { track ->
                                            if (track.isDownloaded) viewModel.removeDownload(track)
                                            else viewModel.downloadTrack(track)
                                        },
                                        onDownloadAllLiked = viewModel::downloadAllLiked,
                                        onOfflineModeChange = viewModel::setOfflineMode,
                                        onImportLocalUris = viewModel::importLocalAudio,
                                        onTrackMoreClick = { optionsTrack = it },
                                        onOpenSettings = { showSettingsSheet = true },
                                        onSearchQueryChange = viewModel::updateSearchQuery,
                                        onOpenAllSongsVault = { showAllSongsVault = true },
                                        onLoadMegaBatch = viewModel::loadMegaSongsBatch,
                                        onLoadMoreSearchResults = viewModel::loadMoreSearchResults,
                                        onOpenCuratedSpotifyPlaylist = {
                                            maybeRequestMediaNotificationPermission()
                                            viewModel.openCuratedSpotifyPlaylist(it)
                                        },
                                        onOpenImportSpotifyDialog = { showImportSpotifyDialog = true }
                                    )
                                }

                                composable<StudioRoute> {
                                    StudioScreen(
                                        state = state,
                                        onOpenEqualizer = { showEqualizerSheet = true },
                                        onToggleEq = viewModel::setEqEnabled,
                                        onSelectEqPreset = viewModel::setEqPreset,
                                        onSelectQuality = viewModel::setAudioQuality,
                                        onCrossfadeChange = viewModel::setCrossfadeSeconds,
                                        onSpeedChange = viewModel::setPlaybackSpeed,
                                        onPitchChange = viewModel::setPitchSemitones,
                                        onReverbPresetChange = viewModel::setReverbPreset,
                                        onOpenSleepTimer = { showSleepTimerSheet = true },
                                        onOfflineModeChange = viewModel::setOfflineMode,
                                        onWifiOnlyChange = viewModel::setWifiOnlyDownload,
                                        onDarkThemeChange = viewModel::setDarkTheme,
                                        onDynamicColorChange = viewModel::setDynamicColor,
                                        onFrostedGlassChange = viewModel::setFrostedGlassEnabled,
                                        onHiResClarityChange = viewModel::setHiResClarityEnabled,
                                        onOpenSettings = { showSettingsSheet = true },
                                        onLofiFilterChange = viewModel::setLofiFilterEnabled,
                                        onSpatial8dChange = viewModel::setSpatial8dEnabled,
                                        onNeuralHarmonicEnhancerChange = viewModel::setNeuralHarmonicEnhancer,
                                        onSolfeggio432HzChange = viewModel::setSolfeggio432Hz,
                                        onMonoDownmixChange = viewModel::setMonoDownmixEnabled,
                                        onPreampGainChange = viewModel::setPreampGainMb,
                                        onChannelBalanceChange = viewModel::setChannelBalance,
                                        onOpenStats = { showStatsDialog = true },
                                        onOpenPomodoro = { showPomodoroDialog = true },
                                        onOpenAudioOutput = { showAudioOutputSheet = true },
                                        audioOutputDeviceName = audioOutputState.activeDeviceName
                                    )
                                }
                            }

                            if (isWideScreen && state.playback.currentTrack != null) {
                                MiniPlayerBar(
                                    playback = state.playback,
                                    progressState = viewModel.playbackProgress,
                                    glassEnabled = glassEnabled,
                                    onExpand = { isFullPlayerOpen = true },
                                    onTogglePlayPause = viewModel::togglePlayPause,
                                    onNext = viewModel::skipNext,
                                    onToggleFavorite = {
                                        state.playback.currentTrack?.let(viewModel::toggleFavorite)
                                    },
                                    progressStyle = prefs.miniPlayerProgressStyle,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .navigationBarsPadding()
                                )
                            } else if (!isWideScreen) {
                                // Floating Frosted Smoked-Glass MiniPlayer & Bottom Navigation Dock
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    if (prefs.darkTheme) Color.Black.copy(alpha = 0.56f) else Color.Black.copy(alpha = 0.12f),
                                                    if (prefs.darkTheme) Color.Black.copy(alpha = 0.88f) else Color.Black.copy(alpha = 0.24f)
                                                )
                                            )
                                        )
                                        .navigationBarsPadding()
                                ) {
                                    if (state.playback.currentTrack != null) {
                                        MiniPlayerBar(
                                            playback = state.playback,
                                            progressState = viewModel.playbackProgress,
                                            glassEnabled = glassEnabled,
                                            onExpand = { isFullPlayerOpen = true },
                                            onTogglePlayPause = viewModel::togglePlayPause,
                                            onNext = viewModel::skipNext,
                                            onToggleFavorite = {
                                                state.playback.currentTrack?.let(viewModel::toggleFavorite)
                                            },
                                            progressStyle = prefs.miniPlayerProgressStyle
                                        )
                                    }
                                    val navPillShape = RoundedCornerShape(32.dp)
                                    val searchSelected = currentDest?.hasRoute(SearchRoute::class) == true
                                    val dockBrush = if (prefs.darkTheme) {
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0xFF282B36).copy(alpha = 0.72f),
                                                Color(0xFF14161D).copy(alpha = 0.84f)
                                            )
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                                                MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.94f)
                                            )
                                        )
                                    }
                                    val dockBorderBrush = if (prefs.darkTheme) {
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.32f),
                                                Color.White.copy(alpha = 0.12f),
                                                Color.White.copy(alpha = 0.08f)
                                            )
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.90f),
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)
                                            )
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(navPillShape)
                                                .background(dockBrush)
                                                .border(width = 0.95.dp, brush = dockBorderBrush, shape = navPillShape)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(62.dp)
                                                    .padding(horizontal = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                compactDockTabs.forEach { tab ->
                                                    val selected = currentDest?.hasRoute(tab.route::class) == true
                                                    val itemColor = if (selected) {
                                                        if (prefs.darkTheme) Color.White else MaterialTheme.colorScheme.primary
                                                    } else {
                                                        if (prefs.darkTheme) Color.White.copy(alpha = 0.66f) else MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                    val activePillColor = if (selected) {
                                                        if (prefs.darkTheme) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                                    } else {
                                                        Color.Transparent
                                                    }
                                                    val isHomeTab = tab.route == HomeRoute
                                                    val isLibraryTab = tab.route == LibraryRoute
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight()
                                                            .padding(vertical = 5.dp, horizontal = 2.dp)
                                                            .clip(RoundedCornerShape(26.dp))
                                                            .background(activePillColor)
                                                            .combinedClickable(
                                                                onClick = {
                                                                    navController.navigate(tab.route) {
                                                                        popUpTo(navController.graph.findStartDestination().id) {
                                                                            saveState = true
                                                                        }
                                                                        launchSingleTop = true
                                                                        restoreState = true
                                                                    }
                                                                },
                                                                onLongClick = when {
                                                                    isHomeTab -> {
                                                                        {
                                                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                            showLiveTvPortal = true
                                                                        }
                                                                    }
                                                                    isLibraryTab -> {
                                                                        {
                                                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                            showWorldVideosPortal = true
                                                                        }
                                                                    }
                                                                    else -> null
                                                                },
                                                                onLongClickLabel = when {
                                                                    isHomeTab -> "Open Worldwide Live HD TV"
                                                                    isLibraryTab -> "Open Worldwide HD Videos"
                                                                    else -> null
                                                                }
                                                            )
                                                            .testTag(tab.testTag),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Column(
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                                contentDescription = tab.label,
                                                                tint = itemColor,
                                                                modifier = Modifier.size(21.dp)
                                                            )
                                                            Spacer(modifier = Modifier.height(2.dp))
                                                            Text(
                                                                text = tab.label,
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontSize = 11.sp,
                                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                                                ),
                                                                color = itemColor,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(62.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (searchSelected) {
                                                        if (prefs.darkTheme) {
                                                            Brush.verticalGradient(listOf(Color(0xFF2D3342), Color(0xFF1F2430)))
                                                        } else {
                                                            Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primaryContainer))
                                                        }
                                                    } else dockBrush
                                                )
                                                .border(
                                                    width = if (searchSelected) 1.2.dp else 0.95.dp,
                                                    brush = if (searchSelected && prefs.darkTheme) {
                                                        Brush.verticalGradient(
                                                            listOf(
                                                                Color.White.copy(alpha = 0.44f),
                                                                Color.White.copy(alpha = 0.16f)
                                                            )
                                                        )
                                                    } else {
                                                        dockBorderBrush
                                                    },
                                                    shape = CircleShape
                                                )
                                                .clickable {
                                                    navController.navigate(SearchRoute) {
                                                        popUpTo(navController.graph.findStartDestination().id) {
                                                            saveState = true
                                                        }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                }
                                                .testTag("nav_search"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (searchSelected) Icons.Filled.Search else Icons.Outlined.Search,
                                                contentDescription = "Search",
                                                tint = if (searchSelected) {
                                                    if (prefs.darkTheme) Color.White else MaterialTheme.colorScheme.primary
                                                } else {
                                                    if (prefs.darkTheme) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Full-Screen Now Playing Sheet (100% opaque Surface to prevent any bleed-through)
            AnimatedVisibility(
                visible = isFullPlayerOpen && state.playback.currentTrack != null,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                val curTrack = state.playback.currentTrack
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = when {
                        prefs.amoledPureBlackBg && prefs.darkTheme -> Color.Black
                        prefs.darkTheme -> Color(0xFF07090E)
                        else -> Color(0xFFF3F6FB)
                    }
                ) {
                    FullPlayerOverlay(
                        playback = state.playback,
                        progressState = viewModel.playbackProgress,
                        downloadProgress = curTrack?.let { state.downloadProgress[it.id] },
                        glassEnabled = glassEnabled,
                        isFetchingLyrics = state.isFetchingLyrics,
                        onToggleGlass = viewModel::setFrostedGlassEnabled,
                        onRefreshLyrics = viewModel::refreshLyricsForCurrentTrack,
                        onDismiss = {
                            isFullPlayerOpen = false
                        },
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onSeek = viewModel::seekTo,
                        onPrev = viewModel::skipPrevious,
                        onNext = viewModel::skipNext,
                        onToggleShuffle = viewModel::toggleShuffle,
                        onCycleRepeat = viewModel::cycleRepeatMode,
                        onToggleFavorite = { curTrack?.let(viewModel::toggleFavorite) },
                        onDownloadToggle = {
                            curTrack?.let { t ->
                                if (t.isDownloaded) viewModel.removeDownload(t)
                                else viewModel.downloadTrack(t)
                            }
                        },
                        onOpenEqualizer = { showEqualizerSheet = true },
                        onOpenQueue = { showQueueSheet = true },
                        onOpenSleepTimer = { showSleepTimerSheet = true },
                        onOpenAddToPlaylist = { playlistPickerTrack = curTrack },
                        onSpeedChange = viewModel::setPlaybackSpeed,
                        onPitchChange = viewModel::setPitchSemitones,
                        onSetLoopA = viewModel::setAbLoopA,
                        onSetLoopB = viewModel::setAbLoopB,
                        onClearLoop = viewModel::clearAbLoop,
                        onShareTrack = ::shareTrack,
                        onShareLyricCard = ::shareLyricCard,
                        preferences = state.preferences,
                        onSeekRelative = viewModel::seekRelativeSeconds,
                        onToggleLofi = viewModel::setLofiFilterEnabled,
                        onToggleSpatial8d = viewModel::setSpatial8dEnabled,
                        onEditTrackLyrics = { trackToEdit ->
                            editingTrack = trackToEdit
                            showTrackEditor = true
                        },
                        onCopyLyrics = { lyricText ->
                            clipboard.setText(AnnotatedString(lyricText))
                            coroutineScope.launch { snackbarHostState.showSnackbar("Lyrics copied to clipboard") }
                        },
                        onToggleFrostedBackdrop = viewModel::setNowPlayingFrostedBackdrop,
                        onPauseAudioForVideo = viewModel::pauseForLiveTv,
                        onToggleSongVideoMode = viewModel::setSongVideoModeAllowed,
                        audioOutputState = audioOutputState,
                        onOpenAudioOutput = { showAudioOutputSheet = true },
                        volumeFraction = if (prefs.inAppVolumeControl) prefs.inAppVolume else viewModel.getActiveVolumeFraction(),
                        onVolumeChange = viewModel::setActiveVolumeFraction
                    )
                }
            }

            // Bottom Sheets & Dialogs
            if (showSettingsSheet) {
                SettingsBottomSheet(
                    state = state,
                    onDismiss = { showSettingsSheet = false },
                    onOpenFullEqualizer = { showEqualizerSheet = true },
                    onToggleEq = viewModel::setEqEnabled,
                    onSelectEqPreset = viewModel::setEqPreset,
                    onChangeBassBoost = viewModel::setBassBoost,
                    onChangeVirtualizer = viewModel::setVirtualizer,
                    onReverbPresetChange = viewModel::setReverbPreset,
                    onSelectQuality = viewModel::setAudioQuality,
                    onSelectSmoothnessMode = viewModel::setSmoothnessMode,
                    onSelectSoundProfile = viewModel::applySoundProfile,
                    onSoftFadeChange = viewModel::setSoftFadeEnabled,
                    onVolumeLevelingChange = viewModel::setVolumeLevelingEnabled,
                    onSkipSilenceChange = viewModel::setSkipSilenceEnabled,
                    onMasterTrimChange = viewModel::setMasterOutputTrim,
                    onHiResClarityChange = viewModel::setHiResClarityEnabled,
                    onCrossfadeChange = viewModel::setCrossfadeSeconds,
                    onSpeedChange = viewModel::setPlaybackSpeed,
                    onPitchChange = viewModel::setPitchSemitones,
                    onOpenSleepTimer = { showSleepTimerSheet = true },
                    onOfflineModeChange = viewModel::setOfflineMode,
                    onWifiOnlyChange = viewModel::setWifiOnlyDownload,
                    onDarkThemeChange = viewModel::setDarkTheme,
                    onDynamicColorChange = viewModel::setDynamicColor,
                    onFrostedGlassChange = viewModel::setFrostedGlassEnabled,
                    onNowPlayingFrostedBackdropChange = viewModel::setNowPlayingFrostedBackdrop,
                    onSongVideoModeAllowedChange = viewModel::setSongVideoModeAllowed,
                    onSelectLiveWallpaper = viewModel::setLiveWallpaperTheme,
                    onRefreshCatalog = viewModel::retryLoadVocalCatalog,
                    onOpenExtensionCenter = { showExtensionSheet = true },
                    onSelectAccentColor = viewModel::setAccentColor,
                    onSelectPlayerDeckStyle = viewModel::setPlayerDeckStyle,
                    onSelectVisualizerPattern = viewModel::setVisualizerPattern,
                    onToggleNightcore = viewModel::setNightcoreEnabled,
                    onToggleSlowedReverb = viewModel::setSlowedReverbEnabled,
                    activeGroupRoomCode = activeGroupRoomCode,
                    activeGroupMemberCount = activeGroupMemberCount,
                    onOpenGroupListen = { showGroupListenSheet = true },
                    onClearCache = viewModel::clearUnusedCloudCache,
                    sleepTimerRemainingSec = viewModel.playbackProgress.value.sleepTimerRemainingSec,
                    onAmoledPureBlackChange = viewModel::setAmoledPureBlackBg,
                    onSelectArtworkCornerStyle = viewModel::setArtworkCornerStyle,
                    onSelectMiniProgressStyle = viewModel::setMiniPlayerProgressStyle,
                    onPlayPauseFadeMsChange = viewModel::setPlayPauseFadeMs,
                    onSelectCrossfadeCurve = viewModel::setCrossfadeCurve,
                    onSelectLimiterPreset = viewModel::setLimiterPreset,
                    onPreservePitchChange = viewModel::setPreservePitchEnabled,
                    onLofiFilterChange = viewModel::setLofiFilterEnabled,
                    onSpatial8dChange = viewModel::setSpatial8dEnabled,
                    onNeuralHarmonicEnhancerChange = viewModel::setNeuralHarmonicEnhancer,
                    onSolfeggio432HzChange = viewModel::setSolfeggio432Hz,
                    onPreampGainChange = viewModel::setPreampGainMb,
                    onChannelBalanceChange = viewModel::setChannelBalance,
                    onMonoDownmixChange = viewModel::setMonoDownmixEnabled,
                    onGaplessChange = viewModel::setGaplessPlaybackEnabled,
                    onHeadsetUnplugPauseChange = viewModel::setPauseOnHeadsetUnplug,
                    onAudioFocusLossPauseChange = viewModel::setPauseOnAudioFocusLoss,
                    onAutoPlayRelatedChange = viewModel::setAutoPlayRelatedEnabled,
                    onFadeOutOnSleepChange = viewModel::setFadeOutOnSleepEnabled,
                    onSeekStepSecondsChange = viewModel::setSeekStepSeconds,
                    onReplayThresholdChange = viewModel::setReplayThresholdSeconds,
                    onAutoResumeChange = viewModel::setAutoResumeLastTrack,
                    onShakeToSkipChange = viewModel::setShakeToSkipEnabled,
                    onShakeSensitivityChange = viewModel::setShakeSensitivity,
                    onKeepScreenOnChange = viewModel::setKeepScreenOnPlayer,
                    onCarModeChange = viewModel::setCarModeLargeControls,
                    onDoubleTapSeekChange = viewModel::setDoubleTapSeekEnabled,
                    onSwipeArtworkSkipChange = viewModel::setSwipeArtworkToSkip,
                    onShowSeekButtonsChange = viewModel::setShowSeekStepButtons,
                    onShowRemainingTimeChange = viewModel::setShowRemainingTime,
                    onHapticFeedbackChange = viewModel::setHapticFeedbackEnabled,
                    onLyricsFontScaleChange = viewModel::setLyricsFontScale,
                    onLyricsAlignmentChange = viewModel::setLyricsAlignment,
                    onLyricsAutoScrollChange = viewModel::setLyricsAutoScroll,
                    onAutoFetchLyricsChange = viewModel::setAutoFetchLyricsEnabled,
                    onHomeCompactChange = viewModel::setHomeLayoutCompact,
                    onShowSearchBarChange = viewModel::setShowHomeSearchBar,
                    onShowHudChipsChange = viewModel::setShowHomeHudChips,
                    onShowSingersRowChange = viewModel::setShowHomeSingersRow,
                    onShowChartsChange = viewModel::setShowHomeCharts,
                    onShowRadioChange = viewModel::setShowHomeRadio,
                    onShowPlaylistsChange = viewModel::setShowHomePlaylists,
                    onShowRecentChange = viewModel::setShowHomeRecent,
                    onLockQueueEditsChange = viewModel::setLockQueueEdits,
                    onAutoCacheLimitChange = viewModel::setAutoCacheLimitTracks,
                    onOpenStats = { showStatsDialog = true },
                    onOpenPomodoro = { showPomodoroDialog = true },
                    onOpenTrackEditor = {
                        editingTrack = state.playback.currentTrack
                        showTrackEditor = true
                    },
                    onOpenSmartTools = { showSmartToolsDialog = true },
                    onRemoveDuplicates = viewModel::removeDuplicateTracks,
                    onExportBackup = {
                        val backupText = viewModel.buildBackupExportText()
                        clipboard.setText(AnnotatedString(backupText))
                        coroutineScope.launch { snackbarHostState.showSnackbar("Copied SoundLoop backup to clipboard") }
                    },
                    onResetAllSettings = viewModel::resetAllPreferences,
                    onOpenPro2000Settings = { showPro2000SettingsSheet = true },
                    onOpenAudioOutput = { showAudioOutputSheet = true },
                    onOpenConnectedAccounts = { showConnectedAccountsSheet = true },
                    linkedAccountsSummary = sharedAccountsStore.linkedPlatforms()
                        .takeIf { it.isNotEmpty() }
                        ?.joinToString(", ") { it.displayName }
                        ?.let { "Linked: $it" }
                        ?: "Link YouTube, YouTube Music & Spotify",
                    onOpenVideoStorage = { showVideoStorageSheet = true },
                    videoStorageSummary = sharedStorageStore.currentSummary()
                )
            }

            if (showGroupListenSheet) {
                ListenTogetherBottomSheet(
                    currentTrack = state.playback.currentTrack,
                    getPositionMs = { viewModel.playbackProgress.value.positionMs },
                    isPlaying = state.playback.isPlaying,
                    glassEnabled = glassEnabled,
                    onDismiss = { showGroupListenSheet = false },
                    onShowMessage = { msg ->
                        coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )
            }

            if (showExtensionSheet) {
                ExtensionCenterBottomSheet(
                    extensions = state.installedExtensions,
                    lastRedeemResult = state.lastRedeemResult,
                    enabledApiProviders = state.preferences.enabledApiProviders,
                    customApiUrl = state.preferences.customApiUrl,
                    glassEnabled = glassEnabled,
                    accentColor = state.preferences.accentColor.color,
                    onDismiss = { showExtensionSheet = false },
                    onRedeemCode = viewModel::redeemExtensionCode,
                    onToggleExtension = viewModel::toggleExtension,
                    onToggleApiProvider = viewModel::setApiProviderEnabled,
                    onEnableAllApis = viewModel::enableAllApiProviders,
                    onSaveCustomApiUrl = viewModel::setCustomApiUrl,
                    onClearRedeemResult = viewModel::clearRedeemResult
                )
            }

            if (showAllSongsVault) {
                AllSongsVaultBottomSheet(
                    state = state,
                    onDismiss = { showAllSongsVault = false },
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onPlayTrack = ::playWithPermissionCheck,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onDownloadClick = { track ->
                        if (track.isDownloaded) viewModel.removeDownload(track)
                        else viewModel.downloadTrack(track)
                    },
                    onTrackMoreClick = { optionsTrack = it },
                    onLoadMegaBatch = viewModel::loadMegaSongsBatch,
                    onLoadMoreLanguage = viewModel::loadMoreSongsForLanguage,
                    onLoadMoreSearch = viewModel::loadMoreSearchResults,
                    onLoadHindiBatch = viewModel::loadHindiMegaBatch,
                    onToggleHindiAutoSync = viewModel::toggleHindiAutoSync
                )
            }

            if (showAllSingersSheet && state.selectedSingerName == null) {
                AllSingersDirectoryBottomSheet(
                    state = state,
                    onDismiss = { showAllSingersSheet = false },
                    onSelectSinger = { singerName ->
                        showAllSingersSheet = true
                        viewModel.openSingerSongs(singerName)
                    }
                )
            }

            state.selectedSingerName?.let { activeSinger ->
                SingerSongsBottomSheet(
                    singerName = activeSinger,
                    state = state,
                    onDismiss = {
                        showAllSingersSheet = false
                        viewModel.closeSingerSongs()
                    },
                    onBackToAllSingers = {
                        showAllSingersSheet = true
                        viewModel.closeSingerSongs()
                    },
                    onPlayTrack = ::playWithPermissionCheck,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onDownloadClick = { track ->
                        if (track.isDownloaded) viewModel.removeDownload(track)
                        else viewModel.downloadTrack(track)
                    },
                    onTrackMoreClick = { optionsTrack = it },
                    onLoadMoreSingerSongs = viewModel::loadMoreSingerSongs
                )
            }

            if (showEqualizerSheet) {
                EqualizerBottomSheet(
                    preferences = state.preferences,
                    onDismiss = { showEqualizerSheet = false },
                    onToggleEnabled = viewModel::setEqEnabled,
                    onSelectPreset = viewModel::setEqPreset,
                    onChangeBand = viewModel::setEqBand,
                    onChangeBassBoost = viewModel::setBassBoost,
                    onChangeVirtualizer = viewModel::setVirtualizer,
                    onChangeReverbPreset = viewModel::setReverbPreset
                )
            }

            if (showQueueSheet) {
                QueueBottomSheet(
                    playback = state.playback,
                    glassEnabled = glassEnabled,
                    onDismiss = { showQueueSheet = false },
                    onJumpToIndex = viewModel::jumpToQueueIndex,
                    onRemoveIndex = viewModel::removeFromQueue,
                    onShuffleQueue = viewModel::shuffleUpcomingQueue,
                    onClearUpcoming = viewModel::clearUpcomingQueue,
                    onSaveQueueAsPlaylist = viewModel::saveQueueAsPlaylist,
                    lockQueueEdits = prefs.lockQueueEdits,
                    onReverseQueue = viewModel::reverseUpcomingQueue,
                    onDeduplicateQueue = viewModel::deduplicateUpcomingQueue
                )
            }

            if (showSleepTimerSheet) {
                SleepTimerBottomSheet(
                    progressState = viewModel.playbackProgress,
                    endOfTrack = state.playback.sleepAtEndOfTrack,
                    glassEnabled = glassEnabled,
                    onDismiss = { showSleepTimerSheet = false },
                    onSelectMinutes = viewModel::setSleepTimerMinutes,
                    onSelectEndOfTrack = viewModel::setSleepAtEndOfTrack,
                    onCancelTimer = viewModel::cancelSleepTimer,
                    stopAfterSongsRemaining = state.playback.stopAfterSongsRemaining,
                    onSelectStopAfterSongs = viewModel::setStopAfterSongsCount
                )
            }

            optionsTrack?.let { selected ->
                TrackOptionsBottomSheet(
                    track = selected,
                    glassEnabled = glassEnabled,
                    onDismiss = { optionsTrack = null },
                    onPlayNext = { viewModel.playNext(selected) },
                    onAddToQueue = { viewModel.addToQueue(selected) },
                    onAddToPlaylist = { playlistPickerTrack = selected },
                    onToggleFavorite = { viewModel.toggleFavorite(selected) },
                    onDownloadToggle = {
                        if (selected.isDownloaded) viewModel.removeDownload(selected)
                        else viewModel.downloadTrack(selected)
                    },
                    onShare = { shareTrack(selected) },
                    onDeleteLocal = if (selected.isLocalImport) {
                        { viewModel.deleteLocalImport(selected) }
                    } else null,
                    onEditTagsAndLyrics = {
                        editingTrack = selected
                        showTrackEditor = true
                    }
                )
            }

            playlistPickerTrack?.let { trackForPl ->
                PlaylistPickerDialog(
                    playlists = state.playlists,
                    onDismiss = { playlistPickerTrack = null },
                    onSelectPlaylist = { pl ->
                        viewModel.addTrackToPlaylist(pl, trackForPl)
                        playlistPickerTrack = null
                    },
                    onCreateNew = {
                        showCreatePlaylistForPicker = true
                    }
                )
            }

            if (showCreatePlaylistForPicker) {
                CreatePlaylistDialog(
                    onDismiss = { showCreatePlaylistForPicker = false },
                    onCreate = { name, desc ->
                        viewModel.createPlaylist(name, desc)
                    }
                )
            }

            if (showStatsDialog) {
                StatsAndWrappedDialog(
                    state = state,
                    onDismiss = { showStatsDialog = false }
                )
            }

            if (showPomodoroDialog) {
                PomodoroFocusDialog(
                    pomodoro = state.pomodoro,
                    onStart = viewModel::startPomodoroFocus,
                    onStop = viewModel::cancelPomodoro,
                    onDismiss = { showPomodoroDialog = false }
                )
            }

            if (showTrackEditor) {
                TrackEditorDialog(
                    initialTrack = editingTrack ?: state.playback.currentTrack,
                    availableTracks = state.allTracks,
                    onSaveMetadata = viewModel::updateTrackMetadata,
                    onSaveCustomLyrics = viewModel::saveCustomLyrics,
                    onDismiss = {
                        showTrackEditor = false
                        editingTrack = null
                    }
                )
            }

            if (showSmartToolsDialog) {
                SmartPlaylistsAndToolsDialog(
                    backupTextProvider = viewModel::buildBackupExportText,
                    onGenerateSmartPlaylist = viewModel::generateSmartPlaylist,
                    onRemoveDuplicates = viewModel::removeDuplicateTracks,
                    onResetAllSettings = viewModel::resetAllPreferences,
                    onShowMessage = { msg ->
                        coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                    onDismiss = { showSmartToolsDialog = false }
                )
            }

            if (showPro2000SettingsSheet) {
                ProSettings2000BottomSheet(
                    prefs = prefs,
                    onDismiss = { showPro2000SettingsSheet = false },
                    onApplySetting = viewModel::applyProMatrixSetting,
                    onResetAllSettings = viewModel::resetAllPreferences
                )
            }

            if (showAudioOutputSheet) {
                AudioOutputBottomSheet(
                    prefs = prefs,
                    deviceState = audioOutputState,
                    currentTrack = state.playback.currentTrack,
                    onDismiss = { showAudioOutputSheet = false },
                    onInAppVolumeControlChange = viewModel::setInAppVolumeControl,
                    onVideoInMiniPlayerChange = viewModel::setVideoInMiniPlayer,
                    onSelectOutputPrecision = viewModel::setOutputPrecision,
                    onPreferUsbDacChange = viewModel::setPreferUsbDac,
                    onBitPerfectOutputChange = viewModel::setBitPerfectOutput,
                    onAllowDacsWithoutVolCtrlChange = viewModel::setAllowDacsWithoutVolumeControl,
                    onConvertLowerSpecDacsChange = viewModel::setConvertLowerSpecDacs,
                    onLoudnessNormalizationChange = viewModel::setVolumeLevelingEnabled,
                    onOpenEqualizer = { showEqualizerSheet = true }
                )
            }

            if (showImportSpotifyDialog) {
                ImportSpotifyPlaylistDialog(
                    isImporting = state.isImportingSpotifyPlaylist,
                    onDismiss = { showImportSpotifyDialog = false },
                    onImportClick = { link, lang ->
                        maybeRequestMediaNotificationPermission()
                        viewModel.importSpotifyPlaylist(link, lang) { success ->
                            if (success) showImportSpotifyDialog = false
                        }
                    }
                )
            }

            AnimatedVisibility(
                visible = showLiveTvPortal,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                LiveTvPortalOverlay(
                    onDismiss = { showLiveTvPortal = false },
                    onPauseMusicPlayback = viewModel::pauseForLiveTv
                )
            }

            if (showConnectedAccountsSheet) {
                ConnectedAccountsSheet(
                    accountsStore = sharedAccountsStore,
                    isDark = prefs.darkTheme,
                    onSynced = { platform ->
                        viewModel.syncLinkedTasteToHome(sharedAccountsStore.allSyncedQueries())
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("${platform.displayName} synced to Home & Video!")
                        }
                    },
                    onDismiss = { showConnectedAccountsSheet = false }
                )
            }

            AnimatedVisibility(
                visible = showWorldVideosPortal,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                val homeHints = remember(state.allTracks, state.playback.currentTrack) {
                    buildList {
                        state.playback.currentTrack?.let {
                            if (it.artist.isNotBlank()) add(it.artist)
                            if (it.title.isNotBlank()) add(it.title)
                        }
                        state.allTracks.take(4).forEach {
                            if (it.artist.isNotBlank()) add(it.artist)
                        }
                    }.distinct().take(6)
                }
                WorldVideosOverlay(
                    preferences = prefs,
                    onDismiss = { showWorldVideosPortal = false },
                    onPauseMusicPlayback = viewModel::pauseForLiveTv,
                    onToggleSongVideoMode = viewModel::setSongVideoModeAllowed,
                    homeTrackHints = homeHints,
                    sharedAccountsStore = sharedAccountsStore,
                    sharedStorageStore = sharedStorageStore,
                    onAccountsSynced = {
                        viewModel.syncLinkedTasteToHome(sharedAccountsStore.allSyncedQueries())
                    }
                )
            }

            if (showStorageSetupDialog && !showSplash) {
                StartupStorageSetupDialog(
                    isDark = prefs.darkTheme,
                    storageStore = sharedStorageStore,
                    onPickFolder = { launchFolderPicker.launch(sharedStorageStore.customFolderUri()) },
                    onChooseGallery = {
                        sharedStorageStore.setMode(com.example.data.remote.VideoSaveMode.GALLERY_MOVIES, alwaysUse = false)
                        showStorageSetupDialog = false
                        maybeRequestMediaNotificationPermission()
                        coroutineScope.launch { snackbarHostState.showSnackbar("Videos will save to Movies/SoundLoop") }
                    },
                    onChooseInApp = {
                        sharedStorageStore.setMode(com.example.data.remote.VideoSaveMode.APP_INTERNAL, alwaysUse = false)
                        showStorageSetupDialog = false
                        maybeRequestMediaNotificationPermission()
                        coroutineScope.launch { snackbarHostState.showSnackbar("Videos will save inside SoundLoop app") }
                    },
                    onDismiss = {
                        sharedStorageStore.markPromptHandled()
                        showStorageSetupDialog = false
                        maybeRequestMediaNotificationPermission()
                    }
                )
            }

            if (showVideoStorageSheet) {
                VideoDownloadDestinationSheet(
                    title = "Video Storage Location",
                    isDark = prefs.darkTheme,
                    storageStore = sharedStorageStore,
                    onPickFolder = { launchFolderPicker.launch(sharedStorageStore.customFolderUri()) },
                    onConfirm = { mode, remember ->
                        sharedStorageStore.setMode(mode, alwaysUse = remember)
                        showVideoStorageSheet = false
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Download location updated: ${sharedStorageStore.currentSummary()}")
                        }
                    },
                    onDismiss = { showVideoStorageSheet = false }
                )
            }

            AnimatedVisibility(
                visible = showSplash,
                exit = fadeOut(animationSpec = tween(500)),
                modifier = Modifier.fillMaxSize()
            ) {
                StartupSplashLoader()
            }

            pendingCrashReport?.let { report ->
                AlertDialog(
                    onDismissRequest = {
                        CrashReportStore.clearPendingReport(context)
                        pendingCrashReport = null
                    },
                    title = { Text("Last Crash Report") },
                    text = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Previous session stopped unexpectedly. Copy this error log so it can be fixed exactly:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = report,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                clipboard.setText(AnnotatedString(report))
                                CrashReportStore.clearPendingReport(context)
                                pendingCrashReport = null
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Crash report copied")
                                }
                            },
                            modifier = Modifier.testTag("copy_crash_report_btn")
                        ) {
                            Text("Copy")
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                CrashReportStore.clearPendingReport(context)
                                pendingCrashReport = null
                            },
                            modifier = Modifier.testTag("dismiss_crash_report_btn")
                        ) {
                            Text("Dismiss")
                        }
                    }
                )
            }
        }
    }
}
