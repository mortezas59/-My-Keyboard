package com.example

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ime.PersianKeyboardService
import com.example.keyboard.KeyboardHeightPreset
import com.example.keyboard.KeyboardPreferencesRepository
import com.example.keyboard.OfflineCustomVoiceEngine
import com.example.keyboard.PersianTextPolisher
import com.example.keyboard.PersianVoiceEngine
import com.example.keyboard.VoiceEngineType
import com.example.ui.DictionarySubScreen
import com.example.ui.FontsSubScreen
import com.example.ui.ImeSystemStatus
import com.example.ui.KeyboardPlaygroundScreen
import com.example.ui.LanguagesSubScreen
import com.example.ui.LayoutSubScreen
import com.example.ui.SettingsHubScreen
import com.example.ui.SettingsPage
import com.example.ui.SplashScreen
import com.example.ui.ThemesSubScreen
import com.example.ui.TypingSettingsSubScreen
import com.example.ui.theme.AvaKeyboardTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val skipSplash = intent?.getBooleanExtra(EXTRA_OPEN_SETTINGS, false) == true ||
            intent?.getBooleanExtra(EXTRA_REQUEST_MIC, false) == true
        val requestMicOnStart = intent?.getBooleanExtra(EXTRA_REQUEST_MIC, false) == true

        setContent {
            val context = LocalContext.current
            val preferences = remember { KeyboardPreferencesRepository(context) }
            val settings by preferences.settings.collectAsState()

            var showSplash by remember { mutableStateOf(!skipSplash) }
            var currentPage by remember {
                mutableStateOf(
                    if (requestMicOnStart) SettingsPage.PLAYGROUND else SettingsPage.HOME
                )
            }

            var noteText by remember {
                mutableStateOf(context.getString(R.string.sample_note_text))
            }
            var composingVoiceText by remember { mutableStateOf("") }
            val undoStack = remember { mutableStateListOf<String>() }
            val redoStack = remember { mutableStateListOf<String>() }
            var bannerFeedback by remember { mutableStateOf<String?>(null) }
            var imeStatus by remember { mutableStateOf(readImeSystemStatus(context)) }

            val offlineVoiceEngine = remember { OfflineCustomVoiceEngine(context) }
            val androidVoiceEngine = remember {
                PersianVoiceEngine(
                    context = context,
                    onPartialTranscript = { partial ->
                        composingVoiceText = partial
                    },
                    onFinalTranscript = { spoken ->
                        composingVoiceText = ""
                        val polished = PersianTextPolisher.polish(
                            input = spoken,
                            applySmartZwnj = preferences.settings.value.autoZwnjEnabled
                        )
                        if (polished.isNotEmpty()) {
                            undoStack.add(noteText)
                            redoStack.clear()
                            val sep = if (noteText.isNotEmpty() && !noteText.last().isWhitespace()) " " else ""
                            noteText = noteText + sep + polished
                            bannerFeedback = "متن صوتی درج شد"
                        }
                    },
                    onCancelSession = {
                        composingVoiceText = ""
                    }
                )
            }

            val activeVoiceEngine = if (settings.voiceEngineType == VoiceEngineType.CUSTOM_OFFLINE) {
                offlineVoiceEngine
            } else {
                androidVoiceEngine
            }
            val voiceState by activeVoiceEngine.state.collectAsState()

            val micPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                imeStatus = readImeSystemStatus(context)
                if (granted) {
                    bannerFeedback = "دسترسی میکروفون فعال شد"
                    if (currentPage == SettingsPage.PLAYGROUND) {
                        activeVoiceEngine.startListening()
                    }
                } else {
                    bannerFeedback = "اجازه میکروفون داده نشد"
                }
            }

            LaunchedEffect(requestMicOnStart) {
                if (requestMicOnStart && !activeVoiceEngine.hasMicPermission()) {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }

            LaunchedEffect(bannerFeedback) {
                if (bannerFeedback != null) {
                    delay(2200L)
                    bannerFeedback = null
                }
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        preferences.reload()
                        imeStatus = readImeSystemStatus(context)
                    } else if (event == Lifecycle.Event.ON_STOP) {
                        androidVoiceEngine.cancel()
                        offlineVoiceEngine.cancel()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    androidVoiceEngine.release()
                    offlineVoiceEngine.release()
                    preferences.release()
                }
            }

            if (!showSplash && currentPage != SettingsPage.HOME) {
                BackHandler {
                    androidVoiceEngine.cancel()
                    offlineVoiceEngine.cancel()
                    currentPage = SettingsPage.HOME
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AvaKeyboardTheme(darkTheme = false) {
                    AnimatedContent(
                        targetState = showSplash,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "splash_to_home"
                    ) { isSplash ->
                        if (isSplash) {
                            SplashScreen(onFinished = { showSplash = false })
                        } else {
                            Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    AnimatedContent(
                                        targetState = currentPage,
                                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                                        label = "settings_page_switch"
                                    ) { page ->
                                        when (page) {
                                            SettingsPage.HOME -> SettingsHubScreen(
                                                imeStatus = imeStatus,
                                                onActivateClick = {
                                                    if (!imeStatus.isEnabled) {
                                                        context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                                                    } else {
                                                        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                                        imm?.showInputMethodPicker()
                                                    }
                                                },
                                                onNavigate = { currentPage = it }
                                            )

                                            SettingsPage.LANGUAGES -> LanguagesSubScreen(
                                                settings = settings,
                                                preferences = preferences,
                                                onBack = { currentPage = SettingsPage.HOME }
                                            )

                                            SettingsPage.THEMES -> ThemesSubScreen(
                                                settings = settings,
                                                preferences = preferences,
                                                onBack = { currentPage = SettingsPage.HOME }
                                            )

                                            SettingsPage.FONTS -> FontsSubScreen(
                                                settings = settings,
                                                preferences = preferences,
                                                onBack = { currentPage = SettingsPage.HOME }
                                            )

                                            SettingsPage.LAYOUT -> LayoutSubScreen(
                                                settings = settings,
                                                preferences = preferences,
                                                onOpenPlayground = { currentPage = SettingsPage.PLAYGROUND },
                                                onBack = { currentPage = SettingsPage.HOME }
                                            )

                                            SettingsPage.TYPING_SETTINGS -> TypingSettingsSubScreen(
                                                settings = settings,
                                                hasMicPermission = imeStatus.hasMicPermission,
                                                preferences = preferences,
                                                onRequestMicPermission = {
                                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                },
                                                onBack = { currentPage = SettingsPage.HOME }
                                            )

                                            SettingsPage.DICTIONARY -> DictionarySubScreen(
                                                settings = settings,
                                                preferences = preferences,
                                                onBack = { currentPage = SettingsPage.HOME }
                                            )

                                            SettingsPage.PLAYGROUND -> KeyboardPlaygroundScreen(
                                                noteText = noteText,
                                                composingVoiceText = composingVoiceText,
                                                settings = settings,
                                                voiceState = voiceState,
                                                canUndo = undoStack.isNotEmpty(),
                                                canRedo = redoStack.isNotEmpty(),
                                                bannerFeedback = bannerFeedback,
                                                onBack = {
                                                    androidVoiceEngine.cancel()
                                                    offlineVoiceEngine.cancel()
                                                    currentPage = SettingsPage.HOME
                                                },
                                                onCommitText = { text ->
                                                    activeVoiceEngine.clearStatus()
                                                    undoStack.add(noteText)
                                                    if (undoStack.size > 25) undoStack.removeAt(0)
                                                    redoStack.clear()
                                                    noteText += text
                                                },
                                                onBackspace = {
                                                    activeVoiceEngine.clearStatus()
                                                    if (noteText.isNotEmpty()) {
                                                        undoStack.add(noteText)
                                                        if (undoStack.size > 25) undoStack.removeAt(0)
                                                        redoStack.clear()
                                                        noteText = dropLastCodePoint(noteText)
                                                    }
                                                },
                                                onEnter = {
                                                    activeVoiceEngine.clearStatus()
                                                    undoStack.add(noteText)
                                                    redoStack.clear()
                                                    noteText += "\n"
                                                },
                                                onUndo = {
                                                    val prev = undoStack.removeLastOrNull()
                                                    if (prev != null) {
                                                        redoStack.add(noteText)
                                                        noteText = prev
                                                    }
                                                },
                                                onRedo = {
                                                    val next = redoStack.removeLastOrNull()
                                                    if (next != null) {
                                                        undoStack.add(noteText)
                                                        noteText = next
                                                    }
                                                },
                                                onCursorLeft = {},
                                                onCursorRight = {},
                                                onCursorUp = {},
                                                onCursorDown = {},
                                                onSelectAll = {
                                                    if (noteText.isNotBlank()) {
                                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                        cm?.setPrimaryClip(ClipData.newPlainText("My Keyboard", noteText))
                                                        preferences.addClipboardItem(noteText)
                                                        bannerFeedback = "کل متن انتخاب و کپی شد"
                                                    }
                                                },
                                                onCopy = {
                                                    if (noteText.isNotBlank()) {
                                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                        cm?.setPrimaryClip(ClipData.newPlainText("My Keyboard", noteText))
                                                        preferences.addClipboardItem(noteText)
                                                        bannerFeedback = "در کلیپ‌بورد ذخیره شد"
                                                    }
                                                },
                                                onPaste = {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    val pasted = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                                                    if (!pasted.isNullOrEmpty()) {
                                                        undoStack.add(noteText)
                                                        redoStack.clear()
                                                        noteText += pasted
                                                    }
                                                },
                                                onShare = {
                                                    if (noteText.isNotBlank()) {
                                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                            type = "text/plain"
                                                            putExtra(Intent.EXTRA_TEXT, noteText)
                                                        }
                                                        context.startActivity(Intent.createChooser(shareIntent, "اشتراک‌گذاری متن"))
                                                    }
                                                },
                                                onClear = {
                                                    if (noteText.isNotEmpty()) {
                                                        undoStack.add(noteText)
                                                        redoStack.clear()
                                                        noteText = ""
                                                    }
                                                },
                                                onToggleVoice = {
                                                    if (activeVoiceEngine.state.value.isListening) {
                                                        activeVoiceEngine.confirmNow()
                                                    } else if (!activeVoiceEngine.hasMicPermission()) {
                                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                    } else {
                                                        activeVoiceEngine.startListening()
                                                    }
                                                },
                                                onConfirmVoice = { activeVoiceEngine.confirmNow() },
                                                onToggleVoiceCollapse = {
                                                    activeVoiceEngine.setCollapsed(!activeVoiceEngine.state.value.isCollapsed)
                                                },
                                                onCancelVoice = { activeVoiceEngine.cancel() },
                                                onCycleTheme = {
                                                    val next = preferences.cycleTheme()
                                                    bannerFeedback = "تم ${next.titleFa} فعال شد"
                                                },
                                                onCycleSize = {
                                                    val all = KeyboardHeightPreset.entries
                                                    val next = all[(all.indexOf(settings.heightPreset) + 1) % all.size]
                                                    preferences.setHeightPreset(next)
                                                    bannerFeedback = "ارتفاع کلیدها: ${next.labelFa}"
                                                },
                                                onSetLayoutMode = {
                                                    preferences.setLayoutMode(it)
                                                    bannerFeedback = "چیدمان: ${it.titleFa}"
                                                },
                                                onDeleteClipboard = { preferences.removeClipboardItem(it) },
                                                onOpenSettings = {
                                                    androidVoiceEngine.cancel()
                                                    offlineVoiceEngine.cancel()
                                                    currentPage = SettingsPage.HOME
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_SETTINGS = "extra_open_settings"
        const val EXTRA_REQUEST_MIC = "extra_request_mic"
    }
}

private fun dropLastCodePoint(text: String): String {
    if (text.isEmpty()) return text
    val lastCodePoint = Character.codePointBefore(text, text.length)
    val charCount = Character.charCount(lastCodePoint)
    return text.substring(0, (text.length - charCount).coerceAtLeast(0))
}

private fun readImeSystemStatus(context: Context): ImeSystemStatus {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    val myComponent = ComponentName(context, PersianKeyboardService::class.java)
    val enabled = imm?.enabledInputMethodList?.any {
        it.component == myComponent || it.packageName == context.packageName
    } == true

    val defaultIme = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.DEFAULT_INPUT_METHOD
    )
    val selected = defaultIme == myComponent.flattenToShortString() ||
        defaultIme == myComponent.flattenToString()

    val hasMic = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    return ImeSystemStatus(
        isEnabled = enabled,
        isSelected = selected,
        hasMicPermission = hasMic
    )
}
