package com.example.ui.components.settings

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brightness2
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.ViewCompact
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppAccentColor
import com.example.data.model.ArtworkCornerStyle
import com.example.data.model.LiveWallpaperTheme
import com.example.data.model.LyricsFontScale
import com.example.data.model.LyricsTextAlignment
import com.example.data.model.MiniPlayerProgressStyle
import com.example.data.model.PlayerDeckStyle
import com.example.data.model.SoundLoopPreferences
import com.example.data.model.VisualizerPattern
import com.example.ui.components.formatFileSize
import com.example.ui.theme.AmberPro
import com.example.ui.theme.CyanWave
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.ErrorRed

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAppearanceSection(
    prefs: SoundLoopPreferences,
    glassEnabled: Boolean,
    onSelectLiveWallpaper: (LiveWallpaperTheme) -> Unit,
    onSelectAccentColor: (AppAccentColor) -> Unit,
    onSelectPlayerDeckStyle: (PlayerDeckStyle) -> Unit,
    onSelectVisualizerPattern: (VisualizerPattern) -> Unit,
    onSelectArtworkCornerStyle: (ArtworkCornerStyle) -> Unit,
    onSelectMiniProgressStyle: (MiniPlayerProgressStyle) -> Unit,
    onAmoledPureBlackChange: (Boolean) -> Unit,
    onFrostedGlassChange: (Boolean) -> Unit,
    onDarkThemeChange: (Boolean) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onNowPlayingFrostedBackdropChange: (Boolean) -> Unit = {},
    onSongVideoModeAllowedChange: (Boolean) -> Unit = {}
) {
    SettingsSectionCard(glassEnabled = glassEnabled, accentColor = CyanWave) {
        SettingsHeaderRow(
            icon = Icons.Filled.Palette,
            title = "Live HD Wallpaper, Skins & Theme Studio",
            tint = CyanWave
        )
        Spacer(modifier = Modifier.height(6.dp))
        LiveWallpaperTheme.entries.forEach { theme ->
            val selected = prefs.liveWallpaperTheme == theme
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) CyanWave.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectLiveWallpaper(theme) }
                    .testTag("settings_wallpaper_${theme.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(theme.topColor, theme.bottomColor)))
                        )
                        Column {
                            Text(
                                text = theme.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) CyanWave else MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = theme.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (selected) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = "Active", tint = CyanWave)
                    }
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
        Text("Primary Accent Color", style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AppAccentColor.entries.forEach { accent ->
                FilterChip(
                    selected = prefs.accentColor == accent,
                    onClick = { onSelectAccentColor(accent) },
                    label = { Text(accent.title) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(accent.color)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.color.copy(alpha = 0.25f),
                        selectedLabelColor = accent.color
                    ),
                    modifier = Modifier.testTag("accent_${accent.name.lowercase()}")
                )
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
        Text("Player Screen Display Skin", style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(6.dp))
        PlayerDeckStyle.entries.forEach { style ->
            val selected = prefs.playerDeckStyle == style
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) prefs.accentColor.color.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectPlayerDeckStyle(style) }
                    .testTag("deck_style_${style.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = style.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) prefs.accentColor.color else MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = style.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (selected) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = prefs.accentColor.color)
                    }
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        SettingsChoiceChipsRow(
            title = "Audio Visualizer Pattern",
            options = VisualizerPattern.entries.map { it to it.title },
            selected = prefs.visualizerPattern,
            accentColor = prefs.accentColor.color,
            onSelect = onSelectVisualizerPattern,
            tagPrefix = "viz_pattern"
        )
        SettingsChoiceChipsRow(
            title = "Album Artwork Corner Style",
            options = ArtworkCornerStyle.entries.map { it to it.title },
            selected = prefs.artworkCornerStyle,
            accentColor = CyanWave,
            onSelect = onSelectArtworkCornerStyle,
            tagPrefix = "corner_style"
        )
        SettingsChoiceChipsRow(
            title = "Mini Player Progress Bar",
            options = MiniPlayerProgressStyle.entries.map { it to it.title },
            selected = prefs.miniPlayerProgressStyle,
            accentColor = EmeraldPulse,
            onSelect = onSelectMiniProgressStyle,
            tagPrefix = "mini_progress"
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        SettingsToggleRow(
            icon = Icons.Filled.AutoAwesome,
            title = "Frosted glass",
            subtitle = "Translucent surfaces and soft ambient glow",
            checked = prefs.frostedGlassEnabled,
            onCheckedChange = onFrostedGlassChange,
            testTag = "settings_glass_switch"
        )
        SettingsToggleRow(
            icon = Icons.Filled.AutoAwesome,
            title = "Player backdrop glow",
            subtitle = "Show soft color glow behind the album poster",
            checked = prefs.nowPlayingFrostedBackdrop,
            onCheckedChange = onNowPlayingFrostedBackdropChange,
            testTag = "settings_player_frosted_backdrop_switch",
            tint = CyanWave
        )
        SettingsToggleRow(
            icon = Icons.Filled.AutoAwesome,
            title = "Song videos in player",
            subtitle = "Show a video button inside Now Playing",
            checked = prefs.songVideoModeAllowed,
            onCheckedChange = onSongVideoModeAllowedChange,
            testTag = "settings_song_video_mode_switch",
            tint = EmeraldPulse
        )
        SettingsToggleRow(
            icon = Icons.Filled.Brightness2,
            title = "AMOLED Pure Black (#000000) Backdrop",
            subtitle = "Saves battery on OLED screens with ultra-high contrast",
            checked = prefs.amoledPureBlackBg,
            onCheckedChange = onAmoledPureBlackChange,
            testTag = "settings_amoled_switch",
            tint = AmberPro
        )
        SettingsToggleRow(
            icon = Icons.Filled.DarkMode,
            title = "Obsidian Dark Studio",
            subtitle = "Deep midnight theme for low-light listening",
            checked = prefs.darkTheme,
            onCheckedChange = onDarkThemeChange,
            testTag = "settings_dark_theme_switch"
        )
        SettingsToggleRow(
            icon = Icons.Filled.Palette,
            title = "Material You Dynamic Color",
            subtitle = "Adapt accents to system wallpaper (Android 12+)",
            checked = prefs.dynamicColor,
            onCheckedChange = onDynamicColorChange,
            testTag = "settings_dynamic_color_switch"
        )
    }
}

