package com.example.ui.components.settings

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.Track
import com.example.ui.PomodoroState
import com.example.ui.SoundLoopUiState
import com.example.ui.components.formatFileSize
import com.example.ui.components.formatTimeMs
import com.example.ui.theme.AmberPro
import com.example.ui.theme.CyanWave
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.ErrorRed

@Composable
fun StatsAndWrappedDialog(
    state: SoundLoopUiState,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val totalTracks = state.allTracks.size
    val totalHours = remember(state.allTracks) {
        (state.allTracks.sumOf { it.durationMs } / 3_600_000.0)
    }
    val topSingers = remember(state.singerProfiles) {
        state.singerProfiles.sortedByDescending { it.savedCount }.take(5)
    }
    val topGenres = remember(state.allTracks) {
        state.allTracks.groupingBy { it.genre }.eachCount()
            .entries.sortedByDescending { it.value }.take(5)
    }
    val maxGenreCount = (topGenres.firstOrNull()?.value ?: 1).coerceAtLeast(1)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth().testTag("stats_wrapped_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Analytics, contentDescription = null, tint = EmeraldPulse)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("SoundLoop Wrapped Stats", style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatMiniTile("Total Songs", "$totalTracks", EmeraldPulse, Modifier.weight(1f))
                    StatMiniTile("Music Hours", String.format("%.1fh", totalHours), CyanWave, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatMiniTile("Favorites", "${state.favoriteTracks.size}", AmberPro, Modifier.weight(1f))
                    StatMiniTile("Offline Vault", formatFileSize(state.offlineStorageBytes), EmeraldPulse, Modifier.weight(1f))
                }

                HorizontalDivider()
                Text("Top Singers in Your Vault", style = MaterialTheme.typography.titleSmall)
                if (topSingers.isEmpty()) {
                    Text("Play or sync tracks to build singer insights.", style = MaterialTheme.typography.bodySmall)
                } else {
                    topSingers.forEachIndexed { idx, s ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${idx + 1}. ${s.name}", style = MaterialTheme.typography.bodyMedium)
                            Text("${s.savedCount} tracks", style = MaterialTheme.typography.labelMedium, color = CyanWave)
                        }
                    }
                }

                HorizontalDivider()
                Text("Top Languages & Genres", style = MaterialTheme.typography.titleSmall)
                topGenres.forEach { (genre, count) ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(genre, style = MaterialTheme.typography.bodySmall)
                            Text("$count", style = MaterialTheme.typography.labelSmall, color = EmeraldPulse)
                        }
                        LinearProgressIndicator(
                            progress = { (count.toFloat() / maxGenreCount.toFloat()).coerceIn(0f, 1f) },
                            color = EmeraldPulse,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                        )
                    }
                }

                Button(
                    onClick = {
                        val summary = buildString {
                            appendLine("My SoundLoop Wrapped Card:")
                            appendLine("Songs: $totalTracks (${String.format("%.1f", totalHours)} hours)")
                            appendLine("Favorites: ${state.favoriteTracks.size} | Playlists: ${state.playlists.size}")
                            if (topSingers.isNotEmpty()) {
                                appendLine("Top Singers: ${topSingers.joinToString { it.name }}")
                            }
                            appendLine("Developed by Pankaj")
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, summary)
                        }
                        runCatching { context.startActivity(Intent.createChooser(intent, "Share SoundLoop Wrapped")) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse),
                    modifier = Modifier.fillMaxWidth().testTag("share_wrapped_btn")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = Color(0xFF002116))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Wrapped Card", color = Color(0xFF002116), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StatMiniTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.14f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PomodoroFocusDialog(
    pomodoro: PomodoroState,
    onStart: (Int, String) -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth().testTag("pomodoro_dialog")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = CyanWave)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Focus & Study Pomodoro", style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                if (pomodoro.isRunning && pomodoro.remainingSec != null) {
                    val progress = if (pomodoro.totalSec > 0L) {
                        1f - (pomodoro.remainingSec.toFloat() / pomodoro.totalSec.toFloat())
                    } else 0f
                    Text(
                        text = pomodoro.modeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanWave
                    )
                    Text(
                        text = formatTimeMs(pomodoro.remainingSec * 1000L),
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldPulse
                    )
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        color = CyanWave,
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                    )
                    Button(
                        onClick = onStop,
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                        modifier = Modifier.fillMaxWidth().testTag("pomodoro_stop_btn")
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Stop Focus Session")
                    }
                } else {
                    Text(
                        text = "Music plays cleanly while the focus timer runs, then pauses automatically when your sprint finishes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            15 to "Quick Sprint 15m",
                            25 to "Pomodoro 25m",
                            45 to "Deep Study 45m",
                            60 to "Flow Hour 60m"
                        ).forEach { (mins, title) ->
                            FilterChip(
                                selected = false,
                                onClick = { onStart(mins, title) },
                                leadingIcon = {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(title) },
                                modifier = Modifier.testTag("pomodoro_${mins}m")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TrackEditorDialog(
    initialTrack: Track?,
    availableTracks: List<Track>,
    onSaveMetadata: (String, String, String, String, String, Int) -> Unit,
    onSaveCustomLyrics: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val seedTrack = initialTrack ?: availableTracks.firstOrNull()
    var activeTrack by remember(seedTrack?.id) { mutableStateOf(seedTrack) }

    var title by remember(activeTrack?.id) { mutableStateOf(activeTrack?.title ?: "") }
    var artist by remember(activeTrack?.id) { mutableStateOf(activeTrack?.artist ?: "") }
    var album by remember(activeTrack?.id) { mutableStateOf(activeTrack?.album ?: "") }
    var genre by remember(activeTrack?.id) { mutableStateOf(activeTrack?.genre ?: "") }
    var bpmText by remember(activeTrack?.id) { mutableStateOf((activeTrack?.bpm ?: 100).toString()) }
    var lyricsText by remember(activeTrack?.id) {
        mutableStateOf(activeTrack?.lyrics?.joinToString("\n") { it.text } ?: "")
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth().testTag("track_editor_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.EditNote, contentDescription = null, tint = AmberPro)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tag & Lyrics Editor", style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                if (initialTrack == null && availableTracks.isNotEmpty()) {
                    Text("Pick Track to Edit:", style = MaterialTheme.typography.labelSmall, color = CyanWave)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 110.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        availableTracks.take(15).forEach { candidate ->
                            val selected = candidate.id == activeTrack?.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) EmeraldPulse.copy(alpha = 0.2f) else Color.Transparent)
                                    .clickable { activeTrack = candidate }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${candidate.title} — ${candidate.artist}",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (activeTrack == null) {
                    Text("Load or play a song first to edit its tags & lyrics.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Song Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = artist,
                        onValueChange = { artist = it },
                        label = { Text("Singer / Artist") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = album,
                            onValueChange = { album = it },
                            label = { Text("Album") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = genre,
                            onValueChange = { genre = it },
                            label = { Text("Genre") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = bpmText,
                        onValueChange = { bpmText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("BPM Tempo (40–220)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = lyricsText,
                        onValueChange = { lyricsText = it },
                        label = { Text("Custom Lyrics (one line per timestamp)") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val target = activeTrack ?: return@Button
                            onSaveMetadata(
                                target.id,
                                title,
                                artist,
                                album,
                                genre,
                                bpmText.toIntOrNull() ?: 100
                            )
                            onSaveCustomLyrics(target.id, lyricsText)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse),
                        modifier = Modifier.fillMaxWidth().testTag("save_track_tags_btn")
                    ) {
                        Text("Save Tags & Lyrics", color = Color(0xFF002116), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun SmartPlaylistsAndToolsDialog(
    backupTextProvider: () -> String,
    onGenerateSmartPlaylist: (String) -> Unit,
    onRemoveDuplicates: () -> Unit,
    onResetAllSettings: () -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showConfirmReset by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth().testTag("smart_tools_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AutoFixHigh, contentDescription = null, tint = EmeraldPulse)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Smart Mixes & Backup", style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                Text("1-Tap Smart Playlist Generators", style = MaterialTheme.typography.titleSmall, color = CyanWave)
                listOf(
                    "HINDI" to "Generate Top Hindi & Bollywood Mix",
                    "GOLD90S" to "Generate 90s Gold Nostalgia Mix",
                    "WORKOUT" to "Generate High Energy 120+ BPM Mix",
                    "RECENT" to "Generate Recently Played Mix",
                    "OFFLINE" to "Generate Liked & Offline Vault Mix"
                ).forEach { (key, label) ->
                    OutlinedButton(
                        onClick = { onGenerateSmartPlaylist(key) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(label)
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Maintenance & Export", style = MaterialTheme.typography.titleSmall, color = AmberPro)

                OutlinedButton(
                    onClick = onRemoveDuplicates,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Scan & Remove Duplicate Songs")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(backupTextProvider()))
                            onShowMessage("Copied Library & Playlists backup to clipboard")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy Backup")
                    }
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, backupTextProvider())
                            }
                            runCatching { context.startActivity(Intent.createChooser(intent, "Export SoundLoop Backup")) }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share")
                    }
                }

                Button(
                    onClick = { showConfirmReset = true },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed.copy(alpha = 0.2f), contentColor = ErrorRed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset All Settings to Default")
                }
            }
        }
    }

    if (showConfirmReset) {
        AlertDialog(
            onDismissRequest = { showConfirmReset = false },
            title = { Text("Reset All Settings?") },
            text = { Text("This restores Equalizer, DSP, Appearance, Gestures, and Layout toggles to Studio Defaults. Your songs and playlists remain safe.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmReset = false
                        onResetAllSettings()
                        onDismiss()
                    }
                ) { Text("Reset", color = ErrorRed) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmReset = false }) { Text("Cancel") }
            }
        )
    }
}
