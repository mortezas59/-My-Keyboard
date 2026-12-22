package com.example.keyboard

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardDoubleArrowDown
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Exact match to the user's reference screenshots:
 * - Seamless borderless aqua strip with NO white card wrapper and NO text inside.
 * - Soft luminous rainbow aurora mist rising strictly BOTTOM-TO-TOP and shimmering with voice RMS.
 * - Expanded mode: Checkmark (left), empty glowing center, Collapse chevron + scalloped X (right).
 * - Collapsed mode: Single compact rounded capsule bar with Checkmark (left), empty glowing center,
 *   and scalloped Keyboard icon (right) to restore all keys.
 */
@Composable
fun GlowingVoiceBar(
    palette: KeyboardPalette,
    rmsLevel: Float,
    collapsed: Boolean,
    onConfirm: () -> Unit,
    onToggleCollapse: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "aurora_wave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_phase"
    )
    val risePulse by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_rise"
    )
    val rmsNormalized by animateFloatAsState(
        targetValue = (rmsLevel / 10f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "rms_smooth"
    )

    val containerHeight = if (collapsed) 72.dp else 56.dp
    val topCorner = if (collapsed) 26.dp else 0.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(containerHeight)
            .clip(RoundedCornerShape(topStart = topCorner, topEnd = topCorner))
            .background(
                if (collapsed) {
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF83D9F0),
                            Color(0xFF5DC7EB),
                            Color(0xFF7FD9EF)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(palette.backgroundStart, palette.backgroundStart)
                    )
                }
            )
            .testTag(if (collapsed) "voice_bar_collapsed" else "voice_bar_expanded")
    ) {
        // Bottom-to-top animated rainbow aurora mist (empty luminous center!)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val dynamicLift = (0.52f + 0.34f * risePulse + 0.25f * rmsNormalized).coerceIn(0.45f, 1.0f)

            val blobs = listOf(
                Triple(0.18f + 0.04f * sin(wavePhase), Color(0xFF7B9CFF), 0.72f),        // Soft blue-lavender
                Triple(0.37f + 0.04f * cos(wavePhase * 1.1f), Color(0xFFFF82B8), 0.78f), // Luminous rose-pink
                Triple(0.55f + 0.05f * sin(wavePhase + 1.2f), Color(0xFFFFE066), 0.80f), // Warm golden yellow
                Triple(0.72f + 0.04f * cos(wavePhase + 2.0f), Color(0xFF66F0AE), 0.76f), // Mint green
                Triple(0.86f + 0.03f * sin(wavePhase * 0.9f), Color(0xFF47E1FA), 0.70f)  // Bright aqua-cyan
            )

            blobs.forEachIndexed { idx, (xFrac, col, alpha) ->
                val centerX = w * xFrac
                val localRise = dynamicLift + 0.08f * sin(wavePhase + idx * 0.9f)
                val radiusY = h * localRise * 0.95f
                val radiusX = w * 0.24f
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            col.copy(alpha = (alpha * (0.72f + 0.28f * rmsNormalized)).coerceIn(0f, 0.95f)),
                            col.copy(alpha = alpha * 0.36f),
                            Color.Transparent
                        ),
                        center = Offset(centerX, h * 1.04f),
                        radius = radiusX.coerceAtLeast(radiusY)
                    ),
                    topLeft = Offset(centerX - radiusX, h - radiusY * 1.08f),
                    size = androidx.compose.ui.geometry.Size(radiusX * 2f, radiusY * 1.9f)
                )
            }

            // Crisp soft white-aqua upward shimmer along the very bottom edge
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.16f + 0.14f * rmsNormalized)
                    ),
                    startY = h * 0.35f,
                    endY = h
                )
            )

            // Subtle halftone sparkle dots in lower-left for collapsed capsule (matches screenshot!)
            if (collapsed) {
                val dotColor = Color.White.copy(alpha = 0.28f)
                for (row in 0..3) {
                    for (col in 0..10) {
                        val r = (3.0f - row * 0.55f) * (1f - col / 14f)
                        if (r > 0.6f) {
                            drawCircle(
                                color = dotColor,
                                radius = r.dp.toPx(),
                                center = Offset(
                                    x = (14 + col * 11).dp.toPx(),
                                    y = h - (6 + row * 9).dp.toPx()
                                )
                            )
                        }
                    }
                }
            }
        }

        // Control buttons floating seamlessly on left & right (NO text in center!)
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: rounded-square or scalloped teal confirm checkmark (✓)
            if (collapsed) {
                ScallopedBadgeButton(
                    size = 46.dp,
                    fillColor = Color(0xFF00A2B2),
                    lobes = 8,
                    onClick = onConfirm,
                    testTag = "voice_confirm_collapsed"
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "تأیید تایپ صوتی",
                        tint = Color(0xFF06252B),
                        modifier = Modifier.size(22.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF008F9E))
                        .clickable(onClick = onConfirm)
                        .testTag("voice_confirm_expanded"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "تأیید تایپ صوتی",
                        tint = Color(0xFF07282E),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Right: either [Collapse ⌄ + Scalloped ×] OR [Scalloped Keyboard ⌨]
            if (collapsed) {
                ScallopedBadgeButton(
                    size = 48.dp,
                    fillColor = Color(0xFF00A2B2),
                    lobes = 12,
                    onClick = onToggleCollapse,
                    testTag = "voice_expand_keyboard"
                ) {
                    Icon(
                        imageVector = Icons.Default.Keyboard,
                        contentDescription = "بازگرداندن کیبورد",
                        tint = Color(0xFF06252B),
                        modifier = Modifier.size(22.dp)
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleCollapse)
                            .testTag("voice_collapse_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xC2DDF4F7)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardDoubleArrowDown,
                                contentDescription = "جمع کردن کیبورد برای حالت فقط صوتی",
                                tint = Color(0xFF1A3A42),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    ScallopedBadgeButton(
                        size = 44.dp,
                        fillColor = Color(0xFF00A0B0),
                        lobes = 12,
                        onClick = onCancel,
                        testTag = "voice_cancel_button"
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "بستن حالت صوتی",
                            tint = Color(0xFF07282E),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScallopedBadgeButton(
    size: Dp,
    fillColor: Color,
    lobes: Int,
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val baseR = (this.size.minDimension / 2f) * 0.88f
            val waveR = (this.size.minDimension / 2f) * 0.08f
            val path = Path()
            val steps = 72
            for (i in 0..steps) {
                val angle = (2.0 * PI * i / steps)
                val r = baseR + waveR * cos(lobes * angle).toFloat()
                val x = cx + r * cos(angle).toFloat()
                val y = cy + r * sin(angle).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path = path, color = fillColor)
        }
        content()
    }
}
