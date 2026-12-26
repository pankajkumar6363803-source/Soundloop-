package com.example.ui.components.youtube

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.NotInterested
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import android.widget.Toast
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.remote.WorldVideoItem

@Composable
internal fun YouTubeShortsPager(
    shorts: List<WorldVideoItem>,
    initialIndex: Int,
    activeVideoKey: String?,
    isPlaying: Boolean,
    isBuffering: Boolean = false,
    hasRenderedFirstFrame: Boolean = false,
    playbackFailed: Boolean = false,
    store: YouTubeUserStore,
    playerContent: @Composable () -> Unit,
    onPageVideoActive: (WorldVideoItem) -> Unit,
    onTogglePlay: () -> Unit,
    onRetry: () -> Unit = {},
    onShare: (WorldVideoItem) -> Unit,
    onOpenComments: (WorldVideoItem) -> Unit,
    onOpenFullWatch: (WorldVideoItem) -> Unit
) {
    if (shorts.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Text("Loading Shorts...", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
        }
        return
    }

    val safeStart = initialIndex.coerceIn(0, shorts.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeStart, pageCount = { shorts.size })

    LaunchedEffect(pagerState, shorts) {
        androidx.compose.runtime.snapshotFlow { pagerState.settledPage }
            .collect { settled ->
                shorts.getOrNull(settled)?.let { onPageVideoActive(it) }
            }
    }

    VerticalPager(
        state = pagerState,
        beyondViewportPageCount = 0,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("yt_shorts_pager")
    ) { page ->
        val item = shorts[page]
        val itemKey = "${item.source}:${item.videoId}"
        val isCurrentPage = page == pagerState.currentPage && page == pagerState.settledPage
        val isCurrent = isCurrentPage && activeVideoKey == itemKey
        val shouldShowVideo = isCurrent && (hasRenderedFirstFrame || isPlaying)
        val liked = store.isLiked(item)
        val disliked = store.isDisliked(item)
        val commentsCount = store.getComments(item).size

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable {
                    if (playbackFailed && isCurrent) onRetry() else onTogglePlay()
                }
        ) {
            // Render live player strictly ONLY inside the exact settled active Short page
            if (isCurrent) {
                Box(modifier = Modifier.fillMaxSize()) {
                    playerContent()
                }
            }
            // Keep thumbnail solidly covering the page until the EXACT matching Short starts rendering
            if (!shouldShowVideo) {
                AsyncImage(
                    model = item.thumbnailUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            // Gradient scrims for crisp readability
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.40f),
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
            )

            // Top "Shorts" header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .align(Alignment.TopStart),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Shorts", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable { onOpenFullWatch(item) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Watch full", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (isCurrent && isBuffering && !shouldShowVideo) {
                androidx.compose.material3.CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 3.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(44.dp)
                )
            } else if (isCurrent && playbackFailed) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .clickable(onClick = onRetry)
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Tap to retry HD",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else if (!isPlaying && isCurrent) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.48f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(38.dp))
                }
            }

            // Right-side action rail
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ShortRailButton(
                    icon = if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                    label = if (liked) "Liked" else "Like",
                    tint = if (liked) YouTubeRed else Color.White,
                    onClick = { store.toggleLike(item) }
                )
                ShortRailButton(
                    icon = if (disliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                    label = "Dislike",
                    tint = Color.White,
                    onClick = { store.toggleDislike(item) }
                )
                ShortRailButton(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    label = if (commentsCount > 0) "$commentsCount" else "Comment",
                    tint = Color.White,
                    onClick = { onOpenComments(item) }
                )
                ShortRailButton(
                    icon = Icons.Filled.Share,
                    label = "Share",
                    tint = Color.White,
                    onClick = { onShare(item) }
                )
                ShortRailButton(
                    icon = if (isPlaying && isCurrent) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    label = if (isPlaying && isCurrent) "Pause" else "Play",
                    tint = Color.White,
                    onClick = onTogglePlay
                )
            }

            // Bottom-left channel avatar + @handle + Subscribe + 2-line caption
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 14.dp, end = 86.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    YouTubeChannelAvatar(channelName = item.artistOrChannel, size = 34.dp)
                    Text(
                        text = item.artistOrChannel,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.isVerifiedChannel) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Verified channel",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Text(
                    text = item.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ShortRailButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(28.dp))
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun YouTubeCommentsSheet(
    video: WorldVideoItem,
    comments: List<YouTubeComment>,
    isDark: Boolean,
    onAddComment: (String) -> Unit,
    onLikeComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val bg = if (isDark) Color(0xFF121621).copy(alpha = 0.94f) else Color(0xFFF6F8FC).copy(alpha = 0.96f)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) YouTubeMutedDark else Color(0xFF64748B)
    val inputBg = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)
    var draft by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = bg,
        contentColor = textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Comments", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                    Text("${comments.size}", fontSize = 14.sp, color = textMuted)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = textPrimary)
                }
            }
            HorizontalDivider(color = textMuted.copy(alpha = 0.2f))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (comments.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                            Text("No comments yet. Start the conversation!", color = textMuted, fontSize = 14.sp)
                        }
                    }
                }
                items(comments, key = { it.id }) { comment ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        YouTubeChannelAvatar(channelName = comment.author, size = 34.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "@${comment.author.lowercase().replace(" ", "")} • ${formatRelativeTimestamp(comment.timestampMs)}",
                                color = textMuted,
                                fontSize = 12.sp
                            )
                            Text(text = comment.text, color = textPrimary, fontSize = 14.sp, lineHeight = 19.sp)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clickable { onLikeComment(comment.id) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (comment.isLikedByMe) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                        contentDescription = "Like comment",
                                        tint = if (comment.isLikedByMe) YouTubeRed else textMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    if (comment.likes > 0) {
                                        Text("${comment.likes}", color = textMuted, fontSize = 12.sp)
                                    }
                                }
                                if (comment.isUserPost) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Delete comment",
                                        tint = textMuted,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { onDeleteComment(comment.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = textMuted.copy(alpha = 0.2f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                YouTubeChannelAvatar(channelName = "You", size = 32.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(inputBg)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (draft.isEmpty()) {
                        Text("Add a comment...", color = textMuted, fontSize = 14.sp)
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = textPrimary, fontSize = 14.sp),
                        cursorBrush = SolidColor(YouTubeRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("yt_comment_input")
                    )
                }
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onAddComment(draft)
                            draft = ""
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("yt_comment_send_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Post comment",
                        tint = if (draft.isNotBlank()) YouTubeRed else textMuted
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun YouTubeDescriptionSheet(
    video: WorldVideoItem,
    isDark: Boolean,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val bg = if (isDark) Color(0xFF121621).copy(alpha = 0.94f) else Color(0xFFF6F8FC).copy(alpha = 0.96f)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) YouTubeMutedDark else Color(0xFF64748B)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = bg) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Description", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = textPrimary)
            HorizontalDivider(color = textMuted.copy(alpha = 0.2f))
            Text(video.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(video.viewsText.ifBlank { "HD" }, color = textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Views", color = textMuted, fontSize = 12.sp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(video.resolutionLabel, color = textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Quality", color = textMuted, fontSize = 12.sp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (video.uploadAgeDays > 0L) formatUploadAge(video.uploadAgeDays) else "Live", color = textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Uploaded", color = textMuted, fontSize = 12.sp)
                }
            }
            HorizontalDivider(color = textMuted.copy(alpha = 0.2f))
            val clipboardManager = LocalClipboardManager.current
            val context = LocalContext.current
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    YouTubeChannelAvatar(channelName = video.artistOrChannel, size = 36.dp)
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = video.artistOrChannel,
                                color = textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (video.isVerifiedChannel) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Verified", tint = textMuted, modifier = Modifier.size(14.dp))
                            }
                        }
                        Text("Category: ${video.category} • Source: ${video.source}", color = textMuted, fontSize = 12.sp)
                    }
                }
                IconButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(video.artistOrChannel))
                        Toast.makeText(context, "Channel name copied", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("yt_copy_channel_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy channel name",
                        tint = textPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun YouTubeVideoOverflowSheet(
    video: WorldVideoItem,
    isWatchLater: Boolean,
    isDark: Boolean,
    onPlayNext: () -> Unit,
    onToggleWatchLater: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onNotInterested: () -> Unit,
    onOpenSelectCorrectVideo: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val bg = if (isDark) Color(0xFF121621).copy(alpha = 0.94f) else Color(0xFFF6F8FC).copy(alpha = 0.96f)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) YouTubeMutedDark else Color(0xFF64748B)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = bg) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        ) {
            Text(
                text = video.title,
                color = textMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
            )
            OverflowSheetItem(Icons.Filled.PlaylistPlay, "Play next", textPrimary) { onPlayNext(); onDismiss() }
            OverflowSheetItem(
                icon = if (isWatchLater) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                label = if (isWatchLater) "Remove from Watch later" else "Save to Watch later",
                textColor = textPrimary
            ) { onToggleWatchLater(); onDismiss() }
            OverflowSheetItem(Icons.Filled.Download, "Download video", textPrimary) { onDownload(); onDismiss() }
            OverflowSheetItem(Icons.Filled.Share, "Share", textPrimary) { onShare(); onDismiss() }
            if (onOpenSelectCorrectVideo != null) {
                OverflowSheetItem(Icons.Filled.FindReplace, "Wrong video? Change / Sahi Video", textPrimary) {
                    onOpenSelectCorrectVideo()
                    onDismiss()
                }
            }
            OverflowSheetItem(Icons.Filled.NotInterested, "Not interested", textPrimary) { onNotInterested(); onDismiss() }
        }
    }
}

