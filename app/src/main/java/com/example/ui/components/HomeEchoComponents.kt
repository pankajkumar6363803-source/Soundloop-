package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CoverArtwork
import com.example.data.model.Playlist
import com.example.data.model.SOUNDLOOP_CATEGORIES
import com.example.data.model.SingerProfile
import com.example.data.model.Track
import com.example.data.remote.LiveRadioStation
import com.example.ui.theme.EmeraldPulse

internal val EchoCardBg = Color(0xFF13151B)
internal val EchoTileBg = Color(0xFF151820)
internal val EchoGlassSurface = Color(0xFF14171F).copy(alpha = 0.80f)
internal val EchoBorderSubtle = Color.White.copy(alpha = 0.14f)
internal val EchoGlassHighlight = Color.White.copy(alpha = 0.22f)
internal val EchoMutedText = Color(0xFF9CA3AF)

data class EchoMoodGenreTile(
    val label: String,
    val genreTarget: String,
    val stripColor: Color,
    val artwork: CoverArtwork = CoverArtwork.DESI_MIDNIGHT,
    val secondaryArtwork: CoverArtwork = CoverArtwork.LOFI_TOKYO
)

val ECHO_MOOD_GENRE_TILES = listOf(
    EchoMoodGenreTile("Chill", "Lo-Fi", Color(0xFF4B627D), CoverArtwork.LOFI_TOKYO, CoverArtwork.FOCUS_EMERALD),
    EchoMoodGenreTile("Commute", "Bollywood", Color(0xFF7B6B2E), CoverArtwork.ACOUSTIC_TAPE, CoverArtwork.DESI_MIDNIGHT),
    EchoMoodGenreTile("Energize", "Punjabi", Color(0xFF6B7034), CoverArtwork.SYNTHWAVE_CHROME, CoverArtwork.ELECTRONIC_PRISM),
    EchoMoodGenreTile("Feel good", "Pop", Color(0xFF4E6F52), CoverArtwork.FOCUS_EMERALD, CoverArtwork.HERO_STUDIO),
    EchoMoodGenreTile("Focus", "Acoustic", Color(0xFF3E4552), CoverArtwork.ACOUSTIC_TAPE, CoverArtwork.LOFI_TOKYO),
    EchoMoodGenreTile("Gaming", "Party & EDM", Color(0xFF3A3D4C), CoverArtwork.ELECTRONIC_PRISM, CoverArtwork.SYNTHWAVE_CHROME),
    EchoMoodGenreTile("Party", "Party & EDM", Color(0xFF5D487A), CoverArtwork.ELECTRONIC_PRISM, CoverArtwork.DESI_MIDNIGHT),
    EchoMoodGenreTile("Romance", "Romantic", Color(0xFF7A2E33), CoverArtwork.DESI_MIDNIGHT, CoverArtwork.ACOUSTIC_TAPE),
    EchoMoodGenreTile("Sad", "Indie", Color(0xFF524E4A), CoverArtwork.LOFI_TOKYO, CoverArtwork.HERO_STUDIO),
    EchoMoodGenreTile("90s Retro", "90s Retro", Color(0xFF2D4C6E), CoverArtwork.HERO_STUDIO, CoverArtwork.FOCUS_EMERALD)
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EchoTopHeader(
    isDark: Boolean,
    isSearchOpen: Boolean,
    activeGroupRoomCode: String?,
    onToggleSearch: () -> Unit,
    onOpenHistory: () -> Unit = {},
    onOpenGroupListen: () -> Unit,
    onOpenAllSongsVault: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenSettings: () -> Unit,
    onLongPressBrand: () -> Unit = {}
) {
    val primaryText = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
    val iconTint = if (isDark) Color.White.copy(alpha = 0.90f) else MaterialTheme.colorScheme.onBackground
    val haptics = LocalHapticFeedback.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .combinedClickable(
                    onClick = {},
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPressBrand()
                    },
                    onLongClickLabel = "Open Worldwide Live HD TV"
                )
                .padding(vertical = 4.dp, horizontal = 2.dp)
                .testTag("home_brand_longpress")
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color.White else MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                EchoInfinityMark(
                    color = if (isDark) Color.Black else Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = "SoundLoop",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                ),
                color = primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onOpenHistory,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_history_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = "Listening History",
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(
                onClick = onOpenGroupListen,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_listen_together_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Groups,
                    contentDescription = "Listen Together",
                    tint = if (activeGroupRoomCode != null) EmeraldPulse else iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(
                onClick = onToggleSearch,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_search_toggle_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search songs",
                    tint = if (isSearchOpen) EmeraldPulse else iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(
                onClick = onOpenAllSongsVault,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_language_list_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                    contentDescription = "All Songs List",
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(
                onClick = onOpenExtensions,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_extensions_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Extension,
                    contentDescription = "Sources & Extensions",
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_settings_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Open Settings",
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun EchoMoodFilterChipsRow(
    selectedGenre: String,
    isDark: Boolean,
    onSelectGenre: (String) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(SOUNDLOOP_CATEGORIES) { genre ->
            val selected = selectedGenre == genre
            val shape = RoundedCornerShape(10.dp)
            val fillBrush = when {
                selected && isDark -> Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.14f)
                    )
                )
                selected -> Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.primaryContainer
                    )
                )
                isDark -> Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A1D24).copy(alpha = 0.85f),
                        Color(0xFF0E1014).copy(alpha = 0.82f)
                    )
                )
                else -> Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }
            val borderColor = when {
                selected && isDark -> Color.White.copy(alpha = 0.42f)
                selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
                isDark -> Color.White.copy(alpha = 0.16f)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)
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
                    .border(0.9.dp, borderColor, shape)
                    .clickable { onSelectGenre(genre) }
                    .padding(horizontal = 13.dp, vertical = 8.dp)
                    .testTag("genre_chip_${genre.lowercase().replace(" ", "_")}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = textColor,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = genre,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = textColor,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun EchoSectionHeader(
    title: String,
    isDark: Boolean,
    overline: String? = null,
    leadingAvatarUrl: String? = null,
    leadingAvatarName: String? = null,
    leadingAccentHex: Long = 0xFF00E5A3,
    actionPillText: String? = null,
    onActionPillClick: (() -> Unit)? = null,
    onArrowClick: (() -> Unit)? = null,
    isLoading: Boolean = false
) {
    val primaryText = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
    val secondaryText = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 12.dp, top = 16.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!leadingAvatarName.isNullOrBlank()) {
                SingerAvatarBadge(
                    singerName = leadingAvatarName,
                    artworkUrl = leadingAvatarUrl,
                    accentColor = Color(leadingAccentHex),
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                if (!overline.isNullOrBlank()) {
                    Text(
                        text = overline.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.8.sp
                        ),
                        color = secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp
                    ),
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(18.dp),
                strokeWidth = 2.dp,
                color = primaryText
            )
        } else if (!actionPillText.isNullOrBlank() && onActionPillClick != null) {
            Box(
                modifier = Modifier
                    .padding(end = 4.dp)
                    .clip(CircleShape)
                    .background(
                        if (isDark) Color.White.copy(alpha = 0.08f) else Color.Transparent
                    )
                    .border(
                        width = 1.dp,
                        color = if (isDark) Color.White.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                        shape = CircleShape
                    )
                    .clickable(onClick = onActionPillClick)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = actionPillText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = primaryText
                )
            }
        } else if (onArrowClick != null) {
            IconButton(
                onClick = onArrowClick,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "See all $title",
                    tint = primaryText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Echo Music Top Hero Spotlight Carousel:
 * Full-bleed rounded artwork cards with translucent frosted smoked-glass caption bar overlaid
 * inside the bottom of each card + specular top rim.
 */
@Composable
fun EchoFeaturedSpotlightCarousel(
    tracks: List<Track>,
    isDark: Boolean,
    onPlayTrack: (Track) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(tracks, key = { "featured_${it.id}" }) { track ->
            val cardShape = RoundedCornerShape(18.dp)
            Box(
                modifier = Modifier
                    .width(274.dp)
                    .height(274.dp)
                    .clip(cardShape)
                    .background(if (isDark) EchoCardBg else MaterialTheme.colorScheme.surfaceVariant)
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                if (isDark) Color.White.copy(alpha = 0.24f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                                if (isDark) Color.White.copy(alpha = 0.08f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.10f)
                            )
                        ),
                        shape = cardShape
                    )
                    .clickable { onPlayTrack(track) }
                    .testTag("global_chart_card_${track.id}")
            ) {
                TrackCoverArt(
                    coverArtwork = track.coverArtwork,
                    accentHex = track.accentColorHex,
                    artworkUrl = track.artworkUrl,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 0.dp,
                    glassRim = false
                )

                // Subtle vignette so the glass bottom footer blends seamlessly like Echo Music
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.56f to Color.Transparent,
                                0.78f to Color(0xFF0A0C10).copy(alpha = 0.45f),
                                1.0f to Color(0xFF080A0D).copy(alpha = 0.88f)
                            )
                        )
                )

                // Frosted Glass Caption Overlay at Bottom of Card
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF141820).copy(alpha = 0.52f),
                                    Color(0xFF0B0D12).copy(alpha = 0.78f)
                                )
                            )
                        )
                ) {
                    HorizontalDivider(
                        thickness = 0.7.dp,
                        color = Color.White.copy(alpha = 0.20f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.30f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Frosted glass grouped track container used for "Forgotten favourites" and "Live performances"
 * matching Echo Music's dark translucent glass shelf styling.
 */
@Composable
fun EchoGlassTrackGroupCard(
    tracks: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    isDark: Boolean,
    onPlayTrack: (Track) -> Unit,
    onMoreClick: (Track) -> Unit
) {
    val groupShape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(groupShape)
            .background(
                if (isDark) {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF151820).copy(alpha = 0.72f),
                            Color(0xFF0E1015).copy(alpha = 0.80f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surfaceVariant,
                            MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                }
            )
            .border(
                width = 0.8.dp,
                color = if (isDark) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.18f),
                shape = groupShape
            )
            .padding(vertical = 4.dp)
    ) {
        tracks.forEachIndexed { idx, track ->
            EchoCompactTrackRow(
                track = track,
                isCurrent = currentTrackId == track.id,
                isPlaying = isPlaying,
                isDark = isDark,
                onPlayClick = { onPlayTrack(track) },
                onMoreClick = { onMoreClick(track) },
                horizontalStartPad = 12
            )
            if (idx < tracks.lastIndex) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = if (isDark) Color.White.copy(alpha = 0.06f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.10f),
                    modifier = Modifier.padding(start = 74.dp, end = 12.dp)
                )
            }
        }
    }
}

