package com.example.keyboard

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

enum class KeyboardThemeId(
    val storageKey: String,
    val titleFa: String
) {
    AQUA_DEFAULT("aqua_default", "آبی-فیروزه‌ای"),
    LAVENDER_MIST("lavender_mist", "یاسی ملایم"),
    PEACH_CORAL("peach_coral", "مرجانی"),
    MIDNIGHT_SLATE("midnight_slate", "شب‌رنگ تیره"),
    CUSTOM("custom", "تم اختصاصی");

    companion object {
        fun fromKey(key: String?): KeyboardThemeId =
            entries.firstOrNull { it.storageKey == key } ?: AQUA_DEFAULT
    }
}

enum class KeyboardFontPreset(
    val storageKey: String,
    val titleFa: String,
    val fontSizeSp: Float,
    val isBold: Boolean
) {
    VAZIR_REGULAR("vazir_regular", "وزیر متن (متعادل)", 19f, false),
    VAZIR_BOLD("vazir_bold", "وزیر متن (ضخیم)", 20f, true),
    COMPACT_CLEAN("compact_clean", "ظریف و فشرده", 17f, false),
    LARGE_READABLE("large_readable", "درشت و خوانا", 22f, true);

    companion object {
        fun fromKey(key: String?): KeyboardFontPreset =
            entries.firstOrNull { it.storageKey == key } ?: VAZIR_REGULAR
    }
}

enum class KeyboardLayoutMode(
    val storageKey: String,
    val titleFa: String
) {
    NORMAL("normal", "عادی"),
    ONE_HANDED_RIGHT("one_handed_right", "یک‌دستی راست"),
    ONE_HANDED_LEFT("one_handed_left", "یک‌دستی چپ"),
    FLOATING("floating", "شناور"),
    SPLIT("split", "دوتکه");

    companion object {
        fun fromKey(key: String?): KeyboardLayoutMode =
            entries.firstOrNull { it.storageKey == key } ?: NORMAL
    }
}

enum class VoiceEngineType(
    val storageKey: String,
    val titleFa: String,
    val subtitleFa: String
) {
    ANDROID_SPEECH(
        "android_speech",
        "موتور صوتی آنلاین هوشمند (fa-IR / en-US)",
        "تایپ صوتی زنده و پیوسته با نقطه‌گذاری صوتی و تشخیص دقیق‌تر"
    ),
    CUSTOM_OFFLINE(
        "custom_offline",
        "موتور صوتی آفلاین اختصاصی",
        "اسلات آماده برای اتصال مدل آفلاین شما"
    );

    companion object {
        fun fromKey(key: String?): VoiceEngineType =
            entries.firstOrNull { it.storageKey == key } ?: ANDROID_SPEECH
    }
}

enum class VoiceLanguage(
    val storageKey: String,
    val localeTag: String,
    val labelFa: String,
    val shortLabel: String
) {
    PERSIAN("fa-IR", "fa-IR", "فارسی (ایران)", "FA"),
    ENGLISH("en-US", "en-US", "انگلیسی (US)", "EN");

    companion object {
        fun fromKey(key: String?): VoiceLanguage =
            entries.firstOrNull { it.storageKey == key } ?: PERSIAN
    }
}

data class KeyboardPalette(
    val id: KeyboardThemeId,
    val toolbarBackground: Color,
    val toolbarPillBackground: Color,
    val toolbarIcon: Color,
    val backgroundStart: Color,
    val backgroundEnd: Color,
    val keyTopSheen: Color,
    val keyBackground: Color,
    val keyBottomSheen: Color,
    val keyPressedBackground: Color,
    val keyBorder: Color,
    val keyText: Color,
    val keyHintText: Color,
    val specialTopSheen: Color,
    val specialKeyBackground: Color,
    val specialBottomSheen: Color,
    val specialKeyText: Color,
    val accent: Color,
    val accentSecondary: Color,
    val onAccent: Color,
    val previewBubbleBg: Color,
    val previewBubbleText: Color,
    val voiceSurface: Color,
    val noteCanvasTop: Color,
    val noteCanvasBottom: Color,
    val noteTextColor: Color,
    val isDark: Boolean
)

