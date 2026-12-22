package com.example.keyboard

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

enum class KeyboardHeightPreset(val storageKey: String, val labelFa: String, val keyHeightDp: Int) {
    COMPACT("compact", "فشرده", 44),
    NORMAL("normal", "استاندارد", 50),
    TALL("tall", "بزرگ", 56);

    companion object {
        fun fromKey(key: String?): KeyboardHeightPreset =
            entries.firstOrNull { it.storageKey == key } ?: NORMAL
    }
}

enum class KeyboardLanguage(val storageKey: String, val labelFa: String) {
    PERSIAN("fa", "فارسی"),
    ENGLISH("en", "English");

    companion object {
        fun fromKey(key: String?): KeyboardLanguage =
            entries.firstOrNull { it.storageKey == key } ?: PERSIAN
    }
}

data class KeyboardSettings(
    val themeId: KeyboardThemeId = KeyboardThemeId.AQUA_DEFAULT,
    val customBgColor: Long = 0xFFB8EAF5L,
    val customKeyColor: Long = 0xE8FFFFFFL,
    val customAccentColor: Long = 0xFF008F9EL,
    val defaultLanguage: KeyboardLanguage = KeyboardLanguage.PERSIAN,
    val persianEnabled: Boolean = true,
    val englishEnabled: Boolean = true,
    val fontPreset: KeyboardFontPreset = KeyboardFontPreset.VAZIR_REGULAR,
    val heightPreset: KeyboardHeightPreset = KeyboardHeightPreset.NORMAL,
    val layoutMode: KeyboardLayoutMode = KeyboardLayoutMode.NORMAL,
    val voiceEngineType: VoiceEngineType = VoiceEngineType.ANDROID_SPEECH,
    val voiceLanguage: VoiceLanguage = VoiceLanguage.PERSIAN,
    val voiceContinuousEnabled: Boolean = true,
    val voicePunctuationEnabled: Boolean = true,
    val autoZwnjEnabled: Boolean = true,
    val keyPreviewEnabled: Boolean = true,
    val hapticEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val suggestionsEnabled: Boolean = true,
    val doubleSpacePeriodEnabled: Boolean = true,
    val showPunctuationRowKeys: Boolean = false,
    val persianDigitsInFaMode: Boolean = true,
    val showPersianDigitsOnKeys: Boolean = true,
    val floatingOffsetX: Float = 0f,
    val floatingOffsetY: Float = 0f,
    val clipboardHistory: List<String> = DEFAULT_CLIPBOARD_SNIPPETS,
    val pinnedClipboardItems: List<String> = emptyList(),
    val personalDictionary: List<String> = DEFAULT_DICTIONARY_WORDS
) {
    fun activePalette(): KeyboardPalette = resolveKeyboardPalette(
        themeId = themeId,
        customBgHex = customBgColor,
        customKeyHex = customKeyColor,
        customAccentHex = customAccentColor
    )

    fun orderedClipboard(): List<String> {
        val pinned = pinnedClipboardItems.filter { it.isNotBlank() }
        val others = clipboardHistory.filter { it.isNotBlank() && it !in pinned }
        return pinned + others
    }

    companion object {
        val DEFAULT_CLIPBOARD_SNIPPETS = listOf(
            "من همان‌گونه که هستم ارزشمندم، بهترینم و لایق بهترین‌ها!",
            "سلام، وقتتون بخیر",
            "سپاسگزارم از پیام شما"
        )
        val DEFAULT_DICTIONARY_WORDS = listOf(
            "همان‌گونه",
            "بهترین‌ها",
            "ارزشمندم",
            "می‌خواهم",
            "سپاسگزارم"
        )
    }
}

