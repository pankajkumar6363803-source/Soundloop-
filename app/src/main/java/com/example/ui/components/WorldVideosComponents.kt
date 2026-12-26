package com.example.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.SoundLoopPreferences
import com.example.data.remote.WorldVideoItem
import com.example.ui.theme.EmeraldPulse
import kotlinx.coroutines.delay
import java.util.Locale

internal enum class VideoQualityCap(
    val label: String,
    val maxWidth: Int,
    val maxHeight: Int,
    val audioOnly: Boolean = false
) {
    AUTO("Auto", Int.MAX_VALUE, Int.MAX_VALUE),
    FHD_1080("1080p", 1920, 1080),
    HD_720("720p", 1280, 720),
    SD_480("480p", 854, 480),
    LOW_360("360p", 640, 360),
    AUDIO_ONLY("Audio", 0, 0, audioOnly = true)
}

internal enum class VideoFitMode(val label: String, val contentScale: ContentScale) {
    FIT("Fit", ContentScale.Fit),
    FILL("Fill", ContentScale.Crop),
    ZOOM("Zoom", ContentScale.FillBounds)
}

internal enum class VideoRepeatMode { OFF, ALL, ONE }

internal fun formatVideoDuration(millis: Long): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0L)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

internal fun cleanVideoQualityLabel(height: Int): String = when {
    height >= 2160 -> "4K"
    height >= 1080 -> "1080p"
    height >= 720 -> "720p"
    height >= 480 -> "480p"
    height >= 360 -> "360p"
    else -> "HD"
}

/**
 * Category pill row mirroring HomeScreen's EchoMoodFilterChipsRow glass styling.
 */
