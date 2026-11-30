package com.example.keyboard.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyboard.model.KeyboardMode
import com.example.model.AutoTextEntry
import com.example.model.KeyboardSettings
import com.example.model.ThemeColorPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun SuggestionBar(
    theme: ThemeColorPalette,
    currentMode: KeyboardMode,
    layoutMode: String,
    suggestions: List<String>,
    matchedAutoText: AutoTextEntry?,
    gestureDeleteHint: String?,
    onSuggestionClick: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onToggleMode: (KeyboardMode) -> Unit,
    onChangeLayoutMode: (String) -> Unit
) {
    var showLayoutQuickStrip by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(theme.suggestionBgColor))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Quick Toolbar Icons
            ToolbarIconButton(
                isActive = currentMode == KeyboardMode.EMOJI,
                theme = theme,
                testTag = "bar_emoji_btn",
                onClick = {
                    showLayoutQuickStrip = false
                    onToggleMode(if (currentMode == KeyboardMode.EMOJI) KeyboardMode.TEXT else KeyboardMode.EMOJI)
                }
            ) {
                Text("😀", fontSize = 15.sp)
            }

            ToolbarIconButton(
                isActive = currentMode == KeyboardMode.CLIPBOARD,
                theme = theme,
                testTag = "bar_clipboard_btn",
                onClick = {
                    showLayoutQuickStrip = false
                    onToggleMode(if (currentMode == KeyboardMode.CLIPBOARD) KeyboardMode.TEXT else KeyboardMode.CLIPBOARD)
                }
            ) {
                Icon(
                    imageVector = Icons.Default.ContentPaste,
                    contentDescription = "Clipboard Manager",
                    tint = if (currentMode == KeyboardMode.CLIPBOARD) Color(theme.accentColor) else Color(theme.keySubTextColor),
                    modifier = Modifier.size(17.dp)
                )
            }

            ToolbarIconButton(
                isActive = currentMode == KeyboardMode.EDITING,
                theme = theme,
                testTag = "bar_editing_btn",
                onClick = {
                    showLayoutQuickStrip = false
                    onToggleMode(if (currentMode == KeyboardMode.EDITING) KeyboardMode.TEXT else KeyboardMode.EDITING)
                }
            ) {
                Icon(
                    imageVector = Icons.Default.OpenWith,
                    contentDescription = "Panel Edit Teks",
                    tint = if (currentMode == KeyboardMode.EDITING) Color(theme.accentColor) else Color(theme.keySubTextColor),
                    modifier = Modifier.size(17.dp)
                )
            }

            ToolbarIconButton(
                isActive = showLayoutQuickStrip || layoutMode != KeyboardSettings.LAYOUT_NORMAL,
                theme = theme,
                testTag = "bar_layout_btn",
                onClick = { showLayoutQuickStrip = !showLayoutQuickStrip }
            ) {
                Icon(
                    imageVector = Icons.Default.PictureInPictureAlt,
                    contentDescription = "Mode Tata Letak",
                    tint = if (showLayoutQuickStrip || layoutMode != KeyboardSettings.LAYOUT_NORMAL) Color(theme.accentColor) else Color(theme.keySubTextColor),
                    modifier = Modifier.size(17.dp)
                )
            }

            ToolbarIconButton(
                isActive = false,
                theme = theme,
                testTag = "bar_settings_btn",
                onClick = onOpenSettings
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Pengaturan",
                    tint = Color(theme.keySubTextColor),
                    modifier = Modifier.size(17.dp)
                )
            }

            VerticalDivider(
                modifier = Modifier
                    .height(20.dp)
                    .padding(horizontal = 3.dp),
                color = Color(theme.keySubTextColor).copy(alpha = 0.3f)
            )

            // Gesture delete live badge OR suggestion scrollable strip
            if (!gestureDeleteHint.isNullOrBlank()) {
                Surface(
                    color = Color(theme.accentColor).copy(alpha = 0.2f),
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(theme.accentColor)),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = gestureDeleteHint,
                        color = Color(theme.accentColor),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (matchedAutoText != null) {
                        Surface(
                            color = Color(theme.accentColor).copy(alpha = 0.2f),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(theme.accentColor)),
                            modifier = Modifier
                                .clickable { onSuggestionClick(matchedAutoText.replacement) }
                                .padding(vertical = 2.dp)
                                .testTag("autotext_suggestion_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "⚡ ${matchedAutoText.shortcut} →",
                                    color = Color(theme.accentColor),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = matchedAutoText.replacement,
                                    color = Color(theme.keyTextColor),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    suggestions.forEach { word ->
                        Surface(
                            color = Color(theme.keyBackgroundColor),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .clickable { onSuggestionClick(word) }
                                .padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = word,
                                color = Color(theme.suggestionTextColor),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Quick ergonomic layout mode switcher strip
        AnimatedVisibility(visible = showLayoutQuickStrip) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(theme.keyAltBackgroundColor))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LayoutQuickChip(
                    label = "Penuh",
                    selected = layoutMode == KeyboardSettings.LAYOUT_NORMAL,
                    theme = theme,
                    onClick = {
                        onChangeLayoutMode(KeyboardSettings.LAYOUT_NORMAL)
                        showLayoutQuickStrip = false
                    }
                )
                LayoutQuickChip(
                    label = "1-Tangan Kiri",
                    selected = layoutMode == KeyboardSettings.LAYOUT_ONE_HANDED_LEFT,
                    theme = theme,
                    onClick = {
                        onChangeLayoutMode(KeyboardSettings.LAYOUT_ONE_HANDED_LEFT)
                        showLayoutQuickStrip = false
                    }
                )
                LayoutQuickChip(
                    label = "1-Tangan Kanan",
                    selected = layoutMode == KeyboardSettings.LAYOUT_ONE_HANDED_RIGHT,
                    theme = theme,
                    onClick = {
                        onChangeLayoutMode(KeyboardSettings.LAYOUT_ONE_HANDED_RIGHT)
                        showLayoutQuickStrip = false
                    }
                )
                LayoutQuickChip(
                    label = "Mengambang",
                    selected = layoutMode == KeyboardSettings.LAYOUT_FLOATING,
                    theme = theme,
                    onClick = {
                        onChangeLayoutMode(KeyboardSettings.LAYOUT_FLOATING)
                        showLayoutQuickStrip = false
                    }
                )
            }
        }
    }
}

