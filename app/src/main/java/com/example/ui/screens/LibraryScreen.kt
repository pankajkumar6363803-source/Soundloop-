package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.matchesSmartTrackQuery
import com.example.data.remote.CuratedSpotifyPlaylist
import com.example.data.remote.SpotifyPlaylistApi
import com.example.ui.SoundLoopUiState
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.EchoBorderSubtle
import com.example.ui.components.EchoCardBg
import com.example.ui.components.EchoCompactTrackRow
import com.example.ui.components.EchoMutedText
import com.example.ui.components.SpotifyPlaylistsSection
import com.example.ui.components.TrackCoverArt
import com.example.ui.components.formatFileSize
import com.example.ui.theme.AmberPro
import com.example.ui.theme.CoralHeart
import com.example.ui.theme.EmeraldPulse

@Composable
fun LibraryScreen(
    state: SoundLoopUiState,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayPlaylist: (Playlist, Boolean) -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (Playlist) -> Unit,
    onRemoveFromPlaylist: (String, String) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onDownloadClick: (Track) -> Unit,
    onDownloadAllLiked: () -> Unit,
    onOfflineModeChange: (Boolean) -> Unit,
    onImportLocalUris: (List<Uri>) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onOpenSettings: () -> Unit,
    onSearchQueryChange: (String) -> Unit = {},
    onOpenAllSongsVault: () -> Unit = {},
    onLoadMegaBatch: () -> Unit = {},
    onLoadMoreSearchResults: () -> Unit = {},
    onOpenCuratedSpotifyPlaylist: (CuratedSpotifyPlaylist) -> Unit = {},
    onOpenImportSpotifyDialog: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.25f
    val primaryText = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
    val secondaryText = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant
    val cardBg = if (isDark) EchoCardBg else MaterialTheme.colorScheme.surfaceVariant
    val cardBorder = if (isDark) EchoBorderSubtle else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                onImportLocalUris(uris)
            }
        }
    )

    val activePlaylist = state.playlists.find { it.id == selectedPlaylistId }
    if (activePlaylist != null) {
        BackHandler { selectedPlaylistId = null }
        PlaylistDetailView(
            playlist = activePlaylist,
            currentTrackId = state.playback.currentTrack?.id,
            isPlaying = state.playback.isPlaying,
            isDark = isDark,
            onBack = { selectedPlaylistId = null },
            onPlayAll = { onPlayPlaylist(activePlaylist, false) },
            onShuffle = { onPlayPlaylist(activePlaylist, true) },
            onPlayTrack = { t -> onPlayTrack(t, activePlaylist.tracks) },
            onTrackMoreClick = { t -> onTrackMoreClick(t) },
            onDeletePlaylist = {
                onDeletePlaylist(activePlaylist)
                selectedPlaylistId = null
            }
        )
        return
    }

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

    val tabs = listOf("All (${state.allTracks.size})", "Playlists", "Offline", "Liked", "Device")
    val query = searchFieldValue.text

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(if (isDark) Color.Black else MaterialTheme.colorScheme.background)
            .testTag("library_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Library",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = primaryText
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cardBg)
                        .border(1.dp, cardBorder, CircleShape)
                        .clickable { showCreatePlaylistDialog = true }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("new_playlist_btn")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = primaryText, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "New Playlist",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                            color = primaryText
                        )
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("library_settings_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Open Settings",
                        tint = primaryText,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Echo Dark Search Bar
        val barShape = RoundedCornerShape(12.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(barShape)
                .background(cardBg)
                .border(
                    width = 1.dp,
                    color = if (isSearchFocused) EmeraldPulse.copy(alpha = 0.65f) else cardBorder,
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
                        text = "Search library, cloud, or middle lyric...",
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
                        color = primaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(EmeraldPulse),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isSearchFocused = it.isFocused }
                        .testTag("library_search_input")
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
                        onSearchQueryChange("")
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Clear library search",
                        tint = secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Echo Filter Chips Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(tabs.indices.toList()) { idx ->
                val selected = selectedTab == idx
                val chipShape = RoundedCornerShape(10.dp)
                val fill = when {
                    selected && isDark -> Color(0xFF282A30)
                    selected -> MaterialTheme.colorScheme.primaryContainer
                    isDark -> Color(0xFF101114)
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val border = when {
                    selected && isDark -> Color.White.copy(alpha = 0.28f)
                    selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    else -> cardBorder
                }
                Row(
                    modifier = Modifier
                        .clip(chipShape)
                        .background(fill)
                        .border(1.dp, border, chipShape)
                        .clickable { selectedTab = idx }
                        .padding(horizontal = 13.dp, vertical = 8.dp)
                        .testTag("library_tab_$idx"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = primaryText,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = tabs[idx],
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = primaryText,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (query.isNotBlank()) {
            val pool = if (state.preferences.offlineMode) state.offlineTracks else state.allTracks
            val localMatches = remember(pool, query) {
                pool.filter { matchesSmartTrackQuery(it, query) }
            }
            val combinedMatches = remember(localMatches, state.onlineSearchResults) {
                (localMatches + state.onlineSearchResults).distinctBy { it.id }
            }

            LazyColumn(
                contentPadding = PaddingValues(top = 4.dp, bottom = 180.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                item(key = "lib_sr_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Public, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Matches (${combinedMatches.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = primaryText
                        )
                    }
                }
                if (combinedMatches.isEmpty()) {
                    item(key = "lib_sr_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (state.isSearchingOnline) {
                                    "Searching ${state.allTracks.size} saved + ${MusicApiProvider.entries.size} live sources..."
                                } else {
                                    "No tracks matched \"$query\""
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = secondaryText
                            )
                        }
                    }
                } else {
                    items(
                        items = combinedMatches,
                        key = { "lib_sr_${it.id}" },
                        contentType = { "track_row" }
                    ) { track ->
                        EchoCompactTrackRow(
                            track = track,
                            isCurrent = state.playback.currentTrack?.id == track.id,
                            isPlaying = state.playback.isPlaying,
                            isDark = isDark,
                            onPlayClick = { onPlayTrack(track, combinedMatches) },
                            onMoreClick = { onTrackMoreClick(track) }
                        )
                    }
                    if (state.onlineSearchResults.isNotEmpty() && !state.preferences.offlineMode) {
                        item(key = "lib_sr_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                OutlinedButton(
                                    onClick = onLoadMoreSearchResults,
                                    enabled = !state.isLoadingMoreSearch,
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("library_search_more_btn")
                                ) {
                                    Text(if (state.isLoadingMoreSearch) "Loading..." else "Load more results (+40)")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            when (selectedTab) {
                0 -> {
                    val tracksPool = if (state.preferences.offlineMode) state.offlineTracks else state.allTracks
                    LazyColumn(
                        contentPadding = PaddingValues(top = 4.dp, bottom = 180.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = cardBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = EmeraldPulse)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = "All Songs (${tracksPool.size})",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = primaryText
                                                )
                                                Text(
                                                    text = "17 Indian & World Languages",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = secondaryText
                                                )
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = onOpenAllSongsVault,
                                            shape = CircleShape,
                                            modifier = Modifier.testTag("library_open_vault_btn")
                                        ) {
                                            Text("Language List", color = primaryText)
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                tracksPool.firstOrNull()?.let { onPlayTrack(it, tracksPool) }
                                            },
                                            enabled = tracksPool.isNotEmpty(),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isDark) Color.White else MaterialTheme.colorScheme.primary,
                                                contentColor = if (isDark) Color.Black else Color.White
                                            ),
                                            shape = CircleShape,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Play All", fontWeight = FontWeight.Bold)
                                        }
                                        if (!state.preferences.offlineMode) {
                                            OutlinedButton(
                                                onClick = onLoadMegaBatch,
                                                enabled = !state.isLoadingMoreCatalog,
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("library_mega_batch_btn")
                                            ) {
                                                Icon(Icons.Filled.CloudDownload, contentDescription = null, tint = primaryText, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = if (state.isLoadingMoreCatalog) "Syncing..." else "+350 Batch",
                                                    color = primaryText,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        items(
                            items = tracksPool,
                            key = { "all_lib_${it.id}" },
                            contentType = { "track_row" }
                        ) { track ->
                            EchoCompactTrackRow(
                                track = track,
                                isCurrent = state.playback.currentTrack?.id == track.id,
                                isPlaying = state.playback.isPlaying,
                                isDark = isDark,
                                onPlayClick = { onPlayTrack(track, tracksPool) },
                                onMoreClick = { onTrackMoreClick(track) }
                            )
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 180.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "library_spotify_import_banner") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFF1DB954).copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, Color(0xFF1DB954).copy(alpha = 0.42f), RoundedCornerShape(16.dp))
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(onClick = onOpenImportSpotifyDialog)
                                    .testTag("library_import_spotify_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF1DB954),
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.AddLink,
                                                contentDescription = null,
                                                tint = Color.Black,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Import Spotify playlist",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = primaryText
                                        )
                                        Text(
                                            text = "Paste any public Spotify link & save HD tracks offline",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = secondaryText
                                        )
                                    }
                                }
                            }
                        }

                        if (!state.preferences.offlineMode) {
                            item(key = "library_spotify_curated") {
                                SpotifyPlaylistsSection(
                                    curatedPlaylists = SpotifyPlaylistApi.CURATED_SPOTIFY_PLAYLISTS,
                                    loadingPlaylistId = state.loadingSpotifyPlaylistId,
                                    onOpenCuratedPlaylist = onOpenCuratedSpotifyPlaylist,
                                    onOpenImportDialog = onOpenImportSpotifyDialog
                                )
                            }
                        }

                        items(state.playlists, key = { it.id }) { pl ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = cardBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedPlaylistId = pl.id }
                                    .testTag("playlist_card_${pl.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TrackCoverArt(
                                        coverArtwork = pl.coverArtwork,
                                        accentHex = 0xFF00E5A3,
                                        artworkUrl = pl.tracks.firstOrNull()?.artworkUrl,
                                        modifier = Modifier.size(60.dp),
                                        cornerRadius = 10.dp,
                                        glassRim = false
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pl.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = primaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = pl.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = secondaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${pl.tracks.size} tracks",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldPulse
                                        )
                                    }
                                    IconButton(
                                        onClick = { onPlayPlaylist(pl, false) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "Play ${pl.name}",
                                            tint = primaryText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    val totalBytes = remember(state.offlineTracks) {
                        state.offlineTracks.sumOf { it.downloadSizeBytes }
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(top = 6.dp, bottom = 180.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = cardBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.OfflinePin, contentDescription = null, tint = EmeraldPulse)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text("Offline Vault", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = primaryText)
                                                Text(
                                                    text = "${state.offlineTracks.size} tracks • ${formatFileSize(totalBytes)} used",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = secondaryText
                                                )
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("Offline", style = MaterialTheme.typography.labelSmall, color = secondaryText)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Switch(
                                                checked = state.preferences.offlineMode,
                                                onCheckedChange = onOfflineModeChange,
                                                modifier = Modifier.testTag("library_offline_mode_switch")
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Button(
                                        onClick = onDownloadAllLiked,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isDark) Color.White else MaterialTheme.colorScheme.primary,
                                            contentColor = if (isDark) Color.Black else Color.White
                                        ),
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("download_all_liked_btn")
                                    ) {
                                        Icon(Icons.Filled.DownloadForOffline, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Download All Liked Songs", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        if (state.offlineTracks.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 36.dp, horizontal = 20.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Tap the options menu on any track to save it for offline listening.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = secondaryText
                                    )
                                }
                            }
                        } else {
                            items(
                                items = state.offlineTracks,
                                key = { "off_${it.id}" },
                                contentType = { "track_row" }
                            ) { track ->
                                EchoCompactTrackRow(
                                    track = track,
                                    isCurrent = state.playback.currentTrack?.id == track.id,
                                    isPlaying = state.playback.isPlaying,
                                    isDark = isDark,
                                    onPlayClick = { onPlayTrack(track, state.offlineTracks) },
                                    onMoreClick = { onTrackMoreClick(track) }
                                )
                            }
                        }
                    }
                }

                3 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 6.dp, bottom = 180.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (state.favoriteTracks.isNotEmpty()) {
                            item {
                                Button(
                                    onClick = {
                                        onPlayTrack(state.favoriteTracks.first(), state.favoriteTracks)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CoralHeart, contentColor = Color.White),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Filled.Favorite, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Play Liked Songs (${state.favoriteTracks.size})", fontWeight = FontWeight.Bold)
                                }
                            }
                            items(
                                items = state.favoriteTracks,
                                key = { "fav_${it.id}" },
                                contentType = { "track_row" }
                            ) { track ->
                                EchoCompactTrackRow(
                                    track = track,
                                    isCurrent = state.playback.currentTrack?.id == track.id,
                                    isPlaying = state.playback.isPlaying,
                                    isDark = isDark,
                                    onPlayClick = { onPlayTrack(track, state.favoriteTracks) },
                                    onMoreClick = { onTrackMoreClick(track) }
                                )
                            }
                        } else {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp, horizontal = 20.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Tap the heart icon on any track to build your Liked Songs.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = secondaryText
                                    )
                                }
                            }
                        }
                    }
                }

                4 -> {
                    val deviceTracks = remember(state.allTracks) { state.allTracks.filter { it.isLocalImport } }
                    LazyColumn(
                        contentPadding = PaddingValues(top = 6.dp, bottom = 180.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = cardBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.AudioFile, contentDescription = null, tint = AmberPro)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Play Local Device Audio", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = primaryText)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Import MP3, FLAC, WAV, or M4A songs from your phone securely.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = secondaryText
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isDark) Color.White else MaterialTheme.colorScheme.primary,
                                            contentColor = if (isDark) Color.Black else Color.White
                                        ),
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("import_device_audio_btn")
                                    ) {
                                        Icon(Icons.Filled.FolderOpen, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Choose Audio Files", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        items(
                            items = deviceTracks,
                            key = { "dev_${it.id}" },
                            contentType = { "track_row" }
                        ) { track ->
                            EchoCompactTrackRow(
                                track = track,
                                isCurrent = state.playback.currentTrack?.id == track.id,
                                isPlaying = state.playback.isPlaying,
                                isDark = isDark,
                                onPlayClick = { onPlayTrack(track, deviceTracks) },
                                onMoreClick = { onTrackMoreClick(track) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylistDialog = false },
            onCreate = onCreatePlaylist
        )
    }
}

