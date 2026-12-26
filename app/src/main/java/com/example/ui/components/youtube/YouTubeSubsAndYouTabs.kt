package com.example.ui.components.youtube

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.remote.WorldVideoItem

@Composable
internal fun YouTubeSubscriptionsTab(
    feedPool: List<WorldVideoItem>,
    store: YouTubeUserStore,
    isDark: Boolean,
    activeVideoId: String?,
    onPlayVideo: (WorldVideoItem) -> Unit,
    onMoreClick: (WorldVideoItem) -> Unit
) {
    val textPrimary = if (isDark) Color.White else Color(0xFF0F0F0F)
    val textMuted = if (isDark) YouTubeMutedDark else Color(0xFF606060)
    var selectedChannel by remember { mutableStateOf<String?>(null) }

    val availableChannels = remember(feedPool, store.watchHistory) {
        (feedPool + store.watchHistory)
            .map { it.artistOrChannel }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .take(18)
    }

    val directVideos = remember(feedPool, store.watchHistory, selectedChannel) {
        val combined = (feedPool + store.watchHistory).distinctBy { "${it.source}:${it.videoId}" }
        if (selectedChannel == null) {
            combined
        } else {
            combined.filter { it.artistOrChannel.equals(selectedChannel, ignoreCase = true) }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("yt_subs_tab"),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        if (availableChannels.isNotEmpty()) {
            item(key = "official_channels_bar") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "all_official") {
                        val isAll = selectedChannel == null
                        Column(
                            modifier = Modifier
                                .width(62.dp)
                                .clickable { selectedChannel = null },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(if (isAll) YouTubeRed else if (isDark) YouTubeDarkSurface else Color(0xFFEDEDED)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "All",
                                    color = if (isAll) Color.White else textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text("Direct", color = if (isAll) textPrimary else textMuted, fontSize = 11.sp, maxLines = 1)
                        }
                    }
                    items(availableChannels, key = { "official_ch_$it" }) { ch ->
                        val isSel = selectedChannel.equals(ch, ignoreCase = true)
                        Column(
                            modifier = Modifier
                                .width(62.dp)
                                .clickable { selectedChannel = if (isSel) null else ch },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(if (isSel) YouTubeRed else Color.Transparent)
                                    .padding(if (isSel) 2.dp else 0.dp)
                            ) {
                                YouTubeChannelAvatar(channelName = ch, size = if (isSel) 48.dp else 52.dp)
                            }
                            Text(
                                text = ch,
                                color = if (isSel) textPrimary else textMuted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                HorizontalDivider(color = textMuted.copy(alpha = 0.16f))
            }
        }

        if (directVideos.isNotEmpty()) {
            items(directVideos, key = { "official_vid_${it.source}_${it.videoId}" }) { item ->
                YouTubeVideoFeedCard(
                    item = item,
                    isDark = isDark,
                    isActive = item.videoId == activeVideoId,
                    onClick = { onPlayVideo(item) },
                    onMoreClick = { onMoreClick(item) },
                    onChannelClick = {
                        selectedChannel = if (selectedChannel.equals(item.artistOrChannel, ignoreCase = true)) {
                            null
                        } else {
                            item.artistOrChannel
                        }
                    }
                )
            }
        } else {
            item(key = "official_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Direct official videos load automatically here.",
                        color = textMuted,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
internal fun YouTubeYouTab(
    feedPool: List<WorldVideoItem>,
    savedVideoIds: Set<String>,
    store: YouTubeUserStore,
    isDark: Boolean,
    connectedSummary: String = "Link YouTube, YouTube Music & Spotify",
    onOpenConnectedAccounts: () -> Unit = {},
    onPlayVideo: (WorldVideoItem) -> Unit,
    onOpenSettings: () -> Unit
) {
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) YouTubeMutedDark else Color(0xFF64748B)

    val likedVideos = store.likedVideosFrom(feedPool)
    val downloadedVideos = remember(feedPool, store.watchHistory, savedVideoIds) {
        (store.watchHistory + feedPool)
            .distinctBy { "${it.source}:${it.videoId}" }
            .filter { savedVideoIds.contains("${it.source}_${it.videoId}") }
    }

    var expandedSection by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sl_you_tab"),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Profile Header
        item(key = "you_profile") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                YouTubeChannelAvatar(channelName = "You", size = 56.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text("You", color = textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${store.subscribedChannels.size} subscriptions • ${store.watchHistory.size} watched",
                        color = textMuted,
                        fontSize = 13.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(glassSurfaceBrush(isDark))
                        .clickable(onClick = onOpenSettings)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = "Playback settings", tint = textPrimary, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Connected Accounts Sync Card (YouTube, YouTube Music & Spotify)
        item(key = "you_connected_accounts") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(glassSurfaceBrush(isDark))
                    .clickable(onClick = onOpenConnectedAccounts)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("sl_video_link_accounts_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Connected Accounts",
                        color = textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = connectedSummary,
                        color = textMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isDark) Color.White else Color(0xFF0F172A))
                        .padding(horizontal = 13.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Manage",
                        color = if (isDark) Color(0xFF0B0E14) else Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Watch History Horizontal Shelf
        item(key = "you_history") {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = textPrimary, modifier = Modifier.size(22.dp))
                        Text("History", color = textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    if (store.watchHistory.isNotEmpty()) {
                        Text(
                            text = "Clear",
                            color = if (isDark) Color(0xFF3EA6FF) else Color(0xFF065FD4),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable { store.clearHistory() }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
                if (store.watchHistory.isEmpty()) {
                    Text(
                        text = "Videos you watch will appear here.",
                        color = textMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(store.watchHistory.take(15), key = { "hist_v_${it.source}_${it.videoId}" }) { item ->
                            YouMiniShelfCard(item = item, textPrimary = textPrimary, textMuted = textMuted) {
                                onPlayVideo(item)
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = textMuted.copy(alpha = 0.14f), modifier = Modifier.padding(vertical = 6.dp))
        }

        // Library Rows: Watch Later, Liked Videos, Downloads
        item(key = "you_library_rows") {
            Column(modifier = Modifier.fillMaxWidth()) {
                YouLibraryRow(
                    icon = Icons.Filled.Bookmark,
                    title = "Watch later",
                    subtitle = "${store.watchLaterVideos.size} videos",
                    textPrimary = textPrimary,
                    textMuted = textMuted,
                    onClick = { expandedSection = if (expandedSection == "later") null else "later" }
                )
                YouLibraryRow(
                    icon = Icons.Filled.ThumbUp,
                    title = "Liked videos",
                    subtitle = "${likedVideos.size} videos",
                    textPrimary = textPrimary,
                    textMuted = textMuted,
                    onClick = { expandedSection = if (expandedSection == "liked") null else "liked" }
                )
                YouLibraryRow(
                    icon = Icons.Filled.DownloadDone,
                    title = "Downloads",
                    subtitle = "${downloadedVideos.size} saved offline (folder / app)",
                    textPrimary = textPrimary,
                    textMuted = textMuted,
                    onClick = { expandedSection = if (expandedSection == "downloads") null else "downloads" }
                )
            }
        }

        val expandedList = when (expandedSection) {
            "later" -> store.watchLaterVideos
            "liked" -> likedVideos
            "downloads" -> downloadedVideos
            else -> emptyList()
        }
        val expandedTitle = when (expandedSection) {
            "later" -> "Watch later"
            "liked" -> "Liked videos"
            "downloads" -> "Downloads"
            else -> null
        }

        if (expandedTitle != null) {
            item(key = "expanded_hdr") {
                HorizontalDivider(color = textMuted.copy(alpha = 0.16f), modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    text = expandedTitle,
                    color = textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
            if (expandedList.isEmpty()) {
                item(key = "expanded_empty") {
                    Text(
                        text = "No videos in $expandedTitle yet.",
                        color = textMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    )
                }
            } else {
                items(expandedList, key = { "exp_${expandedSection}_${it.source}_${it.videoId}" }) { item ->
                    YouTubeVideoFeedCard(
                        item = item,
                        isDark = isDark,
                        isActive = false,
                        onClick = { onPlayVideo(item) },
                        onMoreClick = {},
                        onChannelClick = {}
                    )
                }
            }
        }
    }
}

@Composable
private fun YouMiniShelfCard(
    item: WorldVideoItem,
    textPrimary: Color,
    textMuted: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(156.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black)
        ) {
            AsyncImage(
                model = item.thumbnailUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (item.durationText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.Black.copy(alpha = 0.8f))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(item.durationText, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.title,
            color = textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 16.sp
        )
        Text(
            text = item.artistOrChannel,
            color = textMuted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun YouLibraryRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    textPrimary: Color,
    textMuted: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(icon, contentDescription = null, tint = textPrimary, modifier = Modifier.size(24.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = textMuted, fontSize = 12.sp)
        }
    }
}