@Composable
private fun OverflowSheetItem(
    icon: ImageVector,
    label: String,
    textColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Icon(icon, contentDescription = null, tint = textColor, modifier = Modifier.size(22.dp))
        Text(label, color = textColor, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun YouTubeNotificationsSheet(
    recentItems: List<WorldVideoItem>,
    isDark: Boolean,
    onSelectVideo: (WorldVideoItem) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val bg = if (isDark) Color(0xFF121621).copy(alpha = 0.94f) else Color(0xFFF6F8FC).copy(alpha = 0.96f)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) YouTubeMutedDark else Color(0xFF64748B)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = bg) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = "Notifications",
                color = textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
            )
            HorizontalDivider(color = textMuted.copy(alpha = 0.2f))
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                if (recentItems.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                            Text("All caught up!", color = textMuted, fontSize = 14.sp)
                        }
                    }
                }
                items(recentItems.take(12), key = { "notif_${it.source}_${it.videoId}" }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectVideo(item); onDismiss() }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        YouTubeChannelAvatar(channelName = item.artistOrChannel, size = 36.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${item.artistOrChannel}: ${item.title}",
                                color = textPrimary,
                                fontSize = 13.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (item.uploadAgeDays > 0L) formatUploadAge(item.uploadAgeDays) else "New today",
                                color = textMuted,
                                fontSize = 11.sp
                            )
                        }
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(78.dp)
                                .height(46.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black)
                        )
                    }
                }
            }
        }
    }
}
