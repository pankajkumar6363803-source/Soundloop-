package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Track
import kotlin.math.PI
import kotlin.math.sin

/**
 * Aesthetic layered poster showcasing the exact same song artwork inside a matte glass
 * collector frame, with a softly tinted inner copy of the artwork, subtle peeking vinyl disc,
 * and a lightweight animated audio waveform badge. Strictly zero blur RenderEffects so it stays
 * locked at 60/120fps on every Android chipset.
 */
@Composable
fun AestheticLayeredSongPoster(
    track: Track,
    isPlaying: Boolean,
    accentColor: Color,
    artScale: Float,
    cornerRadius: Dp,
    isEmulatorRuntime: Boolean,
    modifier: Modifier = Modifier,
    glassEnabled: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "poster_motion")
    val vinylAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vinyl_spin"
    )
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val outerShape = RoundedCornerShape(cornerRadius)
    val innerShape = RoundedCornerShape((cornerRadius.value * 0.72f).coerceAtLeast(10f).dp)

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val frameSize = minOf(
            312.dp,
            maxWidth * 0.88f,
            (maxHeight * 0.94f).coerceAtLeast(172.dp)
        )
        val innerArtSize = frameSize * 0.62f
        val vinylSize = innerArtSize * 0.84f

        Box(
            modifier = Modifier
                .size(frameSize)
                .then(
                    if (isEmulatorRuntime) {
                        Modifier.graphicsLayer {
                            scaleX = artScale
                            scaleY = artScale
                        }
                    } else {
                        Modifier
                            .shadow(
                                elevation = if (isPlaying) 14.dp else 6.dp,
                                shape = outerShape
                            )
                            .graphicsLayer {
                                scaleX = artScale
                                scaleY = artScale
                            }
                    }
                )
                .clip(outerShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF141720),
                            accentColor.copy(alpha = 0.32f),
                            Color(0xFF0C0E14)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.34f),
                            accentColor.copy(alpha = 0.42f),
                            Color.White.copy(alpha = 0.14f)
                        )
                    ),
                    shape = outerShape
                )
        ) {
            // 1. Clean frosted glass satin backdrop with soft ambient glow (zero duplicate poster/text bleed)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (glassEnabled) 0.38f else 0.18f),
                                Color(0xFF141722).copy(alpha = 0.88f),
                                Color(0xFF0A0C12)
                            )
                        )
                    )
            )

            // 2. Liquid Frosted Glass Sheen & specular diagonal highlight
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (glassEnabled) 0.10f else 0.04f),
                                Color.Transparent,
                                Color.White.copy(alpha = if (glassEnabled) 0.05f else 0.02f)
                            )
                        )
                    )
            )

            // 3. Top subtle aesthetic edition strip inside the poster
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.38f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) Color(0xFF10B981) else Color.White.copy(alpha = 0.55f))
                    )
                    Text(
                        text = if (isPlaying) "ON AIR" else "PAUSED",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp
                        ),
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }

                Text(
                    text = track.genre.uppercase().take(12),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    ),
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1
                )
            }

            // 4. Centerpiece: Peeking vinyl record + tilted collector inner poster of the SAME song
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-4).dp),
                contentAlignment = Alignment.Center
            ) {
                // Subtle peeking vinyl disc behind right edge of the inner poster
                Box(
                    modifier = Modifier
                        .offset(x = innerArtSize * 0.32f)
                        .size(vinylSize)
                        .rotate(if (isPlaying) vinylAngle else 0f)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color(0xFF282B36),
                                    Color(0xFF0C0D12),
                                    Color(0xFF1E222B),
                                    Color(0xFF090A0E)
                                )
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2f
                        drawCircle(
                            color = Color.White.copy(alpha = 0.08f),
                            radius = r * 0.78f,
                            style = Stroke(width = 1.5f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.06f),
                            radius = r * 0.58f,
                            style = Stroke(width = 1.2f)
                        )
                    }
                    // Center label uses the same song's accent tint + mini artwork dot
                    Box(
                        modifier = Modifier
                            .size(vinylSize * 0.30f)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.85f))
                            .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0C0D12))
                        )
                    }
                }

                // Back rotated matte layer card for editorial Polaroid depth
                Box(
                    modifier = Modifier
                        .offset(x = (-innerArtSize * 0.10f), y = 4.dp)
                        .size(innerArtSize)
                        .rotate(-6f)
                        .clip(innerShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.22f), innerShape)
                )

                // Front crisp framed inner poster of the SAME song
                Box(
                    modifier = Modifier
                        .offset(x = (-innerArtSize * 0.09f))
                        .size(innerArtSize)
                        .clip(innerShape)
                        .background(Color(0xFF151821))
                        .border(1.8.dp, Color.White.copy(alpha = 0.78f), innerShape)
                        .padding(4.dp)
                        .clip(RoundedCornerShape((cornerRadius.value * 0.56f).coerceAtLeast(8f).dp))
                ) {
                    TrackCoverArt(
                        coverArtwork = track.coverArtwork,
                        accentHex = track.accentColorHex,
                        artworkUrl = track.artworkUrl,
                        modifier = Modifier
                            .fillMaxSize()
                            .aspectRatio(1f),
                        cornerRadius = (cornerRadius.value * 0.52f).coerceAtLeast(6f).dp,
                        glassRim = false
                    )
                }
            }

            // 5. Bottom frosted caption strip + lightweight equalizer bars inside the poster
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 11.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.44f))
                    .border(0.7.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.74f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Canvas(
                    modifier = Modifier
                        .width(26.dp)
                        .height(16.dp)
                ) {
                    val barCount = 5
                    val gap = 3.dp.toPx()
                    val barWidth = (size.width - gap * (barCount - 1)) / barCount
                    for (i in 0 until barCount) {
                        val heightFactor = if (isPlaying) {
                            (0.32f + 0.65f * ((sin(wavePhase + i * 0.95f) + 1f) * 0.5f))
                        } else {
                            0.25f + (i % 2) * 0.12f
                        }
                        val barH = size.height * heightFactor
                        drawRoundRect(
                            color = if (i % 2 == 0) Color.White else accentColor.copy(alpha = 0.95f),
                            topLeft = Offset(i * (barWidth + gap), size.height - barH),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        )
                    }
                }
            }
        }
    }
}
