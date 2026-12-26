package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Brush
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
import com.example.data.model.Track
import com.example.data.model.matchesSmartTrackQuery
import com.example.ui.SoundLoopUiState
import com.example.ui.components.EchoBorderSubtle
import com.example.ui.components.EchoCardBg
import com.example.ui.components.EchoCompactTrackRow
import com.example.ui.components.EchoMutedText
import com.example.ui.components.EchoSectionHeader
import com.example.ui.components.EchoTileBg
import com.example.ui.components.TrackCoverArt
import com.example.ui.theme.EmeraldPulse

private data class EchoBrowseVibeTile(
    val title: String,
    val searchTerm: String,
    val stripColor: Color
)

private val echoBrowseVibeTiles = listOf(
    EchoBrowseVibeTile("Bollywood", "Bollywood hits", Color(0xFFFB923C)),
    EchoBrowseVibeTile("Bhojpuri", "Bhojpuri songs", Color(0xFF2DD4BF)),
    EchoBrowseVibeTile("Punjabi", "Punjabi hits", Color(0xFF6EE7B7)),
    EchoBrowseVibeTile("Global Top", "Top global hits", Color(0xFF93C5FD)),
    EchoBrowseVibeTile("Lo-Fi Chill", "Lo-Fi", Color(0xFFFDE047)),
    EchoBrowseVibeTile("Romance", "Romantic Hindi", Color(0xFFF472B6)),
    EchoBrowseVibeTile("Party & EDM", "Party dance hits", Color(0xFFF87171)),
    EchoBrowseVibeTile("90s Retro", "90s Bollywood", Color(0xFFC084FC)),
    EchoBrowseVibeTile("Devotional", "Bhakti bhajan", Color(0xFFFBBF24)),
    EchoBrowseVibeTile("Synthwave", "Synthwave", Color(0xFF818CF8))
)

