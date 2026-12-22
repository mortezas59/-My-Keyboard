package com.example.keyboard

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class TranslationResult(
    val sourceText: String,
    val translatedText: String,
    val isFromCloud: Boolean,
    val errorMessage: String? = null
)

/**
 * Bidirectional Persian ↔ English inline translator.
 * - Uses instant built-in phrase glossary when offline or matching everyday phrases.
 * - Falls back to MyMemory public HTTPS endpoint on Dispatchers.IO for arbitrary phrases.
 */
object PersianTranslator {

    val quickPairs: List<Pair<String, String>> = listOf(
        "سلام" to "Hello",
        "سپاسگزارم" to "Thank you",
        "وقت بخیر" to "Good day",
        "چطور هستید؟" to "How are you?",
        "بله، متشکرم" to "Yes, thank you",
        "خوش آمدید" to "Welcome",
        "صبح بخیر" to "Good morning",
        "شب بخیر" to "Good night",
        "موفق باشید" to "Good luck",
        "خداحافظ" to "Goodbye",
        "لطفاً صبر کنید" to "Please wait",
        "در اسرع وقت" to "As soon as possible",
        "مشکلی نیست" to "No problem",
        "موافقم" to "I agree",
        "ببخشید" to "Excuse me",
        "تولدت مبارک" to "Happy birthday",
        "عالی است" to "That is great",
        "به زودی می‌بینمت" to "See you soon"
    )

    private val offlineDictionaryFaToEn: Map<String, String> = mapOf(
        "سلام" to "Hello",
        "درود" to "Greetings",
        "ممنون" to "Thanks",
        "سپاس" to "Thanks",
        "سپاسگزارم" to "Thank you",
        "متشکرم" to "Thank you",
        "بله" to "Yes",
        "خیر" to "No",
        "نه" to "No",
        "لطفاً" to "Please",
        "لطفا" to "Please",
        "ببخشید" to "Sorry",
        "خداحافظ" to "Goodbye",
        "عالی" to "Great",
        "خوب" to "Good",
        "بد" to "Bad",
        "دوست" to "Friend",
        "خانواده" to "Family",
        "امروز" to "Today",
        "فردا" to "Tomorrow",
        "دیروز" to "Yesterday",
        "ساعت" to "Time",
        "پیام" to "Message",
        "ارسال" to "Send",
        "ذخیره" to "Save",
        "شروع" to "Start",
        "پایان" to "End",
        "کمک" to "Help",
        "سوال" to "Question",
        "جواب" to "Answer",
        "پاسخ" to "Reply",
        "تایید" to "Confirm",
        "تأیید" to "Confirm",
        "موافقم" to "I agree"
    ) + quickPairs.toMap()

    private val offlineDictionaryEnToFa: Map<String, String> =
        offlineDictionaryFaToEn.entries.associate { (fa, en) -> en.lowercase() to fa }

    suspend fun translate(
        rawText: String,
        faToEn: Boolean
    ): TranslationResult {
        val text = rawText.trim()
        if (text.isEmpty()) {
            return TranslationResult(
                sourceText = "",
                translatedText = "",
                isFromCloud = false,
                errorMessage = "متنی برای ترجمه وجود ندارد."
            )
        }

        val normalizedKey = if (faToEn) {
            PersianTextPolisher.normalizeArabicChars(text)
        } else {
            text.lowercase()
        }

        val offlineHit = if (faToEn) {
            offlineDictionaryFaToEn[normalizedKey]
        } else {
            offlineDictionaryEnToFa[normalizedKey]
        }

        if (offlineHit != null) {
            return TranslationResult(
                sourceText = text,
                translatedText = offlineHit,
                isFromCloud = false
            )
        }

        return withContext(Dispatchers.IO) {
            runCatching {
                val encoded = URLEncoder.encode(text, "UTF-8")
                val pair = if (faToEn) "fa|en" else "en|fa"
                val url = URL("https://api.mymemory.translated.net/get?q=$encoded&langpair=$pair")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "MyKeyboardAndroid/1.0")
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        return@withContext TranslationResult(
                            sourceText = text,
                            translatedText = "",
                            isFromCloud = false,
                            errorMessage = "سرویس ترجمه آنلاین موقتاً در دسترس نیست."
                        )
                    }
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    val translated = json
                        .optJSONObject("responseData")
                        ?.optString("translatedText")
                        ?.trim()
                        .orEmpty()
                    if (translated.isEmpty()) {
                        TranslationResult(
                            sourceText = text,
                            translatedText = "",
                            isFromCloud = false,
                            errorMessage = "ترجمه‌ای برای این عبارت پیدا نشد."
                        )
                    } else {
                        val cleaned = if (!faToEn) {
                            PersianTextPolisher.polish(translated, applySmartZwnj = true)
                        } else {
                            translated
                        }
                        TranslationResult(
                            sourceText = text,
                            translatedText = cleaned,
                            isFromCloud = true
                        )
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrElse {
                TranslationResult(
                    sourceText = text,
                    translatedText = "",
                    isFromCloud = false,
                    errorMessage = "اتصال اینترنت را بررسی کنید."
                )
            }
        }
    }
}
