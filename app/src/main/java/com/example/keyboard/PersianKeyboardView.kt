package com.example.keyboard

import android.view.inputmethod.EditorInfo
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Modular, theme-faithful My Keyboard layout preserving the exact seamless screenshot design:
 * - Zero gap between toolbar and key grid.
 * - Exact 9-9-9 Persian layout with top-left secondary hints.
 * - Exact 5-key bottom row by default (optional . and ، keys available in settings).
 * - Live suggestions strip wired to personal dictionary & high-frequency Persian words.
 * - Draggable Floating keyboard + One-handed quick side-swap gutter button.
 * - Seamless GlowingVoiceBar (completely empty center; live text streams into target editor).
 */
@Composable
fun PersianKeyboardView(
    settings: KeyboardSettings,
    voiceState: VoiceUiState,
    suggestions: List<String>,
    canUndo: Boolean,
    canRedo: Boolean,
    imeAction: Int = EditorInfo.IME_ACTION_NONE,
    applyNavigationBarInsets: Boolean,
    onCommitText: (String) -> Unit,
    onReplaceCurrentWord: (String) -> Unit,
    onDoubleSpacePeriod: () -> Unit,
    onBackspace: () -> Unit,
    onDeleteWord: () -> Unit,
    onEnter: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onCursorLeft: () -> Unit,
    onCursorRight: () -> Unit,
    onCursorUp: () -> Unit,
    onCursorDown: () -> Unit,
    onSelectAll: () -> Unit,
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    onGetTranslateSourceText: () -> String,
    onToggleVoice: () -> Unit,
    onRetryVoice: () -> Unit,
    onConfirmVoice: () -> Unit,
    onToggleVoiceCollapse: () -> Unit,
    onCancelVoice: () -> Unit,
    onCycleTheme: () -> Unit,
    onCycleSize: () -> Unit,
    onSetLayoutMode: (KeyboardLayoutMode) -> Unit,
    onDragFloating: (dx: Float, dy: Float) -> Unit,
    onResetFloating: () -> Unit,
    onRefreshClipboard: () -> Unit,
    onTogglePinClipboard: (String) -> Unit,
    onDeleteClipboard: (String) -> Unit,
    onClearUnpinnedClipboard: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = settings.activePalette()
    val context = LocalContext.current
    val view = LocalView.current

    var mode by remember(settings.defaultLanguage) {
        mutableStateOf(
            if (settings.defaultLanguage == KeyboardLanguage.ENGLISH && settings.englishEnabled) {
                KeyboardMode.ENGLISH
            } else {
                KeyboardMode.PERSIAN
            }
        )
    }
    var panel by remember { mutableStateOf(KeyboardPanel.KEYS) }
    var persianShift by remember { mutableStateOf(false) }
    var englishShiftState by remember { mutableStateOf(EnglishShiftState.OFF) }

    val triggerFeedback = {
        KeyboardFeedback.trigger(
            view = view,
            context = context,
            hapticEnabled = settings.hapticEnabled,
            soundEnabled = settings.soundEnabled
        )
    }
    val triggerTick = {
        KeyboardFeedback.tick(
            view = view,
            context = context,
            hapticEnabled = settings.hapticEnabled
        )
    }

    val keyHeight = settings.heightPreset.keyHeightDp
    val panelHeight = (keyHeight * 4) + 22
    val fontSize = settings.fontPreset.fontSizeSp + 2f
    val fontWeight = if (settings.fontPreset.isBold) FontWeight.Bold else FontWeight.Medium

    val isFloating = settings.layoutMode == KeyboardLayoutMode.FLOATING
    val isSplit = settings.layoutMode == KeyboardLayoutMode.SPLIT
    val isOneHandedRight = settings.layoutMode == KeyboardLayoutMode.ONE_HANDED_RIGHT
    val isOneHandedLeft = settings.layoutMode == KeyboardLayoutMode.ONE_HANDED_LEFT
    val isOneHanded = isOneHandedRight || isOneHandedLeft

    val layoutAlignment = when {
        isOneHandedRight -> Alignment.BottomEnd
        isOneHandedLeft -> Alignment.BottomStart
        else -> Alignment.BottomCenter
    }

    val keyboardBody: @Composable (Modifier) -> Unit = { bodyMod ->
        Column(
            modifier = bodyMod
                .then(
                    if (isFloating) {
                        Modifier
                            .offset {
                                IntOffset(
                                    x = settings.floatingOffsetX.roundToInt(),
                                    y = settings.floatingOffsetY.roundToInt()
                                )
                            }
                            .shadow(12.dp, RoundedCornerShape(22.dp))
                            .clip(RoundedCornerShape(22.dp))
                    } else {
                        Modifier
                    }
                )
                .background(
                    Brush.verticalGradient(listOf(palette.backgroundStart, palette.backgroundEnd))
                )
        ) {
            if (isFloating && !voiceState.isListening) {
                FloatingDragHandleBar(
                    palette = palette,
                    onDragDelta = onDragFloating,
                    onResetPosition = {
                        triggerFeedback()
                        onResetFloating()
                    }
                )
            }

            if (voiceState.isListening) {
                GlowingVoiceBar(
                    palette = palette,
                    rmsLevel = voiceState.rmsLevel,
                    collapsed = voiceState.isCollapsed,
                    onConfirm = { triggerFeedback(); onConfirmVoice() },
                    onToggleCollapse = { triggerFeedback(); onToggleVoiceCollapse() },
                    onCancel = { triggerFeedback(); onCancelVoice() }
                )
            } else {
                ScrollableKeyboardToolbar(
                    palette = palette,
                    activePanel = panel,
                    layoutMode = settings.layoutMode,
                    canUndo = canUndo,
                    canRedo = canRedo,
                    onOpenSettings = { triggerFeedback(); onOpenSettings() },
                    onToggleVoice = { triggerFeedback(); onToggleVoice() },
                    onToggleCursor = {
                        triggerFeedback()
                        panel = if (panel == KeyboardPanel.CURSOR_PAD) KeyboardPanel.KEYS else KeyboardPanel.CURSOR_PAD
                    },
                    onToggleClipboard = {
                        triggerFeedback()
                        onRefreshClipboard()
                        panel = if (panel == KeyboardPanel.CLIPBOARD) KeyboardPanel.KEYS else KeyboardPanel.CLIPBOARD
                    },
                    onToggleTranslate = {
                        triggerFeedback()
                        onRefreshClipboard()
                        panel = if (panel == KeyboardPanel.TRANSLATE) KeyboardPanel.KEYS else KeyboardPanel.TRANSLATE
                    },
                    onToggleMore = {
                        triggerFeedback()
                        panel = if (panel == KeyboardPanel.MORE_TOOLS) KeyboardPanel.KEYS else KeyboardPanel.MORE_TOOLS
                    },
                    onUndo = { triggerFeedback(); onUndo() },
                    onRedo = { triggerFeedback(); onRedo() },
                    onHalfSpace = {
                        triggerFeedback()
                        onCommitText(PersianTextPolisher.ZWNJ.toString())
                    },
                    onToggleEmoji = {
                        triggerFeedback()
                        panel = if (panel == KeyboardPanel.EMOJI) KeyboardPanel.KEYS else KeyboardPanel.EMOJI
                    },
                    onCycleTheme = { triggerFeedback(); onCycleTheme() },
                    onCycleSize = { triggerFeedback(); onCycleSize() },
                    onToggleOneHanded = {
                        triggerFeedback()
                        val next = when (settings.layoutMode) {
                            KeyboardLayoutMode.ONE_HANDED_RIGHT -> KeyboardLayoutMode.ONE_HANDED_LEFT
                            KeyboardLayoutMode.ONE_HANDED_LEFT -> KeyboardLayoutMode.NORMAL
                            else -> KeyboardLayoutMode.ONE_HANDED_RIGHT
                        }
                        onSetLayoutMode(next)
                    },
                    onToggleFloating = {
                        triggerFeedback()
                        onSetLayoutMode(if (isFloating) KeyboardLayoutMode.NORMAL else KeyboardLayoutMode.FLOATING)
                    },
                    onToggleSplit = {
                        triggerFeedback()
                        onSetLayoutMode(if (isSplit) KeyboardLayoutMode.NORMAL else KeyboardLayoutMode.SPLIT)
                    }
                )

                VoiceStatusRetryStrip(
                    palette = palette,
                    message = voiceState.statusMessage,
                    canRetry = voiceState.canRetry,
                    onRetry = { triggerFeedback(); onRetryVoice() },
                    onDismiss = { onCommitText("") }
                )

                if (settings.suggestionsEnabled && panel == KeyboardPanel.KEYS && voiceState.statusMessage.isNullOrBlank()) {
                    WordSuggestionStrip(
                        palette = palette,
                        suggestions = suggestions,
                        onPickSuggestion = { word ->
                            triggerFeedback()
                            onReplaceCurrentWord(word)
                        }
                    )
                }
            }

            AnimatedVisibility(visible = !(voiceState.isListening && voiceState.isCollapsed)) {
                AnimatedContent(
                    targetState = panel,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "kb_panel_transition"
                ) { activePanel ->
                    when (activePanel) {
                        KeyboardPanel.MORE_TOOLS -> MoreToolsPanel(
                            palette = palette,
                            heightDp = panelHeight,
                            layoutMode = settings.layoutMode,
                            canUndo = canUndo,
                            canRedo = canRedo,
                            onTranslate = {
                                triggerFeedback()
                                onRefreshClipboard()
                                panel = KeyboardPanel.TRANSLATE
                            },
                            onToggleOneHanded = {
                                triggerFeedback()
                                val next = when (settings.layoutMode) {
                                    KeyboardLayoutMode.ONE_HANDED_RIGHT -> KeyboardLayoutMode.ONE_HANDED_LEFT
                                    KeyboardLayoutMode.ONE_HANDED_LEFT -> KeyboardLayoutMode.NORMAL
                                    else -> KeyboardLayoutMode.ONE_HANDED_RIGHT
                                }
                                onSetLayoutMode(next)
                                panel = KeyboardPanel.KEYS
                            },
                            onToggleFloating = {
                                triggerFeedback()
                                onSetLayoutMode(if (isFloating) KeyboardLayoutMode.NORMAL else KeyboardLayoutMode.FLOATING)
                                panel = KeyboardPanel.KEYS
                            },
                            onToggleSplit = {
                                triggerFeedback()
                                onSetLayoutMode(if (isSplit) KeyboardLayoutMode.NORMAL else KeyboardLayoutMode.SPLIT)
                                panel = KeyboardPanel.KEYS
                            },
                            onOpenEmojis = { triggerFeedback(); panel = KeyboardPanel.EMOJI },
                            onCycleSize = { triggerFeedback(); onCycleSize() },
                            onCycleTheme = { triggerFeedback(); onCycleTheme() },
                            onHalfSpace = {
                                triggerFeedback()
                                onCommitText(PersianTextPolisher.ZWNJ.toString())
                                panel = KeyboardPanel.KEYS
                            },
                            onUndo = { triggerFeedback(); onUndo() },
                            onRedo = { triggerFeedback(); onRedo() }
                        )

                        KeyboardPanel.CURSOR_PAD -> CursorControlPanel(
                            palette = palette,
                            heightDp = panelHeight,
                            onMoveLeft = { triggerFeedback(); onCursorLeft() },
                            onMoveRight = { triggerFeedback(); onCursorRight() },
                            onMoveUp = { triggerFeedback(); onCursorUp() },
                            onMoveDown = { triggerFeedback(); onCursorDown() },
                            onSelectAll = { triggerFeedback(); onSelectAll() },
                            onCopy = { triggerFeedback(); onCopy() },
                            onPaste = { triggerFeedback(); onPaste() }
                        )

                        KeyboardPanel.CLIPBOARD -> ClipboardDrawerPanel(
                            palette = palette,
                            heightDp = panelHeight,
                            items = settings.orderedClipboard(),
                            pinnedItems = settings.pinnedClipboardItems,
                            onPaste = { text ->
                                triggerFeedback()
                                onCommitText(text)
                                panel = KeyboardPanel.KEYS
                            },
                            onTogglePin = { text ->
                                triggerFeedback()
                                onTogglePinClipboard(text)
                            },
                            onDelete = onDeleteClipboard,
                            onClearUnpinned = {
                                triggerFeedback()
                                onClearUnpinnedClipboard()
                            },
                            onClose = { triggerFeedback(); panel = KeyboardPanel.KEYS }
                        )

                        KeyboardPanel.TRANSLATE -> TranslateInlinePanel(
                            palette = palette,
                            heightDp = panelHeight,
                            onGetTranslateSourceText = onGetTranslateSourceText,
                            onInsertPhrase = { text ->
                                triggerFeedback()
                                onCommitText(text)
                                panel = KeyboardPanel.KEYS
                            }
                        )

                        KeyboardPanel.EMOJI -> EmojiDrawerPanel(
                            palette = palette,
                            heightDp = panelHeight,
                            onEmojiClick = { e -> triggerFeedback(); onCommitText(e) },
                            onBackspace = { triggerFeedback(); onBackspace() },
                            onClose = { triggerFeedback(); panel = KeyboardPanel.KEYS }
                        )

                        KeyboardPanel.KEYS -> {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 4.dp, end = 4.dp, top = 3.dp, bottom = 5.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    when (mode) {
                                        KeyboardMode.PERSIAN -> {
                                            listOf(
                                                KeyboardLayouts.persianRow1,
                                                KeyboardLayouts.persianRow2,
                                                KeyboardLayouts.persianRow3
                                            ).forEach { rowKeys ->
                                                SplitAwareKeyRow(
                                                    keys = rowKeys,
                                                    palette = palette,
                                                    keyHeightDp = keyHeight,
                                                    fontSizeSp = fontSize,
                                                    fontWeight = fontWeight,
                                                    shifted = persianShift,
                                                    isSplit = isSplit,
                                                    showPreview = settings.keyPreviewEnabled,
                                                    previewOverride = null,
                                                    onCommit = {
                                                        triggerFeedback()
                                                        onCommitText(it)
                                                        if (persianShift) persianShift = false
                                                    }
                                                )
                                            }
                                        }

                                        KeyboardMode.ENGLISH -> {
                                            val isUpper = englishShiftState != EnglishShiftState.OFF
                                            val commitEn: (String) -> Unit = { ch ->
                                                triggerFeedback()
                                                onCommitText(ch)
                                                if (englishShiftState == EnglishShiftState.SINGLE) {
                                                    englishShiftState = EnglishShiftState.OFF
                                                }
                                            }
                                            SplitAwareKeyRow(
                                                keys = KeyboardLayouts.englishRow1.map { KeySpec(if (isUpper) it.label.uppercase() else it.label) },
                                                palette = palette,
                                                keyHeightDp = keyHeight,
                                                fontSizeSp = fontSize - 1f,
                                                fontWeight = fontWeight,
                                                shifted = false,
                                                isSplit = isSplit,
                                                showPreview = settings.keyPreviewEnabled,
                                                previewOverride = null,
                                                onCommit = commitEn
                                            )
                                            SplitAwareKeyRow(
                                                keys = KeyboardLayouts.englishRow2.map { KeySpec(if (isUpper) it.label.uppercase() else it.label) },
                                                palette = palette,
                                                keyHeightDp = keyHeight,
                                                fontSizeSp = fontSize - 1f,
                                                fontWeight = fontWeight,
                                                shifted = false,
                                                isSplit = isSplit,
                                                horizontalPadDp = 12,
                                                showPreview = settings.keyPreviewEnabled,
                                                previewOverride = null,
                                                onCommit = commitEn
                                            )
                                            SplitAwareKeyRow(
                                                keys = KeyboardLayouts.englishRow3.map { KeySpec(if (isUpper) it.label.uppercase() else it.label) },
                                                palette = palette,
                                                keyHeightDp = keyHeight,
                                                fontSizeSp = fontSize - 1f,
                                                fontWeight = fontWeight,
                                                shifted = false,
                                                isSplit = isSplit,
                                                horizontalPadDp = 24,
                                                showPreview = settings.keyPreviewEnabled,
                                                previewOverride = null,
                                                onCommit = commitEn
                                            )
                                        }

                                        KeyboardMode.SYMBOLS_1,
                                        KeyboardMode.SYMBOLS_2,
                                        KeyboardMode.SYMBOLS_3 -> {
                                            val commitPersianDigits = settings.persianDigitsInFaMode
                                            val showFaLabels = commitPersianDigits && settings.showPersianDigitsOnKeys
                                            SplitAwareKeyRow(
                                                keys = KeyboardLayouts.fixedNumberRow,
                                                palette = palette,
                                                keyHeightDp = keyHeight,
                                                fontSizeSp = fontSize - 1f,
                                                fontWeight = FontWeight.SemiBold,
                                                shifted = false,
                                                isSplit = isSplit,
                                                showPreview = settings.keyPreviewEnabled,
                                                labelOverride = { raw ->
                                                    if (showFaLabels) KeyboardLayouts.toPersianDigit(raw) else raw
                                                },
                                                previewOverride = { raw ->
                                                    if (commitPersianDigits) KeyboardLayouts.toPersianDigit(raw) else raw
                                                },
                                                onCommit = { raw ->
                                                    triggerFeedback()
                                                    onCommitText(
                                                        if (commitPersianDigits) KeyboardLayouts.toPersianDigit(raw) else raw
                                                    )
                                                }
                                            )

                                            when (mode) {
                                                KeyboardMode.SYMBOLS_1 -> {
                                                    SplitAwareKeyRow(
                                                        keys = KeyboardLayouts.symbolsPage1Row2,
                                                        palette = palette,
                                                        keyHeightDp = keyHeight,
                                                        fontSizeSp = fontSize - 1f,
                                                        fontWeight = fontWeight,
                                                        shifted = false,
                                                        isSplit = isSplit,
                                                        showPreview = settings.keyPreviewEnabled,
                                                        previewOverride = null,
                                                        onCommit = { triggerFeedback(); onCommitText(it) }
                                                    )
                                                    SplitAwareKeyRow(
                                                        keys = KeyboardLayouts.symbolsPage1Row3,
                                                        palette = palette,
                                                        keyHeightDp = keyHeight,
                                                        fontSizeSp = fontSize - 1f,
                                                        fontWeight = fontWeight,
                                                        shifted = false,
                                                        isSplit = isSplit,
                                                        showPreview = settings.keyPreviewEnabled,
                                                        previewOverride = null,
                                                        onCommit = { triggerFeedback(); onCommitText(it) }
                                                    )
                                                }

                                                KeyboardMode.SYMBOLS_2 -> {
                                                    EmojiStripRow(
                                                        emojis = KeyboardLayouts.symbolsPage2Row2,
                                                        palette = palette,
                                                        heightDp = keyHeight,
                                                        onPick = { triggerFeedback(); onCommitText(it) }
                                                    )
                                                    EmojiStripRow(
                                                        emojis = KeyboardLayouts.symbolsPage2Row3,
                                                        palette = palette,
                                                        heightDp = keyHeight,
                                                        onPick = { triggerFeedback(); onCommitText(it) }
                                                    )
                                                }

                                                else -> {
                                                    EmojiStripRow(
                                                        emojis = KeyboardLayouts.symbolsPage3Row2,
                                                        palette = palette,
                                                        heightDp = keyHeight,
                                                        onPick = { triggerFeedback(); onCommitText(it) }
                                                    )
                                                    EmojiStripRow(
                                                        emojis = KeyboardLayouts.symbolsPage3Row3,
                                                        palette = palette,
                                                        heightDp = keyHeight,
                                                        onPick = { triggerFeedback(); onCommitText(it) }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    ExactBottomRow(
                                        palette = palette,
                                        mode = mode,
                                        persianShift = persianShift,
                                        englishShiftState = englishShiftState,
                                        heightDp = keyHeight,
                                        canSwitchLanguage = settings.englishEnabled,
                                        showPunctuationKeys = settings.showPunctuationRowKeys && mode != KeyboardMode.SYMBOLS_2 && mode != KeyboardMode.SYMBOLS_3,
                                        doubleSpacePeriodEnabled = settings.doubleSpacePeriodEnabled,
                                        imeAction = imeAction,
                                        onShiftTap = {
                                            triggerFeedback()
                                            if (mode == KeyboardMode.ENGLISH) {
                                                englishShiftState = when (englishShiftState) {
                                                    EnglishShiftState.OFF -> EnglishShiftState.SINGLE
                                                    EnglishShiftState.SINGLE -> EnglishShiftState.OFF
                                                    EnglishShiftState.CAPS_LOCK -> EnglishShiftState.OFF
                                                }
                                            } else {
                                                persianShift = !persianShift
                                            }
                                        },
                                        onShiftDoubleTap = {
                                            triggerFeedback()
                                            englishShiftState = EnglishShiftState.CAPS_LOCK
                                        },
                                        onOpenSymbols = {
                                            triggerFeedback()
                                            mode = KeyboardMode.SYMBOLS_1
                                        },
                                        onCycleSymbolsPage = {
                                            triggerFeedback()
                                            mode = when (mode) {
                                                KeyboardMode.SYMBOLS_1 -> KeyboardMode.SYMBOLS_2
                                                KeyboardMode.SYMBOLS_2 -> KeyboardMode.SYMBOLS_3
                                                else -> KeyboardMode.SYMBOLS_1
                                            }
                                        },
                                        onReturnToLetters = {
                                            triggerFeedback()
                                            mode = KeyboardMode.PERSIAN
                                        },
                                        onToggleLanguage = {
                                            triggerFeedback()
                                            mode = if (mode == KeyboardMode.ENGLISH) KeyboardMode.PERSIAN else KeyboardMode.ENGLISH
                                        },
                                        onSpace = { triggerFeedback(); onCommitText(" ") },
                                        onDoubleSpacePeriod = { triggerFeedback(); onDoubleSpacePeriod() },
                                        onCommitPunctuation = { triggerFeedback(); onCommitText(it) },
                                        onCursorLeft = onCursorLeft,
                                        onCursorRight = onCursorRight,
                                        onScrubTick = triggerTick,
                                        onEnter = { triggerFeedback(); onEnter() },
                                        onBackspace = { triggerFeedback(); onBackspace() },
                                        onDeleteWord = { triggerFeedback(); onDeleteWord() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (applyNavigationBarInsets) Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                else Modifier
            )
            .padding(horizontal = if (isFloating) 8.dp else 0.dp, vertical = if (isFloating) 6.dp else 0.dp),
        contentAlignment = layoutAlignment
    ) {
        if (isOneHanded) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isOneHandedRight) {
                    OneHandedSideGutter(
                        palette = palette,
                        heightDp = (keyHeight * 4) + 70,
                        onSwapSide = {
                            triggerFeedback()
                            onSetLayoutMode(KeyboardLayoutMode.ONE_HANDED_LEFT)
                        },
                        onExpandFull = {
                            triggerFeedback()
                            onSetLayoutMode(KeyboardLayoutMode.NORMAL)
                        },
                        modifier = Modifier.weight(0.16f)
                    )
                }
                keyboardBody(Modifier.weight(0.84f))
                if (isOneHandedLeft) {
                    OneHandedSideGutter(
                        palette = palette,
                        heightDp = (keyHeight * 4) + 70,
                        onSwapSide = {
                            triggerFeedback()
                            onSetLayoutMode(KeyboardLayoutMode.ONE_HANDED_RIGHT)
                        },
                        onExpandFull = {
                            triggerFeedback()
                            onSetLayoutMode(KeyboardLayoutMode.NORMAL)
                        },
                        modifier = Modifier.weight(0.16f)
                    )
                }
            }
        } else {
            keyboardBody(Modifier.fillMaxWidth(if (isFloating) 0.94f else 1f))
        }
    }
}

@Composable
private fun OneHandedSideGutter(
    palette: KeyboardPalette,
    heightDp: Int,
    onSwapSide: () -> Unit,
    onExpandFull: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(heightDp.dp)
            .background(palette.backgroundEnd.copy(alpha = 0.55f)),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            onClick = onExpandFull,
            shape = CircleShape,
            color = palette.keyBackground,
            modifier = Modifier
                .size(48.dp)
                .testTag("one_handed_expand")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.OpenInFull,
                    contentDescription = "بازگشت به حالت عادی",
                    tint = palette.keyText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Box(modifier = Modifier.height(14.dp))
        Surface(
            onClick = onSwapSide,
            shape = CircleShape,
            color = palette.keyBackground,
            modifier = Modifier
                .size(48.dp)
                .testTag("one_handed_swap")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = "جابه‌جایی جهت یک‌دستی",
                    tint = palette.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
