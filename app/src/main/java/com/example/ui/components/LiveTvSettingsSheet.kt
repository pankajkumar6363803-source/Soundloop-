package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.TvAspectMode
import com.example.data.model.TvBufferMode
import com.example.data.model.TvQualityOption
import com.example.data.model.TvTrackOption
import com.example.player.LiveTvPlayerState
import com.example.ui.theme.EmeraldPulse

private enum class TvSettingsPage {
    MAIN, QUALITY, SPEED, ASPECT, AUDIO, CAPTIONS, BUFFER
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveTvSettingsSheet(
    playerState: LiveTvPlayerState,
    onDismiss: () -> Unit,
    onSelectQuality: (TvQualityOption) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectAspect: (TvAspectMode) -> Unit,
    onSelectAudio: (TvTrackOption) -> Unit,
    onSelectSubtitle: (TvTrackOption?) -> Unit,
    onSelectBuffer: (TvBufferMode) -> Unit,
    onToggleDecoderFallback: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit
) {
    var page by remember { mutableStateOf(TvSettingsPage.MAIN) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val speedChoices = remember { listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF14161D),
        contentColor = Color.White,
        modifier = Modifier.testTag("live_tv_settings_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when (page) {
                        TvSettingsPage.MAIN -> "Video settings"
                        TvSettingsPage.QUALITY -> "Quality"
                        TvSettingsPage.SPEED -> "Playback speed"
                        TvSettingsPage.ASPECT -> "Aspect ratio"
                        TvSettingsPage.AUDIO -> "Audio track"
                        TvSettingsPage.CAPTIONS -> "Captions"
                        TvSettingsPage.BUFFER -> "Streaming buffer"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                if (page != TvSettingsPage.MAIN) {
                    TextButton(onClick = { page = TvSettingsPage.MAIN }) {
                        Text("Back", color = EmeraldPulse)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(6.dp))

            when (page) {
                TvSettingsPage.MAIN -> {
                    val liveResText = if (playerState.videoHeight > 0) " (${playerState.videoHeight}p)" else ""
                    TvSettingRow(
                        icon = Icons.Filled.HighQuality,
                        title = "Quality",
                        value = "${playerState.selectedQuality.label}$liveResText",
                        onClick = { page = TvSettingsPage.QUALITY },
                        testTag = "tv_setting_quality"
                    )
                    TvSettingRow(
                        icon = Icons.Filled.Speed,
                        title = "Playback speed",
                        value = if (playerState.playbackSpeed == 1.0f) "Normal (1x)" else "${playerState.playbackSpeed}x",
                        onClick = { page = TvSettingsPage.SPEED },
                        testTag = "tv_setting_speed"
                    )
                    TvSettingRow(
                        icon = Icons.Filled.AspectRatio,
                        title = "Screen fit",
                        value = playerState.aspectMode.label,
                        onClick = { page = TvSettingsPage.ASPECT },
                        testTag = "tv_setting_aspect"
                    )
                    TvSettingRow(
                        icon = Icons.Filled.ClosedCaption,
                        title = "Captions",
                        value = when {
                            playerState.availableSubtitleTracks.isEmpty() -> "Unavailable"
                            !playerState.subtitlesEnabled -> "Off"
                            else -> playerState.availableSubtitleTracks.firstOrNull { it.isSelected }?.label ?: "On"
                        },
                        onClick = { page = TvSettingsPage.CAPTIONS },
                        testTag = "tv_setting_captions"
                    )
                    TvSettingRow(
                        icon = Icons.Filled.GraphicEq,
                        title = "Audio track",
                        value = playerState.availableAudioTracks.firstOrNull { it.isSelected }?.label
                            ?: if (playerState.availableAudioTracks.isEmpty()) "Default" else "Auto",
                        onClick = { page = TvSettingsPage.AUDIO },
                        testTag = "tv_setting_audio"
                    )
                    TvSettingRow(
                        icon = Icons.Filled.Tune,
                        title = "Buffer mode",
                        value = playerState.bufferMode.label,
                        onClick = { page = TvSettingsPage.BUFFER },
                        testTag = "tv_setting_buffer"
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    TvSettingSwitchRow(
                        icon = Icons.Filled.Memory,
                        title = "Safe software decoder",
                        subtitle = "Helps prevent stutter/crash on older chipsets",
                        checked = playerState.softwareDecoderFallback,
                        onCheckedChange = onToggleDecoderFallback,
                        testTag = "tv_setting_decoder_switch"
                    )
                    TvSettingSwitchRow(
                        icon = Icons.Filled.WbSunny,
                        title = "Keep screen awake",
                        subtitle = "Stay on while watching live TV",
                        checked = playerState.keepScreenOn,
                        onCheckedChange = onToggleKeepScreenOn,
                        testTag = "tv_setting_awake_switch"
                    )
                }

                TvSettingsPage.QUALITY -> {
                    playerState.availableQualities.forEach { q ->
                        TvChoiceRow(
                            title = q.label,
                            subtitle = when {
                                q.isAuto && playerState.videoHeight > 0 -> "Current live resolution: ${playerState.videoWidth}×${playerState.videoHeight}"
                                q.isAudioOnly -> "Save data — stream audio without video"
                                else -> null
                            },
                            selected = playerState.selectedQuality.id == q.id,
                            onClick = {
                                onSelectQuality(q)
                                page = TvSettingsPage.MAIN
                            },
                            testTag = "tv_quality_${q.id}"
                        )
                    }
                }

                TvSettingsPage.SPEED -> {
                    speedChoices.forEach { spd ->
                        TvChoiceRow(
                            title = if (spd == 1.0f) "Normal (1.0x)" else "${spd}x",
                            subtitle = null,
                            selected = playerState.playbackSpeed == spd,
                            onClick = {
                                onSelectSpeed(spd)
                                page = TvSettingsPage.MAIN
                            },
                            testTag = "tv_speed_$spd"
                        )
                    }
                }

                TvSettingsPage.ASPECT -> {
                    TvAspectMode.entries.forEach { mode ->
                        TvChoiceRow(
                            title = mode.label,
                            subtitle = when (mode) {
                                TvAspectMode.FIT -> "Show full TV frame without cropping"
                                TvAspectMode.FILL -> "Edge-to-edge full screen crop"
                                TvAspectMode.ZOOM -> "Zoom into widescreen center"
                            },
                            selected = playerState.aspectMode == mode,
                            onClick = {
                                onSelectAspect(mode)
                                page = TvSettingsPage.MAIN
                            },
                            testTag = "tv_aspect_${mode.name.lowercase()}"
                        )
                    }
                }

                TvSettingsPage.AUDIO -> {
                    if (playerState.availableAudioTracks.isEmpty()) {
                        Text(
                            text = "This channel only provides a single default audio stream.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.padding(vertical = 18.dp)
                        )
                    } else {
                        playerState.availableAudioTracks.forEach { track ->
                            TvChoiceRow(
                                title = track.label,
                                subtitle = track.language?.uppercase(),
                                selected = track.isSelected,
                                onClick = {
                                    onSelectAudio(track)
                                    page = TvSettingsPage.MAIN
                                },
                                testTag = "tv_audio_${track.id}"
                            )
                        }
                    }
                }

                TvSettingsPage.CAPTIONS -> {
                    TvChoiceRow(
                        title = "Off",
                        subtitle = null,
                        selected = !playerState.subtitlesEnabled,
                        onClick = {
                            onSelectSubtitle(null)
                            page = TvSettingsPage.MAIN
                        },
                        testTag = "tv_cc_off"
                    )
                    if (playerState.availableSubtitleTracks.isEmpty()) {
                        Text(
                            text = "No closed captions embedded in this live broadcast.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
                        )
                    } else {
                        playerState.availableSubtitleTracks.forEach { sub ->
                            TvChoiceRow(
                                title = sub.label,
                                subtitle = sub.language?.uppercase(),
                                selected = sub.isSelected,
                                onClick = {
                                    onSelectSubtitle(sub)
                                    page = TvSettingsPage.MAIN
                                },
                                testTag = "tv_cc_${sub.id}"
                            )
                        }
                    }
                }

                TvSettingsPage.BUFFER -> {
                    TvBufferMode.entries.forEach { mode ->
                        TvChoiceRow(
                            title = mode.label,
                            subtitle = mode.subtitle,
                            selected = playerState.bufferMode == mode,
                            onClick = {
                                onSelectBuffer(mode)
                                page = TvSettingsPage.MAIN
                            },
                            testTag = "tv_buffer_${mode.name.lowercase()}"
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TvSettingRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.65f)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.45f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun TvSettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 6.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = Color.White)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = EmeraldPulse
            )
        )
    }
}

@Composable
private fun TvChoiceRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) EmeraldPulse.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selected) {
            Icon(Icons.Filled.Check, contentDescription = "Selected", tint = EmeraldPulse, modifier = Modifier.size(20.dp))
        } else {
            Spacer(modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (selected) EmeraldPulse else Color.White
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }
        }
    }
}
