package com.example.keyboard

/**
 * Pure Kotlin Persian orthography, smart ZWNJ (نیم‌فاصله), spoken punctuation commands,
 * and lightweight prefix suggestion engine backed by the user's personal dictionary.
 */
object PersianTextPolisher {

    const val ZWNJ = '\u200C'

    data class LiveReplacement(
        val deleteCount: Int,
        val replacement: String
    )

    private val prefixRegex = Regex("""\b(ن?می)\s+(?=[آ-ی])""")
    private val pluralSuffixRegex = Regex("""([آ-ی])\s+(های(?:ی|مان|تان|شان|م|ت|ش)?|ها)(?=\s|$|[.!؟،؛:])""")
    private val comparativeRegex = Regex("""([آ-ی])\s+(تر(?:ین)?)(?=\s|$|[.!؟،؛:])""")
    private val compoundWordsRegex = listOf(
        Regex("""همان\s+گونه""") to "همان${ZWNJ}گونه",
        Regex("""این\s+گونه""") to "این${ZWNJ}گونه",
        Regex("""آن\s+گونه""") to "آن${ZWNJ}گونه",
        Regex("""چنان\s+که""") to "چنان${ZWNJ}که",
        Regex("""آن\s+که""") to "آن${ZWNJ}که",
        Regex("""این\s+که""") to "این${ZWNJ}که",
        Regex("""بی\s+شک""") to "بی${ZWNJ}شک",
        Regex("""بی\s+نظیر""") to "بی${ZWNJ}نظیر",
        Regex("""به\s+صورت""") to "به${ZWNJ}صورت",
        Regex("""به\s+طور""") to "به${ZWNJ}طور",
        Regex("""در\s+واقع""") to "درواقع",
        Regex("""سپاس\s+گزار""") to "سپاس${ZWNJ}گزار",
        Regex("""خوش\s+حال""") to "خوشحال",
        Regex("""نیم\s+فاصله""") to "نیم${ZWNJ}فاصله",
        Regex("""کی\s+برد""") to "کیبورد",
        Regex("""یک\s+دستی""") to "یک${ZWNJ}دستی",
        Regex("""فوق\s+العاده""") to "فوق${ZWNJ}العاده",
        Regex("""ان\s+شاء\s+الله""") to "ان‌شاءالله",
        Regex("""متأسفانه|متاسفانه""") to "متأسفانه"
    )
    private val spaceBeforePunctRegex = Regex("""\s+([،؛:.!؟»)])""")
    private val spaceAfterOpenPunctRegex = Regex("""([«(])\s+""")
    private val multiSpaceRegex = Regex("""[ \t]{2,}""")

    // Spoken Persian voice dictation commands -> punctuation & formatting
    private val voiceCommands: List<Pair<Regex, String>> = listOf(
        Regex("""\s*(خط\s+جدید|سر\s+خط|پاراگراف\s+جدید)\s*""") to "\n",
        Regex("""\s*(نقطه\s+ویرگول)\s*""") to "؛ ",
        Regex("""\s*(علامت\s+سوال|علامت\s+سؤال|سوال\s+بگذار)\s*""") to "؟ ",
        Regex("""\s*(علامت\s+تعجب)\s*""") to "! ",
        Regex("""\s*(دو\s*نقطه)\s*""") to ": ",
        Regex("""\s*(گیومه\s+باز)\s*""") to " «",
        Regex("""\s*(گیومه\s+بسته)\s*""") to "» ",
        Regex("""\s*(پرانتز\s+باز)\s*""") to " (",
        Regex("""\s*(پرانتز\s+بسته)\s*""") to ") ",
        Regex("""\s*(ویرگول|کاما)\s*""") to "، ",
        Regex("""\s*(نقطه)\s*""") to ". ",
        Regex("""\s*(نیم\s*فاصله)\s*""") to ZWNJ.toString(),
        Regex("""\s*(خط\s+تیره)\s*""") to " — "
    )