fun resolveKeyboardPalette(
    themeId: KeyboardThemeId,
    customBgHex: Long = 0xFFB8EAF5L,
    customKeyHex: Long = 0xE6FFFFFFL,
    customAccentHex: Long = 0xFF008B99L
): KeyboardPalette = when (themeId) {
    // Exact sky-blue seamless default keyboard from the user's reference screenshot
    KeyboardThemeId.AQUA_DEFAULT -> KeyboardPalette(
        id = themeId,
        toolbarBackground = Color(0xFFEAF6FF),
        toolbarPillBackground = Color(0xFFDCE6F0),
        toolbarIcon = Color(0xFF1C242C),
        backgroundStart = Color(0xFFB5E3FF),
        backgroundEnd = Color(0xFFAADDFD),
        keyTopSheen = Color(0xFFF3FAFF),
        keyBackground = Color(0xFFEAF7FF),
        keyBottomSheen = Color(0xFFCEE9FF),
        keyPressedBackground = Color(0xFF1E56C5),
        keyBorder = Color(0xFF96C4E8),
        keyText = Color(0xFF141B22),
        keyHintText = Color(0xFF283440),
        specialTopSheen = Color(0xFFEAF7FF),
        specialKeyBackground = Color(0xFFD6EEFF),
        specialBottomSheen = Color(0xFFCDE9FF),
        specialKeyText = Color(0xFF1A242E),
        accent = Color(0xFF008F9E),
        accentSecondary = Color(0xFF00A8B8),
        onAccent = Color(0xFFFFFFFF),
        previewBubbleBg = Color(0xFF1F4FA8),
        previewBubbleText = Color.White,
        voiceSurface = Color(0xFF8BE2DF),
        noteCanvasTop = Color(0xFF90E7E5),
        noteCanvasBottom = Color(0xFFB6EEFD),
        noteTextColor = Color(0xFF10252B),
        isDark = false
    )

    KeyboardThemeId.LAVENDER_MIST -> KeyboardPalette(
        id = themeId,
        toolbarBackground = Color(0xFFF3EEFF),
        toolbarPillBackground = Color(0xFFE4DAFA),
        toolbarIcon = Color(0xFF2E1E55),
        backgroundStart = Color(0xFFE6DCFF),
        backgroundEnd = Color(0xFFD8CBFC),
        keyTopSheen = Color(0xFFFCF9FF),
        keyBackground = Color(0xFFF4EEFF),
        keyBottomSheen = Color(0xFFE6DCFF),
        keyPressedBackground = Color(0xFF7C3AED),
        keyBorder = Color(0x367C3AED),
        keyText = Color(0xFF1F1638),
        keyHintText = Color(0xFF5D4D88),
        specialTopSheen = Color(0xFFF2ECFF),
        specialKeyBackground = Color(0xFFE4DAFE),
        specialBottomSheen = Color(0xFFD6C8FD),
        specialKeyText = Color(0xFF392369),
        accent = Color(0xFF7C3AED),
        accentSecondary = Color(0xFF4F46E5),
        onAccent = Color.White,
        previewBubbleBg = Color(0xFF5B21B6),
        previewBubbleText = Color.White,
        voiceSurface = Color(0xFFDCD5FF),
        noteCanvasTop = Color(0xFFEFF0FF),
        noteCanvasBottom = Color(0xFFE4DCFF),
        noteTextColor = Color(0xFF1F1638),
        isDark = false
    )

    KeyboardThemeId.PEACH_CORAL -> KeyboardPalette(
        id = themeId,
        toolbarBackground = Color(0xFFFFF1EA),
        toolbarPillBackground = Color(0xFFFCE0D2),
        toolbarIcon = Color(0xFF4B2316),
        backgroundStart = Color(0xFFFFD8C8),
        backgroundEnd = Color(0xFFFFDFC2),
        keyTopSheen = Color(0xFFFFFBF8),
        keyBackground = Color(0xFFFFF3EC),
        keyBottomSheen = Color(0xFFFFE1D2),
        keyPressedBackground = Color(0xFFE65100),
        keyBorder = Color(0x30D84315),
        keyText = Color(0xFF331B14),
        keyHintText = Color(0xFF7A4E3F),
        specialTopSheen = Color(0xFFFFEFE6),
        specialKeyBackground = Color(0xFFFFDFCE),
        specialBottomSheen = Color(0xFFFFCEB8),
        specialKeyText = Color(0xFF662916),
        accent = Color(0xFFD84315),
        accentSecondary = Color(0xFFF4511E),
        onAccent = Color.White,
        previewBubbleBg = Color(0xFFBF360C),
        previewBubbleText = Color.White,
        voiceSurface = Color(0xFFFFD8C8),
        noteCanvasTop = Color(0xFFFFEAE1),
        noteCanvasBottom = Color(0xFFFFF3EC),
        noteTextColor = Color(0xFF351B14),
        isDark = false
    )

    KeyboardThemeId.MIDNIGHT_SLATE -> KeyboardPalette(
        id = themeId,
        toolbarBackground = Color(0xFF101B23),
        toolbarPillBackground = Color(0xFF1E2F3B),
        toolbarIcon = Color(0xFFE6F4F7),
        backgroundStart = Color(0xFF14212A),
        backgroundEnd = Color(0xFF101B24),
        keyTopSheen = Color(0xFF283C4A),
        keyBackground = Color(0xFF233542),
        keyBottomSheen = Color(0xFF1D2D38),
        keyPressedBackground = Color(0xFF00ACC1),
        keyBorder = Color(0x3067E8F9),
        keyText = Color(0xFFEDF8FA),
        keyHintText = Color(0xFF8AB1BD),
        specialTopSheen = Color(0xFF203340),
        specialKeyBackground = Color(0xFF1A2A35),
        specialBottomSheen = Color(0xFF15232D),
        specialKeyText = Color(0xFFAADAE3),
        accent = Color(0xFF00B8CC),
        accentSecondary = Color(0xFF26C6DA),
        onAccent = Color(0xFF062026),
        previewBubbleBg = Color(0xFF00838F),
        previewBubbleText = Color.White,
        voiceSurface = Color(0xFF142833),
        noteCanvasTop = Color(0xFF11202A),
        noteCanvasBottom = Color(0xFF182C38),
        noteTextColor = Color(0xFFE7F5F8),
        isDark = true
    )

    KeyboardThemeId.CUSTOM -> {
        val bg = Color(customBgHex)
        val key = Color(customKeyHex)
        val acc = Color(customAccentHex)
        val bgLuminance = (0.299f * bg.red + 0.587f * bg.green + 0.114f * bg.blue)
        val isDarkBg = bgLuminance < 0.45f
        val textCol = if (isDarkBg) Color(0xFFEDF7FA) else Color(0xFF15252C)
        val hintCol = if (isDarkBg) Color(0xFFB0CAD4) else Color(0xFF4D6875)
        val toolbarBg = lerp(bg, if (isDarkBg) Color.Black else Color.White, if (isDarkBg) 0.18f else 0.52f)
        val toolbarPill = lerp(toolbarBg, bg, 0.45f)
        val keyTop = lerp(key, if (isDarkBg) Color.White else Color.White, if (isDarkBg) 0.08f else 0.4f)
        val keyBottom = lerp(key, bg, if (isDarkBg) 0.2f else 0.3f)
        val specialBg = lerp(key, bg, 0.38f)
        val accLum = (0.299f * acc.red + 0.587f * acc.green + 0.114f * acc.blue)

        KeyboardPalette(
            id = themeId,
            toolbarBackground = toolbarBg,
            toolbarPillBackground = toolbarPill,
            toolbarIcon = textCol,
            backgroundStart = bg,
            backgroundEnd = lerp(bg, if (isDarkBg) Color.Black else Color.White, 0.08f),
            keyTopSheen = keyTop,
            keyBackground = key,
            keyBottomSheen = keyBottom,
            keyPressedBackground = acc,
            keyBorder = acc.copy(alpha = 0.28f),
            keyText = textCol,
            keyHintText = hintCol,
            specialTopSheen = lerp(specialBg, Color.White, if (isDarkBg) 0.06f else 0.22f),
            specialKeyBackground = specialBg,
            specialBottomSheen = lerp(specialBg, bg, 0.3f),
            specialKeyText = textCol,
            accent = acc,
            accentSecondary = acc.copy(alpha = 0.85f),
            onAccent = if (accLum > 0.6f) Color(0xFF0A1E24) else Color.White,
            previewBubbleBg = acc,
            previewBubbleText = if (accLum > 0.6f) Color(0xFF0A1E24) else Color.White,
            voiceSurface = bg,
            noteCanvasTop = lerp(bg, Color.White, if (isDarkBg) 0.02f else 0.22f),
            noteCanvasBottom = lerp(bg, if (isDarkBg) Color.Black else Color.White, 0.12f),
            noteTextColor = textCol,
            isDark = isDarkBg
        )
    }
}
