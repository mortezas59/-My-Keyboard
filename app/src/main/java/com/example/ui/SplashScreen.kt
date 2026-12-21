package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.VazirmatnFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Exact animated match to the user's splash reference screenshot:
 * - Soft blue-lavender diagonal airy gradient background.
 * - Glowing blue-to-violet rounded-square keyboard icon badge with breathing halo ring.
 * - Gradient 'My Keyboard' title + 'کیبورد فارسی اختصاصی' subtitle.
 * - Smooth animated gradient progress bar filling 0 -> 100%, then transitions to Settings Hub.
 * - Footer credit: 'طراحی و ساخت: مهندس صفی‌زاده'.
 */
@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeScale = remember { Animatable(0.65f) }
    val contentAlpha = remember { Animatable(0f) }
    val progress = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_halo")
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )

    LaunchedEffect(Unit) {
        launch {
            badgeScale.animateTo(1f, animationSpec = tween(600, easing = FastOutSlowInEasing))
        }
        launch {
            delay(150L)
            contentAlpha.animateTo(1f, animationSpec = tween(550))
        }
        launch {
            delay(200L)
            progress.animateTo(1f, animationSpec = tween(1450, easing = LinearEasing))
            delay(160L)
            onFinished()
        }
    }

    val brandGradient = Brush.linearGradient(
        colors = listOf(Color(0xFF3B82F6), Color(0xFF8B5CF6), Color(0xFFA855F7))
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFF3F8FF),
                        Color(0xFFF0EFFF),
                        Color(0xFFE3DCFF)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Double outer glowing halo ring around rounded-square gradient keyboard icon
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.scale(badgeScale.value)
            ) {
                Box(
                    modifier = Modifier
                        .size(126.dp)
                        .scale(haloScale)
                        .clip(RoundedCornerShape(36.dp))
                        .background(Color.White.copy(alpha = 0.55f))
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(
                                listOf(Color(0x553B82F6), Color(0x66A855F7))
                            ),
                            shape = RoundedCornerShape(36.dp)
                        )
                )
                Box(
                    modifier = Modifier
                        .size(102.dp)
                        .shadow(
                            elevation = 18.dp,
                            shape = RoundedCornerShape(28.dp),
                            ambientColor = Color(0xFF7C3AED).copy(alpha = 0.35f),
                            spotColor = Color(0xFF3B82F6).copy(alpha = 0.35f)
                        )
                        .clip(RoundedCornerShape(28.dp))
                        .background(brandGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Keyboard,
                        contentDescription = "My Keyboard",
                        tint = Color.White,
                        modifier = Modifier.size(56.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            Text(
                text = "My Keyboard",
                style = TextStyle(
                    brush = brandGradient,
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 32.sp,
                    letterSpacing = (-0.5).sp
                ),
                modifier = Modifier.alpha(contentAlpha.value)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "کیبورد فارسی اختصاصی",
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFF64748B),
                modifier = Modifier.alpha(contentAlpha.value)
            )
        }

        // Bottom thin animated gradient progress bar + creator credit
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 64.dp, vertical = 56.dp)
                .alpha(contentAlpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFDDE3F2))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(brandGradient)
                )
            }

            Text(
                text = "طراحی و ساخت: مهندس صفی‌زاده",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF7B879B)
            )
        }
    }
}