@Composable
private fun PlaylistDetailView(
    playlist: Playlist,
    currentTrackId: String?,
    isPlaying: Boolean,
    isDark: Boolean,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onDeletePlaylist: () -> Unit
) {
    val primaryText = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
    val secondaryText = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant

    LazyColumn(
        contentPadding = PaddingValues(bottom = 180.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDark) Color.Black else MaterialTheme.colorScheme.background)
            .testTag("playlist_detail_view")
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = primaryText)
                }
                IconButton(
                    onClick = onDeletePlaylist,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete playlist", tint = CoralHeart)
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TrackCoverArt(
                    coverArtwork = playlist.coverArtwork,
                    accentHex = 0xFF00E5A3,
                    artworkUrl = playlist.tracks.firstOrNull()?.artworkUrl,
                    modifier = Modifier.size(168.dp),
                    cornerRadius = 16.dp,
                    glassRim = false
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(playlist.name, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = primaryText)
                Text(
                    text = "${playlist.description} • ${playlist.tracks.size} tracks",
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryText
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onPlayAll,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDark) Color.White else MaterialTheme.colorScheme.primary,
                            contentColor = if (isDark) Color.Black else Color.White
                        ),
                        shape = CircleShape
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play All", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onShuffle,
                        shape = CircleShape
                    ) {
                        Icon(Icons.Filled.Shuffle, contentDescription = null, tint = primaryText)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Shuffle", color = primaryText)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        items(
            items = playlist.tracks,
            key = { "pl_${playlist.id}_${it.id}" },
            contentType = { "track_row" }
        ) { track ->
            EchoCompactTrackRow(
                track = track,
                isCurrent = currentTrackId == track.id,
                isPlaying = isPlaying,
                isDark = isDark,
                onPlayClick = { onPlayTrack(track) },
                onMoreClick = { onTrackMoreClick(track) }
            )
        }
    }
}
