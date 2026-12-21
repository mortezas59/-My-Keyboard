package com.example.ime

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.keyboard.KeyboardHeightPreset
import com.example.keyboard.KeyboardPreferencesRepository
import com.example.keyboard.OfflineCustomVoiceEngine
import com.example.keyboard.PersianKeyboardView
import com.example.keyboard.PersianTextPolisher
import com.example.keyboard.PersianVoiceEngine
import com.example.keyboard.VoiceEngineType
import com.example.keyboard.VoiceRecognitionEngine
import com.example.ui.theme.AvaKeyboardTheme

/**
 * Real system-wide Android InputMethodService for 'My Keyboard'.
 * Streams live Persian voice transcripts straight into the target app field via setComposingText,
 * keeping the glowing aurora rainbow bar completely empty as instructed.
 */
class PersianKeyboardService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private lateinit var preferences: KeyboardPreferencesRepository
    private lateinit var androidVoiceEngine: PersianVoiceEngine
    private lateinit var offlineVoiceEngine: OfflineCustomVoiceEngine
    private var clipboardManager: ClipboardManager? = null

    private val undoStack = mutableListOf<String>()
    private val redoStack = mutableListOf<String>()
    private val canUndoState = mutableStateOf(false)
    private val canRedoState = mutableStateOf(false)

    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        val text = clipboardManager?.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
        if (!text.isNullOrBlank()) {
            preferences.addClipboardItem(text)
        }
    }

    private fun activeVoiceEngine(): VoiceRecognitionEngine =
        if (preferences.settings.value.voiceEngineType == VoiceEngineType.CUSTOM_OFFLINE) {
            offlineVoiceEngine
        } else {
            androidVoiceEngine
        }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performAttach()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)

        preferences = KeyboardPreferencesRepository(this)
        offlineVoiceEngine = OfflineCustomVoiceEngine(this)
        androidVoiceEngine = PersianVoiceEngine(
            context = this,
            onPartialTranscript = { partial ->
                val ic = currentInputConnection ?: return@PersianVoiceEngine
                val before = ic.getTextBeforeCursor(1, 0)?.toString().orEmpty()
                val sep = if (before.isNotEmpty() && !before.last().isWhitespace()) " " else ""
                ic.setComposingText(sep + partial, 1)
            },
            onFinalTranscript = { spoken ->
                val ic = currentInputConnection ?: return@PersianVoiceEngine
                val polished = PersianTextPolisher.polish(
                    input = spoken,
                    applySmartZwnj = preferences.settings.value.autoZwnjEnabled
                )
                ic.finishComposingText()
                if (polished.isNotEmpty()) {
                    val before = ic.getTextBeforeCursor(1, 0)?.toString().orEmpty()
                    val sep = if (before.isNotEmpty() && !before.last().isWhitespace()) " " else ""
                    val finalText = sep + polished
                    ic.commitText(finalText, 1)
                    undoStack.add(finalText)
                    redoStack.clear()
                    syncUndoRedoFlags()
                }
            },
            onCancelSession = {
                currentInputConnection?.commitText("", 1)
                currentInputConnection?.finishComposingText()
            }
        )

        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboardManager?.addPrimaryClipChangedListener(clipboardListener)
    }

    override fun onCreateInputView(): View {
        val decorView = window?.window?.decorView
        if (decorView != null) {
            decorView.setViewTreeLifecycleOwner(this)
            decorView.setViewTreeViewModelStoreOwner(this)
            decorView.setViewTreeSavedStateRegistryOwner(this)
        }

        return ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@PersianKeyboardService)
            setViewTreeViewModelStoreOwner(this@PersianKeyboardService)
            setViewTreeSavedStateRegistryOwner(this@PersianKeyboardService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

            setContent {
                val settings by preferences.settings.collectAsState()
                val engine = if (settings.voiceEngineType == VoiceEngineType.CUSTOM_OFFLINE) {
                    offlineVoiceEngine
                } else {
                    androidVoiceEngine
                }
                val voiceState by engine.state.collectAsState()

                AvaKeyboardTheme(darkTheme = settings.activePalette().isDark) {
                    PersianKeyboardView(
                        settings = settings,
                        voiceState = voiceState,
                        canUndo = canUndoState.value,
                        canRedo = canRedoState.value,
                        applyNavigationBarInsets = true,
                        onCommitText = { text ->
                            engine.clearStatus()
                            commitWithUndo(text)
                        },
                        onBackspace = {
                            engine.clearStatus()
                            handleBackspace()
                        },
                        onEnter = {
                            engine.clearStatus()
                            handleEnter()
                        },
                        onUndo = { handleUndo() },
                        onRedo = { handleRedo() },
                        onCursorLeft = { sendKey(KeyEvent.KEYCODE_DPAD_LEFT) },
                        onCursorRight = { sendKey(KeyEvent.KEYCODE_DPAD_RIGHT) },
                        onCursorUp = { sendKey(KeyEvent.KEYCODE_DPAD_UP) },
                        onCursorDown = { sendKey(KeyEvent.KEYCODE_DPAD_DOWN) },
                        onSelectAll = {
                            currentInputConnection?.performContextMenuAction(android.R.id.selectAll)
                        },
                        onCopy = {
                            currentInputConnection?.performContextMenuAction(android.R.id.copy)
                        },
                        onPaste = {
                            val clip = clipboardManager?.primaryClip?.getItemAt(0)?.coerceToText(this@PersianKeyboardService)?.toString()
                            if (!clip.isNullOrEmpty()) {
                                commitWithUndo(clip)
                            } else {
                                currentInputConnection?.performContextMenuAction(android.R.id.paste)
                            }
                        },
                        onToggleVoice = {
                            val active = activeVoiceEngine()
                            if (active.state.value.isListening) {
                                active.confirmNow()
                            } else if (!active.hasMicPermission()) {
                                openCompanionApp(openSettings = false, requestMic = true)
                            } else {
                                active.startListening()
                            }
                        },
                        onConfirmVoice = { activeVoiceEngine().confirmNow() },
                        onToggleVoiceCollapse = {
                            val active = activeVoiceEngine()
                            active.setCollapsed(!active.state.value.isCollapsed)
                        },
                        onCancelVoice = { activeVoiceEngine().cancel() },
                        onCycleTheme = { preferences.cycleTheme() },
                        onCycleSize = {
                            val all = KeyboardHeightPreset.entries
                            val next = all[(all.indexOf(settings.heightPreset) + 1) % all.size]
                            preferences.setHeightPreset(next)
                        },
                        onSetLayoutMode = { preferences.setLayoutMode(it) },
                        onDeleteClipboard = { preferences.removeClipboardItem(it) },
                        onOpenSettings = { openCompanionApp(openSettings = true, requestMic = false) }
                    )
                }
            }
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        preferences.reload()
        if (!restarting) {
            undoStack.clear()
            redoStack.clear()
            syncUndoRedoFlags()
        }
    }

    override fun onWindowShown() {
        super.onWindowShown()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onWindowHidden() {
        androidVoiceEngine.cancel()
        offlineVoiceEngine.cancel()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        super.onWindowHidden()
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onDestroy() {
        clipboardManager?.removePrimaryClipChangedListener(clipboardListener)
        androidVoiceEngine.release()
        offlineVoiceEngine.release()
        preferences.release()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }

    private fun commitWithUndo(text: String) {
        val ic = currentInputConnection ?: return
        ic.commitText(text, 1)
        redoStack.clear()
        if (text.length > 1 || text == " " || text == "\u200C") {
            undoStack.add(text)
        } else {
            val last = undoStack.lastOrNull()
            if (last != null && !last.contains(' ') && last.length < 24) {
                undoStack[undoStack.lastIndex] = last + text
            } else {
                undoStack.add(text)
            }
        }
        if (undoStack.size > 20) undoStack.removeAt(0)
        syncUndoRedoFlags()
    }

    private fun handleBackspace() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            ic.deleteSurroundingText(1, 0)
        }
    }

    private fun handleEnter() {
        val ic = currentInputConnection ?: return
        val editorInfo = currentInputEditorInfo
        val actionId = editorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        if (actionId != EditorInfo.IME_ACTION_NONE &&
            actionId != EditorInfo.IME_ACTION_UNSPECIFIED &&
            (editorInfo.inputType and EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE) == 0
        ) {
            ic.performEditorAction(actionId)
        } else {
            sendKey(KeyEvent.KEYCODE_ENTER)
        }
    }

    private fun handleUndo() {
        val ic = currentInputConnection ?: return
        val last = undoStack.removeLastOrNull() ?: return
        ic.deleteSurroundingText(last.length, 0)
        redoStack.add(last)
        syncUndoRedoFlags()
    }

    private fun handleRedo() {
        val ic = currentInputConnection ?: return
        val text = redoStack.removeLastOrNull() ?: return
        ic.commitText(text, 1)
        undoStack.add(text)
        syncUndoRedoFlags()
    }

    private fun sendKey(keyCode: Int) {
        val ic = currentInputConnection ?: return
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    private fun syncUndoRedoFlags() {
        canUndoState.value = undoStack.isNotEmpty()
        canRedoState.value = redoStack.isNotEmpty()
    }

    private fun openCompanionApp(openSettings: Boolean, requestMic: Boolean) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_SETTINGS, openSettings)
            putExtra(MainActivity.EXTRA_REQUEST_MIC, requestMic)
        }
        startActivity(intent)
    }
}