    // Curated high-frequency Persian words for instant offline suggestions
    private val commonPersianWords: List<String> = listOf(
        "سلام", "سپاسگزارم", "ممنونم", "متشکرم", "خوشحالم", "عالی", "بسیار", "لطفاً",
        "می‌خواهم", "می‌توانم", "می‌کنم", "می‌شود", "می‌روم", "می‌آیم", "می‌گویم",
        "نمی‌دانم", "نمی‌توانم", "نمی‌شود", "نمی‌خواهم", "همان‌گونه", "این‌گونه", "آن‌گونه",
        "بهترین‌ها", "ارزشمندم", "دوستان", "خانواده", "امروز", "فردا", "دیروز", "الان",
        "اینجا", "آنجا", "چطور", "چرا", "کجا", "کیست", "هستم", "هستی", "هستیم", "هستند",
        "داشتم", "داریم", "باید", "شاید", "حتماً", "البته", "دقیقاً", "واقعاً", "معمولاً",
        "خوبم", "خوبی", "خداحافظ", "موفق", "باشید", "درخواست", "پیام", "شماره", "آدرس",
        "ساعت", "دقیقه", "تهران", "ایران", "فارسی", "انگلیسی", "کیبورد", "تنظیمات",
        "برنامه", "گوشی", "اینترنت", "عکس", "ویدئو", "فایل", "گزارش", "پروژه",
        "بله", "خیر", "خواهش", "موضوع", "درباره", "همچنین", "بنابراین", "چنانچه",
        "بی‌شک", "بی‌نظیر", "به‌صورت", "به‌طور", "درواقع", "انجام", "ارسال", "تأیید",
        "مبارک", "تبریک", "ببخشید", "معذرت", "وقتتون", "بخیر", "صباح", "شب", "ظهر",
        "سلامت", "تندرست", "پیشنهاد", "ادامه", "شروع", "پایان", "آماده", "انشاءالله",
        "کیفیت", "سرعت", "دقت", "تایپ", "صوتی", "جدید", "قبلی", "ذخیره", "حذف", "کپی"
    )

    // Common manual ZWNJ compounds matched right when the user taps Space after typing the pair
    private val manualZwnjPrefixes = setOf("می", "نمی", "بی")
    private val manualZwnjSuffixes = setOf("ها", "های", "هایی", "هایم", "هایت", "هایش", "هایمان", "هایتان", "هایشان", "تر", "ترین")
    private val manualZwnjPairs = mapOf(
        "همان" to setOf("گونه"),
        "این" to setOf("گونه", "که"),
        "آن" to setOf("گونه", "که"),
        "چنان" to setOf("که"),
        "به" to setOf("صورت", "طور", "عنوان"),
        "سپاس" to setOf("گزار", "گزارم"),
        "فوق" to setOf("العاده"),
        "نیم" to setOf("فاصله"),
        "یک" to setOf("دستی")
    )

    fun normalizeArabicChars(input: String): String =
        input
            .replace('\u064A', 'ی')
            .replace('\u0649', 'ی')
            .replace('\u0643', 'ک')
            .replace('\u06C0', 'ۀ')

    fun applyVoicePunctuationCommands(input: String): String {
        var text = input
        for ((pattern, replacement) in voiceCommands) {
            text = pattern.replace(text, replacement)
        }
        return text
    }

