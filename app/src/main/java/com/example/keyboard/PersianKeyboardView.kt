package com.example.keyboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Pixel-faithful My Keyboard layout matching the user's exact default keyboard screenshot:
 * - Seamless #EAF6FF scrollable top icon bar fused directly onto #B5E3FF key grid (ZERO gap!).
 * - Exact 6 default toolbar icons: Settings, Mic, Cursor/Move, Clipboard, Translate, ••• (with purple dot).
 * - Sliding horizontally reveals Undo, Redo, Half-space, Emoji, Theme, Size, One-handed, Floating, Split.
 * - Exact 9-9-9 Persian key layout with secondary hints in TOP-LEFT corner & vertical ice-blue sheen.
 * - Exact 5-key bottom row: Shift (⇧) | !#1 | ‹ فارسی › | Enter (↵) | Backspace (⌫).
 * - 3-page !#1 panel with FIXED 1..0 top row & dark-blue Persian digit preview bubble.
 * - Luminous bottom-to-top rainbow aurora voice bar (expanded & collapsed pure-voice capsule).
 */
@Composable
fun PersianKeyboardView(
    settings: KeyboardSettings,
    voiceState: VoiceUiState,
    canUndo: Boolean,
    canRedo: Boolean,
    applyNavigationBarInsets: Boolean,
    onCommitText: (String) -> Unit,
    onBackspace: () -> Unit,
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
    onToggleVoice: () -> Unit,
    onConfirmVoice: () -> Unit,
    onToggleVoiceCollapse: () -> Unit,
    onCancelVoice: () -> Unit,
    onCycleTheme: () -> Unit,
    onCycleSize: () -> Unit,
    onSetLayoutMode: (KeyboardLayoutMode) -> Unit,
    onDeleteClipboard: (String) -> Unit,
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
    var englishCaps by remember { mutableStateOf(false) }

    val triggerFeedback = {
        KeyboardFeedback.trigger(
            view = view,
            context = context,
            hapticEnabled = settings.hapticEnabled,
            soundEnabled = settings.soundEnabled
        )
    }

    val keyHeight = settings.heightPreset.keyHeightDp
    val panelHeight = (keyHeight * 4) + 22
    val fontSize = settings.fontPreset.fontSizeSp + 2f
    val fontWeight = if (settings.fontPreset.isBold) FontWeight.Bold else FontWeight.Medium

    val layoutAlignment = when (settings.layoutMode) {
        KeyboardLayoutMode.ONE_HANDED_RIGHT -> Alignment.BottomEnd
        KeyboardLayoutMode.ONE_HANDED_LEFT -> Alignment.BottomStart
        else -> Alignment.BottomCenter
    }
    val containerFraction = when (settings.layoutMode) {
        KeyboardLayoutMode.ONE_HANDED_RIGHT,
        KeyboardLayoutMode.ONE_HANDED_LEFT -> 0.85f
        KeyboardLayoutMode.FLOATING -> 0.94f
        else -> 1f
    }
    val isFloating = settings.layoutMode == KeyboardLayoutMode.FLOATING
    val isSplit = settings.layoutMode == KeyboardLayoutMode.SPLIT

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
        Column(
            modifier = Modifier
                .fillMaxWidth(containerFraction)
                .then(
                    if (isFloating) {
                        Modifier
                            .shadow(10.dp, RoundedCornerShape(22.dp))
                            .clip(RoundedCornerShape(22.dp))
                    } else {
                        Modifier
                    }
                )
                .background(
                    Brush.verticalGradient(listOf(palette.backgroundStart, palette.backgroundEnd))
                )
        ) {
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
                // Exact #EAF6FF top toolbar directly fused onto #B5E3FF key rows (ZERO gap!)
                ScrollableToolbar(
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
                        panel = if (panel == KeyboardPanel.CLIPBOARD) KeyboardPanel.KEYS else KeyboardPanel.CLIPBOARD
                    },
                    onToggleTranslate = {
                        triggerFeedback()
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

                AnimatedVisibility(visible = !voiceState.statusMessage.isNullOrBlank()) {
                    Text(
                        text = voiceState.statusMessage.orEmpty(),
                        color = palette.accent,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp)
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
                            onTranslate = { triggerFeedback(); panel = KeyboardPanel.TRANSLATE },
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
                            items = settings.clipboardHistory,
                            onPaste = { text ->
                                triggerFeedback()
                                onCommitText(text)
                                panel = KeyboardPanel.KEYS
                            },
                            onDelete = onDeleteClipboard,
                            onClose = { triggerFeedback(); panel = KeyboardPanel.KEYS }
                        )

                        KeyboardPanel.TRANSLATE -> TranslateInlinePanel(
                            palette = palette,
                            heightDp = panelHeight,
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
                                            // Exact 9-9-9 Persian rows from the user's screenshot!
                                            SplitAwareKeyRow(
                                                keys = KeyboardLayouts.persianRow1,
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
                                            SplitAwareKeyRow(
                                                keys = KeyboardLayouts.persianRow2,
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
                                            SplitAwareKeyRow(
                                                keys = KeyboardLayouts.persianRow3,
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

                                        KeyboardMode.ENGLISH -> {
                                            SplitAwareKeyRow(
                                                keys = KeyboardLayouts.englishRow1.map {
                                                    KeySpec(if (englishCaps) it.label.uppercase() else it.label)
                                                },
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
                                                keys = KeyboardLayouts.englishRow2.map {
                                                    KeySpec(if (englishCaps) it.label.uppercase() else it.label)
                                                },
                                                palette = palette,
                                                keyHeightDp = keyHeight,
                                                fontSizeSp = fontSize - 1f,
                                                fontWeight = fontWeight,
                                                shifted = false,
                                                isSplit = isSplit,
                                                horizontalPadDp = 12,
                                                showPreview = settings.keyPreviewEnabled,
                                                previewOverride = null,
                                                onCommit = { triggerFeedback(); onCommitText(it) }
                                            )
                                            SplitAwareKeyRow(
                                                keys = KeyboardLayouts.englishRow3.map {
                                                    KeySpec(if (englishCaps) it.label.uppercase() else it.label)
                                                },
                                                palette = palette,
                                                keyHeightDp = keyHeight,
                                                fontSizeSp = fontSize - 1f,
                                                fontWeight = fontWeight,
                                                shifted = false,
                                                isSplit = isSplit,
                                                horizontalPadDp = 24,
                                                showPreview = settings.keyPreviewEnabled,
                                                previewOverride = null,
                                                onCommit = { triggerFeedback(); onCommitText(it) }
                                            )
                                        }

                                        KeyboardMode.SYMBOLS_1,
                                        KeyboardMode.SYMBOLS_2,
                                        KeyboardMode.SYMBOLS_3 -> {
                                            val commitPersianDigits = settings.persianDigitsInFaMode
                                            SplitAwareKeyRow(
                                                keys = KeyboardLayouts.fixedNumberRow,
                                                palette = palette,
                                                keyHeightDp = keyHeight,
                                                fontSizeSp = fontSize - 1f,
                                                fontWeight = FontWeight.SemiBold,
                                                shifted = false,
                                                isSplit = isSplit,
                                                showPreview = settings.keyPreviewEnabled,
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

                                    // Exact 5-key Bottom Row: Shift (⇧) | !#1 | ‹ فارسی › | Enter (↵) | Backspace (⌫)
                                    ExactBottomRow(
                                        palette = palette,
                                        mode = mode,
                                        shiftActive = if (mode == KeyboardMode.ENGLISH) englishCaps else persianShift,
                                        heightDp = keyHeight,
                                        canSwitchLanguage = settings.englishEnabled,
                                        onShiftClick = {
                                            triggerFeedback()
                                            if (mode == KeyboardMode.ENGLISH) {
                                                englishCaps = !englishCaps
                                            } else {
                                                persianShift = !persianShift
                                            }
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
                                        onCursorLeft = { triggerFeedback(); onCursorLeft() },
                                        onCursorRight = { triggerFeedback(); onCursorRight() },
                                        onEnter = { triggerFeedback(); onEnter() },
                                        onBackspace = { triggerFeedback(); onBackspace() }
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

/**
 * Exact toolbar from the user's screenshot:
 * Soft #EAF6FF background directly touching Row 1 with ZERO blank gap.
 * 5 circular #DCE6F0 pills (Settings, Mic, Cursor/Move, Clipboard, Translate) + plain ••• with purple dot.
 * Scrolling horizontally reveals icon-only Undo, Redo, Half-space, Emoji, Theme, Size, One-handed, Floating, Split.
 */
@Composable
private fun ScrollableToolbar(
    palette: KeyboardPalette,
    activePanel: KeyboardPanel,
    layoutMode: KeyboardLayoutMode,
    canUndo: Boolean,
    canRedo: Boolean,
    onOpenSettings: () -> Unit,
    onToggleVoice: () -> Unit,
    onToggleCursor: () -> Unit,
    onToggleClipboard: () -> Unit,
    onToggleTranslate: () -> Unit,
    onToggleMore: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onHalfSpace: () -> Unit,
    onToggleEmoji: () -> Unit,
    onCycleTheme: () -> Unit,
    onCycleSize: () -> Unit,
    onToggleOneHanded: () -> Unit,
    onToggleFloating: () -> Unit,
    onToggleSplit: () -> Unit
) {
    val barBg = if (palette.isDark) Color(0xFF101B23) else Color(0xFFEAF6FF)
    val pillBg = if (palette.isDark) Color(0xFF1E2F3B) else Color(0xFFDCE6F0)
    val iconCol = if (palette.isDark) Color(0xFFE6F4F7) else Color(0xFF1C242C)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(barBg)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            ToolbarPillButton(Icons.Outlined.Settings, "تنظیمات", pillBg, iconCol, palette.accent, false, true, "tb_settings", onOpenSettings)
            ToolbarPillButton(Icons.Default.Mic, "تایپ صوتی", pillBg, iconCol, palette.accent, false, true, "tb_mic", onToggleVoice)
            ToolbarPillButton(Icons.Default.OpenWith, "کنترل مکان‌نما", pillBg, iconCol, palette.accent, activePanel == KeyboardPanel.CURSOR_PAD, true, "tb_cursor", onToggleCursor)
            ToolbarPillButton(Icons.Outlined.ContentPaste, "کلیپ‌بورد", pillBg, iconCol, palette.accent, activePanel == KeyboardPanel.CLIPBOARD, true, "tb_clipboard", onToggleClipboard)
            ToolbarPillButton(Icons.Default.Translate, "ترجمه", pillBg, iconCol, palette.accent, activePanel == KeyboardPanel.TRANSLATE, true, "tb_translate", onToggleTranslate)

            // Exact plain ••• button with tiny purple badge dot (matches screenshot!)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (activePanel == KeyboardPanel.MORE_TOOLS) palette.accent else Color.Transparent)
                    .clickable(onClick = onToggleMore)
                    .testTag("tb_more"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MoreHoriz,
                    contentDescription = "ابزارهای بیشتر",
                    tint = if (activePanel == KeyboardPanel.MORE_TOOLS) Color.White else iconCol,
                    modifier = Modifier.size(22.dp)
                )
                if (activePanel != KeyboardPanel.MORE_TOOLS) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 5.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFB46CF5))
                    )
                }
            }

            // Sliding right reveals remaining icon-only tools (items #18, #19, #20, #22)
            ToolbarPillButton(Icons.AutoMirrored.Filled.Undo, "واگرد", pillBg, iconCol, palette.accent, false, canUndo, "tb_undo", onUndo)
            ToolbarPillButton(Icons.AutoMirrored.Filled.Redo, "ازنو", pillBg, iconCol, palette.accent, false, canRedo, "tb_redo", onRedo)
            ToolbarPillButton(Icons.Default.SpaceBar, "نیم‌فاصله", pillBg, iconCol, palette.accent, false, true, "tb_half_space", onHalfSpace)
            ToolbarPillButton(Icons.Default.SentimentSatisfiedAlt, "ایموجی", pillBg, iconCol, palette.accent, activePanel == KeyboardPanel.EMOJI, true, "tb_emoji", onToggleEmoji)
            ToolbarPillButton(Icons.Default.Palette, "تم", pillBg, iconCol, palette.accent, false, true, "tb_theme", onCycleTheme)
            ToolbarPillButton(Icons.Default.AspectRatio, "اندازه", pillBg, iconCol, palette.accent, false, true, "tb_size", onCycleSize)
            ToolbarPillButton(
                Icons.Default.PhoneAndroid,
                "یک‌دستی",
                pillBg,
                iconCol,
                palette.accent,
                layoutMode == KeyboardLayoutMode.ONE_HANDED_RIGHT || layoutMode == KeyboardLayoutMode.ONE_HANDED_LEFT,
                true,
                "tb_one_handed",
                onToggleOneHanded
            )
            ToolbarPillButton(Icons.Default.PictureInPictureAlt, "شناور", pillBg, iconCol, palette.accent, layoutMode == KeyboardLayoutMode.FLOATING, true, "tb_floating", onToggleFloating)
            ToolbarPillButton(Icons.Default.ViewAgenda, "دوتکه", pillBg, iconCol, palette.accent, layoutMode == KeyboardLayoutMode.SPLIT, true, "tb_split", onToggleSplit)
        }
    }
}

@Composable
private fun ToolbarPillButton(
    icon: ImageVector,
    contentDescription: String,
    pillBg: Color,
    iconCol: Color,
    activeColor: Color,
    active: Boolean,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(
                when {
                    active -> activeColor
                    enabled -> pillBg
                    else -> pillBg.copy(alpha = 0.45f)
                }
            )
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = when {
                active -> Color.White
                enabled -> iconCol
                else -> iconCol.copy(alpha = 0.35f)
            },
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SplitAwareKeyRow(
    keys: List<KeySpec>,
    palette: KeyboardPalette,
    keyHeightDp: Int,
    fontSizeSp: Float,
    fontWeight: FontWeight,
    shifted: Boolean,
    isSplit: Boolean,
    showPreview: Boolean,
    horizontalPadDp: Int = 0,
    previewOverride: ((String) -> String)?,
    onCommit: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadDp.dp),
        horizontalArrangement = Arrangement.spacedBy(3.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val mid = keys.size / 2
        keys.forEachIndexed { idx, spec ->
            if (isSplit && idx == mid) {
                Spacer(modifier = Modifier.width(22.dp))
            }
            val display = if (shifted && spec.shiftedLabel != null) spec.shiftedLabel else spec.label
            val output = if (shifted && spec.shiftedOutput != null) spec.shiftedOutput else spec.output
            val preview = previewOverride?.invoke(output) ?: display
            LetterKey(
                label = display,
                output = output,
                hint = if (shifted) null else spec.hint,
                alternates = spec.alternates,
                palette = palette,
                heightDp = keyHeightDp,
                fontSizeSp = fontSizeSp,
                fontWeight = fontWeight,
                showPreview = showPreview,
                previewText = preview,
                modifier = Modifier.weight(spec.weight),
                onCommit = onCommit
            )
        }
    }
}

@Composable
private fun LetterKey(
    label: String,
    output: String,
    hint: String?,
    alternates: List<String>,
    palette: KeyboardPalette,
    heightDp: Int,
    fontSizeSp: Float,
    fontWeight: FontWeight,
    showPreview: Boolean,
    previewText: String,
    modifier: Modifier = Modifier,
    onCommit: (String) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    var showAlternates by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "key_tap_scale"
    )

    val keyBrush = if (pressed) {
        Brush.verticalGradient(listOf(palette.keyPressedBackground, palette.keyPressedBackground))
    } else if (palette.isDark) {
        Brush.verticalGradient(listOf(palette.keyBackground, palette.keyBackground.copy(alpha = 0.92f)))
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xFFF3FAFF),
                palette.keyBackground,
                Color(0xFFCEE9FF)
            )
        )
    }

    Box(
        modifier = modifier
            .height(heightDp.dp)
            .scale(scale)
            .clip(RoundedCornerShape(10.dp))
            .background(keyBrush)
            .border(0.9.dp, palette.keyBorder, RoundedCornerShape(10.dp))
            .pointerInput(output, alternates) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = {
                        if (!showAlternates) {
                            onCommit(output)
                        }
                    },
                    onLongPress = {
                        if (alternates.isNotEmpty()) {
                            showAlternates = true
                        } else {
                            onCommit(output)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // EXACT Top-LEFT corner placement for secondary hints (ض, غ, ئ, آ, ظ, ژ, ذ, ء) matching screenshot!
        if (!hint.isNullOrBlank()) {
            Text(
                text = hint,
                color = if (pressed) Color.White.copy(alpha = 0.9f) else palette.keyHintText,
                fontSize = 11.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 3.dp, start = 4.dp)
            )
        }

        Text(
            text = label,
            color = if (pressed) Color.White else palette.keyText,
            fontSize = fontSizeSp.sp,
            fontWeight = fontWeight
        )

        if (pressed && showPreview && !showAlternates) {
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, -138),
                properties = PopupProperties(focusable = false)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.previewBubbleBg,
                    shadowElevation = 6.dp
                ) {
                    Box(
                        modifier = Modifier.size(width = 44.dp, height = 50.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = previewText,
                            color = palette.previewBubbleText,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (showAlternates && alternates.isNotEmpty()) {
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, -142),
                onDismissRequest = { showAlternates = false },
                properties = PopupProperties(focusable = true)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.previewBubbleBg,
                    shadowElevation = 8.dp
                ) {
                    Row(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                        alternates.forEach { alt ->
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onCommit(alt)
                                        showAlternates = false
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (alt == "\u200C") "نیم" else alt,
                                    color = Color.White,
                                    fontSize = if (alt == "\u200C") 12.sp else 19.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmojiStripRow(
    emojis: List<String>,
    palette: KeyboardPalette,
    heightDp: Int,
    onPick: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.5.dp)
    ) {
        emojis.forEach { emoji ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(heightDp.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.keyBackground.copy(alpha = 0.85f))
                    .border(0.75.dp, palette.keyBorder, RoundedCornerShape(10.dp))
                    .clickable { onPick(emoji) },
                contentAlignment = Alignment.Center
            ) {
                Text(emoji, fontSize = 21.sp)
            }
        }
    }
}

@Composable
private fun FrostedKeySurface(
    palette: KeyboardPalette,
    heightDp: Int,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val bgBrush = if (highlighted) {
        Brush.verticalGradient(listOf(palette.accent, palette.accent))
    } else if (palette.isDark) {
        Brush.verticalGradient(listOf(palette.specialKeyBackground, palette.specialKeyBackground))
    } else {
        Brush.verticalGradient(
            listOf(Color(0xFFEAF7FF), Color(0xFFCDE9FF))
        )
    }

    Box(
        modifier = modifier
            .height(heightDp.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgBrush)
            .border(0.9.dp, palette.keyBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * Exact 5-key Bottom Row matching the user's screenshot:
 * Shift (⇧) | !#1 | ‹ فارسی › | Enter (↵) | Backspace (⌫)
 */
@Composable
private fun ExactBottomRow(
    palette: KeyboardPalette,
    mode: KeyboardMode,
    shiftActive: Boolean,
    heightDp: Int,
    canSwitchLanguage: Boolean,
    onShiftClick: () -> Unit,
    onOpenSymbols: () -> Unit,
    onCycleSymbolsPage: () -> Unit,
    onReturnToLetters: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSpace: () -> Unit,
    onCursorLeft: () -> Unit,
    onCursorRight: () -> Unit,
    onEnter: () -> Unit,
    onBackspace: () -> Unit
) {
    val inSymbols = mode == KeyboardMode.SYMBOLS_1 ||
        mode == KeyboardMode.SYMBOLS_2 ||
        mode == KeyboardMode.SYMBOLS_3

    val scope = rememberCoroutineScope()
    var repeatJob by remember { mutableStateOf<Job?>(null) }
    var backspacePressed by remember { mutableStateOf(false) }

    val spaceBrush = if (palette.isDark) {
        Brush.verticalGradient(listOf(palette.keyBackground, palette.keyBackground))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFF3FAFF), Color(0xFFCDE9FF)))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Key 1: Shift (⇧) OR Page Cycle (1/3 -> 2/3 -> 3/3)
        if (inSymbols) {
            val pageText = when (mode) {
                KeyboardMode.SYMBOLS_1 -> "1/3"
                KeyboardMode.SYMBOLS_2 -> "2/3"
                else -> "3/3"
            }
            FrostedKeySurface(
                palette = palette,
                heightDp = heightDp,
                highlighted = true,
                modifier = Modifier
                    .weight(1.15f)
                    .testTag("key_symbols_page_cycle"),
                onClick = onCycleSymbolsPage
            ) {
                Text(pageText, color = palette.onAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        } else {
            FrostedKeySurface(
                palette = palette,
                heightDp = heightDp,
                highlighted = shiftActive,
                modifier = Modifier
                    .weight(1.15f)
                    .testTag("key_persian_shift"),
                onClick = onShiftClick
            ) {
                Icon(
                    imageVector = Icons.Outlined.ArrowUpward,
                    contentDescription = "تغییر حروف جفت‌شده",
                    tint = if (shiftActive) palette.onAccent else palette.keyText,
                    modifier = Modifier.size(23.dp)
                )
            }
        }

        // Key 2: !#1 OR اب return-to-letters
        if (inSymbols) {
            FrostedKeySurface(
                palette = palette,
                heightDp = heightDp,
                modifier = Modifier
                    .weight(1.15f)
                    .testTag("key_return_to_letters"),
                onClick = onReturnToLetters
            ) {
                Text("اب", color = palette.keyText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        } else {
            FrostedKeySurface(
                palette = palette,
                heightDp = heightDp,
                modifier = Modifier
                    .weight(1.15f)
                    .testTag("key_open_symbols"),
                onClick = onOpenSymbols
            ) {
                Text("!#1", color = palette.keyText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Key 3: ‹ فارسی › wide spacebar
        Box(
            modifier = Modifier
                .weight(3.35f)
                .height(heightDp.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(spaceBrush)
                .border(0.9.dp, palette.keyBorder, RoundedCornerShape(10.dp))
                .pointerInput(canSwitchLanguage) {
                    detectTapGestures(
                        onTap = { onSpace() },
                        onLongPress = { if (canSwitchLanguage) onToggleLanguage() }
                    )
                }
                .testTag("key_space")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "حرکت به چپ",
                tint = palette.keyText.copy(alpha = 0.72f),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .clickable(onClick = onCursorLeft)
                    .padding(horizontal = 8.dp)
                    .size(18.dp)
            )
            Text(
                text = if (mode == KeyboardMode.ENGLISH) "English" else "فارسی",
                color = palette.keyText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.Center)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "حرکت به راست",
                tint = palette.keyText.copy(alpha = 0.72f),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .clickable(onClick = onCursorRight)
                    .padding(horizontal = 8.dp)
                    .size(18.dp)
            )
        }

        // Key 4: Enter (↵) matching exact frosted sky-blue style!
        FrostedKeySurface(
            palette = palette,
            heightDp = heightDp,
            modifier = Modifier
                .weight(1.15f)
                .testTag("key_enter"),
            onClick = onEnter
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                contentDescription = "خط جدید",
                tint = palette.keyText,
                modifier = Modifier.size(23.dp)
            )
        }

        // Key 5: Repeatable Backspace (⌫) matching exact frosted sky-blue style!
        Box(
            modifier = Modifier
                .weight(1.15f)
                .height(heightDp.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (backspacePressed) {
                        Brush.verticalGradient(listOf(palette.keyPressedBackground, palette.keyPressedBackground))
                    } else if (palette.isDark) {
                        Brush.verticalGradient(listOf(palette.specialKeyBackground, palette.specialKeyBackground))
                    } else {
                        Brush.verticalGradient(listOf(Color(0xFFEAF7FF), Color(0xFFCDE9FF)))
                    }
                )
                .border(0.9.dp, palette.keyBorder, RoundedCornerShape(10.dp))
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            backspacePressed = true
                            onBackspace()
                            repeatJob?.cancel()
                            repeatJob = scope.launch {
                                delay(380L)
                                while (true) {
                                    onBackspace()
                                    delay(65L)
                                }
                            }
                            tryAwaitRelease()
                            repeatJob?.cancel()
                            backspacePressed = false
                        }
                    )
                }
                .testTag("key_backspace"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Backspace,
                contentDescription = "پاک کردن",
                tint = if (backspacePressed) Color.White else palette.keyText,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
