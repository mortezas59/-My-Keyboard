package com.example.ime

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
 * Upgraded system-wide Android InputMethodService for 'My Keyboard':
 * - Continuous online Persian/English voice dictation streaming straight into the target field.
 * - Live manual ZWNJ replacement (e.g. "می روم " -> "می‌روم ").
 * - Verified Undo/Redo stack tracking both insertions & deletions safely.
 * - Live prefix suggestion bar backed by personal dictionary & Persian vocabulary.
 * - Reliable clipboard sync on keyboard open & drawer toggle (Android 10+ safe).
 * - Dynamic IME action icon (Search / Send / Done / Next / Go / Return).
 */
class PersianKeyboardService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private sealed class EditAction {
        data class Inserted(val text: String) : EditAction()
        data class Deleted(val text: String) : EditAction()
    }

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

    private val undoStack = mutableListOf<EditAction>()
    private val redoStack = mutableListOf<EditAction>()
    private val canUndoState = mutableStateOf(false)
    private val canRedoState = mutableStateOf(false)
    private val suggestionsState = mutableStateOf<List<String>>(emptyList())
    private val imeActionState = mutableIntStateOf(EditorInfo.IME_ACTION_NONE)

    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        syncSystemClipboard()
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
            settingsProvider = { preferences.settings.value },
            onPartialTranscript = { partial ->
                val ic = currentInputConnection ?: return@PersianVoiceEngine
                val before = ic.getTextBeforeCursor(1, 0)?.toString().orEmpty()
                val sep = if (before.isNotEmpty() && !before.last().isWhitespace()) " " else ""
                ic.setComposingText(sep + partial, 1)
            },
            onFinalTranscript = { polished ->
                val ic = currentInputConnection ?: return@PersianVoiceEngine
                // Replace the active composing region cleanly so continuous segments never duplicate
                val before = ic.getTextBeforeCursor(1, 0)?.toString().orEmpty()
                val needsLeadingSpace = before.isNotEmpty() &&
                    !before.last().isWhitespace() &&
                    polished.firstOrNull() !in setOf('.', '،', '؟', '!', ':', '؛', '»', ')', '\n')
                val finalText = (if (needsLeadingSpace) " " else "") + polished
                ic.commitText(finalText, 1)
                pushUndo(EditAction.Inserted(finalText))
                refreshSuggestions()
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
                        suggestions = suggestionsState.value,
                        canUndo = canUndoState.value,
                        canRedo = canRedoState.value,
                        imeAction = imeActionState.intValue,
                        applyNavigationBarInsets = true,
                        onCommitText = { text ->
                            engine.clearStatus()
                            if (text.isNotEmpty()) {
                                commitSmart(text)
                            }
                        },
                        onReplaceCurrentWord = { word ->
                            engine.clearStatus()
                            replaceCurrentWord(word)
                        },
                        onDoubleSpacePeriod = {
                            engine.clearStatus()
                            handleDoubleSpacePeriod()
                        },
                        onBackspace = {
                            engine.clearStatus()
                            handleBackspace()
                        },
                        onDeleteWord = {
                            engine.clearStatus()
                            handleDeleteWord()
                        },
                        onEnter = {
                            engine.clearStatus()
                            handleEnter()
                        },
                        onUndo = { handleUndo() },
                        onRedo = { handleRedo() },
                        onCursorLeft = {
                            sendKey(KeyEvent.KEYCODE_DPAD_LEFT)
                            refreshSuggestions()
                        },
                        onCursorRight = {
                            sendKey(KeyEvent.KEYCODE_DPAD_RIGHT)
                            refreshSuggestions()
                        },
                        onCursorUp = {
                            sendKey(KeyEvent.KEYCODE_DPAD_UP)
                            refreshSuggestions()
                        },
                        onCursorDown = {
                            sendKey(KeyEvent.KEYCODE_DPAD_DOWN)
                            refreshSuggestions()
                        },
                        onSelectAll = {
                            currentInputConnection?.performContextMenuAction(android.R.id.selectAll)
                        },
                        onCopy = {
                            currentInputConnection?.performContextMenuAction(android.R.id.copy)
                            syncSystemClipboard()
                        },
                        onPaste = {
                            syncSystemClipboard()
                            val clip = clipboardManager?.primaryClip?.getItemAt(0)?.coerceToText(this@PersianKeyboardService)?.toString()
                            if (!clip.isNullOrEmpty()) {
                                commitWithUndo(clip)
                            } else {
                                currentInputConnection?.performContextMenuAction(android.R.id.paste)
                            }
                        },
                        onGetTranslateSourceText = {
                            val ic = currentInputConnection
                            val selected = ic?.getSelectedText(0)?.toString()?.trim().orEmpty()
                            if (selected.isNotEmpty()) {
                                selected
                            } else {
                                syncSystemClipboard()
                                clipboardManager?.primaryClip?.getItemAt(0)?.coerceToText(this@PersianKeyboardService)?.toString()?.trim()
                                    .orEmpty()
                                    .ifEmpty {
                                        ic?.getTextBeforeCursor(120, 0)?.toString()?.trim().orEmpty()
                                    }
                            }
                        },
                        onToggleVoice = { startOrConfirmVoice() },
                        onRetryVoice = {
                            val active = activeVoiceEngine()
                            if (!active.hasMicPermission()) {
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
                        onDragFloating = { dx, dy ->
                            val cur = preferences.settings.value
                            preferences.setFloatingOffset(cur.floatingOffsetX + dx, cur.floatingOffsetY + dy)
                        },
                        onResetFloating = { preferences.resetFloatingOffset() },
                        onRefreshClipboard = { syncSystemClipboard() },
                        onTogglePinClipboard = { preferences.togglePinClipboardItem(it) },
                        onDeleteClipboard = { preferences.removeClipboardItem(it) },
                        onClearUnpinnedClipboard = { preferences.clearUnpinnedClipboard() },
                        onOpenSettings = { openCompanionApp(openSettings = true, requestMic = false) }
                    )
                }
            }
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        preferences.reload()
        syncSystemClipboard()
        imeActionState.intValue = if (info != null && (info.inputType and EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE) == 0) {
            info.imeOptions and EditorInfo.IME_MASK_ACTION
        } else {
            EditorInfo.IME_ACTION_NONE
        }
        if (!restarting) {
            undoStack.clear()
            redoStack.clear()
            syncUndoRedoFlags()
        }
        refreshSuggestions()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        refreshSuggestions()
    }

    override fun onWindowShown() {
        super.onWindowShown()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        syncSystemClipboard()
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

    private fun startOrConfirmVoice() {
        val active = activeVoiceEngine()
        if (active.state.value.isListening) {
            active.confirmNow()
        } else if (!active.hasMicPermission()) {
            openCompanionApp(openSettings = false, requestMic = true)
        } else {
            active.startListening()
        }
    }

    private fun syncSystemClipboard() {
        runCatching {
            val text = clipboardManager?.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
            if (!text.isNullOrBlank()) {
                preferences.addClipboardItem(text)
            }
        }
    }

    private fun commitSmart(text: String) {
        val ic = currentInputConnection ?: return
        if (text == " " && preferences.settings.value.autoZwnjEnabled) {
            val before = ic.getTextBeforeCursor(32, 0)?.toString().orEmpty()
            val replacement = PersianTextPolisher.checkLiveZwnjOnSpace(before)
            if (replacement != null) {
                ic.deleteSurroundingText(replacement.deleteCount, 0)
                ic.commitText(replacement.replacement, 1)
                pushUndo(EditAction.Inserted(" "))
                refreshSuggestions()
                return
            }
        }
        commitWithUndo(text)
    }

    private fun commitWithUndo(text: String) {
        val ic = currentInputConnection ?: return
        ic.commitText(text, 1)
        pushUndo(EditAction.Inserted(text))
        refreshSuggestions()
    }

    private fun handleDoubleSpacePeriod() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
        if (before.endsWith(" ") && before.length >= 2 && before[before.length - 2] != ' ' && before[before.length - 2] != '.') {
            ic.deleteSurroundingText(1, 0)
            ic.commitText(". ", 1)
            pushUndo(EditAction.Inserted("."))
        } else {
            commitWithUndo(" ")
        }
        refreshSuggestions()
    }

    private fun replaceCurrentWord(suggestion: String) {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(40, 0)?.toString().orEmpty()
        val current = PersianTextPolisher.extractCurrentWord(before)
        if (current.isNotEmpty()) {
            ic.deleteSurroundingText(current.length, 0)
        }
        val text = "$suggestion "
        ic.commitText(text, 1)
        pushUndo(EditAction.Inserted(text))
        refreshSuggestions()
    }

    private fun handleBackspace() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)?.toString()
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
            pushUndo(EditAction.Deleted(selected))
        } else {
            val before = ic.getTextBeforeCursor(1, 0)?.toString().orEmpty()
            ic.deleteSurroundingText(1, 0)
            if (before.isNotEmpty()) pushUndo(EditAction.Deleted(before))
        }
        refreshSuggestions()
    }

    private fun handleDeleteWord() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(40, 0)?.toString().orEmpty()
        if (before.isEmpty()) return
        val trimmedEnd = before.trimEnd()
        val deleteCount = if (trimmedEnd.isEmpty()) {
            before.length
        } else {
            val lastBreak = trimmedEnd.indexOfLast { it.isWhitespace() || it in "،؛:.!؟()«»" }
            if (lastBreak >= 0) before.length - (lastBreak + 1) else before.length
        }.coerceAtLeast(1)
        val removed = before.takeLast(deleteCount)
        ic.deleteSurroundingText(deleteCount, 0)
        pushUndo(EditAction.Deleted(removed))
        refreshSuggestions()
    }

    private fun handleEnter() {
        val ic = currentInputConnection ?: return
        val actionId = imeActionState.intValue
        if (actionId != EditorInfo.IME_ACTION_NONE && actionId != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(actionId)
        } else {
            sendKey(KeyEvent.KEYCODE_ENTER)
        }
        refreshSuggestions()
    }

    private fun pushUndo(action: EditAction) {
        redoStack.clear()
        val last = undoStack.lastOrNull()
        when {
            action is EditAction.Inserted && last is EditAction.Inserted &&
                action.text.length == 1 && !action.text[0].isWhitespace() && last.text.length < 24 -> {
                undoStack[undoStack.lastIndex] = EditAction.Inserted(last.text + action.text)
            }
            action is EditAction.Deleted && last is EditAction.Deleted &&
                action.text.length == 1 && last.text.length < 24 -> {
                undoStack[undoStack.lastIndex] = EditAction.Deleted(action.text + last.text)
            }
            else -> undoStack.add(action)
        }
        if (undoStack.size > 30) undoStack.removeAt(0)
        syncUndoRedoFlags()
    }

    private fun handleUndo() {
        val ic = currentInputConnection ?: return
        val action = undoStack.removeLastOrNull() ?: return
        when (action) {
            is EditAction.Inserted -> {
                val before = ic.getTextBeforeCursor(action.text.length, 0)?.toString().orEmpty()
                if (before == action.text) {
                    ic.deleteSurroundingText(action.text.length, 0)
                    redoStack.add(action)
                } else {
                    // Field diverged (user tapped elsewhere); clear stale undo history safely
                    undoStack.clear()
                }
            }
            is EditAction.Deleted -> {
                ic.commitText(action.text, 1)
                redoStack.add(action)
            }
        }
        syncUndoRedoFlags()
        refreshSuggestions()
    }

    private fun handleRedo() {
        val ic = currentInputConnection ?: return
        val action = redoStack.removeLastOrNull() ?: return
        when (action) {
            is EditAction.Inserted -> {
                ic.commitText(action.text, 1)
                undoStack.add(action)
            }
            is EditAction.Deleted -> {
                val before = ic.getTextBeforeCursor(action.text.length, 0)?.toString().orEmpty()
                if (before == action.text) {
                    ic.deleteSurroundingText(action.text.length, 0)
                    undoStack.add(action)
                }
            }
        }
        syncUndoRedoFlags()
        refreshSuggestions()
    }

    private fun refreshSuggestions() {
        val settings = preferences.settings.value
        if (!settings.suggestionsEnabled) {
            suggestionsState.value = emptyList()
            return
        }
        val before = currentInputConnection?.getTextBeforeCursor(32, 0)?.toString().orEmpty()
        val word = PersianTextPolisher.extractCurrentWord(before)
        suggestionsState.value = PersianTextPolisher.getSuggestions(
            currentWord = word,
            personalDictionary = settings.personalDictionary,
            maxResults = 6
        )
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
