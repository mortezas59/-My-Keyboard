package com.example.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/**
 * Approved extra tools ONLY:
 * Translate, One-handed, Floating, Split, Emojis, Keyboard size, Theme, Half-space, Undo, Redo.
 */
@Composable
fun MoreToolsPanel(
    palette: KeyboardPalette,
    heightDp: Int,
    layoutMode: KeyboardLayoutMode,
    canUndo: Boolean,
    canRedo: Boolean,
    onTranslate: () -> Unit,
    onToggleOneHanded: () -> Unit,
    onToggleFloating: () -> Unit,
    onToggleSplit: () -> Unit,
    onOpenEmojis: () -> Unit,
    onCycleSize: () -> Unit,
    onCycleTheme: () -> Unit,
    onHalfSpace: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    modifier: Modifier = Modifier
) {
    data class ToolTile(
        val icon: ImageVector,
        val label: String,
        val active: Boolean = false,
        val enabled: Boolean = true,
        val testTag: String,
        val onClick: () -> Unit
    )

    val tiles = listOf(
        ToolTile(Icons.Default.Translate, "ترجمه", testTag = "more_translate", onClick = onTranslate),
        ToolTile(
            Icons.Default.PhoneAndroid,
            "یک‌دستی",
            active = layoutMode == KeyboardLayoutMode.ONE_HANDED_RIGHT || layoutMode == KeyboardLayoutMode.ONE_HANDED_LEFT,
            testTag = "more_one_handed",
            onClick = onToggleOneHanded
        ),
        ToolTile(
            Icons.Default.PictureInPictureAlt,
            "شناور",
            active = layoutMode == KeyboardLayoutMode.FLOATING,
            testTag = "more_floating",
            onClick = onToggleFloating
        ),
        ToolTile(
            Icons.Default.ViewAgenda,
            "دوتکه",
            active = layoutMode == KeyboardLayoutMode.SPLIT,
            testTag = "more_split",
            onClick = onToggleSplit
        ),
        ToolTile(Icons.Default.SentimentSatisfiedAlt, "ایموجی", testTag = "more_emojis", onClick = onOpenEmojis),
        ToolTile(Icons.Default.AspectRatio, "اندازه", testTag = "more_size", onClick = onCycleSize),
        ToolTile(Icons.Default.Palette, "تم", testTag = "more_theme", onClick = onCycleTheme),
        ToolTile(Icons.Default.SpaceBar, "نیم‌فاصله", testTag = "more_half_space", onClick = onHalfSpace),
        ToolTile(Icons.AutoMirrored.Filled.Undo, "واگرد", enabled = canUndo, testTag = "more_undo", onClick = onUndo),
        ToolTile(Icons.AutoMirrored.Filled.Redo, "ازنو", enabled = canRedo, testTag = "more_redo", onClick = onRedo)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(tiles) { tile ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = tile.enabled, onClick = tile.onClick)
                        .padding(vertical = 4.dp)
                        .testTag(tile.testTag)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    tile.active -> palette.accent
                                    tile.enabled -> palette.keyBackground
                                    else -> palette.keyBackground.copy(alpha = 0.45f)
                                }
                            )
                            .border(0.75.dp, palette.keyBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tile.icon,
                            contentDescription = tile.label,
                            tint = when {
                                tile.active -> palette.onAccent
                                tile.enabled -> palette.specialKeyText
                                else -> palette.keyHintText.copy(alpha = 0.5f)
                            },
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Text(
                        text = tile.label,
                        color = if (tile.enabled) palette.keyText else palette.keyHintText,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun CursorControlPanel(
    palette: KeyboardPalette,
    heightDp: Int,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onSelectAll: () -> Unit,
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1.3f)
                .fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onMoveUp,
                    shape = CircleShape,
                    color = palette.keyBackground,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.KeyboardArrowUp, "بالا", tint = palette.keyText)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                    Surface(
                        onClick = onMoveLeft,
                        shape = CircleShape,
                        color = palette.keyBackground,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "چپ", tint = palette.keyText)
                        }
                    }
                    Surface(
                        onClick = onMoveRight,
                        shape = CircleShape,
                        color = palette.keyBackground,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "راست", tint = palette.keyText)
                        }
                    }
                }
                Surface(
                    onClick = onMoveDown,
                    shape = CircleShape,
                    color = palette.keyBackground,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.KeyboardArrowDown, "پایین", tint = palette.keyText)
                    }
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CursorActionChip(palette, Icons.Default.SelectAll, "انتخاب همه", onSelectAll)
            CursorActionChip(palette, Icons.Default.ContentCopy, "کپی متن", onCopy)
            CursorActionChip(palette, Icons.Default.ContentPaste, "چسباندن", onPaste)
        }
    }
}

