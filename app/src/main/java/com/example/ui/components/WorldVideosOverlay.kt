package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import coil.compose.AsyncImage
import com.example.data.model.SoundLoopPreferences
import com.example.data.remote.ConnectedAccountsStore
import com.example.data.remote.ResolvedVideoStream
import com.example.data.remote.VideoDownloader
import com.example.data.remote.VideoSaveMode
import com.example.data.remote.VideoStorageStore
import com.example.data.remote.WorldVideoItem
import com.example.data.remote.WorldVideosApi
import com.example.player.VideoPlayerFactory
import com.example.player.YouTubeEmbedController
import com.example.player.YouTubeEmbedWebView
import com.example.player.isYouTubeFamily
import com.example.ui.components.youtube.YOUTUBE_FILTER_CHIPS
import com.example.ui.components.youtube.YouTubeBottomNavBar
import com.example.ui.components.youtube.YouTubeCommentsSheet
import com.example.ui.components.youtube.YouTubeDarkBg
import com.example.ui.components.youtube.YouTubeDescriptionSheet
import com.example.ui.components.youtube.CornerMiniVideoPlayer
import com.example.ui.components.youtube.YouTubeFilterChipsBar
import com.example.ui.components.youtube.YouTubeMutedDark
import com.example.ui.components.youtube.YouTubeNavTab
import com.example.ui.components.youtube.YouTubeNotificationsSheet
import com.example.ui.components.youtube.YouTubeRed
import com.example.ui.components.youtube.YouTubeSearchScreen
import com.example.ui.components.youtube.YouTubeShortsPager
import com.example.ui.components.youtube.YouTubeShortsShelf
import com.example.ui.components.youtube.YouTubeSubscriptionsTab
import com.example.ui.components.youtube.SelectCorrectVideoSheet
import com.example.ui.components.youtube.YouTubeTopBar
import com.example.ui.components.youtube.YouTubeUserStore
import com.example.ui.components.youtube.YouTubeVideoFeedCard
import com.example.ui.components.youtube.YouTubeVideoOverflowSheet
import com.example.ui.components.youtube.YouTubeWatchScreen
import com.example.ui.components.youtube.YouTubeYouTab
import androidx.compose.ui.graphics.Brush
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@Composable
fun WorldVideosOverlay(
    preferences: SoundLoopPreferences,
    onDismiss: () -> Unit,
    onPauseMusicPlayback: () -> Unit = {},
    onToggleSongVideoMode: (Boolean) -> Unit = {},
    homeTrackHints: List<String> = emptyList(),
    sharedAccountsStore: ConnectedAccountsStore? = null,
    sharedStorageStore: VideoStorageStore? = null,
    onAccountsSynced: () -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val isDark = preferences.darkTheme

    val userStore = remember(context) { YouTubeUserStore(context) }
    val accountsStore = sharedAccountsStore ?: remember(context) { ConnectedAccountsStore(context) }
    val storageStore = sharedStorageStore ?: remember(context) { VideoStorageStore(context) }
    var showConnectedAccountsSheet by remember { mutableStateOf(false) }
    var pendingDownloadItem by remember { mutableStateOf<WorldVideoItem?>(null) }
    var playbackFailedForVideo by remember { mutableStateOf(false) }

    LaunchedEffect(context) {
        VideoDownloader.hydrateSavedVideos(context)
    }

    var activeTab by remember { mutableStateOf(YouTubeNavTab.HOME) }
    var selectedChip by remember { mutableStateOf(YOUTUBE_FILTER_CHIPS.first()) }
    var searchDraft by remember { mutableStateOf("") }
    var submittedQuery by remember { mutableStateOf("") }
    var isSearchScreenOpen by remember { mutableStateOf(false) }

    var videoList by remember { mutableStateOf<List<WorldVideoItem>>(emptyList()) }
    var shortsStartIndex by remember { mutableIntStateOf(0) }
    var shortsSessionId by remember { mutableIntStateOf(0) }
    var shortsSessionList by remember { mutableStateOf<List<WorldVideoItem>>(emptyList()) }
    var activePlaybackToken by remember { mutableLongStateOf(0L) }
    var isLoadingFeed by remember { mutableStateOf(true) }
    var feedError by remember { mutableStateOf<String?>(null) }

    // Playback state
    var activeVideo by remember { mutableStateOf<WorldVideoItem?>(null) }
    var isWatchExpanded by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var activeMirrors by remember { mutableStateOf<List<ResolvedVideoStream>>(emptyList()) }
    var activeMirrorIdx by remember { mutableIntStateOf(0) }
    var activeQualityHeight by remember { mutableIntStateOf(720) }
    var isResolvingStream by remember { mutableStateOf(false) }
    var hasRenderedFirstFrame by remember { mutableStateOf(false) }
    var resolveJob by remember { mutableStateOf<Job?>(null) }
    var watchdogJob by remember { mutableStateOf<Job?>(null) }
    var decoderFallbackRetried by remember { mutableStateOf(false) }
    var titleFallbackTried by remember { mutableStateOf(false) }
    var autoRescuePassCount by remember { mutableIntStateOf(0) }
    var webRescueAttempted by remember { mutableStateOf(false) }
    var autoPlayNext by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var currentPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var pendingSeekTargetMs by remember { mutableLongStateOf(-1L) }
    var lastSeekIssuedAtMs by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var selectedQuality by remember { mutableStateOf(VideoQualityCap.AUTO) }
    var fitMode by remember { mutableStateOf(VideoFitMode.FIT) }
    var keepScreenOn by remember { mutableStateOf(true) }
    var swDecoderFallback by remember { mutableStateOf(false) }

    // Sheets state
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showDescriptionSheet by remember { mutableStateOf(false) }
    var commentsSheetVideo by remember { mutableStateOf<WorldVideoItem?>(null) }
    var overflowSheetVideo by remember { mutableStateOf<WorldVideoItem?>(null) }
    var showSelectCorrectVideoSheet by remember { mutableStateOf(false) }

    val downloadProgressMap by VideoDownloader.progressMap.collectAsState()
    val savedVideoIds by VideoDownloader.savedVideoIds.collectAsState()

    val ytWebController = remember { YouTubeEmbedController(context) }
    var useYoutubeWebFallback by remember { mutableStateOf(false) }

    val effectiveIsPlaying = if (useYoutubeWebFallback) ytWebController.isPlaying else isPlaying
    val effectiveIsBuffering = if (useYoutubeWebFallback) ytWebController.isBuffering else isBuffering
    val effectiveHasFirstFrame = if (useYoutubeWebFallback) ytWebController.hasRenderedFirstFrame else hasRenderedFirstFrame
    val effectivePositionMs = if (useYoutubeWebFallback) ytWebController.currentPositionMs else currentPositionMs
    val effectiveDurationMs = if (useYoutubeWebFallback) {
        ytWebController.durationMs.takeIf { it > 0L } ?: ((activeVideo?.durationSec ?: 0L) * 1000L)
    } else durationMs
    val effectiveQualityHeight = if (useYoutubeWebFallback) ytWebController.qualityHeight else activeQualityHeight

    val sharedYtWebView = remember(ytWebController) {
        movableContentOf {
            YouTubeEmbedWebView(
                controller = ytWebController,
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    val trackSelector = remember(swDecoderFallback) {
        VideoPlayerFactory.createTrackSelector(context).apply {
            parameters = buildUponParameters().apply {
                if (selectedQuality.audioOnly) {
                    setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
                } else {
                    setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                    setMaxVideoSize(selectedQuality.maxWidth, selectedQuality.maxHeight)
                }
            }.build()
        }
    }

    val exoPlayer = remember(swDecoderFallback) {
        VideoPlayerFactory.createVideoPlayer(
            context = context,
            trackSelector = trackSelector,
            forceSoftwareDecoder = swDecoderFallback
        ).apply {
            this.repeatMode = Player.REPEAT_MODE_OFF
            volume = if (isMuted) 0f else 1f
            playbackParameters = PlaybackParameters(playbackSpeed)
        }
    }

    fun applyQualityCap(cap: VideoQualityCap) {
        selectedQuality = cap
        ytWebController.setPreferredQuality(cap.maxHeight)
        trackSelector.setParameters(
            trackSelector.buildUponParameters().apply {
                if (cap.audioOnly) {
                    setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
                } else {
                    setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                    setMaxVideoSize(cap.maxWidth, cap.maxHeight)
                }
            }
        )
    }

    fun playMirror(stream: ResolvedVideoStream, startPositionMs: Long = 0L) {
        useYoutubeWebFallback = false
        ytWebController.pause()
        hasRenderedFirstFrame = false
        activeQualityHeight = stream.qualityHeight
        exoPlayer.stop()
        val mediaSource = VideoPlayerFactory.buildMediaSource(stream)
        exoPlayer.setMediaSource(mediaSource)
        if (startPositionMs > 0L) exoPlayer.seekTo(startPositionMs)
        exoPlayer.playWhenReady = true
        exoPlayer.prepare()
    }

    fun activateYoutubeWebFallback(item: WorldVideoItem, startPositionMs: Long = 0L) {
        // Never show YouTube's bot-check wall or red iframe logo — rescue via clean native ExoPlayer mirrors instead.
        val token = activePlaybackToken
        resolveJob?.cancel()
        isResolvingStream = true
        resolveJob = scope.launch {
            val rescue = runCatching {
                WorldVideosApi.resolveFallbackStreamsByTitle(item)
            }.getOrNull()
            if (token != activePlaybackToken) return@launch
            isResolvingStream = false
            val rescuedStreams = rescue?.second.orEmpty()
            if (rescuedStreams.isNotEmpty()) {
                playbackFailedForVideo = false
                activeMirrors = rescuedStreams
                activeMirrorIdx = 0
                playMirror(rescuedStreams.first(), startPositionMs)
            } else {
                playbackFailedForVideo = true
                isBuffering = false
                isPlaying = false
            }
        }
    }

    fun advanceToNextMirrorOrRescue() {
        val nextIdx = activeMirrorIdx + 1
        if (nextIdx < activeMirrors.size) {
            activeMirrorIdx = nextIdx
            playMirror(activeMirrors[nextIdx], currentPositionMs.coerceAtLeast(0L))
        } else if (!decoderFallbackRetried && !swDecoderFallback && activeMirrors.isNotEmpty()) {
            decoderFallbackRetried = true
            activeMirrorIdx = 0
            swDecoderFallback = true
        } else if (!titleFallbackTried && activeVideo != null) {
            val currentItem = activeVideo!!
            val token = activePlaybackToken
            titleFallbackTried = true
            isResolvingStream = true
            resolveJob?.cancel()
            resolveJob = scope.launch {
                WorldVideosApi.invalidateStreamCache(currentItem)
                val freshStreams = runCatching {
                    WorldVideosApi.resolvePlayableStreams(currentItem, allowTitleFallback = false)
                }.getOrDefault(emptyList())
                if (token != activePlaybackToken) return@launch
                if (freshStreams.isNotEmpty()) {
                    isResolvingStream = false
                    playbackFailedForVideo = false
                    activeMirrors = freshStreams
                    activeMirrorIdx = 0
                    playMirror(freshStreams.first(), currentPositionMs.coerceAtLeast(0L))
                } else {
                    val rescued = runCatching {
                        WorldVideosApi.resolveFallbackStreamsByTitle(currentItem)
                    }.getOrNull()?.second.orEmpty()
                    if (token != activePlaybackToken) return@launch
                    isResolvingStream = false
                    if (rescued.isNotEmpty()) {
                        playbackFailedForVideo = false
                        activeMirrors = rescued
                        activeMirrorIdx = 0
                        playMirror(rescued.first(), currentPositionMs.coerceAtLeast(0L))
                    } else {
                        playbackFailedForVideo = true
                        isBuffering = false
                        isPlaying = false
                    }
                }
            }
        } else if (autoRescuePassCount < 1 && activeVideo != null) {
            val currentItem = activeVideo!!
            val token = activePlaybackToken
            autoRescuePassCount += 1
            isResolvingStream = true
            resolveJob?.cancel()
            resolveJob = scope.launch {
                WorldVideosApi.invalidateStreamCache(currentItem)
                val rescued = runCatching {
                    WorldVideosApi.resolveFallbackStreamsByTitle(currentItem)
                }.getOrNull()?.second.orEmpty()
                if (token != activePlaybackToken) return@launch
                isResolvingStream = false
                if (rescued.isNotEmpty()) {
                    playbackFailedForVideo = false
                    activeMirrors = rescued
                    activeMirrorIdx = 0
                    playMirror(rescued.first(), currentPositionMs.coerceAtLeast(0L))
                } else {
                    playbackFailedForVideo = true
                    isBuffering = false
                    isPlaying = false
                }
            }
        } else {
            playbackFailedForVideo = true
            isResolvingStream = false
            isBuffering = false
            isPlaying = false
        }
    }

    fun startVideo(item: WorldVideoItem, expandWatch: Boolean = true) {
        val isSameVideo = activeVideo?.videoId == item.videoId && activeVideo?.source == item.source
        if (isSameVideo && !playbackFailedForVideo && (isResolvingStream || effectiveIsPlaying || effectiveIsBuffering)) {
            if (expandWatch) isWatchExpanded = true
            return
        }
        val myToken = activePlaybackToken + 1L
        activePlaybackToken = myToken
        resolveJob?.cancel()
        watchdogJob?.cancel()
        decoderFallbackRetried = false
        titleFallbackTried = false
        autoRescuePassCount = 0
        webRescueAttempted = false
        playbackFailedForVideo = false
        useYoutubeWebFallback = false
        ytWebController.pause()
        hasRenderedFirstFrame = false
        activeVideo = item
        if (expandWatch) isWatchExpanded = true
        userStore.recordHistory(item)
        activeMirrors = emptyList()
        activeMirrorIdx = 0
        activeQualityHeight = if (item.resolutionLabel.contains("4K")) 2160 else 720
        currentPositionMs = 0L
        pendingSeekTargetMs = -1L
        lastSeekIssuedAtMs = 0L
        durationMs = item.durationSec * 1000L
        onPauseMusicPlayback()
        exoPlayer.stop()
        exoPlayer.clearMediaItems()

        // 1) Play offline downloaded video instantly if saved locally (folder or inside app)!
        val offlineUri = VideoDownloader.resolveOfflineVideoUri(context, item)
        if (offlineUri != null) {
            isResolvingStream = false
            exoPlayer.setMediaItem(MediaItem.fromUri(offlineUri))
            exoPlayer.playWhenReady = true
            exoPlayer.prepare()
            return
        }

        // 2) Resolve the EXACT requested video first across all 200+ HD API endpoints (zero wrong-video swap).
        isResolvingStream = true
        resolveJob = scope.launch {
            val exactStreams = runCatching {
                WorldVideosApi.resolvePlayableStreams(item, allowTitleFallback = false)
            }.getOrDefault(emptyList())
            if (myToken != activePlaybackToken) return@launch
            if (exactStreams.isNotEmpty()) {
                isResolvingStream = false
                playbackFailedForVideo = false
                activeMirrors = exactStreams.take(5)
                activeMirrorIdx = 0
                playMirror(exactStreams.first())
                val idx = videoList.indexOfFirst { it.videoId == item.videoId && it.source == item.source }
                if (idx >= 0 && videoList.size > 1) {
                    val upcoming = (1..3).mapNotNull { offset ->
                        videoList.getOrNull((idx + offset) % videoList.size)
                    }.filter { it.id != item.id }
                    if (upcoming.isNotEmpty()) {
                        WorldVideosApi.smartPrewarmBatch(upcoming, maxConcurrent = 2)
                    }
                }
            } else {
                // Auto-rescue seamlessly across Dailymotion / Odysee / PeerTube / alternate YouTube uploads (zero Retry flash!)
                val rescued = runCatching {
                    WorldVideosApi.resolveFallbackStreamsByTitle(item)
                }.getOrNull()?.second.orEmpty()
                if (myToken != activePlaybackToken) return@launch
                if (rescued.isNotEmpty()) {
                    isResolvingStream = false
                    playbackFailedForVideo = false
                    activeMirrors = rescued
                    activeMirrorIdx = 0
                    playMirror(rescued.first())
                } else {
                    // Wave-2 silent auto-retry after short breather so transient API glitches self-heal
                    delay(450L)
                    if (myToken != activePlaybackToken) return@launch
                    WorldVideosApi.invalidateStreamCache(item)
                    val retryRescued = runCatching {
                        WorldVideosApi.resolveFallbackStreamsByTitle(item)
                    }.getOrNull()?.second.orEmpty()
                    if (myToken != activePlaybackToken) return@launch
                    isResolvingStream = false
                    if (retryRescued.isNotEmpty()) {
                        playbackFailedForVideo = false
                        activeMirrors = retryRescued
                        activeMirrorIdx = 0
                        playMirror(retryRescued.first())
                    } else {
                        playbackFailedForVideo = true
                        isBuffering = false
                        isPlaying = false
                    }
                }
            }
        }
    }

    fun stopPlayback() {
        activePlaybackToken += 1L
        resolveJob?.cancel()
        watchdogJob?.cancel()
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        ytWebController.pause()
        isPlaying = false
        isBuffering = false
        hasRenderedFirstFrame = false
        activeMirrors = emptyList()
        activeMirrorIdx = 0
        isWatchExpanded = false
        isFullscreen = false
        playbackFailedForVideo = false
        activeVideo = null
    }

    fun shareVideo(item: WorldVideoItem) {
        val url = if (item.isYouTubeFamily()) "https://www.youtube.com/watch?v=${item.videoId}" else item.thumbnailUrl
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, item.title)
            putExtra(Intent.EXTRA_TEXT, "${item.title}\n$url")
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, "Share video"))
        }
    }

    fun performDownload(item: WorldVideoItem, mode: VideoSaveMode) {
        val key = "${item.source}_${item.videoId}"
        if (downloadProgressMap.containsKey(key)) return
        val destLabel = when (mode) {
            VideoSaveMode.CUSTOM_FOLDER -> storageStore.customFolderLabel ?: "selected folder"
            VideoSaveMode.APP_INTERNAL -> "SoundLoop app"
            VideoSaveMode.GALLERY_MOVIES -> "Movies/SoundLoop"
        }
        Toast.makeText(context, "Saving to $destLabel...", Toast.LENGTH_SHORT).show()
        scope.launch {
            val res = VideoDownloader.downloadVideoToPhoneStorage(
                context = context,
                item = item,
                destination = mode,
                customFolderTreeUri = storageStore.customFolderUri()
            )
            if (res.isSuccess) {
                Toast.makeText(context, res.getOrNull() ?: "Saved to $destLabel", Toast.LENGTH_LONG).show()
            } else {
                val msg = res.exceptionOrNull()?.message?.takeIf { it.isNotBlank() } ?: "Couldn't download this video"
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val folderPickerForDownload = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flags)
            }
            storageStore.saveCustomFolder(uri)
            val pending = pendingDownloadItem
            pendingDownloadItem = null
            if (pending != null) {
                performDownload(pending, VideoSaveMode.CUSTOM_FOLDER)
            }
        }
    }

    fun downloadVideoItem(item: WorldVideoItem) {
        val key = "${item.source}_${item.videoId}"
        if (downloadProgressMap.containsKey(key)) return
        if (storageStore.alwaysUseDefault) {
            if (storageStore.defaultMode == VideoSaveMode.CUSTOM_FOLDER && !storageStore.hasValidCustomFolder()) {
                pendingDownloadItem = item
            } else {
                performDownload(item, storageStore.defaultMode)
            }
        } else {
            pendingDownloadItem = item
        }
    }

    fun seekToUnified(targetMs: Long) {
        if (useYoutubeWebFallback) {
            ytWebController.seekToMs(targetMs)
        } else {
            val clamped = if (exoPlayer.duration > 0L) targetMs.coerceIn(0L, exoPlayer.duration) else targetMs.coerceAtLeast(0L)
            exoPlayer.seekTo(clamped)
            currentPositionMs = clamped
        }
    }

    fun seekByDeltaUnified(deltaMs: Long) {
        val now = System.currentTimeMillis()
        val livePos = if (useYoutubeWebFallback) {
            ytWebController.currentPositionMs.coerceAtLeast(0L)
        } else {
            exoPlayer.currentPosition.coerceAtLeast(0L)
        }
        val basePos = if (pendingSeekTargetMs >= 0L && now - lastSeekIssuedAtMs <= 1_400L) {
            pendingSeekTargetMs
        } else {
            livePos
        }
        val maxDur = if (useYoutubeWebFallback) {
            ytWebController.durationMs.takeIf { it > 0L } ?: (activeVideo?.durationSec?.times(1000L) ?: 0L)
        } else {
            exoPlayer.duration.takeIf { it > 0L } ?: durationMs.coerceAtLeast(0L)
        }
        val nextPos = if (maxDur > 0L) (basePos + deltaMs).coerceIn(0L, maxDur) else (basePos + deltaMs).coerceAtLeast(0L)
        pendingSeekTargetMs = nextPos
        lastSeekIssuedAtMs = now
        seekToUnified(nextPos)
    }

    fun togglePlayPauseUnified() {
        if (useYoutubeWebFallback) {
            if (ytWebController.isPlaying) {
                ytWebController.pause()
            } else {
                onPauseMusicPlayback()
                ytWebController.play()
            }
        } else {
            if (playbackFailedForVideo) {
                activeVideo?.let {
                    playbackFailedForVideo = false
                    startVideo(it, expandWatch = isWatchExpanded)
                }
            } else if (exoPlayer.isPlaying) {
                exoPlayer.pause()
            } else {
                onPauseMusicPlayback()
                if (exoPlayer.playbackState == Player.STATE_ENDED) exoPlayer.seekTo(0L)
                if (exoPlayer.playbackState == Player.STATE_IDLE) {
                    activeVideo?.let {
                        playbackFailedForVideo = false
                        startVideo(it, expandWatch = isWatchExpanded)
                    }
                } else {
                    exoPlayer.playWhenReady = true
                    exoPlayer.play()
                }
            }
        }
    }

    fun playNextVideo() {
        if (videoList.isEmpty()) return
        val cur = activeVideo ?: return
        val idx = videoList.indexOfFirst { it.videoId == cur.videoId && it.source == cur.source }
        val next = videoList[(idx + 1).coerceAtLeast(0) % videoList.size]
        startVideo(next, expandWatch = isWatchExpanded)
    }

    fun playPreviousVideo() {
        if (effectivePositionMs > 5_000L) {
            seekToUnified(0L)
            return
        }
        if (videoList.isEmpty()) return
        val cur = activeVideo ?: return
        val idx = videoList.indexOfFirst { it.videoId == cur.videoId && it.source == cur.source }
        val prevIdx = if (idx > 0) idx - 1 else videoList.lastIndex
        startVideo(videoList[prevIdx], expandWatch = isWatchExpanded)
    }

    fun handlePlaybackEnded() {
        if (activeTab == YouTubeNavTab.SHORTS && !isWatchExpanded) {
            seekToUnified(0L)
            if (useYoutubeWebFallback) ytWebController.play() else exoPlayer.playWhenReady = true
        } else if (autoPlayNext) {
            playNextVideo()
        }
    }

    val latestHandleEnded by rememberUpdatedState(::handlePlaybackEnded)
    val latestAdvanceMirror by rememberUpdatedState(::advanceToNextMirrorOrRescue)

    val linkedPlatformNames = accountsStore.linkedPlatforms().map { it.displayName }
    val syncedBadgeLabel = if (linkedPlatformNames.isNotEmpty()) {
        "Synced: ${linkedPlatformNames.joinToString(" • ")}"
    } else null

    fun loadFeed(forceRefresh: Boolean = false) {
        scope.launch {
            isLoadingFeed = true
            feedError = null
            val baseList = runCatching {
                WorldVideosApi.getVideos(
                    category = selectedChip.apiCategory,
                    searchQuery = submittedQuery,
                    forceRefresh = forceRefresh
                )
            }.getOrDefault(emptyList())

            // Blend FULL synced playlists & tracks from ALL linked YouTube / YouTube Music / Spotify accounts & Home!
            val syncedVideos = if (submittedQuery.isBlank() && (selectedChip.label == "For You" || selectedChip.label == "All")) {
                val playlistIds = accountsStore.allPlaylistIds()
                val playlistItems = playlistIds.flatMap { pid ->
                    runCatching { WorldVideosApi.fetchPlaylistVideos(pid) }.getOrDefault(emptyList())
                }
                val tasteQueries = (accountsStore.allSyncedQueries() + homeTrackHints)
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .take(3)
                val queriedItems = tasteQueries.flatMap { q ->
                    runCatching {
                        WorldVideosApi.getVideos(category = "All", searchQuery = "$q official video", forceRefresh = forceRefresh)
                    }.getOrDefault(emptyList()).take(if (selectedChip.label == "For You") 10 else 6)
                }
                (playlistItems + queriedItems).distinctBy { "${it.source}:${it.videoId}" }
            } else emptyList()

            val merged = (syncedVideos + baseList).distinctBy { "${it.source}:${it.videoId}" }
            videoList = merged
            isLoadingFeed = false
            if (merged.isEmpty()) {
                feedError = "No videos found. Try another search."
            } else {
                WorldVideosApi.smartPrewarmBatch(merged.take(10), maxConcurrent = 3)
            }
        }
    }

    val visibleFeed = remember(videoList, userStore.notInterestedIds.toList()) {
        videoList.filterNot { userStore.notInterestedIds.contains(userStore.videoKey(it)) }
    }

    LaunchedEffect(exoPlayer) {
        if (!useYoutubeWebFallback) {
            val currentStream = activeMirrors.getOrNull(activeMirrorIdx)
            if (currentStream != null && activeVideo != null) {
                playMirror(currentStream, currentPositionMs.coerceAtLeast(0L))
            }
        }
    }

    LaunchedEffect(selectedChip, submittedQuery, accountsStore.syncVersion) {
        loadFeed()
    }

    // Periodic live sync from YouTube & multi-platform feeds every 2 minutes while browsing
    LaunchedEffect(selectedChip, submittedQuery) {
        if (submittedQuery.isBlank()) {
            while (true) {
                delay(120_000L)
                if (!isWatchExpanded && !isFullscreen && activeVideo == null) {
                    loadFeed(forceRefresh = true)
                }
            }
        }
    }

    DisposableEffect(keepScreenOn, effectiveIsPlaying) {
        val window = (view.context as? Activity)?.window
        if (keepScreenOn && effectiveIsPlaying) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    DisposableEffect(isFullscreen) {
        val activity = view.context as? Activity
        activity?.requestedOrientation = if (isFullscreen) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
            override fun onRenderedFirstFrame() { hasRenderedFirstFrame = true }
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.height >= 240) {
                    activeQualityHeight = videoSize.height
                }
            }
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                when (state) {
                    Player.STATE_BUFFERING -> {
                        watchdogJob?.cancel()
                        val startBuffered = exoPlayer.bufferedPosition.coerceAtLeast(0L)
                        val maxChecks = if (hasRenderedFirstFrame) 8 else 6
                        watchdogJob = scope.launch {
                            var checks = 0
                            while (checks < maxChecks) {
                                delay(750L)
                                checks++
                                if (exoPlayer.playbackState != Player.STATE_BUFFERING || exoPlayer.isPlaying) {
                                    return@launch
                                }
                            }
                            // Only abort if the buffer genuinely stalled (never kill actively downloading streams!)
                            val endBuffered = exoPlayer.bufferedPosition.coerceAtLeast(0L)
                            if (exoPlayer.playbackState == Player.STATE_BUFFERING &&
                                endBuffered <= startBuffered + 600L
                            ) {
                                activeMirrors.getOrNull(activeMirrorIdx)?.let {
                                    WorldVideosApi.markStreamUrlFailed(it.url)
                                }
                                latestAdvanceMirror()
                            }
                        }
                    }
                    Player.STATE_READY -> {
                        watchdogJob?.cancel()
                        durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    }
                    Player.STATE_ENDED -> {
                        watchdogJob?.cancel()
                        isPlaying = false
                        latestHandleEnded()
                    }
                    else -> watchdogJob?.cancel()
                }
            }
            override fun onPlayerError(error: PlaybackException) {
                watchdogJob?.cancel()
                activeMirrors.getOrNull(activeMirrorIdx)?.let {
                    WorldVideosApi.markStreamUrlFailed(it.url)
                }
                latestAdvanceMirror()
            }
        }
        val audioSinkListener = VideoPlayerFactory.attachAudioSinkRecoveryListener(
            player = exoPlayer,
            tag = "WorldVideos"
        ) {
            activeMirrors.getOrNull(activeMirrorIdx)?.let {
                WorldVideosApi.markStreamUrlFailed(it.url)
            }
            scope.launch { latestAdvanceMirror() }
        }
        exoPlayer.addListener(listener)
        onDispose {
            watchdogJob?.cancel()
            exoPlayer.removeAnalyticsListener(audioSinkListener)
            exoPlayer.removeListener(listener)
            exoPlayer.stop()
            exoPlayer.release()
        }
    }

    DisposableEffect(ytWebController) {
        ytWebController.onEnded = { latestHandleEnded() }
        ytWebController.onError = { _ ->
            val currentItem = activeVideo
            if (currentItem != null && !webRescueAttempted) {
                webRescueAttempted = true
                resolveJob?.cancel()
                resolveJob = scope.launch {
                    val altStreams = runCatching {
                        WorldVideosApi.resolvePlayableStreams(currentItem, allowTitleFallback = true)
                    }.getOrDefault(emptyList())
                    if (altStreams.isNotEmpty()) {
                        activeMirrors = altStreams
                        activeMirrorIdx = 0
                        playMirror(altStreams.first(), ytWebController.currentPositionMs.coerceAtLeast(0L))
                    }
                }
            }
        }
        onDispose {
            resolveJob?.cancel()
            watchdogJob?.cancel()
            ytWebController.release()
        }
    }

    LaunchedEffect(isPlaying, isBuffering, useYoutubeWebFallback) {
        while (!useYoutubeWebFallback && (isPlaying || isBuffering)) {
            currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            if (exoPlayer.duration > 0L) durationMs = exoPlayer.duration
            delay(200L)
        }
    }

    BackHandler {
        when {
            isFullscreen -> isFullscreen = false
            isWatchExpanded -> isWatchExpanded = false
            isSearchScreenOpen -> isSearchScreenOpen = false
            submittedQuery.isNotEmpty() -> {
                submittedQuery = ""
                searchDraft = ""
            }
            activeTab != YouTubeNavTab.HOME -> activeTab = YouTubeNavTab.HOME
            else -> {
                stopPlayback()
                onDismiss()
            }
        }
    }

    val sharedPlayerSurface: @Composable () -> Unit = {
        if (useYoutubeWebFallback) {
            sharedYtWebView()
        } else {
            ContentFrame(
                player = exoPlayer,
                surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
                contentScale = fitMode.contentScale,
                keepContentOnReset = false,
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    val rootBgBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF05070B),
                YouTubeDarkBg,
                Color(0xFF000000)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFF3F6FB),
                Color(0xFFE9EEF6),
                Color(0xFFF8FAFC)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(rootBgBrush)
            .testTag("world_videos_overlay")
    ) {
        // Main YouTube App Chrome (Home / Shorts / Subs / You + Mini-Player + Bottom Nav)
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (activeTab) {
                    YouTubeNavTab.HOME -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            YouTubeTopBar(
                                isDark = isDark,
                                hasUnreadNotifications = userStore.hasUnreadNotifications,
                                onBackToMusic = {
                                    stopPlayback()
                                    onDismiss()
                                },
                                onRefresh = { loadFeed(forceRefresh = true) },
                                onOpenNotifications = {
                                    userStore.markNotificationsRead()
                                    showNotificationsSheet = true
                                },
                                onOpenSearch = {
                                    searchDraft = submittedQuery
                                    isSearchScreenOpen = true
                                }
                            )
                            YouTubeFilterChipsBar(
                                selectedLabel = selectedChip.label,
                                isDark = isDark,
                                syncedLabel = syncedBadgeLabel,
                                onSelect = { chip ->
                                    selectedChip = chip
                                    submittedQuery = ""
                                    searchDraft = ""
                                }
                            )

                            when {
                                isLoadingFeed && visibleFeed.isEmpty() -> {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = YouTubeRed)
                                    }
                                }
                                feedError != null && visibleFeed.isEmpty() -> {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(32.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(feedError ?: "No videos found", color = if (isDark) YouTubeMutedDark else Color(0xFF606060), fontSize = 14.sp)
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Button(
                                            onClick = { loadFeed(forceRefresh = true) },
                                            colors = ButtonDefaults.buttonColors(containerColor = YouTubeRed),
                                            shape = CircleShape
                                        ) {
                                            Text("Retry", color = Color.White, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                                else -> {
                                    val shortsCandidates = remember(visibleFeed) { visibleFeed.shuffled().take(10) }
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("yt_home_feed"),
                                        contentPadding = PaddingValues(bottom = 16.dp)
                                    ) {
                                        itemsIndexed(visibleFeed, key = { _, it -> "${it.source}_${it.videoId}" }) { idx, item ->
                                            YouTubeVideoFeedCard(
                                                item = item,
                                                isDark = isDark,
                                                isActive = activeVideo?.videoId == item.videoId && activeVideo?.source == item.source,
                                                onClick = { startVideo(item, expandWatch = true) },
                                                onMoreClick = { overflowSheetVideo = item },
                                                onChannelClick = {
                                                    submittedQuery = item.artistOrChannel
                                                    searchDraft = item.artistOrChannel
                                                }
                                            )
                                            if (idx == 1 && shortsCandidates.isNotEmpty() && submittedQuery.isEmpty()) {
                                                YouTubeShortsShelf(
                                                    items = shortsCandidates,
                                                    isDark = isDark,
                                                    onOpenShort = { shortItem ->
                                                        stopPlayback()
                                                        val snapshot = visibleFeed.toList()
                                                        shortsSessionList = snapshot
                                                        shortsStartIndex = snapshot.indexOfFirst {
                                                            it.source == shortItem.source && it.videoId == shortItem.videoId
                                                        }.coerceAtLeast(0)
                                                        shortsSessionId += 1
                                                        activeTab = YouTubeNavTab.SHORTS
                                                    },
                                                    onMoreClick = { overflowSheetVideo = it }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    YouTubeNavTab.SHORTS -> {
                        val activeShorts = shortsSessionList.ifEmpty { visibleFeed }
                        androidx.compose.runtime.key(shortsSessionId) {
                            YouTubeShortsPager(
                                shorts = activeShorts,
                                initialIndex = shortsStartIndex,
                                activeVideoKey = activeVideo?.let { "${it.source}:${it.videoId}" },
                                isPlaying = effectiveIsPlaying,
                                isBuffering = effectiveIsBuffering || isResolvingStream,
                                hasRenderedFirstFrame = effectiveHasFirstFrame,
                                playbackFailed = playbackFailedForVideo,
                                store = userStore,
                                playerContent = sharedPlayerSurface,
                                onPageVideoActive = { item ->
                                    startVideo(item, expandWatch = false)
                                },
                                onTogglePlay = { togglePlayPauseUnified() },
                                onRetry = {
                                    activeVideo?.let {
                                        WorldVideosApi.invalidateStreamCache(it)
                                        playbackFailedForVideo = false
                                        startVideo(it, expandWatch = false)
                                    }
                                },
                                onShare = { shareVideo(it) },
                                onOpenComments = { commentsSheetVideo = it },
                                onOpenFullWatch = { item ->
                                    startVideo(item, expandWatch = true)
                                }
                            )
                        }
                    }

                    YouTubeNavTab.SUBS -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            YouTubeTopBar(
                                isDark = isDark,
                                hasUnreadNotifications = userStore.hasUnreadNotifications,
                                onBackToMusic = {
                                    stopPlayback()
                                    onDismiss()
                                },
                                onRefresh = { loadFeed(forceRefresh = true) },
                                onOpenNotifications = {
                                    userStore.markNotificationsRead()
                                    showNotificationsSheet = true
                                },
                                onOpenSearch = {
                                    searchDraft = submittedQuery
                                    isSearchScreenOpen = true
                                }
                            )
                            YouTubeSubscriptionsTab(
                                feedPool = videoList,
                                store = userStore,
                                isDark = isDark,
                                activeVideoId = activeVideo?.videoId,
                                onPlayVideo = { startVideo(it, expandWatch = true) },
                                onMoreClick = { overflowSheetVideo = it }
                            )
                        }
                    }

                    YouTubeNavTab.YOU -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            YouTubeTopBar(
                                isDark = isDark,
                                hasUnreadNotifications = userStore.hasUnreadNotifications,
                                onBackToMusic = {
                                    stopPlayback()
                                    onDismiss()
                                },
                                onRefresh = { loadFeed(forceRefresh = true) },
                                onOpenNotifications = {
                                    userStore.markNotificationsRead()
                                    showNotificationsSheet = true
                                },
                                onOpenSearch = {
                                    searchDraft = submittedQuery
                                    isSearchScreenOpen = true
                                }
                            )
                            YouTubeYouTab(
                                feedPool = videoList,
                                savedVideoIds = savedVideoIds,
                                store = userStore,
                                isDark = isDark,
                                connectedSummary = if (linkedPlatformNames.isNotEmpty()) {
                                    "Linked: ${linkedPlatformNames.joinToString(", ")}"
                                } else {
                                    "Link YouTube, YouTube Music & Spotify"
                                },
                                onOpenConnectedAccounts = { showConnectedAccountsSheet = true },
                                onPlayVideo = { startVideo(it, expandWatch = true) },
                                onOpenSettings = { showSettingsSheet = true }
                            )
                        }
                    }
                }
            }

            // Authentic YouTube 4-Tab Bottom Navigation Bar
            YouTubeBottomNavBar(
                selectedTab = activeTab,
                isDark = isDark,
                onSelectTab = { tab ->
                    if (tab == YouTubeNavTab.SHORTS && activeTab != YouTubeNavTab.SHORTS) {
                        stopPlayback()
                        shortsSessionList = visibleFeed.toList()
                        shortsStartIndex = 0
                        shortsSessionId += 1
                    } else if (tab != YouTubeNavTab.SHORTS && activeTab == YouTubeNavTab.SHORTS) {
                        stopPlayback()
                    }
                    activeTab = tab
                    isWatchExpanded = false
                }
            )
        }

        // Draggable 4-Corner Live Mini-Video Player when minimized (outside Shorts & Watch)
        val currentMiniVid = activeVideo
        if (currentMiniVid != null && !isWatchExpanded && !isFullscreen && activeTab != YouTubeNavTab.SHORTS) {
            CornerMiniVideoPlayer(
                video = currentMiniVid,
                isPlaying = effectiveIsPlaying,
                hasRenderedFirstFrame = effectiveHasFirstFrame,
                currentPositionMs = effectivePositionMs,
                durationMs = effectiveDurationMs,
                playerContent = sharedPlayerSurface,
                onExpand = { isWatchExpanded = true },
                onTogglePlay = { togglePlayPauseUnified() },
                onClose = { stopPlayback() }
            )
        }

        // Full-Screen YouTube Watch Experience
        val watchVideo = activeVideo
        if (watchVideo != null && isWatchExpanded && !isFullscreen) {
            val watchKey = "${watchVideo.source}_${watchVideo.videoId}"
            val relatedList = remember(visibleFeed, watchVideo.videoId) {
                visibleFeed.filterNot { it.videoId == watchVideo.videoId && it.source == watchVideo.source }
            }
            YouTubeWatchScreen(
                video = watchVideo,
                relatedVideos = relatedList,
                isDark = isDark,
                isPlaying = effectiveIsPlaying,
                isBuffering = effectiveIsBuffering || isResolvingStream,
                hasRenderedFirstFrame = effectiveHasFirstFrame,
                useInteractiveWebPlayer = useYoutubeWebFallback,
                playbackFailed = playbackFailedForVideo,
                currentPositionMs = effectivePositionMs,
                durationMs = effectiveDurationMs,
                qualityLabel = if (selectedQuality == VideoQualityCap.AUTO) cleanVideoQualityLabel(effectiveQualityHeight) else selectedQuality.label,
                isAudioOnly = selectedQuality.audioOnly,
                isLiked = userStore.isLiked(watchVideo),
                isDisliked = userStore.isDisliked(watchVideo),
                isSubscribed = userStore.isSubscribed(watchVideo.artistOrChannel),
                isWatchLater = userStore.isWatchLater(watchVideo),
                isDownloaded = savedVideoIds.contains(watchKey),
                downloadProgress = downloadProgressMap[watchKey]?.let { (it * 100f).toInt().coerceIn(0, 100) },
                autoPlayNext = autoPlayNext,
                comments = userStore.getComments(watchVideo),
                playerContent = sharedPlayerSurface,
                onMinimize = { isWatchExpanded = false },
                onTogglePlay = { togglePlayPauseUnified() },
                onRetry = {
                    playbackFailedForVideo = false
                    startVideo(watchVideo, expandWatch = true)
                },
                onSeekTo = { seekToUnified(it) },
                onRewind10s = { seekByDeltaUnified(-10_000L) },
                onForward10s = { seekByDeltaUnified(10_000L) },
                onPrevious = { playPreviousVideo() },
                onNext = { playNextVideo() },
                onOpenSettings = { showSettingsSheet = true },
                onEnterFullscreen = { isFullscreen = true },
                onToggleLike = { userStore.toggleLike(watchVideo) },
                onToggleDislike = { userStore.toggleDislike(watchVideo) },
                onToggleSubscribe = {
                    val nowSub = userStore.toggleSubscribe(watchVideo.artistOrChannel)
                    Toast.makeText(
                        context,
                        if (nowSub) "Subscribed to ${watchVideo.artistOrChannel}" else "Unsubscribed",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onShare = { shareVideo(watchVideo) },
                onDownload = { downloadVideoItem(watchVideo) },
                onToggleWatchLater = {
                    val added = userStore.toggleWatchLater(watchVideo)
                    Toast.makeText(
                        context,
                        if (added) "Saved to Watch later" else "Removed from Watch later",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onToggleAudioOnly = {
                    applyQualityCap(if (selectedQuality.audioOnly) VideoQualityCap.AUTO else VideoQualityCap.AUDIO_ONLY)
                },
                onToggleAutoPlay = { autoPlayNext = it },
                onOpenDescription = { showDescriptionSheet = true },
                onOpenComments = { commentsSheetVideo = watchVideo },
                onOpenSelectCorrectVideo = { showSelectCorrectVideoSheet = true },
                onSelectRelated = { startVideo(it, expandWatch = true) },
                onMoreRelated = { overflowSheetVideo = it }
            )
        }

        // Full-Screen Landscape Player
        if (isFullscreen && activeVideo != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                sharedPlayerSurface()
                if (!effectiveHasFirstFrame && !effectiveIsPlaying) {
                    AsyncImage(
                        model = activeVideo!!.thumbnailUrl,
                        contentDescription = activeVideo!!.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                VideoFullscreenControls(
                    video = activeVideo!!,
                    isPlaying = effectiveIsPlaying,
                    isBuffering = effectiveIsBuffering || isResolvingStream,
                    isMuted = isMuted,
                    currentPositionMs = effectivePositionMs,
                    durationMs = effectiveDurationMs,
                    qualityLabel = if (selectedQuality == VideoQualityCap.AUTO) cleanVideoQualityLabel(effectiveQualityHeight) else selectedQuality.label,
                    speed = playbackSpeed,
                    canSkipPrev = videoList.size > 1,
                    canSkipNext = videoList.size > 1,
                    onPrev = { playPreviousVideo() },
                    onNext = { playNextVideo() },
                    onTogglePlay = { togglePlayPauseUnified() },
                    onSeek = { seekToUnified(it) },
                    onRewind = { seekByDeltaUnified(-10_000L) },
                    onFastForward = { seekByDeltaUnified(10_000L) },
                    onToggleMute = {
                        isMuted = !isMuted
                        exoPlayer.volume = if (isMuted) 0f else 1f
                        ytWebController.setMutedState(isMuted)
                    },
                    onToggleFullscreen = { isFullscreen = false },
                    onOpenSettings = { showSettingsSheet = true },
                    onOpenChannels = null
                )
            }
        }

        // Full-Screen YouTube Search Overlay
        if (isSearchScreenOpen) {
            YouTubeSearchScreen(
                query = searchDraft,
                isDark = isDark,
                history = userStore.searchHistory,
                onQueryChange = { searchDraft = it },
                onSubmitQuery = { q ->
                    val trimmed = q.trim()
                    if (trimmed.isNotEmpty()) {
                        userStore.addSearchQuery(trimmed)
                        submittedQuery = trimmed
                        activeTab = YouTubeNavTab.HOME
                        isSearchScreenOpen = false
                    }
                },
                onRemoveHistory = { userStore.removeSearchQuery(it) },
                onClearHistory = { userStore.clearSearchHistory() },
                onClose = { isSearchScreenOpen = false }
            )
        }
    }

    // Bottom Sheets
    if (showSettingsSheet) {
        VideoPlaybackSettingsSheet(
            preferences = preferences,
            isDark = isDark,
            accent = YouTubeRed,
            currentQuality = selectedQuality,
            currentSpeed = playbackSpeed,
            currentFitMode = fitMode,
            autoPlayNext = autoPlayNext,
            keepScreenOn = keepScreenOn,
            swDecoderFallback = swDecoderFallback,
            onDismiss = { showSettingsSheet = false },
            onSelectQuality = { applyQualityCap(it) },
            onSelectSpeed = { spd ->
                playbackSpeed = spd
                exoPlayer.playbackParameters = PlaybackParameters(spd)
                ytWebController.setPlaybackRate(spd)
            },
            onSelectFitMode = { mode ->
                fitMode = mode
                ytWebController.setZoomFit(mode == VideoFitMode.ZOOM)
            },
            onToggleAutoPlayNext = { autoPlayNext = it },
            onToggleKeepScreenOn = { keepScreenOn = it },
            onToggleSwDecoder = { swDecoderFallback = it },
            onToggleSongVideoMode = onToggleSongVideoMode
        )
    }

    if (showNotificationsSheet) {
        YouTubeNotificationsSheet(
            recentItems = videoList,
            isDark = isDark,
            onSelectVideo = { startVideo(it, expandWatch = true) },
            onDismiss = { showNotificationsSheet = false }
        )
    }

    if (showDescriptionSheet && activeVideo != null) {
        YouTubeDescriptionSheet(
            video = activeVideo!!,
            isDark = isDark,
            onDismiss = { showDescriptionSheet = false }
        )
    }

    val cVideo = commentsSheetVideo
    if (cVideo != null) {
        YouTubeCommentsSheet(
            video = cVideo,
            comments = userStore.getComments(cVideo),
            isDark = isDark,
            onAddComment = { txt -> userStore.addComment(cVideo, txt) },
            onLikeComment = { cid -> userStore.toggleCommentLike(cVideo, cid) },
            onDeleteComment = { cid -> userStore.deleteComment(cVideo, cid) },
            onDismiss = { commentsSheetVideo = null }
        )
    }

    val oVideo = overflowSheetVideo
    if (oVideo != null) {
        YouTubeVideoOverflowSheet(
            video = oVideo,
            isWatchLater = userStore.isWatchLater(oVideo),
            isDark = isDark,
            onPlayNext = { startVideo(oVideo, expandWatch = true) },
            onToggleWatchLater = {
                val added = userStore.toggleWatchLater(oVideo)
                Toast.makeText(
                    context,
                    if (added) "Saved to Watch later" else "Removed from Watch later",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDownload = { downloadVideoItem(oVideo) },
            onShare = { shareVideo(oVideo) },
            onNotInterested = {
                userStore.markNotInterested(oVideo)
                Toast.makeText(context, "Removed from feed", Toast.LENGTH_SHORT).show()
            },
            onOpenSelectCorrectVideo = { showSelectCorrectVideoSheet = true },
            onDismiss = { overflowSheetVideo = null }
        )
    }

    if (showConnectedAccountsSheet) {
        ConnectedAccountsSheet(
            accountsStore = accountsStore,
            isDark = isDark,
            onSynced = {
                loadFeed(forceRefresh = true)
                onAccountsSynced()
            },
            onDismiss = { showConnectedAccountsSheet = false }
        )
    }

    val dlTarget = pendingDownloadItem
    if (dlTarget != null) {
        VideoDownloadDestinationSheet(
            title = "Save Video To",
            isDark = isDark,
            storageStore = storageStore,
            onPickFolder = { folderPickerForDownload.launch(storageStore.customFolderUri()) },
            onConfirm = { mode, remember ->
                storageStore.setMode(mode, alwaysUse = remember)
                pendingDownloadItem = null
                performDownload(dlTarget, mode)
            },
            onDismiss = { pendingDownloadItem = null }
        )
    }

    if (showSelectCorrectVideoSheet && activeVideo != null) {
        val current = activeVideo!!
        SelectCorrectVideoSheet(
            title = current.title,
            artist = current.artistOrChannel,
            currentVideoId = current.videoId,
            isDark = isDark,
            onSelectVideo = { chosen ->
                showSelectCorrectVideoSheet = false
                startVideo(chosen, expandWatch = isWatchExpanded)
                Toast.makeText(context, "Sahi video chal raha hai: ${chosen.title}", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showSelectCorrectVideoSheet = false }
        )
    }
}
