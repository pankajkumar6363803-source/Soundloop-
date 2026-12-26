package com.example.ui.components

import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberPro
import com.example.ui.theme.CyanWave
import com.example.ui.theme.EmeraldPulse

@Composable
fun StartupSplashLoader(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "splash_transition")
    val scaleAnim by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale_anim"
    )
    val alphaAnim by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha_anim"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0F1E2E),
                        Color(0xFF070B12),
                        Color(0xFF020408)
                    )
                )
            )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .scale(scaleAnim),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val path = Path().apply {
                        moveTo(w * 0.5f, h * 0.5f)
                        cubicTo(w * 0.25f, h * 0.12f, w * 0.05f, h * 0.88f, w * 0.5f, h * 0.5f)
                        cubicTo(w * 0.75f, h * 0.12f, w * 0.95f, h * 0.88f, w * 0.5f, h * 0.5f)
                    }
                    drawPath(
                        path = path,
                        brush = Brush.linearGradient(listOf(EmeraldPulse, CyanWave)),
                        style = Stroke(width = w * 0.12f, cap = StrokeCap.Round)
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "SoundLoop",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                ),
                color = Color.White
            )
            Spacer(modifier = Modifier.height(6.dp))
            ProUnlockedBadge(label = "HD MUSIC • AD-FREE")
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Getting your music ready...",
                style = MaterialTheme.typography.bodySmall,
                color = CyanWave.copy(alpha = alphaAnim)
            )
        }

        // Stylish Aesthetic Developer Signature at Launch
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 36.dp, start = 24.dp, end = 24.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF0A141E).copy(alpha = 0.88f),
                            Color(0xFF101D2A).copy(alpha = 0.92f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            EmeraldPulse.copy(alpha = 0.7f),
                            CyanWave.copy(alpha = 0.7f),
                            AmberPro.copy(alpha = 0.55f)
                        )
                    ),
                    shape = RoundedCornerShape(50)
                )
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .testTag("splash_developed_by_pankaj")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(EmeraldPulse.copy(alpha = alphaAnim))
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = Color(0xFFB8C4D4),
                                fontSize = 12.sp,
                                letterSpacing = 1.4.sp,
                                fontWeight = FontWeight.Medium
                            )
                        ) {
                            append("Developed by ")
                        }
                        withStyle(
                            SpanStyle(
                                brush = Brush.horizontalGradient(listOf(EmeraldPulse, CyanWave, AmberPro)),
                                fontSize = 15.sp,
                                fontFamily = FontFamily.Serif,
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        ) {
                            append("Pankaj")
                        }
                    }
                )
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = AmberPro.copy(alpha = alphaAnim),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
