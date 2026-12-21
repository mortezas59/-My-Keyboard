package com.example.keyboard

/**
 * Pure Kotlin Persian orthography & voice-dictation post-processor.
 * Normalizes Arabic variants, applies smart ZWNJ (نیم‌فاصله) rules,
 * and cleans spacing around Persian punctuation.
 */
object PersianTextPolisher {

    const val ZWNJ = '\u200C'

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
        Regex("""خوش\s+حال""") to "خوشحال"
    )
    private val spaceBeforePunctRegex = Regex("""\s+([،؛:.!؟])""")
    private val multiSpaceRegex = Regex("""[ \t]{2,}""")

    fun normalizeArabicChars(input: String): String =
        input
            .replace('\u064A', 'ی') // Arabic Yeh -> Persian Yeh
            .replace('\u0649', 'ی') // Alef Maksura -> Persian Yeh
            .replace('\u0643', 'ک') // Arabic Kaf -> Persian Kaf
            .replace('\u06C0', 'ۀ')

    fun polish(input: String, applySmartZwnj: Boolean = true): String {
        if (input.isBlank()) return input
        var text = normalizeArabicChars(input)
        if (applySmartZwnj) {
            text = prefixRegex.replace(text) { "${it.groupValues[1]}$ZWNJ" }
            text = pluralSuffixRegex.replace(text) { "${it.groupValues[1]}$ZWNJ${it.groupValues[2]}" }
            text = comparativeRegex.replace(text) { "${it.groupValues[1]}$ZWNJ${it.groupValues[2]}" }
            for ((pattern, replacement) in compoundWordsRegex) {
                text = pattern.replace(text, replacement)
            }
        }
        text = spaceBeforePunctRegex.replace(text) { it.groupValues[1] }
        text = multiSpaceRegex.replace(text, " ")
        return text.trim()
    }
}
