package com.example.keyboard

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VoiceUiState(
    val isListening: Boolean = false,
    val isCollapsed: Boolean = false,
    val isRestarting: Boolean = false,
    val rmsLevel: Float = 0f,
    val statusMessage: String? = null,
    val canRetry: Boolean = false,
    val isOnlineAvailable: Boolean = true,
    val activeLanguage: VoiceLanguage = VoiceLanguage.PERSIAN,
    val sessionSegments: Int = 0
)

/**
 * Modular voice recognition contract so both the upgraded online SpeechRecognizer engine
 * and a future custom offline Persian ASR model plug into the same keyboard UI.
 */
interface VoiceRecognitionEngine {
    val state: StateFlow<VoiceUiState>
    fun hasMicPermission(): Boolean
    fun isAvailable(): Boolean
    fun startListening()
    fun confirmNow()
    fun cancel()
    fun setCollapsed(collapsed: Boolean)
    fun clearStatus()
    fun release()
}

/**
 * Adapter slot for plugging in a custom offline speech-to-text model (e.g. Vosk/Whisper/ONNX).
 */
class OfflineCustomVoiceEngine(
    private val context: Context
) : VoiceRecognitionEngine {

    private val _state = MutableStateFlow(VoiceUiState())
    override val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    override fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    override fun isAvailable(): Boolean = false

    override fun startListening() {
        _state.value = VoiceUiState(
            isListening = false,
            isCollapsed = false,
            canRetry = false,
            statusMessage = "اسلات موتور آفلاین آماده است؛ برای تایپ زنده از موتور آنلاین استفاده کنید."
        )
    }

    override fun confirmNow() {
        _state.value = VoiceUiState()
    }

    override fun cancel() {
        _state.value = VoiceUiState()
    }

    override fun setCollapsed(collapsed: Boolean) {
        _state.value = _state.value.copy(isCollapsed = collapsed)
    }

    override fun clearStatus() {
        if (_state.value.statusMessage != null) {
            _state.value = _state.value.copy(statusMessage = null, canRetry = false)
        }
    }

    override fun release() = Unit
}

/**
 * Upgraded Online Persian/English Voice Engine built on Android SpeechRecognizer:
 * - Explicitly prefers the high-accuracy online cloud model (EXTRA_PREFER_OFFLINE = false).
 * - Continuous multi-segment dictation: automatically resumes listening after pauses so
 *   full paragraphs can be dictated cleanly without tapping the mic repeatedly.
 * - Personal dictionary biasing on Android 13+ (EXTRA_BIASING_STRINGS) for names & terms.
 * - Multi-hypothesis candidate ranking (requests 3 alternatives & picks best Persian match).
 * - Live spoken Persian punctuation/formatting commands (نقطه، ویرگول، خط جدید، علامت سوال…).
 * - Connectivity check & resilient main-thread restart scheduling with backoff & retry state.
 * - Keeps the glowing rainbow aurora bar completely empty — text streams straight to the field!
 */
