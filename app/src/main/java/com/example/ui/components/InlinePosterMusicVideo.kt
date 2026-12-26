package com.example.ui.components

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import com.example.ui.components.youtube.SelectCorrectVideoSheet
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import coil.compose.AsyncImage
import com.example.data.model.SoundLoopPreferences
import com.example.data.model.Track
import com.example.data.remote.ResolvedVideoStream
import com.example.data.remote.VideoDownloader
import com.example.data.remote.WorldVideoItem
import androidx.compose.runtime.movableContentOf
import com.example.data.remote.WorldVideosApi
import com.example.player.VideoPlayerFactory
import com.example.player.YouTubeEmbedController
import com.example.player.YouTubeEmbedWebView
import com.example.player.isYouTubeFamily
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Reactive 2-way bridge connecting the inline poster music video player directly to
 * Now Playing's main Play/Pause button, main song seeker, and timestamp labels.
 */
internal class InlineVideoSyncController {
    var isPlaying by mutableStateOf(false)
    var isBuffering by mutableStateOf(false)
    var positionMs by mutableLongStateOf(0L)
    var durationMs by mutableLongStateOf(0L)
    var onTogglePlayPause: (() -> Unit)? = null
    var onSeekTo: ((Long) -> Unit)? = null
    var onSeekRelativeMs: ((Long) -> Unit)? = null

    fun reset() {
        isPlaying = false
        isBuffering = false
        positionMs = 0L
        durationMs = 0L
        onTogglePlayPause = null
        onSeekTo = null
        onSeekRelativeMs = null
    }
}

/**
 * Full-featured inline HD music video player rendered directly in place of the song poster
 * inside Now Playing. Includes fullscreen landscape mode, quality, speed, screen fit,
 * auto-play next, keep-screen-on, and software decoding settings.
 */
