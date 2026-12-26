package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.Track
import com.example.data.model.VisualizerPattern
import com.example.ui.theme.AmberPro
import com.example.ui.theme.CyanWave
import com.example.ui.theme.EmeraldPulse
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RetroTurntableVinylDeck(
    track: Track,
    isPlaying: Boolean,
    accentColor: Color,
    glassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val rotationAngle = if (isPlaying) {
        val infiniteTransition = rememberInfiniteTransition(label = "vinyl_rotation")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "vinyl_spin"
        )
        animated
    } else 0f

    val armAngle by animateFloatAsState(
        targetValue = if (isPlaying) 24f else 0f,
        animationSpec = tween(durationMillis = 600),
        label = "tonearm_angle"
    )

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        // Outer Vinyl Disc
        Box(
            modifier = Modifier
                .size(280.dp)
                .then(
                    if (isEmulatorRuntime) Modifier else Modifier.shadow(
                        elevation = if (isPlaying) 16.dp else 8.dp,
                        shape = CircleShape
                    )
                )
                .clip(CircleShape)
                .background(Color(0xFF0F1117))
                .border(2.dp, accentColor.copy(alpha = 0.35f), CircleShape)
        ) {
            // Grooves Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .rotate(if (isPlaying) rotationAngle else 0f)
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxRadius = size.width / 2f

                // Concentric Grooves
                for (r in 60..maxRadius.toInt() step 12) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.04f + (r % 24) * 0.002f),
                        radius = r.toFloat(),
                        center = center,
                        style = Stroke(width = 1.2f)
                    )
                }

                // Vinyl Sheen reflection gradient
                val sheenBrush = Brush.sweepGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.08f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.12f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.08f)
                    ),
                    center = center
                )
                drawCircle(brush = sheenBrush, radius = maxRadius, center = center)
            }

            // Center Record Label Artwork
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .rotate(if (isPlaying) rotationAngle else 0f)
            ) {
                TrackCoverArt(
                    coverArtwork = track.coverArtwork,
                    accentHex = track.accentColorHex,
                    artworkUrl = track.artworkUrl,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 56.dp,
                    glassRim = glassEnabled
                )

                // Spindle Hole
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0B0D14))
                        .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                        .align(Alignment.Center)
                )
            }
        }

        // Tonearm Overlay
        Canvas(
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.Center)
        ) {
            val pivot = Offset(size.width * 0.92f, size.height * 0.12f)
            val armLength = size.width * 0.68f

            // Tonearm Pivot Base
            drawCircle(color = Color(0xFF232733), radius = 18f, center = pivot)
            drawCircle(color = accentColor, radius = 9f, center = pivot)

            // Tonearm body with angle
            val rad = Math.toRadians((armAngle - 60.0)).toFloat()
            val headX = pivot.x - armLength * cos(rad)
            val headY = pivot.y + armLength * sin(rad)
            val head = Offset(headX, headY)

            drawLine(
                color = Color(0xFFD4D8E2),
                start = pivot,
                end = head,
                strokeWidth = 6f,
                cap = StrokeCap.Round
            )

            // Stylus cartridge head
            drawCircle(color = AmberPro, radius = 8f, center = head)
            if (isPlaying) {
                drawCircle(color = AmberPro.copy(alpha = 0.45f), radius = 14f, center = head)
            }
        }
    }
}