class PersianVoiceEngine(
    private val context: Context,
    private val settingsProvider: () -> KeyboardSettings,
    private val onPartialTranscript: (String) -> Unit,
    private val onFinalTranscript: (String) -> Unit,
    private val onCancelSession: () -> Unit = {}
) : VoiceRecognitionEngine {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var latestPartial: String = ""
    private var sessionActive: Boolean = false
    private var sessionSegments: Int = 0
    private var consecutiveEmptyTimeouts: Int = 0
    private var consecutiveErrors: Int = 0
    private var pendingRestartRunnable: Runnable? = null

    private val _state = MutableStateFlow(VoiceUiState())
    override val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    override fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    override fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    private fun isNetworkConnected(): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return@runCatching true
            val network = cm.activeNetwork ?: return@runCatching false
            val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }.getOrDefault(true)
    }

    override fun startListening() {
        runOnMain {
            val currentSettings = settingsProvider()
            val language = currentSettings.voiceLanguage
            val online = isNetworkConnected()

            if (!hasMicPermission()) {
                _state.value = VoiceUiState(
                    isOnlineAvailable = online,
                    activeLanguage = language,
                    canRetry = true,
                    statusMessage = "برای تایپ صوتی، اجازه دسترسی به میکروفون را بدهید."
                )
                return@runOnMain
            }

            if (!isAvailable()) {
                _state.value = VoiceUiState(
                    isOnlineAvailable = online,
                    activeLanguage = language,
                    canRetry = true,
                    statusMessage = "سرویس تشخیص گفتار (Google Speech) روی دستگاه فعال نیست."
                )
                return@runOnMain
            }

            if (!online) {
                _state.value = VoiceUiState(
                    isOnlineAvailable = false,
                    activeLanguage = language,
                    canRetry = true,
                    statusMessage = "اینترنت متصل نیست؛ برای دقت بالا به اینترنت وصل شوید."
                )
                return@runOnMain
            }

            cancelPendingRestart()
            sessionActive = true
            sessionSegments = 0
            consecutiveEmptyTimeouts = 0
            consecutiveErrors = 0
            startSingleUtterance(keepCollapsed = false)
        }
    }

    private fun startSingleUtterance(keepCollapsed: Boolean) {
        if (!sessionActive) return

        val currentSettings = settingsProvider()
        val language = currentSettings.voiceLanguage

        stopAndDestroyRecognizer()
        latestPartial = ""

        val recognizer = runCatching {
            SpeechRecognizer.createSpeechRecognizer(context)
        }.getOrNull()

        if (recognizer == null) {
            sessionActive = false
            _state.value = VoiceUiState(
                isListening = false,
                isCollapsed = false,
                activeLanguage = language,
                canRetry = true,
                statusMessage = "امکان راه‌اندازی سرویس تشخیص گفتار وجود ندارد."
            )
            return
        }

        speechRecognizer = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (!sessionActive) return
                _state.value = _state.value.copy(
                    isListening = true,
                    isRestarting = false,
                    statusMessage = null,
                    canRetry = false,
                    activeLanguage = language,
                    isOnlineAvailable = true
                )
            }

            override fun onBeginningOfSpeech() {
                if (!sessionActive) return
                consecutiveEmptyTimeouts = 0
                consecutiveErrors = 0
                _state.value = _state.value.copy(isListening = true, isRestarting = false)
            }

            override fun onRmsChanged(rmsdB: Float) {
                if (!sessionActive) return
                val normalized = (rmsdB + 2f).coerceIn(0f, 10f)
                _state.value = _state.value.copy(rmsLevel = normalized)
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                _state.value = _state.value.copy(rmsLevel = 0f)
            }

            override fun onError(error: Int) {
                if (!sessionActive) {
                    stopAndDestroyRecognizer()
                    return
                }

                val continuous = settingsProvider().voiceContinuousEnabled
                val pendingText = latestPartial.trim()
                latestPartial = ""
                stopAndDestroyRecognizer()

                when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                        if (pendingText.isNotEmpty()) {
                            commitSegment(pendingText)
                            consecutiveEmptyTimeouts = 0
                        } else {
                            consecutiveEmptyTimeouts++
                        }
                        if (continuous && consecutiveEmptyTimeouts <= MAX_EMPTY_TIMEOUTS) {
                            scheduleRestart(delayMs = 140L)
                        } else {
                            finishSession(
                                statusMessage = if (sessionSegments == 0) "صدایی شنیده نشد." else null,
                                canRetry = sessionSegments == 0
                            )
                        }
                    }

                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
                    SpeechRecognizer.ERROR_CLIENT -> {
                        consecutiveErrors++
                        if (continuous && consecutiveErrors <= 2) {
                            scheduleRestart(delayMs = 360L)
                        } else {
                            if (pendingText.isNotEmpty()) commitSegment(pendingText)
                            finishSession(
                                statusMessage = "سرویس صوتی موقتاً شلوغ بود؛ دوباره امتحان کنید.",
                                canRetry = true
                            )
                        }
                    }

                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                        if (pendingText.isNotEmpty()) commitSegment(pendingText)
                        val onlineNow = isNetworkConnected()
                        finishSession(
                            statusMessage = if (!onlineNow) {
                                "اتصال اینترنت قطع شد."
                            } else {
                                "پاسخ شبکه دیر رسید؛ دوباره تلاش کنید."
                            },
                            canRetry = true,
                            online = onlineNow
                        )
                    }

                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        finishSession(
                            statusMessage = "دسترسی میکروفون داده نشده است.",
                            canRetry = true
                        )
                    }

                    SpeechRecognizer.ERROR_AUDIO -> {
                        finishSession(
                            statusMessage = "خطا در دریافت صدا از میکروفون.",
                            canRetry = true
                        )
                    }

                    else -> {
                        if (pendingText.isNotEmpty()) commitSegment(pendingText)
                        finishSession(
                            statusMessage = "تایپ صوتی متوقف شد.",
                            canRetry = true
                        )
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                if (!sessionActive) {
                    stopAndDestroyRecognizer()
                    return
                }

                val candidates = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    .orEmpty()
                val spoken = pickBestCandidate(
                    candidates = candidates,
                    language = language,
                    dictionary = settingsProvider().personalDictionary
                ).ifEmpty { latestPartial.trim() }

                latestPartial = ""
                stopAndDestroyRecognizer()

                if (spoken.isNotEmpty()) {
                    commitSegment(spoken)
                    consecutiveEmptyTimeouts = 0
                    consecutiveErrors = 0
                }

                if (sessionActive && settingsProvider().voiceContinuousEnabled) {
                    scheduleRestart(delayMs = 110L)
                } else {
                    finishSession(statusMessage = null, canRetry = false)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (!sessionActive) return
                val candidates = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    .orEmpty()
                val text = pickBestCandidate(
                    candidates = candidates,
                    language = language,
                    dictionary = settingsProvider().personalDictionary
                )
                if (text.isNotEmpty()) {
                    latestPartial = text
                    val livePreview = if (language == VoiceLanguage.PERSIAN) {
                        PersianTextPolisher.normalizeArabicChars(text)
                    } else {
                        text
                    }
                    onPartialTranscript(livePreview)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = buildRecognizerIntent(currentSettings)
        _state.value = _state.value.copy(
            isListening = true,
            isCollapsed = if (keepCollapsed) _state.value.isCollapsed else false,
            isRestarting = false,
            statusMessage = null,
            canRetry = false,
            activeLanguage = language,
            sessionSegments = sessionSegments,
            isOnlineAvailable = true
        )

        runCatching { recognizer.startListening(intent) }
            .onFailure {
                stopAndDestroyRecognizer()
                finishSession(
                    statusMessage = "شروع تایپ صوتی ناموفق بود؛ دوباره تلاش کنید.",
                    canRetry = true
                )
            }
    }

    private fun buildRecognizerIntent(settings: KeyboardSettings): Intent {
        val localeTag = settings.voiceLanguage.localeTag
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            // Explicitly prefer the higher-accuracy online speech recognition model
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
            // Generous natural speech pause windows so Persian speakers aren't cut off mid-thought
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 2500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)

            // Bias recognition toward user's personal dictionary words on Android 13+ (API 33+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val biasing = settings.personalDictionary
                    .map { it.trim() }
                    .filter { it.length in 2..40 }
                    .take(50)
                if (biasing.isNotEmpty()) {
                    putStringArrayListExtra(
                        RecognizerIntent.EXTRA_BIASING_STRINGS,
                        ArrayList(biasing)
                    )
                }
                putExtra(RecognizerIntent.EXTRA_ENABLE_BIASING_DEVICE_CONTEXT, true)
            }
        }
    }

    private fun pickBestCandidate(
        candidates: List<String>,
        language: VoiceLanguage,
        dictionary: List<String>
    ): String {
        val cleaned = candidates.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return ""
        if (cleaned.size == 1) return cleaned.first()

        val dictNormalized = dictionary.map {
            PersianTextPolisher.normalizeArabicChars(it.trim()).lowercase()
        }.filter { it.length >= 2 }

        return cleaned.maxByOrNull { raw ->
            val candidate = if (language == VoiceLanguage.PERSIAN) {
                PersianTextPolisher.normalizeArabicChars(raw)
            } else {
                raw
            }
            val lower = candidate.lowercase()
            var score = 0
            if (language == VoiceLanguage.PERSIAN && candidate.any { it in '\u0600'..'\u06FF' }) {
                score += 20
            }
            dictNormalized.forEach { term ->
                if (lower.contains(term)) score += 12
            }
            score
        } ?: cleaned.first()
    }

    private fun commitSegment(rawText: String) {
        val settings = settingsProvider()
        val processed = if (settings.voiceLanguage == VoiceLanguage.PERSIAN) {
            PersianTextPolisher.polish(
                input = rawText,
                applySmartZwnj = settings.autoZwnjEnabled,
                applyVoiceCommands = settings.voicePunctuationEnabled
            )
        } else {
            rawText.trim()
        }
        if (processed.isNotEmpty()) {
            sessionSegments++
            _state.value = _state.value.copy(sessionSegments = sessionSegments)
            onFinalTranscript(processed)
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        cancelPendingRestart()
        _state.value = _state.value.copy(isListening = true, isRestarting = true, rmsLevel = 0f)
        val runnable = Runnable {
            pendingRestartRunnable = null
            if (sessionActive) {
                if (isNetworkConnected()) {
                    startSingleUtterance(keepCollapsed = true)
                } else {
                    finishSession(
                        statusMessage = "اتصال اینترنت قطع شد.",
                        canRetry = true,
                        online = false
                    )
                }
            }
        }
        pendingRestartRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun finishSession(
        statusMessage: String?,
        canRetry: Boolean,
        online: Boolean = isNetworkConnected()
    ) {
        sessionActive = false
        cancelPendingRestart()
        stopAndDestroyRecognizer()
        _state.value = VoiceUiState(
            isListening = false,
            isCollapsed = false,
            isRestarting = false,
            rmsLevel = 0f,
            statusMessage = statusMessage,
            canRetry = canRetry,
            isOnlineAvailable = online,
            activeLanguage = settingsProvider().voiceLanguage,
            sessionSegments = sessionSegments
        )
    }

    override fun confirmNow() {
        runOnMain {
            val current = latestPartial.trim()
            latestPartial = ""
            val hadSession = sessionActive
            sessionActive = false
            cancelPendingRestart()
            stopAndDestroyRecognizer()
            _state.value = VoiceUiState(
                isListening = false,
                isCollapsed = false,
                activeLanguage = settingsProvider().voiceLanguage,
                isOnlineAvailable = isNetworkConnected(),
                sessionSegments = sessionSegments
            )
            if (current.isNotEmpty()) {
                commitSegment(current)
            } else if (hadSession && sessionSegments == 0) {
                onCancelSession()
            }
        }
    }

    override fun cancel() {
        runOnMain {
            val hadPartial = latestPartial.isNotEmpty()
            latestPartial = ""
            sessionActive = false
            cancelPendingRestart()
            stopAndDestroyRecognizer()
            _state.value = VoiceUiState(
                isListening = false,
                isCollapsed = false,
                activeLanguage = settingsProvider().voiceLanguage,
                isOnlineAvailable = isNetworkConnected()
            )
            if (hadPartial || sessionSegments == 0) {
                onCancelSession()
            }
            sessionSegments = 0
        }
    }

    override fun setCollapsed(collapsed: Boolean) {
        _state.value = _state.value.copy(isCollapsed = collapsed)
    }

    override fun clearStatus() {
        if (_state.value.statusMessage != null || _state.value.canRetry) {
            _state.value = _state.value.copy(statusMessage = null, canRetry = false)
        }
    }

    override fun release() {
        runOnMain {
            sessionActive = false
            cancelPendingRestart()
            stopAndDestroyRecognizer()
            latestPartial = ""
            _state.value = VoiceUiState()
        }
    }

    private fun cancelPendingRestart() {
        pendingRestartRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingRestartRunnable = null
    }

    private fun stopAndDestroyRecognizer() {
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    companion object {
        private const val MAX_EMPTY_TIMEOUTS = 3
    }
}
