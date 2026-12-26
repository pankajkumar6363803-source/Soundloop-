package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.SpatialAudioOff
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AudioQuality
import com.example.data.model.EqualizerPreset
import com.example.ui.SoundLoopUiState
import com.example.ui.components.EchoBorderSubtle
import com.example.ui.components.EchoCardBg
import com.example.ui.components.EchoMutedText
import com.example.ui.components.EchoTileBg
import com.example.ui.components.EqualizerCurveCanvas
import com.example.ui.components.ProUnlockedBadge
import com.example.ui.theme.AmberPro
import com.example.ui.theme.CoralHeart
import com.example.ui.theme.CyanWave
import com.example.ui.theme.EmeraldPulse

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
    state: SoundLoopUiState,
    onOpenEqualizer: () -> Unit,
    onToggleEq: (Boolean) -> Unit,
    onSelectEqPreset: (EqualizerPreset) -> Unit,
    onSelectQuality: (AudioQuality) -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onReverbPresetChange: (Int) -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOfflineModeChange: (Boolean) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onDarkThemeChange: (Boolean) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onFrostedGlassChange: (Boolean) -> Unit,
    onHiResClarityChange: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onLofiFilterChange: (Boolean) -> Unit = {},
    onSpatial8dChange: (Boolean) -> Unit = {},
    onNeuralHarmonicEnhancerChange: (Boolean) -> Unit = {},
    onSolfeggio432HzChange: (Boolean) -> Unit = {},
    onMonoDownmixChange: (Boolean) -> Unit = {},
    onPreampGainChange: (Int) -> Unit = {},
    onChannelBalanceChange: (Float) -> Unit = {},
    onOpenStats: () -> Unit = {},
    onOpenPomodoro: () -> Unit = {},
    onOpenAudioOutput: () -> Unit = {},
    audioOutputDeviceName: String = "This phone",
    modifier: Modifier = Modifier
) {
    val prefs = state.preferences
    val glassEnabled = prefs.frostedGlassEnabled
    val isDark = MaterialTheme.colorScheme.background.red < 0.25f
    val primaryText = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
    val secondaryText = if (isDark) EchoMutedText else MaterialTheme.colorScheme.onSurfaceVariant
    val cardBg = if (isDark) EchoCardBg else MaterialTheme.colorScheme.surfaceVariant
    val cardBorder = if (isDark) EchoBorderSubtle else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(if (isDark) Color.Black else MaterialTheme.colorScheme.background)
            .testTag("studio_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Studio",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = primaryText
                )
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("studio_settings_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Open All Settings",
                        tint = primaryText,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Studio Showcase Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = EmeraldPulse)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "SoundLoop Audio Studio",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = primaryText
                            )
                        }
                        ProUnlockedBadge("HD")
                    }

                    Text(
                        text = "Customize equalizer, audio quality, reverb presets, and theme options.",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryText
                    )

                    val proPerks = listOf(
                        "Full Original Tracks",
                        "320kbps & FLAC",
                        "24×7 Live FM",
                        "Synced Lyrics",
                        "Fast Streaming",
                        "5-Band EQ & Pitch"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        proPerks.forEach { perk ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isDark) EchoTileBg else MaterialTheme.colorScheme.surface
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldPulse,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(perk, style = MaterialTheme.typography.labelSmall, color = primaryText)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Hi-Res 24-bit / 32-bit Float & USB DAC Audio Output Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, EmeraldPulse.copy(alpha = 0.40f), RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenAudioOutput)
                    .testTag("studio_audio_output_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).padding(end = 12.dp)
                    ) {
                        Icon(Icons.Filled.Headphones, contentDescription = null, tint = EmeraldPulse)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Audio Output · ${prefs.outputPrecision.shortBadge}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = primaryText
                            )
                            Text(
                                text = "$audioOutputDeviceName • Bit-perfect USB DAC & In-app volume",
                                style = MaterialTheme.typography.bodySmall,
                                color = secondaryText
                            )
                        }
                    }
                    ProUnlockedBadge(if (prefs.outputPrecision.bitDepth >= 24) "${prefs.outputPrecision.bitDepth}-BIT" else "16-BIT")
                }
            }
        }

        // Frosted Glass Toggle Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).padding(end = 12.dp)
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = EmeraldPulse)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Ambient Frosted Glass", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = primaryText)
                            Text(
                                text = if (glassEnabled) "Specular rims & ambient glow active" else "Pure matte AMOLED active",
                                style = MaterialTheme.typography.bodySmall,
                                color = secondaryText
                            )
                        }
                    }
                    Switch(
                        checked = glassEnabled,
                        onCheckedChange = onFrostedGlassChange,
                        modifier = Modifier.testTag("studio_frosted_glass_switch")
                    )
                }
            }
        }

        // 5-Band Equalizer & Spatial FX Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Equalizer, contentDescription = null, tint = EmeraldPulse)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("5-Band Equalizer & FX", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = primaryText)
                                Text(
                                    text = if (prefs.equalizerEnabled) "${prefs.eqPreset.displayName} • Bass ${prefs.bassBoostStrength / 10}%" else "Bypassed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = secondaryText
                                )
                            }
                        }
                        Switch(
                            checked = prefs.equalizerEnabled,
                            onCheckedChange = onToggleEq
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    EqualizerCurveCanvas(
                        bandLevelsDb = prefs.eqBandLevelsDb,
                        accentColor = if (prefs.equalizerEnabled) EmeraldPulse else secondaryText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EqualizerPreset.entries.filter { it != EqualizerPreset.CUSTOM }.forEach { preset ->
                            FilterChip(
                                selected = prefs.eqPreset == preset,
                                onClick = { onSelectEqPreset(preset) },
                                label = { Text(preset.displayName) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onOpenEqualizer,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDark) Color.White else MaterialTheme.colorScheme.primary,
                            contentColor = if (isDark) Color.Black else Color.White
                        ),
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_open_eq_btn")
                    ) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Parametric Mixer", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Audio Quality Selector
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.HighQuality, contentDescription = null, tint = AmberPro)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Audio Quality", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = primaryText)
                    }

                    AudioQuality.entries.forEach { quality ->
                        val selected = prefs.audioQuality == quality
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) EmeraldPulse.copy(alpha = 0.14f) else if (isDark) EchoTileBg else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (selected) 1.dp else 0.dp,
                                    color = if (selected) EmeraldPulse.copy(alpha = 0.45f) else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectQuality(quality) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = quality.label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) EmeraldPulse else primaryText
                                    )
                                    Text(
                                        text = quality.bitrateInfo,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = secondaryText
                                    )
                                }
                                if (selected) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = EmeraldPulse)
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = cardBorder)
                    SettingSwitchRow(
                        title = "Hi-Res Studio Clarity Boost",
                        subtitle = "Crisp vocal mastering headroom & zero-clipping clarity",
                        checked = prefs.hiResClarityEnabled,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onCheckedChange = onHiResClarityChange
                    )
                }
            }
        }

        // Crossfade, Speed & Sleep Timer
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Playback & Mixing", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = primaryText)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Crossfade Transitions", style = MaterialTheme.typography.bodyMedium, color = primaryText)
                        Text("${prefs.crossfadeSeconds}s", style = MaterialTheme.typography.labelMedium, color = EmeraldPulse)
                    }
                    Slider(
                        value = prefs.crossfadeSeconds.toFloat(),
                        onValueChange = { onCrossfadeChange(it.toInt()) },
                        valueRange = 0f..12f,
                        colors = SliderDefaults.colors(thumbColor = EmeraldPulse, activeTrackColor = EmeraldPulse)
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Default Playback Speed", style = MaterialTheme.typography.bodyMedium, color = primaryText)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { spd ->
                            FilterChip(
                                selected = prefs.playbackSpeed == spd,
                                onClick = { onSpeedChange(spd) },
                                label = { Text("${spd}x") }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Pitch Shift (Semitones)", style = MaterialTheme.typography.bodyMedium, color = primaryText)
                        Text(
                            text = "${if (prefs.pitchSemitones > 0) "+" else ""}${prefs.pitchSemitones.toInt()} st",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldPulse
                        )
                    }
                    Slider(
                        value = prefs.pitchSemitones,
                        onValueChange = { onPitchChange(kotlin.math.round(it)) },
                        valueRange = -6f..6f,
                        steps = 11,
                        colors = SliderDefaults.colors(thumbColor = EmeraldPulse, activeTrackColor = EmeraldPulse)
                    )

                    Text("Spatial Reverb Stage", style = MaterialTheme.typography.bodyMedium, color = primaryText)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Off", "Small Room", "Med Hall", "Large Hall", "Studio Plate").forEachIndexed { idx, label ->
                            FilterChip(
                                selected = prefs.reverbPreset == idx,
                                onClick = { onReverbPresetChange(idx) },
                                label = { Text(label) }
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = cardBorder)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenSleepTimer)
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Bedtime, contentDescription = null, tint = AmberPro)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Sleep Timer", style = MaterialTheme.typography.titleSmall, color = primaryText)
                                Text(
                                    text = when {
                                        state.playback.stopAfterSongsRemaining != null -> "Stops after ${state.playback.stopAfterSongsRemaining} song(s)"
                                        state.playback.sleepAtEndOfTrack -> "Stops after current track"
                                        else -> "Tap to configure timer"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = secondaryText
                                )
                            }
                        }
                        Text("Configure", style = MaterialTheme.typography.labelMedium, color = EmeraldPulse)
                    }
                }
            }
        }

        // Studio Spatial DSP, 8D Orbital, Lo-Fi & Power Tools
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.SpatialAudioOff, contentDescription = null, tint = EmeraldPulse)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Spatial 8D, Stereo & Lo-Fi Mastering", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = primaryText)
                    }

                    SettingSwitchRow(
                        title = "8D Surround",
                        subtitle = "Circular stereo panning effect",
                        checked = prefs.spatial8dEnabled,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onCheckedChange = onSpatial8dChange
                    )
                    SettingSwitchRow(
                        title = "Warm Harmonic Clarity",
                        subtitle = "Brings out detail and warmth in compressed tracks",
                        checked = prefs.neuralHarmonicEnhancer,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onCheckedChange = onNeuralHarmonicEnhancerChange
                    )
                    SettingSwitchRow(
                        title = "432 Hz Tuning",
                        subtitle = "Subtle warm acoustic pitch shift",
                        checked = prefs.solfeggio432Hz,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onCheckedChange = onSolfeggio432HzChange
                    )
                    SettingSwitchRow(
                        title = "Warm Lo-Fi Tape Filter",
                        subtitle = "Vinyl analog warmth & soft lowpass highs",
                        checked = prefs.lofiFilterEnabled,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onCheckedChange = onLofiFilterChange
                    )
                    SettingSwitchRow(
                        title = "Mono Downmix",
                        subtitle = "Combine Left & Right channels for single earbud",
                        checked = prefs.monoDownmixEnabled,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onCheckedChange = onMonoDownmixChange
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Preamp Gain Boost", style = MaterialTheme.typography.bodyMedium, color = primaryText)
                        Text(
                            text = "+${prefs.preampGainMb / 100} dB",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldPulse
                        )
                    }
                    Slider(
                        value = prefs.preampGainMb.toFloat(),
                        onValueChange = { onPreampGainChange(it.toInt()) },
                        valueRange = 0f..1200f,
                        colors = SliderDefaults.colors(thumbColor = EmeraldPulse, activeTrackColor = EmeraldPulse)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("L / R Stereo Balance", style = MaterialTheme.typography.bodyMedium, color = primaryText)
                        val balText = when {
                            prefs.channelBalance < -0.08f -> "L ${(-prefs.channelBalance * 100).toInt()}%"
                            prefs.channelBalance > 0.08f -> "R ${(prefs.channelBalance * 100).toInt()}%"
                            else -> "Center"
                        }
                        Text(balText, style = MaterialTheme.typography.labelMedium, color = EmeraldPulse)
                    }
                    Slider(
                        value = prefs.channelBalance,
                        onValueChange = onChannelBalanceChange,
                        valueRange = -1f..1f,
                        colors = SliderDefaults.colors(thumbColor = EmeraldPulse, activeTrackColor = EmeraldPulse)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenStats,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).testTag("studio_wrapped_btn")
                        ) {
                            Icon(Icons.Filled.Analytics, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Wrapped Stats", color = primaryText, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenPomodoro,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).testTag("studio_pomodoro_btn")
                        ) {
                            Icon(Icons.Filled.Timer, contentDescription = null, tint = CyanWave, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Focus Timer", color = primaryText, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Offline & Appearance Settings
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Offline & Appearance", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = primaryText)

                    SettingSwitchRow(
                        title = "Offline Mode",
                        subtitle = "Only show & play downloaded and local tracks",
                        checked = prefs.offlineMode,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onCheckedChange = onOfflineModeChange
                    )
                    SettingSwitchRow(
                        title = "Wi-Fi Only Downloads",
                        subtitle = "Save mobile data for large FLAC files",
                        checked = prefs.wifiOnlyDownload,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onCheckedChange = onWifiOnlyChange
                    )
                    SettingSwitchRow(
                        title = "Obsidian Dark Studio",
                        subtitle = "Deep midnight theme for AMOLED & low light",
                        checked = prefs.darkTheme,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onCheckedChange = onDarkThemeChange
                    )
                    SettingSwitchRow(
                        title = "Material You Dynamic Color",
                        subtitle = "Adapt accents to system wallpaper (Android 12+)",
                        checked = prefs.dynamicColor,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onCheckedChange = onDynamicColorChange
                    )
                }
            }
        }

        // Aesthetic Developer Signature
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardBg)
                    .border(1.dp, cardBorder, RoundedCornerShape(18.dp))
                    .padding(horizontal = 18.dp, vertical = 18.dp)
                    .testTag("studio_developed_by_pankaj")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "SOUNDLOOP MASTERING STUDIO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 2.2.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = secondaryText
                    )
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    color = secondaryText,
                                    fontSize = 15.sp,
                                    letterSpacing = 1.2.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            ) {
                                append("Developed by ")
                            }
                            withStyle(
                                SpanStyle(
                                    brush = Brush.horizontalGradient(
                                        listOf(EmeraldPulse, CyanWave, AmberPro)
                                    ),
                                    fontSize = 23.sp,
                                    fontFamily = FontFamily.Serif,
                                    fontStyle = FontStyle.Italic,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            ) {
                                append("Pankaj")
                            }
                            withStyle(
                                SpanStyle(
                                    color = CoralHeart,
                                    fontSize = 20.sp
                                )
                            ) {
                                append("❤️")
                            }
                        },
                        textAlign = TextAlign.Center
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = AmberPro,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "SoundLoop Studio",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    primaryText: Color,
    secondaryText: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = primaryText)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = secondaryText)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