@Composable
fun SpectrumVisualizerDeck(
    track: Track,
    isPlaying: Boolean,
    accentColor: Color,
    glassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val phase = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "spectrum_transition")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "spectrum_phase"
        )
        animated
    } else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // High-density 32-band spectrum monitor
        FrostedGlassSurface(
            glassEnabled = glassEnabled,
            shape = RoundedCornerShape(24.dp),
            accentColor = accentColor,
            tintAlpha = 0.45f,
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = "32-Band Studio Realtime Spectrum",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                    }
                    Text(
                        text = if (isPlaying) "PEAK: -0.2 dBFS" else "IDLE: -∞ dB",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPlaying) EmeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Spectrum Bars
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                ) {
                    val bars = 32
                    val barWidth = size.width / (bars * 1.55f)
                    val gap = (size.width - barWidth * bars) / (bars - 1).coerceAtLeast(1)

                    for (i in 0 until bars) {
                        val norm = i.toFloat() / bars
                        val amplitude = if (isPlaying) {
                            val w1 = abs(sin(phase + i * 0.42f))
                            val w2 = abs(cos(phase * 1.6f - i * 0.28f))
                            val bassBoost = if (i < 8) 1.25f else 1.0f
                            ((0.15f + 0.85f * (w1 * 0.6f + w2 * 0.4f)) * bassBoost).coerceIn(0.08f, 1.0f)
                        } else {
                            0.06f + 0.04f * sin(norm * PI.toFloat() * 2f)
                        }

                        val h = size.height * amplitude
                        val x = i * (barWidth + gap)
                        val y = size.height - h

                        val barBrush = Brush.verticalGradient(
                            colors = listOf(
                                AmberPro,
                                CyanWave,
                                accentColor
                            ),
                            startY = y,
                            endY = size.height
                        )

                        drawRoundRect(
                            brush = barBrush,
                            topLeft = Offset(x, y),
                            size = Size(barWidth, h),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        )

                        // Peak cap
                        if (isPlaying && amplitude > 0.45f) {
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(x, (y - 5f).coerceAtLeast(0f)),
                                size = Size(barWidth, 3f),
                                cornerRadius = CornerRadius(1.5f, 1.5f)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("20Hz", "100Hz", "500Hz", "2kHz", "8kHz", "20kHz").forEach { freq ->
                        Text(text = freq, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun MinimalZenDeck(
    track: Track,
    isPlaying: Boolean,
    accentColor: Color,
    glassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val pulse = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "zen_transition")
        val animated by transition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "zen_pulse"
        )
        animated
    } else 1f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(280.dp),
        contentAlignment = Alignment.Center
    ) {
        // Zen Concentric Ripple Rings
        Canvas(modifier = Modifier.size(260.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val currentScale = if (isPlaying) pulse else 1f
            for (r in listOf(60f, 95f, 130f)) {
                drawCircle(
                    color = accentColor.copy(alpha = if (isPlaying) (0.28f / (r / 60f)) else 0.08f),
                    radius = r * currentScale,
                    center = center,
                    style = Stroke(width = 2.5f)
                )
            }
        }

        // Circular Zen Orb
        FrostedGlassSurface(
            glassEnabled = glassEnabled,
            shape = CircleShape,
            accentColor = accentColor,
            tintAlpha = 0.6f,
            modifier = Modifier
                .size(160.dp)
                .then(
                    if (isEmulatorRuntime) Modifier else Modifier.shadow(8.dp, CircleShape)
                )
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                TrackCoverArt(
                    coverArtwork = track.coverArtwork,
                    accentHex = track.accentColorHex,
                    artworkUrl = track.artworkUrl,
                    modifier = Modifier.size(130.dp),
                    cornerRadius = 65.dp,
                    glassRim = glassEnabled
                )
            }
        }
    }
}

@Composable
fun MultiPatternVisualizer(
    pattern: VisualizerPattern,
    isPlaying: Boolean,
    accentColor: Color,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    when (pattern) {
        VisualizerPattern.BARS_SPECTRUM -> {
            LiveWaveformVisualizer(
                isPlaying = isPlaying,
                accentColor = accentColor,
                bpm = bpm,
                barCount = 30,
                modifier = modifier
            )
        }
        VisualizerPattern.SINE_WAVE -> {
            FluidSineWaveVisualizer(
                isPlaying = isPlaying,
                accentColor = accentColor,
                bpm = bpm,
                modifier = modifier
            )
        }
        VisualizerPattern.PULSE_HALO -> {
            PulseHaloVisualizer(
                isPlaying = isPlaying,
                accentColor = accentColor,
                bpm = bpm,
                modifier = modifier
            )
        }
        VisualizerPattern.NEURAL_ORBIT -> {
            NeuralOrbitVisualizer(
                isPlaying = isPlaying,
                accentColor = accentColor,
                modifier = modifier
            )
        }
    }
}

@Composable
fun FluidSineWaveVisualizer(
    isPlaying: Boolean,
    accentColor: Color,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val phase = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "sine_transition")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sine_phase"
        )
        animated
    } else 0f

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h / 2f
        val points = 36
        val motion = if (isPlaying) 1f else 0.25f

        // Draw 2 harmonic overlapping sine waves
        for (waveIdx in 0..1) {
            val path = Path()
            val phaseOffset = if (waveIdx == 0) phase else -phase * 1.3f
            val waveColor = if (waveIdx == 0) accentColor else CyanWave

            for (i in 0..points) {
                val frac = i.toFloat() / points
                val x = w * frac
                val amp = (h * 0.40f * motion) * (if (waveIdx == 0) 1f else 0.7f)
                val y = midY + sin(frac * 4f * PI.toFloat() + phaseOffset) * amp
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }

            drawPath(
                path = path,
                color = waveColor.copy(alpha = if (isPlaying) 0.88f else 0.35f),
                style = Stroke(width = if (waveIdx == 0) 3.5f else 2.5f, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun PulseHaloVisualizer(
    isPlaying: Boolean,
    accentColor: Color,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val pulse = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "halo_transition")
        val animated by transition.animateFloat(
            initialValue = 0.2f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "halo_pulse"
        )
        animated
    } else 0.5f

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = (size.width / 2f).coerceAtMost(size.height / 2f)
        val motion = if (isPlaying) pulse else 0.5f

        val r1 = maxR * motion
        val r2 = (maxR * (motion + 0.5f)) % maxR

        drawCircle(
            color = accentColor.copy(alpha = if (isPlaying) (1f - motion) * 0.6f else 0.2f),
            radius = r1,
            center = center,
            style = Stroke(width = 3f)
        )

        drawCircle(
            color = CyanWave.copy(alpha = if (isPlaying) (1f - (r2 / maxR)) * 0.5f else 0.15f),
            radius = r2,
            center = center,
            style = Stroke(width = 2.5f)
        )
    }
}

