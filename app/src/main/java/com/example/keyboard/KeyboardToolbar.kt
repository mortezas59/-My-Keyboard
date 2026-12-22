package com.example.keyboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Seamless drag handle shown only when Floating mode is active,
 * letting the user reposition the floating keyboard anywhere on screen.
 */
@Composable
fun FloatingDragHandleBar(
    palette: KeyboardPalette,
    onDragDelta: (dx: Float, dy: Float) -> Unit,
    onResetPosition: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .background(palette.toolbarBackground)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDragDelta(dragAmount.x, dragAmount.y)
                }
            }
            .clickable(onClick = onResetPosition)
            .testTag("floating_drag_handle"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.DragHandle,
                contentDescription = "جابه‌جایی کیبورد شناور",
                tint = palette.toolbarIcon.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp)
            )
            Box(
                modifier = Modifier
                    .width(34.dp)
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(palette.toolbarIcon.copy(alpha = 0.25f))
            )
        }
    }
}

/**
 * Exact screenshot-faithful scrollable toolbar fused directly onto the key rows (ZERO gap).
 * Uses full 48.dp touch targets while keeping the crisp circular pill visual aesthetic,
 * and pulls colors strictly from [KeyboardPalette] so every theme looks cohesive.
 */
@Composable
fun ScrollableKeyboardToolbar(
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
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(palette.toolbarBackground)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ToolbarPillButton(Icons.Outlined.Settings, "تنظیمات", palette, false, true, "tb_settings", onOpenSettings)
            ToolbarPillButton(Icons.Default.Mic, "تایپ صوتی", palette, false, true, "tb_mic", onToggleVoice)
            ToolbarPillButton(Icons.Default.OpenWith, "کنترل مکان‌نما", palette, activePanel == KeyboardPanel.CURSOR_PAD, true, "tb_cursor", onToggleCursor)
            ToolbarPillButton(Icons.Outlined.ContentPaste, "کلیپ‌بورد", palette, activePanel == KeyboardPanel.CLIPBOARD, true, "tb_clipboard", onToggleClipboard)
            ToolbarPillButton(Icons.Default.Translate, "ترجمه", palette, activePanel == KeyboardPanel.TRANSLATE, true, "tb_translate", onToggleTranslate)

            // Exact plain ••• button with tiny purple badge dot (full 48.dp touch target)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleMore)
                    .testTag("tb_more"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (activePanel == KeyboardPanel.MORE_TOOLS) palette.accent else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = "ابزارهای بیشتر",
                        tint = if (activePanel == KeyboardPanel.MORE_TOOLS) palette.onAccent else palette.toolbarIcon,
                        modifier = Modifier.size(22.dp)
                    )
                    if (activePanel != KeyboardPanel.MORE_TOOLS) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 5.dp, end = 4.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFB46CF5))
                        )
                    }
                }
            }

            // Sliding horizontally reveals the remaining icon-only tools
            ToolbarPillButton(Icons.AutoMirrored.Filled.Undo, "واگرد", palette, false, canUndo, "tb_undo", onUndo)
            ToolbarPillButton(Icons.AutoMirrored.Filled.Redo, "ازنو", palette, false, canRedo, "tb_redo", onRedo)
            ToolbarPillButton(Icons.Default.SpaceBar, "نیم‌فاصله", palette, false, true, "tb_half_space", onHalfSpace)
            ToolbarPillButton(Icons.Default.SentimentSatisfiedAlt, "ایموجی", palette, activePanel == KeyboardPanel.EMOJI, true, "tb_emoji", onToggleEmoji)
            ToolbarPillButton(Icons.Default.Palette, "تم", palette, false, true, "tb_theme", onCycleTheme)
            ToolbarPillButton(Icons.Default.AspectRatio, "اندازه", palette, false, true, "tb_size", onCycleSize)
            ToolbarPillButton(
                Icons.Default.PhoneAndroid,
                "یک‌دستی",
                palette,
                layoutMode == KeyboardLayoutMode.ONE_HANDED_RIGHT || layoutMode == KeyboardLayoutMode.ONE_HANDED_LEFT,
                true,
                "tb_one_handed",
                onToggleOneHanded
            )
            ToolbarPillButton(Icons.Default.PictureInPictureAlt, "شناور", palette, layoutMode == KeyboardLayoutMode.FLOATING, true, "tb_floating", onToggleFloating)
            ToolbarPillButton(Icons.Default.ViewAgenda, "دوتکه", palette, layoutMode == KeyboardLayoutMode.SPLIT, true, "tb_split", onToggleSplit)
        }
    }
}

@Composable
private fun ToolbarPillButton(
    icon: ImageVector,
    contentDescription: String,
    palette: KeyboardPalette,
    active: Boolean,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    // Full 48.dp interactive hit target wrapping the crisp 38.dp circular visual pill
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    when {
                        active -> palette.accent
                        enabled -> palette.toolbarPillBackground
                        else -> palette.toolbarPillBackground.copy(alpha = 0.45f)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = when {
                    active -> palette.onAccent
                    enabled -> palette.toolbarIcon
                    else -> palette.toolbarIcon.copy(alpha = 0.35f)
                },
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Live Persian word suggestion strip seamlessly attached below the toolbar
 * when suggestions are enabled and matches are available.
 */
@Composable
fun WordSuggestionStrip(
    palette: KeyboardPalette,
    suggestions: List<String>,
    onPickSuggestion: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = suggestions.isNotEmpty()) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .background(palette.toolbarBackground.copy(alpha = 0.92f))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                suggestions.forEachIndexed { idx, word ->
                    if (idx > 0) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(16.dp)
                                .background(palette.keyBorder.copy(alpha = 0.7f))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onPickSuggestion(word) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("suggestion_chip_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = word,
                            color = if (idx == 0) palette.accent else palette.toolbarIcon,
                            fontSize = 13.5.sp,
                            fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact status/error strip shown below the toolbar when voice stops with an error,
 * including a one-tap Retry button.
 */
@Composable
fun VoiceStatusRetryStrip(
    palette: KeyboardPalette,
    message: String?,
    canRetry: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(visible = !message.isNullOrBlank()) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.toolbarBackground.copy(alpha = 0.96f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = message.orEmpty(),
                    color = palette.toolbarIcon,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onDismiss)
                )
                if (canRetry) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        onClick = onRetry,
                        shape = RoundedCornerShape(10.dp),
                        color = palette.accent,
                        modifier = Modifier.testTag("voice_retry_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "تلاش مجدد",
                                tint = palette.onAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "دوباره",
                                color = palette.onAccent,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
