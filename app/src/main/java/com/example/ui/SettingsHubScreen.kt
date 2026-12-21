package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class SettingsPage {
    HOME,
    LANGUAGES,
    THEMES,
    FONTS,
    LAYOUT,
    TYPING_SETTINGS,
    DICTIONARY,
    PLAYGROUND
}

data class ImeSystemStatus(
    val isEnabled: Boolean = false,
    val isSelected: Boolean = false,
    val hasMicPermission: Boolean = false
)

/**
 * Exact match to the user's main settings screenshot for 'My Keyboard':
 * - Soft airy white-lavender gradient background.
 * - Header: 'My Keyboard' + 'کیبورد اختصاصی شما'.
 * - Blue-to-violet gradient activation card with white pill 'فعال‌سازی' button.
 * - 2x3 grid of crisp white rounded cards: زبان‌ها، تم‌ها، فونت‌ها، چیدمان، تنظیمات کیبورد، فرهنگ لغت.
 * - Footer credit: 'طراحی و ساخت: مهندس صفی‌زاده'.
 */
@Composable
fun SettingsHubScreen(
    imeStatus: ImeSystemStatus,
    onActivateClick: () -> Unit,
    onNavigate: (SettingsPage) -> Unit,
    modifier: Modifier = Modifier
) {
    val bgBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFFF6F7FF), Color(0xFFEDF0FF), Color(0xFFF4F6FF))
    )
    val heroGradient = Brush.linearGradient(
        colors = listOf(Color(0xFF6088FC), Color(0xFF8B5CF6), Color(0xFF9353F4))
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header (RTL right-aligned)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "My Keyboard",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 28.sp
                    ),
                    color = Color(0xFF0F172A)
                )
                Text(
                    text = "کیبورد اختصاصی شما",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF64748B)
                )
            }

            // Hero blue-to-violet activation card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = Color(0xFF6366F1).copy(alpha = 0.25f),
                        spotColor = Color(0xFF8B5CF6).copy(alpha = 0.25f)
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(heroGradient)
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (imeStatus.isSelected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = when {
                                imeStatus.isSelected -> "کیبورد فعال و پیش‌فرض است"
                                imeStatus.isEnabled -> "مرحله ۲: انتخاب به‌عنوان پیش‌فرض"
                                else -> "کیبورد را فعال کنید"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }
                    Text(
                        text = "۱. روشن کردن My Keyboard   ۲. انتخاب به‌عنوان پیش‌فرض",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onActivateClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF4F46E5)
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("activate_keyboard_button")
                        ) {
                            Text(
                                text = when {
                                    imeStatus.isSelected -> "مدیریت کیبورد"
                                    imeStatus.isEnabled -> "انتخاب پیش‌فرض"
                                    else -> "فعال‌سازی"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }

                        Surface(
                            onClick = { onNavigate(SettingsPage.PLAYGROUND) },
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier.testTag("open_playground_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "تست زنده کیبورد",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            // Exact 2x3 grid of crisp white rounded feature cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HubFeatureCard(
                    title = "زبان‌ها",
                    subtitle = "فارسی و انگلیسی",
                    icon = Icons.Default.Language,
                    iconTint = Color(0xFF0EA5E9),
                    onClick = { onNavigate(SettingsPage.LANGUAGES) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("card_languages")
                )
                HubFeatureCard(
                    title = "تم‌ها",
                    subtitle = "تم آماده یا ساخت تم",
                    icon = Icons.Default.Palette,
                    iconTint = Color(0xFFF59E0B),
                    onClick = { onNavigate(SettingsPage.THEMES) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("card_themes")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HubFeatureCard(
                    title = "فونت‌ها",
                    subtitle = "فونت و اندازه",
                    icon = Icons.Default.TextFields,
                    iconTint = Color(0xFF64748B),
                    onClick = { onNavigate(SettingsPage.FONTS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("card_fonts")
                )
                HubFeatureCard(
                    title = "چیدمان",
                    subtitle = "ساخت کیبورد خودت",
                    icon = Icons.Default.Keyboard,
                    iconTint = Color(0xFF0D9488),
                    onClick = { onNavigate(SettingsPage.LAYOUT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("card_layout")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HubFeatureCard(
                    title = "تنظیمات کیبورد",
                    subtitle = "تایپ، صدا، پیشنهاد",
                    icon = Icons.Default.Settings,
                    iconTint = Color(0xFF475569),
                    onClick = { onNavigate(SettingsPage.TYPING_SETTINGS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("card_typing_settings")
                )
                HubFeatureCard(
                    title = "فرهنگ لغت",
                    subtitle = "کلمه‌های شخصی",
                    icon = Icons.Default.MenuBook,
                    iconTint = Color(0xFF16A34A),
                    onClick = { onNavigate(SettingsPage.DICTIONARY) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("card_dictionary")
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "طراحی و ساخت: مهندس صفی‌زاده",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF8A95A8),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun HubFeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = modifier
            .height(142.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconTint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(26.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF0F172A),
                        maxLines = 1
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF64748B),
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEEF2FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = Color(0xFF6366F1),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