@Composable
private fun ToolbarIconButton(
    isActive: Boolean,
    theme: ThemeColorPalette,
    testTag: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(31.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isActive) Color(theme.accentColor).copy(alpha = 0.18f) else Color.Transparent)
            .clickable { onClick() }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun LayoutQuickChip(
    label: String,
    selected: Boolean,
    theme: ThemeColorPalette,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) Color(theme.accentColor) else Color(theme.keyBackgroundColor),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            color = if (selected) Color(theme.accentTextColor) else Color(theme.keyTextColor),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun NumberRow(
    theme: ThemeColorPalette,
    showKeyBorders: Boolean,
    keyAlpha: Float,
    cornerRadius: Dp,
    keyHeight: Dp,
    onKeyPress: (String) -> Unit
) {
    val numbers = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 3.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        numbers.forEach { num ->
            KeyButton(
                text = num,
                modifier = Modifier.weight(1f),
                height = keyHeight,
                backgroundColor = Color(theme.keyAltBackgroundColor).copy(alpha = keyAlpha),
                textColor = Color(theme.keyTextColor),
                cornerRadius = cornerRadius,
                borderColor = if (showKeyBorders) Color(theme.keyBorderColor) else Color.Transparent,
                showBorder = showKeyBorders,
                onClick = { onKeyPress(num) }
            )
        }
    }
}

