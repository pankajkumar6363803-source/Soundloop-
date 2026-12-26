package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MusicApiProvider
import com.example.data.model.Playlist
import com.example.data.model.Track
import com.example.data.model.isRestrictedFromHomeTrack
import com.example.data.model.matchesSmartTrackQuery
import com.example.data.remote.CuratedSpotifyPlaylist
import com.example.data.remote.LiveRadioStation
import com.example.data.remote.SpotifyPlaylistApi
import com.example.ui.SoundLoopUiState
import com.example.ui.components.EchoBorderSubtle
import com.example.ui.components.EchoCardBg
import com.example.ui.components.EchoCompactTrackRow
import com.example.ui.components.EchoFeaturedSpotlightCarousel
import com.example.ui.components.EchoGlassTrackGroupCard
import com.example.ui.components.EchoKeepListeningCarousel
import com.example.ui.components.EchoMoodAndGenresGrid
import com.example.ui.components.EchoMoodFilterChipsRow
import com.example.ui.components.EchoMutedText
import com.example.ui.components.EchoPlaylistsSquareCarousel
import com.example.ui.components.EchoRadioCarousel
import com.example.ui.components.EchoSectionHeader
import com.example.ui.components.EchoSingersSquareCarousel
import com.example.ui.components.EchoSpeedDialGrid
import com.example.ui.components.EchoSquareTrackCarousel
import com.example.ui.components.EchoTopHeader
import com.example.ui.components.SpotifyPlaylistsSection
import com.example.ui.theme.AmberPro
import com.example.ui.theme.EmeraldPulse

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: SoundLoopUiState,
    onSelectGenre: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onShuffleAll: () -> Unit,
    onPlayPlaylist: (Playlist) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onDownloadClick: (Track) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenSettings: () -> Unit,
    onDisableOfflineMode: () -> Unit,
    onRefreshCharts: () -> Unit,
    onRefreshSelectedGenre: () -> Unit,
    onRetryLoadCatalog: () -> Unit,
    onPlayRadioStation: (LiveRadioStation) -> Unit,
    onSelectRadioTag: (String) -> Unit,
    onOpenExtensions: () -> Unit = {},
    onLoadMoreSongs: () -> Unit = {},
    onLoadMegaBatch: () -> Unit = {},
    onOpenAllSongsVault: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
    onLoadMoreSearchResults: () -> Unit = {},
    onOpenGroupListen: () -> Unit = {},
    onLoadHindiBatch: () -> Unit = {},
    onToggleHindiAutoSync: () -> Unit = {},
    onOpenAllSingers: () -> Unit = {},
    onSelectSinger: (String) -> Unit = {},
    onOpenLiveTv: () -> Unit = {},
    onRefreshPlatformTrending: () -> Unit = {},
    onOpenCuratedSpotifyPlaylist: (CuratedSpotifyPlaylist) -> Unit = {},
    onOpenImportSpotifyDialog: () -> Unit = {},
    activeGroupRoomCode: String? = null,
    activeGroupMemberCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val prefs = state.preferences
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val isDark = MaterialTheme.colorScheme.background.red < 0.25f

    var isSearchBarOpen by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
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

    val effectiveQuery = searchFieldValue.text

    val shouldAutoLoadMore = remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 10 && lastVisible >= total - 3
        }
    }
    LaunchedEffect(shouldAutoLoadMore.value, state.selectedGenre, state.isReady, effectiveQuery) {
        if (effectiveQuery.isBlank() &&
            state.isReady &&
            shouldAutoLoadMore.value &&
            !state.preferences.offlineMode &&
            !state.isLoadingMoreCatalog &&
            !state.isLoadingCharts &&
            state.visibleTracks.isNotEmpty()
        ) {
            onLoadMoreSongs()
        }
    }

    val inlineLocal = remember(
        state.allTracks,
        state.offlineTracks,
        state.preferences.offlineMode,
        effectiveQuery
    ) {
        if (effectiveQuery.isBlank()) {
            emptyList()
        } else {
            val pool = if (state.preferences.offlineMode) state.offlineTracks else state.allTracks
            pool.filter { matchesSmartTrackQuery(it, effectiveQuery) }
        }
    }
    val inlineCombined = remember(inlineLocal, state.onlineSearchResults, effectiveQuery) {
        if (effectiveQuery.isBlank()) emptyList()
        else (inlineLocal + state.onlineSearchResults).distinctBy { it.id }
    }

    val safeHomeTracks = remember(state.visibleTracks) {
        state.visibleTracks.filter { !isRestrictedFromHomeTrack(it) }
    }
    val safeHomeAllTracks = remember(state.allTracks) {
        state.allTracks.filter { !isRestrictedFromHomeTrack(it) }
    }
    val safeRecentTracks = remember(state.recentTracks) {
        state.recentTracks.filter { !isRestrictedFromHomeTrack(it) }
    }
    val safeChartTracks = remember(state.globalChartTracks) {
        state.globalChartTracks.filter { !isRestrictedFromHomeTrack(it) }
    }

    val trendingIndiaPool = remember(safeChartTracks, safeHomeTracks) {
        val prioritized = (safeChartTracks + safeHomeTracks).distinctBy { it.id }
        val bollywoodAndRomantic = prioritized.filter {
            it.genre.equals("Bollywood", ignoreCase = true) ||
                it.genre.equals("Romantic", ignoreCase = true)
        }
        (bollywoodAndRomantic + prioritized).distinctBy { it.id }
    }

    val featuredTracks = remember(trendingIndiaPool) {
        trendingIndiaPool.take(10)
    }
    val forgottenFavourites = remember(safeRecentTracks, trendingIndiaPool) {
        (safeRecentTracks.reversed() + trendingIndiaPool.drop(3))
            .distinctBy { it.id }
            .take(4)
    }
    val speedDialTracks = remember(safeRecentTracks, trendingIndiaPool) {
        (safeRecentTracks + trendingIndiaPool)
            .distinctBy { it.id }
            .take(9)
    }
    val keepListeningTracks = remember(trendingIndiaPool) {
        trendingIndiaPool
            .drop(2)
            .take(12)
    }
    val oldSchoolRomanticTracks = remember(safeHomeAllTracks, trendingIndiaPool) {
        safeHomeAllTracks.filter { track ->
            track.genre.contains("Romantic", ignoreCase = true) ||
                track.genre.contains("90s", ignoreCase = true) ||
                track.title.contains("Pyaar", ignoreCase = true) ||
                track.title.contains("Dil", ignoreCase = true) ||
                track.title.contains("Ishq", ignoreCase = true)
        }.ifEmpty { trendingIndiaPool.reversed() }
            .distinctBy { it.id }
            .take(10)
    }

    val similarAnchorTrack = remember(state.playback.currentTrack, safeRecentTracks, trendingIndiaPool) {
        state.playback.currentTrack?.takeIf { !isRestrictedFromHomeTrack(it) }
            ?: safeRecentTracks.firstOrNull()
            ?: trendingIndiaPool.firstOrNull()
    }
    val similarToTracks = remember(similarAnchorTrack, safeHomeAllTracks, safeChartTracks) {
        val anchor = similarAnchorTrack ?: return@remember emptyList()
        val pool = (safeHomeAllTracks + safeChartTracks).filter { it.id != anchor.id }.distinctBy { it.id }
        val sameGenreOrArtist = pool.filter {
            it.genre.equals(anchor.genre, ignoreCase = true) ||
                it.artist.contains(anchor.artist.substringBefore(",").trim(), ignoreCase = true)
        }
        (sameGenreOrArtist + pool).distinctBy { it.id }.take(10)
    }
    val livePerformanceTracks = remember(safeHomeAllTracks, trendingIndiaPool) {
        safeHomeAllTracks.filter { track ->
            track.genre.contains("Acoustic", ignoreCase = true) ||
                track.genre.contains("Lo-Fi", ignoreCase = true) ||
                track.title.contains("Unplugged", ignoreCase = true) ||
                track.title.contains("Live", ignoreCase = true) ||
                track.title.contains("Acoustic", ignoreCase = true)
        }.ifEmpty { trendingIndiaPool.drop(6) }
            .distinctBy { it.id }
            .take(4)
    }
    val nostalgicTracks = remember(safeHomeAllTracks, trendingIndiaPool) {
        safeHomeAllTracks.filter { track ->
            track.genre.contains("90s", ignoreCase = true) ||
                track.genre.contains("Retro", ignoreCase = true) ||
                track.artist.contains("Kumar Sanu", ignoreCase = true) ||
                track.artist.contains("Udit Narayan", ignoreCase = true) ||
                track.artist.contains("Atif Aslam", ignoreCase = true) ||
                track.artist.contains("Sonu Nigam", ignoreCase = true) ||
                track.artist.contains("KK", ignoreCase = true)
        }.ifEmpty { trendingIndiaPool.drop(4).reversed() }
            .distinctBy { it.id }
            .take(10)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isDark) Color.Black else MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_screen"),
            contentPadding = PaddingValues(bottom = 180.dp)
        ) {
            item(key = "home_header") {
                EchoTopHeader(
                    isDark = isDark,
                    isSearchOpen = isSearchBarOpen || effectiveQuery.isNotBlank(),
                    activeGroupRoomCode = activeGroupRoomCode,
                    onToggleSearch = {
                        if (isSearchBarOpen && effectiveQuery.isBlank()) {
                            isSearchBarOpen = false
                            focusManager.clearFocus()
                        } else {
                            isSearchBarOpen = true
                        }
                    },
                    onOpenHistory = { showHistorySheet = true },
                    onOpenGroupListen = onOpenGroupListen,
                    onOpenAllSongsVault = onOpenAllSongsVault,
                    onOpenExtensions = onOpenExtensions,
                    onOpenSettings = onOpenSettings,
                    onLongPressBrand = onOpenLiveTv
                )
            }

            if (activeGroupRoomCode != null) {
                item(key = "home_group_banner") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(EmeraldPulse.copy(alpha = 0.12f))
                            .border(1.dp, EmeraldPulse.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .clickable { onOpenGroupListen() }
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("home_active_group_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Groups, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Room $activeGroupRoomCode • $activeGroupMemberCount listening",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text("Manage", style = MaterialTheme.typography.labelMedium, color = EmeraldPulse)
                    }
                }
            }

            if (state.preferences.offlineMode) {
                item(key = "home_offline_banner") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AmberPro.copy(alpha = 0.12f))
                            .border(1.dp, AmberPro.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.CloudOff, contentDescription = null, tint = AmberPro, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Offline Mode • ${state.offlineTracks.size} songs ready",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDisableOfflineMode) {
                            Text("Go Online", color = AmberPro)
                        }
                    }
                }
            }

            item(key = "home_search_bar_container") {
                AnimatedVisibility(visible = isSearchBarOpen || effectiveQuery.isNotBlank()) {
                    val barShape = RoundedCornerShape(12.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(barShape)
                            .background(if (isDark) EchoCardBg else MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                1.dp,
                                if (isDark) EchoBorderSubtle else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                barShape
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (effectiveQuery.isEmpty()) {
                                Text(
                                    text = "Search songs, artists, albums...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchFieldValue,
                                onValueChange = { nextVal ->
                                    searchFieldValue = nextVal
                                    if (nextVal.text != lastDispatchedQuery) {
                                        lastDispatchedQuery = nextVal.text
                                        onSearchQueryChange(nextVal.text)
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
                                textStyle = TextStyle(
                                    color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(EmeraldPulse),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { isSearchFocused = it.isFocused }
                                    .testTag("home_inline_search_input")
                            )
                        }
                        if (state.isSearchingOnline) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = EmeraldPulse
                            )
                        } else {
                            IconButton(
                                onClick = {
                                    if (effectiveQuery.isNotEmpty()) {
                                        searchFieldValue = TextFieldValue("")
                                        lastDispatchedQuery = ""
                                        onSearchQueryChange("")
                                    } else {
                                        isSearchBarOpen = false
                                        focusManager.clearFocus()
                                    }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close search",
                                    tint = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "home_mood_chips") {
                EchoMoodFilterChipsRow(
                    selectedGenre = state.selectedGenre,
                    isDark = isDark,
                    onSelectGenre = onSelectGenre
                )
            }

            if (effectiveQuery.isNotBlank()) {
                item(key = "home_search_header") {
                    EchoSectionHeader(
                        title = "Results (${inlineCombined.size})",
                        overline = "${inlineLocal.size} saved • ${state.onlineSearchResults.size} online",
                        isDark = isDark,
                        actionPillText = "Clear",
                        onActionPillClick = {
                            searchFieldValue = TextFieldValue("")
                            lastDispatchedQuery = ""
                            onSearchQueryChange("")
                            isSearchBarOpen = false
                            focusManager.clearFocus()
                        }
                    )
                }
                if (inlineCombined.isEmpty()) {
                    item(key = "home_search_empty") {
                        Text(
                            text = if (state.isSearchingOnline) {
                                "Searching ${state.allTracks.size} saved + ${MusicApiProvider.entries.size} live sources..."
                            } else {
                                "No songs matched \"$effectiveQuery\""
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
                        )
                    }
                } else {
                    items(
                        items = inlineCombined,
                        key = { "home_sr_${it.id}" },
                        contentType = { "track_row" }
                    ) { track ->
                        EchoCompactTrackRow(
                            track = track,
                            isCurrent = state.playback.currentTrack?.id == track.id,
                            isPlaying = state.playback.isPlaying,
                            isDark = isDark,
                            onPlayClick = { onPlayTrack(track, inlineCombined) },
                            onMoreClick = { onTrackMoreClick(track) }
                        )
                    }
                    if (state.onlineSearchResults.isNotEmpty() && !state.preferences.offlineMode) {
                        item(key = "home_search_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                OutlinedButton(
                                    onClick = onLoadMoreSearchResults,
                                    enabled = !state.isLoadingMoreSearch,
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("home_inline_search_more_btn")
                                ) {
                                    Text(if (state.isLoadingMoreSearch) "Loading..." else "Load more results")
                                }
                            }
                        }
                    }
                }
            } else if (state.selectedGenre != "All") {
                item(key = "home_genre_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.selectedGenre,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${state.visibleTracks.size} songs",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (state.visibleTracks.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { onPlayTrack(state.visibleTracks.first(), state.visibleTracks) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text("Play all", color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground)
                                }
                            }
                            if (!state.preferences.offlineMode) {
                                IconButton(
                                    onClick = onRefreshSelectedGenre,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_refresh_genre_btn")
                                ) {
                                    if (state.isLoadingCharts) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = EmeraldPulse)
                                    } else {
                                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh ${state.selectedGenre}", tint = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground)
                                    }
                                }
                            }
                        }
                    }
                }
                if (state.visibleTracks.isEmpty()) {
                    item(key = "home_genre_empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (!state.preferences.offlineMode && state.isLoadingCharts) {
                                CircularProgressIndicator(color = EmeraldPulse, modifier = Modifier.size(26.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Loading ${state.selectedGenre}...", color = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Text("Tap refresh to load ${state.selectedGenre}", color = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(onClick = onRefreshSelectedGenre) {
                                    Text("Load ${state.selectedGenre}")
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = state.visibleTracks,
                        key = { "cat_${it.id}" },
                        contentType = { "track_row" }
                    ) { track ->
                        EchoCompactTrackRow(
                            track = track,
                            isCurrent = state.playback.currentTrack?.id == track.id,
                            isPlaying = state.playback.isPlaying,
                            isDark = isDark,
                            onPlayClick = { onPlayTrack(track, state.visibleTracks) },
                            onMoreClick = { onTrackMoreClick(track) }
                        )
                    }
                    if (!state.preferences.offlineMode) {
                        item(key = "home_genre_more") {
                            EchoLoadMoreButton(
                                isLoading = state.isLoadingMoreCatalog,
                                isDark = isDark,
                                onClick = onLoadMoreSongs,
                                testTag = "load_more_songs_btn"
                            )
                        }
                    }
                }
            } else {
                // 1. Featured Hero Carousel
                if (featuredTracks.isNotEmpty()) {
                    item(key = "echo_featured_carousel") {
                        Spacer(modifier = Modifier.height(6.dp))
                        EchoFeaturedSpotlightCarousel(
                            tracks = featuredTracks,
                            isDark = isDark,
                            onPlayTrack = { track -> onPlayTrack(track, featuredTracks) }
                        )
                    }
                }

                // 1b. Live Platform Trending Sections (YouTube, Spotify, Apple Music, Deezer, JioSaavn)
                if (!state.preferences.offlineMode) {
                    val pt = state.platformTrending
                    if (state.isLoadingPlatformTrending && !pt.hasAny) {
                        item(key = "platform_trending_loading") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = EmeraldPulse)
                                Text(
                                    text = "Syncing live trending charts from YouTube, Spotify, Apple Music, Deezer & JioSaavn...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (pt.youtubeTrending.isNotEmpty()) {
                        item(key = "trend_youtube") {
                            PlatformTrendingSectionHeader(
                                badge = "YT",
                                badgeColor = Color(0xFFFF3B30),
                                title = "YouTube Trending",
                                subtitle = "Live India & Global Music Chart",
                                isDark = isDark,
                                isLoading = state.isLoadingPlatformTrending,
                                onRefresh = onRefreshPlatformTrending,
                                testTag = "section_trending_youtube"
                            )
                            EchoSquareTrackCarousel(
                                tracks = pt.youtubeTrending,
                                isDark = isDark,
                                keyPrefix = "yt_trend",
                                onPlayTrack = { track -> onPlayTrack(track, pt.youtubeTrending) }
                            )
                        }
                    }

                    if (pt.spotifyTrending.isNotEmpty()) {
                        item(key = "trend_spotify") {
                            PlatformTrendingSectionHeader(
                                badge = "SP",
                                badgeColor = Color(0xFF1DB954),
                                title = "Spotify Trending",
                                subtitle = "Daily Top Viral Hits",
                                isDark = isDark,
                                isLoading = state.isLoadingPlatformTrending,
                                onRefresh = onRefreshPlatformTrending,
                                testTag = "section_trending_spotify"
                            )
                            EchoSquareTrackCarousel(
                                tracks = pt.spotifyTrending,
                                isDark = isDark,
                                keyPrefix = "sp_trend",
                                onPlayTrack = { track -> onPlayTrack(track, pt.spotifyTrending) }
                            )
                        }
                    }

                    if (pt.appleMusicTrending.isNotEmpty()) {
                        item(key = "trend_apple") {
                            PlatformTrendingSectionHeader(
                                badge = "AM",
                                badgeColor = Color(0xFFFA243C),
                                title = "Apple Music Trending",
                                subtitle = "Most Played Official Chart",
                                isDark = isDark,
                                isLoading = state.isLoadingPlatformTrending,
                                onRefresh = onRefreshPlatformTrending,
                                testTag = "section_trending_apple"
                            )
                            EchoSquareTrackCarousel(
                                tracks = pt.appleMusicTrending,
                                isDark = isDark,
                                keyPrefix = "am_trend",
                                onPlayTrack = { track -> onPlayTrack(track, pt.appleMusicTrending) }
                            )
                        }
                    }

                    if (pt.deezerTrending.isNotEmpty()) {
                        item(key = "trend_deezer") {
                            PlatformTrendingSectionHeader(
                                badge = "DZ",
                                badgeColor = Color(0xFFA238FF),
                                title = "Deezer Global Trending",
                                subtitle = "Worldwide Top Tracks Right Now",
                                isDark = isDark,
                                isLoading = state.isLoadingPlatformTrending,
                                onRefresh = onRefreshPlatformTrending,
                                testTag = "section_trending_deezer"
                            )
                            EchoSquareTrackCarousel(
                                tracks = pt.deezerTrending,
                                isDark = isDark,
                                keyPrefix = "dz_trend",
                                onPlayTrack = { track -> onPlayTrack(track, pt.deezerTrending) }
                            )
                        }
                    }

                    if (pt.jioSaavnTrending.isNotEmpty()) {
                        item(key = "trend_jiosaavn") {
                            PlatformTrendingSectionHeader(
                                badge = "JS",
                                badgeColor = Color(0xFF2BC5B4),
                                title = "JioSaavn India Trending",
                                subtitle = "Top Hindi & Bollywood Hits",
                                isDark = isDark,
                                isLoading = state.isLoadingPlatformTrending,
                                onRefresh = onRefreshPlatformTrending,
                                testTag = "section_trending_jiosaavn"
                            )
                            EchoSquareTrackCarousel(
                                tracks = pt.jioSaavnTrending,
                                isDark = isDark,
                                keyPrefix = "js_trend",
                                onPlayTrack = { track -> onPlayTrack(track, pt.jioSaavnTrending) }
                            )
                        }
                    }
                }

                // 2. Forgotten favourites + frosted glass track group card
                if (forgottenFavourites.isNotEmpty()) {
                    item(key = "echo_forgotten_group") {
                        EchoSectionHeader(
                            title = "Forgotten favourites",
                            isDark = isDark,
                            actionPillText = "Play all",
                            onActionPillClick = {
                                onPlayTrack(forgottenFavourites.first(), forgottenFavourites)
                            }
                        )
                        EchoGlassTrackGroupCard(
                            tracks = forgottenFavourites,
                            currentTrackId = state.playback.currentTrack?.id,
                            isPlaying = state.playback.isPlaying,
                            isDark = isDark,
                            onPlayTrack = { track -> onPlayTrack(track, forgottenFavourites) },
                            onMoreClick = onTrackMoreClick
                        )
                    }
                }

                // 3. Speed dial (3x3 square glass tiles + Quick mix)
                if (speedDialTracks.isNotEmpty()) {
                    item(key = "echo_speed_dial") {
                        EchoSectionHeader(title = "Speed dial", isDark = isDark)
                        EchoSpeedDialGrid(
                            tracks = speedDialTracks,
                            currentTrackId = state.playback.currentTrack?.id,
                            onPlayTrack = { track -> onPlayTrack(track, speedDialTracks) },
                            onQuickMix = onShuffleAll
                        )
                    }
                }

                // 4. Keep listening (horizontal multi-row tracks with glass play badge)
                if (keepListeningTracks.isNotEmpty()) {
                    item(key = "echo_keep_listening") {
                        EchoSectionHeader(
                            title = "Keep listening",
                            isDark = isDark,
                            onArrowClick = onOpenAllSongsVault
                        )
                        EchoKeepListeningCarousel(
                            tracks = keepListeningTracks,
                            currentTrackId = state.playback.currentTrack?.id,
                            isPlaying = state.playback.isPlaying,
                            isDark = isDark,
                            onPlayTrack = { track -> onPlayTrack(track, keepListeningTracks) }
                        )
                    }
                }

                // 4b. Similar to <Artist> Shelf (Echo Music signature carousel with circular badge)
                if (similarAnchorTrack != null && similarToTracks.isNotEmpty()) {
                    val anchorArtistName = similarAnchorTrack.artist.substringBefore(",").trim().ifBlank { similarAnchorTrack.title }
                    item(key = "echo_similar_to_track") {
                        EchoSectionHeader(
                            title = anchorArtistName,
                            overline = "Similar to",
                            leadingAvatarUrl = similarAnchorTrack.artworkUrl,
                            leadingAvatarName = anchorArtistName,
                            leadingAccentHex = similarAnchorTrack.accentColorHex,
                            isDark = isDark,
                            onArrowClick = { onPlayTrack(similarToTracks.first(), similarToTracks) }
                        )
                        EchoSquareTrackCarousel(
                            tracks = similarToTracks,
                            isDark = isDark,
                            keyPrefix = "sim",
                            onPlayTrack = { track -> onPlayTrack(track, similarToTracks) }
                        )
                    }
                }

                // 4c. Live performances frosted glass track card (Echo Music signature)
                if (livePerformanceTracks.isNotEmpty()) {
                    item(key = "echo_live_performances") {
                        EchoSectionHeader(
                            title = "Live performances",
                            isDark = isDark,
                            actionPillText = "Play all",
                            onActionPillClick = {
                                onPlayTrack(livePerformanceTracks.first(), livePerformanceTracks)
                            }
                        )
                        EchoGlassTrackGroupCard(
                            tracks = livePerformanceTracks,
                            currentTrackId = state.playback.currentTrack?.id,
                            isPlaying = state.playback.isPlaying,
                            isDark = isDark,
                            onPlayTrack = { track -> onPlayTrack(track, livePerformanceTracks) },
                            onMoreClick = onTrackMoreClick
                        )
                    }
                }

                // 5. Artists for you
                if (prefs.showHomeSingersRow && state.singerProfiles.isNotEmpty()) {
                    item(key = "echo_artists") {
                        EchoSectionHeader(
                            title = "Popular artists",
                            isDark = isDark,
                            onArrowClick = onOpenAllSingers
                        )
                        EchoSingersSquareCarousel(
                            singers = state.singerProfiles,
                            isDark = isDark,
                            onSelectSinger = onSelectSinger
                        )
                    }
                }

                // 6. Editorial Romance & Nostalgia Throwback Shelves
                if (nostalgicTracks.isNotEmpty()) {
                    item(key = "echo_nostalgic_throwback") {
                        EchoSectionHeader(
                            title = "Brb, Being Nostalgic!",
                            overline = "Throwback to the OG eras of music",
                            isDark = isDark,
                            onArrowClick = { onSelectGenre("90s Retro") }
                        )
                        EchoSquareTrackCarousel(
                            tracks = nostalgicTracks,
                            isDark = isDark,
                            keyPrefix = "nostalgic",
                            onPlayTrack = { track -> onPlayTrack(track, nostalgicTracks) }
                        )
                    }
                }

                if (oldSchoolRomanticTracks.isNotEmpty()) {
                    item(key = "echo_old_school_romance") {
                        EchoSectionHeader(
                            title = "Old School Romance",
                            overline = "Celebrate love the old fashioned way",
                            isDark = isDark,
                            onArrowClick = { onSelectGenre("Romantic") }
                        )
                        EchoSquareTrackCarousel(
                            tracks = oldSchoolRomanticTracks,
                            isDark = isDark,
                            keyPrefix = "romance",
                            onPlayTrack = { track -> onPlayTrack(track, oldSchoolRomanticTracks) }
                        )
                    }
                }

                // 6.5. Spotify Playlists Hub & Link Importer
                if (!state.preferences.offlineMode) {
                    item(key = "echo_spotify_playlists") {
                        SpotifyPlaylistsSection(
                            curatedPlaylists = SpotifyPlaylistApi.CURATED_SPOTIFY_PLAYLISTS,
                            loadingPlaylistId = state.loadingSpotifyPlaylistId,
                            onOpenCuratedPlaylist = onOpenCuratedSpotifyPlaylist,
                            onOpenImportDialog = onOpenImportSpotifyDialog
                        )
                    }
                }

                // 7. Featured playlists for you
                if (prefs.showHomePlaylists && state.playlists.isNotEmpty()) {
                    item(key = "echo_playlists") {
                        EchoSectionHeader(
                            title = "Featured playlists for you",
                            isDark = isDark,
                            onArrowClick = onOpenAllSongsVault
                        )
                        EchoPlaylistsSquareCarousel(
                            playlists = state.playlists,
                            isDark = isDark,
                            onPlayPlaylist = onPlayPlaylist
                        )
                    }
                }

                // 8. Moods & moments (2-column frosted glass cards)
                item(key = "echo_mood_and_genres") {
                    EchoSectionHeader(
                        title = "Moods & moments",
                        isDark = isDark,
                        onArrowClick = onOpenAllSongsVault
                    )
                    EchoMoodAndGenresGrid(
                        isDark = isDark,
                        onSelectGenre = onSelectGenre
                    )
                }

                // 9. India's biggest hits / Live Charts
                if (!state.preferences.offlineMode && prefs.showHomeCharts && (safeChartTracks.isNotEmpty() || state.isLoadingCharts)) {
                    item(key = "echo_indias_hits") {
                        EchoSectionHeader(
                            title = "Trending Across India",
                            overline = "Bollywood, Romantic & Pan-India Top Hits",
                            isDark = isDark,
                            onArrowClick = onRefreshCharts,
                            isLoading = state.isLoadingCharts
                        )
                        if (safeChartTracks.isNotEmpty()) {
                            EchoSquareTrackCarousel(
                                tracks = safeChartTracks,
                                isDark = isDark,
                                keyPrefix = "chart",
                                onPlayTrack = { track -> onPlayTrack(track, safeChartTracks) }
                            )
                        }
                    }
                }

                // 10. Live FM & Radio
                if (!state.preferences.offlineMode && prefs.showHomeRadio && (state.radioStations.isNotEmpty() || state.isLoadingRadio)) {
                    item(key = "echo_live_radio") {
                        EchoSectionHeader(
                            title = "Live FM & Radio",
                            isDark = isDark,
                            isLoading = state.isLoadingRadio
                        )
                        val radioTags = listOf("bollywood", "hindi", "romantic", "punjabi", "tamil", "lofi", "pop", "chill")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(radioTags) { tag ->
                                val selected = state.selectedRadioTag.equals(tag, ignoreCase = true)
                                val chipShape = RoundedCornerShape(10.dp)
                                Box(
                                    modifier = Modifier
                                        .clip(chipShape)
                                        .background(
                                            when {
                                                selected && isDark -> Color(0xFF282A30)
                                                selected -> MaterialTheme.colorScheme.primaryContainer
                                                isDark -> Color(0xFF101114)
                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                            }
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) Color.White.copy(alpha = 0.28f) else EchoBorderSubtle,
                                            chipShape
                                        )
                                        .clickable { onSelectRadioTag(tag) }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                        .testTag("radio_tag_$tag")
                                ) {
                                    Text(
                                        text = tag.replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        if (state.radioStations.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            EchoRadioCarousel(
                                stations = state.radioStations,
                                isDark = isDark,
                                onPlayStation = onPlayRadioStation
                            )
                        }
                    }
                }

                // 11. All Songs Feed + Clean Quick Sync Row
                item(key = "echo_all_songs_header") {
                    EchoSectionHeader(
                        title = "All songs (${state.allTracks.size})",
                        isDark = isDark,
                        actionPillText = "View list",
                        onActionPillClick = onOpenAllSongsVault
                    )
                    if (!state.preferences.offlineMode) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                EchoActionChip(
                                    label = if (state.isLoadingMoreCatalog) "Syncing..." else "+More Songs",
                                    icon = Icons.Filled.Refresh,
                                    isDark = isDark,
                                    enabled = !state.isLoadingMoreCatalog,
                                    onClick = onLoadMoreSongs,
                                    testTag = "home_top_load_more_btn"
                                )
                            }
                            item {
                                EchoActionChip(
                                    label = "+350 India Batch",
                                    icon = Icons.Filled.CloudDownload,
                                    isDark = isDark,
                                    enabled = !state.isLoadingMoreCatalog,
                                    onClick = onLoadMegaBatch,
                                    testTag = "home_mega_batch_btn"
                                )
                            }
                            item {
                                EchoActionChip(
                                    label = "+300 Hindi HD",
                                    icon = Icons.Filled.CloudDownload,
                                    isDark = isDark,
                                    enabled = !state.isLoadingMoreCatalog,
                                    onClick = onLoadHindiBatch,
                                    testTag = "home_hindi_batch_btn"
                                )
                            }
                            item {
                                EchoActionChip(
                                    label = if (state.isAutoSyncingHindi) "Stop (+${state.autoSyncHindiAddedCount})" else "Auto-Sync Hindi",
                                    icon = if (state.isAutoSyncingHindi) Icons.Filled.Pause else Icons.Filled.Sync,
                                    isDark = isDark,
                                    highlighted = state.isAutoSyncingHindi,
                                    onClick = onToggleHindiAutoSync,
                                    testTag = "home_hindi_autosync_btn"
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                if (state.visibleTracks.isEmpty()) {
                    item(key = "echo_empty_catalog") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (!state.preferences.offlineMode && (!state.isReady || state.isLoadingCharts)) {
                                CircularProgressIndicator(color = EmeraldPulse, modifier = Modifier.size(26.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Loading songs...",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
                                )
                            } else if (!state.preferences.offlineMode) {
                                Text(
                                    text = "Connect to stream songs",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = onRetryLoadCatalog,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse)
                                ) {
                                    Text("Load Songs", color = Color(0xFF002116), fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Text(
                                    text = "No offline tracks yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = state.visibleTracks,
                        key = { it.id },
                        contentType = { "track_row" }
                    ) { track ->
                        EchoCompactTrackRow(
                            track = track,
                            isCurrent = state.playback.currentTrack?.id == track.id,
                            isPlaying = state.playback.isPlaying,
                            isDark = isDark,
                            onPlayClick = { onPlayTrack(track, state.visibleTracks) },
                            onMoreClick = { onTrackMoreClick(track) }
                        )
                    }
                    if (!state.preferences.offlineMode) {
                        item(key = "home_load_more_bottom") {
                            EchoLoadMoreButton(
                                isLoading = state.isLoadingMoreCatalog,
                                isDark = isDark,
                                onClick = onLoadMoreSongs,
                                testTag = "load_more_songs_btn"
                            )
                        }
                    }
                }
            }
        }

        if (showHistorySheet) {
            val historyTracks = (state.recentTracks + state.visibleTracks).distinctBy { it.id }.take(25)
            ModalBottomSheet(
                onDismissRequest = { showHistorySheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = if (isDark) Color(0xFF12141A) else MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = EmeraldPulse)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Listening History",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
                            )
                        }
                        if (historyTracks.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    showHistorySheet = false
                                    onPlayTrack(historyTracks.first(), historyTracks)
                                },
                                shape = CircleShape
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Play all")
                            }
                        }
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 28.dp),
                        modifier = Modifier.height(420.dp)
                    ) {
                        items(
                            items = historyTracks,
                            key = { "hist_${it.id}" },
                            contentType = { "track_row" }
                        ) { track ->
                            EchoCompactTrackRow(
                                track = track,
                                isCurrent = state.playback.currentTrack?.id == track.id,
                                isPlaying = state.playback.isPlaying,
                                isDark = isDark,
                                onPlayClick = {
                                    showHistorySheet = false
                                    onPlayTrack(track, historyTracks)
                                },
                                onMoreClick = {
                                    showHistorySheet = false
                                    onTrackMoreClick(track)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EchoActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isDark: Boolean,
    enabled: Boolean = true,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(
                when {
                    highlighted -> EmeraldPulse.copy(alpha = 0.22f)
                    isDark -> EchoCardBg
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
            )
            .border(
                1.dp,
                if (highlighted) EmeraldPulse else if (isDark) EchoBorderSubtle else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) EmeraldPulse else if (isDark) Color.White else MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = if (highlighted) EmeraldPulse else if (isDark) Color.White else MaterialTheme.colorScheme.onBackground,
            maxLines = 1
        )
    }
}

@Composable
private fun EchoLoadMoreButton(
    isLoading: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        OutlinedButton(
            onClick = onClick,
            enabled = !isLoading,
            shape = CircleShape,
            modifier = Modifier.testTag(testTag)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = if (isDark) Color.White else MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Loading more songs...", color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground)
            } else {
                Text("Load more songs", color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground)
            }
        }
    }
}

@Composable
private fun PlatformTrendingSectionHeader(
    badge: String,
    badgeColor: Color,
    title: String,
    subtitle: String,
    isDark: Boolean,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 6.dp, top = 16.dp, bottom = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(badgeColor.copy(alpha = 0.22f))
                .border(1.dp, badgeColor.copy(alpha = 0.55f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 11.sp),
                color = badgeColor
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onRefresh,
            enabled = !isLoading,
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = badgeColor)
            } else {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Refresh $title",
                    tint = if (isDark) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
