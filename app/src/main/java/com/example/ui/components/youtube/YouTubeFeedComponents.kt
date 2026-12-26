package com.example.ui.components.youtube

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.Whatshot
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.remote.WorldVideoItem
import com.example.ui.theme.EmeraldPulse
import kotlin.math.abs

// SoundLoop frosted-glass video theme tokens
internal val YouTubeRed = EmeraldPulse
internal val YouTubeDarkBg = Color(0xFF000000)
internal val YouTubeDarkSurface = Color(0xFF1A1E28).copy(alpha = 0.72f)
internal val YouTubeDarkSurfaceSoft = Color(0xFF13161F).copy(alpha = 0.68f)
internal val YouTubeMutedDark = Color(0xFFA7B0C0)

internal fun glassSurfaceBrush(isDark: Boolean): Brush = if (isDark) {
    Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.11f),
            Color.White.copy(alpha = 0.05f)
        )
    )
} else {
    Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.88f),
            Color(0xFFEEF1F6).copy(alpha = 0.78f)
        )
    )
}

internal fun glassBorderBrush(isDark: Boolean): Brush = if (isDark) {
    Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.28f),
            Color.White.copy(alpha = 0.10f),
            Color.White.copy(alpha = 0.06f)
        )
    )
} else {
    Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.96f),
            Color.Black.copy(alpha = 0.08f)
        )
    )
}

internal data class YouTubeFilterChip(
    val label: String,
    val apiCategory: String
)

internal val YOUTUBE_FILTER_CHIPS = listOf(
    YouTubeFilterChip("All", "All"),
    YouTubeFilterChip("For You", "All"),
    YouTubeFilterChip("Music", "Bollywood HD"),
    YouTubeFilterChip("Movies", "Movies HD"),
    YouTubeFilterChip("Trending", "Trending Worldwide"),
    YouTubeFilterChip("Live", "Live Concerts"),
    YouTubeFilterChip("South Movies", "South Movies"),
    YouTubeFilterChip("Punjabi", "Punjabi Beats"),
    YouTubeFilterChip("South Hits", "South Hits"),
    YouTubeFilterChip("Lo-Fi", "Lo-Fi & Chill"),
    YouTubeFilterChip("Sports", "Sports Highlights"),
    YouTubeFilterChip("Bhojpuri", "Bhojpuri HD"),
    YouTubeFilterChip("Global Pop", "Global Pop")
)

internal val YOUTUBE_SEARCH_SUGGESTIONS = listOf(
    "Arijit Singh new song",
    "Trending songs India",
    "Full Hindi movie HD",
    "South movie Hindi dubbed",
    "Punjabi latest hits",
    "Lo-Fi study chill",
    "Cricket match highlights",
    "Live music concert",
    "90s Bollywood classics"
)

private val AVATAR_COLORS = listOf(
    Color(0xFF0E7490),
    Color(0xFF1D4ED8),
    Color(0xFF047857),
    Color(0xFFB45309),
    Color(0xFF6D28D9),
    Color(0xFF0F766E),
    Color(0xFFBE185D),
    Color(0xFF334155)
)

@Composable
internal fun SoundLoopBrandBadge(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val textColor = if (isDark) Color.White else Color(0xFF0F172A)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(29.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(glassSurfaceBrush(isDark))
                .border(0.9.dp, glassBorderBrush(isDark), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.soundloop_icon_fg_1796569835249),
                contentDescription = "SoundLoop logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(9.dp))
            )
        }
        Text(
            text = "SoundLoop",
            color = textColor,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.5).sp
        )
    }
}

@Composable
internal fun YouTubeChannelAvatar(
    channelName: String,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val clean = channelName.trim().ifEmpty { "S" }
    val bgColor = AVATAR_COLORS[abs(clean.lowercase().hashCode()) % AVATAR_COLORS.size]
    val initial = clean.first().uppercaseChar().toString()
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .border(0.7.dp, Color.White.copy(alpha = 0.24f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.42f).sp
        )
    }
}

