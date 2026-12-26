package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppAccentColor
import com.example.data.model.ArtworkCornerStyle
import com.example.data.model.AudioOutputPrecision
import com.example.data.model.AudioQuality
import com.example.data.model.CrossfadeCurve
import com.example.data.model.EqualizerPreset
import com.example.data.model.LimiterPreset
import com.example.data.model.LiveWallpaperTheme
import com.example.data.model.LyricsFontScale
import com.example.data.model.LyricsTextAlignment
import com.example.data.model.MiniPlayerProgressStyle
import com.example.data.model.MusicApiProvider
import com.example.data.model.PlaybackSmoothnessMode
import com.example.data.model.PlayerDeckStyle
import com.example.data.model.ProMatrixEffect
import com.example.data.model.ProMatrixSetting
import com.example.data.model.SoundLoopPreferences
import com.example.data.model.SoundProfile
import com.example.data.model.VisualizerPattern
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.soundLoopDataStore: DataStore<Preferences> by preferencesDataStore(name = "soundloop_prefs")

class SoundLoopPreferencesRepository(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val FROSTED_GLASS_ENABLED = booleanPreferencesKey("frosted_glass_enabled")
        val AMOLED_PURE_BLACK = booleanPreferencesKey("amoled_pure_black_bg")
        val LIVE_WALLPAPER = stringPreferencesKey("live_wallpaper_theme")
        val ACCENT_COLOR = stringPreferencesKey("app_accent_color")
        val PLAYER_DECK_STYLE = stringPreferencesKey("player_deck_style")
        val VISUALIZER_PATTERN = stringPreferencesKey("visualizer_pattern")
        val ARTWORK_CORNER_STYLE = stringPreferencesKey("artwork_corner_style")
        val MINI_PLAYER_PROGRESS_STYLE = stringPreferencesKey("mini_player_progress_style")
        val OFFLINE_MODE = booleanPreferencesKey("offline_mode")
        val WIFI_ONLY_DOWNLOAD = booleanPreferencesKey("wifi_only_download")
        val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val SMOOTHNESS_MODE = stringPreferencesKey("smoothness_mode")
        val SOUND_PROFILE = stringPreferencesKey("sound_profile")
        val SOFT_FADE_ENABLED = booleanPreferencesKey("soft_fade_enabled")
        val PLAY_PAUSE_FADE_MS = intPreferencesKey("play_pause_fade_ms")
        val CROSSFADE_CURVE = stringPreferencesKey("crossfade_curve")
        val VOLUME_LEVELING = booleanPreferencesKey("volume_leveling")
        val LIMITER_PRESET = stringPreferencesKey("limiter_preset")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
        val MASTER_OUTPUT_TRIM = floatPreferencesKey("master_output_trim")
        val CROSSFADE_SECONDS = intPreferencesKey("crossfade_seconds")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val PITCH_SEMITONES = floatPreferencesKey("pitch_semitones")
        val PRESERVE_PITCH = booleanPreferencesKey("preserve_pitch")
        val NIGHTCORE_ENABLED = booleanPreferencesKey("nightcore_enabled")
        val SLOWED_REVERB_ENABLED = booleanPreferencesKey("slowed_reverb_enabled")
        val LOFI_FILTER_ENABLED = booleanPreferencesKey("lofi_filter_enabled")
        val SPATIAL_8D_ENABLED = booleanPreferencesKey("spatial_8d_enabled")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val VIRTUALIZER = intPreferencesKey("virtualizer")
        val LYRICS_VOICE_ENABLED = booleanPreferencesKey("lyrics_voice_enabled")
        val HI_RES_CLARITY = booleanPreferencesKey("hi_res_clarity_enabled")
        val PREAMP_GAIN_MB = intPreferencesKey("preamp_gain_mb")
        val CHANNEL_BALANCE = floatPreferencesKey("channel_balance")
        val MONO_DOWNMIX = booleanPreferencesKey("mono_downmix")
        val REVERB_PRESET = intPreferencesKey("reverb_preset")
        val GAPLESS_PLAYBACK = booleanPreferencesKey("gapless_playback")
        val PAUSE_HEADSET_UNPLUG = booleanPreferencesKey("pause_headset_unplug")
        val PAUSE_AUDIO_FOCUS_LOSS = booleanPreferencesKey("pause_audio_focus_loss")
        val AUTO_PLAY_RELATED = booleanPreferencesKey("auto_play_related")
        val FADE_OUT_ON_SLEEP = booleanPreferencesKey("fade_out_on_sleep")
        val SEEK_STEP_SECONDS = intPreferencesKey("seek_step_seconds")
        val REPLAY_THRESHOLD_SECONDS = intPreferencesKey("replay_threshold_seconds")
        val AUTO_RESUME_LAST_TRACK = booleanPreferencesKey("auto_resume_last_track")
        val LAST_PLAYED_TRACK_ID = stringPreferencesKey("last_played_track_id")
        val LAST_PLAYED_POSITION_MS = longPreferencesKey("last_played_position_ms")
        val SHAKE_TO_SKIP = booleanPreferencesKey("shake_to_skip")
        val SHAKE_SENSITIVITY = floatPreferencesKey("shake_sensitivity")
        val KEEP_SCREEN_ON_PLAYER = booleanPreferencesKey("keep_screen_on_player")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val DOUBLE_TAP_SEEK = booleanPreferencesKey("double_tap_seek")
        val SWIPE_ARTWORK_SKIP = booleanPreferencesKey("swipe_artwork_skip")
        val SHOW_SEEK_STEP_BUTTONS = booleanPreferencesKey("show_seek_step_buttons")
        val SHOW_REMAINING_TIME = booleanPreferencesKey("show_remaining_time")
        val CAR_MODE_LARGE = booleanPreferencesKey("car_mode_large")
        val LYRICS_FONT_SCALE = stringPreferencesKey("lyrics_font_scale")
        val LYRICS_ALIGNMENT = stringPreferencesKey("lyrics_alignment")
        val LYRICS_AUTO_SCROLL = booleanPreferencesKey("lyrics_auto_scroll")
        val AUTO_FETCH_LYRICS = booleanPreferencesKey("auto_fetch_lyrics")
        val HOME_LAYOUT_COMPACT = booleanPreferencesKey("home_layout_compact")
        val SHOW_HOME_SEARCH_BAR = booleanPreferencesKey("show_home_search_bar")
        val SHOW_HOME_HUD_CHIPS = booleanPreferencesKey("show_home_hud_chips")
        val SHOW_HOME_SINGERS_ROW = booleanPreferencesKey("show_home_singers_row")
        val SHOW_HOME_CHARTS = booleanPreferencesKey("show_home_charts")
        val SHOW_HOME_RADIO = booleanPreferencesKey("show_home_radio")
        val SHOW_HOME_PLAYLISTS = booleanPreferencesKey("show_home_playlists")
        val SHOW_HOME_RECENT = booleanPreferencesKey("show_home_recent")
        val LOCK_QUEUE_EDITS = booleanPreferencesKey("lock_queue_edits")
        val AUTO_CACHE_LIMIT_TRACKS = intPreferencesKey("auto_cache_limit_tracks")
        val PURE_ORIGINAL_V2 = booleanPreferencesKey("pure_original_v2")
        val INSTALLED_EXTENSIONS = stringSetPreferencesKey("installed_extensions")
        val ENABLED_EXTENSIONS = stringSetPreferencesKey("enabled_extensions")
        val ENABLED_API_PROVIDERS = stringSetPreferencesKey("enabled_api_providers")
        val OPEN_APIS_V3 = booleanPreferencesKey("open_apis_v3")
        val OPEN_APIS_V4 = booleanPreferencesKey("open_apis_v4")
        val OPEN_APIS_V5 = booleanPreferencesKey("open_apis_v5")
        val OPEN_APIS_200_V6 = booleanPreferencesKey("open_apis_200_v6")
        val OPEN_APIS_1000_V7 = booleanPreferencesKey("open_apis_1000_v7")
        val OPEN_APIS_5000_V8 = booleanPreferencesKey("open_apis_5000_v8")
        val OPEN_APIS_1M_V10 = booleanPreferencesKey("open_apis_1m_v10")
        val OPEN_APIS_2M_V11 = booleanPreferencesKey("open_apis_2m_v11")
        val OPEN_APIS_500_V12 = booleanPreferencesKey("open_apis_500_v12")
        val NEURAL_HARMONIC_ENHANCER = booleanPreferencesKey("neural_harmonic_enhancer")
        val SOLFEGGIO_432HZ = booleanPreferencesKey("solfeggio_432hz")
        val CUSTOM_API_URL = stringPreferencesKey("custom_api_url")
        val PRO_MATRIX_ACTIVE_IDS = stringSetPreferencesKey("pro_matrix_active_ids")
        val NOW_PLAYING_FROSTED_BACKDROP = booleanPreferencesKey("now_playing_frosted_backdrop")
        val SONG_VIDEO_MODE_ALLOWED = booleanPreferencesKey("song_video_mode_allowed")
        val OUTPUT_PRECISION = stringPreferencesKey("audio_output_precision")
        val PREFER_USB_DAC = booleanPreferencesKey("prefer_usb_dac")
        val BIT_PERFECT_OUTPUT = booleanPreferencesKey("bit_perfect_output")
        val ALLOW_DACS_WITHOUT_VOL_CTRL = booleanPreferencesKey("allow_dacs_without_vol_ctrl")
        val CONVERT_LOWER_SPEC_DACS = booleanPreferencesKey("convert_lower_spec_dacs")
        val IN_APP_VOLUME_CONTROL = booleanPreferencesKey("in_app_volume_control")
        val IN_APP_VOLUME = floatPreferencesKey("in_app_volume")
        val VIDEO_IN_MINI_PLAYER = booleanPreferencesKey("video_in_mini_player")
    }

    val preferencesFlow: Flow<SoundLoopPreferences> = context.soundLoopDataStore.data.map { prefs ->
        val presetName = prefs[Keys.EQ_PRESET] ?: EqualizerPreset.FLAT.name
        val preset = runCatching { EqualizerPreset.valueOf(presetName) }.getOrDefault(EqualizerPreset.FLAT)
        val rawBands = prefs[Keys.EQ_BANDS]
        val bands = rawBands?.split(",")?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 5 }
            ?: preset.bands

        val quality = enumOrDefault(prefs[Keys.AUDIO_QUALITY], AudioQuality.LOSSLESS_FLAC)
        val smoothness = enumOrDefault(prefs[Keys.SMOOTHNESS_MODE], PlaybackSmoothnessMode.ULTRA_SMOOTH)
        val profile = enumOrDefault(prefs[Keys.SOUND_PROFILE], SoundProfile.ORIGINAL_PURE)
        val wallpaper = enumOrDefault(prefs[Keys.LIVE_WALLPAPER], LiveWallpaperTheme.OBSIDIAN_NEON)
        val accent = enumOrDefault(prefs[Keys.ACCENT_COLOR], AppAccentColor.EMERALD)
        val deckStyle = enumOrDefault(prefs[Keys.PLAYER_DECK_STYLE], PlayerDeckStyle.CLASSIC_ART)
        val visualizerPattern = enumOrDefault(prefs[Keys.VISUALIZER_PATTERN], VisualizerPattern.BARS_SPECTRUM)
        val cornerStyle = enumOrDefault(prefs[Keys.ARTWORK_CORNER_STYLE], ArtworkCornerStyle.ROUNDED)
        val miniProgressStyle = enumOrDefault(prefs[Keys.MINI_PLAYER_PROGRESS_STYLE], MiniPlayerProgressStyle.THIN_BAR)
        val crossfadeCurve = enumOrDefault(prefs[Keys.CROSSFADE_CURVE], CrossfadeCurve.SMOOTH_S_CURVE)
        val limiterPreset = enumOrDefault(prefs[Keys.LIMITER_PRESET], LimiterPreset.BALANCED)
        val lyricsFontScale = enumOrDefault(prefs[Keys.LYRICS_FONT_SCALE], LyricsFontScale.NORMAL)
        val lyricsAlignment = enumOrDefault(prefs[Keys.LYRICS_ALIGNMENT], LyricsTextAlignment.START)

        val defaultInstalled = setOf("WORLD_STREAM_PRO", "BOLLYWOOD_HQ", "BHOJPURI_BLAST")
        val installedExts = prefs[Keys.INSTALLED_EXTENSIONS] ?: defaultInstalled
        val enabledExts = prefs[Keys.ENABLED_EXTENSIONS] ?: defaultInstalled
        val defaultApiProviders = MusicApiProvider.entries.map { it.id }.toSet()
        val storedApis = prefs[Keys.ENABLED_API_PROVIDERS]
        val enabledApis = when {
            storedApis == null -> defaultApiProviders
            prefs[Keys.OPEN_APIS_500_V12] != true -> storedApis + defaultApiProviders
            else -> storedApis
        }

        SoundLoopPreferences(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            frostedGlassEnabled = prefs[Keys.FROSTED_GLASS_ENABLED] ?: true,
            amoledPureBlackBg = prefs[Keys.AMOLED_PURE_BLACK] ?: false,
            liveWallpaperTheme = wallpaper,
            accentColor = accent,
            playerDeckStyle = deckStyle,
            visualizerPattern = visualizerPattern,
            artworkCornerStyle = cornerStyle,
            miniPlayerProgressStyle = miniProgressStyle,
            offlineMode = prefs[Keys.OFFLINE_MODE] ?: false,
            wifiOnlyDownload = prefs[Keys.WIFI_ONLY_DOWNLOAD] ?: false,
            audioQuality = quality,
            smoothnessMode = smoothness,
            soundProfile = profile,
            softFadeEnabled = prefs[Keys.SOFT_FADE_ENABLED] ?: true,
            playPauseFadeMs = (prefs[Keys.PLAY_PAUSE_FADE_MS] ?: 180).coerceIn(0, 800),
            crossfadeCurve = crossfadeCurve,
            volumeLevelingEnabled = prefs[Keys.VOLUME_LEVELING] ?: false,
            limiterPreset = limiterPreset,
            skipSilenceEnabled = prefs[Keys.SKIP_SILENCE] ?: false,
            masterOutputTrim = (prefs[Keys.MASTER_OUTPUT_TRIM] ?: 1.0f).coerceIn(0.60f, 1.0f),
            crossfadeSeconds = prefs[Keys.CROSSFADE_SECONDS] ?: 4,
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            pitchSemitones = prefs[Keys.PITCH_SEMITONES] ?: 0f,
            preservePitchEnabled = prefs[Keys.PRESERVE_PITCH] ?: true,
            nightcoreEnabled = prefs[Keys.NIGHTCORE_ENABLED] ?: false,
            slowedReverbEnabled = prefs[Keys.SLOWED_REVERB_ENABLED] ?: false,
            lofiFilterEnabled = prefs[Keys.LOFI_FILTER_ENABLED] ?: false,
            spatial8dEnabled = prefs[Keys.SPATIAL_8D_ENABLED] ?: false,
            lyricsVoiceEnabled = false,
            hiResClarityEnabled = prefs[Keys.HI_RES_CLARITY] ?: false,
            preampGainMb = (prefs[Keys.PREAMP_GAIN_MB] ?: 280).coerceIn(0, 1000),
            channelBalance = (prefs[Keys.CHANNEL_BALANCE] ?: 0f).coerceIn(-1f, 1f),
            monoDownmixEnabled = prefs[Keys.MONO_DOWNMIX] ?: false,
            equalizerEnabled = prefs[Keys.EQ_ENABLED] ?: false,
            eqPreset = preset,
            eqBandLevelsDb = bands,
            bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 0,
            virtualizerStrength = prefs[Keys.VIRTUALIZER] ?: 0,
            reverbPreset = prefs[Keys.REVERB_PRESET] ?: 0,
            gaplessPlaybackEnabled = prefs[Keys.GAPLESS_PLAYBACK] ?: true,
            pauseOnHeadsetUnplug = prefs[Keys.PAUSE_HEADSET_UNPLUG] ?: true,
            pauseOnAudioFocusLoss = prefs[Keys.PAUSE_AUDIO_FOCUS_LOSS] ?: true,
            autoPlayRelatedEnabled = prefs[Keys.AUTO_PLAY_RELATED] ?: true,
            fadeOutOnSleepEnabled = prefs[Keys.FADE_OUT_ON_SLEEP] ?: true,
            seekStepSeconds = (prefs[Keys.SEEK_STEP_SECONDS] ?: 10).coerceIn(5, 30),
            replayThresholdSeconds = (prefs[Keys.REPLAY_THRESHOLD_SECONDS] ?: 4).coerceIn(2, 10),
            autoResumeLastTrack = prefs[Keys.AUTO_RESUME_LAST_TRACK] ?: true,
            lastPlayedTrackId = prefs[Keys.LAST_PLAYED_TRACK_ID] ?: "",
            lastPlayedPositionMs = prefs[Keys.LAST_PLAYED_POSITION_MS] ?: 0L,
            shakeToSkipEnabled = prefs[Keys.SHAKE_TO_SKIP] ?: false,
            shakeSensitivity = (prefs[Keys.SHAKE_SENSITIVITY] ?: 1.0f).coerceIn(0.6f, 1.6f),
            keepScreenOnPlayer = prefs[Keys.KEEP_SCREEN_ON_PLAYER] ?: false,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            doubleTapSeekEnabled = prefs[Keys.DOUBLE_TAP_SEEK] ?: true,
            swipeArtworkToSkip = prefs[Keys.SWIPE_ARTWORK_SKIP] ?: true,
            showSeekStepButtons = prefs[Keys.SHOW_SEEK_STEP_BUTTONS] ?: true,
            showRemainingTime = prefs[Keys.SHOW_REMAINING_TIME] ?: true,
            carModeLargeControls = prefs[Keys.CAR_MODE_LARGE] ?: false,
            lyricsFontScale = lyricsFontScale,
            lyricsAlignment = lyricsAlignment,
            lyricsAutoScroll = prefs[Keys.LYRICS_AUTO_SCROLL] ?: true,
            autoFetchLyricsEnabled = prefs[Keys.AUTO_FETCH_LYRICS] ?: true,
            homeLayoutCompact = prefs[Keys.HOME_LAYOUT_COMPACT] ?: false,
            showHomeSearchBar = prefs[Keys.SHOW_HOME_SEARCH_BAR] ?: true,
            showHomeHudChips = prefs[Keys.SHOW_HOME_HUD_CHIPS] ?: true,
            showHomeSingersRow = prefs[Keys.SHOW_HOME_SINGERS_ROW] ?: true,
            showHomeCharts = prefs[Keys.SHOW_HOME_CHARTS] ?: true,
            showHomeRadio = prefs[Keys.SHOW_HOME_RADIO] ?: true,
            showHomePlaylists = prefs[Keys.SHOW_HOME_PLAYLISTS] ?: true,
            showHomeRecent = prefs[Keys.SHOW_HOME_RECENT] ?: true,
            lockQueueEdits = prefs[Keys.LOCK_QUEUE_EDITS] ?: false,
            autoCacheLimitTracks = prefs[Keys.AUTO_CACHE_LIMIT_TRACKS] ?: 0,
            installedExtensionCodes = installedExts,
            enabledExtensionCodes = enabledExts,
            enabledApiProviders = enabledApis,
            neuralHarmonicEnhancer = prefs[Keys.NEURAL_HARMONIC_ENHANCER] ?: false,
            solfeggio432Hz = prefs[Keys.SOLFEGGIO_432HZ] ?: false,
            customApiUrl = prefs[Keys.CUSTOM_API_URL] ?: "",
            proMatrixActiveIds = prefs[Keys.PRO_MATRIX_ACTIVE_IDS] ?: emptySet(),
            nowPlayingFrostedBackdrop = prefs[Keys.NOW_PLAYING_FROSTED_BACKDROP] ?: true,
            songVideoModeAllowed = prefs[Keys.SONG_VIDEO_MODE_ALLOWED] ?: false,
            outputPrecision = enumOrDefault(prefs[Keys.OUTPUT_PRECISION], AudioOutputPrecision.FLOAT_32),
            preferUsbDac = prefs[Keys.PREFER_USB_DAC] ?: true,
            bitPerfectOutput = prefs[Keys.BIT_PERFECT_OUTPUT] ?: true,
            allowDacsWithoutVolumeControl = prefs[Keys.ALLOW_DACS_WITHOUT_VOL_CTRL] ?: false,
            convertLowerSpecDacs = prefs[Keys.CONVERT_LOWER_SPEC_DACS] ?: false,
            inAppVolumeControl = prefs[Keys.IN_APP_VOLUME_CONTROL] ?: false,
            inAppVolume = (prefs[Keys.IN_APP_VOLUME] ?: 1.0f).coerceIn(0f, 1f),
            videoInMiniPlayer = prefs[Keys.VIDEO_IN_MINI_PLAYER] ?: false
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }

    suspend fun ensurePureOriginalAudioOnce() = update { prefs ->
        if (prefs[Keys.PURE_ORIGINAL_V2] != true) {
            prefs[Keys.PURE_ORIGINAL_V2] = true
            prefs[Keys.LYRICS_VOICE_ENABLED] = false
            prefs[Keys.HI_RES_CLARITY] = false
            prefs[Keys.EQ_ENABLED] = false
            prefs[Keys.EQ_PRESET] = EqualizerPreset.FLAT.name
            prefs[Keys.EQ_BANDS] = EqualizerPreset.FLAT.bands.joinToString(",")
            prefs[Keys.BASS_BOOST] = 0
            prefs[Keys.VIRTUALIZER] = 0
            prefs[Keys.REVERB_PRESET] = 0
            prefs[Keys.PLAYBACK_SPEED] = 1.0f
            prefs[Keys.PITCH_SEMITONES] = 0f
            prefs[Keys.SOUND_PROFILE] = SoundProfile.ORIGINAL_PURE.name
            prefs[Keys.SMOOTHNESS_MODE] = PlaybackSmoothnessMode.ULTRA_SMOOTH.name
            prefs[Keys.LIVE_WALLPAPER] = LiveWallpaperTheme.OBSIDIAN_NEON.name
            prefs[Keys.SOFT_FADE_ENABLED] = true
            prefs[Keys.VOLUME_LEVELING] = false
            prefs[Keys.SKIP_SILENCE] = false
            prefs[Keys.MASTER_OUTPUT_TRIM] = 1.0f
        }
        if (prefs[Keys.OPEN_APIS_V3] != true) {
            prefs[Keys.OPEN_APIS_V3] = true
            val existing = prefs[Keys.ENABLED_API_PROVIDERS] ?: MusicApiProvider.entries.map { it.id }.toSet()
            prefs[Keys.ENABLED_API_PROVIDERS] = existing + setOf("WIKIMEDIA", "LISTENBRAINZ", "OPENWHYD")
        }
        if (prefs[Keys.OPEN_APIS_V4] != true) {
            prefs[Keys.OPEN_APIS_V4] = true
            val existing = prefs[Keys.ENABLED_API_PROVIDERS] ?: MusicApiProvider.entries.map { it.id }.toSet()
            prefs[Keys.ENABLED_API_PROVIDERS] = existing + setOf("APPLE_INDIA", "DEEZER_CHARTS")
        }
        if (prefs[Keys.OPEN_APIS_V5] != true) {
            prefs[Keys.OPEN_APIS_V5] = true
            prefs[Keys.ENABLED_API_PROVIDERS] = MusicApiProvider.entries.map { it.id }.toSet()
        }
        if (prefs[Keys.OPEN_APIS_200_V6] != true) {
            prefs[Keys.OPEN_APIS_200_V6] = true
            prefs[Keys.ENABLED_API_PROVIDERS] = MusicApiProvider.entries.map { it.id }.toSet()
        }
        if (prefs[Keys.OPEN_APIS_1000_V7] != true) {
            prefs[Keys.OPEN_APIS_1000_V7] = true
            prefs[Keys.ENABLED_API_PROVIDERS] = MusicApiProvider.entries.map { it.id }.toSet()
        }
        if (prefs[Keys.OPEN_APIS_5000_V8] != true) {
            prefs[Keys.OPEN_APIS_5000_V8] = true
            prefs[Keys.ENABLED_API_PROVIDERS] = MusicApiProvider.entries.map { it.id }.toSet()
        }
        if (prefs[Keys.OPEN_APIS_1M_V10] != true) {
            prefs[Keys.OPEN_APIS_1M_V10] = true
            prefs[Keys.ENABLED_API_PROVIDERS] = MusicApiProvider.entries.map { it.id }.toSet()
        }
        if (prefs[Keys.OPEN_APIS_2M_V11] != true) {
            prefs[Keys.OPEN_APIS_2M_V11] = true
            prefs[Keys.ENABLED_API_PROVIDERS] = MusicApiProvider.entries.map { it.id }.toSet()
        }
        if (prefs[Keys.OPEN_APIS_500_V12] != true) {
            prefs[Keys.OPEN_APIS_500_V12] = true
            val existing = prefs[Keys.ENABLED_API_PROVIDERS] ?: emptySet()
            prefs[Keys.ENABLED_API_PROVIDERS] = existing + MusicApiProvider.entries.map { it.id }.toSet()
        }
    }

    suspend fun resetAllPreferences() = update { prefs ->
        val installed = prefs[Keys.INSTALLED_EXTENSIONS]
        val enabledExt = prefs[Keys.ENABLED_EXTENSIONS]
        val apis = prefs[Keys.ENABLED_API_PROVIDERS]
        val customUrl = prefs[Keys.CUSTOM_API_URL]
        prefs.clear()
        prefs[Keys.PURE_ORIGINAL_V2] = true
        prefs[Keys.OPEN_APIS_V3] = true
        prefs[Keys.OPEN_APIS_V4] = true
        prefs[Keys.OPEN_APIS_V5] = true
        prefs[Keys.OPEN_APIS_200_V6] = true
        prefs[Keys.OPEN_APIS_1000_V7] = true
        prefs[Keys.OPEN_APIS_5000_V8] = true
        prefs[Keys.OPEN_APIS_1M_V10] = true
        prefs[Keys.OPEN_APIS_2M_V11] = true
        prefs[Keys.OPEN_APIS_500_V12] = true
        if (installed != null) prefs[Keys.INSTALLED_EXTENSIONS] = installed
        if (enabledExt != null) prefs[Keys.ENABLED_EXTENSIONS] = enabledExt
        if (apis != null) prefs[Keys.ENABLED_API_PROVIDERS] = apis
        if (!customUrl.isNullOrBlank()) prefs[Keys.CUSTOM_API_URL] = customUrl
    }

    suspend fun applySoundProfile(profile: SoundProfile) = update { prefs ->
        prefs[Keys.SOUND_PROFILE] = profile.name
        when (profile) {
            SoundProfile.ORIGINAL_PURE -> {
                prefs[Keys.EQ_ENABLED] = false
                prefs[Keys.EQ_PRESET] = EqualizerPreset.FLAT.name
                prefs[Keys.EQ_BANDS] = EqualizerPreset.FLAT.bands.joinToString(",")
                prefs[Keys.BASS_BOOST] = 0
                prefs[Keys.VIRTUALIZER] = 0
                prefs[Keys.REVERB_PRESET] = 0
                prefs[Keys.HI_RES_CLARITY] = false
                prefs[Keys.VOLUME_LEVELING] = false
            }
            SoundProfile.VELVET_SMOOTH -> {
                prefs[Keys.EQ_ENABLED] = true
                prefs[Keys.EQ_PRESET] = EqualizerPreset.ACOUSTIC.name
                prefs[Keys.EQ_BANDS] = listOf(3, 2, 1, 2, -1).joinToString(",")
                prefs[Keys.BASS_BOOST] = 220
                prefs[Keys.VIRTUALIZER] = 0
                prefs[Keys.REVERB_PRESET] = 0
                prefs[Keys.VOLUME_LEVELING] = true
                prefs[Keys.SOFT_FADE_ENABLED] = true
            }
            SoundProfile.CRYSTAL_VOCAL -> {
                prefs[Keys.EQ_ENABLED] = true
                prefs[Keys.EQ_PRESET] = EqualizerPreset.VOCAL_CLARITY.name
                prefs[Keys.EQ_BANDS] = listOf(-1, 1, 5, 4, 2).joinToString(",")
                prefs[Keys.BASS_BOOST] = 120
                prefs[Keys.VIRTUALIZER] = 0
                prefs[Keys.REVERB_PRESET] = 0
                prefs[Keys.HI_RES_CLARITY] = true
            }
            SoundProfile.WARM_ANALOG -> {
                prefs[Keys.EQ_ENABLED] = true
                prefs[Keys.EQ_PRESET] = EqualizerPreset.ACOUSTIC.name
                prefs[Keys.EQ_BANDS] = listOf(4, 3, 1, 0, -2).joinToString(",")
                prefs[Keys.BASS_BOOST] = 280
                prefs[Keys.VIRTUALIZER] = 0
                prefs[Keys.REVERB_PRESET] = 1
                prefs[Keys.VOLUME_LEVELING] = true
            }
            SoundProfile.DEEP_SUB_BASS -> {
                prefs[Keys.EQ_ENABLED] = true
                prefs[Keys.EQ_PRESET] = EqualizerPreset.BASS_BOOST.name
                prefs[Keys.EQ_BANDS] = listOf(6, 4, 1, 2, 2).joinToString(",")
                prefs[Keys.BASS_BOOST] = 480
                prefs[Keys.VIRTUALIZER] = 0
                prefs[Keys.REVERB_PRESET] = 0
                prefs[Keys.VOLUME_LEVELING] = true
            }
            SoundProfile.HI_FI_STAGE -> {
                prefs[Keys.EQ_ENABLED] = true
                prefs[Keys.EQ_PRESET] = EqualizerPreset.ELECTRONIC.name
                prefs[Keys.EQ_BANDS] = listOf(4, 2, 2, 4, 5).joinToString(",")
                prefs[Keys.BASS_BOOST] = 240
                prefs[Keys.VIRTUALIZER] = 180
                prefs[Keys.REVERB_PRESET] = 1
                prefs[Keys.HI_RES_CLARITY] = true
            }
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) = update { it[Keys.DARK_THEME] = enabled }
    suspend fun setDynamicColor(enabled: Boolean) = update { it[Keys.DYNAMIC_COLOR] = enabled }
    suspend fun setFrostedGlassEnabled(enabled: Boolean) = update { it[Keys.FROSTED_GLASS_ENABLED] = enabled }
    suspend fun setAmoledPureBlackBg(enabled: Boolean) = update { it[Keys.AMOLED_PURE_BLACK] = enabled }
    suspend fun setLiveWallpaperTheme(theme: LiveWallpaperTheme) = update { it[Keys.LIVE_WALLPAPER] = theme.name }
    suspend fun setAccentColor(accent: AppAccentColor) = update { it[Keys.ACCENT_COLOR] = accent.name }
    suspend fun setPlayerDeckStyle(style: PlayerDeckStyle) = update { it[Keys.PLAYER_DECK_STYLE] = style.name }
    suspend fun setVisualizerPattern(pattern: VisualizerPattern) = update { it[Keys.VISUALIZER_PATTERN] = pattern.name }
    suspend fun setArtworkCornerStyle(style: ArtworkCornerStyle) = update { it[Keys.ARTWORK_CORNER_STYLE] = style.name }
    suspend fun setMiniPlayerProgressStyle(style: MiniPlayerProgressStyle) = update { it[Keys.MINI_PLAYER_PROGRESS_STYLE] = style.name }
    suspend fun setOfflineMode(enabled: Boolean) = update { it[Keys.OFFLINE_MODE] = enabled }
    suspend fun setWifiOnlyDownload(enabled: Boolean) = update { it[Keys.WIFI_ONLY_DOWNLOAD] = enabled }
    suspend fun setAudioQuality(quality: AudioQuality) = update { it[Keys.AUDIO_QUALITY] = quality.name }
    suspend fun setSmoothnessMode(mode: PlaybackSmoothnessMode) = update { it[Keys.SMOOTHNESS_MODE] = mode.name }
    suspend fun setSoftFadeEnabled(enabled: Boolean) = update { it[Keys.SOFT_FADE_ENABLED] = enabled }
    suspend fun setPlayPauseFadeMs(ms: Int) = update { it[Keys.PLAY_PAUSE_FADE_MS] = ms.coerceIn(0, 800) }
    suspend fun setCrossfadeCurve(curve: CrossfadeCurve) = update { it[Keys.CROSSFADE_CURVE] = curve.name }
    suspend fun setVolumeLevelingEnabled(enabled: Boolean) = update { it[Keys.VOLUME_LEVELING] = enabled }
    suspend fun setLimiterPreset(preset: LimiterPreset) = update { it[Keys.LIMITER_PRESET] = preset.name }
    suspend fun setSkipSilenceEnabled(enabled: Boolean) = update { it[Keys.SKIP_SILENCE] = enabled }
    suspend fun setMasterOutputTrim(trim: Float) = update { it[Keys.MASTER_OUTPUT_TRIM] = trim.coerceIn(0.60f, 1.0f) }
    suspend fun setCrossfadeSeconds(seconds: Int) = update { it[Keys.CROSSFADE_SECONDS] = seconds.coerceIn(0, 12) }
    suspend fun setPlaybackSpeed(speed: Float) = update { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.25f, 2.5f) }
    suspend fun setPitchSemitones(semitones: Float) = update { it[Keys.PITCH_SEMITONES] = semitones.coerceIn(-12f, 12f) }
    suspend fun setPreservePitchEnabled(enabled: Boolean) = update { it[Keys.PRESERVE_PITCH] = enabled }
    suspend fun setLyricsVoiceEnabled(enabled: Boolean) = update { it[Keys.LYRICS_VOICE_ENABLED] = enabled }
    suspend fun setHiResClarityEnabled(enabled: Boolean) = update { it[Keys.HI_RES_CLARITY] = enabled }
    suspend fun setPreampGainMb(gainMb: Int) = update { it[Keys.PREAMP_GAIN_MB] = gainMb.coerceIn(0, 1000) }
    suspend fun setChannelBalance(balance: Float) = update { it[Keys.CHANNEL_BALANCE] = balance.coerceIn(-1f, 1f) }
    suspend fun setMonoDownmixEnabled(enabled: Boolean) = update { it[Keys.MONO_DOWNMIX] = enabled }
    suspend fun setNeuralHarmonicEnhancer(enabled: Boolean) = update { it[Keys.NEURAL_HARMONIC_ENHANCER] = enabled }
    suspend fun setSolfeggio432Hz(enabled: Boolean) = update { it[Keys.SOLFEGGIO_432HZ] = enabled }
    suspend fun setEqualizerEnabled(enabled: Boolean) = update { it[Keys.EQ_ENABLED] = enabled }

    suspend fun setEqPreset(preset: EqualizerPreset) = update {
        it[Keys.EQ_PRESET] = preset.name
        it[Keys.EQ_BANDS] = preset.bands.joinToString(",")
    }

    suspend fun setCustomEqBands(bands: List<Int>) = update {
        it[Keys.EQ_PRESET] = EqualizerPreset.CUSTOM.name
        it[Keys.EQ_BANDS] = bands.joinToString(",")
    }

    suspend fun setBassBoost(strength: Int) = update { it[Keys.BASS_BOOST] = strength.coerceIn(0, 1000) }
    suspend fun setVirtualizer(strength: Int) = update { it[Keys.VIRTUALIZER] = strength.coerceIn(0, 1000) }
    suspend fun setReverbPreset(preset: Int) = update { it[Keys.REVERB_PRESET] = preset.coerceIn(0, 4) }

    suspend fun setGaplessPlaybackEnabled(enabled: Boolean) = update { it[Keys.GAPLESS_PLAYBACK] = enabled }
    suspend fun setPauseOnHeadsetUnplug(enabled: Boolean) = update { it[Keys.PAUSE_HEADSET_UNPLUG] = enabled }
    suspend fun setPauseOnAudioFocusLoss(enabled: Boolean) = update { it[Keys.PAUSE_AUDIO_FOCUS_LOSS] = enabled }
    suspend fun setAutoPlayRelatedEnabled(enabled: Boolean) = update { it[Keys.AUTO_PLAY_RELATED] = enabled }
    suspend fun setFadeOutOnSleepEnabled(enabled: Boolean) = update { it[Keys.FADE_OUT_ON_SLEEP] = enabled }
    suspend fun setSeekStepSeconds(seconds: Int) = update { it[Keys.SEEK_STEP_SECONDS] = seconds.coerceIn(5, 30) }
    suspend fun setReplayThresholdSeconds(seconds: Int) = update { it[Keys.REPLAY_THRESHOLD_SECONDS] = seconds.coerceIn(2, 10) }
    suspend fun setAutoResumeLastTrack(enabled: Boolean) = update { it[Keys.AUTO_RESUME_LAST_TRACK] = enabled }

    suspend fun saveLastPlayedSession(trackId: String, positionMs: Long) = update {
        it[Keys.LAST_PLAYED_TRACK_ID] = trackId
        it[Keys.LAST_PLAYED_POSITION_MS] = positionMs.coerceAtLeast(0L)
    }

    suspend fun setShakeToSkipEnabled(enabled: Boolean) = update { it[Keys.SHAKE_TO_SKIP] = enabled }
    suspend fun setShakeSensitivity(sensitivity: Float) = update { it[Keys.SHAKE_SENSITIVITY] = sensitivity.coerceIn(0.6f, 1.6f) }
    suspend fun setKeepScreenOnPlayer(enabled: Boolean) = update { it[Keys.KEEP_SCREEN_ON_PLAYER] = enabled }
    suspend fun setHapticFeedbackEnabled(enabled: Boolean) = update { it[Keys.HAPTIC_FEEDBACK] = enabled }
    suspend fun setDoubleTapSeekEnabled(enabled: Boolean) = update { it[Keys.DOUBLE_TAP_SEEK] = enabled }
    suspend fun setSwipeArtworkToSkip(enabled: Boolean) = update { it[Keys.SWIPE_ARTWORK_SKIP] = enabled }
    suspend fun setShowSeekStepButtons(enabled: Boolean) = update { it[Keys.SHOW_SEEK_STEP_BUTTONS] = enabled }
    suspend fun setShowRemainingTime(enabled: Boolean) = update { it[Keys.SHOW_REMAINING_TIME] = enabled }
    suspend fun setCarModeLargeControls(enabled: Boolean) = update { it[Keys.CAR_MODE_LARGE] = enabled }

    suspend fun setLyricsFontScale(scale: LyricsFontScale) = update { it[Keys.LYRICS_FONT_SCALE] = scale.name }
    suspend fun setLyricsAlignment(alignment: LyricsTextAlignment) = update { it[Keys.LYRICS_ALIGNMENT] = alignment.name }
    suspend fun setLyricsAutoScroll(enabled: Boolean) = update { it[Keys.LYRICS_AUTO_SCROLL] = enabled }
    suspend fun setAutoFetchLyricsEnabled(enabled: Boolean) = update { it[Keys.AUTO_FETCH_LYRICS] = enabled }

    suspend fun setHomeLayoutCompact(enabled: Boolean) = update { it[Keys.HOME_LAYOUT_COMPACT] = enabled }
    suspend fun setShowHomeSearchBar(enabled: Boolean) = update { it[Keys.SHOW_HOME_SEARCH_BAR] = enabled }
    suspend fun setShowHomeHudChips(enabled: Boolean) = update { it[Keys.SHOW_HOME_HUD_CHIPS] = enabled }
    suspend fun setShowHomeSingersRow(enabled: Boolean) = update { it[Keys.SHOW_HOME_SINGERS_ROW] = enabled }
    suspend fun setShowHomeCharts(enabled: Boolean) = update { it[Keys.SHOW_HOME_CHARTS] = enabled }
    suspend fun setShowHomeRadio(enabled: Boolean) = update { it[Keys.SHOW_HOME_RADIO] = enabled }
    suspend fun setShowHomePlaylists(enabled: Boolean) = update { it[Keys.SHOW_HOME_PLAYLISTS] = enabled }
    suspend fun setShowHomeRecent(enabled: Boolean) = update { it[Keys.SHOW_HOME_RECENT] = enabled }
    suspend fun setLockQueueEdits(enabled: Boolean) = update { it[Keys.LOCK_QUEUE_EDITS] = enabled }
    suspend fun setAutoCacheLimitTracks(limit: Int) = update { it[Keys.AUTO_CACHE_LIMIT_TRACKS] = limit.coerceAtLeast(0) }

    suspend fun setNightcoreEnabled(enabled: Boolean) = update { prefs ->
        prefs[Keys.NIGHTCORE_ENABLED] = enabled
        if (enabled) {
            prefs[Keys.SLOWED_REVERB_ENABLED] = false
            prefs[Keys.LOFI_FILTER_ENABLED] = false
            prefs[Keys.PLAYBACK_SPEED] = 1.25f
            prefs[Keys.PITCH_SEMITONES] = 2f
        } else {
            prefs[Keys.PLAYBACK_SPEED] = 1.0f
            prefs[Keys.PITCH_SEMITONES] = 0f
        }
    }

    suspend fun setSlowedReverbEnabled(enabled: Boolean) = update { prefs ->
        prefs[Keys.SLOWED_REVERB_ENABLED] = enabled
        if (enabled) {
            prefs[Keys.NIGHTCORE_ENABLED] = false
            prefs[Keys.LOFI_FILTER_ENABLED] = false
            prefs[Keys.PLAYBACK_SPEED] = 0.85f
            prefs[Keys.PITCH_SEMITONES] = -1f
            prefs[Keys.REVERB_PRESET] = 3
            prefs[Keys.EQ_ENABLED] = true
        } else {
            prefs[Keys.PLAYBACK_SPEED] = 1.0f
            prefs[Keys.PITCH_SEMITONES] = 0f
            prefs[Keys.REVERB_PRESET] = 0
        }
    }

    suspend fun setLofiFilterEnabled(enabled: Boolean) = update { prefs ->
        prefs[Keys.LOFI_FILTER_ENABLED] = enabled
        if (enabled) {
            prefs[Keys.NIGHTCORE_ENABLED] = false
            prefs[Keys.SLOWED_REVERB_ENABLED] = false
            prefs[Keys.EQ_ENABLED] = true
            prefs[Keys.EQ_PRESET] = EqualizerPreset.LATE_NIGHT.name
            prefs[Keys.EQ_BANDS] = listOf(2, 3, 1, -4, -6).joinToString(",")
            prefs[Keys.REVERB_PRESET] = 1
            prefs[Keys.PLAYBACK_SPEED] = 0.94f
            prefs[Keys.PITCH_SEMITONES] = -0.5f
        } else {
            prefs[Keys.EQ_PRESET] = EqualizerPreset.FLAT.name
            prefs[Keys.EQ_BANDS] = EqualizerPreset.FLAT.bands.joinToString(",")
            prefs[Keys.REVERB_PRESET] = 0
            prefs[Keys.PLAYBACK_SPEED] = 1.0f
            prefs[Keys.PITCH_SEMITONES] = 0f
        }
    }

    suspend fun setSpatial8dEnabled(enabled: Boolean) = update { prefs ->
        prefs[Keys.SPATIAL_8D_ENABLED] = enabled
        if (enabled) {
            prefs[Keys.EQ_ENABLED] = true
            prefs[Keys.VIRTUALIZER] = 650
            prefs[Keys.REVERB_PRESET] = 2
        } else {
            prefs[Keys.CHANNEL_BALANCE] = 0f
        }
    }

    suspend fun setOutputPrecision(precision: AudioOutputPrecision) = update {
        it[Keys.OUTPUT_PRECISION] = precision.name
        if (precision != AudioOutputPrecision.PCM_16) {
            it[Keys.AUDIO_QUALITY] = AudioQuality.LOSSLESS_FLAC.name
        }
    }

    suspend fun setPreferUsbDac(enabled: Boolean) = update { it[Keys.PREFER_USB_DAC] = enabled }
    suspend fun setBitPerfectOutput(enabled: Boolean) = update { it[Keys.BIT_PERFECT_OUTPUT] = enabled }
    suspend fun setAllowDacsWithoutVolumeControl(enabled: Boolean) = update { it[Keys.ALLOW_DACS_WITHOUT_VOL_CTRL] = enabled }
    suspend fun setConvertLowerSpecDacs(enabled: Boolean) = update { it[Keys.CONVERT_LOWER_SPEC_DACS] = enabled }
    suspend fun setInAppVolumeControl(enabled: Boolean) = update { it[Keys.IN_APP_VOLUME_CONTROL] = enabled }
    suspend fun setInAppVolume(volume: Float) = update { it[Keys.IN_APP_VOLUME] = volume.coerceIn(0f, 1f) }
    suspend fun setVideoInMiniPlayer(enabled: Boolean) = update { it[Keys.VIDEO_IN_MINI_PLAYER] = enabled }

    suspend fun installExtensionCode(code: String) = update { prefs ->
        val current = prefs[Keys.INSTALLED_EXTENSIONS] ?: setOf("WORLD_STREAM_PRO", "BOLLYWOOD_HQ", "BHOJPURI_BLAST")
        prefs[Keys.INSTALLED_EXTENSIONS] = current + code.uppercase()
        val currentEnabled = prefs[Keys.ENABLED_EXTENSIONS] ?: setOf("WORLD_STREAM_PRO", "BOLLYWOOD_HQ", "BHOJPURI_BLAST")
        prefs[Keys.ENABLED_EXTENSIONS] = currentEnabled + code.uppercase()
    }

    suspend fun toggleExtensionCode(code: String, enabled: Boolean) = update { prefs ->
        val currentEnabled = prefs[Keys.ENABLED_EXTENSIONS] ?: setOf("WORLD_STREAM_PRO", "BOLLYWOOD_HQ", "BHOJPURI_BLAST")
        prefs[Keys.ENABLED_EXTENSIONS] = if (enabled) currentEnabled + code.uppercase() else currentEnabled - code.uppercase()
    }

    suspend fun setCustomApiUrl(url: String) = update { it[Keys.CUSTOM_API_URL] = url }

    suspend fun setApiProviderEnabled(providerId: String, enabled: Boolean) = update { prefs ->
        val defaultAll = MusicApiProvider.entries.map { it.id }.toSet()
        val current = prefs[Keys.ENABLED_API_PROVIDERS] ?: defaultAll
        prefs[Keys.ENABLED_API_PROVIDERS] = if (enabled) current + providerId else current - providerId
    }

    suspend fun setAllApiProvidersEnabled() = update { prefs ->
        prefs[Keys.ENABLED_API_PROVIDERS] = MusicApiProvider.entries.map { it.id }.toSet()
    }

    suspend fun applyProMatrixSetting(
        setting: ProMatrixSetting,
        siblingsToClear: Set<String> = emptySet()
    ) = update { prefs ->
        val currentActive = (prefs[Keys.PRO_MATRIX_ACTIVE_IDS] ?: emptySet()) - siblingsToClear
        when (val ef = setting.effect) {
            is ProMatrixEffect.AcousticSignature -> {
                prefs[Keys.EQ_ENABLED] = true
                prefs[Keys.EQ_PRESET] = EqualizerPreset.CUSTOM.name
                prefs[Keys.EQ_BANDS] = ef.bandsDb.joinToString(",")
                prefs[Keys.BASS_BOOST] = ef.bassBoost.coerceIn(0, 1000)
                prefs[Keys.VIRTUALIZER] = ef.virtualizer.coerceIn(0, 1000)
                prefs[Keys.REVERB_PRESET] = ef.reverb.coerceIn(0, 4)
                prefs[Keys.PREAMP_GAIN_MB] = ef.preampMb.coerceIn(-600, 600)
                prefs[Keys.HI_RES_CLARITY] = ef.hiResClarity
                prefs[Keys.LIMITER_PRESET] = ef.limiter.name
                prefs[Keys.NEURAL_HARMONIC_ENHANCER] = ef.neuralHarmonic
                ef.soundProfile?.let { prefs[Keys.SOUND_PROFILE] = it.name }
                prefs[Keys.PRO_MATRIX_ACTIVE_IDS] = currentActive + setting.id
            }
            is ProMatrixEffect.BrainwaveAlchemy -> {
                prefs[Keys.SOLFEGGIO_432HZ] = ef.solfeggio432Hz
                prefs[Keys.SPATIAL_8D_ENABLED] = ef.spatial8d
                prefs[Keys.SLOWED_REVERB_ENABLED] = ef.slowedReverb
                prefs[Keys.NIGHTCORE_ENABLED] = ef.nightcore
                prefs[Keys.LOFI_FILTER_ENABLED] = ef.lofiFilter
                prefs[Keys.PLAYBACK_SPEED] = ef.speed.coerceIn(0.5f, 2.0f)
                prefs[Keys.PITCH_SEMITONES] = ef.pitchSemitones.coerceIn(-12f, 12f)
                prefs[Keys.REVERB_PRESET] = ef.reverb.coerceIn(0, 4)
                prefs[Keys.VIRTUALIZER] = ef.virtualizer.coerceIn(0, 1000)
                prefs[Keys.BASS_BOOST] = ef.bassBoost.coerceIn(0, 1000)
                prefs[Keys.CHANNEL_BALANCE] = ef.channelBalance.coerceIn(-1f, 1f)
                if (ef.bandsDb != null) {
                    prefs[Keys.EQ_ENABLED] = true
                    prefs[Keys.EQ_PRESET] = EqualizerPreset.CUSTOM.name
                    prefs[Keys.EQ_BANDS] = ef.bandsDb.joinToString(",")
                }
                prefs[Keys.PRO_MATRIX_ACTIVE_IDS] = currentActive + setting.id
            }
            is ProMatrixEffect.SingleEqBand -> {
                val presetName = prefs[Keys.EQ_PRESET] ?: EqualizerPreset.FLAT.name
                val preset = runCatching { EqualizerPreset.valueOf(presetName) }.getOrDefault(EqualizerPreset.FLAT)
                val curBands = (prefs[Keys.EQ_BANDS]?.split(",")?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 5 }
                    ?: preset.bands).toMutableList()
                if (ef.bandIndex in curBands.indices) {
                    curBands[ef.bandIndex] = ef.db.coerceIn(-12, 12)
                }
                prefs[Keys.EQ_ENABLED] = true
                prefs[Keys.EQ_PRESET] = EqualizerPreset.CUSTOM.name
                prefs[Keys.EQ_BANDS] = curBands.joinToString(",")
            }
            is ProMatrixEffect.SetBassBoost -> {
                prefs[Keys.BASS_BOOST] = ef.strength.coerceIn(0, 1000)
            }
            is ProMatrixEffect.SetVirtualizer -> {
                prefs[Keys.VIRTUALIZER] = ef.strength.coerceIn(0, 1000)
            }
            is ProMatrixEffect.SetPreampGain -> {
                prefs[Keys.PREAMP_GAIN_MB] = ef.mb.coerceIn(-600, 600)
            }
            is ProMatrixEffect.SetMasterTrim -> {
                prefs[Keys.MASTER_OUTPUT_TRIM] = ef.trim.coerceIn(0.55f, 1.0f)
            }
            is ProMatrixEffect.SetAudioSpeed -> {
                prefs[Keys.PLAYBACK_SPEED] = ef.speed.coerceIn(0.5f, 2.0f)
            }
            is ProMatrixEffect.SetPitchSemitones -> {
                prefs[Keys.PITCH_SEMITONES] = ef.semitones.coerceIn(-12f, 12f)
            }
            is ProMatrixEffect.SetChannelBalance -> {
                prefs[Keys.CHANNEL_BALANCE] = ef.balance.coerceIn(-1f, 1f)
            }
            is ProMatrixEffect.SetCrossfadeSec -> {
                prefs[Keys.CROSSFADE_SECONDS] = ef.seconds.coerceIn(0, 12)
                ef.curve?.let { prefs[Keys.CROSSFADE_CURVE] = it.name }
            }
            is ProMatrixEffect.SetPlayPauseFadeMs -> {
                prefs[Keys.PLAY_PAUSE_FADE_MS] = ef.ms.coerceIn(0, 400)
            }
            is ProMatrixEffect.SetLimiter -> {
                prefs[Keys.LIMITER_PRESET] = ef.preset.name
            }
            is ProMatrixEffect.SetSmoothness -> {
                prefs[Keys.SMOOTHNESS_MODE] = ef.mode.name
            }
            is ProMatrixEffect.SetAudioQuality -> {
                prefs[Keys.AUDIO_QUALITY] = ef.quality.name
            }
            is ProMatrixEffect.SetReverbPreset -> {
                prefs[Keys.REVERB_PRESET] = ef.preset.coerceIn(0, 4)
            }
            is ProMatrixEffect.ThemeSignature -> {
                ef.wallpaper?.let { prefs[Keys.LIVE_WALLPAPER] = it.name }
                ef.accent?.let { prefs[Keys.ACCENT_COLOR] = it.name }
                ef.deckStyle?.let { prefs[Keys.PLAYER_DECK_STYLE] = it.name }
                ef.visualizer?.let { prefs[Keys.VISUALIZER_PATTERN] = it.name }
                ef.artworkCorner?.let { prefs[Keys.ARTWORK_CORNER_STYLE] = it.name }
                ef.miniProgress?.let { prefs[Keys.MINI_PLAYER_PROGRESS_STYLE] = it.name }
                ef.amoledPureBlack?.let { prefs[Keys.AMOLED_PURE_BLACK] = it }
                ef.frostedGlass?.let { prefs[Keys.FROSTED_GLASS_ENABLED] = it }
                ef.darkTheme?.let { prefs[Keys.DARK_THEME] = it }
                ef.dynamicColor?.let { prefs[Keys.DYNAMIC_COLOR] = it }
                prefs[Keys.PRO_MATRIX_ACTIVE_IDS] = currentActive + setting.id
            }
            is ProMatrixEffect.TogglePreferenceFlag -> {
                fun toggleBool(key: Preferences.Key<Boolean>, defVal: Boolean) {
                    val cur = prefs[key] ?: defVal
                    prefs[key] = !cur
                }
                when (ef.flagKey) {
                    "eq_enabled" -> toggleBool(Keys.EQ_ENABLED, false)
                    "hi_res_clarity" -> toggleBool(Keys.HI_RES_CLARITY, false)
                    "neural_harmonic" -> toggleBool(Keys.NEURAL_HARMONIC_ENHANCER, false)
                    "solfeggio_432" -> toggleBool(Keys.SOLFEGGIO_432HZ, false)
                    "spatial_8d" -> {
                        val next = !(prefs[Keys.SPATIAL_8D_ENABLED] ?: false)
                        prefs[Keys.SPATIAL_8D_ENABLED] = next
                        if (next) {
                            prefs[Keys.EQ_ENABLED] = true
                            prefs[Keys.VIRTUALIZER] = 650
                            prefs[Keys.REVERB_PRESET] = 2
                        } else {
                            prefs[Keys.CHANNEL_BALANCE] = 0f
                        }
                    }
                    "nightcore" -> {
                        val next = !(prefs[Keys.NIGHTCORE_ENABLED] ?: false)
                        prefs[Keys.NIGHTCORE_ENABLED] = next
                        if (next) {
                            prefs[Keys.SLOWED_REVERB_ENABLED] = false
                            prefs[Keys.PLAYBACK_SPEED] = 1.25f
                            prefs[Keys.PITCH_SEMITONES] = 2.0f
                        } else {
                            prefs[Keys.PLAYBACK_SPEED] = 1.0f
                            prefs[Keys.PITCH_SEMITONES] = 0f
                        }
                    }
                    "slowed_reverb" -> {
                        val next = !(prefs[Keys.SLOWED_REVERB_ENABLED] ?: false)
                        prefs[Keys.SLOWED_REVERB_ENABLED] = next
                        if (next) {
                            prefs[Keys.NIGHTCORE_ENABLED] = false
                            prefs[Keys.PLAYBACK_SPEED] = 0.85f
                            prefs[Keys.PITCH_SEMITONES] = -1.5f
                            prefs[Keys.REVERB_PRESET] = 3
                        } else {
                            prefs[Keys.PLAYBACK_SPEED] = 1.0f
                            prefs[Keys.PITCH_SEMITONES] = 0f
                            prefs[Keys.REVERB_PRESET] = 0
                        }
                    }
                    "lofi_filter" -> toggleBool(Keys.LOFI_FILTER_ENABLED, false)
                    "mono_downmix" -> toggleBool(Keys.MONO_DOWNMIX, false)
                    "soft_fade" -> toggleBool(Keys.SOFT_FADE_ENABLED, true)
                    "volume_leveling" -> toggleBool(Keys.VOLUME_LEVELING, false)
                    "skip_silence" -> toggleBool(Keys.SKIP_SILENCE, false)
                    "preserve_pitch" -> toggleBool(Keys.PRESERVE_PITCH, true)
                    "gapless" -> toggleBool(Keys.GAPLESS_PLAYBACK, true)
                    "pause_headset" -> toggleBool(Keys.PAUSE_HEADSET_UNPLUG, true)
                    "pause_focus" -> toggleBool(Keys.PAUSE_AUDIO_FOCUS_LOSS, true)
                    "auto_play_related" -> toggleBool(Keys.AUTO_PLAY_RELATED, true)
                    "fade_on_sleep" -> toggleBool(Keys.FADE_OUT_ON_SLEEP, true)
                    "auto_resume" -> toggleBool(Keys.AUTO_RESUME_LAST_TRACK, true)
                    "shake_to_skip" -> toggleBool(Keys.SHAKE_TO_SKIP, false)
                    "keep_screen_on" -> toggleBool(Keys.KEEP_SCREEN_ON_PLAYER, false)
                    "haptic" -> toggleBool(Keys.HAPTIC_FEEDBACK, true)
                    "double_tap_seek" -> toggleBool(Keys.DOUBLE_TAP_SEEK, true)
                    "swipe_artwork_skip" -> toggleBool(Keys.SWIPE_ARTWORK_SKIP, true)
                    "show_seek_buttons" -> toggleBool(Keys.SHOW_SEEK_STEP_BUTTONS, true)
                    "show_remaining_time" -> toggleBool(Keys.SHOW_REMAINING_TIME, true)
                    "car_mode_large" -> toggleBool(Keys.CAR_MODE_LARGE, false)
                    "lyrics_auto_scroll" -> toggleBool(Keys.LYRICS_AUTO_SCROLL, true)
                    "auto_fetch_lyrics" -> toggleBool(Keys.AUTO_FETCH_LYRICS, true)
                    "home_compact" -> toggleBool(Keys.HOME_LAYOUT_COMPACT, false)
                    "show_home_search" -> toggleBool(Keys.SHOW_HOME_SEARCH_BAR, true)
                    "show_home_hud" -> toggleBool(Keys.SHOW_HOME_HUD_CHIPS, true)
                    "show_home_singers" -> toggleBool(Keys.SHOW_HOME_SINGERS_ROW, true)
                    "show_home_charts" -> toggleBool(Keys.SHOW_HOME_CHARTS, true)
                    "show_home_radio" -> toggleBool(Keys.SHOW_HOME_RADIO, true)
                    "show_home_playlists" -> toggleBool(Keys.SHOW_HOME_PLAYLISTS, true)
                    "show_home_recent" -> toggleBool(Keys.SHOW_HOME_RECENT, true)
                    "lock_queue" -> toggleBool(Keys.LOCK_QUEUE_EDITS, false)
                    "offline_mode" -> toggleBool(Keys.OFFLINE_MODE, false)
                    "wifi_only_dl" -> toggleBool(Keys.WIFI_ONLY_DOWNLOAD, false)
                }
            }
            is ProMatrixEffect.SetIntPreferenceValue -> {
                when (ef.key) {
                    "seek_step_seconds" -> prefs[Keys.SEEK_STEP_SECONDS] = ef.value.coerceIn(5, 30)
                    "replay_threshold_seconds" -> prefs[Keys.REPLAY_THRESHOLD_SECONDS] = ef.value.coerceIn(2, 10)
                    "auto_cache_limit_tracks" -> prefs[Keys.AUTO_CACHE_LIMIT_TRACKS] = ef.value.coerceAtLeast(0)
                }
                prefs[Keys.PRO_MATRIX_ACTIVE_IDS] = currentActive + setting.id
            }
            is ProMatrixEffect.SetFloatPreferenceValue -> {
                when (ef.key) {
                    "shake_sensitivity" -> prefs[Keys.SHAKE_SENSITIVITY] = ef.value.coerceIn(0.6f, 1.6f)
                }
                prefs[Keys.PRO_MATRIX_ACTIVE_IDS] = currentActive + setting.id
            }
            is ProMatrixEffect.SetLyricsFontScale -> {
                prefs[Keys.LYRICS_FONT_SCALE] = ef.scale.name
            }
            is ProMatrixEffect.SetLyricsAlignment -> {
                prefs[Keys.LYRICS_ALIGNMENT] = ef.alignment.name
            }
            is ProMatrixEffect.ToggleApiProvider -> {
                val defaultAll = MusicApiProvider.entries.map { it.id }.toSet()
                val cur = prefs[Keys.ENABLED_API_PROVIDERS] ?: defaultAll
                prefs[Keys.ENABLED_API_PROVIDERS] = if (ef.providerId in cur) cur - ef.providerId else cur + ef.providerId
            }
            is ProMatrixEffect.ApplyApiCluster -> {
                if (ef.enableAll) {
                    prefs[Keys.ENABLED_API_PROVIDERS] = MusicApiProvider.entries.map { it.id }.toSet()
                } else {
                    val defaultAll = MusicApiProvider.entries.map { it.id }.toSet()
                    val cur = prefs[Keys.ENABLED_API_PROVIDERS] ?: defaultAll
                    prefs[Keys.ENABLED_API_PROVIDERS] = cur + ef.providerIds
                }
                prefs[Keys.PRO_MATRIX_ACTIVE_IDS] = currentActive + setting.id
            }
        }
    }

    suspend fun setNowPlayingFrostedBackdrop(enabled: Boolean) = update { prefs ->
        prefs[Keys.NOW_PLAYING_FROSTED_BACKDROP] = enabled
    }

    suspend fun setSongVideoModeAllowed(allowed: Boolean) = update { prefs ->
        prefs[Keys.SONG_VIDEO_MODE_ALLOWED] = allowed
    }

    private suspend inline fun update(crossinline block: (MutablePreferences) -> Unit) {
        context.soundLoopDataStore.edit { block(it) }
    }
}