@Composable
fun SettingsGesturesLyricsSection(
    prefs: SoundLoopPreferences,
    glassEnabled: Boolean,
    onShakeToSkipChange: (Boolean) -> Unit,
    onShakeSensitivityChange: (Float) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onCarModeChange: (Boolean) -> Unit,
    onDoubleTapSeekChange: (Boolean) -> Unit,
    onSeekStepSecondsChange: (Int) -> Unit = {},
    onSwipeArtworkSkipChange: (Boolean) -> Unit,
    onShowSeekButtonsChange: (Boolean) -> Unit,
    onShowRemainingTimeChange: (Boolean) -> Unit,
    onHapticFeedbackChange: (Boolean) -> Unit,
    onLyricsFontScaleChange: (LyricsFontScale) -> Unit,
    onLyricsAlignmentChange: (LyricsTextAlignment) -> Unit,
    onLyricsAutoScrollChange: (Boolean) -> Unit,
    onAutoFetchLyricsChange: (Boolean) -> Unit
) {
    SettingsSectionCard(glassEnabled = glassEnabled, accentColor = AmberPro) {
        SettingsHeaderRow(
            icon = Icons.Filled.TouchApp,
            title = "Player Gestures, Hardware & Car Mode",
            tint = AmberPro
        )
        Spacer(modifier = Modifier.height(6.dp))
        SettingsToggleRow(
            icon = Icons.Filled.Vibration,
            title = "Shake Phone to Skip Next Song",
            subtitle = "Uses real motion accelerometer — zero extra permissions",
            checked = prefs.shakeToSkipEnabled,
            onCheckedChange = onShakeToSkipChange,
            testTag = "settings_shake_skip_switch",
            tint = AmberPro
        )
        if (prefs.shakeToSkipEnabled) {
            SettingsSliderRow(
                title = "Shake Trigger Sensitivity",
                valueLabel = "${String.format("%.1fx", prefs.shakeSensitivity)}",
                value = prefs.shakeSensitivity,
                valueRange = 0.6f..1.6f,
                accentColor = AmberPro,
                onValueChange = onShakeSensitivityChange
            )
        }
        SettingsToggleRow(
            icon = Icons.Filled.ScreenLockPortrait,
            title = "Keep Screen Awake While Playing",
            subtitle = "Prevents display sleep on Now Playing & Lyrics screens",
            checked = prefs.keepScreenOnPlayer,
            onCheckedChange = onKeepScreenOnChange,
            testTag = "settings_keep_screen_on_switch",
            tint = CyanWave
        )
        SettingsToggleRow(
            icon = Icons.Filled.DirectionsCar,
            title = "Car / Drive Safe Large Controls",
            subtitle = "Oversized buttons & keeps screen awake while driving",
            checked = prefs.carModeLargeControls,
            onCheckedChange = onCarModeChange,
            testTag = "settings_car_mode_switch",
            tint = EmeraldPulse
        )
        SettingsToggleRow(
            icon = Icons.Filled.TouchApp,
            title = "Double-Tap Seek (Songs & Video)",
            subtitle = "Double-tap left or right side to jump -${prefs.seekStepSeconds}s / +${prefs.seekStepSeconds}s",
            checked = prefs.doubleTapSeekEnabled,
            onCheckedChange = onDoubleTapSeekChange,
            testTag = "settings_double_tap_seek_switch"
        )
        if (prefs.doubleTapSeekEnabled) {
            SettingsChoiceChipsRow(
                title = "Double-Tap Jump Timer",
                options = listOf(5, 10, 15, 20, 30).map { it to "${it}s" },
                selected = prefs.seekStepSeconds,
                accentColor = AmberPro,
                onSelect = onSeekStepSecondsChange,
                tagPrefix = "double_tap_timer"
            )
        }
        SettingsToggleRow(
            icon = Icons.Filled.Swipe,
            title = "Swipe Album Cover to Skip Next / Prev",
            subtitle = "Flick artwork horizontally for rapid song switching",
            checked = prefs.swipeArtworkToSkip,
            onCheckedChange = onSwipeArtworkSkipChange,
            testTag = "settings_swipe_artwork_switch"
        )
        SettingsToggleRow(
            icon = Icons.Filled.FastForward,
            title = "Show -${prefs.seekStepSeconds}s / +${prefs.seekStepSeconds}s Jump Buttons",
            subtitle = "Dedicated quick-seek buttons in Now Playing controls",
            checked = prefs.showSeekStepButtons,
            onCheckedChange = onShowSeekButtonsChange,
            testTag = "settings_show_seek_buttons_switch"
        )
        SettingsToggleRow(
            icon = Icons.Filled.Timer,
            title = "Show Time Remaining (-m:ss)",
            subtitle = "Countdown remaining duration next to total track length",
            checked = prefs.showRemainingTime,
            onCheckedChange = onShowRemainingTimeChange,
            testTag = "settings_remaining_time_switch"
        )
        SettingsToggleRow(
            icon = Icons.Filled.Vibration,
            title = "Tactile Haptic Feedback",
            subtitle = "Subtle vibration click on player controls & double-tap",
            checked = prefs.hapticFeedbackEnabled,
            onCheckedChange = onHapticFeedbackChange,
            testTag = "settings_haptics_switch"
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
        SettingsHeaderRow(
            icon = Icons.Filled.Lyrics,
            title = "Lyrics Studio Customization",
            tint = CyanWave
        )
        Spacer(modifier = Modifier.height(6.dp))
        SettingsChoiceChipsRow(
            title = "Lyrics Text Size",
            options = LyricsFontScale.entries.map { it to it.title },
            selected = prefs.lyricsFontScale,
            accentColor = CyanWave,
            onSelect = onLyricsFontScaleChange,
            tagPrefix = "lyrics_scale"
        )
        SettingsChoiceChipsRow(
            title = "Lyrics Alignment",
            options = LyricsTextAlignment.entries.map { it to it.title },
            selected = prefs.lyricsAlignment,
            accentColor = EmeraldPulse,
            onSelect = onLyricsAlignmentChange,
            tagPrefix = "lyrics_align"
        )
        SettingsToggleRow(
            icon = Icons.AutoMirrored.Filled.FormatAlignLeft,
            title = "Synced Lyrics Auto-Scroll",
            subtitle = "Automatically follows singing position line-by-line",
            checked = prefs.lyricsAutoScroll,
            onCheckedChange = onLyricsAutoScrollChange,
            testTag = "settings_lyrics_autoscroll_switch"
        )
        SettingsToggleRow(
            icon = Icons.Filled.Lyrics,
            title = "Auto-Fetch Live Cloud Lyrics",
            subtitle = "Automatically looks up synced LRC lyrics on song change",
            checked = prefs.autoFetchLyricsEnabled,
            onCheckedChange = onAutoFetchLyricsChange,
            testTag = "settings_autofetch_lyrics_switch"
        )
    }
}

@Composable
fun SettingsHomeLayoutSection(
    prefs: SoundLoopPreferences,
    glassEnabled: Boolean,
    onHomeCompactChange: (Boolean) -> Unit,
    onShowSearchBarChange: (Boolean) -> Unit,
    onShowHudChipsChange: (Boolean) -> Unit,
    onShowSingersRowChange: (Boolean) -> Unit,
    onShowChartsChange: (Boolean) -> Unit,
    onShowRadioChange: (Boolean) -> Unit,
    onShowPlaylistsChange: (Boolean) -> Unit,
    onShowRecentChange: (Boolean) -> Unit,
    onLockQueueEditsChange: (Boolean) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onOfflineModeChange: (Boolean) -> Unit
) {
    SettingsSectionCard(glassEnabled = glassEnabled, accentColor = EmeraldPulse) {
        SettingsHeaderRow(
            icon = Icons.Filled.Home,
            title = "Home Layout, Queue Lock & Network",
            tint = EmeraldPulse
        )
        Spacer(modifier = Modifier.height(6.dp))
        SettingsToggleRow(
            icon = Icons.Filled.ViewCompact,
            title = "Compact Dense Home Spacing",
            subtitle = "Fit more songs and sections on screen at once",
            checked = prefs.homeLayoutCompact,
            onCheckedChange = onHomeCompactChange,
            testTag = "settings_home_compact_switch"
        )
        SettingsToggleRow(
            icon = Icons.Filled.Home,
            title = "Show Quick Search Bar on Home",
            checked = prefs.showHomeSearchBar,
            subtitle = "Show or hide top instant search shortcut",
            onCheckedChange = onShowSearchBarChange,
            testTag = "settings_home_search_switch"
        )
        SettingsToggleRow(
            icon = Icons.Filled.AutoAwesome,
            title = "Show Language / Vault HUD Pills",
            subtitle = "Show count chips, Language Vault & HD Auto-Sync pills",
            checked = prefs.showHomeHudChips,
            onCheckedChange = onShowHudChipsChange,
            testTag = "settings_home_hud_switch"
        )
        SettingsToggleRow(
            icon = Icons.Filled.Palette,
            title = "Show Top Singers & Artists Strip",
            subtitle = "Horizontal singer avatars row on Home screen",
            checked = prefs.showHomeSingersRow,
            onCheckedChange = onShowSingersRowChange,
            testTag = "settings_home_singers_switch"
        )
        SettingsToggleRow(
            icon = Icons.Filled.Analytics,
            title = "Show Live Global Charts Section",
            subtitle = "Trending hits across India & Worldwide",
            checked = prefs.showHomeCharts,
            onCheckedChange = onShowChartsChange,
            testTag = "settings_home_charts_switch"
        )
        SettingsToggleRow(
            icon = Icons.Filled.AutoAwesome,
            title = "Show 24x7 Live FM Radio Stations",
            subtitle = "Instant Bollywood, Punjabi, Lo-Fi & Global stations",
            checked = prefs.showHomeRadio,
            onCheckedChange = onShowRadioChange,
            testTag = "settings_home_radio_switch"
        )
        SettingsToggleRow(
            icon = Icons.Filled.Home,
            title = "Show Curated Playlists Carousel",
            subtitle = "Quick-launch playlist cards on Home",
            checked = prefs.showHomePlaylists,
            onCheckedChange = onShowPlaylistsChange,
            testTag = "settings_home_playlists_switch"
        )
        SettingsToggleRow(
            icon = Icons.Filled.Home,
            title = "Show Recently Played Carousel",
            subtitle = "Jump back into your latest played tracks",
            checked = prefs.showHomeRecent,
            onCheckedChange = onShowRecentChange,
            testTag = "settings_home_recent_switch"
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        SettingsToggleRow(
            icon = Icons.Filled.Lock,
            title = "Lock Queue Accidental Edits",
            subtitle = "Hides queue delete & clear buttons to protect your party mix",
            checked = prefs.lockQueueEdits,
            onCheckedChange = onLockQueueEditsChange,
            testTag = "settings_lock_queue_switch",
            tint = AmberPro
        )
        SettingsToggleRow(
            icon = Icons.Filled.CloudOff,
            title = "Offline Mode",
            subtitle = "Only show & play downloaded and local audio files",
            checked = prefs.offlineMode,
            onCheckedChange = onOfflineModeChange,
            testTag = "settings_offline_switch"
        )
        SettingsToggleRow(
            icon = Icons.Filled.Wifi,
            title = "Wi-Fi Only Downloads",
            subtitle = "Protect mobile data from large HD downloads",
            checked = prefs.wifiOnlyDownload,
            onCheckedChange = onWifiOnlyChange,
            testTag = "settings_wifi_switch"
        )
    }
}

@Composable
fun SettingsPowerToolsAndStorageSection(
    prefs: SoundLoopPreferences,
    offlineStorageBytes: Long,
    cachedRemoteCount: Int,
    pomodoroActiveLabel: String?,
    glassEnabled: Boolean,
    onOpenStats: () -> Unit,
    onOpenPomodoro: () -> Unit,
    onOpenTrackEditor: () -> Unit,
    onOpenSmartTools: () -> Unit,
    onAutoCacheLimitChange: (Int) -> Unit,
    onClearCache: () -> Unit,
    onRemoveDuplicates: () -> Unit,
    onExportBackup: () -> Unit,
    onResetAllSettings: () -> Unit
) {
    SettingsSectionCard(glassEnabled = glassEnabled, accentColor = AmberPro) {
        SettingsHeaderRow(
            icon = Icons.Filled.AutoFixHigh,
            title = "Pro Studio Utilities & Storage Manager",
            tint = AmberPro,
            badge = "POWER SUITE"
        )
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsActionRow(
                icon = Icons.Filled.Analytics,
                title = "Listening Stats & Wrapped Insights",
                subtitle = "Top singers, language breakdown, offline MB & shareable card",
                tint = EmeraldPulse,
                trailingText = "View",
                testTag = "settings_open_stats_btn",
                onClick = onOpenStats
            )
            SettingsActionRow(
                icon = Icons.Filled.Timer,
                title = "Focus / Study Pomodoro Music Timer",
                subtitle = pomodoroActiveLabel ?: "Auto-pauses music after 15m / 25m / 45m focus sprint",
                tint = CyanWave,
                trailingText = if (pomodoroActiveLabel != null) "Active" else "Start",
                testTag = "settings_open_pomodoro_btn",
                onClick = onOpenPomodoro
            )
            SettingsActionRow(
                icon = Icons.Filled.EditNote,
                title = "Track Tag & Custom Lyrics Studio Editor",
                subtitle = "Edit Title, Artist, Album, BPM or paste custom lyrics for any track",
                tint = AmberPro,
                trailingText = "Edit",
                testTag = "settings_open_tag_editor_btn",
                onClick = onOpenTrackEditor
            )
            SettingsActionRow(
                icon = Icons.Filled.AutoFixHigh,
                title = "Smart Auto-Mixes & Factory Tools",
                subtitle = "1-tap Hindi, 90s Gold, High-Energy BPM playlists & backup tools",
                tint = EmeraldPulse,
                trailingText = "Tools",
                testTag = "settings_open_smart_tools_btn",
                onClick = onOpenSmartTools
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

        SettingsHeaderRow(
            icon = Icons.Filled.Storage,
            title = "Storage, Cache & Library Health",
            tint = AmberPro
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Offline Downloads: ${formatFileSize(offlineStorageBytes)} • $cachedRemoteCount cached stream entries",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        SettingsChoiceChipsRow(
            title = "Auto-Cache Library Limit (Favorites Kept)",
            options = listOf(0 to "Unlimited", 250 to "250", 500 to "500", 1500 to "1500"),
            selected = prefs.autoCacheLimitTracks,
            accentColor = AmberPro,
            onSelect = onAutoCacheLimitChange,
            tagPrefix = "cache_limit"
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onRemoveDuplicates,
                modifier = Modifier.weight(1f).testTag("settings_dedup_btn")
            ) {
                Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Remove Dupes", maxLines = 1)
            }
            OutlinedButton(
                onClick = onExportBackup,
                modifier = Modifier.weight(1f).testTag("settings_export_backup_btn")
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Export Backup", maxLines = 1)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = onClearCache,
            enabled = cachedRemoteCount > 0,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_clear_cache_btn")
        ) {
            Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                if (cachedRemoteCount > 0) "Clear Unused Cache ($cachedRemoteCount tracks)"
                else "Cache Clean"
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = onResetAllSettings,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_reset_all_btn")
        ) {
            Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Reset All Settings to Factory Defaults")
        }
    }
}