@Composable
fun SearchScreen(
    state: SoundLoopUiState,
    onQueryChange: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onDownloadClick: (Track) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onOpenSettings: () -> Unit,
    onLoadMoreResults: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.25f
    val primaryText = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
    val secondaryText = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant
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

    val query = searchFieldValue.text

    val localResults = remember(state.allTracks, state.offlineTracks, state.preferences.offlineMode, query) {
        if (query.isBlank()) {
            emptyList()
        } else {
            val pool = if (state.preferences.offlineMode) state.offlineTracks else state.allTracks
            pool.filter { track -> matchesSmartTrackQuery(track, query) }
        }
    }

    val uniqueOnlineResults = remember(state.onlineSearchResults) {
        state.onlineSearchResults.distinctBy { it.id }
    }

    val combinedQueue = remember(localResults, uniqueOnlineResults) {
        (localResults + uniqueOnlineResults).distinctBy { it.id }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(if (isDark) Color.Black else MaterialTheme.colorScheme.background)
            .testTag("search_screen")
    ) {
        // Echo Clean Search Header
        Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Search",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = primaryText
                    )
                    Text(
                        text = "${state.allTracks.size} saved • Worldwide lyrics & official audio",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("search_settings_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Open Settings",
                        tint = primaryText,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val barShape = RoundedCornerShape(12.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp)
                    .clip(barShape)
                    .background(
                        if (isDark) {
                            Brush.horizontalGradient(
                                listOf(Color(0xFF1B1F29).copy(alpha = 0.84f), Color(0xFF12151C).copy(alpha = 0.88f))
                            )
                        } else {
                            Brush.horizontalGradient(
                                listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
                            )
                        }
                    )
                    .border(
                        width = 0.9.dp,
                        color = if (isSearchFocused) EmeraldPulse.copy(alpha = 0.65f) else if (isDark) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        shape = barShape
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = secondaryText,
                    modifier = Modifier.size(20.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Song, artist, or middle lyric line...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = secondaryText,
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
                                onQueryChange(nextVal.text)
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
                            color = primaryText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(EmeraldPulse),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isSearchFocused = it.isFocused }
                            .testTag("search_input")
                    )
                }
                if (state.isSearchingOnline) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = EmeraldPulse
                    )
                } else if (query.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            searchFieldValue = TextFieldValue("")
                            lastDispatchedQuery = ""
                            onQueryChange("")
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear search",
                            tint = secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (query.isBlank()) {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 180.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (state.recentTracks.isNotEmpty()) {
                    item(key = "search_recent_picks") {
                        EchoSectionHeader(
                            title = "Recent picks",
                            isDark = isDark
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.recentTracks.take(10), key = { "sr_rec_${it.id}" }) { track ->
                                Column(
                                    modifier = Modifier
                                        .width(114.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onPlayTrack(track, state.recentTracks) }
                                ) {
                                    TrackCoverArt(
                                        coverArtwork = track.coverArtwork,
                                        accentHex = track.accentColorHex,
                                        artworkUrl = track.artworkUrl,
                                        modifier = Modifier.size(114.dp),
                                        cornerRadius = 10.dp,
                                        glassRim = false
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track.artist,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "search_vibes_header") {
                    EchoSectionHeader(
                        title = "Mood and Genres",
                        overline = "Browse vibes & regions",
                        isDark = isDark
                    )
                }

                val rows = echoBrowseVibeTiles.chunked(2)
                items(rows.size) { rowIdx ->
                    val rowTiles = rows[rowIdx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowTiles.forEach { tile ->
                            val tileShape = RoundedCornerShape(10.dp)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(tileShape)
                                    .background(
                                        if (isDark) {
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    Color(0xFF1E222D).copy(alpha = 0.80f),
                                                    Color(0xFF13161E).copy(alpha = 0.86f)
                                                )
                                            )
                                        } else {
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    MaterialTheme.colorScheme.surfaceVariant,
                                                    MaterialTheme.colorScheme.surfaceVariant
                                                )
                                            )
                                        }
                                    )
                                    .border(
                                        width = 0.8.dp,
                                        color = if (isDark) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.20f),
                                        shape = tileShape
                                    )
                                    .clickable {
                                        searchFieldValue = TextFieldValue(
                                            text = tile.searchTerm,
                                            selection = TextRange(tile.searchTerm.length)
                                        )
                                        lastDispatchedQuery = tile.searchTerm
                                        onQueryChange(tile.searchTerm)
                                    }
                                    .testTag("mood_tile_${tile.title.lowercase().replace(" ", "_")}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(5.dp)
                                        .fillMaxHeight()
                                        .background(tile.stripColor)
                                )
                                Text(
                                    text = tile.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 180.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (localResults.isNotEmpty()) {
                    item(key = "search_local_header") {
                        EchoSectionHeader(
                            title = "Saved matches (${localResults.size})",
                            isDark = isDark
                        )
                    }
                    items(
                        items = localResults,
                        key = { "loc_${it.id}" },
                        contentType = { "track_row" }
                    ) { track ->
                        EchoCompactTrackRow(
                            track = track,
                            isCurrent = state.playback.currentTrack?.id == track.id,
                            isPlaying = state.playback.isPlaying,
                            isDark = isDark,
                            onPlayClick = { onPlayTrack(track, combinedQueue) },
                            onMoreClick = { onTrackMoreClick(track) }
                        )
                    }
                }

                item(key = "search_online_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Public, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Online results",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = primaryText
                                )
                                Text(
                                    text = "${MusicApiProvider.entries.size} live sources & lyrics",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = secondaryText
                                )
                            }
                        }
                        if (state.isSearchingOnline) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = EmeraldPulse
                            )
                        }
                    }
                }

                if (uniqueOnlineResults.isNotEmpty()) {
                    items(
                        items = uniqueOnlineResults,
                        key = { "net_${it.id}" },
                        contentType = { "track_row" }
                    ) { track ->
                        EchoCompactTrackRow(
                            track = track,
                            isCurrent = state.playback.currentTrack?.id == track.id,
                            isPlaying = state.playback.isPlaying,
                            isDark = isDark,
                            onPlayClick = { onPlayTrack(track, combinedQueue) },
                            onMoreClick = { onTrackMoreClick(track) }
                        )
                    }
                    if (!state.preferences.offlineMode) {
                        item(key = "search_load_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Button(
                                    onClick = onLoadMoreResults,
                                    enabled = !state.isLoadingMoreSearch,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isDark) EchoCardBg else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = primaryText
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, if (isDark) EchoBorderSubtle else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), CircleShape)
                                        .testTag("search_load_more_btn")
                                ) {
                                    if (state.isLoadingMoreSearch) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = EmeraldPulse
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Fetching more worldwide songs...", fontWeight = FontWeight.SemiBold)
                                    } else {
                                        Text("Load more worldwide results (+40)", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                } else if (!state.isSearchingOnline && localResults.isEmpty()) {
                    item(key = "search_empty_card") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isDark) EchoCardBg else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "No results for \"$query\"",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = primaryText
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Check internet connection or try an artist / lyric phrase.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = secondaryText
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