class KeyboardPreferencesRepository(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<KeyboardSettings> = _settings.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        _settings.value = loadSettings()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun release() {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    fun reload() {
        _settings.value = loadSettings()
    }

    private fun loadStringList(key: String, fallback: List<String>): List<String> {
        val raw = prefs.getString(key, null) ?: return fallback
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i)
                    if (item.isNotBlank()) add(item)
                }
            }
        }.getOrDefault(fallback)
    }

    private fun saveStringList(key: String, items: List<String>) {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    private fun loadSettings(): KeyboardSettings = KeyboardSettings(
        themeId = KeyboardThemeId.fromKey(prefs.getString(KEY_THEME, null)),
        customBgColor = prefs.getLong(KEY_CUSTOM_BG, 0xFFB8EAF5L),
        customKeyColor = prefs.getLong(KEY_CUSTOM_KEY, 0xE8FFFFFFL),
        customAccentColor = prefs.getLong(KEY_CUSTOM_ACCENT, 0xFF008F9EL),
        defaultLanguage = KeyboardLanguage.fromKey(prefs.getString(KEY_DEFAULT_LANG, null)),
        persianEnabled = prefs.getBoolean(KEY_FA_ENABLED, true),
        englishEnabled = prefs.getBoolean(KEY_EN_ENABLED, true),
        fontPreset = KeyboardFontPreset.fromKey(prefs.getString(KEY_FONT, null)),
        heightPreset = KeyboardHeightPreset.fromKey(prefs.getString(KEY_HEIGHT, null)),
        layoutMode = KeyboardLayoutMode.fromKey(prefs.getString(KEY_LAYOUT_MODE, null)),
        voiceEngineType = VoiceEngineType.fromKey(prefs.getString(KEY_VOICE_ENGINE, null)),
        voiceLanguage = VoiceLanguage.fromKey(prefs.getString(KEY_VOICE_LANG, null)),
        voiceContinuousEnabled = prefs.getBoolean(KEY_VOICE_CONTINUOUS, true),
        voicePunctuationEnabled = prefs.getBoolean(KEY_VOICE_PUNCTUATION, true),
        autoZwnjEnabled = prefs.getBoolean(KEY_AUTO_ZWNJ, true),
        keyPreviewEnabled = prefs.getBoolean(KEY_PREVIEW_BUBBLE, true),
        hapticEnabled = prefs.getBoolean(KEY_HAPTIC, true),
        soundEnabled = prefs.getBoolean(KEY_SOUND, false),
        suggestionsEnabled = prefs.getBoolean(KEY_SUGGESTIONS, true),
        doubleSpacePeriodEnabled = prefs.getBoolean(KEY_DOUBLE_SPACE_PERIOD, true),
        showPunctuationRowKeys = prefs.getBoolean(KEY_SHOW_PUNCT_KEYS, false),
        persianDigitsInFaMode = prefs.getBoolean(KEY_FA_DIGITS, true),
        showPersianDigitsOnKeys = prefs.getBoolean(KEY_FA_DIGIT_LABELS, true),
        floatingOffsetX = prefs.getFloat(KEY_FLOAT_X, 0f),
        floatingOffsetY = prefs.getFloat(KEY_FLOAT_Y, 0f),
        clipboardHistory = loadStringList(KEY_CLIPBOARD, KeyboardSettings.DEFAULT_CLIPBOARD_SNIPPETS),
        pinnedClipboardItems = loadStringList(KEY_PINNED_CLIPBOARD, emptyList()),
        personalDictionary = loadStringList(KEY_DICTIONARY, KeyboardSettings.DEFAULT_DICTIONARY_WORDS)
    )

    fun setTheme(themeId: KeyboardThemeId) {
        prefs.edit().putString(KEY_THEME, themeId.storageKey).apply()
        _settings.value = _settings.value.copy(themeId = themeId)
    }

    fun cycleTheme(): KeyboardThemeId {
        val list = listOf(
            KeyboardThemeId.AQUA_DEFAULT,
            KeyboardThemeId.LAVENDER_MIST,
            KeyboardThemeId.PEACH_CORAL,
            KeyboardThemeId.MIDNIGHT_SLATE
        )
        val idx = list.indexOf(_settings.value.themeId)
        val next = list[(idx + 1) % list.size]
        setTheme(next)
        return next
    }

    fun setCustomColors(bgHex: Long, keyHex: Long, accentHex: Long) {
        prefs.edit()
            .putString(KEY_THEME, KeyboardThemeId.CUSTOM.storageKey)
            .putLong(KEY_CUSTOM_BG, bgHex)
            .putLong(KEY_CUSTOM_KEY, keyHex)
            .putLong(KEY_CUSTOM_ACCENT, accentHex)
            .apply()
        _settings.value = _settings.value.copy(
            themeId = KeyboardThemeId.CUSTOM,
            customBgColor = bgHex,
            customKeyColor = keyHex,
            customAccentColor = accentHex
        )
    }

    fun setDefaultLanguage(lang: KeyboardLanguage) {
        prefs.edit().putString(KEY_DEFAULT_LANG, lang.storageKey).apply()
        _settings.value = _settings.value.copy(defaultLanguage = lang)
    }

    fun setEnglishEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_EN_ENABLED, enabled).apply()
        _settings.value = _settings.value.copy(englishEnabled = enabled)
    }

    fun setPersianDigitsInFaMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FA_DIGITS, enabled).apply()
        _settings.value = _settings.value.copy(persianDigitsInFaMode = enabled)
    }

    fun setShowPersianDigitsOnKeys(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FA_DIGIT_LABELS, enabled).apply()
        _settings.value = _settings.value.copy(showPersianDigitsOnKeys = enabled)
    }

    fun setFontPreset(preset: KeyboardFontPreset) {
        prefs.edit().putString(KEY_FONT, preset.storageKey).apply()
        _settings.value = _settings.value.copy(fontPreset = preset)
    }

    fun setHeightPreset(preset: KeyboardHeightPreset) {
        prefs.edit().putString(KEY_HEIGHT, preset.storageKey).apply()
        _settings.value = _settings.value.copy(heightPreset = preset)
    }

    fun setLayoutMode(mode: KeyboardLayoutMode) {
        prefs.edit().putString(KEY_LAYOUT_MODE, mode.storageKey).apply()
        _settings.value = _settings.value.copy(layoutMode = mode)
    }

    fun setFloatingOffset(offsetX: Float, offsetY: Float) {
        val clampedX = offsetX.coerceIn(-120f, 120f)
        val clampedY = offsetY.coerceIn(-220f, 40f)
        prefs.edit()
            .putFloat(KEY_FLOAT_X, clampedX)
            .putFloat(KEY_FLOAT_Y, clampedY)
            .apply()
        _settings.value = _settings.value.copy(floatingOffsetX = clampedX, floatingOffsetY = clampedY)
    }

    fun resetFloatingOffset() = setFloatingOffset(0f, 0f)

    fun setVoiceEngineType(engine: VoiceEngineType) {
        prefs.edit().putString(KEY_VOICE_ENGINE, engine.storageKey).apply()
        _settings.value = _settings.value.copy(voiceEngineType = engine)
    }

    fun setVoiceLanguage(language: VoiceLanguage) {
        prefs.edit().putString(KEY_VOICE_LANG, language.storageKey).apply()
        _settings.value = _settings.value.copy(voiceLanguage = language)
    }

    fun setVoiceContinuousEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VOICE_CONTINUOUS, enabled).apply()
        _settings.value = _settings.value.copy(voiceContinuousEnabled = enabled)
    }

    fun setVoicePunctuationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VOICE_PUNCTUATION, enabled).apply()
        _settings.value = _settings.value.copy(voicePunctuationEnabled = enabled)
    }

    fun setAutoZwnjEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_ZWNJ, enabled).apply()
        _settings.value = _settings.value.copy(autoZwnjEnabled = enabled)
    }

    fun setKeyPreviewEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PREVIEW_BUBBLE, enabled).apply()
        _settings.value = _settings.value.copy(keyPreviewEnabled = enabled)
    }

    fun setHapticEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTIC, enabled).apply()
        _settings.value = _settings.value.copy(hapticEnabled = enabled)
    }

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND, enabled).apply()
        _settings.value = _settings.value.copy(soundEnabled = enabled)
    }

    fun setSuggestionsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SUGGESTIONS, enabled).apply()
        _settings.value = _settings.value.copy(suggestionsEnabled = enabled)
    }

    fun setDoubleSpacePeriodEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DOUBLE_SPACE_PERIOD, enabled).apply()
        _settings.value = _settings.value.copy(doubleSpacePeriodEnabled = enabled)
    }

    fun setShowPunctuationRowKeys(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_PUNCT_KEYS, enabled).apply()
        _settings.value = _settings.value.copy(showPunctuationRowKeys = enabled)
    }

    fun addClipboardItem(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val updated = (listOf(trimmed) + _settings.value.clipboardHistory.filterNot { it == trimmed })
            .take(MAX_CLIPS)
        saveStringList(KEY_CLIPBOARD, updated)
        _settings.value = _settings.value.copy(clipboardHistory = updated)
    }

    fun removeClipboardItem(text: String) {
        val updatedHistory = _settings.value.clipboardHistory.filterNot { it == text }
        val updatedPinned = _settings.value.pinnedClipboardItems.filterNot { it == text }
        saveStringList(KEY_CLIPBOARD, updatedHistory)
        saveStringList(KEY_PINNED_CLIPBOARD, updatedPinned)
        _settings.value = _settings.value.copy(
            clipboardHistory = updatedHistory,
            pinnedClipboardItems = updatedPinned
        )
    }

    fun togglePinClipboardItem(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val currentPinned = _settings.value.pinnedClipboardItems
        val updatedPinned = if (trimmed in currentPinned) {
            currentPinned.filterNot { it == trimmed }
        } else {
            (listOf(trimmed) + currentPinned).take(MAX_PINNED)
        }
        val updatedHistory = if (trimmed !in _settings.value.clipboardHistory) {
            (listOf(trimmed) + _settings.value.clipboardHistory).take(MAX_CLIPS)
        } else {
            _settings.value.clipboardHistory
        }
        saveStringList(KEY_PINNED_CLIPBOARD, updatedPinned)
        saveStringList(KEY_CLIPBOARD, updatedHistory)
        _settings.value = _settings.value.copy(
            pinnedClipboardItems = updatedPinned,
            clipboardHistory = updatedHistory
        )
    }

    fun clearUnpinnedClipboard() {
        val pinned = _settings.value.pinnedClipboardItems
        val remaining = _settings.value.clipboardHistory.filter { it in pinned }
        saveStringList(KEY_CLIPBOARD, remaining)
        _settings.value = _settings.value.copy(clipboardHistory = remaining)
    }

    fun addDictionaryWord(word: String) {
        val cleaned = word.trim()
        if (cleaned.isEmpty()) return
        val updated = (listOf(cleaned) + _settings.value.personalDictionary.filterNot { it == cleaned })
        saveStringList(KEY_DICTIONARY, updated)
        _settings.value = _settings.value.copy(personalDictionary = updated)
    }

    fun removeDictionaryWord(word: String) {
        val updated = _settings.value.personalDictionary.filterNot { it == word }
        saveStringList(KEY_DICTIONARY, updated)
        _settings.value = _settings.value.copy(personalDictionary = updated)
    }

    companion object {
        private const val PREFS_NAME = "my_keyboard_prefs"
        private const val KEY_THEME = "theme_id"
        private const val KEY_CUSTOM_BG = "custom_bg"
        private const val KEY_CUSTOM_KEY = "custom_key"
        private const val KEY_CUSTOM_ACCENT = "custom_accent"
        private const val KEY_DEFAULT_LANG = "default_lang"
        private const val KEY_FA_ENABLED = "fa_enabled"
        private const val KEY_EN_ENABLED = "en_enabled"
        private const val KEY_FONT = "font_preset"
        private const val KEY_HEIGHT = "height_preset"
        private const val KEY_LAYOUT_MODE = "layout_mode"
        private const val KEY_VOICE_ENGINE = "voice_engine"
        private const val KEY_VOICE_LANG = "voice_lang"
        private const val KEY_VOICE_CONTINUOUS = "voice_continuous"
        private const val KEY_VOICE_PUNCTUATION = "voice_punctuation"
        private const val KEY_AUTO_ZWNJ = "auto_zwnj"
        private const val KEY_PREVIEW_BUBBLE = "preview_bubble"
        private const val KEY_HAPTIC = "haptic_enabled"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_SUGGESTIONS = "suggestions_enabled"
        private const val KEY_DOUBLE_SPACE_PERIOD = "double_space_period"
        private const val KEY_SHOW_PUNCT_KEYS = "show_punct_keys"
        private const val KEY_FA_DIGITS = "fa_digits"
        private const val KEY_FA_DIGIT_LABELS = "fa_digit_labels"
        private const val KEY_FLOAT_X = "float_x"
        private const val KEY_FLOAT_Y = "float_y"
        private const val KEY_CLIPBOARD = "clipboard_history"
        private const val KEY_PINNED_CLIPBOARD = "pinned_clipboard_items"
        private const val KEY_DICTIONARY = "personal_dictionary"
        private const val MAX_CLIPS = 25
        private const val MAX_PINNED = 10
    }
}
