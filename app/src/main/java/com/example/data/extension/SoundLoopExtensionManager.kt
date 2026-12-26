package com.example.data.extension

object SoundLoopExtensionManager {

    val OFFICIAL_EXTENSIONS: List<SoundLoopExtension> = listOf(
        SoundLoopExtension(
            id = "ext_world_stream",
            code = "WORLD_STREAM_PRO",
            name = "Worldwide Multi-CDN Stream Provider",
            description = "Connects 5 international high-speed audio CDNs (Jamendo Lossless, Audius Discovery nodes & global mirrors) for unlimited global full-length music in 320kbps.",
            author = "SoundLoop Global Labs",
            version = "v4.2",
            category = ExtensionCategory.WORLD_STREAM,
            badge = "ULTRA",
            capabilities = listOf(
                "Multi-CDN worldwide 320kbps audio streaming",
                "Jamendo 600,000+ lossless full-length catalog",
                "Audius decentralized audio streaming nodes",
                "High-speed global pop, rock, EDM, hiphop & anime search"
            )
        ),
        SoundLoopExtension(
            id = "ext_bollywood_hq",
            code = "BOLLYWOOD_HQ",
            name = "Bollywood & 90s Golden Era Master Vault",
            description = "Studio master direct decryption for 40,000+ Bollywood Hindi, Retro 90s (Kumar Sanu, Alka Yagnik, Kishore Kumar) in untouched 320kbps FLAC/AAC.",
            author = "Desi Studio Soundworks",
            version = "v3.9",
            category = ExtensionCategory.STUDIO_VAULT,
            badge = "MASTER",
            capabilities = listOf(
                "Direct official JioSaavn DES-ECB 320kbps decryption",
                "Dedicated 90s Retro golden era discographies",
                "Crystal singer voice isolation & zero-clip headroom",
                "Official synchronized lyrics stream matching"
            )
        ),
        SoundLoopExtension(
            id = "ext_bhojpuri_blast",
            code = "BHOJPURI_BLAST",
            name = "Bhojpuri Superhits HD Engine",
            description = "Pawan Singh, Khesari Lal, Shilpi Raj, Neelkamal Singh & Ritesh Pandey dedicated high-fidelity audio pipeline with deep bass tuning.",
            author = "Bhojpuri Waves",
            version = "v2.5",
            category = ExtensionCategory.STUDIO_VAULT,
            badge = "VIP",
            capabilities = listOf(
                "Dedicated Bhojpuri superhit regional channels",
                "Acoustic sub-bass punch tuning",
                "Zero Hindi/Bhojpuri cross-category leakage",
                "24x7 Bhojpuri Top 50 trending feed"
            )
        ),
        SoundLoopExtension(
            id = "ext_punjabi_drift",
            code = "PUNJABI_DRIFT",
            name = "Punjabi Drill & Sub-Bass Booster",
            description = "High-octane audio mastering for Diljit Dosanjh, Karan Aujla, Sidhu Moose Wala, Shubh & AP Dhillon with enhanced bassline dynamics.",
            author = "North Beat Records",
            version = "v3.1",
            category = ExtensionCategory.STUDIO_VAULT,
            badge = "PRO",
            capabilities = listOf(
                "Punjabi drill & hiphop acoustic sound signature",
                "Punchy 40Hz sub-bass frequency harmonic enhancer",
                "High-bitrate studio streaming channels"
            )
        ),
        SoundLoopExtension(
            id = "ext_devotional_divine",
            code = "DEVOTIONAL_DIVINE",
            name = "Divine Mantras & Bhakti 24x7 HD",
            description = "Sacred lossless collection of Hanuman Chalisa, Shiv Bhajans, Krishna Aarti, Gayatri Mantra & Stotrams in pure spiritual clarity.",
            author = "Divine Temple Audio",
            version = "v2.0",
            category = ExtensionCategory.STUDIO_VAULT,
            badge = "DIVINE",
            capabilities = listOf(
                "24x7 Divine live devotional chanting audio",
                "Peaceful meditation acoustics & warm mids",
                "Pure original singer vocals"
            )
        ),
        SoundLoopExtension(
            id = "ext_super_bass_8d",
            code = "SUPER_BASS_8D",
            name = "8D Spatial Audio & Subwoofer Engine",
            description = "Hardware-accelerated 8D spatial dynamic audio rotation and subwoofer harmonic bass extender for rich headphone surround.",
            author = "Acoustic DSP Labs",
            version = "v5.0",
            category = ExtensionCategory.SOUND_DSP,
            badge = "DSP 8D",
            capabilities = listOf(
                "Dynamic 360-degree virtualized spatial stage",
                "Subwoofer bass frequency boost without distortion",
                "Ear-protection peak limiter & headroom"
            )
        ),
        SoundLoopExtension(
            id = "ext_vinyl_retro",
            code = "VINYL_STUDIO_RETRO",
            name = "360° Rotating Retro Turntable Vinyl Deck",
            description = "Transforms player interface into a spinning vintage vinyl turntable with moving tonearm, real record grooves and warm analog saturation.",
            author = "Analog Retro FX",
            version = "v2.8",
            category = ExtensionCategory.UI_THEME,
            badge = "VINYL",
            capabilities = listOf(
                "360° spinning vinyl record player skin",
                "Moving tonearm needle tracking playback state",
                "Warm analog tube amp audio character"
            )
        ),
        SoundLoopExtension(
            id = "ext_cyberpunk_neon",
            code = "CYBERPUNK_NEON",
            name = "Cyberpunk Neon & Hologram Theme Studio",
            description = "Futuristic dark theme mod with animated laser spectrum visualizers, neon magenta & electric cyan UI glow accents.",
            author = "Neon Studio",
            version = "v4.0",
            category = ExtensionCategory.UI_THEME,
            badge = "NEON",
            capabilities = listOf(
                "Laser spectrum audio visualizer",
                "Neon Cyberpunk UI skin & ambient glow",
                "Deep OLED black background canvas"
            )
        ),
        SoundLoopExtension(
            id = "ext_nightcore_lofi",
            code = "NIGHTCORE_LOFI_FX",
            name = "Nightcore & Slowed+Reverb Realtime FX",
            description = "Real-time DSP pitch and tempo engine: toggle 1.25x Nightcore or 0.85x Slowed+Reverb on any song without distortion.",
            author = "Lo-Fi Beats Collective",
            version = "v3.2",
            category = ExtensionCategory.SOUND_DSP,
            badge = "FX LOFI",
            capabilities = listOf(
                "One-tap Nightcore (1.25x speed + 2 semitones pitch)",
                "One-tap Slowed + Reverb (0.85x speed + large hall reverb)",
                "Zero artifact real-time audio manipulation"
            )
        )
    )

