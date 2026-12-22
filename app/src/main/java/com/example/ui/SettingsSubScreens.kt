package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyboard.KeyboardFontPreset
import com.example.keyboard.KeyboardHeightPreset
import com.example.keyboard.KeyboardLanguage
import com.example.keyboard.KeyboardLayoutMode
import com.example.keyboard.KeyboardPreferencesRepository
import com.example.keyboard.KeyboardSettings
import com.example.keyboard.KeyboardThemeId
import com.example.keyboard.VoiceEngineType
import com.example.keyboard.VoiceLanguage
import com.example.keyboard.resolveKeyboardPalette

@Composable
fun SubPageScaffold(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    val bgBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFFF6F7FF), Color(0xFFEDF0FF), Color(0xFFF4F6FF))
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier.testTag("subpage_back_button")
                ) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "بازگشت",
                            tint = Color(0xFF0F172A)
                        )
                    }
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF64748B)
                    )
                }
            }
            content()
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun LanguagesSubScreen(
    settings: KeyboardSettings,
    preferences: KeyboardPreferencesRepository,
    onBack: () -> Unit
) {
    SubPageScaffold(
        title = "زبان‌ها",
        subtitle = "انتخاب زبان پیش‌فرض و رفتار اعداد فارسی",
        onBack = onBack
    ) {
        WhiteCardGroup {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("فارسی (پیش‌فرض)", style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F172A))
                    Text("چیدمان فشرده ۳ ردیفه با تمام ۳۲ حرف", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
                }
                Icon(Icons.Default.Check, null, tint = Color(0xFF4F46E5))
            }
            HorizontalDivider(color = Color(0xFFE2E8F0))
            SwitchItemRow(
                title = "فعال بودن انگلیسی",
                subtitle = "جابه‌جایی با نگه‌داشتن کلید فاصله",
                checked = settings.englishEnabled,
                onCheckedChange = { preferences.setEnglishEnabled(it) }
            )
            HorizontalDivider(color = Color(0xFFE2E8F0))
            SwitchItemRow(
                title = "درج عدد فارسی در حالت فارسی",
                subtitle = "در صفحه !#1 با زدن 1–0 حباب و عدد فارسی (۱–۰) تایپ می‌شود",
                checked = settings.persianDigitsInFaMode,
                onCheckedChange = { preferences.setPersianDigitsInFaMode(it) }
            )
            HorizontalDivider(color = Color(0xFFE2E8F0))
            SwitchItemRow(
                title = "نمایش برچسب فارسی روی کلید اعداد",
                subtitle = "در صفحه !#1 ظاهر کلیدها را به‌صورت ۱ تا ۰ نمایش می‌دهد",
                checked = settings.showPersianDigitsOnKeys,
                onCheckedChange = { preferences.setShowPersianDigitsOnKeys(it) }
            )
        }

        if (settings.englishEnabled) {
            WhiteCardGroup {
                Text(
                    "زبان هنگام باز شدن کیبورد",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF0F172A),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KeyboardLanguage.entries.forEach { lang ->
                        val active = settings.defaultLanguage == lang
                        Surface(
                            onClick = { preferences.setDefaultLanguage(lang) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) Color(0xFF4F46E5) else Color(0xFFF1F5F9),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    lang.labelFa,
                                    color = if (active) Color.White else Color(0xFF0F172A),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ThemesSubScreen(
    settings: KeyboardSettings,
    preferences: KeyboardPreferencesRepository,
    onBack: () -> Unit
) {
    val presetSwatches = listOf(
        Triple("آبی یخی", 0xFFA8E6F2L, 0xFF008F9EL),
        Triple("نعنایی", 0xFFA7F3D0L, 0xFF059669L),
        Triple("یاسی", 0xFFDDD6FEL, 0xFF7C3AEDL),
        Triple("صورتی", 0xFFFBCFE8L, 0xFFDB2777L),
        Triple("کهربایی", 0xFFFDE68AL, 0xFFD97706L),
        Triple("شب تیره", 0xFF1E293BL, 0xFF38BDF8L)
    )

    SubPageScaffold(
        title = "تم‌ها",
        subtitle = "تم‌های آماده یا ساخت تم اختصاصی",
        onBack = onBack
    ) {
        WhiteCardGroup {
            Text(
                "تم‌های آماده",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFF0F172A),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp)
            )
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    KeyboardThemeId.AQUA_DEFAULT,
                    KeyboardThemeId.LAVENDER_MIST,
                    KeyboardThemeId.PEACH_CORAL,
                    KeyboardThemeId.MIDNIGHT_SLATE
                ).forEach { id ->
                    val p = resolveKeyboardPalette(id)
                    val selected = settings.themeId == id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.horizontalGradient(listOf(p.backgroundStart, p.backgroundEnd)))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) Color(0xFF4F46E5) else Color(0x22000000),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { preferences.setTheme(id) }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(id.titleFa, color = p.keyText, style = MaterialTheme.typography.titleMedium)
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(p.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Check, null, tint = p.onAccent, modifier = Modifier.size(16.dp))
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(p.keyBackground)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        val initBgHsv = remember(settings.customBgColor) { colorToHsv(settings.customBgColor) }
        val initAccHsv = remember(settings.customAccentColor) { colorToHsv(settings.customAccentColor) }
        var bgHue by remember(settings.customBgColor) { mutableFloatStateOf(initBgHsv[0]) }
        var bgLight by remember(settings.customBgColor) { mutableFloatStateOf(initBgHsv[2]) }
        var accHue by remember(settings.customAccentColor) { mutableFloatStateOf(initAccHsv[0]) }

        val liveBg = Color.hsv(bgHue, 0.35f, bgLight.coerceIn(0.14f, 0.98f))
        val liveAcc = Color.hsv(accHue, 0.78f, 0.68f)
        val liveKey = if (bgLight < 0.45f) Color(0xFF2B3B48) else Color(0xEEFFFFFF)
        val applyLiveCustom = {
            preferences.setCustomColors(
                bgHex = (liveBg.toArgb().toLong() and 0xFFFFFFFFL),
                keyHex = (liveKey.toArgb().toLong() and 0xFFFFFFFFL),
                accentHex = (liveAcc.toArgb().toLong() and 0xFFFFFFFFL)
            )
        }

        WhiteCardGroup {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("ساخت تم اختصاصی آزاد", style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F172A))
                Text("رنگ پس‌زمینه، روشنایی و رنگ کلیدهای فعال را تنظیم کنید:", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))

                // Mini live keyboard preview
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(liveBg)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("ص", "ق", "ع", "ی", "ا").forEach { letter ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(liveKey),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letter,
                                color = if (bgLight < 0.45f) Color.White else Color(0xFF15252C),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1.1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(liveAcc),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("↵", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                Text("طیف رنگ پس‌زمینه", style = MaterialTheme.typography.labelMedium, color = Color(0xFF334155))
                Slider(
                    value = bgHue,
                    onValueChange = { bgHue = it },
                    onValueChangeFinished = applyLiveCustom,
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(thumbColor = liveAcc, activeTrackColor = liveAcc)
                )

                Text("روشنایی پس‌زمینه (تیره تا روشن)", style = MaterialTheme.typography.labelMedium, color = Color(0xFF334155))
                Slider(
                    value = bgLight,
                    onValueChange = { bgLight = it },
                    onValueChangeFinished = applyLiveCustom,
                    valueRange = 0.14f..0.98f,
                    colors = SliderDefaults.colors(thumbColor = liveAcc, activeTrackColor = liveAcc)
                )

                Text("طیف رنگ تأکید (دکمه‌های فعال و حباب)", style = MaterialTheme.typography.labelMedium, color = Color(0xFF334155))
                Slider(
                    value = accHue,
                    onValueChange = { accHue = it },
                    onValueChangeFinished = applyLiveCustom,
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(thumbColor = liveAcc, activeTrackColor = liveAcc)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presetSwatches.take(3).forEach { (name, bg, acc) ->
                        CustomThemeSwatch(
                            label = name,
                            bgHex = bg,
                            accentHex = acc,
                            selected = settings.themeId == KeyboardThemeId.CUSTOM && settings.customBgColor == bg,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val keyHex = if (bg == 0xFF1E293BL) 0xFF334155L else 0xEAFFFFFFL
                                preferences.setCustomColors(bg, keyHex, acc)
                            }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presetSwatches.drop(3).forEach { (name, bg, acc) ->
                        CustomThemeSwatch(
                            label = name,
                            bgHex = bg,
                            accentHex = acc,
                            selected = settings.themeId == KeyboardThemeId.CUSTOM && settings.customBgColor == bg,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val keyHex = if (bg == 0xFF1E293BL) 0xFF334155L else 0xEAFFFFFFL
                                preferences.setCustomColors(bg, keyHex, acc)
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun colorToHsv(argb: Long): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(argb.toInt(), hsv)
    return hsv
}

@Composable
private fun CustomThemeSwatch(
    label: String,
    bgHex: Long,
    accentHex: Long,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color(bgHex),
        modifier = modifier
            .height(62.dp)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) Color(0xFF4F46E5) else Color(0x22000000),
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color(accentHex))
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                label,
                color = if (bgHex == 0xFF1E293BL) Color.White else Color(0xFF0F172A),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
fun FontsSubScreen(
    settings: KeyboardSettings,
    preferences: KeyboardPreferencesRepository,
    onBack: () -> Unit
) {
    SubPageScaffold(
        title = "فونت‌ها و اندازه",
        subtitle = "سبک نوشتار حروف و ارتفاع کلیدها",
        onBack = onBack
    ) {
        WhiteCardGroup {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("سبک فونت کلیدها", style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F172A))
                KeyboardFontPreset.entries.forEach { preset ->
                    val selected = settings.fontPreset == preset
                    Surface(
                        onClick = { preferences.setFontPreset(preset) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) Color(0xFFEEF2FF) else Color(0xFFF8FAFC),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) Color(0xFF4F46E5) else Color(0xFFE2E8F0),
                                shape = RoundedCornerShape(14.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(preset.titleFa, style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F172A))
                                Text(
                                    "نمونه: ض ص ث ق ف — ۱۲۳",
                                    fontSize = preset.fontSizeSp.sp,
                                    fontWeight = if (preset.isBold) FontWeight.Bold else FontWeight.Normal,
                                    color = Color(0xFF475569)
                                )
                            }
                            if (selected) Icon(Icons.Default.Check, null, tint = Color(0xFF4F46E5))
                        }
                    }
                }
            }
        }

        WhiteCardGroup {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("ارتفاع کلیدهای کیبورد", style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F172A))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KeyboardHeightPreset.entries.forEach { preset ->
                        val active = settings.heightPreset == preset
                        Surface(
                            onClick = { preferences.setHeightPreset(preset) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) Color(0xFF4F46E5) else Color(0xFFF1F5F9),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    preset.labelFa,
                                    color = if (active) Color.White else Color(0xFF0F172A),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LayoutSubScreen(
    settings: KeyboardSettings,
    preferences: KeyboardPreferencesRepository,
    onOpenPlayground: () -> Unit,
    onBack: () -> Unit
) {
    SubPageScaffold(
        title = "چیدمان کیبورد",
        subtitle = "انتخاب حالت عادی، یک‌دستی، شناور یا دوتکه",
        onBack = onBack
    ) {
        WhiteCardGroup {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("حالت نمایش کیبورد", style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F172A))
                KeyboardLayoutMode.entries.forEach { mode ->
                    val selected = settings.layoutMode == mode
                    Surface(
                        onClick = { preferences.setLayoutMode(mode) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) Color(0xFFEEF2FF) else Color(0xFFF8FAFC),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) Color(0xFF4F46E5) else Color(0xFFE2E8F0),
                                shape = RoundedCornerShape(14.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(mode.titleFa, style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F172A))
                            if (selected) Icon(Icons.Default.Check, null, tint = Color(0xFF4F46E5))
                        }
                    }
                }
            }
        }

        Button(
            onClick = onOpenPlayground,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("مشاهده و تست زنده چیدمان", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun TypingSettingsSubScreen(
    settings: KeyboardSettings,
    hasMicPermission: Boolean,
    preferences: KeyboardPreferencesRepository,
    onRequestMicPermission: () -> Unit,
    onBack: () -> Unit
) {
    SubPageScaffold(
        title = "تنظیمات کیبورد",
        subtitle = "موتور صوتی، تایپ، صدا و بازخورد لمسی",
        onBack = onBack
    ) {
        // Modular Voice Engine selector (supports user's custom offline ASR engine slot!)
        WhiteCardGroup {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Mic, null, tint = Color(0xFF008F9E), modifier = Modifier.size(20.dp))
                    Text("موتور تایپ صوتی", style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F172A))
                }

                VoiceEngineType.entries.forEach { engine ->
                    val active = settings.voiceEngineType == engine
                    Surface(
                        onClick = { preferences.setVoiceEngineType(engine) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) Color(0xFFE6FAFC) else Color(0xFFF8FAFC),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) Color(0xFF008F9E) else Color(0xFFE2E8F0),
                                shape = RoundedCornerShape(14.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(engine.titleFa, style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F172A))
                                Text(engine.subtitleFa, style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
                            }
                            if (active) Icon(Icons.Default.Check, null, tint = Color(0xFF008F9E))
                        }
                    }
                }

                if (!hasMicPermission) {
                    Button(
                        onClick = onRequestMicPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF008F9E)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("فعال‌سازی دسترسی میکروفون")
                    }
                }

                if (settings.voiceEngineType == VoiceEngineType.ANDROID_SPEECH) {
                    HorizontalDivider(color = Color(0xFFE2E8F0))
                    Text("زبان تشخیص گفتار آنلاین", style = MaterialTheme.typography.labelLarge, color = Color(0xFF0F172A))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VoiceLanguage.entries.forEach { lang ->
                            val selected = settings.voiceLanguage == lang
                            Surface(
                                onClick = { preferences.setVoiceLanguage(lang) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) Color(0xFF008F9E) else Color(0xFFF1F5F9),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        lang.labelFa,
                                        color = if (selected) Color.White else Color(0xFF0F172A),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "فرمان‌های صوتی فعال: «نقطه»، «ویرگول»، «علامت سوال»، «خط جدید»، «نیم‌فاصله»، «گیومه باز/بسته».",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF64748B)
                    )
                }
            }
        }

        WhiteCardGroup {
            SwitchItemRow(
                title = "تایپ صوتی پیوسته",
                subtitle = "ادامه خودکار گوش دادن بعد از مکث کوتاه تا زمان زدن ✓ یا ×",
                checked = settings.voiceContinuousEnabled,
                onCheckedChange = { preferences.setVoiceContinuousEnabled(it) }
            )
            HorizontalDivider(color = Color(0xFFE2E8F0))
            SwitchItemRow(
                title = "نقطه‌گذاری صوتی هوشمند",
                subtitle = "تبدیل کلماتی مثل «نقطه» و «ویرگول» و «خط جدید» به علامت",
                checked = settings.voicePunctuationEnabled,
                onCheckedChange = { preferences.setVoicePunctuationEnabled(it) }
            )
            HorizontalDivider(color = Color(0xFFE2E8F0))
            SwitchItemRow(
                title = "حباب پیش‌نمایش کلید",
                subtitle = "نمایش حرف یا عدد فارسی بالای کلید هنگام لمس",
                checked = settings.keyPreviewEnabled,
                onCheckedChange = { preferences.setKeyPreviewEnabled(it) }
            )
            HorizontalDivider(color = Color(0xFFE2E8F0))
            SwitchItemRow(
                title = "اصلاح خودکار نیم‌فاصله",
                subtitle = "اعمال هوشمند نیم‌فاصله در تایپ دستی و تایپ صوتی",
                checked = settings.autoZwnjEnabled,
                onCheckedChange = { preferences.setAutoZwnjEnabled(it) }
            )
            HorizontalDivider(color = Color(0xFFE2E8F0))
            SwitchItemRow(
                title = "دوبار فاصله = نقطه",
                subtitle = "با دو لمس سریع فاصله، یک نقطه و فاصله درج می‌شود",
                checked = settings.doubleSpacePeriodEnabled,
                onCheckedChange = { preferences.setDoubleSpacePeriodEnabled(it) }
            )
            HorizontalDivider(color = Color(0xFFE2E8F0))
            SwitchItemRow(
                title = "نمایش کلیدهای سریع «،» و «.»",
                subtitle = "افزودن نقطه و ویرگول کنار کلید فاصله در ردیف پایین",
                checked = settings.showPunctuationRowKeys,
                onCheckedChange = { preferences.setShowPunctuationRowKeys(it) }
            )
            HorizontalDivider(color = Color(0xFFE2E8F0))
            SwitchItemRow(
                title = "لرزش هنگام لمس کلیدها",
                subtitle = "بازخورد لمسی ملایم در هر ضربه و حرکت مکان‌نما",
                checked = settings.hapticEnabled,
                onCheckedChange = { preferences.setHapticEnabled(it) }
            )
            HorizontalDivider(color = Color(0xFFE2E8F0))
            SwitchItemRow(
                title = "صدای لمس کلیدها",
                subtitle = "پخش صدای کوتاه هنگام تایپ",
                checked = settings.soundEnabled,
                onCheckedChange = { preferences.setSoundEnabled(it) }
            )
            HorizontalDivider(color = Color(0xFFE2E8F0))
            SwitchItemRow(
                title = "پیشنهاد کلمه‌ها",
                subtitle = "نمایش نوار پیشنهاد از فرهنگ لغت شخصی و واژگان فارسی",
                checked = settings.suggestionsEnabled,
                onCheckedChange = { preferences.setSuggestionsEnabled(it) }
            )
        }
    }
}

