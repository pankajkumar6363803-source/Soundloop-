package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AudioOutputPrecision
import com.example.data.model.SoundLoopPreferences
import com.example.data.model.Track
import com.example.player.AudioOutputDeviceState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioOutputBottomSheet(
    prefs: SoundLoopPreferences,
    deviceState: AudioOutputDeviceState,
    currentTrack: Track?,
    onDismiss: () -> Unit,
    onInAppVolumeControlChange: (Boolean) -> Unit,
    onVideoInMiniPlayerChange: (Boolean) -> Unit,
    onSelectOutputPrecision: (AudioOutputPrecision) -> Unit,
    onPreferUsbDacChange: (Boolean) -> Unit,
    onBitPerfectOutputChange: (Boolean) -> Unit,
    onAllowDacsWithoutVolCtrlChange: (Boolean) -> Unit,
    onConvertLowerSpecDacsChange: (Boolean) -> Unit,
    onLoudnessNormalizationChange: (Boolean) -> Unit,
    onOpenEqualizer: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF141517),
        contentColor = Color.White,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .testTag("audio_output_sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with circular back button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.09f),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("audio_output_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Close Audio Output",
                                tint = Color.White
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Audio Output",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "${deviceState.activeDeviceName} • ${prefs.outputPrecision.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.62f)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.1f),
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = {
                            onDismiss()
                            onOpenEqualizer()
                        },
                        modifier = Modifier.testTag("audio_output_open_eq_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Open Studio Equalizer",
                            tint = Color.White
                        )
                    }
                }
            }

            // In-app volume
            AudioOutputToggleRow(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                title = "In-app volume",
                subtitle = "The volume bar sets SoundLoop's own level within your device's media volume, which it leaves alone.",
                checked = prefs.inAppVolumeControl,
                onCheckedChange = onInAppVolumeControlChange,
                testTag = "audio_output_in_app_vol_switch"
            )

            // Video in mini player
            AudioOutputToggleRow(
                icon = Icons.Filled.PictureInPictureAlt,
                title = "Video in mini player",
                subtitle = "Play a music video in the mini player at its lowest quality, to save data and battery.",
                checked = prefs.videoInMiniPlayer,
                onCheckedChange = onVideoInMiniPlayerChange,
                testTag = "audio_output_mini_video_switch"
            )

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            // Output precision telemetry & segmented control
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(24.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Output precision",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = "AudioTrack · ${deviceState.activeDeviceName} · ${deviceState.sampleRateKhzFormatted} · ${prefs.outputPrecision.shortBadge}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }
                }

                // Segmented pill selector (16-bit PCM | 24-bit | 32-bit float)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AudioOutputPrecision.entries.forEach { precision ->
                            val selected = prefs.outputPrecision == precision
                            val bg by animateColorAsState(
                                targetValue = if (selected) Color.White else Color.Transparent,
                                label = "precision_pill_bg"
                            )
                            val fg by animateColorAsState(
                                targetValue = if (selected) Color(0xFF111214) else Color.White.copy(alpha = 0.72f),
                                label = "precision_pill_fg"
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bg)
                                    .clickable { onSelectOutputPrecision(precision) }
                                    .testTag("audio_precision_${precision.name.lowercase()}")
                            ) {
                                Text(
                                    text = precision.shortBadge,
                                    color = fg,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Prefer USB DAC + CONNECTED status pill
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
                    Text(
                        text = "Prefer USB DAC",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (deviceState.isUsbDacConnected) {
                            Color(0xFF22C55E).copy(alpha = 0.18f)
                        } else {
                            Color.White.copy(alpha = 0.10f)
                        },
                        modifier = Modifier.border(
                            width = 0.8.dp,
                            color = if (deviceState.isUsbDacConnected) {
                                Color(0xFF4ADE80).copy(alpha = 0.55f)
                            } else {
                                Color.White.copy(alpha = 0.18f)
                            },
                            shape = RoundedCornerShape(8.dp)
                        )
                    ) {
                        Text(
                            text = if (deviceState.isUsbDacConnected) "CONNECTED" else "NOT CONNECTED",
                            color = if (deviceState.isUsbDacConnected) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.68f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Switch(
                    checked = prefs.preferUsbDac,
                    onCheckedChange = onPreferUsbDacChange,
                    colors = appleStyleSwitchColors(),
                    modifier = Modifier.testTag("audio_output_prefer_usb_dac_switch")
                )
            }

            // Bit-perfect output diagnostic card
            val isLocalOrLosslessSource = currentTrack?.let {
                val u = (it.localFilePath ?: it.streamUrl).lowercase()
                u.endsWith(".flac") || u.endsWith(".wav") || u.endsWith(".alac") || it.isLocalImport
            } == true
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.05f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onBitPerfectOutputChange(!prefs.bitPerfectOutput) }
                    .testTag("audio_output_bit_perfect_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = if (deviceState.isUsbDacConnected) Icons.Filled.Usb else Icons.Filled.Headphones,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(22.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Bit-perfect output",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = if (isLocalOrLosslessSource) {
                                "Lossless source active (${prefs.outputPrecision.shortBadge}). Routed cleanly without system resampling when your DAC supports it."
                            } else {
                                "This track is a streamed source, so it plays at ${prefs.outputPrecision.shortBadge}. Lossless tracks (FLAC, local files) go bit-perfect."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                        Text(
                            text = if (deviceState.isUsbDacConnected) {
                                "USB DAC (direct driver) • ${deviceState.usbDacName ?: "External DAC"}"
                            } else {
                                "${deviceState.routeTypeLabel} • Ready for Hi-Res USB DAC"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.90f)
                        )
                    }
                    Switch(
                        checked = prefs.bitPerfectOutput,
                        onCheckedChange = onBitPerfectOutputChange,
                        colors = appleStyleSwitchColors(),
                        modifier = Modifier.testTag("audio_output_bit_perfect_switch")
                    )
                }
            }

            // Allow DACs without volume control
            AudioOutputToggleRow(
                icon = null,
                title = "Allow DACs without volume control",
                subtitle = "Otherwise such a DAC plays through normal output.",
                checked = prefs.allowDacsWithoutVolumeControl,
                onCheckedChange = onAllowDacsWithoutVolCtrlChange,
                testTag = "audio_output_dac_no_vol_switch"
            )

            // Convert for lower-spec DACs
            AudioOutputToggleRow(
                icon = null,
                title = "Convert for lower-spec DACs",
                subtitle = "Converts tracks above your DAC's limit to its highest format. Tracks may take longer to start and won't be bit-perfect to the original.",
                checked = prefs.convertLowerSpecDacs,
                onCheckedChange = onConvertLowerSpecDacsChange,
                testTag = "audio_output_convert_dac_switch"
            )

            // Loudness normalization
            AudioOutputToggleRow(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                title = "Loudness normalization",
                subtitle = "Levels every track to the same perceived loudness.",
                checked = prefs.volumeLevelingEnabled,
                onCheckedChange = onLoudnessNormalizationChange,
                testTag = "audio_output_loudness_norm_switch"
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AudioOutputToggleRow(
    icon: ImageVector?,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.88f),
                modifier = Modifier.size(22.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.62f)
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = appleStyleSwitchColors(),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun appleStyleSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = Color(0xFF141517),
    checkedTrackColor = Color.White,
    uncheckedThumbColor = Color.White.copy(alpha = 0.8f),
    uncheckedTrackColor = Color.White.copy(alpha = 0.16f),
    uncheckedBorderColor = Color.Transparent
)
