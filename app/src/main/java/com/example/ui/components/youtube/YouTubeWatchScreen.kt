package com.example.ui.components.youtube

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.remote.WorldVideoItem
import com.example.ui.components.formatVideoDuration
import com.example.ui.theme.EmeraldPulse
import kotlinx.coroutines.delay

@Composable
internal fun YouTubeWatchScreen(
    video: WorldVideoItem,
    relatedVideos: List<WorldVideoItem>,
    isDark: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    hasRenderedFirstFrame: Boolean,
    useInteractiveWebPlayer: Boolean = false,
    playbackFailed: Boolean = false,
    currentPositionMs: Long,
    durationMs: Long,
    qualityLabel: String,
    isAudioOnly: Boolean,
    isLiked: Boolean,
    isDisliked: Boolean,
    isSubscribed: Boolean,
    isWatchLater: Boolean,
    isDownloaded: Boolean,
    downloadProgress: Int?,
    autoPlayNext: Boolean,
    comments: List<YouTubeComment>,
    playerContent: @Composable () -> Unit,
    onMinimize: () -> Unit,
    onTogglePlay: () -> Unit,
    onRetry: () -> Unit = {},
    onSeekTo: (Long) -> Unit,
    onRewind10s: () -> Unit,
    onForward10s: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenSettings: () -> Unit,
    onEnterFullscreen: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleDislike: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onShare: () -> Unit,
    onDownload: () -> Unit,
    onToggleWatchLater: () -> Unit,
    onToggleAudioOnly: () -> Unit,
    onToggleAutoPlay: (Boolean) -> Unit,
    onOpenDescription: () -> Unit,
    onOpenComments: () -> Unit,
    onOpenSelectCorrectVideo: () -> Unit = {},
    onSelectRelated: (WorldVideoItem) -> Unit,
    onMoreRelated: (WorldVideoItem) -> Unit
) {
    val bg = if (isDark) YouTubeDarkBg else Color(0xFFF6F7F9)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) YouTubeMutedDark else Color(0xFF64748B)

    var showControls by remember(video.videoId) { mutableStateOf(!useInteractiveWebPlayer) }
    var seekFlashSide by remember { mutableIntStateOf(0) }
    var seekAccumulatedSec by remember { mutableIntStateOf(0) }
    var seekFlashSeq by remember { mutableIntStateOf(0) }
    var revealWebAfterDelay by remember(video.videoId) { mutableStateOf(false) }
    val latestRewind10s by rememberUpdatedState(onRewind10s)
    val latestForward10s by rememberUpdatedState(onForward10s)
    val latestOnTogglePlay by rememberUpdatedState(onTogglePlay)
    val density = LocalDensity.current
    val minimizeThresholdPx = remember(density) { with(density) { 68.dp.toPx() } }
    var swipeDragOffsetY by remember(video.videoId) { mutableFloatStateOf(0f) }
    val animatedDragY by animateFloatAsState(
        targetValue = swipeDragOffsetY,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 460f),
        label = "watch_swipe_down_y"
    )
    val dragProgress = (animatedDragY / (minimizeThresholdPx * 2.2f)).coerceIn(0f, 1f)

    LaunchedEffect(video.videoId, useInteractiveWebPlayer) {
        if (useInteractiveWebPlayer) {
            delay(1_200L)
            revealWebAfterDelay = true
        }
    }

    LaunchedEffect(showControls, isPlaying) {
        if (showControls && isPlaying) {
            delay(3_000L)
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = animatedDragY.coerceAtLeast(0f)
                val s = 1f - (dragProgress * 0.06f)
                scaleX = s
                scaleY = s
            }
            .background(bg)
            .statusBarsPadding()
            .testTag("sl_watch_screen")
    ) {
        // Edge-to-edge 16:9 SoundLoop Video Player Stage (swipe down to minimize to corner mini-video)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black)
                .pointerInput(video.videoId, onMinimize) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (swipeDragOffsetY >= minimizeThresholdPx) {
                                swipeDragOffsetY = 0f
                                onMinimize()
                            } else {
                                swipeDragOffsetY = 0f
                            }
                        },
                        onDragCancel = { swipeDragOffsetY = 0f },
                        onVerticalDrag = { change, dragAmount ->
                            val next = (swipeDragOffsetY + dragAmount).coerceAtLeast(0f)
                            if (next > 0f || dragAmount > 0f) {
                                change.consume()
                                swipeDragOffsetY = next
                            }
                        }
                    )
                }
                .then(
                    if (!useInteractiveWebPlayer) {
                        Modifier.pointerInput(video.videoId) {
                            detectTapGestures(
                                onTap = { offset ->
                                    when {
                                        seekFlashSide == -1 && offset.x < size.width * 0.45f -> {
                                            latestRewind10s()
                                            seekAccumulatedSec += 10
                                            seekFlashSeq++
                                        }
                                        seekFlashSide == 1 && offset.x > size.width * 0.55f -> {
                                            latestForward10s()
                                            seekAccumulatedSec += 10
                                            seekFlashSeq++
                                        }
                                        else -> {
                                            seekFlashSide = 0
                                            seekAccumulatedSec = 0
                                            showControls = !showControls
                                        }
                                    }
                                },
                                onDoubleTap = { offset ->
                                    if (offset.x < size.width * 0.45f) {
                                        latestRewind10s()
                                        seekAccumulatedSec = if (seekFlashSide == -1) seekAccumulatedSec + 10 else 10
                                        seekFlashSide = -1
                                        seekFlashSeq++
                                    } else if (offset.x > size.width * 0.55f) {
                                        latestForward10s()
                                        seekAccumulatedSec = if (seekFlashSide == 1) seekAccumulatedSec + 10 else 10
                                        seekFlashSide = 1
                                        seekFlashSeq++
                                    } else {
                                        latestOnTogglePlay()
                                    }
                                }
                            )
                        }
                    } else Modifier
                )
        ) {
            playerContent()

            val shouldShowThumb = !isAudioOnly && !hasRenderedFirstFrame && !isPlaying && !(useInteractiveWebPlayer && revealWebAfterDelay)
            if (shouldShowThumb) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (isAudioOnly) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0E1118)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AsyncImage(
                            model = video.thumbnailUrl,
                            contentDescription = video.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Text("Audio mode", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Minimal always-accessible top bar when WebView interactive mode is active (so taps pass straight to the player!)
            if (useInteractiveWebPlayer) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.58f), Color.Transparent))
                        )
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onMinimize,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sl_minimize_btn")
                    ) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Minimize player", tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .clickable(onClick = onOpenSettings)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(qualityLabel, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        IconButton(onClick = onEnterFullscreen, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Filled.Fullscreen, contentDescription = "Fullscreen", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        IconButton(onClick = onOpenSettings, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            // Double-tap seek feedback ripple with live accumulated step (+10s, +20s, +30s...)
            androidx.compose.animation.AnimatedVisibility(
                visible = !useInteractiveWebPlayer && seekFlashSide == -1,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 34.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.FastRewind, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                    Text("-${seekAccumulatedSec.coerceAtLeast(10)}s", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = !useInteractiveWebPlayer && seekFlashSide == 1,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 34.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.FastForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                    Text("+${seekAccumulatedSec.coerceAtLeast(10)}s", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Native ExoPlayer Controls Overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = !useInteractiveWebPlayer && (showControls || isBuffering || playbackFailed),
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.60f),
                                    Color.Black.copy(alpha = 0.16f),
                                    Color.Black.copy(alpha = 0.66f)
                                )
                            )
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onMinimize,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sl_minimize_btn")
                        ) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Minimize player", tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.52f))
                                    .border(0.6.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                                    .clickable(onClick = onOpenSettings)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(qualityLabel, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("sl_player_settings_btn")
                            ) {
                                Icon(Icons.Filled.Settings, contentDescription = "Playback settings", tint = Color.White, modifier = Modifier.size(21.dp))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(26.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onPrevious, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                        if (isBuffering) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(color = EmeraldPulse, strokeWidth = 3.dp, modifier = Modifier.size(44.dp))
                                Text("Loading HD video...", color = Color.White.copy(alpha = 0.88f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                        } else if (playbackFailed) {
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.Black.copy(alpha = 0.68f))
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                                    .clickable(onClick = onRetry)
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("sl_retry_video_btn"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Retry video",
                                    tint = EmeraldPulse,
                                    modifier = Modifier.size(30.dp)
                                )
                                Text("Tap to retry HD", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.50f))
                                    .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                                    .clickable(onClick = onTogglePlay)
                                    .testTag("sl_play_pause_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        IconButton(onClick = onNext, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${formatVideoDuration(currentPositionMs)} / ${formatVideoDuration(durationMs)}",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            IconButton(
                                onClick = onEnterFullscreen,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("sl_fullscreen_btn")
                            ) {
                                Icon(Icons.Filled.Fullscreen, contentDescription = "Fullscreen", tint = Color.White, modifier = Modifier.size(24.dp))
                            }
                        }
                    }
                }
            }

            if (!useInteractiveWebPlayer) {
                val fraction = if (durationMs > 0L) (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                if (showControls) {
                    Slider(
                        value = fraction,
                        onValueChange = { if (durationMs > 0L) onSeekTo((it * durationMs).toLong()) },
                        colors = SliderDefaults.colors(
                            thumbColor = EmeraldPulse,
                            activeTrackColor = EmeraldPulse,
                            inactiveTrackColor = Color.White.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .height(18.dp)
                    )
                } else {
                    LinearProgressIndicator(
                        progress = { fraction },
                        color = EmeraldPulse,
                        trackColor = Color.White.copy(alpha = 0.24f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .align(Alignment.BottomCenter)
                    )
                }
            }
        }

        // Scrollable Watch Metadata, Frosted Glass Action Pills, Comments & Up Next
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item(key = "watch_meta") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenDescription)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = video.title,
                        color = textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 23.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val ageText = if (video.uploadAgeDays > 0L) " • ${formatUploadAge(video.uploadAgeDays)}" else ""
                    Text(
                        text = "${video.viewsText}$ageText  •  ...more",
                        color = textMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            item(key = "channel_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenDescription)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        YouTubeChannelAvatar(channelName = video.artistOrChannel, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = video.artistOrChannel,
                                    color = textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (video.isVerifiedChannel) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = "Verified", tint = EmeraldPulse, modifier = Modifier.size(14.dp))
                                }
                            }
                            Text("Official Direct Stream • Tap for channel info", color = textMuted, fontSize = 12.sp)
                        }
                    }
                }
            }

            item(key = "action_pills") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(glassSurfaceBrush(isDark))
                            .border(0.8.dp, glassBorderBrush(isDark), CircleShape),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onToggleLike)
                                .padding(start = 14.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)
                                .testTag("sl_like_btn"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                contentDescription = "Like",
                                tint = if (isLiked) EmeraldPulse else textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(if (isLiked) "Liked" else "Like", color = textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                        Box(modifier = Modifier.width(1.dp).height(20.dp).background(textMuted.copy(alpha = 0.28f)))
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onToggleDislike)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("sl_dislike_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isDisliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                                contentDescription = "Dislike",
                                tint = textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    GlassActionPill(Icons.Filled.FindReplace, "Sahi Video", isDark, textPrimary, "sl_change_video_btn", onOpenSelectCorrectVideo)
                    GlassActionPill(Icons.Filled.Share, "Share", isDark, textPrimary, "sl_share_btn", onShare)

                    val dlLabel = when {
                        downloadProgress != null -> "$downloadProgress%"
                        isDownloaded -> "Saved"
                        else -> "Download"
                    }
                    GlassActionPill(if (isDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download, dlLabel, isDark, textPrimary, "sl_download_btn", onDownload)
                    GlassActionPill(if (isWatchLater) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, if (isWatchLater) "Saved" else "Save", isDark, textPrimary, "sl_save_btn", onToggleWatchLater)
                    GlassActionPill(Icons.Filled.GraphicEq, if (isAudioOnly) "Video" else "Audio", isDark, textPrimary, "sl_audio_toggle_btn", onToggleAudioOnly)
                }
            }

            item(key = "comments_preview") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(glassSurfaceBrush(isDark))
                        .border(0.85.dp, glassBorderBrush(isDark), RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenComments)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("sl_comments_preview")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Comments", color = textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(comments.size.toString(), color = textMuted, fontSize = 13.sp)
                        }
                        if (comments.isNotEmpty()) {
                            val top = comments.first()
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                YouTubeChannelAvatar(channelName = top.author, size = 24.dp)
                                Text(top.text, color = textPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            }
                        } else {
                            Text("Tap to add a comment...", color = textMuted, fontSize = 13.sp)
                        }
                    }
                }
            }

            item(key = "up_next_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Up next", color = textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Autoplay", color = textMuted, fontSize = 12.sp)
                        Switch(
                            checked = autoPlayNext,
                            onCheckedChange = onToggleAutoPlay,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF002116),
                                checkedTrackColor = EmeraldPulse
                            )
                        )
                    }
                }
            }

            items(relatedVideos, key = { "rel_${it.source}_${it.videoId}" }) { item ->
                YouTubeVideoFeedCard(
                    item = item,
                    isDark = isDark,
                    isActive = item.videoId == video.videoId && item.source == video.source,
                    onClick = { onSelectRelated(item) },
                    onMoreClick = { onMoreRelated(item) },
                    onChannelClick = {}
                )
            }
        }
    }
}

