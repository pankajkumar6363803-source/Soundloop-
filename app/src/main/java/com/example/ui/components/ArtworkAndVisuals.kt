package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import androidx.compose.runtime.remember
import com.example.data.model.CoverArtwork
import com.example.data.model.Track
import com.example.ui.theme.AmberPro
import com.example.ui.theme.CoralHeart
import com.example.ui.theme.CyanWave
import com.example.ui.theme.EmeraldPulse
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%d:%02d".format(mins, secs)
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "Offline"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) "%.1f MB".format(mb) else "${(bytes / 1024L).coerceAtLeast(1L)} KB"
}

@Composable
fun TrackCoverArt(
    coverArtwork: CoverArtwork,
    accentHex: Long,
    modifier: Modifier = Modifier,
    artworkUrl: String? = null,
    cornerRadius: Dp = 14.dp,
    showEqualizerOverlay: Boolean = false,
    glassRim: Boolean = false,
    maxImageSizePx: Int = 512
) {
    val shape = RoundedCornerShape(cornerRadius)
    val accent = Color(accentHex)
    val fallbackPainter = painterResource(id = coverArtwork.drawableResId())
    val context = LocalContext.current

    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(
                if (glassRim) {
                    Modifier.border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.45f),
                                Color.White.copy(alpha = 0.08f),
                                accent.copy(alpha = 0.35f)
                            )
                        ),
                        shape = shape
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!artworkUrl.isNullOrBlank()) {
            val imageRequest = remember(context, artworkUrl, maxImageSizePx) {
                ImageRequest.Builder(context)
                    .data(artworkUrl)
                    .size(maxImageSizePx)
                    .precision(Precision.INEXACT)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = "Album artwork",
                placeholder = fallbackPainter,
                error = fallbackPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = fallbackPainter,
                contentDescription = "Track artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (coverArtwork == CoverArtwork.DESI_MIDNIGHT ||
                coverArtwork == CoverArtwork.FOCUS_EMERALD ||
                coverArtwork == CoverArtwork.ELECTRONIC_PRISM
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.36f),
                                    Color(0xFF0B0D14).copy(alpha = 0.42f)
                                )
                            )
                        )
                )
            }
        }

        if (showEqualizerOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.48f)),
                contentAlignment = Alignment.Center
            ) {
                LiveWaveformVisualizer(
                    isPlaying = true,
                    accentColor = EmeraldPulse,
                    bpm = 110,
                    barCount = 5,
                    modifier = Modifier
                        .width(28.dp)
                        .height(18.dp)
                )
            }
        }
    }
}

@Composable
fun LiveWaveformVisualizer(
    isPlaying: Boolean,
    accentColor: Color,
    bpm: Int,
    modifier: Modifier = Modifier,
    barCount: Int = 24
) {
    val phase = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "waveform")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = ((60_000f / bpm.coerceIn(60, 150)) * 2).toInt(),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
        animated
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val barWidth = size.width / (barCount * 1.75f)
        val gap = (size.width - barWidth * barCount) / (barCount - 1).coerceAtLeast(1)
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val norm = i.toFloat() / barCount.coerceAtLeast(1)
            val amplitude = if (isPlaying) {
                val wave1 = abs(sin(phase + i * 0.55f))
                val wave2 = abs(sin(phase * 1.5f - i * 0.32f))
                (0.22f + 0.78f * (wave1 * 0.65f + wave2 * 0.35f))
            } else {
                0.18f + 0.14f * abs(sin(norm * PI.toFloat() * 3f))
            }
            val barHeight = (size.height * amplitude).coerceAtLeast(4f)
            val x = i * (barWidth + gap)
            val color = if (i % 3 == 0) CyanWave else accentColor
            drawRoundRect(
                color = color.copy(alpha = if (isPlaying) 0.92f else 0.45f),
                topLeft = Offset(x, centerY - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun KineticLyricsVideoCanvas(
    isPlaying: Boolean,
    accentColor: Color,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val phase = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "lyrics_video_bg")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = ((60_000f / bpm.coerceIn(60, 150)) * 8).toInt(),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "lyrics_video_phase"
        )
        animated
    } else {
        0.5f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val motion = if (isPlaying) 1f else 0.25f

        val orbCount = 6
        for (i in 0 until orbCount) {
            val angle = phase + i * 1.05f
            val cx = w * (0.2f + 0.6f * (0.5f + 0.5f * kotlin.math.cos(angle * 0.7f + i)))
            val cy = h * (0.15f + 0.7f * (0.5f + 0.5f * sin(angle * 0.9f + i * 1.3f)))
            val r = (w.coerceAtMost(h) * (0.26f + 0.08f * sin(angle * motion)))
            val orbColor = when (i % 3) {
                0 -> accentColor
                1 -> CyanWave
                else -> EmeraldPulse
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        orbColor.copy(alpha = if (isPlaying) 0.30f else 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = r
                ),
                center = Offset(cx, cy),
                radius = r
            )
        }

        // Subtle horizontal beat-reactive light wave across center
        val wavePoints = 20
        val wavePath = Path().apply {
            for (i in 0..wavePoints) {
                val frac = i.toFloat() / wavePoints
                val x = w * frac
                val yOffset = sin(phase * 2f + frac * 6f) * (h * 0.035f * motion)
                val y = h * 0.5f + yOffset
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        drawPath(
            path = wavePath,
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, accentColor.copy(alpha = 0.28f), CyanWave.copy(alpha = 0.25f), Color.Transparent)
            ),
            style = Stroke(width = 3f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun EqualizerCurveCanvas(
    bandLevelsDb: List<Int>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h / 2f

        listOf(0.15f, 0.5f, 0.85f).forEach { yFrac ->
            drawLine(
                color = Color.White.copy(alpha = if (yFrac == 0.5f) 0.18f else 0.08f),
                start = Offset(0f, h * yFrac),
                end = Offset(w, h * yFrac),
                strokeWidth = 1.5f
            )
        }

        val count = bandLevelsDb.size.coerceAtLeast(2)
        val points = bandLevelsDb.mapIndexed { index, db ->
            val x = (index.toFloat() / (count - 1)) * (w - 32f) + 16f
            val normalized = (-db.coerceIn(-12, 12)) / 12f
            val y = midY + normalized * (h * 0.36f)
            Offset(x, y)
        }

        val strokePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.size - 1) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(strokePath)
            lineTo(points.last().x, h)
            lineTo(points.first().x, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(accentColor.copy(alpha = 0.32f), Color.Transparent)
            )
        )

        drawPath(
            path = strokePath,
            color = accentColor,
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )

        points.forEach { pt ->
            drawCircle(color = Color(0xFF0B0D14), radius = 10f, center = pt)
            drawCircle(color = accentColor, radius = 7f, center = pt)
        }
    }
}