@Composable
fun EchoCompactTrackRow(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isDark: Boolean,
    onPlayClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalStartPad: Int = 16
) {
    val primaryText = when {
        isCurrent -> EmeraldPulse
        isDark -> Color.White
        else -> MaterialTheme.colorScheme.onBackground
    }
    val secondaryText = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isCurrent) EmeraldPulse.copy(alpha = 0.10f) else Color.Transparent)
            .clickable(onClick = onPlayClick)
            .padding(start = horizontalStartPad.dp, end = 4.dp, top = 7.dp, bottom = 7.dp)
            .testTag("track_row_${track.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TrackCoverArt(
            coverArtwork = track.coverArtwork,
            accentHex = track.accentColorHex,
            artworkUrl = track.artworkUrl,
            modifier = Modifier.size(52.dp),
            cornerRadius = 8.dp,
            showEqualizerOverlay = isCurrent && isPlaying,
            glassRim = false
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${track.artist} • ${formatTimeMs(track.durationMs)}",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                color = secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onMoreClick,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("more_btn_${track.id}")
        ) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = "Track options for ${track.title}",
                tint = secondaryText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun EchoSpeedDialGrid(
    tracks: List<Track>,
    currentTrackId: String?,
    onPlayTrack: (Track) -> Unit,
    onQuickMix: () -> Unit = { tracks.firstOrNull()?.let(onPlayTrack) }
) {
    val gridTracks = tracks.take(8)
    val collageTracks = tracks.take(4)
    val totalSlots = if (gridTracks.size >= 4) gridTracks.size + 1 else gridTracks.size
    val indices = (0 until totalSlots).toList()
    val rows = indices.chunked(3)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        rows.forEach { rowIndices ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowIndices.forEach { slotIdx ->
                    val tileShape = RoundedCornerShape(12.dp)
                    if (slotIdx < gridTracks.size) {
                        val track = gridTracks[slotIdx]
                        val isCurrent = track.id == currentTrackId
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(tileShape)
                                .border(
                                    width = if (isCurrent) 1.5.dp else 0.9.dp,
                                    color = if (isCurrent) EmeraldPulse else Color.White.copy(alpha = 0.16f),
                                    shape = tileShape
                                )
                                .clickable { onPlayTrack(track) }
                        ) {
                            TrackCoverArt(
                                coverArtwork = track.coverArtwork,
                                accentHex = track.accentColorHex,
                                artworkUrl = track.artworkUrl,
                                modifier = Modifier.fillMaxSize(),
                                cornerRadius = 0.dp,
                                glassRim = false
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to Color.White.copy(alpha = 0.06f),
                                            0.45f to Color.Transparent,
                                            0.72f to Color.Black.copy(alpha = 0.36f),
                                            1.0f to Color(0xFF0A0C10).copy(alpha = 0.88f)
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color(0xFF101318).copy(alpha = 0.45f))
                            ) {
                                HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.14f))
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    } else {
                        // 9th Echo Music Frosted 5-dot Die Quick-Mix tile
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(tileShape)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFF4B1D2B),
                                            Color(0xFF281018)
                                        )
                                    )
                                )
                                .border(0.9.dp, Color(0xFFE5989B).copy(alpha = 0.28f), tileShape)
                                .clickable(onClick = onQuickMix)
                                .testTag("speed_dial_quick_mix_tile")
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(34.dp)
                            ) {
                                val w = size.width
                                val h = size.height
                                val dieColor = Color(0xFFE8A5AA)
                                drawRoundRect(
                                    color = dieColor,
                                    topLeft = Offset.Zero,
                                    size = Size(w, h),
                                    cornerRadius = CornerRadius(w * 0.24f, w * 0.24f)
                                )
                                val dotColor = Color(0xFF3A1622)
                                val r = w * 0.088f
                                val c1 = w * 0.27f
                                val c2 = w * 0.50f
                                val c3 = w * 0.73f
                                drawCircle(dotColor, r, Offset(c1, c1))
                                drawCircle(dotColor, r, Offset(c3, c1))
                                drawCircle(dotColor, r, Offset(c2, c2))
                                drawCircle(dotColor, r, Offset(c1, c3))
                                drawCircle(dotColor, r, Offset(c3, c3))
                            }
                            Text(
                                text = "Quick mix",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
                repeat(3 - rowIndices.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun EchoKeepListeningCarousel(
    tracks: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    isDark: Boolean,
    onPlayTrack: (Track) -> Unit
) {
    val columns = tracks.take(12).chunked(2)
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(columns) { colTracks ->
            Column(
                modifier = Modifier.width(284.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                colTracks.forEach { track ->
                    val isCurrent = track.id == currentTrackId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onPlayTrack(track) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(62.dp)) {
                            TrackCoverArt(
                                coverArtwork = track.coverArtwork,
                                accentHex = track.accentColorHex,
                                artworkUrl = track.artworkUrl,
                                modifier = Modifier.fillMaxSize(),
                                cornerRadius = 10.dp,
                                showEqualizerOverlay = isCurrent && isPlaying,
                                glassRim = false
                            )
                            if (!isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0E1014).copy(alpha = 0.62f))
                                        .border(0.9.dp, Color.White.copy(alpha = 0.34f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (isCurrent) EmeraldPulse else if (isDark) Color.White else MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                color = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatTimeMs(track.durationMs),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                color = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EchoSingersSquareCarousel(
    singers: List<SingerProfile>,
    isDark: Boolean,
    onSelectSinger: (String) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("home_singers_row")
    ) {
        items(singers.take(24), key = { "singer_home_${it.name}" }) { singer ->
            Column(
                modifier = Modifier
                    .width(114.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectSinger(singer.name) }
                    .padding(vertical = 4.dp)
                    .testTag("home_singer_card_${singer.name.lowercase().replace(" ", "_")}"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SingerAvatarBadge(
                    singerName = singer.name,
                    artworkUrl = singer.artworkUrl,
                    accentColor = Color(singer.accentHex),
                    modifier = Modifier.size(104.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = singer.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (singer.savedCount > 0) "${singer.savedCount} songs" else singer.category,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    color = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun EchoSquareTrackCarousel(
    tracks: List<Track>,
    isDark: Boolean,
    keyPrefix: String,
    onPlayTrack: (Track) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(tracks, key = { "${keyPrefix}_${it.id}" }) { track ->
            Column(
                modifier = Modifier
                    .width(138.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onPlayTrack(track) }
            ) {
                Box(
                    modifier = Modifier
                        .size(138.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            0.8.dp,
                            if (isDark) Color.White.copy(alpha = 0.14f) else Color.Transparent,
                            RoundedCornerShape(12.dp)
                        )
                ) {
                    TrackCoverArt(
                        coverArtwork = track.coverArtwork,
                        accentHex = track.accentColorHex,
                        artworkUrl = track.artworkUrl,
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = 0.dp,
                        glassRim = false
                    )
                }
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun EchoPlaylistsSquareCarousel(
    playlists: List<Playlist>,
    isDark: Boolean,
    onPlayPlaylist: (Playlist) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(playlists, key = { it.id }) { playlist ->
            val firstArtworkUrl = playlist.tracks.firstOrNull()?.artworkUrl
            Column(
                modifier = Modifier
                    .width(142.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onPlayPlaylist(playlist) }
                    .testTag("home_playlist_${playlist.id}")
            ) {
                Box(
                    modifier = Modifier
                        .size(142.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            0.8.dp,
                            if (isDark) Color.White.copy(alpha = 0.14f) else Color.Transparent,
                            RoundedCornerShape(12.dp)
                        )
                ) {
                    TrackCoverArt(
                        coverArtwork = playlist.coverArtwork,
                        accentHex = 0xFF00E5A3,
                        artworkUrl = firstArtworkUrl,
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = 0.dp,
                        glassRim = false
                    )
                }
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Playlist • ${playlist.tracks.size} songs",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun EchoMoodAndGenresGrid(
    isDark: Boolean,
    onSelectGenre: (String) -> Unit
) {
    val rows = ECHO_MOOD_GENRE_TILES.chunked(2)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        rows.forEach { rowTiles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowTiles.forEach { tile ->
                    val shape = RoundedCornerShape(16.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .clip(shape)
                            .background(
                                if (isDark) {
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            tile.stripColor.copy(alpha = 0.42f),
                                            tile.stripColor.copy(alpha = 0.24f),
                                            Color(0xFF161820).copy(alpha = 0.85f)
                                        )
                                    )
                                } else {
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            tile.stripColor.copy(alpha = 0.22f),
                                            MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    )
                                }
                            )
                            .border(
                                width = 0.9.dp,
                                brush = if (isDark) {
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.28f),
                                            Color.White.copy(alpha = 0.10f)
                                        )
                                    )
                                } else {
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.85f),
                                            tile.stripColor.copy(alpha = 0.30f)
                                        )
                                    )
                                },
                                shape = shape
                            )
                            .clickable { onSelectGenre(tile.genreTarget) }
                            .testTag("mood_card_${tile.label.lowercase().replace(" ", "_")}")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = if (isDark) 0.10f else 0.18f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        // Tilted layered album covers on the right (Frosted Glass Moods style)
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 6.dp)
                        ) {
                            TrackCoverArt(
                                coverArtwork = tile.secondaryArtwork,
                                accentHex = 0xFFFFFFFF,
                                artworkUrl = null,
                                modifier = Modifier
                                    .size(44.dp)
                                    .offset(x = (-18).dp, y = 2.dp)
                                    .graphicsLayer { rotationZ = -12f },
                                cornerRadius = 8.dp,
                                glassRim = false
                            )
                            TrackCoverArt(
                                coverArtwork = tile.artwork,
                                accentHex = 0xFFFFFFFF,
                                artworkUrl = null,
                                modifier = Modifier
                                    .size(48.dp)
                                    .offset(x = 2.dp, y = 3.dp)
                                    .graphicsLayer { rotationZ = 7f },
                                cornerRadius = 8.dp,
                                glassRim = false
                            )
                        }

                        Text(
                            text = tile.label,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 14.dp, end = 64.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EchoRadioCarousel(
    stations: List<LiveRadioStation>,
    isDark: Boolean,
    onPlayStation: (LiveRadioStation) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(stations, key = { "radio_${it.id}" }) { station ->
            Column(
                modifier = Modifier
                    .width(138.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onPlayStation(station) }
                    .testTag("radio_station_card_${station.id}")
            ) {
                Box(
                    modifier = Modifier
                        .size(138.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            0.8.dp,
                            if (isDark) Color.White.copy(alpha = 0.14f) else Color.Transparent,
                            RoundedCornerShape(12.dp)
                        )
                ) {
                    TrackCoverArt(
                        coverArtwork = CoverArtwork.ELECTRONIC_PRISM,
                        accentHex = 0xFF00E5A3,
                        artworkUrl = station.artworkUrl,
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = 0.dp,
                        glassRim = false
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.72f))
                            .border(0.7.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "LIVE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = EmeraldPulse
                        )
                    }
                }
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${station.country} • FM",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun EchoInfinityMark(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.5f)
            cubicTo(w * 0.24f, h * 0.14f, w * 0.06f, h * 0.86f, w * 0.5f, h * 0.5f)
            cubicTo(w * 0.76f, h * 0.14f, w * 0.94f, h * 0.86f, w * 0.5f, h * 0.5f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = w * 0.13f, cap = StrokeCap.Round)
        )
    }
}