@Composable
internal fun YouTubeTopBar(
    isDark: Boolean,
    hasUnreadNotifications: Boolean,
    onBackToMusic: () -> Unit,
    onRefresh: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSearch: () -> Unit
) {
    val textColor = if (isDark) Color.White else Color(0xFF0F172A)
    val barBg = if (isDark) {
        Brush.verticalGradient(
            listOf(Color(0xFF131722).copy(alpha = 0.86f), Color(0xFF0C0F16).copy(alpha = 0.72f))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.88f), Color(0xFFF3F5F8).copy(alpha = 0.78f))
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(barBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(54.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onBackToMusic,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("world_videos_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Music",
                        tint = textColor
                    )
                }
                SoundLoopBrandBadge(isDark = isDark)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("sl_video_refresh_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh feed",
                        tint = textColor,
                        modifier = Modifier.size(21.dp)
                    )
                }
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("sl_video_notifications_btn")
                ) {
                    Box {
                        Icon(
                            imageVector = if (hasUnreadNotifications) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                            contentDescription = "Notifications",
                            tint = textColor,
                            modifier = Modifier.size(22.dp)
                        )
                        if (hasUnreadNotifications) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldPulse)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("sl_video_search_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search SoundLoop",
                        tint = textColor,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
        }
        HorizontalDivider(
            color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
            thickness = 0.6.dp
        )
    }
}