@Composable
fun NeuralOrbitVisualizer(
    isPlaying: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val rotation = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "orbit_trans")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbit_rot"
        )
        animated
    } else 0f

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = (size.width / 2f).coerceAtMost(size.height / 2f) * 0.85f

        // Draw 3 orbital ellipses tilted at 0, 60, 120 degrees
        val orbitCount = 3
        for (i in 0 until orbitCount) {
            val angleDeg = i * 60f + rotation * (if (i % 2 == 0) 1f else -1f)
            val rad = Math.toRadians(angleDeg.toDouble())
            val orbX = center.x + (cos(rad) * maxR).toFloat()
            val orbY = center.y + (sin(rad) * maxR * 0.45f).toFloat()

            drawCircle(
                color = if (i == 0) CyanWave.copy(alpha = 0.35f) else if (i == 1) EmeraldPulse.copy(alpha = 0.35f) else AmberPro.copy(alpha = 0.35f),
                radius = maxR * 0.75f,
                center = center,
                style = Stroke(width = 1.5f)
            )

            if (isPlaying) {
                drawCircle(
                    color = if (i == 0) CyanWave else if (i == 1) EmeraldPulse else AmberPro,
                    radius = 5.5f,
                    center = Offset(orbX, orbY)
                )
            }
        }
    }
}

@Composable
fun FuturisticHologramDeck(
    track: Track,
    isPlaying: Boolean,
    accentColor: Color,
    glassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hologram_deck")
    val outerAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_rot"
    )
    val innerAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_rot"
    )
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_glow"
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Holographic Canvas Layer (Laser Rings, Orbiting Data Nodes, Frequency Arcs)
        Canvas(
            modifier = Modifier
                .size(310.dp)
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = size.width / 2f - 12f
            val midRadius = outerRadius * 0.78f
            val innerRadius = outerRadius * 0.54f

            // Outer Quantum HUD Ring with Tick Markers
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(
                        CyanWave.copy(alpha = 0.8f),
                        EmeraldPulse.copy(alpha = 0.2f),
                        accentColor.copy(alpha = 0.8f),
                        AmberPro.copy(alpha = 0.2f),
                        CyanWave.copy(alpha = 0.8f)
                    )
                ),
                radius = outerRadius,
                center = center,
                style = Stroke(width = 2.5f)
            )

            // Segmented radial tick bars
            val ticks = 32
            for (i in 0 until ticks) {
                val angleDeg = i * (360f / ticks) + outerAngle
                val rad = Math.toRadians(angleDeg.toDouble())
                val isMajor = i % 4 == 0
                val tickLen = if (isMajor) 14f else 7f
                val startX = center.x + (cos(rad) * (outerRadius - tickLen)).toFloat()
                val startY = center.y + (sin(rad) * (outerRadius - tickLen)).toFloat()
                val endX = center.x + (cos(rad) * outerRadius).toFloat()
                val endY = center.y + (sin(rad) * outerRadius).toFloat()
                drawLine(
                    color = if (isMajor) CyanWave else Color.White.copy(alpha = 0.35f),
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = if (isMajor) 2f else 1f
                )
            }

            // Mid Laser Arc (Counter-rotating)
            drawCircle(
                color = EmeraldPulse.copy(alpha = if (isPlaying) 0.65f else 0.25f),
                radius = midRadius,
                center = center,
                style = Stroke(width = 1.8f)
            )

            // Orbiting Quantum Particle Satellites
            val satellites = 4
            for (s in 0 until satellites) {
                val sAngle = s * (360f / satellites) + innerAngle
                val sRad = Math.toRadians(sAngle.toDouble())
                val satX = center.x + (cos(sRad) * midRadius).toFloat()
                val satY = center.y + (sin(sRad) * midRadius).toFloat()
                drawCircle(
                    color = if (s % 2 == 0) CyanWave else AmberPro,
                    radius = if (isPlaying) 4.5f * pulseGlow else 3.5f,
                    center = Offset(satX, satY)
                )
            }

            // Inner Frequency Core Ring
            drawCircle(
                color = accentColor.copy(alpha = if (isPlaying) 0.85f else 0.4f),
                radius = innerRadius,
                center = center,
                style = Stroke(width = 2f)
            )
        }

        // Center Holographic Cyber Core Disc
        Surface(
            shape = CircleShape,
            color = Color(0xFF030D13).copy(alpha = 0.92f),
            border = androidx.compose.foundation.BorderStroke(2.dp, CyanWave.copy(alpha = 0.75f)),
            modifier = Modifier
                .size(164.dp)
                .then(
                    if (isEmulatorRuntime) Modifier else Modifier.shadow(
                        elevation = if (isPlaying) 16.dp else 8.dp,
                        shape = CircleShape
                    )
                )
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize().padding(14.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = if (isPlaying) CyanWave else Color.White.copy(alpha = 0.5f),
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "NEURAL AI",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = CyanWave
                    )
                    Text(
                        text = if (isPlaying) "QUANTUM 96k" else "STANDBY",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPlaying) EmeraldPulse else Color.White.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Developed by Pankaj❤️",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = AmberPro.copy(alpha = 0.88f)
                    )
                }
            }
        }
    }
}