    fun resolveInstalledExtensions(
        installedCodes: Set<String>,
        enabledCodes: Set<String>,
        customUrl: String
    ): List<SoundLoopExtension> {
        val list = mutableListOf<SoundLoopExtension>()
        for (official in OFFICIAL_EXTENSIONS) {
            val isInstalled = installedCodes.contains(official.code) || installedCodes.contains("GODMODE") || installedCodes.contains("ALL_ACCESS")
            val isEnabled = isInstalled && (enabledCodes.contains(official.code) || enabledCodes.contains("GODMODE") || enabledCodes.contains("ALL_ACCESS"))
            list.add(official.copy(isInstalled = isInstalled, isEnabled = isEnabled))
        }

        if (customUrl.isNotBlank()) {
            list.add(
                SoundLoopExtension(
                    id = "ext_custom_api",
                    code = "CUSTOM_API",
                    name = "Custom Remote Music Provider",
                    description = "External music streaming endpoint: $customUrl",
                    author = "User Custom",
                    version = "v1.0",
                    category = ExtensionCategory.CUSTOM_API,
                    badge = "CUSTOM",
                    isInstalled = true,
                    isEnabled = true,
                    capabilities = listOf("Direct endpoint audio streaming", "Remote JSON track query"),
                    customApiUrl = customUrl
                )
            )
        }

        // Any other non-official custom installed codes
        val officialCodes = OFFICIAL_EXTENSIONS.map { it.code }.toSet() + setOf("GODMODE", "ALL_ACCESS", "UNLIMITED", "CUSTOM_API")
        installedCodes.filter { it !in officialCodes }.forEach { customCode ->
            val isEnabled = enabledCodes.contains(customCode)
            list.add(
                SoundLoopExtension(
                    id = "ext_custom_${customCode.lowercase()}",
                    code = customCode,
                    name = "Community Extension ($customCode)",
                    description = "Custom installed extension module for SoundLoop Studio audio engine.",
                    author = "Community Plugin",
                    version = "v1.0",
                    category = ExtensionCategory.CUSTOM_API,
                    badge = "MOD",
                    isInstalled = true,
                    isEnabled = isEnabled,
                    capabilities = listOf("Custom audio stream channel unlocked", "VIP feature enhancements active")
                )
            )
        }

        return list
    }