@Composable
internal fun VideoCategoryChipsRow(
    categories: List<String>,
    selectedCategory: String,
    isDark: Boolean,
    glassEnabled: Boolean,
    onSelect: (String) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(categories) { cat ->
            val selected = selectedCategory == cat
            val shape = RoundedCornerShape(10.dp)
            val fillBrush = when {
                selected && isDark -> Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.14f))
                )
                selected -> Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primaryContainer)
                )
                isDark && glassEnabled -> Brush.verticalGradient(
                    listOf(Color(0xFF1A1D24).copy(alpha = 0.85f), Color(0xFF0E1014).copy(alpha = 0.82f))
                )
                isDark -> Brush.verticalGradient(
                    listOf(Color(0xFF171A22), Color(0xFF171A22))
                )
                else -> Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
                )
            }
            val borderColor = when {
                selected && isDark -> Color.White.copy(alpha = 0.42f)
                selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
                isDark -> Color.White.copy(alpha = 0.14f)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
            }
            val textColor = when {
                isDark -> Color.White
                selected -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSurface
            }

            Row(
                modifier = Modifier
                    .clip(shape)
                    .background(fillBrush)
                    .border(0.8.dp, borderColor, shape)
                    .clickable { onSelect(cat) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = textColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = cat,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = textColor,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Spotlight hero card shown at top of the Videos dashboard before playback starts.
 */
@Composable
internal fun VideoHeroSpotlightCard(
    item: WorldVideoItem,
    isDark: Boolean,
    glassEnabled: Boolean,
    downloadProgress: Float? = null,
    isDownloaded: Boolean = false,
    onDownload: (() -> Unit)? = null,
    onPlay: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val borderColor = if (isDark) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .aspectRatio(16f / 9f)
            .clip(shape)
            .background(if (isDark) Color(0xFF13151B) else MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(0.9.dp, borderColor, shape)
            .clickable(onClick = onPlay)
    ) {
        AsyncImage(
            model = item.thumbnailUrl,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Black.copy(alpha = 0.12f),
                            0.45f to Color.Transparent,
                            0.72f to Color.Black.copy(alpha = 0.56f),
                            1.0f to Color.Black.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        if (item.durationText.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (item.isLive) Color(0xFFEF4444) else Color.Black.copy(alpha = if (glassEnabled) 0.58f else 0.78f))
                    .border(0.6.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = item.durationText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        lineHeight = 20.sp
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.artistOrChannel} • ${item.viewsText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.76f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onDownload != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.58f))
                        .border(0.7.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                        .clickable(enabled = downloadProgress == null) { onDownload() },
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        downloadProgress != null -> androidx.compose.material3.CircularProgressIndicator(
                            progress = { downloadProgress },
                            color = Color.White,
                            strokeWidth = 2.2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        isDownloaded -> Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Saved to phone",
                            tint = Color(0xFF4ADE80),
                            modifier = Modifier.size(20.dp)
                        )
                        else -> Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = "Download video",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play video",
                    tint = Color.Black,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

/**
 * Clean frosted glass video row card matching the main dashboard aesthetic.
 */
@Composable
internal fun VideoGlassRowCard(
    item: WorldVideoItem,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isDark: Boolean,
    glassEnabled: Boolean,
    accent: Color,
    downloadProgress: Float? = null,
    isDownloaded: Boolean = false,
    onDownload: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val bgColor = when {
        isCurrent && isDark -> accent.copy(alpha = if (glassEnabled) 0.14f else 0.18f)
        isCurrent -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        isDark && glassEnabled -> Color(0xFF14171F).copy(alpha = 0.72f)
        isDark -> Color(0xFF13151B)
        glassEnabled -> Color.White.copy(alpha = 0.78f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val borderColor = when {
        isCurrent -> accent.copy(alpha = 0.58f)
        isDark -> Color.White.copy(alpha = 0.10f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
    }
    val titleColor = when {
        isCurrent -> if (isDark) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
        isDark -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }
    val mutedColor = if (isDark) Color(0xFF9CA3AF) else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .border(0.8.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(126.dp)
                .height(72.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isDark) Color(0xFF1B1F2A) else Color(0xFFE5E7EB))
        ) {
            AsyncImage(
                model = item.thumbnailUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.42f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.GraphicEq else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            if (item.durationText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (item.isLive) Color(0xFFEF4444) else Color.Black.copy(alpha = 0.78f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = item.durationText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                    lineHeight = 19.sp
                ),
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.artistOrChannel,
                style = MaterialTheme.typography.labelMedium,
                color = mutedColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.viewsText,
                style = MaterialTheme.typography.labelSmall,
                color = mutedColor.copy(alpha = 0.78f),
                maxLines = 1
            )
        }

        if (onDownload != null) {
            IconButton(
                onClick = { if (downloadProgress == null) onDownload() },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                when {
                    downloadProgress != null -> androidx.compose.material3.CircularProgressIndicator(
                        progress = { downloadProgress },
                        color = accent,
                        strokeWidth = 2.2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    isDownloaded -> Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Saved to phone storage",
                        tint = Color(0xFF4ADE80),
                        modifier = Modifier.size(21.dp)
                    )
                    else -> Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = "Download video to phone storage",
                        tint = if (isDark) Color.White.copy(alpha = 0.80f) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun VideoFullscreenControls(
    video: WorldVideoItem,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isMuted: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    qualityLabel: String,
    speed: Float,
    canSkipPrev: Boolean,
    canSkipNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onRewind: () -> Unit,
    onFastForward: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenChannels: (() -> Unit)? = null
) {
    var showControls by remember { mutableStateOf(true) }
    var seekFlashSide by remember { mutableIntStateOf(0) }
    var seekAccumulatedSec by remember { mutableIntStateOf(0) }
    var seekFlashSeq by remember { mutableIntStateOf(0) }
    val latestOnRewind by rememberUpdatedState(onRewind)
    val latestOnFastForward by rememberUpdatedState(onFastForward)
    val latestOnTogglePlay by rememberUpdatedState(onTogglePlay)

    LaunchedEffect(showControls, isPlaying) {
        if (showControls && isPlaying) {
            delay(3_800L)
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(video.videoId) {
                detectTapGestures(
                    onTap = { offset ->
                        when {
                            seekFlashSide == -1 && offset.x < size.width * 0.45f -> {
                                latestOnRewind()
                                seekAccumulatedSec += 10
                                seekFlashSeq++
                            }
                            seekFlashSide == 1 && offset.x > size.width * 0.55f -> {
                                latestOnFastForward()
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
                        when {
                            offset.x < size.width * 0.45f -> {
                                latestOnRewind()
                                seekAccumulatedSec = if (seekFlashSide == -1) seekAccumulatedSec + 10 else 10
                                seekFlashSide = -1
                                seekFlashSeq++
                            }
                            offset.x > size.width * 0.55f -> {
                                latestOnFastForward()
                                seekAccumulatedSec = if (seekFlashSide == 1) seekAccumulatedSec + 10 else 10
                                seekFlashSide = 1
                                seekFlashSeq++
                            }
                            else -> latestOnTogglePlay()
                        }
                    }
                )
            }
    ) {
        if (seekFlashSide != 0) {
            Box(
                modifier = Modifier
                    .align(if (seekFlashSide < 0) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 42.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = if (seekFlashSide < 0) "-${seekAccumulatedSec.coerceAtLeast(10)}s" else "+${seekAccumulatedSec.coerceAtLeast(10)}s",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = video.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (speed == 1.0f) "${video.artistOrChannel} • $qualityLabel"
                            else "${video.artistOrChannel} • $qualityLabel • ${speed}×",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onOpenChannels != null) {
                            IconButton(onClick = onOpenChannels, modifier = Modifier.minimumInteractiveComponentSize()) {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = "Switch channel", tint = Color.White)
                            }
                        }
                        IconButton(onClick = onToggleMute, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Mute",
                                tint = Color.White
                            )
                        }
                        IconButton(onClick = onOpenSettings, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = Color.White)
                        }
                        IconButton(onClick = onToggleFullscreen, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Filled.FullscreenExit, contentDescription = "Exit Fullscreen", tint = Color.White)
                        }
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrev, enabled = canSkipPrev, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            Icons.Filled.SkipPrevious,
                            contentDescription = "Previous video",
                            tint = if (canSkipPrev) Color.White else Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    IconButton(onClick = onRewind, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.FastRewind, contentDescription = "Rewind 10s", tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    if (isBuffering) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(48.dp))
                    } else {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.92f))
                                .clickable(onClick = onTogglePlay),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.Black,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                    IconButton(onClick = onFastForward, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.FastForward, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    IconButton(onClick = onNext, enabled = canSkipNext, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            Icons.Filled.SkipNext,
                            contentDescription = "Next video",
                            tint = if (canSkipNext) Color.White else Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(formatVideoDuration(currentPositionMs), style = MaterialTheme.typography.labelMedium, color = Color.White)
                    val frac = if (durationMs > 0L) (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                    Slider(
                        value = frac,
                        onValueChange = { if (durationMs > 0L) onSeek((it * durationMs).toLong()) },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text(formatVideoDuration(durationMs), style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VideoPlaybackSettingsSheet(
    preferences: SoundLoopPreferences,
    isDark: Boolean,
    accent: Color,
    currentQuality: VideoQualityCap,
    currentSpeed: Float,
    currentFitMode: VideoFitMode,
    autoPlayNext: Boolean,
    keepScreenOn: Boolean,
    swDecoderFallback: Boolean,
    onDismiss: () -> Unit,
    onSelectQuality: (VideoQualityCap) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectFitMode: (VideoFitMode) -> Unit,
    onToggleAutoPlayNext: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleSwDecoder: (Boolean) -> Unit,
    onToggleSongVideoMode: (Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetBg = if (isDark) Color(0xFF10131A) else MaterialTheme.colorScheme.surfaceContainerLow
    val textColor = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface
    val muted = if (isDark) Color.White.copy(alpha = 0.62f) else MaterialTheme.colorScheme.onSurfaceVariant
    val pillIdle = if (isDark) Color(0xFF1C202B) else MaterialTheme.colorScheme.surfaceVariant
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.10f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = textColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Playback settings",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = textColor
            )
            HorizontalDivider(color = dividerColor)

            // Quality
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.HighQuality, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
                    Text("Quality", style = MaterialTheme.typography.titleSmall, color = textColor)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VideoQualityCap.entries) { q ->
                        val sel = currentQuality == q
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) accent else pillIdle)
                                .clickable { onSelectQuality(q) }
                                .padding(horizontal = 13.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = q.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal),
                                color = if (sel) Color.Black else textColor
                            )
                        }
                    }
                }
            }

            // Speed
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Speed, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
                    Text("Speed", style = MaterialTheme.typography.titleSmall, color = textColor)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)) { spd ->
                        val sel = currentSpeed == spd
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) accent else pillIdle)
                                .clickable { onSelectSpeed(spd) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (spd == 1.0f) "Normal" else "${spd}×",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal),
                                color = if (sel) Color.Black else textColor
                            )
                        }
                    }
                }
            }

            // Screen Fit
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AspectRatio, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
                    Text("Screen fit", style = MaterialTheme.typography.titleSmall, color = textColor)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VideoFitMode.entries.forEach { m ->
                        val sel = currentFitMode == m
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) accent else pillIdle)
                                .clickable { onSelectFitMode(m) }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = m.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal),
                                color = if (sel) Color.Black else textColor
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = dividerColor)

            // Auto-play next toggle
            SettingsSheetToggleRow(
                title = "Auto-play next",
                subtitle = "Start the next video automatically when one ends",
                checked = autoPlayNext,
                accent = accent,
                textColor = textColor,
                muted = muted,
                testTag = "video_settings_autoplay_switch",
                onCheckedChange = onToggleAutoPlayNext
            )

            SettingsSheetToggleRow(
                title = "Keep screen on",
                subtitle = "Prevent sleep while watching",
                checked = keepScreenOn,
                accent = accent,
                textColor = textColor,
                muted = muted,
                onCheckedChange = onToggleKeepScreenOn
            )

            SettingsSheetToggleRow(
                title = "Software decoding",
                subtitle = "Use compatibility mode if a video stutters",
                checked = swDecoderFallback,
                accent = accent,
                textColor = textColor,
                muted = muted,
                onCheckedChange = onToggleSwDecoder
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isDark) Color(0xFF171B26) else MaterialTheme.colorScheme.surfaceVariant)
                    .border(0.8.dp, accent.copy(alpha = 0.40f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Song videos in player",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = textColor
                    )
                    Text(
                        text = "Show a video button inside Now Playing",
                        style = MaterialTheme.typography.labelSmall,
                        color = muted
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Switch(
                    checked = preferences.songVideoModeAllowed,
                    onCheckedChange = onToggleSongVideoMode,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.Black,
                        checkedTrackColor = accent
                    ),
                    modifier = Modifier.testTag("video_settings_song_video_permission_switch")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SettingsSheetToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    textColor: Color,
    muted: Color,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = textColor)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = muted)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = accent
            ),
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VideoChannelSwitcherSheet(
    currentVideo: WorldVideoItem,
    channels: List<WorldVideoItem>,
    isLoading: Boolean,
    isDark: Boolean,
    accent: Color,
    onSelectChannel: (WorldVideoItem) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetBg = if (isDark) Color(0xFF10131A) else MaterialTheme.colorScheme.surfaceContainerLow
    val textColor = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface
    val muted = if (isDark) Color.White.copy(alpha = 0.64f) else MaterialTheme.colorScheme.onSurfaceVariant

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = textColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Switch channel",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = textColor
                    )
                    Text(
                        text = "Choose any channel or platform with this video",
                        style = MaterialTheme.typography.labelSmall,
                        color = muted
                    )
                }
                if (isLoading) {
                    CircularProgressIndicator(color = accent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                }
            }
            HorizontalDivider(
                color = if (isDark) Color.White.copy(alpha = 0.10f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)
            )

            val listToShow = if (channels.isNotEmpty()) channels else listOf(currentVideo)
            androidx.compose.foundation.lazy.LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listToShow, key = { "${it.source}_${it.videoId}" }) { ch ->
                    val isSelected = ch.videoId == currentVideo.videoId && ch.source == currentVideo.source
                    val cardShape = RoundedCornerShape(14.dp)
                    val cardBg = when {
                        isSelected && isDark -> accent.copy(alpha = 0.16f)
                        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        isDark -> Color(0xFF171B24)
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val borderCol = if (isSelected) accent.copy(alpha = 0.65f)
                    else if (isDark) Color.White.copy(alpha = 0.10f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(cardBg)
                            .border(0.9.dp, borderCol, cardShape)
                            .clickable {
                                onSelectChannel(ch)
                                onDismiss()
                            }
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(86.dp)
                                .height(50.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black)
                        ) {
                            AsyncImage(
                                model = ch.thumbnailUrl,
                                contentDescription = ch.artistOrChannel,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (ch.durationText.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(3.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.Black.copy(alpha = 0.78f))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = ch.durationText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = ch.artistOrChannel,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                color = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = ch.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${ch.source} • ${ch.viewsText}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = if (isSelected) accent else muted.copy(alpha = 0.85f),
                                maxLines = 1
                            )
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Active channel",
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
