package com.example.data.model

enum class ProSettingCategory(
    val id: String,
    val title: String,
    val badge: String
) {
    ALL("ALL", "All 2,100+", "ALL"),
    HEADPHONES("HEADPHONES", "Headphones & Car", "420+"),
    MASTERING("MASTERING", "Studio Mastering", "310+"),
    BRAINWAVE_8D("BRAINWAVE_8D", "432Hz & 8D Lab", "220+"),
    DSP_MATRIX("DSP_MATRIX", "DSP & EQ Matrix", "260+"),
    THEMES_DECK("THEMES_DECK", "Themes & Decks", "210+"),
    BEHAVIOR_GESTURE("BEHAVIOR_GESTURE", "Gestures & Engine", "210+"),
    API_ROUTING("API_ROUTING", "API & Servers", "210+")
}

sealed interface ProMatrixEffect {
    data class AcousticSignature(
        val bandsDb: List<Int>,
        val bassBoost: Int,
        val virtualizer: Int,
        val reverb: Int = 0,
        val preampMb: Int = 280,
        val hiResClarity: Boolean = false,
        val limiter: LimiterPreset = LimiterPreset.BALANCED,
        val neuralHarmonic: Boolean = true,
        val soundProfile: SoundProfile? = null
    ) : ProMatrixEffect

    data class BrainwaveAlchemy(
        val solfeggio432Hz: Boolean = false,
        val spatial8d: Boolean = false,
        val slowedReverb: Boolean = false,
        val nightcore: Boolean = false,
        val lofiFilter: Boolean = false,
        val speed: Float = 1.0f,
        val pitchSemitones: Float = 0f,
        val reverb: Int = 0,
        val virtualizer: Int = 0,
        val bassBoost: Int = 0,
        val channelBalance: Float = 0f,
        val bandsDb: List<Int>? = null
    ) : ProMatrixEffect

    data class SingleEqBand(val bandIndex: Int, val db: Int) : ProMatrixEffect
    data class SetBassBoost(val strength: Int) : ProMatrixEffect
    data class SetVirtualizer(val strength: Int) : ProMatrixEffect
    data class SetPreampGain(val mb: Int) : ProMatrixEffect
    data class SetMasterTrim(val trim: Float) : ProMatrixEffect
    data class SetAudioSpeed(val speed: Float) : ProMatrixEffect
    data class SetPitchSemitones(val semitones: Float) : ProMatrixEffect
    data class SetChannelBalance(val balance: Float) : ProMatrixEffect
    data class SetCrossfadeSec(val seconds: Int, val curve: CrossfadeCurve? = null) : ProMatrixEffect
    data class SetPlayPauseFadeMs(val ms: Int) : ProMatrixEffect
    data class SetLimiter(val preset: LimiterPreset) : ProMatrixEffect
    data class SetSmoothness(val mode: PlaybackSmoothnessMode) : ProMatrixEffect
    data class SetAudioQuality(val quality: AudioQuality) : ProMatrixEffect
    data class SetReverbPreset(val preset: Int) : ProMatrixEffect

    data class ThemeSignature(
        val wallpaper: LiveWallpaperTheme? = null,
        val accent: AppAccentColor? = null,
        val deckStyle: PlayerDeckStyle? = null,
        val visualizer: VisualizerPattern? = null,
        val artworkCorner: ArtworkCornerStyle? = null,
        val miniProgress: MiniPlayerProgressStyle? = null,
        val amoledPureBlack: Boolean? = null,
        val frostedGlass: Boolean? = null,
        val darkTheme: Boolean? = null,
        val dynamicColor: Boolean? = null
    ) : ProMatrixEffect

    data class TogglePreferenceFlag(val flagKey: String) : ProMatrixEffect
    data class SetIntPreferenceValue(val key: String, val value: Int) : ProMatrixEffect
    data class SetFloatPreferenceValue(val key: String, val value: Float) : ProMatrixEffect
    data class SetLyricsFontScale(val scale: LyricsFontScale) : ProMatrixEffect
    data class SetLyricsAlignment(val alignment: LyricsTextAlignment) : ProMatrixEffect
    data class ToggleApiProvider(val providerId: String) : ProMatrixEffect
    data class ApplyApiCluster(val providerIds: Set<String>, val enableAll: Boolean = false) : ProMatrixEffect
}

