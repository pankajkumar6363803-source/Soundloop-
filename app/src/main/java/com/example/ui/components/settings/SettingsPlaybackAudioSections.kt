package com.example.ui.components.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SpatialAudioOff
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AudioQuality
import com.example.data.model.CrossfadeCurve
import com.example.data.model.EqualizerPreset
import com.example.data.model.LimiterPreset
import com.example.data.model.PlaybackSmoothnessMode
import com.example.data.model.SoundLoopPreferences
import com.example.data.model.SoundProfile
import com.example.player.PlayerPlaybackState
import com.example.ui.components.formatTimeMs
import com.example.ui.theme.AmberPro
import com.example.ui.theme.CyanWave
import com.example.ui.theme.EmeraldPulse
import kotlin.math.roundToInt

@Composable
fun SettingsStreamingQualitySection(
    prefs: SoundLoopPreferences,
    glassEnabled: Boolean,
    onSelectQuality: (AudioQuality) -> Unit,
    onSelectSmoothnessMode: (PlaybackSmoothnessMode) -> Unit,
    onHiResClarityChange: (Boolean) -> Unit
) {
    SettingsSectionCard(glassEnabled = glassEnabled, accentColor = AmberPro) {
        SettingsHeaderRow(
            icon = Icons.Filled.HighQuality,
            title = "Streaming & Audio Quality",
            tint = AmberPro,
            badge = prefs.audioQuality.badge
        )
        Spacer(modifier = Modifier.height(8.dp))
        AudioQuality.entries.forEach { quality ->
            val selected = prefs.audioQuality == quality
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) EmeraldPulse.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectQuality(quality) }
                    .testTag("settings_quality_${quality.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = quality.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) EmeraldPulse else MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = quality.bitrateInfo,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (selected) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = EmeraldPulse)
                    }
                }
            }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
        SettingsHeaderRow(
            icon = Icons.Filled.Waves,
            title = "Playback Buffering Shield",
            tint = CyanWave
        )
        Spacer(modifier = Modifier.height(6.dp))
        PlaybackSmoothnessMode.entries.forEach { mode ->
            val selected = prefs.smoothnessMode == mode
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) CyanWave.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectSmoothnessMode(mode) }
                    .testTag("settings_smoothness_${mode.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = mode.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) CyanWave else MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = mode.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (selected) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = CyanWave)
                    }
                }
            }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        SettingsToggleRow(
            icon = Icons.Filled.GraphicEq,
            title = "Hi-Res Studio Clarity Boost",
            subtitle = "Crisp vocal mastering & zero-clipping loudness headroom",
            checked = prefs.hiResClarityEnabled,
            onCheckedChange = onHiResClarityChange,
            testTag = "settings_hires_clarity_switch",
            tint = AmberPro
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSoundDspSection(
    prefs: SoundLoopPreferences,
    glassEnabled: Boolean,
    onSelectSoundProfile: (SoundProfile) -> Unit,
    onSelectLimiterPreset: (LimiterPreset) -> Unit,
    onToggleEq: (Boolean) -> Unit,
    onSelectEqPreset: (EqualizerPreset) -> Unit,
    onPreampGainChange: (Int) -> Unit,
    onChangeBassBoost: (Int) -> Unit,
    onChangeVirtualizer: (Int) -> Unit,
    onReverbPresetChange: (Int) -> Unit,
    onOpenFullEqualizer: () -> Unit,
    onDismiss: () -> Unit
) {
    SettingsSectionCard(glassEnabled = glassEnabled, accentColor = EmeraldPulse) {
        SettingsHeaderRow(
            icon = Icons.Filled.Tune,
            title = "Pro Sound Signatures (1-Tap Tone)",
            tint = EmeraldPulse,
            badge = "13 EQ Presets"
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = prefs.soundProfile.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SoundProfile.entries.forEach { profile ->
                FilterChip(
                    selected = prefs.soundProfile == profile,
                    onClick = { onSelectSoundProfile(profile) },
                    label = { Text(profile.title) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldPulse,
                        selectedLabelColor = Color(0xFF002116)
                    ),
                    modifier = Modifier.testTag("settings_sound_profile_${profile.name.lowercase()}")
                )
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Equalizer, contentDescription = null, tint = EmeraldPulse)
                Spacer(modifier = Modifier.width(8.dp))
                Text("5-Band Equalizer & Spatial FX", style = MaterialTheme.typography.titleMedium)
            }
            Switch(
                checked = prefs.equalizerEnabled,
                onCheckedChange = onToggleEq,
                modifier = Modifier.testTag("settings_eq_switch")
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EqualizerPreset.entries.filter { it != EqualizerPreset.CUSTOM }.forEach { preset ->
                FilterChip(
                    selected = prefs.eqPreset == preset,
                    onClick = { onSelectEqPreset(preset) },
                    label = { Text(preset.displayName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldPulse,
                        selectedLabelColor = Color(0xFF002116)
                    ),
                    modifier = Modifier.testTag("settings_eq_preset_${preset.name.lowercase()}")
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        SettingsSliderRow(
            title = "Studio Preamp Gain",
            valueLabel = "+${prefs.preampGainMb / 100f} dB",
            value = prefs.preampGainMb.toFloat(),
            valueRange = 0f..1000f,
            accentColor = AmberPro,
            onValueChange = { onPreampGainChange(it.roundToInt()) }
        )
        SettingsSliderRow(
            title = "Deep Bass Boost",
            valueLabel = "${prefs.bassBoostStrength / 10}%",
            value = prefs.bassBoostStrength.toFloat(),
            valueRange = 0f..1000f,
            accentColor = EmeraldPulse,
            onValueChange = { onChangeBassBoost(it.roundToInt()) }
        )
        SettingsSliderRow(
            title = "3D Spatial Virtualizer",
            valueLabel = "${prefs.virtualizerStrength / 10}%",
            value = prefs.virtualizerStrength.toFloat(),
            valueRange = 0f..1000f,
            accentColor = CyanWave,
            onValueChange = { onChangeVirtualizer(it.roundToInt()) }
        )
        SettingsChoiceChipsRow(
            title = "Spatial Reverb Stage",
            options = listOf("Off", "Small Room", "Med Hall", "Large Hall", "Studio Plate")
                .mapIndexed { idx, label -> idx to label },
            selected = prefs.reverbPreset,
            accentColor = CyanWave,
            onSelect = onReverbPresetChange,
            tagPrefix = "reverb"
        )
        Spacer(modifier = Modifier.height(4.dp))
        SettingsChoiceChipsRow(
            title = "Dynamics Limiter Curve",
            options = LimiterPreset.entries.map { it to it.title },
            selected = prefs.limiterPreset,
            accentColor = AmberPro,
            onSelect = onSelectLimiterPreset,
            tagPrefix = "limiter"
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                onDismiss()
                onOpenFullEqualizer()
            },
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_open_mixer_btn")
        ) {
            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = Color(0xFF002116))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Open 5-Band Parametric Mixer", color = Color(0xFF002116), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SettingsAudioChannelRemixSection(
    prefs: SoundLoopPreferences,
    glassEnabled: Boolean,
    onChannelBalanceChange: (Float) -> Unit,
    onMonoDownmixChange: (Boolean) -> Unit,
    onSpatial8dChange: (Boolean) -> Unit,
    onNeuralHarmonicEnhancerChange: (Boolean) -> Unit = {},
    onSolfeggio432HzChange: (Boolean) -> Unit = {},
    onToggleNightcore: (Boolean) -> Unit,
    onToggleSlowedReverb: (Boolean) -> Unit,
    onLofiFilterChange: (Boolean) -> Unit,
    onPreservePitchChange: (Boolean) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit
) {
    SettingsSectionCard(glassEnabled = glassEnabled, accentColor = CyanWave) {
        SettingsHeaderRow(
            icon = Icons.Filled.SurroundSound,
            title = "Stereo, 8D Spatial & Real-Time Remix",
            tint = CyanWave,
            badge = "PCM DSP"
        )
        Spacer(modifier = Modifier.height(8.dp))

        val balPct = (prefs.channelBalance * 100).roundToInt()
        val balText = when {
            balPct < -4 -> "Left ${-balPct}%"
            balPct > 4 -> "Right +$balPct%"
            else -> "Center (L=R)"
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("L / R Stereo Channel Balance", style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(balText, style = MaterialTheme.typography.labelMedium, color = CyanWave)
                if (balPct != 0) {
                    TextButton(onClick = { onChannelBalanceChange(0f) }) {
                        Text("Center", color = EmeraldPulse)
                    }
                }
            }
        }
        Slider(
            value = prefs.channelBalance,
            onValueChange = onChannelBalanceChange,
            valueRange = -1f..1f,
            colors = SliderDefaults.colors(thumbColor = CyanWave, activeTrackColor = CyanWave),
            modifier = Modifier.testTag("settings_channel_balance_slider")
        )

        SettingsToggleRow(
            icon = Icons.Filled.Headphones,
            title = "Mono Audio Downmix",
            subtitle = "Merge Left & Right evenly for single-earbud listening",
            checked = prefs.monoDownmixEnabled,
            onCheckedChange = onMonoDownmixChange,
            testTag = "settings_mono_switch",
            tint = CyanWave
        )
        SettingsToggleRow(
            icon = Icons.Filled.SpatialAudioOff,
            title = "8D Orbital Moving Headphone Audio",
            subtitle = "Real-time smooth Left-to-Right panning around your head",
            checked = prefs.spatial8dEnabled,
            onCheckedChange = onSpatial8dChange,
            testTag = "settings_spatial_8d_switch",
            tint = CyanWave
        )
        SettingsToggleRow(
            icon = Icons.Filled.GraphicEq,
            title = "Warm Harmonic Clarity",
            subtitle = "Adds gentle clarity and warmth to compressed audio",
            checked = prefs.neuralHarmonicEnhancer,
            onCheckedChange = onNeuralHarmonicEnhancerChange,
            testTag = "settings_neural_enhancer_switch",
            tint = EmeraldPulse
        )
        SettingsToggleRow(
            icon = Icons.Filled.Waves,
            title = "432 Hz Tuning",
            subtitle = "Subtle warm acoustic pitch shift",
            checked = prefs.solfeggio432Hz,
            onCheckedChange = onSolfeggio432HzChange,
            testTag = "settings_solfeggio_432_switch",
            tint = AmberPro
        )
        SettingsToggleRow(
            icon = Icons.Filled.Speed,
            title = "⚡ Nightcore FX (1.25x Tempo + 2st Pitch)",
            subtitle = "High-energy anime/EDM vocal speed & pitch boost",
            checked = prefs.nightcoreEnabled,
            onCheckedChange = onToggleNightcore,
            testTag = "settings_nightcore_switch",
            tint = EmeraldPulse
        )
        SettingsToggleRow(
            icon = Icons.Filled.Waves,
            title = "🌧️ Slowed + Reverb (0.85x + Hall Space)",
            subtitle = "Deep atmospheric late-night reverb feel",
            checked = prefs.slowedReverbEnabled,
            onCheckedChange = onToggleSlowedReverb,
            testTag = "settings_slowed_reverb_switch",
            tint = CyanWave
        )
        SettingsToggleRow(
            icon = Icons.Filled.MusicNote,
            title = "☕ Warm Lo-Fi Cassette Tape Filter",
            subtitle = "Softened treble & warm analog mid-range glow",
            checked = prefs.lofiFilterEnabled,
            onCheckedChange = onLofiFilterChange,
            testTag = "settings_lofi_filter_switch",
            tint = AmberPro
        )
        SettingsToggleRow(
            icon = Icons.Filled.Tune,
            title = "Preserve Original Vocal Pitch on Speed Change",
            subtitle = "Turn OFF for classic vinyl-style speed+pitch linking",
            checked = prefs.preservePitchEnabled,
            onCheckedChange = onPreservePitchChange,
            testTag = "settings_preserve_pitch_switch",
            tint = EmeraldPulse
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Playback Speed (${String.format("%.2fx", prefs.playbackSpeed)})", style = MaterialTheme.typography.bodyMedium)
            if (prefs.playbackSpeed != 1.0f) {
                TextButton(onClick = { onSpeedChange(1.0f) }) {
                    Text("Reset 1.0x", color = CyanWave)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                FilterChip(
                    selected = kotlin.math.abs(prefs.playbackSpeed - spd) < 0.02f,
                    onClick = { onSpeedChange(spd) },
                    label = { Text("${spd}x") }
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Pitch Shift (${if (prefs.pitchSemitones > 0) "+" else ""}${prefs.pitchSemitones.toInt()} st)",
                style = MaterialTheme.typography.bodyMedium
            )
            if (prefs.pitchSemitones != 0f) {
                TextButton(onClick = { onPitchChange(0f) }) {
                    Text("Reset 0 st", color = CyanWave)
                }
            }
        }
        Slider(
            value = prefs.pitchSemitones,
            onValueChange = { onPitchChange(kotlin.math.round(it)) },
            valueRange = -12f..12f,
            steps = 23,
            colors = SliderDefaults.colors(thumbColor = CyanWave, activeTrackColor = CyanWave)
        )
    }
}

@Composable
fun SettingsPlaybackBehaviorSection(
    prefs: SoundLoopPreferences,
    playback: PlayerPlaybackState,
    sleepTimerRemainingSec: Long?,
    glassEnabled: Boolean,
    onSoftFadeChange: (Boolean) -> Unit,
    onPlayPauseFadeMsChange: (Int) -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    onCrossfadeCurveChange: (CrossfadeCurve) -> Unit,
    onVolumeLevelingChange: (Boolean) -> Unit,
    onSkipSilenceChange: (Boolean) -> Unit,
    onMasterTrimChange: (Float) -> Unit,
    onGaplessChange: (Boolean) -> Unit,
    onHeadsetUnplugPauseChange: (Boolean) -> Unit,
    onAudioFocusLossPauseChange: (Boolean) -> Unit,
    onAutoPlayRelatedChange: (Boolean) -> Unit,
    onFadeOutOnSleepChange: (Boolean) -> Unit,
    onSeekStepSecondsChange: (Int) -> Unit,
    onReplayThresholdChange: (Int) -> Unit,
    onAutoResumeChange: (Boolean) -> Unit,
    onOpenSleepTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    SettingsSectionCard(glassEnabled = glassEnabled, accentColor = EmeraldPulse) {
        SettingsHeaderRow(
            icon = Icons.Filled.PlayCircleOutline,
            title = "Playback Behavior & Transitions",
            tint = EmeraldPulse
        )
        Spacer(modifier = Modifier.height(6.dp))
        SettingsToggleRow(
            icon = Icons.Filled.Waves,
            title = "Smooth Start & Pause Fade",
            subtitle = "Silky fade-in/out on play, pause & track skip",
            checked = prefs.softFadeEnabled,
            onCheckedChange = onSoftFadeChange,
            testTag = "settings_soft_fade_switch"
        )
        if (prefs.softFadeEnabled) {
            SettingsSliderRow(
                title = "Fade Ramp Duration",
                valueLabel = "${prefs.playPauseFadeMs} ms",
                value = prefs.playPauseFadeMs.toFloat(),
                valueRange = 0f..800f,
                accentColor = EmeraldPulse,
                onValueChange = { onPlayPauseFadeMsChange(it.roundToInt()) }
            )
        }
        SettingsToggleRow(
            icon = Icons.AutoMirrored.Filled.VolumeUp,
            title = "Auto Volume Leveling & Limiter",
            subtitle = "Smooths loud peaks for balanced ear comfort",
            checked = prefs.volumeLevelingEnabled,
            onCheckedChange = onVolumeLevelingChange,
            testTag = "settings_volume_leveling_switch"
        )
        SettingsToggleRow(
            icon = Icons.Filled.Speed,
            title = "Trim Dead Silence",
            subtitle = "Skips quiet digital gaps automatically",
            checked = prefs.skipSilenceEnabled,
            onCheckedChange = onSkipSilenceChange,
            testTag = "settings_skip_silence_switch"
        )
        SettingsToggleRow(
            icon = Icons.AutoMirrored.Filled.QueueMusic,
            title = "Gapless Album Playback",
            subtitle = "Zero-pause transition on live & concept albums",
            checked = prefs.gaplessPlaybackEnabled,
            onCheckedChange = onGaplessChange,
            testTag = "settings_gapless_switch"
        )
        SettingsToggleRow(
            icon = Icons.Filled.BluetoothAudio,
            title = "Pause on Headset / Bluetooth Disconnect",
            subtitle = "Stops music immediately when earphones unplug",
            checked = prefs.pauseOnHeadsetUnplug,
            onCheckedChange = onHeadsetUnplugPauseChange,
            testTag = "settings_headset_pause_switch"
        )
        SettingsToggleRow(
            icon = Icons.Filled.Headphones,
            title = "Pause When Other Apps Play Audio",
            subtitle = "Smart Android AudioFocus handling for calls & reels",
            checked = prefs.pauseOnAudioFocusLoss,
            onCheckedChange = onAudioFocusLossPauseChange,
            testTag = "settings_audio_focus_switch"
        )
        SettingsToggleRow(
            icon = Icons.Filled.PlayCircleOutline,
            title = "Auto-Play Similar Songs After Queue Ends",
            subtitle = "Keeps matching genre radio going endlessly",
            checked = prefs.autoPlayRelatedEnabled,
            onCheckedChange = onAutoPlayRelatedChange,
            testTag = "settings_autoplay_related_switch"
        )
        SettingsToggleRow(
            icon = Icons.Filled.Bedtime,
            title = "Gentle Fade-Out on Sleep Timer",
            subtitle = "Gradually lowers volume over the last 8 seconds",
            checked = prefs.fadeOutOnSleepEnabled,
            onCheckedChange = onFadeOutOnSleepChange,
            testTag = "settings_sleep_fade_switch"
        )
        SettingsToggleRow(
            icon = Icons.Filled.Restore,
            title = "Auto-Restore Last Song & Timestamp",
            subtitle = "Resumes your last track ready-to-play on next open",
            checked = prefs.autoResumeLastTrack,
            onCheckedChange = onAutoResumeChange,
            testTag = "settings_auto_resume_switch"
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        SettingsSliderRow(
            title = "Master Output Headroom",
            valueLabel = "${(prefs.masterOutputTrim * 100).roundToInt()}%",
            value = prefs.masterOutputTrim,
            valueRange = 0.60f..1.0f,
            accentColor = CyanWave,
            onValueChange = onMasterTrimChange
        )
        SettingsSliderRow(
            title = "Crossfade Transitions",
            valueLabel = "${prefs.crossfadeSeconds}s",
            value = prefs.crossfadeSeconds.toFloat(),
            valueRange = 0f..12f,
            accentColor = EmeraldPulse,
            onValueChange = { onCrossfadeChange(it.roundToInt()) }
        )
        SettingsChoiceChipsRow(
            title = "Crossfade Fade Curve",
            options = CrossfadeCurve.entries.map { it to it.title },
            selected = prefs.crossfadeCurve,
            accentColor = EmeraldPulse,
            onSelect = onCrossfadeCurveChange,
            tagPrefix = "curve"
        )
        SettingsChoiceChipsRow(
            title = "Quick Seek Step (± Seconds)",
            options = listOf(5, 10, 15, 30).map { it to "${it}s" },
            selected = prefs.seekStepSeconds,
            accentColor = CyanWave,
            onSelect = onSeekStepSecondsChange,
            tagPrefix = "seekstep"
        )
        SettingsChoiceChipsRow(
            title = "Previous Button Restart Threshold",
            options = listOf(2, 4, 6, 10).map { it to "${it}s" },
            selected = prefs.replayThresholdSeconds,
            accentColor = AmberPro,
            onSelect = onReplayThresholdChange,
            tagPrefix = "replay"
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    onDismiss()
                    onOpenSleepTimer()
                }
                .padding(vertical = 8.dp)
                .testTag("settings_sleep_timer_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Bedtime, contentDescription = null, tint = AmberPro)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Sleep & Song-Count Timer", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = when {
                            sleepTimerRemainingSec != null ->
                                "Active: ${formatTimeMs(sleepTimerRemainingSec * 1000L)} left"
                            playback.stopAfterSongsRemaining != null ->
                                "Stops after ${playback.stopAfterSongsRemaining} song(s)"
                            playback.sleepAtEndOfTrack -> "Stops after current track"
                            else -> "Off"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text("Configure", style = MaterialTheme.typography.labelMedium, color = EmeraldPulse)
        }
    }
}