@Composable
internal fun YouTubeFilterChipsBar(
    selectedLabel: String,
    isDark: Boolean,
    syncedLabel: String? = null,
    onSelect: (YouTubeFilterChip) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!syncedLabel.isNullOrBlank()) {
            item(key = "synced_pill") {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(EmeraldPulse.copy(alpha = 0.16f))
                        .border(0.8.dp, EmeraldPulse.copy(alpha = 0.45f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = syncedLabel,
                        color = if (isDark) EmeraldPulse else Color(0xFF047857),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
        items(YOUTUBE_FILTER_CHIPS, key = { it.label }) { chip ->
            val selected = chip.label == selectedLabel
            val bgBrush = when {
                selected && isDark -> Brush.verticalGradient(listOf(Color.White, Color(0xFFE6EAF0)))
                selected -> Brush.verticalGradient(listOf(Color(0xFF111827), Color(0xFF1F2937)))
                else -> glassSurfaceBrush(isDark)
            }
            val border = if (selected) {
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.7f), Color.White.copy(alpha = 0.2f)))
            } else {
                glassBorderBrush(isDark)
            }
            val fg = when {
                selected && isDark -> Color(0xFF0B0E14)
                selected -> Color.White
                isDark -> Color.White.copy(alpha = 0.90f)
                else -> Color(0xFF111827)
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(bgBrush)
                    .border(0.8.dp, border, CircleShape)
                    .clickable { onSelect(chip) }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
                    .testTag("sl_chip_${chip.label.lowercase().replace(" ", "_")}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = chip.label,
                    color = fg,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun YouTubeVideoFeedCard(
    item: WorldVideoItem,
    isDark: Boolean,
    isActive: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    onChannelClick: () -> Unit
) {
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) YouTubeMutedDark else Color(0xFF64748B)
    val cardShape = RoundedCornerShape(20.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .clip(cardShape)
            .background(glassSurfaceBrush(isDark))
            .border(0.85.dp, glassBorderBrush(isDark), cardShape)
            .clickable(onClick = onClick)
            .testTag("sl_video_card_${item.videoId}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black)
        ) {
            AsyncImage(
                model = item.thumbnailUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(CircleShape)
                        .background(EmeraldPulse.copy(alpha = 0.92f))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "PLAYING",
                        color = Color(0xFF002116),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (item.isLive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clip(CircleShape)
                        .background(EmeraldPulse.copy(alpha = 0.92f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "LIVE",
                        color = Color(0xFF002116),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (item.durationText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(7.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = item.durationText,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 11.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            YouTubeChannelAvatar(
                channelName = item.artistOrChannel,
                size = 38.dp,
                modifier = Modifier.clickable(onClick = onChannelClick)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = textPrimary,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val agePart = if (item.uploadAgeDays > 0L) " • ${formatUploadAge(item.uploadAgeDays)}" else ""
                    val meta = buildString {
                        append(item.artistOrChannel)
                        if (item.viewsText.isNotBlank()) append(" • ${item.viewsText}")
                        append(agePart)
                    }
                    Text(
                        text = meta,
                        color = textMuted,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.isVerifiedChannel) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Verified",
                            tint = EmeraldPulse,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("sl_video_more_${item.videoId}")
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "More options",
                    tint = textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
internal fun YouTubeShortsShelf(
    items: List<WorldVideoItem>,
    isDark: Boolean,
    onOpenShort: (WorldVideoItem) -> Unit,
    onMoreClick: (WorldVideoItem) -> Unit
) {
    if (items.isEmpty()) return
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(EmeraldPulse.copy(alpha = 0.22f))
                    .border(0.7.dp, EmeraldPulse.copy(alpha = 0.55f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Whatshot,
                    contentDescription = null,
                    tint = EmeraldPulse,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = "Shorts",
                color = textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items.take(10), key = { "short_shelf_${it.source}_${it.videoId}" }) { item ->
                Box(
                    modifier = Modifier
                        .width(154.dp)
                        .height(262.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black)
                        .border(0.85.dp, glassBorderBrush(isDark), RoundedCornerShape(18.dp))
                        .clickable { onOpenShort(item) }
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
                                    colors = listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.85f))
                                )
                            )
                    )
                    IconButton(
                        onClick = { onMoreClick(item) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Short options",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(11.dp)
                    ) {
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 16.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.viewsText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.viewsText,
                                color = Color.White.copy(alpha = 0.80f),
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun YouTubeBottomNavBar(
    selectedTab: YouTubeNavTab,
    isDark: Boolean,
    onSelectTab: (YouTubeNavTab) -> Unit
) {
    val activeColor = if (isDark) Color.White else Color(0xFF0F172A)
    val inactiveColor = if (isDark) Color.White.copy(alpha = 0.62f) else Color(0xFF64748B)
    val pillShape = RoundedCornerShape(28.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .clip(pillShape)
                .background(
                    if (isDark) {
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF1D2230).copy(alpha = 0.88f),
                                Color(0xFF0E1118).copy(alpha = 0.92f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.90f),
                                Color(0xFFECEFF4).copy(alpha = 0.92f)
                            )
                        )
                    }
                )
                .border(0.95.dp, glassBorderBrush(isDark), pillShape)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            YouTubeNavTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                val icon = when (tab) {
                    YouTubeNavTab.HOME -> if (isSelected) Icons.Filled.Home else Icons.Outlined.Home
                    YouTubeNavTab.SHORTS -> if (isSelected) Icons.Filled.Whatshot else Icons.Outlined.Whatshot
                    YouTubeNavTab.SUBS -> if (isSelected) Icons.Filled.Subscriptions else Icons.Outlined.Subscriptions
                    YouTubeNavTab.YOU -> if (isSelected) Icons.Filled.AccountCircle else Icons.Outlined.AccountCircle
                }
                val tint = if (isSelected) activeColor else inactiveColor
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            if (isSelected) {
                                if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
                            } else Color.Transparent
                        )
                        .clickable { onSelectTab(tab) }
                        .testTag("sl_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = tab.label,
                            color = tint,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun YouTubeSearchScreen(
    query: String,
    isDark: Boolean,
    history: List<String>,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onClose: () -> Unit
) {
    val bg = if (isDark) YouTubeDarkBg else Color(0xFFF6F7F9)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) YouTubeMutedDark else Color(0xFF64748B)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Close search",
                    tint = textPrimary
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(glassSurfaceBrush(isDark))
                    .border(0.85.dp, glassBorderBrush(isDark), CircleShape)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text("Search SoundLoop", color = textMuted, fontSize = 15.sp)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = textPrimary, fontSize = 15.sp),
                        cursorBrush = SolidColor(EmeraldPulse),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmitQuery(query) }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sl_video_search_input")
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear",
                            tint = textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        val qLower = query.trim().lowercase()
        val filteredHistory = if (qLower.isEmpty()) history else history.filter { it.lowercase().contains(qLower) }
        val filteredSuggestions = YOUTUBE_SEARCH_SUGGESTIONS
            .filter { s -> (qLower.isEmpty() || s.lowercase().contains(qLower)) && filteredHistory.none { it.equals(s, ignoreCase = true) } }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            if (filteredHistory.isNotEmpty() && qLower.isEmpty()) {
                item(key = "history_hdr") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent searches", color = textMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Text(
                            text = "Clear all",
                            color = EmeraldPulse,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable(onClick = onClearHistory)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            items(filteredHistory, key = { "hist_$it" }) { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSubmitQuery(entry) }
                        .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.History, contentDescription = null, tint = textPrimary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = entry,
                        color = textPrimary,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onRemoveHistory(entry) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.Close, contentDescription = "Remove", tint = textMuted, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onQueryChange(entry) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.NorthWest, contentDescription = "Fill query", tint = textPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
            items(filteredSuggestions, key = { "sug_$it" }) { suggestion ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSubmitQuery(suggestion) }
                        .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = textPrimary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = suggestion,
                        color = textPrimary,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onQueryChange(suggestion) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.NorthWest, contentDescription = "Fill query", tint = textPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