@Composable
fun DictionarySubScreen(
    settings: KeyboardSettings,
    preferences: KeyboardPreferencesRepository,
    onBack: () -> Unit
) {
    var newWord by remember { mutableStateOf("") }

    SubPageScaffold(
        title = "فرهنگ لغت شخصی",
        subtitle = "افزودن کلمه‌ها و اصطلاحات پرتکرار فارسی",
        onBack = onBack
    ) {
        WhiteCardGroup {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newWord,
                    onValueChange = { newWord = it },
                    placeholder = { Text("کلمه جدید…") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (newWord.isNotBlank()) {
                            preferences.addDictionaryWord(newWord)
                            newWord = ""
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                    modifier = Modifier.height(52.dp)
                ) {
                    Icon(Icons.Default.Add, "افزودن")
                }
            }
        }

        WhiteCardGroup {
            if (settings.personalDictionary.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("هنوز کلمه‌ای اضافه نشده است", color = Color(0xFF64748B))
                }
            } else {
                settings.personalDictionary.forEachIndexed { idx, word ->
                    if (idx > 0) HorizontalDivider(color = Color(0xFFE2E8F0))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(word, style = MaterialTheme.typography.bodyLarge, color = Color(0xFF0F172A))
                        IconButton(onClick = { preferences.removeDictionaryWord(word) }) {
                            Icon(Icons.Default.DeleteOutline, "حذف", tint = Color(0xFF94A3B8))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WhiteCardGroup(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SwitchItemRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F172A))
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF4F46E5)
            )
        )
    }
}