@Composable
private fun CursorActionChip(
    palette: KeyboardPalette,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = palette.keyBackground,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .border(0.75.dp, palette.keyBorder, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, label, tint = palette.accent, modifier = Modifier.size(18.dp))
            Text(label, color = palette.keyText, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/**
 * Upgraded inline translator:
 * - Translates live selected text / clipboard snippet using PersianTranslator (glossary + cloud API).
 * - Supports bidirectional direction toggle (FA→EN / EN→FA).
 * - Shows quick everyday phrase cards for instant one-tap insertion even offline.
 */
@Composable
fun TranslateInlinePanel(
    palette: KeyboardPalette,
    heightDp: Int,
    onGetTranslateSourceText: () -> String,
    onInsertPhrase: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var faToEn by remember { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<TranslationResult?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                onClick = { faToEn = !faToEn },
                shape = RoundedCornerShape(10.dp),
                color = palette.keyBackground,
                modifier = Modifier
                    .border(0.75.dp, palette.keyBorder, RoundedCornerShape(10.dp))
                    .testTag("translate_swap_dir")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(if (faToEn) "فارسی" else "انگلیسی", color = palette.keyText, style = MaterialTheme.typography.labelMedium)
                    Icon(Icons.Default.SwapHoriz, "تعویض جهت", tint = palette.accent, modifier = Modifier.size(16.dp))
                    Text(if (faToEn) "انگلیسی" else "فارسی", color = palette.keyText, style = MaterialTheme.typography.labelMedium)
                }
            }

            Surface(
                onClick = {
                    val src = onGetTranslateSourceText().trim()
                    if (src.isEmpty()) {
                        result = TranslationResult("", "", false, "متنی در کادر یا کلیپ‌بورد انتخاب نشده است.")
                    } else {
                        isLoading = true
                        scope.launch {
                            result = PersianTranslator.translate(src, faToEn = faToEn)
                            isLoading = false
                        }
                    }
                },
                shape = RoundedCornerShape(10.dp),
                color = palette.accent,
                modifier = Modifier.testTag("translate_selection_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = palette.onAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        Icon(Icons.Default.Translate, null, tint = palette.onAccent, modifier = Modifier.size(15.dp))
                    }
                    Text(
                        text = "ترجمه متن / کلیپ‌بورد",
                        color = palette.onAccent,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        val currentResult = result
        if (currentResult != null) {
            Surface(
                onClick = {
                    if (currentResult.translatedText.isNotEmpty()) {
                        onInsertPhrase(currentResult.translatedText)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                color = palette.keyBackground,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentResult.errorMessage ?: currentResult.translatedText,
                            color = if (currentResult.errorMessage != null) palette.keyHintText else palette.keyText,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (currentResult.errorMessage == null) {
                            Text(
                                text = if (currentResult.isFromCloud) "ترجمه آنلاین • برای درج لمس کنید" else "واژه‌نامه آفلاین • برای درج لمس کنید",
                                color = palette.accent,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(PersianTranslator.quickPairs) { (fa, en) ->
                val primary = if (faToEn) en else fa
                val secondary = if (faToEn) fa else en
                Surface(
                    onClick = { onInsertPhrase(primary) },
                    shape = RoundedCornerShape(10.dp),
                    color = palette.keyBackground,
                    modifier = Modifier.border(0.75.dp, palette.keyBorder, RoundedCornerShape(10.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(secondary, color = palette.keyHintText, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            primary,
                            color = palette.keyText,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmojiDrawerPanel(
    palette: KeyboardPalette,
    heightDp: Int,
    onEmojiClick: (String) -> Unit,
    onBackspace: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableIntStateOf(0) }
    val categories = KeyboardLayouts.emojiCategories

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                onClick = onClose,
                shape = RoundedCornerShape(10.dp),
                color = palette.accent,
                modifier = Modifier.testTag("emoji_back_to_keys")
            ) {
                Text(
                    text = "اب",
                    color = palette.onAccent,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                categories.forEachIndexed { idx, cat ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selectedCategory == idx) palette.keyBackground else palette.backgroundStart
                            )
                            .clickable { selectedCategory = idx }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(cat.icon, fontSize = 18.sp)
                    }
                }
            }
            IconButton(onClick = onBackspace) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "پاک کردن",
                    tint = palette.specialKeyText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 44.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(categories[selectedCategory].emojis) { emoji ->
                Box(
                    modifier = Modifier
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onEmojiClick(emoji) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(emoji, fontSize = 24.sp)
                }
            }
        }
    }
}

/**
 * Upgraded Clipboard drawer with Pin/Unpin support and Clear-all-unpinned action.
 */
@Composable
fun ClipboardDrawerPanel(
    palette: KeyboardPalette,
    heightDp: Int,
    items: List<String>,
    pinnedItems: List<String>,
    onPaste: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onDelete: (String) -> Unit,
    onClearUnpinned: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ContentPaste, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("کلیپ‌بورد", color = palette.keyText, style = MaterialTheme.typography.titleMedium)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (items.any { it !in pinnedItems }) {
                    IconButton(
                        onClick = onClearUnpinned,
                        modifier = Modifier.testTag("clipboard_clear_unpinned")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "پاک کردن موارد سنجاق‌نشده",
                            tint = palette.keyHintText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Surface(
                    onClick = onClose,
                    shape = RoundedCornerShape(10.dp),
                    color = palette.accent
                ) {
                    Text(
                        text = "بازگشت",
                        color = palette.onAccent,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.keyBackground.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                Text("کلیپ‌بورد خالی است", color = palette.keyHintText, style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items, key = { it }) { snippet ->
                    val isPinned = snippet in pinnedItems
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.keyBackground)
                            .border(
                                width = if (isPinned) 1.dp else 0.75.dp,
                                color = if (isPinned) palette.accent else palette.keyBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onPaste(snippet) }
                            .padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = snippet,
                            color = palette.keyText,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onTogglePin(snippet) }) {
                            Icon(
                                imageVector = if (isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (isPinned) "برداشتن سنجاق" else "سنجاق کردن",
                                tint = if (isPinned) palette.accent else palette.keyHintText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = { onDelete(snippet) }) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "حذف",
                                tint = palette.keyHintText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
