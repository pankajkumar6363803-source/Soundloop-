package com.example.ui.components.youtube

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.remote.WorldVideoItem
import com.example.data.remote.WorldVideosApi
import com.example.ui.theme.EmeraldPulse
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Universal video fixer sheet:
 * Allows user to search and select the exact correct official video if any song or video
 * plays the wrong video, live version, cover, or remix.
 * Tapping any video immediately plays it and stores the preference.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SelectCorrectVideoSheet(
    title: String,
    artist: String,
    currentVideoId: String? = null,
    isDark: Boolean,
    onSelectVideo: (WorldVideoItem) -> Unit,
    onResetToAuto: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val bg = if (isDark) Color(0xFF10131B) else Color(0xFFF8FAFC)
    val cardBg = if (isDark) Color(0xFF181D28) else Color(0xFFFFFFFF)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) YouTubeMutedDark else Color(0xFF64748B)
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    val initialQuery = remember(title, artist) {
        val cleanArtist = artist.split(",", "&", "feat.", "|").firstOrNull().orEmpty().trim()
        if (cleanArtist.isNotBlank() && !title.contains(cleanArtist, ignoreCase = true)) {
            "$title $cleanArtist".trim()
        } else {
            title.trim()
        }
    }

    var searchQuery by remember { mutableStateOf(initialQuery) }
    var results by remember { mutableStateOf<List<WorldVideoItem>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var searchJob by remember { mutableStateOf<Job?>(null) }

    fun performSearch(queryText: String) {
        val clean = queryText.trim()
        if (clean.isBlank()) return
        searchJob?.cancel()
        searchJob = scope.launch {
            isSearching = true
            val items = WorldVideosApi.searchVideosForSelection(clean)
            results = items
            isSearching = false
        }
    }

    // Initial search on launch
    LaunchedEffect(initialQuery) {
        performSearch(initialQuery)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = bg,
        contentColor = textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("select_correct_video_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.FindReplace,
                        contentDescription = null,
                        tint = EmeraldPulse,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Sahi Video Chune",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = textPrimary
                        )
                        Text(
                            text = "Search & tap the exact official video you want",
                            style = MaterialTheme.typography.labelSmall,
                            color = textMuted
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("close_correct_video_sheet_btn")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = textMuted)
                }
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { newQ ->
                    searchQuery = newQ
                    searchJob?.cancel()
                    searchJob = scope.launch {
                        delay(350L)
                        performSearch(newQ)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("correct_video_search_input"),
                placeholder = {
                    Text("Type exact song or video name...", color = textMuted, fontSize = 14.sp)
                },
                singleLine = true,
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(20.dp))
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                searchQuery = ""
                                results = emptyList()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear", tint = textMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    focusManager.clearFocus()
                    performSearch(searchQuery)
                }),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPulse,
                    unfocusedBorderColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.15f),
                    focusedContainerColor = cardBg,
                    unfocusedContainerColor = cardBg,
                    focusedTextColor = textPrimary,
                    unfocusedTextColor = textPrimary
                )
            )

            // Fast Filter Chips
            val quickChips = remember {
                listOf("Official Video", "Original Song", "T-Series", "Zee Music", "Sony Music", "Full HD 1080p")
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(quickChips) { chip ->
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF1E2433) else Color(0xFFE2E8F0))
                            .clickable {
                                val newQ = "${title.trim()} $chip"
                                searchQuery = newQ
                                performSearch(newQ)
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(chip, color = textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            HorizontalDivider(color = textMuted.copy(alpha = 0.15f))

            // Results List
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
            ) {
                when {
                    isSearching && results.isEmpty() -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = EmeraldPulse, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Searching YouTube worldwide...", color = textMuted, fontSize = 13.sp)
                        }
                    }
                    results.isEmpty() -> {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("No matching videos found", color = textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Try searching with the singer or channel name above", color = textMuted, fontSize = 13.sp)
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("correct_video_results_list"),
                            contentPadding = PaddingValues(bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(results, key = { "${it.source}_${it.videoId}" }) { item ->
                                val isCurrent = item.videoId == currentVideoId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(cardBg)
                                        .border(
                                            width = if (isCurrent) 1.5.dp else 0.8.dp,
                                            color = if (isCurrent) EmeraldPulse else if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { onSelectVideo(item) }
                                        .padding(8.dp)
                                        .testTag("correct_video_item_${item.videoId}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Thumbnail
                                    Box(
                                        modifier = Modifier
                                            .width(110.dp)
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
                                                    .padding(3.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color.Black.copy(alpha = 0.80f))
                                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                            ) {
                                                Text(item.durationText, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }

                                    // Details
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = item.title,
                                            color = textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = item.artistOrChannel,
                                                color = textMuted,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (item.isVerifiedChannel) {
                                                Icon(Icons.Filled.CheckCircle, contentDescription = "Verified", tint = EmeraldPulse, modifier = Modifier.size(12.dp))
                                            }
                                        }
                                        if (item.viewsText.isNotBlank()) {
                                            Text(
                                                text = "${item.viewsText} • ${item.resolutionLabel}",
                                                color = textMuted.copy(alpha = 0.8f),
                                                fontSize = 10.sp
                                            )
                                        }
                                    }

                                    // Action
                                    if (isCurrent) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(EmeraldPulse.copy(alpha = 0.18f))
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text("Playing", color = EmeraldPulse, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(CircleShape)
                                                .background(EmeraldPulse)
                                                .clickable { onSelectVideo(item) }
                                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                                .testTag("select_video_btn_${item.videoId}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                                Text("Select", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Reset to Auto option
            if (onResetToAuto != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(onClick = onResetToAuto) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = textMuted, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset to Automatic Video", color = textMuted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
