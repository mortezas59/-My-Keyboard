package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = AquaTealPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFF6F2),
    onPrimaryContainer = Color(0xFF003732),
    secondary = Color(0xFF0097A7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5F1F9),
    onSecondaryContainer = Color(0xFF00353D),
    tertiary = Color(0xFF5C6BC0),
    onTertiary = Color.White,
    background = CrispSurfaceLight,
    onBackground = InkDark,
    surface = CrispSurfaceLight,
    onSurface = InkDark,
    surfaceVariant = Color(0xFFE3F2F2),
    onSurfaceVariant = InkMuted,
    outline = SoftBorderLight,
    surfaceContainerLowest = CrispCardLight,
    surfaceContainerLow = Color(0xFFEEF7F7),
    surfaceContainer = Color(0xFFE5F2F2),
    surfaceContainerHigh = Color(0xFFDCEBEB)
)

private val DarkColorScheme = darkColorScheme(
    primary = AquaGlowDark,
    onPrimary = Color(0xFF002D35),
    primaryContainer = TealContainerDark,
    onPrimaryContainer = Color(0xFFB3ECF2),
    secondary = Color(0xFF80CBC4),
    onSecondary = Color(0xFF00332D),
    secondaryContainer = Color(0xFF173B3A),
    onSecondaryContainer = Color(0xFFC5F2EE),
    tertiary = Color(0xFF9FA8DA),
    onTertiary = Color(0xFF161E4A),
    background = SlateSurfaceDark,
    onBackground = InkLight,
    surface = SlateSurfaceDark,
    onSurface = InkLight,
    surfaceVariant = Color(0xFF1D2C36),
    onSurfaceVariant = InkMutedDark,
    outline = Color(0xFF2B414E),
    surfaceContainerLowest = Color(0xFF131F27),
    surfaceContainerLow = SlateCardDark,
    surfaceContainer = Color(0xFF1E2D38),
    surfaceContainerHigh = Color(0xFF263744)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AvaKeyboardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
