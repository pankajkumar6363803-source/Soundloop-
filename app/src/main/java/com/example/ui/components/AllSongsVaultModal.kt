package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.data.model.MusicApiProvider
import com.example.data.model.SOUNDLOOP_LANGUAGES
import com.example.data.model.Track
import com.example.data.model.matchesSmartTrackQuery
import com.example.data.model.resolveTrackLanguage
import com.example.ui.SoundLoopUiState
import com.example.ui.theme.AmberPro
import com.example.ui.theme.CyanWave
import com.example.ui.theme.EmeraldPulse

private enum class VaultSortMode(val label: String) {
    NEWEST("Newest"),
    TITLE("Title A-Z"),
    ARTIST("Artist"),
    LANGUAGE("Language")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AllSongsVaultBottomSheet(
    state: SoundLoopUiState,
    onDismiss: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onDownloadClick: (Track) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onLoadMegaBatch: () -> Unit,
    onLoadMoreLanguage: (String) -> Unit,
    onLoadMoreSearch: () -> Unit,
    onLoadHindiBatch: () -> Unit = {},
    onToggleHindiAutoSync: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glassEnabled = state.preferences.frostedGlassEnabled
    val focusManager = LocalFocusManager.current
    var searchFieldValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = state.searchQuery,
                selection = TextRange(state.searchQuery.length)
            )
        )
    }
    var isSearchFocused by remember { mutableStateOf(false) }
    var lastDispatchedQuery by remember { mutableStateOf(state.searchQuery) }

    LaunchedEffect(state.searchQuery, isSearchFocused) {
        if (!isSearchFocused && state.searchQuery != searchFieldValue.text) {
            searchFieldValue = TextFieldValue(
                text = state.searchQuery,
                selection = TextRange(state.searchQuery.length)
            )
            lastDispatchedQuery = state.searchQuery
        }
    }

    var sortMode by remember { mutableStateOf(VaultSortMode.NEWEST) }
    var selectedLanguage by remember { mutableStateOf("All") }
    val query = searchFieldValue.text

    val basePool = if (state.preferences.offlineMode) state.offlineTracks else state.allTracks

    val languageCounts = remember(basePool) {
        val map = mutableMapOf<String, Int>()
        basePool.forEach { track ->
            val lang = resolveTrackLanguage(track)
            map[lang] = (map[lang] ?: 0) + 1
        }
        map
    }

    val sortedAllTracks = remember(basePool, sortMode) {
        when (sortMode) {
            VaultSortMode.NEWEST -> basePool
            VaultSortMode.TITLE -> basePool.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            VaultSortMode.ARTIST -> basePool.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.artist })
            VaultSortMode.LANGUAGE -> basePool.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { resolveTrackLanguage(it) })
        }
    }

    val languageFiltered = remember(sortedAllTracks, selectedLanguage) {
        if (selectedLanguage == "All") sortedAllTracks
        else sortedAllTracks.filter { resolveTrackLanguage(it) == selectedLanguage }
    }

    val filteredLocal = remember(languageFiltered, query) {
        if (query.isBlank()) languageFiltered
        else languageFiltered.filter { matchesSmartTrackQuery(it, query) }
    }

    val displayTracks = remember(filteredLocal, state.onlineSearchResults, query) {
        if (query.isBlank()) {
            filteredLocal
        } else {
            (filteredLocal + state.onlineSearchResults).distinctBy { it.id }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (glassEnabled) {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        modifier = Modifier
            .fillMaxHeight(0.95f)
            .testTag("all_songs_vault_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    FrostedGlassSurface(
                        glassEnabled = glassEnabled,
                        shape = CircleShape,
                        accentColor = EmeraldPulse,
                        tintAlpha = 0.55f,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                                contentDescription = null,
                                tint = EmeraldPulse
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "All Songs (${basePool.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${SOUNDLOOP_LANGUAGES.size - 1} Languages • ${MusicApiProvider.entries.size} Music Sources",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPulse
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("all_songs_close_btn")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close All Songs List")
                }
            }

            // Smart Song & Middle Lyric Search Bar
            OutlinedTextField(
                value = searchFieldValue,
                onValueChange = { nextVal ->
                    searchFieldValue = nextVal
                    if (nextVal.text != lastDispatchedQuery) {
                        lastDispatchedQuery = nextVal.text
                        onSearchQueryChange(nextVal.text)
                    }
                },
                placeholder = { Text("Search song, singer, language, or middle lyric line...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = EmeraldPulse) },
                trailingIcon = {
                    if (state.isSearchingOnline) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = CyanWave
                        )
                    } else if (query.isNotEmpty()) {
                        IconButton(onClick = {
                            searchFieldValue = TextFieldValue("")
                            lastDispatchedQuery = ""
                            onSearchQueryChange("")
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear vault search")
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Search,
                    autoCorrectEnabled = false
                ),
                keyboardActions = KeyboardActions(
                    onSearch = { focusManager.clearFocus() }
                ),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPulse,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .onFocusChanged { isSearchFocused = it.isFocused }
                    .testTag("all_songs_search_input")
            )

            // Action Buttons (Play All, Shuffle, Sync Language/All)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        displayTracks.firstOrNull()?.let { onPlayTrack(it, displayTracks) }
                    },
                    enabled = displayTracks.isNotEmpty(),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("vault_play_all_btn")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color(0xFF002116), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Play (${displayTracks.size})", color = Color(0xFF002116), fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        if (displayTracks.isNotEmpty()) {
                            val shuffled = displayTracks.shuffled()
                            onPlayTrack(shuffled.first(), shuffled)
                        }
                    },
                    enabled = displayTracks.isNotEmpty(),
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("vault_shuffle_all_btn")
                ) {
                    Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Shuffle")
                }

                if (!state.preferences.offlineMode) {
                    Button(
                        onClick = {
                            if (selectedLanguage == "All") onLoadMegaBatch()
                            else onLoadMoreLanguage(selectedLanguage)
                        },
                        enabled = !state.isLoadingMoreCatalog,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = CyanWave),
                        modifier = Modifier
                            .weight(1.1f)
                            .testTag("vault_mega_batch_btn")
                    ) {
                        if (state.isLoadingMoreCatalog) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color(0xFF00212B))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Syncing", color = Color(0xFF00212B), fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Filled.CloudDownload, contentDescription = null, tint = Color(0xFF00212B), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (selectedLanguage == "All") "+All India" else "+$selectedLanguage",
                                color = Color(0xFF00212B),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Language Category Filter Chips with Exact Counts
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("language_category_row")
            ) {
                items(SOUNDLOOP_LANGUAGES) { lang ->
                    val count = if (lang == "All") basePool.size else (languageCounts[lang] ?: 0)
                    val isSelected = selectedLanguage == lang
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedLanguage = lang },
                        label = {
                            Text(
                                text = "$lang ($count)",
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        leadingIcon = if (lang == "All") {
                            { Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(15.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPulse,
                            selectedLabelColor = Color(0xFF002116),
                            selectedLeadingIconColor = Color(0xFF002116)
                        ),
                        modifier = Modifier.testTag("lang_chip_${lang.lowercase().replace(" ", "_")}")
                    )
                }
            }

            // Sort Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(VaultSortMode.entries) { mode ->
                    FilterChip(
                        selected = sortMode == mode,
                        onClick = { sortMode = mode },
                        label = { Text(mode.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanWave,
                            selectedLabelColor = Color(0xFF00212B)
                        ),
                        modifier = Modifier.testTag("vault_sort_${mode.name.lowercase()}")
                    )
                }
            }

            if (!state.preferences.offlineMode && (selectedLanguage == "All" || selectedLanguage == "Hindi")) {
                val hindiCount = languageCounts["Hindi"] ?: 0
                FrostedGlassSurface(
                    glassEnabled = glassEnabled,
                    shape = RoundedCornerShape(16.dp),
                    accentColor = if (state.isAutoSyncingHindi) EmeraldPulse else AmberPro,
                    tintAlpha = 0.45f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("vault_hindi_sync_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hindi Songs ($hindiCount)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = if (state.isAutoSyncingHindi) {
                                    "Syncing Hindi songs... +${state.autoSyncHindiAddedCount} added"
                                } else {
                                    "${MusicApiProvider.entries.size} music sources • Hindi & Bollywood songs"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.isAutoSyncingHindi) EmeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = onLoadHindiBatch,
                                enabled = !state.isLoadingMoreCatalog,
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("vault_hindi_batch_btn")
                            ) {
                                Text("+Hindi HD", color = CyanWave, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onToggleHindiAutoSync,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.isAutoSyncingHindi) AmberPro else EmeraldPulse
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("vault_hindi_autosync_btn")
                            ) {
                                if (state.isAutoSyncingHindi) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = Color(0xFF1E1200)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Icon(Icons.Filled.Pause, contentDescription = null, tint = Color(0xFF1E1200), modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Stop", color = Color(0xFF1E1200), fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(Icons.Filled.Sync, contentDescription = null, tint = Color(0xFF002116), modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Auto-Sync", color = Color(0xFF002116), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Unified Language Songs List
            LazyColumn(
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Visual Language Category Counter Card when viewing "All" & no search query
                if (selectedLanguage == "All" && query.isBlank()) {
                    item(key = "vault_lang_breakdown") {
                        FrostedGlassSurface(
                            glassEnabled = glassEnabled,
                            shape = RoundedCornerShape(18.dp),
                            accentColor = EmeraldPulse,
                            tintAlpha = 0.44f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("language_breakdown_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Language, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Songs by Language Category",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                    Text(
                                        text = "Total: ${basePool.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldPulse,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SOUNDLOOP_LANGUAGES.drop(1).forEach { lang ->
                                        val count = languageCounts[lang] ?: 0
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (count > 0) EmeraldPulse.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { selectedLanguage = lang }
                                                .testTag("lang_summary_${lang.lowercase().replace(" ", "_")}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = lang,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onBackground
                                                )
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (count > 0) EmeraldPulse else AmberPro.copy(alpha = 0.25f)
                                                ) {
                                                    Text(
                                                        text = count.toString(),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (count > 0) Color(0xFF002116) else AmberPro,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (query.isNotBlank() && state.onlineSearchResults.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Public, contentDescription = null, tint = CyanWave, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Showing ${filteredLocal.size} $selectedLanguage Vault + ${state.onlineSearchResults.size} Cloud / Lyric Matches",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanWave
                            )
                        }
                    }
                }

                if (displayTracks.isEmpty()) {
                    item(key = "vault_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = when {
                                            state.isSearchingOnline -> "Searching ${basePool.size} saved + ${MusicApiProvider.entries.size} live APIs & lyrics..."
                                            query.isNotBlank() -> "No songs matched \"$query\""
                                            else -> "No $selectedLanguage songs synced yet"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = if (query.isBlank() && selectedLanguage != "All" && !state.preferences.offlineMode) {
                                            "Tap below to load real $selectedLanguage HD full-length songs from Indian & Global APIs."
                                        } else {
                                            "Try any song name, singer, language, or a line from the middle of a song."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (query.isBlank() && selectedLanguage != "All" && !state.preferences.offlineMode) {
                                        Button(
                                            onClick = { onLoadMoreLanguage(selectedLanguage) },
                                            enabled = !state.isLoadingMoreCatalog,
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse)
                                        ) {
                                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color(0xFF002116), modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Load $selectedLanguage Songs", color = Color(0xFF002116), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = displayTracks,
                        key = { "vault_${selectedLanguage}_${it.id}" },
                        contentType = { "track_row" }
                    ) { track ->
                        TrackRowItem(
                            track = track,
                            isCurrent = state.playback.currentTrack?.id == track.id,
                            isPlaying = state.playback.isPlaying,
                            downloadProgress = state.downloadProgress[track.id],
                            onPlayClick = { onPlayTrack(track, displayTracks) },
                            onFavoriteClick = { onToggleFavorite(track) },
                            onDownloadClick = { onDownloadClick(track) },
                            onMoreClick = { onTrackMoreClick(track) },
                            glassEnabled = glassEnabled
                        )
                    }

                    if (query.isNotBlank() && state.onlineSearchResults.isNotEmpty() && !state.preferences.offlineMode) {
                        item(key = "vault_load_more_search") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                OutlinedButton(
                                    onClick = onLoadMoreSearch,
                                    enabled = !state.isLoadingMoreSearch,
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("vault_load_more_search_btn")
                                ) {
                                    Text(if (state.isLoadingMoreSearch) "Loading..." else "Load More Cloud Matches (+40)")
                                }
                            }
                        }
                    } else if (query.isBlank() && !state.preferences.offlineMode) {
                        item(key = "vault_load_more_catalog") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Button(
                                    onClick = {
                                        if (selectedLanguage == "All") onLoadMegaBatch()
                                        else onLoadMoreLanguage(selectedLanguage)
                                    },
                                    enabled = !state.isLoadingMoreCatalog,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("vault_bottom_load_mega_btn")
                                ) {
                                    Text(
                                        text = when {
                                            state.isLoadingMoreCatalog -> "Syncing $selectedLanguage & India Real Songs..."
                                            selectedLanguage == "All" -> "+ Sync More All-India (16 Languages) & World Songs"
                                            else -> "+ Load More $selectedLanguage Real HD Songs"
                                        },
                                        color = Color(0xFF002116),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