@Composable
fun ProUnlockedBadge(
    label: String = "LOSSLESS • AD-FREE",
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = AmberPro.copy(alpha = 0.16f),
        border = androidx.compose.foundation.BorderStroke(1.dp, AmberPro.copy(alpha = 0.5f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = AmberPro,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun TrackRowItem(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    downloadProgress: Float?,
    onPlayClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    glassEnabled: Boolean = true
) {
    val accent = Color(track.accentColorHex)

    if (isCurrent && glassEnabled) {
        FrostedGlassSurface(
            glassEnabled = true,
            shape = RoundedCornerShape(18.dp),
            accentColor = accent,
            tintAlpha = 0.48f,
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onPlayClick)
                .testTag("track_row_${track.id}")
        ) {
            TrackRowInnerContent(
                track = track,
                isCurrent = true,
                isPlaying = isPlaying,
                downloadProgress = downloadProgress,
                onFavoriteClick = onFavoriteClick,
                onDownloadClick = onDownloadClick,
                onMoreClick = onMoreClick
            )
        }
    } else {
        val containerColor = if (isCurrent) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
        } else {
            Color.Transparent
        }
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onPlayClick)
                .testTag("track_row_${track.id}"),
            color = containerColor,
            shape = RoundedCornerShape(16.dp)
        ) {
            TrackRowInnerContent(
                track = track,
                isCurrent = isCurrent,
                isPlaying = isPlaying,
                downloadProgress = downloadProgress,
                onFavoriteClick = onFavoriteClick,
                onDownloadClick = onDownloadClick,
                onMoreClick = onMoreClick
            )
        }
    }
}

@Composable
private fun TrackRowInnerContent(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    downloadProgress: Float?,
    onFavoriteClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TrackCoverArt(
            coverArtwork = track.coverArtwork,
            accentHex = track.accentColorHex,
            artworkUrl = track.artworkUrl,
            modifier = Modifier.size(54.dp),
            cornerRadius = 10.dp,
            showEqualizerOverlay = isCurrent && isPlaying,
            glassRim = false
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (track.isDownloaded) {
                    Icon(
                        imageVector = Icons.Filled.OfflinePin,
                        contentDescription = "Available offline",
                        tint = EmeraldPulse,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = "${track.artist} • ${formatTimeMs(track.durationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = track.qualityLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (track.qualityLabel.contains("FLAC") ||
                            track.qualityLabel.contains("ALAC") ||
                            track.qualityLabel.contains("Lossless")
                        ) AmberPro else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = track.genre,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        IconButton(
            onClick = onFavoriteClick,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("favorite_btn_${track.id}")
        ) {
            Icon(
                imageVector = if (track.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (track.isFavorite) "Remove favorite" else "Add favorite",
                tint = if (track.isFavorite) CoralHeart else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (downloadProgress != null) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    progress = { downloadProgress },
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.5.dp,
                    color = EmeraldPulse
                )
            }
        } else if (!track.isLocalImport) {
            IconButton(
                onClick = onDownloadClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("download_btn_${track.id}")
            ) {
                Icon(
                    imageVector = if (track.isDownloaded) Icons.Filled.CheckCircle else Icons.Filled.Download,
                    contentDescription = if (track.isDownloaded) "Downloaded offline" else "Download offline",
                    tint = if (track.isDownloaded) EmeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = "Device audio file",
                    tint = AmberPro,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        IconButton(
            onClick = onMoreClick,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("more_btn_${track.id}")
        ) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = "Track options",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
