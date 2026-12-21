package com.example.keyboard

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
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
    val rmsLevel: Float = 0f,
    val statusMessage: String? = null
)

/**
 * Modular voice recognition contract so the user's custom offline Persian ASR engine
 * can be plugged straight in alongside Android's built-in SpeechRecognizer.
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
 * Replace [startOfflineEngine] / [stopOfflineEngine] with the local model bindings.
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
            statusMessage = "اسلات موتور آفلاین آماده اتصال است؛ مدل محلی هنوز اضافه نشده است."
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
            _state.value = _state.value.copy(statusMessage = null)
        }
    }

    override fun release() = Unit
}

/**
 * Live-streaming Android SpeechRecognizer (fa-IR).
 * IMPORTANT: Never renders text inside the glowing voice bar — all partial & final
 * transcripts stream directly into the target app/editor field via callbacks!
 */
class PersianVoiceEngine(
    private val context: Context,
    private val onPartialTranscript: (String) -> Unit,
    private val onFinalTranscript: (String) -> Unit,
    private val onCancelSession: () -> Unit = {}
) : VoiceRecognitionEngine {

    private var speechRecognizer: SpeechRecognizer? = null
    private var latestPartial: String = ""

    private val _state = MutableStateFlow(VoiceUiState())
    override val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    override fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    override fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    override fun startListening() {
        if (!hasMicPermission()) {
            _state.value = VoiceUiState(
                statusMessage = "برای تایپ صوتی، اجازه دسترسی به میکروفون را بدهید."
            )
            return
        }
        if (!isAvailable()) {
            _state.value = VoiceUiState(
                statusMessage = "سرویس تشخیص گفتار فارسی روی این دستگاه در دسترس نیست."
            )
            return
        }

        stopAndDestroyRecognizer()
        latestPartial = ""

        val recognizer = runCatching {
            SpeechRecognizer.createSpeechRecognizer(context)
        }.getOrNull()

        if (recognizer == null) {
            _state.value = VoiceUiState(statusMessage = "امکان راه‌اندازی میکروفون وجود ندارد.")
            return
        }

        speechRecognizer = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.value = _state.value.copy(isListening = true, statusMessage = null)
            }

            override fun onBeginningOfSpeech() {
                _state.value = _state.value.copy(isListening = true)
            }

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = (rmsdB + 2f).coerceIn(0f, 10f)
                _state.value = _state.value.copy(rmsLevel = normalized)
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                _state.value = _state.value.copy(rmsLevel = 0f)
            }

            override fun onError(error: Int) {
                val message = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "صدایی شنیده نشد."
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "اتصال اینترنت را بررسی کنید."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "دسترسی میکروفون داده نشده است."
                    SpeechRecognizer.ERROR_AUDIO -> "خطا در دریافت صدا."
                    else -> "تایپ صوتی متوقف شد."
                }
                val fallback = latestPartial.trim()
                if (fallback.isNotEmpty() && error == SpeechRecognizer.ERROR_NO_MATCH) {
                    onFinalTranscript(fallback)
                    _state.value = VoiceUiState(isListening = false, isCollapsed = false)
                } else {
                    onCancelSession()
                    _state.value = VoiceUiState(
                        isListening = false,
                        isCollapsed = false,
                        statusMessage = message
                    )
                }
                latestPartial = ""
                stopAndDestroyRecognizer()
            }

            override fun onResults(results: Bundle?) {
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                    .ifEmpty { latestPartial.trim() }

                latestPartial = ""
                stopAndDestroyRecognizer()
                _state.value = VoiceUiState(isListening = false, isCollapsed = false)

                if (spoken.isNotEmpty()) {
                    onFinalTranscript(spoken)
                } else {
                    onCancelSession()
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (text.isNotEmpty()) {
                    latestPartial = text
                    onPartialTranscript(text)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "fa-IR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        _state.value = VoiceUiState(isListening = true, isCollapsed = false)
        runCatching { recognizer.startListening(intent) }
            .onFailure {
                stopAndDestroyRecognizer()
                _state.value = VoiceUiState(
                    isListening = false,
                    isCollapsed = false,
                    statusMessage = "شروع تایپ صوتی ناموفق بود."
                )
            }
    }

    override fun confirmNow() {
        val current = latestPartial.trim()
        latestPartial = ""
        stopAndDestroyRecognizer()
        _state.value = VoiceUiState(isListening = false, isCollapsed = false)
        if (current.isNotEmpty()) {
            onFinalTranscript(current)
        } else {
            onCancelSession()
        }
    }

    override fun cancel() {
        latestPartial = ""
        stopAndDestroyRecognizer()
        _state.value = VoiceUiState(isListening = false, isCollapsed = false)
        onCancelSession()
    }

    override fun setCollapsed(collapsed: Boolean) {
        _state.value = _state.value.copy(isCollapsed = collapsed)
    }

    override fun clearStatus() {
        if (_state.value.statusMessage != null) {
            _state.value = _state.value.copy(statusMessage = null)
        }
    }

    override fun release() {
        stopAndDestroyRecognizer()
        latestPartial = ""
        _state.value = VoiceUiState()
    }

    private fun stopAndDestroyRecognizer() {
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }
}
