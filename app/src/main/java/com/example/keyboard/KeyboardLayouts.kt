package com.example.keyboard

enum class KeyboardMode {
    PERSIAN,
    ENGLISH,
    SYMBOLS_1, // 1/3: Symbols + fixed 1..0 top row
    SYMBOLS_2, // 2/3: Smileys & hearts + fixed 1..0 top row
    SYMBOLS_3  // 3/3: Hands & nature + fixed 1..0 top row
}

enum class KeyboardPanel {
    KEYS,
    CURSOR_PAD,
    CLIPBOARD,
    TRANSLATE,
    MORE_TOOLS,
    EMOJI
}

data class KeySpec(
    val label: String,
    val output: String = label,
    val shiftedLabel: String? = null,
    val shiftedOutput: String? = shiftedLabel,
    val hint: String? = null,
    val alternates: List<String> = emptyList(),
    val weight: Float = 1f
)

data class EmojiCategory(
    val titleFa: String,
    val icon: String,
    val emojis: List<String>
)

object KeyboardLayouts {

    private val persianDigitsMap = mapOf(
        '0' to '۰', '1' to '۱', '2' to '۲', '3' to '۳', '4' to '۴',
        '5' to '۵', '6' to '۶', '7' to '۷', '8' to '۸', '9' to '۹'
    )

    fun toPersianDigit(digit: String): String =
        digit.map { persianDigitsMap[it] ?: it }.joinToString("")

    /**
     * EXACT 9-9-9 Persian key layout from the user's default keyboard screenshot.
     * Covers all 32 Persian letters + آ، ئ، ء directly (with Shift flip & long-press alternates).
     */
    val persianRow1: List<KeySpec> = listOf(
        KeySpec("ص", shiftedLabel = "ض", hint = "ض", alternates = listOf("ض", "ص", "ً")),
        KeySpec("ث", alternates = listOf("ث", "ٍ")),
        KeySpec("ق", alternates = listOf("ق", "َ")),
        KeySpec("ف", alternates = listOf("ف", "ِ")),
        KeySpec("ع", shiftedLabel = "غ", hint = "غ", alternates = listOf("غ", "ع", "ّ")),
        KeySpec("ه", alternates = listOf("ۀ", "ة", "ه")),
        KeySpec("خ", alternates = listOf("خ", "ْ")),
        KeySpec("ح", alternates = listOf("ح", "ـ")),
        KeySpec("ج", alternates = listOf("ج", "چ"))
    )

    val persianRow2: List<KeySpec> = listOf(
        KeySpec("س", alternates = listOf("س", "ش")),
        KeySpec("ی", shiftedLabel = "ئ", hint = "ئ", alternates = listOf("ئ", "ی", "ى")),
        KeySpec("ب", alternates = listOf("ب", "پ")),
        KeySpec("ل", alternates = listOf("ل", "لا")),
        KeySpec("ا", shiftedLabel = "آ", hint = "آ", alternates = listOf("آ", "أ", "إ", "ا")),
        KeySpec("ت", alternates = listOf("ت", "ة")),
        KeySpec("ن", alternates = listOf("ن", "‌")),
        KeySpec("م", alternates = listOf("م")),
        KeySpec("چ", alternates = listOf("چ", "ج"))
    )

    val persianRow3: List<KeySpec> = listOf(
        KeySpec("ش", alternates = listOf("ش", "س")),
        KeySpec("ط", shiftedLabel = "ظ", hint = "ظ", alternates = listOf("ظ", "ط")),
        KeySpec("ز", shiftedLabel = "ژ", hint = "ژ", alternates = listOf("ژ", "ز")),
        KeySpec("ر", alternates = listOf("ر", "ژ")),
        KeySpec("د", shiftedLabel = "ذ", hint = "ذ", alternates = listOf("ذ", "د")),
        KeySpec("و", alternates = listOf("ؤ", "و")),
        KeySpec("ک", alternates = listOf("ک", "ك", "گ")),
        KeySpec("گ", shiftedLabel = "ء", hint = "ء", alternates = listOf("ء", "گ")),
        KeySpec("پ", alternates = listOf("پ", "ب"))
    )

