package com.example.ui.components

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.data.model.MusicApiProvider
import com.example.data.model.SOUNDLOOP_SINGER_CATEGORIES
import com.example.data.model.SingerProfile
import com.example.data.model.Track
import com.example.data.model.matchesSingerName
import com.example.data.model.matchesSmartTrackQuery
import com.example.ui.SoundLoopUiState
import com.example.ui.theme.AmberPro
import com.example.ui.theme.CyanWave
import com.example.ui.theme.EmeraldPulse

@Composable
fun SingerAvatarBadge(
    singerName: String,
    artworkUrl: String?,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val initials = remember(singerName) {
        singerName.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "S" }
    }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        accentColor.copy(alpha = 0.34f),
                        Color(0xFF101829)
                    )
                )
            )
            .border(1.5.dp, accentColor.copy(alpha = 0.72f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = accentColor
        )
        if (!artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = singerName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllSingersDirectoryBottomSheet(
    state: SoundLoopUiState,
    onDismiss: () -> Unit,
    onSelectSinger: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glassEnabled = state.preferences.frostedGlassEnabled
    var searchText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    val allSingers = state.singerProfiles

    val filteredSingers = remember(allSingers, selectedCategory, searchText) {
        allSingers.filter { singer ->
            val catOk = selectedCategory == "All" || singer.category == selectedCategory
            val qOk = searchText.isBlank() || singer.name.contains(searchText.trim(), ignoreCase = true) ||
                singer.category.contains(searchText.trim(), ignoreCase = true)
            catOk && qOk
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
            .testTag("all_singers_directory_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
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
                        accentColor = CyanWave,
                        tintAlpha = 0.55f,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = CyanWave)
                        }
                    }
                    Column {
                        Text(
                            text = "All Singers (${allSingers.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Tap any singer to get all songs • ${MusicApiProvider.entries.size} Live APIs",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPulse
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("all_singers_close_btn")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close All Singers")
                }
            }

            val focusManager = LocalFocusManager.current
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                placeholder = { Text("Search any singer (e.g. Arijit, Pawan Singh, Kishore)...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = CyanWave) },
                trailingIcon = {
                    if (searchText.isNotEmpty()) {
                        IconButton(onClick = { searchText = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear singer search")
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
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanWave,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("singers_search_input")
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SOUNDLOOP_SINGER_CATEGORIES) { cat ->
                    val isSelected = selectedCategory == cat
                    val count = if (cat == "All") allSingers.size else allSingers.count { it.category == cat }
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = cat },
                        label = {
                            Text(
                                text = "$cat ($count)",
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanWave,
                            selectedLabelColor = Color(0xFF00212B)
                        ),
                        modifier = Modifier.testTag("singer_cat_${cat.lowercase().replace(" ", "_")}")
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (searchText.trim().length >= 2) {
                    val customQuery = searchText.trim()
                    val exactExists = allSingers.any { it.name.equals(customQuery, ignoreCase = true) }
                    if (!exactExists) {
                        item(key = "custom_singer_btn") {
                            Button(
                                onClick = { onSelectSinger(customQuery) },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_singer_search_btn")
                            ) {
                                Icon(Icons.Filled.Mic, contentDescription = null, tint = Color(0xFF002116), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Get All Songs by \"$customQuery\"",
                                    color = Color(0xFF002116),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                items(
                    items = filteredSingers.chunked(2),
                    key = { pair -> pair.joinToString("_") { it.name } }
                ) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { singer ->
                            SingerGridTile(
                                singer = singer,
                                glassEnabled = glassEnabled,
                                onClick = { onSelectSinger(singer.name) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
                item(key = "singers_bottom_spacer") { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun SingerGridTile(
    singer: SingerProfile,
    glassEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(singer.accentHex)
    FrostedGlassSurface(
        glassEnabled = glassEnabled,
        shape = RoundedCornerShape(18.dp),
        accentColor = accent,
        tintAlpha = 0.46f,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("singer_tile_${singer.name.lowercase().replace(" ", "_")}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SingerAvatarBadge(
                singerName = singer.name,
                artworkUrl = singer.artworkUrl,
                accentColor = accent,
                modifier = Modifier.size(46.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = singer.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (singer.savedCount > 0) "${singer.savedCount} saved • ${singer.category}" else singer.category,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SingerSongsBottomSheet(
    singerName: String,
    state: SoundLoopUiState,
    onDismiss: () -> Unit,
    onBackToAllSingers: (() -> Unit)?,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onDownloadClick: (Track) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onLoadMoreSingerSongs: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glassEnabled = state.preferences.frostedGlassEnabled
    var filterQuery by remember(singerName) { mutableStateOf("") }

    val basePool = if (state.preferences.offlineMode) state.offlineTracks else state.allTracks
    val localSingerTracks = remember(basePool, singerName) {
        basePool.filter { matchesSingerName(it, singerName) }
    }
    val combinedTracks = remember(localSingerTracks, state.singerLiveTracks, filterQuery) {
        val merged = (state.singerLiveTracks + localSingerTracks).distinctBy { it.id }
        if (filterQuery.isBlank()) merged
        else merged.filter { matchesSmartTrackQuery(it, filterQuery) }
    }
    val heroArtwork = remember(combinedTracks) {
        combinedTracks.firstOrNull { !it.artworkUrl.isNullOrBlank() }?.artworkUrl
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
            .testTag("singer_songs_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            // Singer Header Hero
            FrostedGlassSurface(
                glassEnabled = glassEnabled,
                shape = RoundedCornerShape(22.dp),
                accentColor = EmeraldPulse,
                tintAlpha = 0.56f,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (onBackToAllSingers != null) {
                                IconButton(
                                    onClick = onBackToAllSingers,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("singer_back_to_all_btn")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to All Singers",
                                        tint = CyanWave
                                    )
                                }
                            }
                            SingerAvatarBadge(
                                singerName = singerName,
                                artworkUrl = heroArtwork,
                                accentColor = EmeraldPulse,
                                modifier = Modifier.size(56.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = singerName,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (state.isLoadingSingerSongs) {
                                        "Syncing all songs across ${MusicApiProvider.entries.size} APIs..."
                                    } else {
                                        "${combinedTracks.size} Full-Length HD Songs"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldPulse
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("singer_songs_close_btn")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Singer Songs")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                combinedTracks.firstOrNull()?.let { onPlayTrack(it, combinedTracks) }
                            },
                            enabled = combinedTracks.isNotEmpty(),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("singer_play_all_btn")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color(0xFF002116), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Play All (${combinedTracks.size})", color = Color(0xFF002116), fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                if (combinedTracks.isNotEmpty()) {
                                    val shuffled = combinedTracks.shuffled()
                                    onPlayTrack(shuffled.first(), shuffled)
                                }
                            },
                            enabled = combinedTracks.isNotEmpty(),
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("singer_shuffle_btn")
                        ) {
                            Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Shuffle")
                        }
                    }
                }
            }

            val singerSongsFocusManager = LocalFocusManager.current
            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                placeholder = { Text("Filter ${singerName}'s songs or lyric lines...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = EmeraldPulse) },
                trailingIcon = {
                    if (filterQuery.isNotEmpty()) {
                        IconButton(onClick = { filterQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear filter")
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Search,
                    autoCorrectEnabled = false
                ),
                keyboardActions = KeyboardActions(
                    onSearch = { singerSongsFocusManager.clearFocus() }
                ),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPulse,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("singer_songs_filter_input")
            )

            if (state.isLoadingSingerSongs && combinedTracks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = EmeraldPulse)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Fetching all songs by $singerName...",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Scanning ${MusicApiProvider.entries.size} live worldwide APIs",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyanWave
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (combinedTracks.isEmpty()) {
                        item(key = "singer_empty_state") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "No songs found for \"$singerName\"",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = if (state.preferences.offlineMode) "Turn off Offline Mode to fetch live songs by $singerName." else "Try tapping Load More or checking spelling.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(combinedTracks, key = { "singer_${singerName}_${it.id}" }) { track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = state.playback.currentTrack?.id == track.id,
                                isPlaying = state.playback.isPlaying,
                                downloadProgress = state.downloadProgress[track.id],
                                onPlayClick = { onPlayTrack(track, combinedTracks) },
                                onFavoriteClick = { onToggleFavorite(track) },
                                onDownloadClick = { onDownloadClick(track) },
                                onMoreClick = { onTrackMoreClick(track) },
                                glassEnabled = glassEnabled
                            )
                        }

                        if (!state.preferences.offlineMode) {
                            item(key = "singer_load_more") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Button(
                                        onClick = onLoadMoreSingerSongs,
                                        enabled = !state.isLoadingSingerSongs,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = AmberPro),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("singer_load_more_btn")
                                    ) {
                                        if (state.isLoadingSingerSongs) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF1E1200))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Loading more $singerName songs...", color = Color(0xFF1E1200), fontWeight = FontWeight.Bold)
                                        } else {
                                            Icon(Icons.Filled.CloudDownload, contentDescription = null, tint = Color(0xFF1E1200), modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("+ Load More Songs by $singerName", color = Color(0xFF1E1200), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