@OptIn(UnstableApi::class)
@Composable
internal fun InlinePosterMusicVideo(
    track: Track,
    preferences: SoundLoopPreferences,
    accent: Color,
    isDark: Boolean,
    cornerRadius: Dp,
    isFullscreen: Boolean,
    onFullscreenChange: (Boolean) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onExitVideoMode: () -> Unit,
    onToggleSongVideoMode: (Boolean) -> Unit,
    onPauseAudio: () -> Unit = {},
    initialPositionMs: Long = 0L,
    syncController: InlineVideoSyncController? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    var resolvedVideo by remember(track.id) { mutableStateOf<WorldVideoItem?>(null) }
    var mirrorStreams by remember(track.id) { mutableStateOf<List<ResolvedVideoStream>>(emptyList()) }
    var mirrorIdx by remember(track.id) { mutableIntStateOf(0) }
    var activeQualityHeight by remember(track.id) { mutableIntStateOf(1080) }
    var isResolving by remember(track.id) { mutableStateOf(true) }
    var hasRenderedFirstFrame by remember(track.id) { mutableStateOf(false) }
    var resolveJob by remember { mutableStateOf<Job?>(null) }
    var watchdogJob by remember { mutableStateOf<Job?>(null) }
    var decoderFallbackRetried by remember(track.id) { mutableStateOf(false) }
    var freshStreamRetried by remember(track.id) { mutableStateOf(false) }
    val triedVideoIds = remember(track.id) { HashSet<String>() }
    val seekStepSeconds = preferences.seekStepSeconds.coerceIn(5, 30)
    val seekStepMs = seekStepSeconds * 1000L
    val doubleTapEnabled = preferences.doubleTapSeekEnabled

    var showControls by remember { mutableStateOf(true) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showSelectCorrectVideoSheet by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var currentPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(track.durationMs.coerceAtLeast(0L)) }
    var pendingSeekTargetMs by remember(track.id) { mutableLongStateOf(-1L) }
    var lastSeekIssuedAtMs by remember(track.id) { mutableLongStateOf(0L) }
    var seekFlashSide by remember(track.id) { mutableIntStateOf(0) }
    var seekAccumulatedSec by remember(track.id) { mutableIntStateOf(0) }
    var seekFlashSeq by remember(track.id) { mutableIntStateOf(0) }

    var selectedQuality by remember { mutableStateOf(VideoQualityCap.AUTO) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var fitMode by remember { mutableStateOf(VideoFitMode.FIT) }
    var autoPlayNext by remember { mutableStateOf(true) }
    var keepScreenOn by remember { mutableStateOf(true) }
    var swDecoderFallback by remember { mutableStateOf(false) }

    val ytWebController = remember { YouTubeEmbedController(context) }
    var useYoutubeWebFallback by remember { mutableStateOf(false) }
    var webRescueAttempted by remember(track.id) { mutableStateOf(false) }

    val effectiveIsPlaying = if (useYoutubeWebFallback) ytWebController.isPlaying else isPlaying
    val effectiveIsBuffering = if (useYoutubeWebFallback) ytWebController.isBuffering else isBuffering
    val effectiveHasFirstFrame = if (useYoutubeWebFallback) ytWebController.hasRenderedFirstFrame else hasRenderedFirstFrame
    val effectivePositionMs = if (useYoutubeWebFallback) ytWebController.currentPositionMs else currentPositionMs
    val effectiveDurationMs = if (useYoutubeWebFallback) {
        ytWebController.durationMs.takeIf { it > 0L }
            ?: resolvedVideo?.durationSec?.takeIf { it > 0L }?.times(1000L)
            ?: track.durationMs.coerceAtLeast(0L)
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
            repeatMode = Player.REPEAT_MODE_OFF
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

    fun playStream(stream: ResolvedVideoStream, startPosMs: Long = 0L) {
        useYoutubeWebFallback = false
        ytWebController.pause()
        hasRenderedFirstFrame = false
        activeQualityHeight = stream.qualityHeight
        exoPlayer.stop()
        exoPlayer.setMediaSource(VideoPlayerFactory.buildMediaSource(stream))
        if (startPosMs > 0L) exoPlayer.seekTo(startPosMs)
        exoPlayer.playWhenReady = true
        exoPlayer.prepare()
    }

    fun activateYoutubeWebFallback(item: WorldVideoItem, startPosMs: Long = 0L) {
        // Rescue silently via native ExoPlayer cross-platform mirrors (never show YouTube bot-check iframe)
        resolveJob?.cancel()
        isResolving = true
        resolveJob = scope.launch {
            val rescued = runCatching {
                WorldVideosApi.resolveFallbackStreamsByTitle(item, excludeIds = triedVideoIds.toSet())
            }.getOrNull()
            if (rescued != null && rescued.second.isNotEmpty()) {
                triedVideoIds.add(rescued.first.videoId)
                resolvedVideo = rescued.first
                isResolving = false
                mirrorStreams = rescued.second
                mirrorIdx = 0
                playStream(rescued.second.first(), startPosMs)
            } else {
                val trackBackup = runCatching {
                    WorldVideosApi.findAndResolveVideoForTrack(track, excludeVideoIds = triedVideoIds.toSet())
                }.getOrNull()
                isResolving = false
                if (trackBackup != null && trackBackup.second.isNotEmpty()) {
                    triedVideoIds.add(trackBackup.first.videoId)
                    resolvedVideo = trackBackup.first
                    mirrorStreams = trackBackup.second
                    mirrorIdx = 0
                    playStream(trackBackup.second.first(), startPosMs)
                } else {
                    isBuffering = false
                    isPlaying = false
                }
            }
        }
    }

    fun seekToUnified(targetMs: Long) {
        if (useYoutubeWebFallback) {
            val maxDur = effectiveDurationMs.coerceAtLeast(0L)
            val clamped = if (maxDur > 0L) targetMs.coerceIn(0L, maxDur) else targetMs.coerceAtLeast(0L)
            ytWebController.seekToMs(clamped)
            syncController?.positionMs = clamped
        } else {
            val maxDur = exoPlayer.duration.takeIf { it > 0L } ?: durationMs.coerceAtLeast(0L)
            val clamped = if (maxDur > 0L) targetMs.coerceIn(0L, maxDur) else targetMs.coerceAtLeast(0L)
            exoPlayer.seekTo(clamped)
            currentPositionMs = clamped
            syncController?.positionMs = clamped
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
            effectiveDurationMs.coerceAtLeast(0L)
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
                onPauseAudio()
                ytWebController.play()
            }
        } else {
            if (exoPlayer.isPlaying || (exoPlayer.playWhenReady && exoPlayer.playbackState == Player.STATE_BUFFERING)) {
                exoPlayer.pause()
            } else if (exoPlayer.playbackState == Player.STATE_IDLE && mirrorStreams.isNotEmpty()) {
                onPauseAudio()
                playStream(mirrorStreams[mirrorIdx.coerceIn(0, mirrorStreams.lastIndex)], currentPositionMs.coerceAtLeast(0L))
            } else {
                onPauseAudio()
                exoPlayer.play()
            }
        }
    }

    fun advanceOrRescue() {
        val next = mirrorIdx + 1
        if (next < mirrorStreams.size) {
            mirrorIdx = next
            playStream(mirrorStreams[next], currentPositionMs.coerceAtLeast(0L))
        } else if (!decoderFallbackRetried && !swDecoderFallback && mirrorStreams.isNotEmpty()) {
            decoderFallbackRetried = true
            mirrorIdx = 0
            swDecoderFallback = true
        } else if (!freshStreamRetried && resolvedVideo != null) {
            val cur = resolvedVideo!!
            freshStreamRetried = true
            isResolving = true
            resolveJob?.cancel()
            resolveJob = scope.launch {
                WorldVideosApi.invalidateStreamCache(cur)
                val fresh = runCatching {
                    WorldVideosApi.resolvePlayableStreams(cur, allowTitleFallback = true)
                }.getOrDefault(emptyList())
                isResolving = false
                if (fresh.isNotEmpty()) {
                    mirrorStreams = fresh
                    mirrorIdx = 0
                    playStream(fresh.first(), currentPositionMs.coerceAtLeast(0L))
                } else {
                    activateYoutubeWebFallback(cur, currentPositionMs.coerceAtLeast(0L))
                }
            }
        } else {
            isResolving = false
            isBuffering = false
            isPlaying = false
        }
    }

    fun resolveAndPlay(isRescue: Boolean = false) {
        resolveJob?.cancel()
        if (!isRescue) {
            val cached = WorldVideosApi.peekCachedVideoForTrack(track)
            if (cached != null && cached.second.isNotEmpty()) {
                val chosenItem = cached.first
                triedVideoIds.add(chosenItem.videoId)
                resolvedVideo = chosenItem
                isResolving = false
                hasRenderedFirstFrame = false
                decoderFallbackRetried = false
                freshStreamRetried = false
                webRescueAttempted = false
                ytWebController.pause()
                currentPositionMs = initialPositionMs.coerceAtLeast(0L)
                mirrorStreams = cached.second.take(5)
                mirrorIdx = 0
                playStream(cached.second.first(), initialPositionMs.coerceAtLeast(0L))
                return
            }
        }
        resolveJob = scope.launch {
            isResolving = true
            hasRenderedFirstFrame = false
            decoderFallbackRetried = false
            freshStreamRetried = false
            webRescueAttempted = false
            ytWebController.pause()
            if (!isRescue) {
                currentPositionMs = initialPositionMs.coerceAtLeast(0L)
            }
            val match = WorldVideosApi.findAndResolveVideoForTrack(
                track = track,
                excludeVideoIds = if (isRescue) triedVideoIds.toSet() else emptySet()
            )
            if (match == null) {
                useYoutubeWebFallback = false
                isResolving = false
                isBuffering = false
                isPlaying = false
                onExitVideoMode()
            } else {
                val chosenItem = match.first
                triedVideoIds.add(chosenItem.videoId)
                resolvedVideo = chosenItem
                isResolving = false
                mirrorStreams = match.second.take(5)
                mirrorIdx = 0
                val startPos = if (isRescue) effectivePositionMs.coerceAtLeast(0L) else initialPositionMs.coerceAtLeast(0L)
                if (match.second.isNotEmpty()) {
                    playStream(match.second.first(), startPos)
                } else if (chosenItem.isYouTubeFamily()) {
                    activateYoutubeWebFallback(chosenItem, startPos)
                } else {
                    useYoutubeWebFallback = false
                    isBuffering = false
                    isPlaying = false
                }
            }
        }
    }

    val latestAdvance by rememberUpdatedState(::advanceOrRescue)
    val latestOnNext by rememberUpdatedState(onNext)
    val latestAutoPlay by rememberUpdatedState(autoPlayNext)

    LaunchedEffect(track.id) {
        onPauseAudio()
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        resolveAndPlay(false)
    }

    LaunchedEffect(exoPlayer) {
        if (!useYoutubeWebFallback) {
            val cur = mirrorStreams.getOrNull(mirrorIdx)
            if (cur != null && mirrorStreams.isNotEmpty()) {
                playStream(cur, currentPositionMs.coerceAtLeast(0L))
            }
        }
    }

    LaunchedEffect(showControls, effectiveIsPlaying, isFullscreen) {
        if (showControls && effectiveIsPlaying && !isFullscreen) {
            delay(3_600L)
            showControls = false
        }
    }

    LaunchedEffect(seekFlashSeq) {
        if (seekFlashSide != 0) {
            delay(950L)
            seekFlashSide = 0
            seekAccumulatedSec = 0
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
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
            }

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
                            var lastBuffered = startBuffered
                            while (checks < maxChecks) {
                                delay(750L)
                                checks++
                                if (exoPlayer.playbackState != Player.STATE_BUFFERING || exoPlayer.isPlaying) {
                                    return@launch
                                }
                                val curBuf = exoPlayer.bufferedPosition.coerceAtLeast(0L)
                                if (curBuf > lastBuffered + 600L) {
                                    lastBuffered = curBuf
                                }
                            }
                            // Only switch mirror if buffering genuinely stalled (buffer stopped advancing)
                            val finalBuffered = exoPlayer.bufferedPosition.coerceAtLeast(0L)
                            if (exoPlayer.playbackState == Player.STATE_BUFFERING &&
                                finalBuffered <= startBuffered + 600L
                            ) {
                                mirrorStreams.getOrNull(mirrorIdx)?.let {
                                    WorldVideosApi.markStreamUrlFailed(it.url)
                                }
                                latestAdvance()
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
                        if (latestAutoPlay) latestOnNext()
                    }
                    else -> watchdogJob?.cancel()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                watchdogJob?.cancel()
                mirrorStreams.getOrNull(mirrorIdx)?.let {
                    WorldVideosApi.markStreamUrlFailed(it.url)
                }
                latestAdvance()
            }
        }
        val audioSinkListener = VideoPlayerFactory.attachAudioSinkRecoveryListener(
            player = exoPlayer,
            tag = "InlinePosterVideo"
        ) {
            mirrorStreams.getOrNull(mirrorIdx)?.let {
                WorldVideosApi.markStreamUrlFailed(it.url)
            }
            scope.launch { latestAdvance() }
        }
        exoPlayer.addListener(listener)
        onDispose {
            resolveJob?.cancel()
            watchdogJob?.cancel()
            exoPlayer.removeAnalyticsListener(audioSinkListener)
            exoPlayer.removeListener(listener)
            exoPlayer.stop()
            exoPlayer.release()
        }
    }

    DisposableEffect(ytWebController) {
        ytWebController.onEnded = {
            if (latestAutoPlay) latestOnNext()
        }
        ytWebController.onError = { _ ->
            val current = resolvedVideo
            if (current != null && !webRescueAttempted) {
                webRescueAttempted = true
                resolveJob?.cancel()
                resolveJob = scope.launch {
                    val alt = runCatching {
                        WorldVideosApi.resolvePlayableStreams(current, allowTitleFallback = true)
                    }.getOrDefault(emptyList())
                    if (alt.isNotEmpty()) {
                        mirrorStreams = alt
                        mirrorIdx = 0
                        playStream(alt.first(), ytWebController.currentPositionMs.coerceAtLeast(0L))
                    }
                }
            }
        }
        onDispose {
            ytWebController.release()
        }
    }

    // Keep the main player's Play/Pause button & song seeker directly wired to this video player
    DisposableEffect(syncController, exoPlayer, ytWebController, useYoutubeWebFallback) {
        syncController?.onTogglePlayPause = {
            togglePlayPauseUnified()
        }
        syncController?.onSeekTo = { targetMs ->
            seekToUnified(targetMs)
        }
        syncController?.onSeekRelativeMs = { deltaMs ->
            seekToUnified(effectivePositionMs + deltaMs)
        }
        onDispose {
            syncController?.onTogglePlayPause = null
            syncController?.onSeekTo = null
            syncController?.onSeekRelativeMs = null
        }
    }

    LaunchedEffect(
        syncController,
        effectiveIsPlaying,
        effectiveIsBuffering,
        isResolving,
        effectivePositionMs,
        effectiveDurationMs
    ) {
        syncController?.isPlaying = effectiveIsPlaying
        syncController?.isBuffering = isResolving || effectiveIsBuffering
        syncController?.positionMs = effectivePositionMs
        syncController?.durationMs = effectiveDurationMs
    }

    LaunchedEffect(isPlaying, isBuffering, useYoutubeWebFallback) {
        while (!useYoutubeWebFallback && (isPlaying || isBuffering)) {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            currentPositionMs = pos
            syncController?.positionMs = pos
            if (exoPlayer.duration > 0L) {
                durationMs = exoPlayer.duration
                syncController?.durationMs = exoPlayer.duration
            }
            delay(250L)
        }
    }

    BackHandler(enabled = isFullscreen) {
        onFullscreenChange(false)
    }

    val qualityText = if (selectedQuality == VideoQualityCap.AUTO) {
        cleanVideoQualityLabel(effectiveQualityHeight)
    } else {
        selectedQuality.label
    }

    val videoMeta = resolvedVideo ?: WorldVideoItem(
        id = "track_${track.id}",
        videoId = track.id,
        source = "Video",
        title = track.title,
        artistOrChannel = track.artist,
        category = "Music",
        durationText = formatVideoDuration(durationMs),
        durationSec = durationMs / 1000L,
        viewsText = "",
        resolutionLabel = qualityText,
        thumbnailUrl = track.artworkUrl.orEmpty()
    )

    if (isFullscreen) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black)
                .testTag("inline_video_fullscreen")
        ) {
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
            if (!effectiveHasFirstFrame) {
                AsyncImage(
                    model = videoMeta.thumbnailUrl.ifBlank { track.artworkUrl },
                    contentDescription = videoMeta.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            VideoFullscreenControls(
                video = videoMeta,
                isPlaying = effectiveIsPlaying,
                isBuffering = effectiveIsBuffering || isResolving,
                isMuted = isMuted,
                currentPositionMs = effectivePositionMs,
                durationMs = effectiveDurationMs,
                qualityLabel = qualityText,
                speed = playbackSpeed,
                canSkipPrev = true,
                canSkipNext = true,
                onPrev = onPrev,
                onNext = onNext,
                onTogglePlay = { togglePlayPauseUnified() },
                onSeek = { seekToUnified(it) },
                onRewind = { seekByDeltaUnified(-seekStepMs) },
                onFastForward = { seekByDeltaUnified(seekStepMs) },
                onToggleMute = {
                    isMuted = !isMuted
                    exoPlayer.volume = if (isMuted) 0f else 1f
                    ytWebController.setMutedState(isMuted)
                },
                onToggleFullscreen = { onFullscreenChange(false) },
                onOpenSettings = { showSettingsSheet = true }
            )
        }
    } else {
        val shape = RoundedCornerShape(cornerRadius)
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(shape)
                    .background(Color.Black)
                    .border(
                        width = 0.9.dp,
                        color = if (isDark) Color.White.copy(alpha = 0.18f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        shape = shape
                    )
                    .pointerInput(track.id, doubleTapEnabled, seekStepMs) {
                        detectTapGestures(
                            onTap = { offset ->
                                when {
                                    doubleTapEnabled && seekFlashSide == -1 && offset.x < size.width * 0.45f -> {
                                        seekByDeltaUnified(-seekStepMs)
                                        seekAccumulatedSec += seekStepSeconds
                                        seekFlashSeq++
                                    }
                                    doubleTapEnabled && seekFlashSide == 1 && offset.x > size.width * 0.55f -> {
                                        seekByDeltaUnified(seekStepMs)
                                        seekAccumulatedSec += seekStepSeconds
                                        seekFlashSeq++
                                    }
                                    else -> {
                                        seekFlashSide = 0
                                        seekAccumulatedSec = 0
                                        showControls = !showControls
                                    }
                                }
                            },
                            onDoubleTap = if (doubleTapEnabled) {
                                { offset ->
                                    if (offset.x < size.width / 2f) {
                                        seekByDeltaUnified(-seekStepMs)
                                        seekAccumulatedSec = if (seekFlashSide == -1) seekAccumulatedSec + seekStepSeconds else seekStepSeconds
                                        seekFlashSide = -1
                                    } else {
                                        seekByDeltaUnified(seekStepMs)
                                        seekAccumulatedSec = if (seekFlashSide == 1) seekAccumulatedSec + seekStepSeconds else seekStepSeconds
                                        seekFlashSide = 1
                                    }
                                    seekFlashSeq++
                                    showControls = true
                                }
                            } else null
                        )
                    }
                    .testTag("inline_poster_video_player")
            ) {
                if (useYoutubeWebFallback) {
                    sharedYtWebView()
                    if (effectiveHasFirstFrame) {
                        // Intercept raw WebView clicks once playing so tap/double-tap works consistently
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(track.id, doubleTapEnabled, seekStepMs) {
                                    detectTapGestures(
                                        onTap = { offset ->
                                            when {
                                                doubleTapEnabled && seekFlashSide == -1 && offset.x < size.width * 0.45f -> {
                                                    seekByDeltaUnified(-seekStepMs)
                                                    seekAccumulatedSec += seekStepSeconds
                                                    seekFlashSeq++
                                                }
                                                doubleTapEnabled && seekFlashSide == 1 && offset.x > size.width * 0.55f -> {
                                                    seekByDeltaUnified(seekStepMs)
                                                    seekAccumulatedSec += seekStepSeconds
                                                    seekFlashSeq++
                                                }
                                                else -> {
                                                    seekFlashSide = 0
                                                    seekAccumulatedSec = 0
                                                    showControls = !showControls
                                                }
                                            }
                                        },
                                        onDoubleTap = if (doubleTapEnabled) {
                                            { offset ->
                                                if (offset.x < size.width / 2f) {
                                                    seekByDeltaUnified(-seekStepMs)
                                                    seekAccumulatedSec = if (seekFlashSide == -1) seekAccumulatedSec + seekStepSeconds else seekStepSeconds
                                                    seekFlashSide = -1
                                                } else {
                                                    seekByDeltaUnified(seekStepMs)
                                                    seekAccumulatedSec = if (seekFlashSide == 1) seekAccumulatedSec + seekStepSeconds else seekStepSeconds
                                                    seekFlashSide = 1
                                                }
                                                seekFlashSeq++
                                                showControls = true
                                            }
                                        } else null
                                    )
                                }
                        )
                    }
                } else {
                    ContentFrame(
                        player = exoPlayer,
                        surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
                        contentScale = fitMode.contentScale,
                        keepContentOnReset = false,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (!effectiveHasFirstFrame) {
                    AsyncImage(
                        model = videoMeta.thumbnailUrl.ifBlank { track.artworkUrl },
                        contentDescription = videoMeta.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Multi-tap seek accumulation badge (-10s/-20s/+10s/+20s...)
                if (seekFlashSide != 0) {
                    Box(
                        modifier = Modifier
                            .align(if (seekFlashSide < 0) Alignment.CenterStart else Alignment.CenterEnd)
                            .padding(horizontal = 24.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = if (seekFlashSide < 0) "-${seekAccumulatedSec.coerceAtLeast(seekStepSeconds)}s" else "+${seekAccumulatedSec.coerceAtLeast(seekStepSeconds)}s",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Auto-hiding inline overlay controls
                AnimatedVisibility(
                    visible = showControls || isResolving || effectiveIsBuffering,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.30f))
                    ) {
                        // Top bar: Quality pill + Mute + Settings + Fullscreen
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent)
                                    )
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .clickable { showSettingsSheet = true }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (playbackSpeed == 1.0f) qualityText else "$qualityText • ${playbackSpeed}×",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val dlProgressMap by VideoDownloader.progressMap.collectAsState()
                                val savedIds by VideoDownloader.savedVideoIds.collectAsState()
                                val dlKey = resolvedVideo?.let { "${it.source}_${it.videoId}" }.orEmpty()
                                val dlPct = if (dlKey.isNotEmpty()) dlProgressMap[dlKey] else null
                                val isSaved = dlKey.isNotEmpty() && dlKey in savedIds
                                if (resolvedVideo != null) {
                                    IconButton(
                                        onClick = {
                                            val item = resolvedVideo ?: return@IconButton
                                            if (dlPct != null) return@IconButton
                                            Toast.makeText(context, "Downloading to Movies/SoundLoop...", Toast.LENGTH_SHORT).show()
                                            scope.launch {
                                                val res = VideoDownloader.downloadVideoToPhoneStorage(context, item)
                                                if (res.isSuccess) {
                                                    Toast.makeText(context, "Saved to Movies/SoundLoop", Toast.LENGTH_LONG).show()
                                                } else {
                                                    Toast.makeText(context, "Couldn't download video", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("inline_video_download_btn")
                                    ) {
                                        when {
                                            dlPct != null -> CircularProgressIndicator(
                                                progress = { dlPct },
                                                color = Color.White,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            isSaved -> Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = "Saved to phone",
                                                tint = Color(0xFF4ADE80),
                                                modifier = Modifier.size(19.dp)
                                            )
                                            else -> Icon(
                                                imageVector = Icons.Filled.Download,
                                                contentDescription = "Download video",
                                                tint = Color.White,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        isMuted = !isMuted
                                        exoPlayer.volume = if (isMuted) 0f else 1f
                                        ytWebController.setMutedState(isMuted)
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Mute",
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { showSelectCorrectVideoSheet = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("inline_video_change_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.FindReplace,
                                        contentDescription = "Sahi video chune",
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { showSettingsSheet = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("inline_video_settings_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Settings,
                                        contentDescription = "Video settings",
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onFullscreenChange(true) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("inline_video_fullscreen_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Fullscreen,
                                        contentDescription = "Fullscreen",
                                        tint = Color.White,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }

                        // Clean center controls / spinner only (no error boxes)
                        if (isResolving || effectiveIsBuffering) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(34.dp)
                            )
                        } else {
                                Row(
                                    modifier = Modifier.align(Alignment.Center),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { seekToUnified((effectivePositionMs - seekStepMs).coerceAtLeast(0L)) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.FastRewind, contentDescription = "Rewind ${seekStepSeconds}s", tint = Color.White, modifier = Modifier.size(26.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.92f))
                                            .clickable { togglePlayPauseUnified() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (effectiveIsPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = "Play or pause",
                                            tint = Color.Black,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { seekToUnified((effectivePositionMs + seekStepMs).coerceAtMost(effectiveDurationMs.coerceAtLeast(0L))) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.FastForward, contentDescription = "Forward ${seekStepSeconds}s", tint = Color.White, modifier = Modifier.size(26.dp))
                                    }
                                }
                        }

                        // Bottom seek bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                                    )
                                )
                                .padding(horizontal = 10.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(formatVideoDuration(effectivePositionMs), style = MaterialTheme.typography.labelSmall, color = Color.White)
                            val frac = if (effectiveDurationMs > 0L) (effectivePositionMs.toFloat() / effectiveDurationMs.toFloat()).coerceIn(0f, 1f) else 0f
                            Slider(
                                value = frac,
                                onValueChange = { if (effectiveDurationMs > 0L) seekToUnified((it * effectiveDurationMs).toLong()) },
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color.White,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Text(formatVideoDuration(effectiveDurationMs), style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        VideoPlaybackSettingsSheet(
            preferences = preferences,
            isDark = isDark,
            accent = accent,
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

    if (showSelectCorrectVideoSheet) {
        val trackKey = track.id.ifBlank { "${track.title}|${track.artist}".lowercase(java.util.Locale.ROOT) }
        SelectCorrectVideoSheet(
            title = track.title,
            artist = track.artist,
            currentVideoId = resolvedVideo?.videoId,
            isDark = isDark,
            onSelectVideo = { chosen ->
                showSelectCorrectVideoSheet = false
                WorldVideosApi.setTrackVideoOverride(trackKey, chosen)
                resolvedVideo = chosen
                isResolving = true
                scope.launch {
                    val fresh = WorldVideosApi.resolvePlayableStreams(chosen, allowTitleFallback = false)
                    isResolving = false
                    if (fresh.isNotEmpty()) {
                        mirrorStreams = fresh.take(5)
                        mirrorIdx = 0
                        playStream(fresh.first(), currentPositionMs.coerceAtLeast(0L))
                    } else {
                        activateYoutubeWebFallback(chosen, currentPositionMs.coerceAtLeast(0L))
                    }
                }
                Toast.makeText(context, "Sahi video set ho gaya: ${chosen.title}", Toast.LENGTH_SHORT).show()
            },
            onResetToAuto = {
                showSelectCorrectVideoSheet = false
                WorldVideosApi.clearTrackVideoOverride(trackKey)
                resolveAndPlay(false)
                Toast.makeText(context, "Auto video mode par reset ho gaya", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showSelectCorrectVideoSheet = false }
        )
    }

}

