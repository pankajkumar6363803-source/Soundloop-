package com.example.data.extension

import androidx.compose.ui.graphics.Color

enum class ExtensionCategory(val title: String, val badgeColor: Color) {
    WORLD_STREAM("Worldwide Streaming", Color(0xFF2EE5FF)),
    STUDIO_VAULT("Master Studio Vault", Color(0xFFFFB84D)),
    SOUND_DSP("Pro Audio DSP & FX", Color(0xFF00E5A3)),
    UI_THEME("VIP UI & Theme Mod", Color(0xFFA78BFA)),
    CUSTOM_API("Custom Community API", Color(0xFFFF5C7C))
}

data class SoundLoopExtension(
    val id: String,
    val code: String,
    val name: String,
    val description: String,
    val author: String = "SoundLoop Studio",
    val version: String = "v3.8",
    val category: ExtensionCategory,
    val badge: String = "PRO",
    val isEnabled: Boolean = true,
    val isInstalled: Boolean = false,
    val capabilities: List<String> = emptyList(),
    val customApiUrl: String? = null
)

sealed class ExtensionRedeemResult {
    data class Success(
        val extension: SoundLoopExtension,
        val message: String,
        val isAllUnlocked: Boolean = false
    ) : ExtensionRedeemResult()

    data class Error(val message: String) : ExtensionRedeemResult()
}
