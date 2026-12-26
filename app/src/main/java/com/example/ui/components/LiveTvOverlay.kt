package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_SURFACE_VIEW
import coil.compose.AsyncImage
import com.example.data.model.LiveTvCatalogResult
import com.example.data.model.LiveTvChannel
import com.example.data.model.TvAspectMode
import com.example.data.remote.LiveTvApi
import com.example.player.LiveTvPlayerEngine
import com.example.ui.theme.EmeraldPulse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LiveTvPortalOverlay(
    onDismiss: () -> Unit,
    onPauseMusicPlayback: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val tvApi = remember(context) { LiveTvApi(context.applicationContext) }
    val scoresApi = remember { com.example.data.remote.LiveCricketScoresApi() }
    val playerEngine = remember(context) { LiveTvPlayerEngine(context.applicationContext) }
    val playerState by playerEngine.state.collectAsStateWithLifecycle()
    val exoPlayer by playerEngine.playerFlow.collectAsStateWithLifecycle()

    var catalog by remember { mutableStateOf<LiveTvCatalogResult?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var liveScores by remember { mutableStateOf<List<com.example.data.remote.LiveCricketScoreItem>>(emptyList()) }
    var isLoadingScores by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCountry by remember { mutableStateOf<String?>(null) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var hdOnly by remember { mutableStateOf(false) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showCricketHub by remember { mutableStateOf(false) }
    var favoriteIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var visibleLimit by remember { mutableIntStateOf(50) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }

    fun refreshLiveScores() {
        scope.launch {
            isLoadingScores = true
            liveScores = scoresApi.fetchLiveScores()
            isLoadingScores = false
        }
    }

    LaunchedEffect(showCricketHub) {
        if (showCricketHub && liveScores.isEmpty() && !isLoadingScores) {
            refreshLiveScores()
        }
    }

    fun openOfficialBroadcaster(pkg: String, webUrl: String) {
        val launchedApp = runCatching {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                true
            } else false
        }.getOrDefault(false)
        if (!launchedApp) {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(webUrl))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    fun loadChannels(forceRefresh: Boolean) {
        scope.launch {
            isLoading = true
            val res = tvApi.loadCatalog(forceRefresh = forceRefresh)
            catalog = res
            visibleLimit = 50
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadChannels(forceRefresh = false)
    }

    var debouncedQuery by remember { mutableStateOf("") }
    LaunchedEffect(searchQuery) {
        delay(120L)
        debouncedQuery = searchQuery
        visibleLimit = 50
    }

    val filteredChannels by remember(catalog, debouncedQuery, selectedCountry, selectedCategory, hdOnly, favoriteIds, favoritesOnly) {
        mutableStateOf(emptyList<LiveTvChannel>())
    }.also { stateHolder ->
        LaunchedEffect(catalog, debouncedQuery, selectedCountry, selectedCategory, hdOnly, favoriteIds, favoritesOnly) {
            val all = catalog?.channels.orEmpty()
            stateHolder.value = withContext(Dispatchers.Default) {
                LiveTvApi.filterChannels(
                    channels = all,
                    query = debouncedQuery,
                    countryCode = selectedCountry,
                    category = selectedCategory,
                    hdOnly = hdOnly,
                    favoriteIds = favoriteIds,
                    favoritesOnly = favoritesOnly
                )
            }
        }
    }

    val activeChannel = playerState.channel

    LaunchedEffect(showControls, activeChannel, playerState.isPlaying) {
        if (showControls && activeChannel != null && playerState.isPlaying) {
            delay(4_000L)
            showControls = false
        }
    }

    DisposableEffect(playerState.keepScreenOn, activeChannel) {
        val window = (view.context as? Activity)?.window
        if (activeChannel != null && playerState.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(isFullscreen) {
        val activity = view.context as? Activity
        if (isFullscreen) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                playerEngine.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            playerEngine.release()
        }
    }

    fun startChannel(ch: LiveTvChannel) {
        onPauseMusicPlayback()
        showControls = true
        playerEngine.playChannel(ch)
    }

    fun zapChannel(delta: Int) {
        val cur = activeChannel ?: return
        val list = filteredChannels.ifEmpty { catalog?.channels.orEmpty() }
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == cur.id }
        val nextIdx = if (idx < 0) 0 else (idx + delta + list.size) % list.size
        startChannel(list[nextIdx])
    }

    BackHandler {
        when {
            showSettingsSheet -> showSettingsSheet = false
            isFullscreen -> isFullscreen = false
            activeChannel != null -> {
                playerEngine.release()
            }
            else -> {
                playerEngine.release()
                onDismiss()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090A0E))
            .testTag("live_tv_portal")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (isFullscreen) Modifier else Modifier.statusBarsPadding().navigationBarsPadding())
        ) {
            // Top bar (hidden in fullscreen video mode)
            if (!isFullscreen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 8.dp, top = 6.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (activeChannel != null) {
                                playerEngine.release()
                            } else {
                                onDismiss()
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("live_tv_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.LiveTv,
                        contentDescription = null,
                        tint = Color(0xFFFF3B30),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Live TV",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val countInfo = catalog?.let {
                            "${it.channels.size} channels • ${it.countries.size} countries"
                        } ?: "Loading channels..."
                        Text(
                            text = countInfo,
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPulse,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { loadChannels(forceRefresh = true) },
                        enabled = !isLoading,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("live_tv_refresh_btn")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = EmeraldPulse)
                        } else {
                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh channels", tint = Color.White)
                        }
                    }
                    IconButton(
                        onClick = {
                            playerEngine.release()
                            onDismiss()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("live_tv_close_btn")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Live TV", tint = Color.White)
                    }
                }
            }

            // Native Media3 Live HD TV Video Player
            if (activeChannel != null) {
                val playerModifier = if (isFullscreen) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                }
                val contentScale = when (playerState.aspectMode) {
                    TvAspectMode.FIT -> ContentScale.Fit
                    TvAspectMode.FILL -> ContentScale.Crop
                    TvAspectMode.ZOOM -> ContentScale.FillHeight
                }
                Box(
                    modifier = playerModifier
                        .background(Color.Black)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { showControls = !showControls }
                        .testTag("live_tv_player_surface")
                ) {
                    exoPlayer?.let { p ->
                        ContentFrame(
                            player = p,
                            modifier = Modifier.fillMaxSize(),
                            surfaceType = SURFACE_TYPE_SURFACE_VIEW,
                            contentScale = contentScale,
                            keepContentOnReset = false
                        )
                    }

                    if (playerState.isBuffering || playerState.isRetryingMirror) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = EmeraldPulse, modifier = Modifier.size(34.dp), strokeWidth = 3.dp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (playerState.isRetryingMirror) "Switching to backup HD feed..." else "Buffering live HD...",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    playerState.errorMessage?.let { err ->
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { playerEngine.retryCurrentChannel() },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse)
                                ) {
                                    Text("Retry", color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(onClick = { zapChannel(1) }) {
                                    Text("Next Channel", color = Color.White)
                                }
                            }
                        }
                    }

                    // Overlay Controls (YouTube-style clean HUD)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showControls || playerState.errorMessage != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.72f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.78f)
                                        )
                                    )
                                )
                        ) {
                            // Top overlay info
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(start = 6.dp)) {
                                    Text(
                                        text = "${activeChannel.countryFlag} ${activeChannel.name}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val liveRes = if (playerState.videoHeight > 0) "${playerState.videoHeight}p" else activeChannel.primaryQualityLabel
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFFF3B30))
                                        )
                                        Text(
                                            text = "LIVE • $liveRes • ${activeChannel.countryName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { playerEngine.cycleAspectMode() },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.AspectRatio, contentDescription = "Aspect ratio", tint = Color.White)
                                }
                                IconButton(
                                    onClick = { showSettingsSheet = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("live_tv_settings_btn")
                                ) {
                                    Icon(Icons.Filled.Settings, contentDescription = "Video settings", tint = Color.White)
                                }
                            }

                            // Center transport buttons
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalArrangement = Arrangement.spacedBy(22.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { zapChannel(-1) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.45f))
                                ) {
                                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous channel", tint = Color.White)
                                }
                                IconButton(
                                    onClick = { playerEngine.togglePlayPause() },
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldPulse)
                                        .testTag("live_tv_play_pause_btn")
                                ) {
                                    Icon(
                                        imageVector = if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                                        tint = Color.Black,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { zapChannel(1) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.45f))
                                ) {
                                    Icon(Icons.Filled.SkipNext, contentDescription = "Next channel", tint = Color.White)
                                }
                            }

                            // Bottom controls bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { playerEngine.toggleMute() },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = if (playerState.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = if (playerState.isMuted) "Unmute" else "Mute",
                                            tint = Color.White
                                        )
                                    }
                                    if (playerState.playbackSpeed != 1.0f) {
                                        Text(
                                            text = "${playerState.playbackSpeed}x",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldPulse,
                                            modifier = Modifier.padding(start = 2.dp)
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (activeChannel.streams.size > 1) {
                                        Text(
                                            text = "Server ${playerState.activeStreamIndex + 1}/${activeChannel.streams.size}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = EmeraldPulse,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(EmeraldPulse.copy(alpha = 0.18f))
                                                .clickable { playerEngine.switchNextMirror() }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                                .testTag("live_tv_mirror_switch_btn")
                                        )
                                    }
                                    Text(
                                        text = playerState.selectedQuality.label.substringBefore(" "),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.White.copy(alpha = 0.16f))
                                            .clickable { showSettingsSheet = true }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                    IconButton(
                                        onClick = { isFullscreen = !isFullscreen },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("live_tv_fullscreen_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                            contentDescription = if (isFullscreen) "Exit fullscreen" else "Fullscreen",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!isFullscreen) {
                // Fast Search Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF171A22))
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(19.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search channels, country, news, sports, movies...",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.45f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                            cursorBrush = SolidColor(EmeraldPulse),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("live_tv_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear search",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { searchQuery = "" }
                        )
                    }
                }

                // Country Sections Row
                val countries = catalog?.countries.orEmpty()
                if (countries.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "cc_all") {
                            TvFilterPill(
                                label = "\uD83C\uDF0D All World (${catalog?.channels?.size ?: 0})",
                                selected = selectedCountry == null,
                                onClick = { selectedCountry = null; visibleLimit = 50 },
                                testTag = "tv_country_all"
                            )
                        }
                        items(countries.take(40), key = { "cc_${it.code}" }) { c ->
                            TvFilterPill(
                                label = "${c.flag} ${c.name} (${c.channelCount})",
                                selected = selectedCountry == c.code,
                                onClick = {
                                    selectedCountry = if (selectedCountry == c.code) null else c.code
                                    visibleLimit = 50
                                },
                                testTag = "tv_country_${c.code}"
                            )
                        }
                    }
                }

                // Categories + India + Sports + HD Only + Favorites chips
                val categories = catalog?.categories.orEmpty()
                val indiaCount = catalog?.countries?.firstOrNull { it.code == "IN" }?.channelCount ?: 0
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "flt_cricket_27") {
                        TvFilterPill(
                            label = "Cricket 27",
                            selected = showCricketHub,
                            accent = Color(0xFF10B981),
                            onClick = {
                                showCricketHub = !showCricketHub
                            },
                            testTag = "tv_quick_cricket_27"
                        )
                    }
                    if (indiaCount > 0) {
                        item(key = "flt_india_fast") {
                            TvFilterPill(
                                label = "\uD83C\uDDEE\uD83C\uDDF3 India ($indiaCount)",
                                selected = !showCricketHub && selectedCountry == "IN",
                                accent = Color(0xFFFF9933),
                                onClick = {
                                    showCricketHub = false
                                    selectedCountry = if (selectedCountry == "IN") null else "IN"
                                    visibleLimit = 50
                                },
                                testTag = "tv_quick_india"
                            )
                        }
                    }
                    item(key = "flt_sports_fast") {
                        TvFilterPill(
                            label = "Sports HD",
                            selected = !showCricketHub && selectedCategory.equals("Sports", ignoreCase = true),
                            accent = Color(0xFF38BDF8),
                            onClick = {
                                showCricketHub = false
                                selectedCategory = if (selectedCategory.equals("Sports", ignoreCase = true)) null else "Sports"
                                visibleLimit = 50
                            },
                            testTag = "tv_quick_sports"
                        )
                    }
                    item(key = "flt_hd") {
                        TvFilterPill(
                            label = "HD Only",
                            selected = !showCricketHub && hdOnly,
                            accent = Color(0xFFFF3B30),
                            onClick = {
                                showCricketHub = false
                                hdOnly = !hdOnly
                                visibleLimit = 50
                            },
                            testTag = "tv_filter_hd"
                        )
                    }
                    item(key = "flt_fav") {
                        TvFilterPill(
                            label = "Saved (${favoriteIds.size})",
                            selected = favoritesOnly,
                            accent = Color(0xFFF472B6),
                            onClick = { favoritesOnly = !favoritesOnly; visibleLimit = 50 },
                            testTag = "tv_filter_fav"
                        )
                    }
                    items(categories.filterNot { it.equals("Sports", ignoreCase = true) }, key = { "cat_$it" }) { cat ->
                        TvFilterPill(
                            label = cat,
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = if (selectedCategory == cat) null else cat
                                visibleLimit = 50
                            },
                            testTag = "tv_cat_$cat"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Channels List (Cricket 27 Directory OR paginated global list)
                when {
                    showCricketHub -> {
                        val allLive = catalog?.channels.orEmpty()
                        val q = debouncedQuery.trim().lowercase()
                        val specs = remember(q) {
                            if (q.isEmpty()) com.example.data.model.IndiaCricketChannels.ALL_27
                            else com.example.data.model.IndiaCricketChannels.ALL_27.filter {
                                it.name.lowercase().contains(q) ||
                                    it.languages.lowercase().contains(q) ||
                                    it.networkGroup.lowercase().contains(q) ||
                                    it.officialPlatformName.lowercase().contains(q)
                            }
                        }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "cricket_scores_section") {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFFF3B30))
                                            )
                                            Text(
                                                text = "Live Cricket Scores (Free)",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                        }
                                        Text(
                                            text = if (isLoadingScores) "Updating..." else "Refresh",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = EmeraldPulse,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable(enabled = !isLoadingScores) { refreshLiveScores() }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                                .testTag("cricket_scores_refresh_btn")
                                        )
                                    }
                                    if (liveScores.isEmpty()) {
                                        Text(
                                            text = if (isLoadingScores) "Fetching live match scores..." else "Tap Refresh to check live match scores.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.6f)
                                        )
                                    } else {
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(liveScores, key = { "sc_${it.id}" }) { sc ->
                                                Column(
                                                    modifier = Modifier
                                                        .width(230.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(Color(0xFF171B26))
                                                        .border(
                                                            1.dp,
                                                            if (sc.isLive) EmeraldPulse.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.1f),
                                                            RoundedCornerShape(10.dp)
                                                        )
                                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                                ) {
                                                    Text(
                                                        text = sc.title,
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = Color.White,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(
                                                        text = if (sc.isLive) "LIVE • ${sc.description}" else sc.description,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                        color = if (sc.isLive) EmeraldPulse else Color.White.copy(alpha = 0.6f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            item(key = "cricket_info_banner") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(EmeraldPulse.copy(alpha = 0.12f))
                                        .border(1.dp, EmeraldPulse.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = "All 27 India Cricket channels (HD / 4K): Open free-to-air feeds play directly inside the app; subscription/DRM channels launch their official app or portal (JioHotstar, SonyLIV, WAVES, discovery+).",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                }
                            }
                            items(specs, key = { "cricket_${it.number}" }) { spec ->
                                val matched = remember(allLive, spec) {
                                    com.example.data.model.IndiaCricketChannels.matchLiveChannel(spec, allLive)
                                }
                                CricketChannelGuideRow(
                                    spec = spec,
                                    matchedLiveChannel = matched,
                                    isCurrent = matched != null && activeChannel?.id == matched.id,
                                    onPlayLive = { ch -> startChannel(ch) },
                                    onOpenOfficial = {
                                        openOfficialBroadcaster(spec.officialAppPackage, spec.officialWebUrl)
                                    }
                                )
                            }
                        }
                    }
                    isLoading && catalog == null -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = EmeraldPulse)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Loading worldwide live HD channels...", color = Color.White)
                                Text(
                                    text = "Indexing open global IPTV registries",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.55f)
                                )
                            }
                        }
                    }
                    filteredChannels.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                                Text(
                                    text = if (catalog?.channels.isNullOrEmpty()) "Unable to reach IPTV server" else "No channels match your filter",
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(onClick = {
                                    if (catalog?.channels.isNullOrEmpty()) loadChannels(true)
                                    else {
                                        searchQuery = ""
                                        selectedCountry = null
                                        selectedCategory = null
                                        hdOnly = false
                                        favoritesOnly = false
                                    }
                                }) {
                                    Text(if (catalog?.channels.isNullOrEmpty()) "Retry" else "Clear Filters", color = EmeraldPulse)
                                }
                            }
                        }
                    }
                    else -> {
                        val pageItems = filteredChannels.take(visibleLimit)
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(pageItems, key = { it.id }, contentType = { "tv_channel" }) { ch ->
                                val isCurrent = activeChannel?.id == ch.id
                                val isFav = ch.id in favoriteIds
                                LiveTvChannelRow(
                                    channel = ch,
                                    isCurrent = isCurrent,
                                    isFavorite = isFav,
                                    onClick = { startChannel(ch) },
                                    onToggleFavorite = {
                                        favoriteIds = if (isFav) favoriteIds - ch.id else favoriteIds + ch.id
                                    }
                                )
                            }
                            if (filteredChannels.size > visibleLimit) {
                                item(key = "load_more_tv") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        OutlinedButton(
                                            onClick = { visibleLimit += 60 },
                                            shape = CircleShape,
                                            modifier = Modifier.testTag("live_tv_load_more_btn")
                                        ) {
                                            Text(
                                                "Load more (${filteredChannels.size - visibleLimit} remaining)",
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showSettingsSheet) {
            LiveTvSettingsSheet(
                playerState = playerState,
                onDismiss = { showSettingsSheet = false },
                onSelectQuality = playerEngine::selectQuality,
                onSelectSpeed = playerEngine::setPlaybackSpeed,
                onSelectAspect = playerEngine::setAspectMode,
                onSelectAudio = playerEngine::selectAudioTrack,
                onSelectSubtitle = playerEngine::selectSubtitleTrack,
                onSelectBuffer = playerEngine::setBufferMode,
                onToggleDecoderFallback = playerEngine::setSoftwareDecoderFallback,
                onToggleKeepScreenOn = playerEngine::setKeepScreenOn
            )
        }
    }
}

@Composable
private fun TvFilterPill(
    label: String,
    selected: Boolean,
    accent: Color = EmeraldPulse,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else Color(0xFF171A22))
            .border(1.dp, if (selected) accent else Color.White.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) Color.White else Color.White.copy(alpha = 0.8f),
            maxLines = 1
        )
    }
}