@Composable
private fun GlassActionPill(
    icon: ImageVector,
    label: String,
    isDark: Boolean,
    textPrimary: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(glassSurfaceBrush(isDark))
            .border(0.8.dp, glassBorderBrush(isDark), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = textPrimary, modifier = Modifier.size(18.dp))
        Text(label, color = textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
internal fun YouTubeMiniPlayerBar(
    video: WorldVideoItem,
    isDark: Boolean,
    isPlaying: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onClose: () -> Unit
) {
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) YouTubeMutedDark else Color(0xFF64748B)
    val frac = if (durationMs > 0L) (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val shape = RoundedCornerShape(20.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(shape)
            .background(
                if (isDark) {
                    Brush.verticalGradient(listOf(Color(0xFF1F2433).copy(alpha = 0.90f), Color(0xFF10131C).copy(alpha = 0.92f)))
                } else {
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.92f), Color(0xFFEEF1F6).copy(alpha = 0.94f)))
                }
            )
            .border(0.9.dp, glassBorderBrush(isDark), shape)
            .clickable(onClick = onExpand)
            .testTag("sl_mini_player")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(start = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(88.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(video.title, color = textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(video.artistOrChannel, color = textMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onTogglePlay, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = if (isPlaying) "Pause" else "Play", tint = textPrimary, modifier = Modifier.size(25.dp))
            }
            IconButton(onClick = onClose, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Filled.Close, contentDescription = "Close mini player", tint = textPrimary, modifier = Modifier.size(21.dp))
            }
        }
        LinearProgressIndicator(
            progress = { frac },
            color = EmeraldPulse,
            trackColor = textMuted.copy(alpha = 0.20f),
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
        )
    }
}
