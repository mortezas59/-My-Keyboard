package com.example.keyboard

import android.view.inputmethod.EditorInfo
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.KeyboardTab
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class EnglishShiftState {
    OFF,
    SINGLE,
    CAPS_LOCK
}

@Composable
fun SplitAwareKeyRow(
    keys: List<KeySpec>,
    palette: KeyboardPalette,
    keyHeightDp: Int,
    fontSizeSp: Float,
    fontWeight: FontWeight,
    shifted: Boolean,
    isSplit: Boolean,
    showPreview: Boolean,
    horizontalPadDp: Int = 0,
    labelOverride: ((String) -> String)? = null,
    previewOverride: ((String) -> String)? = null,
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
            val rawDisplay = if (shifted && spec.shiftedLabel != null) spec.shiftedLabel else spec.label
            val output = if (shifted && spec.shiftedOutput != null) spec.shiftedOutput else spec.output
            val display = labelOverride?.invoke(rawDisplay) ?: rawDisplay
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

/**
 * Theme-faithful key with zero hardcoded blues and true Long-press + Drag-to-Select alternates popup.
 */
@Composable
fun LetterKey(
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
    var selectedAltIndex by remember { mutableIntStateOf(0) }
    val altStepPx = with(LocalDensity.current) { 38.dp.toPx() }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "key_tap_scale"
    )

    val keyBrush = if (pressed) {
        Brush.verticalGradient(listOf(palette.keyPressedBackground, palette.keyPressedBackground))
    } else {
        Brush.verticalGradient(
            listOf(
                palette.keyTopSheen,
                palette.keyBackground,
                palette.keyBottomSheen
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
                awaitPointerEventScope {
                    while (true) {
                        val downEvent = awaitPointerEvent()
                        val downChange = downEvent.changes.firstOrNull { it.pressed } ?: continue
                        val startX = downChange.position.x
                        pressed = true
                        showAlternates = false
                        selectedAltIndex = 0
                        var longPressTriggered = false

                        val longPressDeadline = System.currentTimeMillis() + 330L
                        var released = false

                        while (!released) {
                            val remaining = longPressDeadline - System.currentTimeMillis()
                            val event = if (!longPressTriggered && alternates.isNotEmpty() && remaining > 0L) {
                                withTimeoutOrNull(remaining) { awaitPointerEvent() }
                            } else {
                                awaitPointerEvent()
                            }

                            if (event == null && !longPressTriggered && alternates.isNotEmpty()) {
                                longPressTriggered = true
                                showAlternates = true
                                selectedAltIndex = 0
                                continue
                            }

                            val change = event?.changes?.firstOrNull() ?: break
                            if (!change.pressed) {
                                change.consume()
                                released = true
                                if (showAlternates && alternates.isNotEmpty()) {
                                    val chosen = alternates[selectedAltIndex.coerceIn(0, alternates.lastIndex)]
                                    onCommit(chosen)
                                } else {
                                    onCommit(output)
                                }
                            } else if (showAlternates && alternates.isNotEmpty()) {
                                change.consume()
                                val dx = change.position.x - startX
                                val shift = (dx / altStepPx).toInt()
                                selectedAltIndex = shift.coerceIn(0, alternates.lastIndex)
                            }
                        }

                        pressed = false
                        showAlternates = false
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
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
                        modifier = Modifier.size(width = 46.dp, height = 52.dp),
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
                properties = PopupProperties(focusable = false)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.previewBubbleBg,
                    shadowElevation = 8.dp
                ) {
                    Row(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                        alternates.forEachIndexed { idx, alt ->
                            val isSelected = idx == selectedAltIndex
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) Color.White.copy(alpha = 0.28f) else Color.Transparent
                                    )
                                    .clickable {
                                        onCommit(alt)
                                        showAlternates = false
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (alt == "\u200C") "نیم" else alt,
                                    color = palette.previewBubbleText,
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
fun EmojiStripRow(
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
                    .background(palette.keyBackground.copy(alpha = 0.88f))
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
fun FrostedKeySurface(
    palette: KeyboardPalette,
    heightDp: Int,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val bgBrush = if (highlighted) {
        Brush.verticalGradient(listOf(palette.accent, palette.accentSecondary))
    } else {
        Brush.verticalGradient(
            listOf(palette.specialTopSheen, palette.specialBottomSheen)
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
 * Exact 5-key Bottom Row (Shift | !#1 | ‹ فارسی › | Enter | Backspace),
 * or optional 7-key layout with quick ، and . keys flanking the Spacebar.
 * Supports:
 * - Spacebar horizontal drag to scrub cursor smoothly + double-space period + long-press language switch.
 * - Backspace swipe-left to delete whole words + accelerating hold repeat.
 * - 3-state English Shift (OFF / SINGLE / CAPS_LOCK on double-tap).
 * - Dynamic Enter key icon matching EditorInfo.imeOptions (Search / Send / Done / Next / Return).
 */
@Composable
fun ExactBottomRow(
    palette: KeyboardPalette,
    mode: KeyboardMode,
    persianShift: Boolean,
    englishShiftState: EnglishShiftState,
    heightDp: Int,
    canSwitchLanguage: Boolean,
    showPunctuationKeys: Boolean,
    doubleSpacePeriodEnabled: Boolean,
    imeAction: Int,
    onShiftTap: () -> Unit,
    onShiftDoubleTap: () -> Unit,
    onOpenSymbols: () -> Unit,
    onCycleSymbolsPage: () -> Unit,
    onReturnToLetters: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSpace: () -> Unit,
    onDoubleSpacePeriod: () -> Unit,
    onCommitPunctuation: (String) -> Unit,
    onCursorLeft: () -> Unit,
    onCursorRight: () -> Unit,
    onScrubTick: () -> Unit,
    onEnter: () -> Unit,
    onBackspace: () -> Unit,
    onDeleteWord: () -> Unit
) {
    val inSymbols = mode == KeyboardMode.SYMBOLS_1 ||
        mode == KeyboardMode.SYMBOLS_2 ||
        mode == KeyboardMode.SYMBOLS_3

    val scope = rememberCoroutineScope()
    var repeatJob by remember { mutableStateOf<Job?>(null) }
    var backspacePressed by remember { mutableStateOf(false) }
    var lastSpaceTapMs by remember { mutableLongStateOf(0L) }
    var spaceDragAccumulator by remember { mutableFloatStateOf(0f) }
    var backspaceDragAccumulator by remember { mutableFloatStateOf(0f) }
    val cursorStepPx = with(LocalDensity.current) { 14.dp.toPx() }
    val wordDeleteStepPx = with(LocalDensity.current) { 38.dp.toPx() }

    val spaceBrush = Brush.verticalGradient(
        listOf(palette.keyTopSheen, palette.keyBottomSheen)
    )

    val shiftHighlighted = if (mode == KeyboardMode.ENGLISH) {
        englishShiftState != EnglishShiftState.OFF
    } else {
        persianShift
    }

    val enterIcon: ImageVector
    val enterDesc: String
    when (imeAction) {
        EditorInfo.IME_ACTION_SEARCH -> {
            enterIcon = Icons.Default.Search
            enterDesc = "جستجو"
        }
        EditorInfo.IME_ACTION_SEND -> {
            enterIcon = Icons.AutoMirrored.Filled.Send
            enterDesc = "ارسال"
        }
        EditorInfo.IME_ACTION_DONE -> {
            enterIcon = Icons.Default.Done
            enterDesc = "انجام شد"
        }
        EditorInfo.IME_ACTION_NEXT -> {
            enterIcon = Icons.Default.KeyboardTab
            enterDesc = "بعدی"
        }
        EditorInfo.IME_ACTION_GO -> {
            enterIcon = Icons.Default.Check
            enterDesc = "برو"
        }
        else -> {
            enterIcon = Icons.AutoMirrored.Filled.KeyboardReturn
            enterDesc = "خط جدید"
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Key 1: Shift (⇧ / CAPS) OR Page Cycle (1/3 -> 2/3 -> 3/3)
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
                    .weight(1.1f)
                    .testTag("key_symbols_page_cycle"),
                onClick = onCycleSymbolsPage
            ) {
                Text(pageText, color = palette.onAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        } else {
            val bgBrush = if (shiftHighlighted) {
                Brush.verticalGradient(listOf(palette.accent, palette.accentSecondary))
            } else {
                Brush.verticalGradient(listOf(palette.specialTopSheen, palette.specialBottomSheen))
            }
            Box(
                modifier = Modifier
                    .weight(1.1f)
                    .height(heightDp.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgBrush)
                    .border(0.9.dp, palette.keyBorder, RoundedCornerShape(10.dp))
                    .pointerInput(mode) {
                        detectTapGestures(
                            onTap = { onShiftTap() },
                            onDoubleTap = {
                                if (mode == KeyboardMode.ENGLISH) onShiftDoubleTap() else onShiftTap()
                            }
                        )
                    }
                    .testTag("key_persian_shift"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.ArrowUpward,
                    contentDescription = "تغییر حروف جفت‌شده یا بزرگ",
                    tint = if (shiftHighlighted) palette.onAccent else palette.keyText,
                    modifier = Modifier.size(22.dp)
                )
                if (mode == KeyboardMode.ENGLISH && englishShiftState == EnglishShiftState.CAPS_LOCK) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 5.dp)
                            .width(12.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(palette.onAccent)
                    )
                }
            }
        }

        // Key 2: !#1 OR اب return-to-letters
        if (inSymbols) {
            FrostedKeySurface(
                palette = palette,
                heightDp = heightDp,
                modifier = Modifier
                    .weight(1.1f)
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
                    .weight(1.1f)
                    .testTag("key_open_symbols"),
                onClick = onOpenSymbols
            ) {
                Text("!#1", color = palette.keyText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Optional quick comma (، or ,)
        if (showPunctuationKeys) {
            val commaChar = if (mode == KeyboardMode.ENGLISH) "," else "،"
            FrostedKeySurface(
                palette = palette,
                heightDp = heightDp,
                modifier = Modifier
                    .weight(0.68f)
                    .testTag("key_quick_comma"),
                onClick = { onCommitPunctuation(commaChar) }
            ) {
                Text(commaChar, color = palette.keyText, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Key 3: Wide Spacebar with swipe-to-move-cursor, double-space period, and long-press language switch
        Box(
            modifier = Modifier
                .weight(if (showPunctuationKeys) 2.25f else 3.45f)
                .height(heightDp.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(spaceBrush)
                .border(0.9.dp, palette.keyBorder, RoundedCornerShape(10.dp))
                .pointerInput(canSwitchLanguage, doubleSpacePeriodEnabled) {
                    detectTapGestures(
                        onTap = {
                            val now = System.currentTimeMillis()
                            if (doubleSpacePeriodEnabled && now - lastSpaceTapMs in 80L..340L) {
                                lastSpaceTapMs = 0L
                                onDoubleSpacePeriod()
                            } else {
                                lastSpaceTapMs = now
                                onSpace()
                            }
                        },
                        onLongPress = { if (canSwitchLanguage) onToggleLanguage() }
                    )
                }
                .pointerInput(cursorStepPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { spaceDragAccumulator = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            spaceDragAccumulator += dragAmount
                            while (spaceDragAccumulator >= cursorStepPx) {
                                spaceDragAccumulator -= cursorStepPx
                                onCursorRight()
                                onScrubTick()
                            }
                            while (spaceDragAccumulator <= -cursorStepPx) {
                                spaceDragAccumulator += cursorStepPx
                                onCursorLeft()
                                onScrubTick()
                            }
                        }
                    )
                }
                .testTag("key_space")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "حرکت مکان‌نما به چپ",
                tint = palette.keyText.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
                    .size(18.dp)
            )
            Text(
                text = if (mode == KeyboardMode.ENGLISH) "English" else "فارسی",
                color = palette.keyText,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.Center)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "حرکت مکان‌نما به راست",
                tint = palette.keyText.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
                    .size(18.dp)
            )
        }

        // Optional quick period (.) with long-press punctuation popup
        if (showPunctuationKeys) {
            LetterKey(
                label = ".",
                output = ".",
                hint = null,
                alternates = KeyboardLayouts.periodAlternates,
                palette = palette,
                heightDp = heightDp,
                fontSizeSp = 19f,
                fontWeight = FontWeight.Bold,
                showPreview = false,
                previewText = ".",
                modifier = Modifier
                    .weight(0.68f)
                    .testTag("key_quick_period"),
                onCommit = onCommitPunctuation
            )
        }

        // Key 4: Dynamic Enter / Search / Send / Done / Next
        val enterHighlighted = imeAction == EditorInfo.IME_ACTION_SEARCH ||
            imeAction == EditorInfo.IME_ACTION_SEND ||
            imeAction == EditorInfo.IME_ACTION_GO ||
            imeAction == EditorInfo.IME_ACTION_DONE
        FrostedKeySurface(
            palette = palette,
            heightDp = heightDp,
            highlighted = enterHighlighted,
            modifier = Modifier
                .weight(1.1f)
                .testTag("key_enter"),
            onClick = onEnter
        ) {
            Icon(
                imageVector = enterIcon,
                contentDescription = enterDesc,
                tint = if (enterHighlighted) palette.onAccent else palette.keyText,
                modifier = Modifier.size(22.dp)
            )
        }

        // Key 5: Repeatable Backspace (tap + accelerating hold + swipe-left word delete)
        Box(
            modifier = Modifier
                .weight(1.1f)
                .height(heightDp.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (backspacePressed) {
                        Brush.verticalGradient(listOf(palette.keyPressedBackground, palette.keyPressedBackground))
                    } else {
                        Brush.verticalGradient(listOf(palette.specialTopSheen, palette.specialBottomSheen))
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
                                delay(360L)
                                var count = 0
                                while (true) {
                                    if (count > 12) {
                                        onDeleteWord()
                                        delay(140L)
                                    } else {
                                        onBackspace()
                                        delay(if (count > 5) 45L else 70L)
                                    }
                                    count++
                                }
                            }
                            tryAwaitRelease()
                            repeatJob?.cancel()
                            backspacePressed = false
                        }
                    )
                }
                .pointerInput(wordDeleteStepPx) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            repeatJob?.cancel()
                            backspaceDragAccumulator = 0f
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            backspaceDragAccumulator += dragAmount
                            if (backspaceDragAccumulator <= -wordDeleteStepPx) {
                                backspaceDragAccumulator = 0f
                                onDeleteWord()
                                onScrubTick()
                            }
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
                modifier = Modifier.size(21.dp)
            )
        }
    }
}