@Composable
private fun LiveTvChannelRow(
    channel: LiveTvChannel,
    isCurrent: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val bg = if (isCurrent) EmeraldPulse.copy(alpha = 0.15f) else Color(0xFF141720)
    val border = if (isCurrent) EmeraldPulse else Color.White.copy(alpha = 0.08f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp)
            .testTag("tv_channel_${channel.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1F2430)),
            contentAlignment = Alignment.Center
        ) {
            if (!channel.logoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = channel.logoUrl,
                    contentDescription = channel.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
                )
            } else {
                Text(
                    text = channel.countryFlag,
                    fontSize = 22.sp
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isCurrent) EmeraldPulse else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (channel.isHd) Color(0xFFFF3B30).copy(alpha = 0.22f) else Color.White.copy(alpha = 0.12f))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = channel.primaryQualityLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = if (channel.isHd) Color(0xFFFF6961) else Color.White.copy(alpha = 0.7f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${channel.countryFlag} ${channel.countryName} • ${channel.categories.joinToString(", ")}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (channel.streams.size > 1) {
                Text(
                    text = "${channel.streams.size} live mirrors",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = EmeraldPulse.copy(alpha = 0.85f)
                )
            }
        }
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove favorite" else "Save channel",
                tint = if (isFavorite) Color(0xFFF472B6) else Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun CricketChannelGuideRow(
    spec: com.example.data.model.IndiaCricketChannelSpec,
    matchedLiveChannel: LiveTvChannel?,
    isCurrent: Boolean,
    onPlayLive: (LiveTvChannel) -> Unit,
    onOpenOfficial: () -> Unit
) {
    val isLiveHere = matchedLiveChannel != null
    val bg = when {
        isCurrent -> EmeraldPulse.copy(alpha = 0.18f)
        isLiveHere -> Color(0xFF121C18)
        else -> Color(0xFF141720)
    }
    val border = when {
        isCurrent -> EmeraldPulse
        isLiveHere -> EmeraldPulse.copy(alpha = 0.45f)
        else -> Color.White.copy(alpha = 0.08f)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(14.dp))
            .clickable {
                if (matchedLiveChannel != null) onPlayLive(matchedLiveChannel)
                else onOpenOfficial()
            }
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("cricket_ch_${spec.number}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isLiveHere) EmeraldPulse.copy(alpha = 0.22f) else Color(0xFF1F2430)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "#${spec.number}",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (isLiveHere) EmeraldPulse else Color.White
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = spec.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isCurrent) EmeraldPulse else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (spec.qualityBadge.contains("4K")) Color(0xFFF59E0B).copy(alpha = 0.22f)
                            else Color(0xFFFF3B30).copy(alpha = 0.22f)
                        )
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = matchedLiveChannel?.primaryQualityLabel ?: spec.qualityBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = if (spec.qualityBadge.contains("4K")) Color(0xFFFBBF24) else Color(0xFFFF6961)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${spec.languages} • ${spec.networkGroup}" + (spec.note?.let { " • $it" } ?: ""),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (isLiveHere) EmeraldPulse else Color.White.copy(alpha = 0.12f))
                .padding(horizontal = 9.dp, vertical = 6.dp)
        ) {
            Text(
                text = if (isLiveHere) "PLAY LIVE" else spec.officialPlatformName.substringBefore(" "),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = if (isLiveHere) Color.Black else Color.White,
                maxLines = 1
            )
        }
    }
}