    val englishRow1: List<KeySpec> = "qwertyuiop".map { KeySpec(it.toString()) }
    val englishRow2: List<KeySpec> = "asdfghjkl".map { KeySpec(it.toString()) }
    val englishRow3: List<KeySpec> = "zxcvbnm".map { KeySpec(it.toString()) }

    /** Fixed top number row displayed on ALL 3 symbol/emoji pages (1/3, 2/3, 3/3). */
    val fixedNumberRow: List<KeySpec> = listOf(
        KeySpec("1"), KeySpec("2"), KeySpec("3"), KeySpec("4"), KeySpec("5"),
        KeySpec("6"), KeySpec("7"), KeySpec("8"), KeySpec("9"), KeySpec("0")
    )

    /** Page 1/3: Punctuation & math symbols matching the video. */
    val symbolsPage1Row2: List<KeySpec> = listOf(
        KeySpec("!"), KeySpec("؟", alternates = listOf("?", "؟")), KeySpec("/"), KeySpec("#"),
        KeySpec("+"), KeySpec("-"), KeySpec("×"), KeySpec("÷"), KeySpec("="), KeySpec("٪")
    )

    val symbolsPage1Row3: List<KeySpec> = listOf(
        KeySpec("،"), KeySpec("؛"), KeySpec(":"), KeySpec("("), KeySpec(")"),
        KeySpec("\""), KeySpec("'"), KeySpec("@"), KeySpec("_")
    )

    /** Page 2/3: Smileys, hearts & popular reactions matching frame 00:04 of the video. */
    val symbolsPage2Row2: List<String> = listOf(
        "💯", "🙏", "🌹", "😍", "💖", "✨", "😊", "😂", "🤣", "😉"
    )
    val symbolsPage2Row3: List<String> = listOf(
        "😘", "🥰", "😭", "😎", "🔥", "🎉", "❤️", "🤩", "🤗"
    )

    /** Page 3/3: Hand gestures, flowers & nature matching frame 00:05 of the video. */
    val symbolsPage3Row2: List<String> = listOf(
        "👍", "👎", "👏", "✌️", "🤝", "💪", "👌", "🫶", "🙌", "👋"
    )
    val symbolsPage3Row3: List<String> = listOf(
        "🦋", "🌸", "🌺", "🌻", "🌷", "🌿", "🍀", "🌙", "⭐"
    )

    val emojiCategories: List<EmojiCategory> = listOf(
        EmojiCategory(
            titleFa = "صورتک‌ها",
            icon = "😊",
            emojis = listOf(
                "😀", "😁", "😂", "🤣", "😊", "😇", "😍", "😘", "😉", "😎",
                "🥰", "🤗", "🤔", "😌", "😢", "😭", "😤", "🤩", "🥳", "😴",
                "😋", "😜", "🥺", "😏"
            )
        ),
        EmojiCategory(
            titleFa = "قلب‌ها",
            icon = "❤️",
            emojis = listOf(
                "❤️", "🩷", "🧡", "💛", "💚", "💙", "💜", "🤍", "🖤", "🩵",
                "💖", "💗", "💓", "💞", "💕", "❣️", "✨", "🌟", "💫", "🔥",
                "🎉", "🎊", "🎁", "🎈"
            )
        ),
        EmojiCategory(
            titleFa = "اشاره‌ها",
            icon = "👍",
            emojis = listOf(
                "👍", "👎", "👏", "🙌", "🤝", "🙏", "✌️", "🤞", "👌", "🫶",
                "💪", "👋", "🤚", "✋", "🫡", "☝️", "👉", "👈", "✍️", "💐"
            )
        ),
        EmojiCategory(
            titleFa = "طبیعت",
            icon = "🌸",
            emojis = listOf(
                "🌸", "🌹", "🌺", "🌻", "🌼", "🌷", "🌿", "🍀", "🍃", "🌈",
                "☀️", "🌙", "⭐", "🌊", "❄️", "☁️", "🦋", "🕊️", "🐱", "☕"
            )
        )
    )

    val periodAlternates: List<String> = listOf("،", "؟", "!", "؛", ":", "…", ".")
}
