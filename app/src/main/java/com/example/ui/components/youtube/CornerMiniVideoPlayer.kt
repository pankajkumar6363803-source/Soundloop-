package com.example.ui.components.youtube

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.remote.WorldVideoItem
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class MiniCorner {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT
}

@Composable
internal fun CornerMiniVideoPlayer(
    video: WorldVideoItem,
    isPlaying: Boolean,
    hasRenderedFirstFrame: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    playerContent: @Composable () -> Unit,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var corner by remember { mutableStateOf(MiniCorner.BOTTOM_RIGHT) }
    var isDragging by remember { mutableStateOf(false) }
    val animatedOffset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var initialized by remember { mutableStateOf(false) }

    val statusTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("sl_corner_mini_container")
    ) {
        val cardWidthDp = 192.dp
        val cardHeightDp = 108.dp
        val sideMarginDp = 12.dp
        val topSafeDp = statusTopDp + 64.dp
        val bottomSafeDp = navBottomDp + 76.dp

        val maxWidthPx = with(density) { maxWidth.toPx() }
        val maxHeightPx = with(density) { maxHeight.toPx() }
        val cardWidthPx = with(density) { cardWidthDp.toPx() }
        val cardHeightPx = with(density) { cardHeightDp.toPx() }
        val sideMarginPx = with(density) { sideMarginDp.toPx() }
        val topSafePx = with(density) { topSafeDp.toPx() }
        val bottomSafePx = with(density) { bottomSafeDp.toPx() }

        val minX = sideMarginPx
        val maxX = (maxWidthPx - cardWidthPx - sideMarginPx).coerceAtLeast(minX)
        val minY = topSafePx.coerceAtMost((maxHeightPx - cardHeightPx).coerceAtLeast(0f))
        val maxY = (maxHeightPx - cardHeightPx - bottomSafePx).coerceAtLeast(minY)

        fun cornerOffset(target: MiniCorner): Offset = when (target) {
            MiniCorner.TOP_LEFT -> Offset(minX, minY)
            MiniCorner.TOP_RIGHT -> Offset(maxX, minY)
            MiniCorner.BOTTOM_LEFT -> Offset(minX, maxY)
            MiniCorner.BOTTOM_RIGHT -> Offset(maxX, maxY)
        }

        // Keep snapped to the active corner when bounds change (rotation/multi-window/first mount)
        LaunchedEffect(minX, maxX, minY, maxY, corner) {
            val target = cornerOffset(corner)
            if (!initialized) {
                animatedOffset.snapTo(target)
                initialized = true
            } else if (!isDragging) {
                animatedOffset.animateTo(
                    target,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
        }

        val progress = if (durationMs > 0L) {
            (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f

        val cardShape = RoundedCornerShape(16.dp)
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        animatedOffset.value.x.roundToInt(),
                        animatedOffset.value.y.roundToInt()
                    )
                }
                .size(width = cardWidthDp, height = cardHeightDp)
                .shadow(elevation = if (isDragging) 20.dp else 14.dp, shape = cardShape, clip = false)
                .clip(cardShape)
                .background(Color.Black)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isDragging) 0.45f else 0.28f),
                            Color.White.copy(alpha = 0.08f)
                        )
                    ),
                    shape = cardShape
                )
                .pointerInput(minX, maxX, minY, maxY) {
                    detectDragGestures(
                        onDragStart = { isDragging = true },
                        onDragEnd = {
                            isDragging = false
                            val cur = animatedOffset.value
                            val centerX = cur.x + cardWidthPx / 2f
                            val centerY = cur.y + cardHeightPx / 2f
                            val midX = (minX + maxX + cardWidthPx) / 2f
                            val midY = (minY + maxY + cardHeightPx) / 2f
                            val targetCorner = when {
                                centerY < midY && centerX < midX -> MiniCorner.TOP_LEFT
                                centerY < midY -> MiniCorner.TOP_RIGHT
                                centerX < midX -> MiniCorner.BOTTOM_LEFT
                                else -> MiniCorner.BOTTOM_RIGHT
                            }
                            corner = targetCorner
                            scope.launch {
                                animatedOffset.animateTo(
                                    cornerOffset(targetCorner),
                                    animationSpec = spring(
                                        dampingRatio = 0.82f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                            scope.launch {
                                animatedOffset.animateTo(
                                    cornerOffset(corner),
                                    animationSpec = spring(
                                        dampingRatio = 0.82f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val next = Offset(
                                x = (animatedOffset.value.x + dragAmount.x).coerceIn(minX, maxX),
                                y = (animatedOffset.value.y + dragAmount.y).coerceIn(minY, maxY)
                            )
                            scope.launch {
                                animatedOffset.snapTo(next)
                            }
                        }
                    )
                }
                .clickable(onClick = onExpand)
                .testTag("sl_corner_mini_player")
        ) {
            // Live video playback surface
            playerContent()

            if (!hasRenderedFirstFrame && !isPlaying) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Subtle frosted gradient scrim for crisp control legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.42f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.62f)
                            )
                        )
                    )
            )

            // Top bar: close button (48dp touch target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopEnd),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("sl_corner_mini_close")
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.56f))
                            .border(0.6.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close mini video",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Bottom bar: tiny title + play/pause toggle (48dp touch target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(start = 8.dp, end = 0.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = video.title,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("sl_corner_mini_play_toggle")
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.56f))
                            .border(0.6.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause video" else "Play video",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Thin bottom progress line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .align(Alignment.BottomStart)
                    .background(Color.White.copy(alpha = 0.22f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(2.5.dp)
                        .background(com.example.ui.theme.EmeraldPulse)
                )
            }
        }
    }
}
