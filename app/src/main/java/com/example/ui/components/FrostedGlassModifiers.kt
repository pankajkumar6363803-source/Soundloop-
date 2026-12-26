package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CoverArtwork

val isEmulatorRuntime: Boolean by lazy {
    val hw = Build.HARDWARE.lowercase()
    val product = Build.PRODUCT.lowercase()
    val fingerprint = Build.FINGERPRINT.lowercase()
    val model = Build.MODEL.lowercase()
    val device = Build.DEVICE.lowercase()
    hw.contains("goldfish") ||
        hw.contains("ranchu") ||
        product.contains("sdk") ||
        product.contains("google_sdk") ||
        product.contains("emulator") ||
        product.contains("genymotion") ||
        fingerprint.startsWith("generic") ||
        fingerprint.startsWith("unknown") ||
        model.contains("google_sdk") ||
        model.contains("emulator") ||
        model.contains("android sdk built for x86") ||
        device.contains("generic") ||
        device.contains("emulator")
}

fun CoverArtwork.drawableResId(): Int = when (this) {
    CoverArtwork.HERO_STUDIO -> R.drawable.img_hero_soundloop_1796569837140
    CoverArtwork.LOFI_TOKYO -> R.drawable.img_cover_lofi_1796569836928
    CoverArtwork.SYNTHWAVE_CHROME -> R.drawable.img_cover_synthwave_1796569837264
    CoverArtwork.ACOUSTIC_TAPE -> R.drawable.img_cover_acoustic_1796569839254
    CoverArtwork.DESI_MIDNIGHT -> R.drawable.img_cover_acoustic_1796569839254
    CoverArtwork.FOCUS_EMERALD -> R.drawable.img_cover_lofi_1796569836928
    CoverArtwork.ELECTRONIC_PRISM -> R.drawable.img_cover_synthwave_1796569837264
}

/**
 * Clean translucent studio surface with understated hairline border and zero-overhead rendering.
 */
@Composable
fun FrostedGlassSurface(
    glassEnabled: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    accentColor: Color = MaterialTheme.colorScheme.primary,
    tintAlpha: Float = 0.56f,
    elevation: Dp = 4.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f

    if (!glassEnabled) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = elevation,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
        ) {
            Box(content = content)
        }
        return
    }

    val baseGlass = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF282D3A).copy(alpha = (tintAlpha + 0.08f).coerceIn(0.42f, 0.78f)),
                Color(0xFF141720).copy(alpha = (tintAlpha + 0.16f).coerceIn(0.50f, 0.86f))
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFFFFF).copy(alpha = (tintAlpha + 0.28f).coerceAtMost(0.94f)),
                Color(0xFFF1F5FB).copy(alpha = (tintAlpha + 0.18f).coerceAtMost(0.88f))
            )
        )
    }

    val specularRim = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.26f),
                Color.White.copy(alpha = 0.10f),
                Color.White.copy(alpha = 0.06f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.88f),
                MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
            )
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(baseGlass)
            .border(width = 0.9.dp, brush = specularRim, shape = shape),
        content = content
    )
}

/**
 * Lightweight, zero-jank ambient blurred artwork backdrop for Now Playing.
 */
@Composable
fun AppleMusicAmbientBackdrop(
    artworkUrl: String?,
    coverArtwork: CoverArtwork,
    accentColor: Color,
    glassEnabled: Boolean,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = true,
    disableBlur: Boolean = false,
    isDark: Boolean = MaterialTheme.colorScheme.background.red < 0.2f && MaterialTheme.colorScheme.background.green < 0.2f && MaterialTheme.colorScheme.background.blue < 0.2f,
    amoledBlack: Boolean = false
) {
    val solidBaseColor = when {
        amoledBlack && isDark -> Color.Black
        isDark -> Color(0xFF07090E)
        else -> Color(0xFFF3F6FB)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(solidBaseColor)
    ) {
        if (!glassEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (isDark) {
                                if (amoledBlack) listOf(Color.Black, Color.Black, Color.Black)
                                else listOf(Color(0xFF0E121B), Color(0xFF090C12), Color(0xFF06080C))
                            } else {
                                listOf(Color(0xFFEAEEF6), Color(0xFFF2F5FA), Color(0xFFF7F9FC))
                            }
                        )
                    )
            )
            return@Box
        }

        // Rich multi-point frosted glass ambient aura drawn over 100% solid base
        val secondaryAccent = if (isDark) {
            Color(
                red = (accentColor.blue * 0.65f + 0.08f).coerceIn(0f, 1f),
                green = (accentColor.red * 0.45f + 0.08f).coerceIn(0f, 1f),
                blue = (accentColor.green * 0.85f + 0.16f).coerceIn(0f, 1f)
            )
        } else {
            Color(
                red = (accentColor.red * 0.78f).coerceIn(0f, 1f),
                green = (accentColor.green * 0.78f).coerceIn(0f, 1f),
                blue = (accentColor.blue * 0.88f).coerceIn(0f, 1f)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isDark) 0.42f else 0.28f),
                            secondaryAccent.copy(alpha = if (isDark) 0.18f else 0.12f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Subtle satin frosted sheen overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to solidBaseColor.copy(alpha = 0.22f),
                            0.38f to Color.White.copy(alpha = if (isDark) 0.04f else 0.10f),
                            0.72f to solidBaseColor.copy(alpha = 0.78f),
                            1.0f to solidBaseColor
                        )
                    )
                )
        )
    }
}