    fun polish(
        input: String,
        applySmartZwnj: Boolean = true,
        applyVoiceCommands: Boolean = false
    ): String {
        if (input.isBlank()) return input
        var text = normalizeArabicChars(input)
        if (applyVoiceCommands) {
            text = applyVoicePunctuationCommands(text)
        }
        if (applySmartZwnj) {
            text = prefixRegex.replace(text) { "${it.groupValues[1]}$ZWNJ" }
            text = pluralSuffixRegex.replace(text) { "${it.groupValues[1]}$ZWNJ${it.groupValues[2]}" }
            text = comparativeRegex.replace(text) { "${it.groupValues[1]}$ZWNJ${it.groupValues[2]}" }
            for ((pattern, replacement) in compoundWordsRegex) {
                text = pattern.replace(text, replacement)
            }
        }
        text = spaceBeforePunctRegex.replace(text) { it.groupValues[1] }
        text = spaceAfterOpenPunctRegex.replace(text) { it.groupValues[1] }
        text = multiSpaceRegex.replace(text, " ")
        text = text.replace(Regex(""" *\n *"""), "\n")
        return text.trim()
    }

    /**
     * Checks whether tapping Space after [textBeforeCursor] should replace the last two
     * words separated by a space with a ZWNJ-joined Persian form (e.g., "می روم" -> "می‌روم ").
     */
    fun checkLiveZwnjOnSpace(textBeforeCursor: String): LiveReplacement? {
        if (textBeforeCursor.length < 4) return null
        val normalized = normalizeArabicChars(textBeforeCursor)
        val match = Regex("""([آ-ی]+)[ ]([آ-ی]+)$""").find(normalized) ?: return null
        val first = match.groupValues[1]
        val second = match.groupValues[2]
        val shouldJoin =
            (first in manualZwnjPrefixes && second.length >= 2) ||
                (second in manualZwnjSuffixes && first.length >= 2) ||
                (manualZwnjPairs[first]?.contains(second) == true)

        if (!shouldJoin) return null
        val spanLen = match.value.length
        return LiveReplacement(
            deleteCount = spanLen,
            replacement = "$first$ZWNJ$second "
        )
    }

    /**
     * Extracts the active word right before the cursor (supporting Persian letters + ZWNJ + English).
     */
    fun extractCurrentWord(textBeforeCursor: String): String {
        if (textBeforeCursor.isEmpty()) return ""
        val sb = StringBuilder()
        for (i in textBeforeCursor.length - 1 downTo 0) {
            val ch = textBeforeCursor[i]
            if (ch.isLetterOrDigit() || ch == ZWNJ || ch in '\u0621'..'\u06D5') {
                sb.append(ch)
            } else {
                break
            }
        }
        return sb.reverse().toString()
    }

    /**
     * Returns smart prefix suggestions prioritized from personal dictionary first,
     * then curated Persian vocabulary.
     */
    fun getSuggestions(
        currentWord: String,
        personalDictionary: List<String>,
        maxResults: Int = 5
    ): List<String> {
        val query = normalizeArabicChars(currentWord.trim())
        if (query.isEmpty()) {
            return (personalDictionary + listOf("سلام", "سپاسگزارم", "می‌خواهم"))
                .distinct()
                .take(maxResults)
        }

        val normQuery = query.replace(ZWNJ.toString(), "")
        val scored = linkedMapOf<String, Int>()

        personalDictionary.forEach { raw ->
            val word = raw.trim()
            if (word.isEmpty() || word == query) return@forEach
            val normWord = normalizeArabicChars(word).replace(ZWNJ.toString(), "")
            when {
                word.startsWith(query) -> scored[word] = 100 - word.length.coerceAtMost(30)
                normWord.startsWith(normQuery) -> scored[word] = 90 - word.length.coerceAtMost(30)
                normWord.contains(normQuery) -> scored[word] = 55 - word.length.coerceAtMost(30)
            }
        }

        commonPersianWords.forEach { word ->
            if (word == query || scored.containsKey(word)) return@forEach
            val normWord = normalizeArabicChars(word).replace(ZWNJ.toString(), "")
            when {
                word.startsWith(query) -> scored[word] = 75 - word.length.coerceAtMost(30)
                normWord.startsWith(normQuery) -> scored[word] = 65 - word.length.coerceAtMost(30)
            }
        }

        return scored.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(maxResults)
    }
}