@Composable
fun KeyButton(
    text: String,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    backgroundColor: Color,
    textColor: Color,
    cornerRadius: Dp,
    borderColor: Color,
    showBorder: Boolean = true,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    var isPressed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .height(height)
            .then(if (showBorder) Modifier.shadow(1.dp, shape) else Modifier)
            .clip(shape)
            .background(if (isPressed) backgroundColor.copy(alpha = 0.55f) else backgroundColor)
            .then(if (showBorder) Modifier.border(1.dp, borderColor, shape) else Modifier)
            .pointerInput(text, currentOnClick, currentOnLongClick) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isPressed = true

                    val longPressJob = if (currentOnLongClick != null) {
                        scope.launch {
                            delay(400L)
                            currentOnLongClick?.invoke()
                        }
                    } else null

                    currentOnClick()

                    val up = waitForUpOrCancellation()
                    longPressJob?.cancel()
                    up?.consume()
                    isPressed = false
                }
            }
            .testTag("key_$text"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun KeyButtonWithSubtext(
    primaryText: String,
    subText: String,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    backgroundColor: Color,
    textColor: Color,
    subTextColor: Color,
    cornerRadius: Dp,
    borderColor: Color,
    showBorder: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .height(height)
            .then(if (showBorder) Modifier.shadow(1.dp, shape) else Modifier)
            .clip(shape)
            .background(if (isPressed) backgroundColor.copy(alpha = 0.55f) else backgroundColor)
            .then(if (showBorder) Modifier.border(1.dp, borderColor, shape) else Modifier)
            .pointerInput(primaryText, currentOnClick, currentOnLongClick) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isPressed = true

                    val longPressJob = scope.launch {
                        delay(350L)
                        currentOnLongClick()
                    }

                    currentOnClick()

                    val up = waitForUpOrCancellation()
                    longPressJob.cancel()
                    up?.consume()
                    isPressed = false
                }
            }
            .testTag("key_$primaryText"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = subText,
            color = subTextColor,
            fontSize = 9.sp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 2.dp, end = 4.dp)
        )

        Text(
            text = primaryText,
            color = textColor,
            fontSize = 19.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun KeyIconButton(
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    backgroundColor: Color,
    cornerRadius: Dp,
    borderColor: Color,
    showBorder: Boolean = true,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val currentOnClick by rememberUpdatedState(onClick)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .height(height)
            .then(if (showBorder) Modifier.shadow(1.dp, shape) else Modifier)
            .clip(shape)
            .background(if (isPressed) backgroundColor.copy(alpha = 0.55f) else backgroundColor)
            .then(if (showBorder) Modifier.border(1.dp, borderColor, shape) else Modifier)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isPressed = true
                    currentOnClick()
                    val up = waitForUpOrCancellation()
                    up?.consume()
                    isPressed = false
                }
            },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun CursorControlSpaceBar(
    theme: ThemeColorPalette,
    showKeyBorders: Boolean,
    keyAlpha: Float,
    cornerRadius: Dp,
    keyHeight: Dp,
    modifier: Modifier = Modifier,
    onSpace: () -> Unit,
    onMoveCursor: (Int) -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    var isScrubbingCursor by remember { mutableStateOf(false) }
    val currentOnSpace by rememberUpdatedState(onSpace)
    val currentOnMoveCursor by rememberUpdatedState(onMoveCursor)
    val density = LocalDensity.current
    val shape = RoundedCornerShape(cornerRadius)
    val bgColor = Color(theme.keyBackgroundColor).copy(alpha = keyAlpha)

    Box(
        modifier = modifier
            .height(keyHeight)
            .then(if (showKeyBorders) Modifier.shadow(1.dp, shape) else Modifier)
            .clip(shape)
            .background(
                when {
                    isScrubbingCursor -> Color(theme.accentColor).copy(alpha = 0.25f)
                    isPressed -> bgColor.copy(alpha = 0.55f)
                    else -> bgColor
                }
            )
            .then(
                if (showKeyBorders || isScrubbingCursor) {
                    Modifier.border(
                        width = if (isScrubbingCursor) 1.2.dp else 1.dp,
                        color = if (isScrubbingCursor) Color(theme.accentColor) else Color(theme.keyBorderColor),
                        shape = shape
                    )
                } else Modifier
            )
            .pointerInput(density) {
                val slopPx = with(density) { 14.dp.toPx() }
                val stepPx = with(density) { 11.dp.toPx() }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isPressed = true
                    isScrubbingCursor = false

                    val startX = down.position.x
                    var lastStepX = startX
                    var movedCursor = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) {
                            change?.consume()
                            break
                        }

                        val dxFromStart = change.position.x - startX
                        if (!isScrubbingCursor && abs(dxFromStart) > slopPx) {
                            isScrubbingCursor = true
                            movedCursor = true
                            lastStepX = change.position.x
                        }

                        if (isScrubbingCursor) {
                            change.consume()
                            var delta = change.position.x - lastStepX
                            while (delta >= stepPx) {
                                currentOnMoveCursor(1)
                                lastStepX += stepPx
                                delta -= stepPx
                            }
                            while (delta <= -stepPx) {
                                currentOnMoveCursor(-1)
                                lastStepX -= stepPx
                                delta += stepPx
                            }
                        }
                    }

                    if (!movedCursor) {
                        currentOnSpace()
                    }
                    isScrubbingCursor = false
                    isPressed = false
                }
            }
            .testTag("space_bar_key"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isScrubbingCursor) "◀   Geser Kursor   ▶" else "Smart Keyboard Pro",
            fontSize = 11.sp,
            color = if (isScrubbingCursor) Color(theme.accentColor) else Color(theme.keySubTextColor),
            fontWeight = if (isScrubbingCursor) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
