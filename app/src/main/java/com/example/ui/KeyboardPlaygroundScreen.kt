package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyboard.KeyboardLayoutMode
import com.example.keyboard.KeyboardSettings
import com.example.keyboard.PersianKeyboardView
import com.example.keyboard.VoiceUiState

@Composable
fun KeyboardPlaygroundScreen(
    noteText: String,
    composingVoiceText: String,
    settings: KeyboardSettings,
    voiceState: VoiceUiState,
    canUndo: Boolean,
    canRedo: Boolean,
    bannerFeedback: String?,
    onBack: () -> Unit,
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
    onShare: () -> Unit,
    onClear: () -> Unit,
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
    val fullVisibleText = if (composingVoiceText.isNotEmpty()) {
        val sep = if (noteText.isNotEmpty() && !noteText.last().isWhitespace()) " " else ""
        noteText + sep + composingVoiceText
    } else {
        noteText
    }
    val wordCount = if (fullVisibleText.isBlank()) 0 else fullVisibleText.trim().split(Regex("\\s+")).size

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(palette.noteCanvasTop, palette.noteCanvasBottom))
            )
    ) {
        // Minimal clean top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = palette.keyBackground.copy(alpha = 0.85f),
                    modifier = Modifier.testTag("playground_back_button")
                ) {
                    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "بازگشت به تنظیمات",
                            tint = palette.noteTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "تست زنده My Keyboard",
                        color = palette.noteTextColor,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "تم: ${settings.themeId.titleFa} • ${settings.layoutMode.titleFa}",
                        color = palette.noteTextColor.copy(alpha = 0.68f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.keyBackground.copy(alpha = 0.72f),
                modifier = Modifier.border(0.75.dp, palette.keyBorder, RoundedCornerShape(14.dp))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onCopy, modifier = Modifier.testTag("note_copy_button")) {
                        Icon(Icons.Default.ContentCopy, "کپی متن", tint = palette.noteTextColor, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = onShare, modifier = Modifier.testTag("note_share_button")) {
                        Icon(Icons.Default.Share, "اشتراک‌گذاری", tint = palette.noteTextColor, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = onClear, modifier = Modifier.testTag("note_clear_button")) {
                        Icon(Icons.Default.DeleteSweep, "پاک کردن", tint = palette.noteTextColor.copy(alpha = 0.78f), modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // Target note field — live spoken Persian text streams RIGHT HERE (NOT inside the glowing bar!)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                if (fullVisibleText.isEmpty()) {
                    Text(
                        text = "با کیبورد پایین تایپ کنید یا آیکون میکروفون را بزنید تا متن زنده همین‌جا نوشته شود…",
                        color = palette.noteTextColor.copy(alpha = 0.48f),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Normal, lineHeight = 32.sp),
                        textAlign = TextAlign.Start,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                } else {
                    Text(
                        text = buildAnnotatedString {
                            append(noteText)
                            if (composingVoiceText.isNotEmpty()) {
                                if (noteText.isNotEmpty() && !noteText.last().isWhitespace()) append(" ")
                                withStyle(
                                    SpanStyle(
                                        color = palette.accent,
                                        textDecoration = TextDecoration.Underline
                                    )
                                ) {
                                    append(composingVoiceText)
                                }
                            }
                            withStyle(SpanStyle(color = palette.accent)) {
                                append("▏")
                            }
                        },
                        color = palette.noteTextColor,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 38.sp
                        ),
                        textAlign = TextAlign.Start,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .testTag("note_display_text")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedVisibility(visible = !bannerFeedback.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.accent,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = bannerFeedback.orEmpty(),
                                color = palette.onAccent,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.keyBackground.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = "$wordCount کلمه • ${fullVisibleText.length} نویسه",
                                color = palette.noteTextColor.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        if (voiceState.isListening) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.accent.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "در حال درج زنده در کادر متن…",
                                    color = palette.noteTextColor,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Exact pixel-faithful default keyboard docked seamlessly at the bottom
        PersianKeyboardView(
            settings = settings,
            voiceState = voiceState,
            canUndo = canUndo,
            canRedo = canRedo,
            applyNavigationBarInsets = false,
            onCommitText = onCommitText,
            onBackspace = onBackspace,
            onEnter = onEnter,
            onUndo = onUndo,
            onRedo = onRedo,
            onCursorLeft = onCursorLeft,
            onCursorRight = onCursorRight,
            onCursorUp = onCursorUp,
            onCursorDown = onCursorDown,
            onSelectAll = onSelectAll,
            onCopy = onCopy,
            onPaste = onPaste,
            onToggleVoice = onToggleVoice,
            onConfirmVoice = onConfirmVoice,
            onToggleVoiceCollapse = onToggleVoiceCollapse,
            onCancelVoice = onCancelVoice,
            onCycleTheme = onCycleTheme,
            onCycleSize = onCycleSize,
            onSetLayoutMode = onSetLayoutMode,
            onDeleteClipboard = onDeleteClipboard,
            onOpenSettings = onOpenSettings
        )
    }
}
