package com.example.ui.components

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppAccentColor
import com.example.data.model.ArtworkCornerStyle
import com.example.data.model.AudioQuality
import com.example.data.model.CrossfadeCurve
import com.example.data.model.EqualizerPreset
import com.example.data.model.LimiterPreset
import com.example.data.model.LiveWallpaperTheme
import com.example.data.model.LyricsFontScale
import com.example.data.model.LyricsTextAlignment
import com.example.data.model.MiniPlayerProgressStyle
import com.example.data.model.PlaybackSmoothnessMode
import com.example.data.model.PlayerDeckStyle
import com.example.data.model.SoundProfile
import com.example.data.model.VisualizerPattern
import com.example.ui.SoundLoopUiState
import com.example.ui.components.settings.SettingsAppearanceSection
import com.example.ui.components.settings.SettingsAudioChannelRemixSection
import com.example.ui.components.settings.SettingsGesturesLyricsSection
import com.example.ui.components.settings.SettingsHomeLayoutSection
import com.example.ui.components.settings.SettingsPlaybackBehaviorSection
import com.example.ui.components.settings.SettingsPowerToolsAndStorageSection
import com.example.ui.components.settings.SettingsSoundDspSection
import com.example.ui.components.settings.SettingsStreamingQualitySection
import com.example.ui.theme.AmberPro
import com.example.ui.theme.CyanWave
import com.example.ui.theme.EmeraldPulse

private enum class SettingsCategory(val label: String) {
    ALL("All"),
    AUDIO_EQ("Audio & EQ"),
    PLAYBACK("Playback"),
    GESTURES_LYRICS("Gestures & Lyrics"),
    APPEARANCE("Appearance"),
    HOME_NETWORK("Home & Queue"),
    TOOLS_STORAGE("Tools & Storage")
}