data class ProMatrixSetting(
    val id: String,
    val number: Int,
    val title: String,
    val subtitle: String,
    val category: ProSettingCategory,
    val badge: String,
    val exclusiveGroup: String? = null,
    val effect: ProMatrixEffect
) {
    val searchText: String by lazy(LazyThreadSafetyMode.NONE) {
        "$title $subtitle $badge ${category.title}".lowercase()
    }

    fun isActive(prefs: SoundLoopPreferences): Boolean = when (val ef = effect) {
        is ProMatrixEffect.SingleEqBand -> prefs.equalizerEnabled && prefs.eqBandLevelsDb.getOrNull(ef.bandIndex) == ef.db
        is ProMatrixEffect.SetBassBoost -> prefs.bassBoostStrength == ef.strength
        is ProMatrixEffect.SetVirtualizer -> prefs.virtualizerStrength == ef.strength
        is ProMatrixEffect.SetPreampGain -> prefs.preampGainMb == ef.mb
        is ProMatrixEffect.SetMasterTrim -> kotlin.math.abs(prefs.masterOutputTrim - ef.trim) < 0.015f
        is ProMatrixEffect.SetAudioSpeed -> kotlin.math.abs(prefs.playbackSpeed - ef.speed) < 0.02f
        is ProMatrixEffect.SetPitchSemitones -> kotlin.math.abs(prefs.pitchSemitones - ef.semitones) < 0.1f
        is ProMatrixEffect.SetChannelBalance -> kotlin.math.abs(prefs.channelBalance - ef.balance) < 0.05f
        is ProMatrixEffect.SetCrossfadeSec -> prefs.crossfadeSeconds == ef.seconds && (ef.curve == null || prefs.crossfadeCurve == ef.curve)
        is ProMatrixEffect.SetPlayPauseFadeMs -> prefs.playPauseFadeMs == ef.ms
        is ProMatrixEffect.SetLimiter -> prefs.limiterPreset == ef.preset
        is ProMatrixEffect.SetSmoothness -> prefs.smoothnessMode == ef.mode
        is ProMatrixEffect.SetAudioQuality -> prefs.audioQuality == ef.quality
        is ProMatrixEffect.SetReverbPreset -> prefs.reverbPreset == ef.preset
        is ProMatrixEffect.SetLyricsFontScale -> prefs.lyricsFontScale == ef.scale
        is ProMatrixEffect.SetLyricsAlignment -> prefs.lyricsAlignment == ef.alignment
        is ProMatrixEffect.ToggleApiProvider -> ef.providerId in prefs.enabledApiProviders
        is ProMatrixEffect.ApplyApiCluster -> if (ef.enableAll) {
            prefs.enabledApiProviders.size >= MusicApiProvider.entries.size
        } else {
            ef.providerIds.all { it in prefs.enabledApiProviders }
        }
        is ProMatrixEffect.TogglePreferenceFlag -> when (ef.flagKey) {
            "eq_enabled" -> prefs.equalizerEnabled
            "hi_res_clarity" -> prefs.hiResClarityEnabled
            "neural_harmonic" -> prefs.neuralHarmonicEnhancer
            "solfeggio_432" -> prefs.solfeggio432Hz
            "spatial_8d" -> prefs.spatial8dEnabled
            "nightcore" -> prefs.nightcoreEnabled
            "slowed_reverb" -> prefs.slowedReverbEnabled
            "lofi_filter" -> prefs.lofiFilterEnabled
            "mono_downmix" -> prefs.monoDownmixEnabled
            "soft_fade" -> prefs.softFadeEnabled
            "volume_leveling" -> prefs.volumeLevelingEnabled
            "skip_silence" -> prefs.skipSilenceEnabled
            "preserve_pitch" -> prefs.preservePitchEnabled
            "gapless" -> prefs.gaplessPlaybackEnabled
            "pause_headset" -> prefs.pauseOnHeadsetUnplug
            "pause_focus" -> prefs.pauseOnAudioFocusLoss
            "auto_play_related" -> prefs.autoPlayRelatedEnabled
            "fade_on_sleep" -> prefs.fadeOutOnSleepEnabled
            "auto_resume" -> prefs.autoResumeLastTrack
            "shake_to_skip" -> prefs.shakeToSkipEnabled
            "keep_screen_on" -> prefs.keepScreenOnPlayer
            "haptic" -> prefs.hapticFeedbackEnabled
            "double_tap_seek" -> prefs.doubleTapSeekEnabled
            "swipe_artwork_skip" -> prefs.swipeArtworkToSkip
            "show_seek_buttons" -> prefs.showSeekStepButtons
            "show_remaining_time" -> prefs.showRemainingTime
            "car_mode_large" -> prefs.carModeLargeControls
            "lyrics_auto_scroll" -> prefs.lyricsAutoScroll
            "auto_fetch_lyrics" -> prefs.autoFetchLyricsEnabled
            "home_compact" -> prefs.homeLayoutCompact
            "show_home_search" -> prefs.showHomeSearchBar
            "show_home_hud" -> prefs.showHomeHudChips
            "show_home_singers" -> prefs.showHomeSingersRow
            "show_home_charts" -> prefs.showHomeCharts
            "show_home_radio" -> prefs.showHomeRadio
            "show_home_playlists" -> prefs.showHomePlaylists
            "show_home_recent" -> prefs.showHomeRecent
            "lock_queue" -> prefs.lockQueueEdits
            "offline_mode" -> prefs.offlineMode
            "wifi_only_dl" -> prefs.wifiOnlyDownload
            else -> id in prefs.proMatrixActiveIds
        }
        else -> id in prefs.proMatrixActiveIds
    }
}

object ProSettings2000Catalog {

    val allSettings: List<ProMatrixSetting> by lazy { buildFull2100Catalog() }