fun GestureBackspaceKeyButton(
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    backgroundColor: Color,
    accentColor: Color,
    cornerRadius: Dp,
    borderColor: Color,
    showBorder: Boolean = true,
    onBackspace: () -> Unit,
    onGestureDeleteStart: () -> Unit = {},
    onGestureDeleteUpdate: (wordSteps: Int, isSentenceMode: Boolean) -> Unit = { _, _ -> },
    onGestureDeleteCommit: (wordSteps: Int, isSentenceMode: Boolean) -> Unit = { _, _ -> },
    onGestureDeleteCancel: () -> Unit = {},
    content: @Composable () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    var isGestureDeleting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentOnBackspace by rememberUpdatedState(onBackspace)
    val currentOnStart by rememberUpdatedState(onGestureDeleteStart)
    val currentOnUpdate by rememberUpdatedState(onGestureDeleteUpdate)
    val currentOnCommit by rememberUpdatedState(onGestureDeleteCommit)
    val currentOnCancel by rememberUpdatedState(onGestureDeleteCancel)

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .height(height)
            .then(if (showBorder) Modifier.shadow(1.dp, shape) else Modifier)
            .clip(shape)
            .background(
                when {
                    isGestureDeleting -> accentColor.copy(alpha = 0.35f)
                    isPressed -> backgroundColor.copy(alpha = 0.55f)
                    else -> backgroundColor
                }
            )
            .then(
                if (showBorder || isGestureDeleting) {
                    Modifier.border(
                        width = if (isGestureDeleting) 1.2.dp else 1.dp,
                        color = if (isGestureDeleting) accentColor else borderColor,
                        shape = shape
                    )
                } else Modifier
            )
            .pointerInput(density) {
                val triggerLeftPx = with(density) { 18.dp.toPx() }
                val stepPx = with(density) { 24.dp.toPx() }
                val sentenceThresholdPx = with(density) { 180.dp.toPx() }

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isPressed = true
                    isGestureDeleting = false

                    val startX = down.position.x
                    var lastWordSteps = -1
                    var lastSentenceMode = false
                    var enteredGestureMode = false

                    var initialDeleteFired = false

                    // Delayed initial backspace or repeat so leftward swipe doesn't eat extra chars
                    val repeatJob = scope.launch {
                        delay(110L)
                        if (!enteredGestureMode && isActive) {
                            initialDeleteFired = true
                            currentOnBackspace()
                            delay(290L)
                            var count = 0
                            while (!enteredGestureMode && isActive) {
                                currentOnBackspace()
                                count++
                                val interval = if (count > 10) 35L else 60L
                                delay(interval)
                            }
                        }
                    }

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) {
                            change?.consume()
                            break
                        }

                        val dragLeftPx = startX - change.position.x
                        if (!enteredGestureMode && dragLeftPx >= triggerLeftPx) {
                            enteredGestureMode = true
                            isGestureDeleting = true
                            repeatJob.cancel()
                            currentOnStart()
                        }

                        if (enteredGestureMode) {
                            change.consume()
                            val isSentence = dragLeftPx >= sentenceThresholdPx
                            val words = if (dragLeftPx <= with(density) { 8.dp.toPx() }) {
                                0
                            } else {
                                (((dragLeftPx - triggerLeftPx) / stepPx).toInt() + 1).coerceAtLeast(1)
                            }
                            if (words != lastWordSteps || isSentence != lastSentenceMode) {
                                lastWordSteps = words
                                lastSentenceMode = isSentence
                                currentOnUpdate(words, isSentence)
                            }
                        }
                    }

                    repeatJob.cancel()
                    if (enteredGestureMode) {
                        val finalWords = lastWordSteps.coerceAtLeast(0)
                        if (finalWords > 0 || lastSentenceMode) {
                            currentOnCommit(finalWords, lastSentenceMode)
                        } else {
                            currentOnCancel()
                        }
                    } else if (!initialDeleteFired) {
                        currentOnBackspace()
                    }

                    isGestureDeleting = false
                    isPressed = false
                }
            }
            .testTag("key_backspace"),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
