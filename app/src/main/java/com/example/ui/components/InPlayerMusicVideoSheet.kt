package com.example.ui.components

import android.app.Activity
import android.view.WindowManager
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VideoLibrary
import com.example.ui.components.youtube.SelectCorrectVideoSheet
import android.widget.Toast
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import coil.compose.AsyncImage
import com.example.data.model.Track
import com.example.data.remote.ResolvedVideoStream
import com.example.data.remote.WorldVideoItem
import com.example.data.remote.WorldVideosApi
import com.example.player.VideoPlayerFactory
import com.example.player.YouTubeEmbedController
import com.example.player.YouTubeEmbedWebView
import com.example.player.isYouTubeFamily
import com.example.ui.theme.EmeraldPulse
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InPlayerMusicVideoSheet(
    track: Track,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var resolvedVideo by remember(track.id) { mutableStateOf<WorldVideoItem?>(null) }
    var mirrorStreams by remember(track.id) { mutableStateOf<List<ResolvedVideoStream>>(emptyList()) }
    var mirrorIdx by remember(track.id) { mutableIntStateOf(0) }
    var activeSourceLabel by remember(track.id) { mutableStateOf("") }
    var isResolving by remember(track.id) { mutableStateOf(true) }
    var hasRenderedFirstFrame by remember(track.id) { mutableStateOf(false) }
    var resolveJob by remember { mutableStateOf<Job?>(null) }
    var watchdogJob by remember { mutableStateOf<Job?>(null) }
    var swDecoderFallback by remember { mutableStateOf(false) }
    var decoderFallbackRetried by remember(track.id) { mutableStateOf(false) }
    var freshStreamRetried by remember(track.id) { mutableStateOf(false) }
    val triedVideoIds = remember(track.id) { HashSet<String>() }

    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var currentPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var selectedQualityMaxH by remember { mutableIntStateOf(1080) }
    var pendingSeekTargetMs by remember(track.id) { mutableLongStateOf(-1L) }
    var lastSeekIssuedAtMs by remember(track.id) { mutableLongStateOf(0L) }
    var seekFlashSide by remember(track.id) { mutableIntStateOf(0) }
    var seekAccumulatedSec by remember(track.id) { mutableIntStateOf(0) }
    var seekFlashSeq by remember(track.id) { mutableIntStateOf(0) }
    var showSelectCorrectVideoSheet by remember { mutableStateOf(false) }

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

    val trackSelector = remember(swDecoderFallback) {
        VideoPlayerFactory.createTrackSelector(context).apply {
            val maxW = (selectedQualityMaxH * 16) / 9
            parameters = buildUponParameters().setMaxVideoSize(maxW, selectedQualityMaxH).build()
        }
    }
    val exoPlayer = remember(swDecoderFallback) {
        VideoPlayerFactory.createVideoPlayer(
            context = context,
            trackSelector = trackSelector,
            forceSoftwareDecoder = swDecoderFallback
        ).apply {
            volume = if (isMuted) 0f else 1f
            playbackParameters = PlaybackParameters(playbackSpeed)
        }
    }

    fun playStream(stream: ResolvedVideoStream, startPosMs: Long = 0L) {
        useYoutubeWebFallback = false
        ytWebController.pause()
        hasRenderedFirstFrame = false
        activeSourceLabel = stream.sourceLabel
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
            ytWebController.seekToMs(targetMs)
        } else {
            val maxDur = exoPlayer.duration.takeIf { it > 0L } ?: durationMs.coerceAtLeast(0L)
            val clamped = if (maxDur > 0L) targetMs.coerceIn(0L, maxDur) else targetMs.coerceAtLeast(0L)
            exoPlayer.seekTo(clamped)
            currentPositionMs = clamped
        }
    }

    fun seekByDeltaUnified(deltaMs: Long) {
        val now = android.os.SystemClock.elapsedRealtime()
        val livePos = if (useYoutubeWebFallback) {
            ytWebController.currentPositionMs
        } else {
            exoPlayer.currentPosition.coerceAtLeast(currentPositionMs)
        }.coerceAtLeast(0L)
        val basePos = if (pendingSeekTargetMs >= 0L && (now - lastSeekIssuedAtMs) <= 1_400L) {
            pendingSeekTargetMs
        } else {
            livePos
        }
        val maxDur = if (useYoutubeWebFallback) {
            effectiveDurationMs
        } else {
            exoPlayer.duration.takeIf { it > 0L } ?: effectiveDurationMs
        }.coerceAtLeast(0L)
        val rawTarget = basePos + deltaMs
        val clamped = if (maxDur > 0L) rawTarget.coerceIn(0L, maxDur) else rawTarget.coerceAtLeast(0L)
        pendingSeekTargetMs = clamped
        lastSeekIssuedAtMs = now
        seekToUnified(clamped)
    }

    fun togglePlayPauseUnified() {
        if (useYoutubeWebFallback) {
            if (ytWebController.isPlaying) ytWebController.pause() else ytWebController.play()
        } else {
            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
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
                    val cappedFresh = fresh.take(5)
                    mirrorStreams = cappedFresh
                    mirrorIdx = 0
                    playStream(cappedFresh.first(), currentPositionMs.coerceAtLeast(0L))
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
                val chosen = cached.first
                triedVideoIds.add(chosen.videoId)
                resolvedVideo = chosen
                isResolving = false
                hasRenderedFirstFrame = false
                decoderFallbackRetried = false
                freshStreamRetried = false
                webRescueAttempted = false
                ytWebController.pause()
                val capped = cached.second.take(5)
                mirrorStreams = capped
                mirrorIdx = 0
                playStream(capped.first(), 0L)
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
            val match = WorldVideosApi.findAndResolveVideoForTrack(
                track = track,
                excludeVideoIds = if (isRescue) triedVideoIds.toSet() else emptySet()
            )
            if (match == null) {
                useYoutubeWebFallback = false
                isResolving = false
                isBuffering = false
                isPlaying = false
            } else {
                val chosen = match.first
                triedVideoIds.add(chosen.videoId)
                resolvedVideo = chosen
                isResolving = false
                val capped = match.second.take(5)
                mirrorStreams = capped
                mirrorIdx = 0
                val startPos = if (isRescue) effectivePositionMs.coerceAtLeast(0L) else 0L
                if (capped.isNotEmpty()) {
                    playStream(capped.first(), startPos)
                } else if (chosen.isYouTubeFamily()) {
                    activateYoutubeWebFallback(chosen, startPos)
                } else {
                    useYoutubeWebFallback = false
                    isBuffering = false
                    isPlaying = false
                }
            }
        }
    }

    LaunchedEffect(track.id) {
        resolveAndPlay(false)
    }

    // Resume playback if ExoPlayer was rebuilt for software decoder fallback
    LaunchedEffect(exoPlayer) {
        if (!useYoutubeWebFallback) {
            val cur = mirrorStreams.getOrNull(mirrorIdx)
            if (cur != null && mirrorStreams.isNotEmpty()) {
                playStream(cur, currentPositionMs.coerceAtLeast(0L))
            }
        }
    }

    DisposableEffect(effectiveIsPlaying) {
        val window = (view.context as? Activity)?.window
        if (effectiveIsPlaying) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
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
                            val endBuffered = exoPlayer.bufferedPosition.coerceAtLeast(0L)
                            if (exoPlayer.playbackState == Player.STATE_BUFFERING &&
                                endBuffered <= startBuffered + 600L
                            ) {
                                mirrorStreams.getOrNull(mirrorIdx)?.let {
                                    WorldVideosApi.markStreamUrlFailed(it.url)
                                }
                                advanceOrRescue()
                            }
                        }
                    }
                    Player.STATE_READY -> {
                        watchdogJob?.cancel()
                        durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    }
                    else -> {
                        watchdogJob?.cancel()
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                watchdogJob?.cancel()
                mirrorStreams.getOrNull(mirrorIdx)?.let {
                    WorldVideosApi.markStreamUrlFailed(it.url)
                }
                advanceOrRescue()
            }
        }
        val audioSinkListener = VideoPlayerFactory.attachAudioSinkRecoveryListener(
            player = exoPlayer,
            tag = "InPlayerVideoSheet"
        ) {
            mirrorStreams.getOrNull(mirrorIdx)?.let {
                WorldVideosApi.markStreamUrlFailed(it.url)
            }
            scope.launch { advanceOrRescue() }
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

    LaunchedEffect(isPlaying, isBuffering, useYoutubeWebFallback) {
        while (!useYoutubeWebFallback && (isPlaying || isBuffering)) {
            currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            if (exoPlayer.duration > 0L) durationMs = exoPlayer.duration
            delay(200L)
        }
    }

    LaunchedEffect(seekFlashSeq) {
        if (seekFlashSide != 0) {
            delay(950L)
            seekFlashSide = 0
            seekAccumulatedSec = 0
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF090B10),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .navigationBarsPadding()
                .testTag("in_player_music_video_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Music video",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showSelectCorrectVideoSheet = true },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("sheet_video_change_btn")
                    ) {
                        Icon(Icons.Filled.FindReplace, contentDescription = "Sahi video chune", tint = EmeraldPulse, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White.copy(alpha = 0.85f))
                    }
                }
            }

            val latestSeekDelta by rememberUpdatedState { deltaMs: Long -> seekByDeltaUnified(deltaMs) }
            val latestTogglePlay by rememberUpdatedState { togglePlayPauseUnified() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black)
                    .pointerInput(track.id) {
                        detectTapGestures(
                            onTap = { offset ->
                                when {
                                    seekFlashSide == -1 && offset.x < size.width * 0.42f -> {
                                        latestSeekDelta(-10_000L)
                                        seekAccumulatedSec += 10
                                        seekFlashSeq++
                                    }
                                    seekFlashSide == 1 && offset.x > size.width * 0.58f -> {
                                        latestSeekDelta(10_000L)
                                        seekAccumulatedSec += 10
                                        seekFlashSeq++
                                    }
                                    else -> {
                                        seekFlashSide = 0
                                        seekAccumulatedSec = 0
                                        latestTogglePlay()
                                    }
                                }
                            },
                            onDoubleTap = { offset ->
                                when {
                                    offset.x < size.width * 0.45f -> {
                                        latestSeekDelta(-10_000L)
                                        seekAccumulatedSec = if (seekFlashSide == -1) seekAccumulatedSec + 10 else 10
                                        seekFlashSide = -1
                                        seekFlashSeq++
                                    }
                                    offset.x > size.width * 0.55f -> {
                                        latestSeekDelta(10_000L)
                                        seekAccumulatedSec = if (seekFlashSide == 1) seekAccumulatedSec + 10 else 10
                                        seekFlashSide = 1
                                        seekFlashSeq++
                                    }
                                    else -> latestTogglePlay()
                                }
                            }
                        )
                    }
            ) {
                if (useYoutubeWebFallback) {
                    YouTubeEmbedWebView(
                        controller = ytWebController,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (!effectiveHasFirstFrame) {
                        AsyncImage(
                            model = resolvedVideo?.thumbnailUrl?.ifBlank { track.artworkUrl } ?: track.artworkUrl,
                            contentDescription = resolvedVideo?.title ?: track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    ContentFrame(
                        player = exoPlayer,
                        surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
                        keepContentOnReset = false,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (!hasRenderedFirstFrame) {
                        AsyncImage(
                            model = resolvedVideo?.thumbnailUrl?.ifBlank { track.artworkUrl } ?: track.artworkUrl,
                            contentDescription = resolvedVideo?.title ?: track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                if (seekFlashSide != 0) {
                    Box(
                        modifier = Modifier
                            .align(if (seekFlashSide < 0) Alignment.CenterStart else Alignment.CenterEnd)
                            .padding(horizontal = 24.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (seekFlashSide < 0) "-${seekAccumulatedSec.coerceAtLeast(10)}s" else "+${seekAccumulatedSec.coerceAtLeast(10)}s",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (useYoutubeWebFallback) "${ytWebController.qualityHeight}p" else "${selectedQualityMaxH}p",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1
                        )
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
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (isResolving || effectiveIsBuffering) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.70f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(30.dp), strokeWidth = 3.dp, color = EmeraldPulse)
                        Text(
                            text = if (isResolving) "Loading..." else "Buffering...",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = resolvedVideo?.title ?: track.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = resolvedVideo?.artistOrChannel ?: track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(formatSheetDuration(effectivePositionMs), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                val frac = if (effectiveDurationMs > 0L) (effectivePositionMs.toFloat() / effectiveDurationMs.toFloat()).coerceIn(0f, 1f) else 0f
                Slider(
                    value = frac,
                    onValueChange = { if (effectiveDurationMs > 0L) seekToUnified((it * effectiveDurationMs).toLong()) },
                    colors = SliderDefaults.colors(
                        thumbColor = EmeraldPulse,
                        activeTrackColor = EmeraldPulse,
                        inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                    ),
                    modifier = Modifier.weight(1f)
                )
                Text(formatSheetDuration(effectiveDurationMs), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { seekByDeltaUnified(-10_000L) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.FastRewind, contentDescription = "Rewind 10s", tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Spacer(modifier = Modifier.size(16.dp))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(EmeraldPulse)
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(onClick = { togglePlayPauseUnified() }) {
                        Icon(
                            imageVector = if (effectiveIsPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.Black,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.size(16.dp))
                IconButton(
                    onClick = { seekByDeltaUnified(10_000L) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.FastForward, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Speed, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(16.dp))
                    listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { spd ->
                        val isSel = playbackSpeed == spd
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSel) EmeraldPulse else Color(0xFF191D28))
                                .clickable {
                                    playbackSpeed = spd
                                    exoPlayer.playbackParameters = PlaybackParameters(spd)
                                    ytWebController.setPlaybackRate(spd)
                                }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (spd == 1.0f) "1x" else "${spd}x",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal),
                                color = if (isSel) Color.Black else Color.White
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF191D28))
                        .clickable {
                            val nextH = when (selectedQualityMaxH) {
                                1080 -> 720
                                720 -> 480
                                480 -> 360
                                else -> 1080
                            }
                            selectedQualityMaxH = nextH
                            val maxW = (nextH * 16) / 9
                            trackSelector.setParameters(
                                trackSelector.buildUponParameters().setMaxVideoSize(maxW, nextH)
                            )
                            ytWebController.setPreferredQuality(nextH)
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(Icons.Filled.HighQuality, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(16.dp))
                    Text(
                        text = "${selectedQualityMaxH}p",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.90f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showSelectCorrectVideoSheet) {
        val trackKey = track.id.ifBlank { "${track.title}|${track.artist}".lowercase(java.util.Locale.ROOT) }
        SelectCorrectVideoSheet(
            title = track.title,
            artist = track.artist,
            currentVideoId = resolvedVideo?.videoId,
            isDark = true,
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

private fun formatSheetDuration(millis: Long): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0L)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}