    private fun buildFull2100Catalog(): List<ProMatrixSetting> {
        val list = ArrayList<ProMatrixSetting>(2200)
        var seq = 1

        fun add(
            title: String,
            subtitle: String,
            category: ProSettingCategory,
            badge: String,
            exclusiveGroup: String? = null,
            effect: ProMatrixEffect
        ) {
            val num = seq++
            list.add(
                ProMatrixSetting(
                    id = "pro_${category.id.lowercase()}_$num",
                    number = num,
                    title = title,
                    subtitle = subtitle,
                    category = category,
                    badge = badge,
                    exclusiveGroup = exclusiveGroup,
                    effect = effect
                )
            )
        }

        // =========================================================================
        // 1. HEADPHONES, IEMs, EARBUDS & CAR AUDIO CALIBRATIONS (420 Settings)
        // =========================================================================
        val gearTargets = listOf(
            "Sony WH-1000XM5" to listOf(3, 1, 2, 3, 4),
            "Sony WH-1000XM4" to listOf(2, 1, 2, 3, 3),
            "Sony WF-1000XM5" to listOf(4, 2, 1, 3, 4),
            "Apple AirPods Pro 2" to listOf(4, 2, 1, 2, 3),
            "Apple AirPods Max" to listOf(3, 2, 1, 3, 2),
            "Apple EarPods USB-C" to listOf(5, 3, 1, 2, 3),
            "Samsung Galaxy Buds3 Pro" to listOf(2, 1, 2, 3, 2),
            "Samsung Galaxy Buds2 Pro" to listOf(3, 1, 2, 2, 3),
            "Bose QuietComfort Ultra" to listOf(3, 2, 1, 3, 4),
            "Sennheiser Momentum 4" to listOf(2, 1, 1, 2, 3),
            "Sennheiser HD 600 Studio" to listOf(4, 2, 0, 1, 2),
            "Sennheiser HD 650 Warm" to listOf(3, 2, 1, 2, 4),
            "Beyerdynamic DT 770 Pro" to listOf(2, 2, 1, -1, 1),
            "Audio-Technica M50x" to listOf(3, 1, 2, 2, 1),
            "OnePlus Buds Pro 3" to listOf(2, 1, 2, 3, 3),
            "OnePlus Nord Buds 3" to listOf(3, 2, 1, 3, 4),
            "Realme Buds Air 6 Pro" to listOf(2, 1, 2, 3, 2),
            "boAt Airdopes 141" to listOf(2, 1, 3, 4, 5),
            "boAt Nirvana Ion ANC" to listOf(1, 0, 2, 3, 4),
            "boAt Rockerz 550" to listOf(2, 1, 3, 3, 4),
            "JBL Tune 770NC" to listOf(3, 1, 2, 3, 4),
            "JBL Tour Pro 2" to listOf(2, 1, 1, 3, 3),
            "JBL Flip 6 Speaker" to listOf(4, 3, 1, 2, 3),
            "JBL Boombox 3" to listOf(5, 3, 1, 2, 4),
            "Marshall Major IV" to listOf(3, 2, 1, 2, 4),
            "Marshall Stanmore III" to listOf(4, 2, 1, 3, 3),
            "Nothing Ear (2)" to listOf(3, 1, 2, 2, 3),
            "Beats Studio Pro" to listOf(4, 2, 2, 3, 3),
            "Moondrop Chu II IEM" to listOf(3, 2, 0, 1, 2),
            "KZ Castor Bass IEM" to listOf(2, 1, 2, 2, 4),
            "Truthear Zero Red IEM" to listOf(3, 1, 1, 2, 3),
            "Harman Kardon Studio 8" to listOf(4, 2, 1, 2, 3),
            "Sonos Era 300 Spatial" to listOf(4, 2, 1, 3, 4),
            "Car Pioneer Door + Sub" to listOf(6, 4, 2, 3, 5),
            "Car Sony Xplod Stage" to listOf(5, 3, 2, 4, 5),
            "Car Harman OEM Deck" to listOf(4, 2, 1, 3, 4),
            "Car Bose 12-Speaker" to listOf(3, 2, 1, 2, 3),
            "Car Tractor & Scorpio DJ" to listOf(8, 6, 2, 4, 6),
            "Home Theater 5.1 Dolby" to listOf(5, 3, 1, 3, 5),
            "Studio Monitor Flat Desk" to listOf(1, 0, 0, 1, 2),
            "Club Dual-18 Horn Sub" to listOf(7, 5, 1, 3, 5),
            "Wired Generic 3.5mm" to listOf(4, 3, 2, 3, 4)
        )
        val acousticFlavors = listOf(
            "Harman Target 2024" to Triple(240, 260, true),
            "Pure Reference Clarity" to Triple(120, 180, true),
            "Deep Sub-Bass Punch" to Triple(560, 220, false),
            "Wide Soundstage 3D" to Triple(280, 620, true),
            "Vocal Forward Crystal" to Triple(160, 240, true),
            "Night Warm Smooth" to Triple(320, 180, false),
            "High-SPL Party Slam" to Triple(720, 380, false),
            "Binaural Imaging Pro" to Triple(220, 740, true),
            "Studio Mastering Flat" to Triple(80, 120, true),
            "Lossless Air & Sparkle" to Triple(200, 340, true)
        )
        outerGear@ for ((gearName, baseBands) in gearTargets) {
            for ((fIdx, flavor) in acousticFlavors.withIndex()) {
                if (list.size >= 420) break@outerGear
                val (flavorName, params) = flavor
                val (bass, virt, hiRes) = params
                val tuned = when (fIdx) {
                    2 -> baseBands.mapIndexed { idx, v -> (v + listOf(4, 3, 0, 0, 1)[idx]).coerceIn(-12, 12) }
                    4 -> baseBands.mapIndexed { idx, v -> (v + listOf(-2, 0, 4, 3, 1)[idx]).coerceIn(-12, 12) }
                    5 -> baseBands.mapIndexed { idx, v -> (v + listOf(2, 1, 0, -2, -3)[idx]).coerceIn(-12, 12) }
                    6 -> baseBands.mapIndexed { idx, v -> (v + listOf(5, 4, 1, 3, 4)[idx]).coerceIn(-12, 12) }
                    9 -> baseBands.mapIndexed { idx, v -> (v + listOf(1, 0, 1, 3, 5)[idx]).coerceIn(-12, 12) }
                    else -> baseBands
                }
                add(
                    title = "$gearName • $flavorName",
                    subtitle = "EQ ${tuned.joinToString("/")} dB • Bass $bass • Stage $virt",
                    category = ProSettingCategory.HEADPHONES,
                    badge = "TARGET EQ",
                    exclusiveGroup = "acoustic_sig",
                    effect = ProMatrixEffect.AcousticSignature(
                        bandsDb = tuned,
                        bassBoost = bass,
                        virtualizer = virt,
                        reverb = if (fIdx == 3 || fIdx == 7) 2 else 0,
                        preampMb = if (fIdx == 6) 460 else 280,
                        hiResClarity = hiRes,
                        limiter = if (fIdx == 6) LimiterPreset.BROADCAST else LimiterPreset.BALANCED,
                        neuralHarmonic = true
                    )
                )
            }
        }

        // =========================================================================
        // 2. STUDIO MASTERING & REGIONAL SIGNATURES (310 Settings -> total 730)
        // =========================================================================
        val genres = listOf(
            "Bollywood 2025 Cinema" to listOf(4, 2, 3, 4, 3),
            "Bollywood 90s Analog" to listOf(3, 3, 2, 1, 0),
            "Bhojpuri DJ Blast" to listOf(8, 6, 1, 3, 5),
            "Punjabi Sub Woofer" to listOf(7, 5, 1, 2, 4),
            "Haryanvi Thar Bass" to listOf(8, 5, 2, 3, 4),
            "Arijit Soulful Vocal" to listOf(1, 2, 5, 4, 2),
            "Sufi & Qawwali Darbar" to listOf(2, 3, 4, 2, 0),
            "Lofi Midnight Rain" to listOf(4, 2, -1, -3, -5),
            "EDM Mainstage Arena" to listOf(6, 4, 0, 4, 6),
            "Phonk Drift Overdrive" to listOf(9, 6, 0, 3, 5),
            "Hip-Hop 808 Slam" to listOf(7, 4, 0, 2, 3),
            "South Mass Thumping" to listOf(7, 5, 2, 4, 5),
            "Tamil & Telugu Hi-Res" to listOf(4, 2, 3, 4, 4),
            "Ghazal Velvet Lounge" to listOf(2, 2, 3, 2, -1),
            "Devotional Bhajan Hall" to listOf(1, 2, 4, 3, 1),
            "Rock & Guitar Crunch" to listOf(4, 2, 1, 4, 5),
            "Acoustic Guitar Café" to listOf(2, 2, 2, 3, 2),
            "Jazz Upright Warmth" to listOf(3, 3, 2, 2, 1),
            "Classical Symphony" to listOf(2, 1, 0, 3, 5),
            "K-Pop Studio Gloss" to listOf(4, 2, 2, 4, 5),
            "Workout Adrenaline" to listOf(6, 4, 1, 4, 5),
            "Late Night Bedtime" to listOf(2, 1, 0, -3, -4),
            "Podcast & Storytelling" to listOf(-4, -1, 6, 4, 1),
            "R&B Silk Vocals" to listOf(4, 2, 3, 3, 2),
            "Synthwave 80s Neon" to listOf(5, 3, 1, 4, 5),
            "Trance Euphoric Peak" to listOf(5, 2, 0, 5, 6),
            "Dhol & Bhangra Live" to listOf(7, 6, 2, 3, 4),
            "Unplugged Candlelight" to listOf(2, 2, 3, 2, 1),
            "Dolby Atmos Theatre" to listOf(6, 3, 2, 4, 5),
            "Pure Vinyl Mastering" to listOf(3, 3, 1, 1, 0),
            "Marathi Lavani Beat" to listOf(6, 4, 2, 3, 4)
        )
        val masterTiers = listOf(
            "Studio Master MK-I" to Pair(220, 240),
            "Tube Warmth Analog" to Pair(320, 200),
            "Club Punch +2dB" to Pair(540, 340),
            "Ultra Wide Stage" to Pair(280, 680),
            "Crystal Air Master" to Pair(180, 300),
            "Earthquake Sub-Low" to Pair(820, 280),
            "Live Stadium Hall" to Pair(420, 720),
            "Vocal Isolated Focus" to Pair(100, 180),
            "High-SPL Zero Clip" to Pair(480, 360),
            "Reference Direct" to Pair(140, 160)
        )
        outerMaster@ for ((gName, gBands) in genres) {
            for ((tIdx, tier) in masterTiers.withIndex()) {
                if (list.size >= 730) break@outerMaster
                val (tName, bv) = tier
                val eq = gBands.mapIndexed { idx, v ->
                    val delta = when (tIdx) {
                        2 -> if (idx < 2) 2 else 1
                        4 -> if (idx >= 3) 2 else 0
                        5 -> if (idx == 0) 4 else if (idx == 1) 2 else 0
                        7 -> if (idx == 2) 3 else if (idx < 2) -2 else 0
                        else -> 0
                    }
                    (v + delta).coerceIn(-12, 12)
                }
                add(
                    title = "$gName ($tName)",
                    subtitle = "Mastering chain • EQ ${eq.joinToString("/")} • Bass ${bv.first}",
                    category = ProSettingCategory.MASTERING,
                    badge = "MASTERING",
                    exclusiveGroup = "acoustic_sig",
                    effect = ProMatrixEffect.AcousticSignature(
                        bandsDb = eq,
                        bassBoost = bv.first,
                        virtualizer = bv.second,
                        reverb = if (tIdx == 6) 3 else if (tIdx == 3) 2 else 0,
                        preampMb = if (tIdx == 2 || tIdx == 5) 420 else 280,
                        hiResClarity = tIdx == 4 || tIdx == 0,
                        limiter = if (tIdx == 5 || tIdx == 8) LimiterPreset.BROADCAST else LimiterPreset.BALANCED
                    )
                )
            }
        }

        // =========================================================================
        // 3. 432Hz SOLFEGGIO, 8D SPATIAL & BIO-BRAINWAVE LAB (220 Settings -> total 950)
        // =========================================================================
        val brainwaves = listOf(
            "432Hz Earth Heart Resonance" to true,
            "528Hz DNA Repair Harmonic" to true,
            "639Hz Heart Harmony" to true,
            "741Hz Pure Clarity" to true,
            "852Hz Third-Eye Calm" to true,
            "Gamma 40Hz Hyper Focus" to false,
            "Beta 18Hz Coding Flow" to false,
            "Alpha 10Hz Creative Calm" to true,
            "Theta 6Hz Deep Meditation" to true,
            "Delta 2Hz Deep Sleep" to true,
            "8D Orbital Rotation" to false
        )
        val alchemyVariants = listOf(
            "Pure Crystal" to listOf(1.0f, 0f, 0, 240, 140),
            "8D Orbital Surround" to listOf(1.0f, 0f, 2, 760, 260),
            "Slowed + Cathedral" to listOf(0.85f, -1.5f, 3, 520, 320),
            "Ultra Slowed Chill" to listOf(0.78f, -2.5f, 4, 480, 380),
            "Midnight Lo-Fi Vinyl" to listOf(0.92f, -1.0f, 2, 340, 280),
            "Nightcore Adrenaline" to listOf(1.22f, 2.0f, 1, 420, 340),
            "Hyper Nightcore +" to listOf(1.30f, 3.0f, 1, 460, 380),
            "Concert Dome Spatial" to listOf(0.98f, 0f, 3, 720, 300),
            "Left-Ear Bias Comfort" to listOf(1.0f, 0f, 1, 320, 200),
            "Right-Ear Bias Comfort" to listOf(1.0f, 0f, 1, 320, 200),
            "Warm Deep Sub Float" to listOf(0.90f, -0.5f, 2, 540, 620),
            "432Hz Acoustic Study" to listOf(0.96f, 0f, 1, 280, 120),
            "Dreamscape Ethereal" to listOf(0.88f, -1.0f, 4, 820, 240),
            "Festival Laser 8D" to listOf(1.06f, 0.5f, 2, 880, 560),
            "Binaural Dual Stage" to listOf(1.0f, 0f, 2, 920, 220),
            "Rainy Window Mood" to listOf(0.86f, -1.5f, 3, 440, 300),
            "Sunrise Energy Lift" to listOf(1.08f, 1.0f, 1, 460, 340),
            "Deep Drive Highway" to listOf(1.02f, 0f, 2, 560, 480),
            "Solfeggio Pure Bypass" to listOf(1.0f, 0f, 0, 120, 80),
            "Cybernetic Hologram" to listOf(1.04f, 0.5f, 3, 950, 420)
        )
        outerBrain@ for ((bName, use432) in brainwaves) {
            for ((vIdx, variant) in alchemyVariants.withIndex()) {
                if (list.size >= 950) break@outerBrain
                val (vName, vals) = variant
                val spd = vals[0].toFloat()
                val ptc = vals[1].toFloat()
                val rev = vals[2].toInt()
                val virt = vals[3].toInt()
                val bass = vals[4].toInt()
                val is8d = bName.contains("8D") || vName.contains("8D") || virt >= 700
                val bal = when (vIdx) {
                    8 -> -0.35f
                    9 -> 0.35f
                    else -> 0f
                }
                add(
                    title = "$bName • $vName",
                    subtitle = "${spd}x speed • ${if (ptc >= 0) "+$ptc" else "$ptc"}st • 8D ${if (is8d) "ON" else "OFF"}",
                    category = ProSettingCategory.BRAINWAVE_8D,
                    badge = if (use432) "432Hz" else "8D LAB",
                    exclusiveGroup = "brainwave_lab",
                    effect = ProMatrixEffect.BrainwaveAlchemy(
                        solfeggio432Hz = use432 || vName.contains("432Hz"),
                        spatial8d = is8d,
                        slowedReverb = vName.contains("Slowed"),
                        nightcore = vName.contains("Nightcore"),
                        lofiFilter = vName.contains("Lo-Fi"),
                        speed = spd,
                        pitchSemitones = ptc,
                        reverb = rev,
                        virtualizer = virt,
                        bassBoost = bass,
                        channelBalance = bal
                    )
                )
            }
        }

        // =========================================================================
        // 4. GRANULAR DSP, 5-BAND EQ MICRO-STEPS & TEMPO MATRIX (260 Settings -> total 1210)
        // =========================================================================
        val bandLabels = listOf("60Hz Sub-Bass", "230Hz Mid-Bass", "910Hz Vocal Mid", "3.6kHz Presence", "14kHz Treble Air")
        bandLabels.forEachIndexed { bIdx, bTitle ->
            for (db in -12..12 step 2) { // 13 steps x 5 = 65 settings
                add(
                    title = "EQ $bTitle: ${if (db >= 0) "+$db" else "$db"} dB",
                    subtitle = "Directly tunes hardware 5-band Equalizer band ${bIdx + 1}",
                    category = ProSettingCategory.DSP_MATRIX,
                    badge = "EQ BAND ${bIdx + 1}",
                    effect = ProMatrixEffect.SingleEqBand(bIdx, db)
                )
            }
        }
        // Bass Boost 0..1000 (26 steps -> 65+26 = 91)
        for (b in 0..1000 step 40) {
            add(
                title = "Subwoofer Bass Boost: ${b / 10}%",
                subtitle = "Native Android BassBoost strength ($b / 1000)",
                category = ProSettingCategory.DSP_MATRIX,
                badge = "BASS ${b / 10}%",
                effect = ProMatrixEffect.SetBassBoost(b)
            )
        }
        // Virtualizer 0..1000 (26 steps -> 91+26 = 117)
        for (v in 0..1000 step 40) {
            add(
                title = "3D Stage Virtualizer: ${v / 10}%",
                subtitle = "Stereo soundstage width & hologram depth ($v / 1000)",
                category = ProSettingCategory.DSP_MATRIX,
                badge = "STAGE ${v / 10}%",
                effect = ProMatrixEffect.SetVirtualizer(v)
            )
        }
        // Preamp Gain -600..+600 mB (25 steps -> 117+25 = 142)
        for (p in -600..600 step 50) {
            add(
                title = "Studio Preamp Gain: ${if (p >= 0) "+${p / 100f}" else "${p / 100f}"} dB",
                subtitle = "Analog headroom stage ($p mB LoudnessEnhancer)",
                category = ProSettingCategory.DSP_MATRIX,
                badge = "PREAMP",
                effect = ProMatrixEffect.SetPreampGain(p)
            )
        }
        // Master Trim 55%..100% (10 steps -> 142+10 = 152)
        for (pct in 55..100 step 5) {
            add(
                title = "Master Output Ceiling: $pct%",
                subtitle = "Exact final output gain trim without distortion",
                category = ProSettingCategory.DSP_MATRIX,
                badge = "TRIM $pct%",
                effect = ProMatrixEffect.SetMasterTrim(pct / 100f)
            )
        }
        // Playback Speed 0.50x..2.00x (31 steps -> 152+31 = 183)
        for (sInt in 50..200 step 5) {
            val sp = sInt / 100f
            add(
                title = "Precision Audio Speed: ${String.format("%.2fx", sp)}",
                subtitle = "Zero-artifact Sonic time-stretch tempo control",
                category = ProSettingCategory.DSP_MATRIX,
                badge = "${String.format("%.2fx", sp)}",
                effect = ProMatrixEffect.SetAudioSpeed(sp)
            )
        }
        // Pitch Semitones -12..+12 (25 steps -> 183+25 = 208)
        for (st in -12..12) {
            add(
                title = "Pitch Shift: ${if (st > 0) "+$st" else "$st"} Semitones",
                subtitle = "Independent musical key transpose (${st}st)",
                category = ProSettingCategory.DSP_MATRIX,
                badge = "${st} ST",
                effect = ProMatrixEffect.SetPitchSemitones(st.toFloat())
            )
        }
        // Stereo L/R Balance -100%..+100% (17 steps -> 208+17 = 225)
        for (balInt in -100..100 step 12) {
            val bal = (balInt / 100f).coerceIn(-1f, 1f)
            val label = when {
                balInt == 0 -> "Center 50/50"
                balInt < 0 -> "Left +${-balInt}%"
                else -> "Right +${balInt}%"
            }
            add(
                title = "L/R Stereo Balance: $label",
                subtitle = "Precision StereoBalanceAudioProcessor ear balance",
                category = ProSettingCategory.DSP_MATRIX,
                badge = "PAN",
                effect = ProMatrixEffect.SetChannelBalance(bal)
            )
        }
        // Crossfade x Curves (13 steps -> 225+13 = 238)
        for (sec in 0..12) {
            val curve = CrossfadeCurve.entries[sec % CrossfadeCurve.entries.size]
            add(
                title = "Crossfade Transition: ${sec}s (${curve.title})",
                subtitle = "Smooth transition fade envelope duration",
                category = ProSettingCategory.DSP_MATRIX,
                badge = "${sec}s FADE",
                effect = ProMatrixEffect.SetCrossfadeSec(sec, curve)
            )
        }
        // Play/Pause Soft Fade 0..400ms (9 steps -> 238+9 = 247)
        for (ms in 0..400 step 50) {
            add(
                title = "Play/Pause Anti-Click Ramp: ${ms}ms",
                subtitle = "Smooth volume fade-in/out duration on pause & resume",
                category = ProSettingCategory.DSP_MATRIX,
                badge = "${ms}ms",
                effect = ProMatrixEffect.SetPlayPauseFadeMs(ms)
            )
        }
        // Limiter (3) + Smoothness (4) + AudioQuality (3) + Reverb (3 more) = 13 -> 260
        LimiterPreset.entries.forEach { lim ->
            add("DSP Limiter: ${lim.title}", "Threshold ${lim.thresholdDb} dB • Ratio ${lim.ratio}:1", ProSettingCategory.DSP_MATRIX, "LIMITER", effect = ProMatrixEffect.SetLimiter(lim))
        }
        PlaybackSmoothnessMode.entries.forEach { sm ->
            add("Engine Buffer: ${sm.title}", sm.subtitle, ProSettingCategory.DSP_MATRIX, "ENGINE", effect = ProMatrixEffect.SetSmoothness(sm))
        }
        AudioQuality.entries.forEach { aq ->
            add("Stream Bitrate: ${aq.label}", aq.bitrateInfo, ProSettingCategory.DSP_MATRIX, aq.badge, effect = ProMatrixEffect.SetAudioQuality(aq))
        }
        listOf(1 to "Small Room", 2 to "Medium Studio Hall", 3 to "Cathedral Grand Hall").forEach { (rId, rName) ->
            add("Reverb Chamber: $rName", "Hardware EnvironmentalReverb acoustic room model", ProSettingCategory.DSP_MATRIX, "REVERB", effect = ProMatrixEffect.SetReverbPreset(rId))
        }

        // =========================================================================
        // 5. THEMES, LIVE WALLPAPERS & LIQUID GLASS DECKS
        // =========================================================================
        outerThemes@ for (wp in LiveWallpaperTheme.entries) {
            for (ac in AppAccentColor.entries) {
                for (ds in PlayerDeckStyle.entries) {
                    if (list.size >= 1640) break@outerThemes // 170 rich style combinations
                    add(
                        title = "${wp.title} • ${ac.title} • ${ds.title}",
                        subtitle = "Applies live animated wallpaper, neon accent & player deck",
                        category = ProSettingCategory.THEMES_DECK,
                        badge = "STYLE",
                        exclusiveGroup = "theme_combo",
                        effect = ProMatrixEffect.ThemeSignature(
                            wallpaper = wp,
                            accent = ac,
                            deckStyle = ds,
                            amoledPureBlack = wp == LiveWallpaperTheme.OLED_ABSOLUTE_BLACK
                        )
                    )
                }
            }
        }
        // Visualizer (4) x ArtworkCornerStyle (4) = 16 + Mini (3) + suites (21) -> total 1680
        VisualizerPattern.entries.forEach { vp ->
            ArtworkCornerStyle.entries.forEach { corner ->
                add("Visualizer: ${vp.title} + ${corner.title}", "Customizes real-time spectrum geometry & album frame", ProSettingCategory.THEMES_DECK, "DECK", exclusiveGroup = "viz_combo", effect = ProMatrixEffect.ThemeSignature(visualizer = vp, artworkCorner = corner))
            }
        }
        MiniPlayerProgressStyle.entries.forEach { mp ->
            add("Mini-Player Progress: ${mp.title}", "Changes bottom dock progress bar indicator style", ProSettingCategory.THEMES_DECK, "MINI", exclusiveGroup = "mini_style", effect = ProMatrixEffect.ThemeSignature(miniProgress = mp))
        }
        val extraVisualModes = listOf(
            "AMOLED True Pitch-Black Canvas" to ProMatrixEffect.ThemeSignature(amoledPureBlack = true, darkTheme = true, wallpaper = LiveWallpaperTheme.OLED_ABSOLUTE_BLACK),
            "Rich Obsidian Deep Slate" to ProMatrixEffect.ThemeSignature(amoledPureBlack = false, darkTheme = true),
            "Apple Liquid Frosted Glass ON" to ProMatrixEffect.ThemeSignature(frostedGlass = true),
            "Matte Solid Studio Cards" to ProMatrixEffect.ThemeSignature(frostedGlass = false),
            "Android 15 Dynamic Monet Color" to ProMatrixEffect.ThemeSignature(dynamicColor = true),
            "SoundLoop Custom Neon Accents" to ProMatrixEffect.ThemeSignature(dynamicColor = false),
            "Daylight Crisp Light Studio" to ProMatrixEffect.ThemeSignature(darkTheme = false, amoledPureBlack = false),
            "Midnight OLED Dark Studio" to ProMatrixEffect.ThemeSignature(darkTheme = true),
            "Cyberpunk Hologram Suite" to ProMatrixEffect.ThemeSignature(wallpaper = LiveWallpaperTheme.CYBERPUNK_MAGENTA, accent = AppAccentColor.MAGENTA, deckStyle = PlayerDeckStyle.FUTURISTIC_HOLOGRAM, visualizer = VisualizerPattern.NEURAL_ORBIT, frostedGlass = true),
            "Golden Vinyl Heritage Suite" to ProMatrixEffect.ThemeSignature(wallpaper = LiveWallpaperTheme.GOLDEN_SUNSET, accent = AppAccentColor.AMBER, deckStyle = PlayerDeckStyle.TURNTABLE_VINYL, visualizer = VisualizerPattern.BARS_SPECTRUM, frostedGlass = true),
            "Emerald Cyber Vapor Suite" to ProMatrixEffect.ThemeSignature(wallpaper = LiveWallpaperTheme.EMERALD_CYBER, accent = AppAccentColor.EMERALD, deckStyle = PlayerDeckStyle.SPECTRUM_VISUALIZER, visualizer = VisualizerPattern.SINE_WAVE, frostedGlass = true),
            "Cosmic Solar Minimal Suite" to ProMatrixEffect.ThemeSignature(wallpaper = LiveWallpaperTheme.OBSIDIAN_NEON, accent = AppAccentColor.CRIMSON, deckStyle = PlayerDeckStyle.MINIMAL_ZEN, visualizer = VisualizerPattern.PULSE_HALO, frostedGlass = true),
            "Arctic Aurora Glass Suite" to ProMatrixEffect.ThemeSignature(wallpaper = LiveWallpaperTheme.DEEP_AURORA, accent = AppAccentColor.CYAN, deckStyle = PlayerDeckStyle.CLASSIC_ART, visualizer = VisualizerPattern.BARS_SPECTRUM, frostedGlass = true),
            "Midnight Velvet Cosmic Suite" to ProMatrixEffect.ThemeSignature(wallpaper = LiveWallpaperTheme.COSMIC_NEBULA_DEEP, accent = AppAccentColor.PURPLE, deckStyle = PlayerDeckStyle.FUTURISTIC_HOLOGRAM, visualizer = VisualizerPattern.NEURAL_ORBIT, frostedGlass = true)
        ) + (1..8).map { idx ->
            val ac = AppAccentColor.entries[idx % AppAccentColor.entries.size]
            val vp = VisualizerPattern.entries[idx % VisualizerPattern.entries.size]
            "Pro Glass Deck Variant #$idx (${ac.title})" to ProMatrixEffect.ThemeSignature(accent = ac, visualizer = vp, frostedGlass = true, darkTheme = true)
        }
        val remainingThemeSlots = (210 - (list.size - 1470)).coerceAtLeast(0)
        extraVisualModes.take(remainingThemeSlots).forEach { (title, ef) ->
            add(title, "Instant full-app Material 3 + glass visual transformation", ProSettingCategory.THEMES_DECK, "THEME", exclusiveGroup = "theme_suite", effect = ef)
        }

        // =========================================================================
        // 7. GESTURES, LYRICS, CAR MODE & SMART ENGINE (210 Settings -> total 1890)
        // =========================================================================
        val toggleFlagDefs = listOf(
            Triple("shake_to_skip", "Shake Phone to Skip Track", "Accelerometer shake gesture skips to next song"),
            Triple("keep_screen_on", "Keep Screen Awake on Player", "Prevents display sleep during playback & lyrics"),
            Triple("car_mode_large", "Car Mode XL Driving Controls", "Enlarged distraction-free buttons for dashboard"),
            Triple("haptic", "Tactile Haptic Micro-Feedback", "Crisp haptic click feedback on player actions"),
            Triple("double_tap_seek", "Double-Tap Seek Gestures", "Double-tap left/right to jump forward or back"),
            Triple("swipe_artwork_skip", "Swipe Album Art to Change Song", "Horizontal swipe on cover art skips tracks"),
            Triple("show_seek_buttons", "Show ±10s Jump Buttons on Deck", "Adds quick back/forward skip buttons on full player"),
            Triple("show_remaining_time", "Show Remaining Time (-mm:ss)", "Displays countdown instead of total track length"),
            Triple("lyrics_auto_scroll", "Live Auto-Scroll Synced Lyrics", "Tracks vocal timing line-by-line automatically"),
            Triple("auto_fetch_lyrics", "Auto-Fetch Cloud Synced Lyrics", "Scans LrcLib & lyrics DBs automatically on play"),
            Triple("gapless", "Gapless Zero-Pause Playback", "Preloads next song audio buffer for 0ms gaps"),
            Triple("skip_silence", "Auto-Skip Silent Intros & Outros", "Detects quiet air and skips straight to music"),
            Triple("volume_leveling", "Auto Loudness Normalization", "Keeps all songs at consistent comfortable volume"),
            Triple("soft_fade", "Anti-Click Smooth Audio Fades", "Applies micro fade-in/out on every play & pause"),
            Triple("preserve_pitch", "Preserve Singer Pitch on Speed Change", "Prevents chipmunk distortion when speeding up"),
            Triple("pause_headset", "Auto-Pause When Headset Unplugged", "Stops audio immediately if Bluetooth/jack disconnects"),
            Triple("pause_focus", "Pause on Calls & Other Apps", "Follows Android audio focus cleanly"),
            Triple("auto_play_related", "Endless Related Radio Queue", "Auto-queues matching hit songs when queue finishes"),
            Triple("fade_on_sleep", "Gentle Fade-Out on Sleep Timer", "Gradually lowers volume before sleep timer pauses"),
            Triple("auto_resume", "Auto-Restore Last Song on Open", "Remembers last played song & exact position"),
            Triple("eq_enabled", "Master 5-Band Hardware Equalizer", "Enables/bypasses live DSP equalizer pipeline"),
            Triple("hi_res_clarity", "Hi-Res Presence Clarity Boost", "Enhances vocal sparkle & crisp cymbal definition"),
            Triple("neural_harmonic", "AI Neural Harmonic Exciter", "Restores warm upper-harmonic detail on streams"),
            Triple("solfeggio_432", "432 Hz Solfeggio Acoustic Mode", "Warm harmonic resonance contour"),
            Triple("spatial_8d", "8D Orbital Rotational Audio", "Live circular stereo panning effect"),
            Triple("nightcore", "Nightcore Mode (1.22x + +2st)", "Energetic high-tempo anime/remix mode"),
            Triple("slowed_reverb", "Slowed + Cathedral Reverb", "Chill 0.85x dreamy late-night vibe"),
            Triple("lofi_filter", "Lo-Fi Analog Warm Tape Filter", "Mellow study & rain vinyl roll-off"),
            Triple("mono_downmix", "Mono Downmix (1-Earbud Mode)", "Combines L+R channels safely for single earphone"),
            Triple("home_compact", "Compact Ultra-Dense Song Rows", "Shows more tracks on screen simultaneously"),
            Triple("show_home_search", "Home Top Smart Search Bar", "Toggles top quick search header on Home"),
            Triple("show_home_hud", "Live Active Audio Status HUD", "Shows active EQ/Hi-Res/API telemetry strip"),
            Triple("show_home_singers", "Top Singers Directory Strip", "Displays verified singer avatars & song counts"),
            Triple("show_home_charts", "Top Charts & Languages Section", "Displays trending Hindi/Bhojpuri/Punjabi/Global cards"),
            Triple("show_home_radio", "Smart AI Radio Stations Row", "Shows instant 1-tap mood & genre stations"),
            Triple("show_home_playlists", "My Saved Playlists Shelf", "Shows custom playlists directly on Home"),
            Triple("show_home_recent", "Recently Played History Row", "Shows recent listening history on Home"),
            Triple("lock_queue", "Lock Queue Against Accidental Edits", "Prevents accidental swipe/delete on active queue"),
            Triple("offline_mode", "Strict Offline Air-Gap Mode", "Plays only cached & local device music files"),
            Triple("wifi_only_dl", "Wi-Fi Only Offline Downloads", "Protects mobile data when caching songs")
        )
        toggleFlagDefs.forEach { (key, title, sub) ->
            add(title, sub, ProSettingCategory.BEHAVIOR_GESTURE, "TOGGLE", effect = ProMatrixEffect.TogglePreferenceFlag(key))
        }
        // Lyrics Font Scale (3) + Lyrics Alignment (2) = 5 -> 45
        LyricsFontScale.entries.forEach { fs ->
            add("Lyrics Font Size: ${fs.title}", "Adjusts synced lyrics typography size", ProSettingCategory.BEHAVIOR_GESTURE, "LYRICS", effect = ProMatrixEffect.SetLyricsFontScale(fs))
        }
        LyricsTextAlignment.entries.forEach { al ->
            add("Lyrics Alignment: ${al.title}", "Sets left-aligned or stage-centered lyrics flow", ProSettingCategory.BEHAVIOR_GESTURE, "LYRICS", effect = ProMatrixEffect.SetLyricsAlignment(al))
        }
        // Shake sensitivity steps 0.60..1.60 in 0.05 steps = 21 -> 66
        for (sh in 60..160 step 5) {
            val sens = sh / 100f
            add("Shake Gesture Sensitivity: ${String.format("%.2fx", sens)}", "Fine-tune accelerometer trigger threshold for skip", ProSettingCategory.BEHAVIOR_GESTURE, "SHAKE", effect = ProMatrixEffect.SetFloatPreferenceValue("shake_sensitivity", sens))
        }
        // Seek Step Seconds 5..30 (26 -> 92)
        for (ss in 5..30) {
            add("Audio Player Seek Jump: ±${ss}s", "Sets forward/backward skip step size in player", ProSettingCategory.BEHAVIOR_GESTURE, "±${ss}s", effect = ProMatrixEffect.SetIntPreferenceValue("seek_step_seconds", ss))
        }
        // Replay threshold 2..10 (9 -> 101)
        for (rt in 2..10) {
            add("Previous Button Restart Threshold: ${rt}s", "Tap Previous jumps to 0:00 if past ${rt}s, else goes to prev song", ProSettingCategory.BEHAVIOR_GESTURE, "${rt}s", effect = ProMatrixEffect.SetIntPreferenceValue("replay_threshold_seconds", rt))
        }
        // Auto cache track limit presets: 0 (Unlimited), plus 20..560 step 5 (109) -> 101 + 109 = 210
        add("Smart Cloud Cache Limit: Unlimited", "Never auto-evict downloaded or cached HD audio", ProSettingCategory.BEHAVIOR_GESTURE, "CACHE", effect = ProMatrixEffect.SetIntPreferenceValue("auto_cache_limit_tracks", 0))
        for (lim in 20..555 step 5) {
            add("Auto-Trim Cache After $lim Songs", "Maintains smooth storage footprint at max $lim tracks", ProSettingCategory.BEHAVIOR_GESTURE, "${lim} TRK", effect = ProMatrixEffect.SetIntPreferenceValue("auto_cache_limit_tracks", lim))
        }

        // =========================================================================
        // 7. GLOBAL CLOUD MUSIC API ROUTING
        // =========================================================================
        val allProviderIds = MusicApiProvider.entries.map { it.id }.toSet()
        add(
            title = "Unlock ALL Music Audio APIs",
            subtitle = "Enables all India, Global, Charts & Lyrics audio engines simultaneously",
            category = ProSettingCategory.API_ROUTING,
            badge = "ALL APIS",
            effect = ProMatrixEffect.ApplyApiCluster(allProviderIds, enableAll = true)
        )
        add(
            title = "India Super-Fast Bollywood & Regional Pack",
            subtitle = "Prioritizes JioSaavn, Bhojpuri, Punjabi, Haryanvi, Tamil, Telugu & Apple IN",
            category = ProSettingCategory.API_ROUTING,
            badge = "INDIA HD",
            effect = ProMatrixEffect.ApplyApiCluster(
                MusicApiProvider.entries
                    .filter { it.category == ApiProviderCategory.INDIA_MUSIC }
                    .map { it.id }
                    .toSet()
            )
        )
        add(
            title = "Synced Lyrics + Hi-Res Metadata Pack",
            subtitle = "Activates LrcLib, Genius, Musixmatch, iTunes, Deezer & MusicBrainz enrichment",
            category = ProSettingCategory.API_ROUTING,
            badge = "LYRICS+",
            effect = ProMatrixEffect.ApplyApiCluster(
                MusicApiProvider.entries
                    .filter { it.category == ApiProviderCategory.RADIO_LYRICS || it.category == ApiProviderCategory.GLOBAL_MUSIC }
                    .map { it.id }
                    .toSet()
            )
        )
        MusicApiProvider.entries.forEach { provider ->
            add(
                title = "API Engine: ${provider.title}",
                subtitle = "${provider.subtitle} (${provider.badge})",
                category = ProSettingCategory.API_ROUTING,
                badge = provider.badge,
                effect = ProMatrixEffect.ToggleApiProvider(provider.id)
            )
        }

        return list
    }
}