@Composable
fun SettingsBottomSheet(
    state: SoundLoopUiState,
    onDismiss: () -> Unit,
    onOpenFullEqualizer: () -> Unit,
    onToggleEq: (Boolean) -> Unit,
    onSelectEqPreset: (EqualizerPreset) -> Unit,
    onChangeBassBoost: (Int) -> Unit,
    onChangeVirtualizer: (Int) -> Unit,
    onReverbPresetChange: (Int) -> Unit,
    onSelectQuality: (AudioQuality) -> Unit,
    onSelectSmoothnessMode: (PlaybackSmoothnessMode) -> Unit,
    onSelectSoundProfile: (SoundProfile) -> Unit,
    onSoftFadeChange: (Boolean) -> Unit,
    onVolumeLevelingChange: (Boolean) -> Unit,
    onSkipSilenceChange: (Boolean) -> Unit,
    onMasterTrimChange: (Float) -> Unit,
    onHiResClarityChange: (Boolean) -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOfflineModeChange: (Boolean) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onDarkThemeChange: (Boolean) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onFrostedGlassChange: (Boolean) -> Unit,
    onSelectLiveWallpaper: (LiveWallpaperTheme) -> Unit,
    onRefreshCatalog: () -> Unit,
    onOpenExtensionCenter: () -> Unit = {},
    onSelectAccentColor: (AppAccentColor) -> Unit = {},
    onSelectPlayerDeckStyle: (PlayerDeckStyle) -> Unit = {},
    onSelectVisualizerPattern: (VisualizerPattern) -> Unit = {},
    onToggleNightcore: (Boolean) -> Unit = {},
    onToggleSlowedReverb: (Boolean) -> Unit = {},
    activeGroupRoomCode: String? = null,
    activeGroupMemberCount: Int = 0,
    onOpenGroupListen: () -> Unit = {},
    onClearCache: () -> Unit = {},
    sleepTimerRemainingSec: Long? = null,
    onOpenAudioOutput: () -> Unit = {},
    // Expanded 120+ Studio Settings callbacks
    onAmoledPureBlackChange: (Boolean) -> Unit = {},
    onSelectArtworkCornerStyle: (ArtworkCornerStyle) -> Unit = {},
    onSelectMiniProgressStyle: (MiniPlayerProgressStyle) -> Unit = {},
    onPlayPauseFadeMsChange: (Int) -> Unit = {},
    onSelectCrossfadeCurve: (CrossfadeCurve) -> Unit = {},
    onSelectLimiterPreset: (LimiterPreset) -> Unit = {},
    onPreservePitchChange: (Boolean) -> Unit = {},
    onLofiFilterChange: (Boolean) -> Unit = {},
    onSpatial8dChange: (Boolean) -> Unit = {},
    onNeuralHarmonicEnhancerChange: (Boolean) -> Unit = {},
    onSolfeggio432HzChange: (Boolean) -> Unit = {},
    onPreampGainChange: (Int) -> Unit = {},
    onChannelBalanceChange: (Float) -> Unit = {},
    onMonoDownmixChange: (Boolean) -> Unit = {},
    onGaplessChange: (Boolean) -> Unit = {},
    onHeadsetUnplugPauseChange: (Boolean) -> Unit = {},
    onAudioFocusLossPauseChange: (Boolean) -> Unit = {},
    onAutoPlayRelatedChange: (Boolean) -> Unit = {},
    onFadeOutOnSleepChange: (Boolean) -> Unit = {},
    onSeekStepSecondsChange: (Int) -> Unit = {},
    onReplayThresholdChange: (Int) -> Unit = {},
    onAutoResumeChange: (Boolean) -> Unit = {},
    onShakeToSkipChange: (Boolean) -> Unit = {},
    onShakeSensitivityChange: (Float) -> Unit = {},
    onKeepScreenOnChange: (Boolean) -> Unit = {},
    onCarModeChange: (Boolean) -> Unit = {},
    onDoubleTapSeekChange: (Boolean) -> Unit = {},
    onSwipeArtworkSkipChange: (Boolean) -> Unit = {},
    onShowSeekButtonsChange: (Boolean) -> Unit = {},
    onShowRemainingTimeChange: (Boolean) -> Unit = {},
    onHapticFeedbackChange: (Boolean) -> Unit = {},
    onLyricsFontScaleChange: (LyricsFontScale) -> Unit = {},
    onLyricsAlignmentChange: (LyricsTextAlignment) -> Unit = {},
    onLyricsAutoScrollChange: (Boolean) -> Unit = {},
    onAutoFetchLyricsChange: (Boolean) -> Unit = {},
    onHomeCompactChange: (Boolean) -> Unit = {},
    onShowSearchBarChange: (Boolean) -> Unit = {},
    onShowHudChipsChange: (Boolean) -> Unit = {},
    onShowSingersRowChange: (Boolean) -> Unit = {},
    onShowChartsChange: (Boolean) -> Unit = {},
    onShowRadioChange: (Boolean) -> Unit = {},
    onShowPlaylistsChange: (Boolean) -> Unit = {},
    onShowRecentChange: (Boolean) -> Unit = {},
    onLockQueueEditsChange: (Boolean) -> Unit = {},
    onAutoCacheLimitChange: (Int) -> Unit = {},
    onOpenStats: () -> Unit = {},
    onOpenPomodoro: () -> Unit = {},
    onOpenTrackEditor: () -> Unit = {},
    onOpenSmartTools: () -> Unit = {},
    onRemoveDuplicates: () -> Unit = {},
    onExportBackup: () -> Unit = {},
    onResetAllSettings: () -> Unit = {},
    onOpenPro2000Settings: () -> Unit = {},
    onNowPlayingFrostedBackdropChange: (Boolean) -> Unit = {},
    onSongVideoModeAllowedChange: (Boolean) -> Unit = {},
    onOpenConnectedAccounts: () -> Unit = {},
    linkedAccountsSummary: String = "Link YouTube, YouTube Music & Spotify",
    onOpenVideoStorage: () -> Unit = {},
    videoStorageSummary: String = "Movies/SoundLoop (Gallery)"
) {
    val prefs = state.preferences
    val glassEnabled = prefs.frostedGlassEnabled
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val dismissThresholdPx = remember(density) { with(density) { 110.dp.toPx() } }
    var handleDragOffsetY by remember { mutableFloatStateOf(0f) }
    val animatedSheetOffsetY by animateFloatAsState(
        targetValue = handleDragOffsetY,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
        label = "settings_sheet_offset"
    )
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(SettingsCategory.ALL) }

    val q = searchQuery.trim().lowercase()
    fun matches(vararg keywords: String): Boolean {
        if (q.isEmpty()) return true
        return keywords.any { it.contains(q) }
    }

    val pomodoroLabel = if (state.pomodoro.isRunning && state.pomodoro.remainingSec != null) {
        "${state.pomodoro.modeLabel}: ${formatTimeMs(state.pomodoro.remainingSec * 1000L)} left"
    } else null

    val isDark = prefs.darkTheme
    val sheetBg = if (isDark) {
        if (glassEnabled) Color(0xFF101217).copy(alpha = 0.92f) else Color(0xFF0E1014)
    } else {
        if (glassEnabled) Color(0xFFF6F7F9).copy(alpha = 0.95f) else Color(0xFFF6F7F9)
    }
    val textPrimary = if (isDark) Color.White else Color(0xFF111318)
    val textSecondary = if (isDark) Color.White.copy(alpha = 0.58f) else Color(0xFF5E6472)
    val glassCardFill = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (glassEnabled) 0.085f else 0.06f),
                Color.White.copy(alpha = if (glassEnabled) 0.045f else 0.04f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.88f),
                Color.White.copy(alpha = 0.78f)
            )
        )
    }
    val glassCardBorder = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (glassEnabled) 0.22f else 0.12f),
                Color.White.copy(alpha = 0.06f),
                Color.White.copy(alpha = 0.04f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.95f),
                Color.Black.copy(alpha = 0.08f)
            )
        )
    }
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)

    BackHandler(onBack = onDismiss)

    // Fixed full-height frosted glass overlay: completely eliminates ModalBottomSheet
    // nested-scroll fighting so swiping/scrolling Settings stays rock-solid smooth.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.52f))
            .testTag("settings_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 10.dp)
                .graphicsLayer {
                    translationY = animatedSheetOffsetY.coerceAtLeast(0f)
                }
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(sheetBg)
                .border(
                    width = 0.75.dp,
                    color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.06f),
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                )
        ) {
            // Drag-to-dismiss gesture lives ONLY on the top grabber bar, never on the scroll list.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(onDismiss) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (handleDragOffsetY > dismissThresholdPx) {
                                    onDismiss()
                                }
                                handleDragOffsetY = 0f
                            },
                            onDragCancel = { handleDragOffsetY = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                handleDragOffsetY = (handleDragOffsetY + dragAmount).coerceAtLeast(0f)
                            }
                        )
                    }
                    .padding(top = 12.dp, bottom = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.18f))
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            // Calm Apple/iOS Frosted Glass Header + Search + Category Pills
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.4).sp
                                ),
                                color = textPrimary
                            )
                            Text(
                                text = "Audio, playback, appearance & library",
                                style = MaterialTheme.typography.bodySmall,
                                color = textSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f))
                                .border(
                                    width = 0.7.dp,
                                    color = if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.06f),
                                    shape = CircleShape
                                )
                                .clickable(onClick = onDismiss)
                                .testTag("settings_close_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close Settings",
                                tint = textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    val focusManager = LocalFocusManager.current
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.055f))
                            .border(
                                width = 0.7.dp,
                                color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.06f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = textSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search settings",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = textSecondary
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = textPrimary),
                                cursorBrush = SolidColor(textPrimary),
                                keyboardOptions = KeyboardOptions(
                                    imeAction = ImeAction.Search,
                                    autoCorrectEnabled = false
                                ),
                                keyboardActions = KeyboardActions(
                                    onSearch = { focusManager.clearFocus() }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_search_field")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear Search",
                                    tint = textSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SettingsCategory.entries.forEach { cat ->
                            val isSelected = selectedCategory == cat
                            val pillBg = when {
                                isSelected && isDark -> Color.White.copy(alpha = 0.94f)
                                isSelected -> Color(0xFF111318)
                                isDark -> Color.White.copy(alpha = 0.08f)
                                else -> Color.Black.copy(alpha = 0.055f)
                            }
                            val pillBorder = when {
                                isSelected -> Color.Transparent
                                isDark -> Color.White.copy(alpha = 0.14f)
                                else -> Color.Black.copy(alpha = 0.06f)
                            }
                            val pillText = when {
                                isSelected && isDark -> Color(0xFF101216)
                                isSelected -> Color.White
                                else -> textPrimary.copy(alpha = 0.85f)
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(pillBg)
                                    .border(0.7.dp, pillBorder, CircleShape)
                                    .clickable { selectedCategory = cat }
                                    .padding(horizontal = 15.dp, vertical = 9.dp)
                                    .testTag("settings_cat_${cat.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = pillText
                                )
                            }
                        }
                    }
                }
            }

            // Realistic Apple/iOS Grouped Frosted Glass Quick-Access Rows
            if ((selectedCategory == SettingsCategory.ALL) &&
                matches("catalog", "refresh", "hd", "listen", "together", "room", "group", "extension", "plugin", "api", "sync", "2000", "2100", "pro", "matrix", "headphone", "car", "432hz", "binaural", "dsp", "studio", "output", "dac", "24", "battery", "smooth")
            ) {
                item(key = "top_banners") {
                    val settingsContext = LocalContext.current
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(glassCardFill)
                            .border(0.85.dp, glassCardBorder, RoundedCornerShape(22.dp))
                    ) {
                        GlassGroupedRow(
                            icon = Icons.Filled.Groups,
                            title = "Connected Accounts",
                            subtitle = linkedAccountsSummary,
                            trailingBadge = "Sync",
                            isDark = isDark,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            testTag = "settings_connected_accounts_card",
                            onClick = {
                                onDismiss()
                                onOpenConnectedAccounts()
                            }
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(start = 60.dp))
                        GlassGroupedRow(
                            icon = Icons.Filled.FolderOpen,
                            title = "Video Storage & Folder",
                            subtitle = videoStorageSummary,
                            trailingBadge = "Edit",
                            isDark = isDark,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            testTag = "settings_video_storage_card",
                            onClick = {
                                onDismiss()
                                onOpenVideoStorage()
                            }
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(start = 60.dp))
                        GlassGroupedRow(
                            icon = Icons.Filled.Headphones,
                            title = "Audio Output & 24-bit DAC",
                            subtitle = "Output precision, USB DAC & bit-perfect mode",
                            trailingBadge = prefs.outputPrecision.shortBadge,
                            isDark = isDark,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            testTag = "settings_audio_output_card",
                            onClick = {
                                onDismiss()
                                onOpenAudioOutput()
                            }
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(start = 60.dp))
                        GlassGroupedRow(
                            icon = Icons.Filled.Groups,
                            title = if (activeGroupRoomCode != null) "Listen Together • $activeGroupRoomCode" else "Listen Together",
                            subtitle = if (activeGroupRoomCode != null) {
                                "$activeGroupMemberCount synced listener(s) • Shared playback"
                            } else {
                                "Listen in sync with friends in real time"
                            },
                            trailingBadge = if (activeGroupRoomCode != null) "Live" else null,
                            isDark = isDark,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            testTag = "settings_listen_together_card",
                            onClick = {
                                onDismiss()
                                onOpenGroupListen()
                            }
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(start = 60.dp))
                        GlassGroupedRow(
                            icon = Icons.Filled.Tune,
                            title = "Studio Settings Matrix",
                            subtitle = "${prefs.proMatrixActiveIds.size} active • EQ presets, 8D lab & audio APIs",
                            trailingBadge = null,
                            isDark = isDark,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            testTag = "settings_pro_2000_matrix_card",
                            onClick = onOpenPro2000Settings
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(start = 60.dp))
                        GlassGroupedRow(
                            icon = Icons.Filled.Extension,
                            title = "Extensions & Sources",
                            subtitle = "Custom APIs, redeem codes & stream providers",
                            trailingBadge = null,
                            isDark = isDark,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            testTag = "settings_open_extensions_card",
                            onClick = {
                                onDismiss()
                                onOpenExtensionCenter()
                            }
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(start = 60.dp))
                        GlassGroupedRow(
                            icon = Icons.Filled.Refresh,
                            title = "Refresh Music Catalog",
                            subtitle = "Sync latest trending tracks, albums & playlists",
                            trailingBadge = null,
                            isDark = isDark,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            testTag = "settings_refresh_catalog_btn",
                            onClick = {
                                onRefreshCatalog()
                                onDismiss()
                            }
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(start = 60.dp))
                        GlassGroupedRow(
                            icon = Icons.Outlined.Speed,
                            title = "Battery & Background Playback",
                            subtitle = "Allow uninterrupted playback when screen is off",
                            trailingBadge = null,
                            isDark = isDark,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            testTag = "settings_smooth_performance_btn",
                            onClick = {
                                runCatching {
                                    settingsContext.startActivity(
                                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }.onFailure {
                                    runCatching {
                                        settingsContext.startActivity(
                                            Intent(Settings.ACTION_SETTINGS)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                            }
                        )
                    }
                }
            }

            // Section 1: Quality & Buffering
            if ((selectedCategory == SettingsCategory.ALL || selectedCategory == SettingsCategory.AUDIO_EQ) &&
                matches("quality", "bitrate", "320", "160", "flac", "hd", "buffer", "smooth", "shield", "network", "clarity", "hires")
            ) {
                item(key = "streaming_quality") {
                    SettingsStreamingQualitySection(
                        prefs = prefs,
                        glassEnabled = glassEnabled,
                        onSelectQuality = onSelectQuality,
                        onSelectSmoothnessMode = onSelectSmoothnessMode,
                        onHiResClarityChange = onHiResClarityChange
                    )
                }
            }

            // Section 2: Sound Signatures, 13-Preset EQ, Preamp, Limiter, Bass, 3D, Reverb
            if ((selectedCategory == SettingsCategory.ALL || selectedCategory == SettingsCategory.AUDIO_EQ) &&
                matches("eq", "equalizer", "preset", "bass", "virtualizer", "3d", "reverb", "preamp", "gain", "limiter", "signature", "vocal", "bollywood", "sufi", "rock", "jazz", "mixer")
            ) {
                item(key = "sound_dsp") {
                    SettingsSoundDspSection(
                        prefs = prefs,
                        glassEnabled = glassEnabled,
                        onSelectSoundProfile = onSelectSoundProfile,
                        onSelectLimiterPreset = onSelectLimiterPreset,
                        onToggleEq = onToggleEq,
                        onSelectEqPreset = onSelectEqPreset,
                        onPreampGainChange = onPreampGainChange,
                        onChangeBassBoost = onChangeBassBoost,
                        onChangeVirtualizer = onChangeVirtualizer,
                        onReverbPresetChange = onReverbPresetChange,
                        onOpenFullEqualizer = onOpenFullEqualizer,
                        onDismiss = onDismiss
                    )
                }
            }

            // Section 3: Channel Balance, Mono, 8D Spatial, Nightcore, Slowed+Reverb, Lo-Fi, Speed/Pitch
            if ((selectedCategory == SettingsCategory.ALL || selectedCategory == SettingsCategory.AUDIO_EQ) &&
                matches("balance", "left", "right", "mono", "stereo", "8d", "spatial", "nightcore", "slowed", "reverb", "lofi", "lo-fi", "speed", "tempo", "pitch", "preserve", "remix")
            ) {
                item(key = "channel_remix") {
                    SettingsAudioChannelRemixSection(
                        prefs = prefs,
                        glassEnabled = glassEnabled,
                        onChannelBalanceChange = onChannelBalanceChange,
                        onMonoDownmixChange = onMonoDownmixChange,
                        onSpatial8dChange = onSpatial8dChange,
                        onNeuralHarmonicEnhancerChange = onNeuralHarmonicEnhancerChange,
                        onSolfeggio432HzChange = onSolfeggio432HzChange,
                        onToggleNightcore = onToggleNightcore,
                        onToggleSlowedReverb = onToggleSlowedReverb,
                        onLofiFilterChange = onLofiFilterChange,
                        onPreservePitchChange = onPreservePitchChange,
                        onSpeedChange = onSpeedChange,
                        onPitchChange = onPitchChange
                    )
                }
            }

            // Section 4: Playback Behavior, Fades, Curves, Headset/Focus, Gapless, Auto-Resume, Seek Step
            if ((selectedCategory == SettingsCategory.ALL || selectedCategory == SettingsCategory.PLAYBACK) &&
                matches("fade", "crossfade", "curve", "leveling", "volume", "silence", "gapless", "headset", "bluetooth", "focus", "auto", "resume", "sleep", "seek", "step", "replay", "threshold", "master", "trim")
            ) {
                item(key = "playback_behavior") {
                    SettingsPlaybackBehaviorSection(
                        prefs = prefs,
                        playback = state.playback,
                        sleepTimerRemainingSec = sleepTimerRemainingSec,
                        glassEnabled = glassEnabled,
                        onSoftFadeChange = onSoftFadeChange,
                        onPlayPauseFadeMsChange = onPlayPauseFadeMsChange,
                        onCrossfadeChange = onCrossfadeChange,
                        onCrossfadeCurveChange = onSelectCrossfadeCurve,
                        onVolumeLevelingChange = onVolumeLevelingChange,
                        onSkipSilenceChange = onSkipSilenceChange,
                        onMasterTrimChange = onMasterTrimChange,
                        onGaplessChange = onGaplessChange,
                        onHeadsetUnplugPauseChange = onHeadsetUnplugPauseChange,
                        onAudioFocusLossPauseChange = onAudioFocusLossPauseChange,
                        onAutoPlayRelatedChange = onAutoPlayRelatedChange,
                        onFadeOutOnSleepChange = onFadeOutOnSleepChange,
                        onSeekStepSecondsChange = onSeekStepSecondsChange,
                        onReplayThresholdChange = onReplayThresholdChange,
                        onAutoResumeChange = onAutoResumeChange,
                        onOpenSleepTimer = onOpenSleepTimer,
                        onDismiss = onDismiss
                    )
                }
            }

            // Section 5: Appearance, Live Wallpapers, Accents, Skins, Corners, Mini Progress, AMOLED, Glass
            if ((selectedCategory == SettingsCategory.ALL || selectedCategory == SettingsCategory.APPEARANCE) &&
                matches("wallpaper", "theme", "accent", "color", "skin", "vinyl", "turntable", "visualizer", "corner", "mini", "progress", "glass", "frosted", "amoled", "black", "dark", "dynamic", "material")
            ) {
                item(key = "appearance") {
                    SettingsAppearanceSection(
                        prefs = prefs,
                        glassEnabled = glassEnabled,
                        onSelectLiveWallpaper = onSelectLiveWallpaper,
                        onSelectAccentColor = onSelectAccentColor,
                        onSelectPlayerDeckStyle = onSelectPlayerDeckStyle,
                        onSelectVisualizerPattern = onSelectVisualizerPattern,
                        onSelectArtworkCornerStyle = onSelectArtworkCornerStyle,
                        onSelectMiniProgressStyle = onSelectMiniProgressStyle,
                        onAmoledPureBlackChange = onAmoledPureBlackChange,
                        onFrostedGlassChange = onFrostedGlassChange,
                        onDarkThemeChange = onDarkThemeChange,
                        onDynamicColorChange = onDynamicColorChange,
                        onNowPlayingFrostedBackdropChange = onNowPlayingFrostedBackdropChange,
                        onSongVideoModeAllowedChange = onSongVideoModeAllowedChange
                    )
                }
            }

            // Section 6: Gestures, Accelerometer Shake, Keep Screen On, Car Mode, Haptics, Lyrics Studio
            if ((selectedCategory == SettingsCategory.ALL || selectedCategory == SettingsCategory.GESTURES_LYRICS) &&
                matches("shake", "sensor", "screen", "awake", "car", "drive", "double", "tap", "swipe", "gesture", "haptic", "vibration", "remaining", "lyrics", "font", "size", "align", "scroll", "fetch", "seek", "timer", "10s", "15s")
            ) {
                item(key = "gestures_lyrics") {
                    SettingsGesturesLyricsSection(
                        prefs = prefs,
                        glassEnabled = glassEnabled,
                        onShakeToSkipChange = onShakeToSkipChange,
                        onShakeSensitivityChange = onShakeSensitivityChange,
                        onKeepScreenOnChange = onKeepScreenOnChange,
                        onCarModeChange = onCarModeChange,
                        onDoubleTapSeekChange = onDoubleTapSeekChange,
                        onSeekStepSecondsChange = onSeekStepSecondsChange,
                        onSwipeArtworkSkipChange = onSwipeArtworkSkipChange,
                        onShowSeekButtonsChange = onShowSeekButtonsChange,
                        onShowRemainingTimeChange = onShowRemainingTimeChange,
                        onHapticFeedbackChange = onHapticFeedbackChange,
                        onLyricsFontScaleChange = onLyricsFontScaleChange,
                        onLyricsAlignmentChange = onLyricsAlignmentChange,
                        onLyricsAutoScrollChange = onLyricsAutoScrollChange,
                        onAutoFetchLyricsChange = onAutoFetchLyricsChange
                    )
                }
            }

            // Section 7: Home Layout Visibility, Queue Lock, Offline, Wi-Fi
            if ((selectedCategory == SettingsCategory.ALL || selectedCategory == SettingsCategory.HOME_NETWORK) &&
                matches("home", "layout", "compact", "search", "hud", "singers", "charts", "radio", "playlists", "recent", "queue", "lock", "offline", "wifi", "network")
            ) {
                item(key = "home_network") {
                    SettingsHomeLayoutSection(
                        prefs = prefs,
                        glassEnabled = glassEnabled,
                        onHomeCompactChange = onHomeCompactChange,
                        onShowSearchBarChange = onShowSearchBarChange,
                        onShowHudChipsChange = onShowHudChipsChange,
                        onShowSingersRowChange = onShowSingersRowChange,
                        onShowChartsChange = onShowChartsChange,
                        onShowRadioChange = onShowRadioChange,
                        onShowPlaylistsChange = onShowPlaylistsChange,
                        onShowRecentChange = onShowRecentChange,
                        onLockQueueEditsChange = onLockQueueEditsChange,
                        onWifiOnlyChange = onWifiOnlyChange,
                        onOfflineModeChange = onOfflineModeChange
                    )
                }
            }

            // Section 8: Power Studio Tools, Stats, Pomodoro, Tag Editor, Smart Playlists, Storage & Factory Reset
            if ((selectedCategory == SettingsCategory.ALL || selectedCategory == SettingsCategory.TOOLS_STORAGE) &&
                matches("stats", "wrapped", "pomodoro", "focus", "study", "tag", "edit", "lyrics", "smart", "mix", "playlist", "storage", "cache", "limit", "duplicate", "clean", "backup", "export", "reset")
            ) {
                item(key = "tools_storage") {
                    SettingsPowerToolsAndStorageSection(
                        prefs = prefs,
                        offlineStorageBytes = state.offlineStorageBytes,
                        cachedRemoteCount = state.cachedRemoteCount,
                        pomodoroActiveLabel = pomodoroLabel,
                        glassEnabled = glassEnabled,
                        onOpenStats = onOpenStats,
                        onOpenPomodoro = onOpenPomodoro,
                        onOpenTrackEditor = onOpenTrackEditor,
                        onOpenSmartTools = onOpenSmartTools,
                        onAutoCacheLimitChange = onAutoCacheLimitChange,
                        onClearCache = onClearCache,
                        onRemoveDuplicates = onRemoveDuplicates,
                        onExportBackup = onExportBackup,
                        onResetAllSettings = onResetAllSettings
                    )
                }
            }

            // Understated Frosted Glass Developer Signature Footer
            item(key = "developer_footer") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(glassCardFill)
                        .border(width = 0.85.dp, brush = glassCardBorder, shape = RoundedCornerShape(22.dp))
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                        .testTag("settings_developed_by_pankaj")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "SOUNDLOOP",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 2.4.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = textSecondary
                        )
                        Text(
                            text = "Developed by Pankaj",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Hi-Res & Lossless Audio",
                            style = MaterialTheme.typography.labelSmall,
                            color = textSecondary.copy(alpha = 0.8f)
                        )
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun GlassGroupedRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingBadge: String?,
    isDark: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f))
                .border(
                    width = 0.6.dp,
                    color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.05f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textPrimary.copy(alpha = 0.90f),
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingBadge != null) {
            Surface(
                shape = CircleShape,
                color = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.07f)
            ) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp
                    ),
                    color = textPrimary.copy(alpha = 0.90f),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = textSecondary.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp)
        )
    }
}