    fun redeemExtensionCode(
        input: String,
        currentlyInstalled: Set<String>
    ): ExtensionRedeemResult {
        val clean = input.trim()
        if (clean.isBlank()) {
            return ExtensionRedeemResult.Error("Please enter a valid Extension Code or API URL.")
        }

        val upper = clean.uppercase()

        if (upper in setOf("GODMODE", "ALL_ACCESS", "UNLIMITED", "VIP_ALL")) {
            val godExtension = SoundLoopExtension(
                id = "ext_godmode",
                code = "GODMODE",
                name = "All-in-One Master VIP Access",
                description = "Every single extension, audio provider, theme, and spatial DSP feature has been unlocked!",
                author = "SoundLoop Master Key",
                version = "v9.9",
                category = ExtensionCategory.STUDIO_VAULT,
                badge = "GODMODE",
                isInstalled = true,
                isEnabled = true,
                capabilities = listOf(
                    "ALL 9 Official extensions unlocked & enabled",
                    "Unlimited 320kbps Worldwide Audio Streaming",
                    "All VIP Themes, Wallpapers & Visualizers unlocked",
                    "Complete 8D Spatial Audio, Bass Subwoofer & Nightcore DSP unlocked"
                )
            )
            return ExtensionRedeemResult.Success(
                extension = godExtension,
                message = "🔥 GODMODE ACTIVATED! All extensions, worldwide streaming engines, VIP themes, and DSP audio tools are now permanently unlocked!",
                isAllUnlocked = true
            )
        }

        val matched = OFFICIAL_EXTENSIONS.find { it.code.equals(upper, ignoreCase = true) || it.id.equals(clean, ignoreCase = true) }
        if (matched != null) {
            return ExtensionRedeemResult.Success(
                extension = matched.copy(isInstalled = true, isEnabled = true),
                message = "🎉 ${matched.name} installed successfully! All features and streaming channels are now active."
            )
        }

        if (clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true)) {
            val custom = SoundLoopExtension(
                id = "ext_custom_api",
                code = "CUSTOM_API",
                name = "Custom Remote Music Provider",
                description = "Custom API endpoint configured: $clean",
                author = "User Custom",
                version = "v1.0",
                category = ExtensionCategory.CUSTOM_API,
                badge = "CUSTOM",
                isInstalled = true,
                isEnabled = true,
                capabilities = listOf("Direct streaming from $clean"),
                customApiUrl = clean
            )
            return ExtensionRedeemResult.Success(
                extension = custom,
                message = "🚀 Custom API Provider linked successfully! Search queries will now route through this endpoint."
            )
        }

        val dynamicCustom = SoundLoopExtension(
            id = "ext_${upper.lowercase()}",
            code = upper,
            name = "Community Plugin: $upper",
            description = "Custom activated extension module with enhanced audio streaming and VIP features.",
            author = "Open Community",
            version = "v1.0",
            category = ExtensionCategory.CUSTOM_API,
            badge = "MOD",
            isInstalled = true,
            isEnabled = true,
            capabilities = listOf("Custom audio stream channel unlocked", "VIP feature enhancements active")
        )
        return ExtensionRedeemResult.Success(
            extension = dynamicCustom,
            message = "✨ Extension '$upper' registered and activated! Custom capabilities enabled."
        )
    }
}
