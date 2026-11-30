package com.example.keyboard.ui

import android.graphics.BitmapFactory
import android.graphics.Rect
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyboard.data.EmojiData
import com.example.keyboard.model.KeyboardMode
import com.example.model.AutoTextEntry
import com.example.model.ClipboardEntry
import com.example.model.KeyboardSettings
import com.example.model.ThemeColorPalette
import java.io.File
import kotlin.math.roundToInt

@Composable
fun SmartKeyboardView(
    settings: KeyboardSettings,
    suggestions: List<String>,
    matchedAutoText: AutoTextEntry?,
    shiftState: ShiftState,
    imeActionLabel: String,
    clipboardItems: List<ClipboardEntry> = emptyList(),
    isEditSelectMode: Boolean = false,
    gestureDeleteHint: String? = null,
    allowFreeFloatingWindow: Boolean = false,
    onKeyPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onSpace: () -> Unit,
    onEnter: () -> Unit,
    onShiftToggle: () -> Unit,
    onSuggestionClick: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onSwitchIme: () -> Unit,
    onMoveCursor: (Int) -> Unit = {},
    onGestureDeleteStart: () -> Unit = {},
    onGestureDeleteUpdate: (wordSteps: Int, isSentenceMode: Boolean) -> Unit = { _, _ -> },
    onGestureDeleteCommit: (wordSteps: Int, isSentenceMode: Boolean) -> Unit = { _, _ -> },
    onGestureDeleteCancel: () -> Unit = {},
    onPasteClipboardItem: (ClipboardEntry) -> Unit = {},
    onToggleClipboardPin: (ClipboardEntry) -> Unit = {},
    onDeleteClipboardItem: (ClipboardEntry) -> Unit = {},
    onClearUnpinnedClipboard: () -> Unit = {},
    onToggleEditSelectMode: () -> Unit = {},
    onEditNavAction: (EditNavAction) -> Unit = {},
    onEditClipAction: (EditClipAction) -> Unit = {},
    onUpdateSettings: (KeyboardSettings) -> Unit = {},
    onFloatingBoundsChanged: (Rect?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val theme = remember(
        settings.themeId,
        settings.customBgColor,
        settings.customBgColorEnd,
        settings.customKeyColor,
        settings.customTextColor,
        settings.customAccentColor,
        settings.customKeyRadiusDp
    ) { settings.resolveTheme() }

    var currentMode by remember { mutableStateOf(KeyboardMode.TEXT) }
    var selectedEmojiCategoryIndex by remember { mutableIntStateOf(0) }
    var symbolsPage by remember { mutableIntStateOf(1) }

    val isFloating = settings.layoutMode == KeyboardSettings.LAYOUT_FLOATING
    val isOneHandedLeft = settings.layoutMode == KeyboardSettings.LAYOUT_ONE_HANDED_LEFT
    val isOneHandedRight = settings.layoutMode == KeyboardSettings.LAYOUT_ONE_HANDED_RIGHT

    val heightScale = settings.keyHeightPercent / 100f
    val effectiveScale = if (isFloating) (heightScale * 0.92f).coerceIn(0.72f, 1.25f) else heightScale
    val baseKeyHeight = (44 * effectiveScale).dp
    val panelHeight = ((if (settings.showNumberRow) 232 else 194) * effectiveScale).dp
    val cornerRadius = theme.keyCornerRadiusDp.dp

    val hasCustomPhoto = settings.customBgImagePath.isNotBlank() && File(settings.customBgImagePath).exists()
    val keyAlpha = if (hasCustomPhoto) settings.customKeyOpacity.coerceIn(0.35f, 1.0f) else 1f

    val keyboardBody: @Composable (Modifier) -> Unit = { bodyModifier ->
        KeyboardSurfaceContainer(
            theme = theme,
            customBgImagePath = settings.customBgImagePath,
            customBgDimAlpha = settings.customBgImageDimAlpha,
            modifier = bodyModifier
        ) {
            SuggestionBar(
                theme = theme,
                currentMode = currentMode,
                layoutMode = settings.layoutMode,
                suggestions = suggestions,
                matchedAutoText = matchedAutoText,
                gestureDeleteHint = gestureDeleteHint,
                onSuggestionClick = onSuggestionClick,
                onOpenSettings = onOpenSettings,
                onToggleMode = { currentMode = it },
                onChangeLayoutMode = { newLayout ->
                    onUpdateSettings(settings.copy(layoutMode = newLayout))
                }
            )

            when (currentMode) {
                KeyboardMode.TEXT -> {
                    if (settings.showNumberRow) {
                        NumberRow(
                            theme = theme,
                            showKeyBorders = settings.showKeyBorders,
                            keyAlpha = keyAlpha,
                            cornerRadius = cornerRadius,
                            keyHeight = (36 * effectiveScale).dp,
                            onKeyPress = onKeyPress
                        )
                    }

                    QwertyRows(
                        theme = theme,
                        showKeyBorders = settings.showKeyBorders,
                        keyAlpha = keyAlpha,
                        shiftState = shiftState,
                        cornerRadius = cornerRadius,
                        keyHeight = baseKeyHeight,
                        onKeyPress = onKeyPress,
                        onBackspace = onBackspace,
                        onShiftToggle = onShiftToggle,
                        onGestureDeleteStart = onGestureDeleteStart,
                        onGestureDeleteUpdate = onGestureDeleteUpdate,
                        onGestureDeleteCommit = onGestureDeleteCommit,
                        onGestureDeleteCancel = onGestureDeleteCancel
                    )

                    BottomRow(
                        theme = theme,
                        showKeyBorders = settings.showKeyBorders,
                        keyAlpha = keyAlpha,
                        cornerRadius = cornerRadius,
                        keyHeight = baseKeyHeight,
                        imeActionLabel = imeActionLabel,
                        isSymbolsMode = false,
                        onModeToggle = { currentMode = KeyboardMode.SYMBOLS },
                        onEmojiToggle = { currentMode = KeyboardMode.EMOJI },
                        onSpace = onSpace,
                        onMoveCursor = onMoveCursor,
                        onEnter = onEnter,
                        onKeyPress = onKeyPress,
                        onOpenSettings = onOpenSettings
                    )
                }

                KeyboardMode.SYMBOLS -> {
                    SymbolsRows(
                        theme = theme,
                        showKeyBorders = settings.showKeyBorders,
                        keyAlpha = keyAlpha,
                        page = symbolsPage,
                        cornerRadius = cornerRadius,
                        keyHeight = baseKeyHeight,
                        onKeyPress = onKeyPress,
                        onBackspace = onBackspace,
                        onToggleSymbolsPage = { symbolsPage = if (symbolsPage == 1) 2 else 1 },
                        onOpenSettings = onOpenSettings,
                        onGestureDeleteStart = onGestureDeleteStart,
                        onGestureDeleteUpdate = onGestureDeleteUpdate,
                        onGestureDeleteCommit = onGestureDeleteCommit,
                        onGestureDeleteCancel = onGestureDeleteCancel
                    )

                    BottomRow(
                        theme = theme,
                        showKeyBorders = settings.showKeyBorders,
                        keyAlpha = keyAlpha,
                        cornerRadius = cornerRadius,
                        keyHeight = baseKeyHeight,
                        imeActionLabel = imeActionLabel,
                        isSymbolsMode = true,
                        onModeToggle = { currentMode = KeyboardMode.TEXT },
                        onEmojiToggle = { currentMode = KeyboardMode.EMOJI },
                        onSpace = onSpace,
                        onMoveCursor = onMoveCursor,
                        onEnter = onEnter,
                        onKeyPress = onKeyPress,
                        onOpenSettings = onOpenSettings
                    )
                }

                KeyboardMode.EMOJI -> {
                    EmojiPickerView(
                        theme = theme,
                        showKeyBorders = settings.showKeyBorders,
                        selectedCategory = selectedEmojiCategoryIndex,
                        onSelectCategory = { selectedEmojiCategoryIndex = it },
                        onEmojiSelected = onKeyPress,
                        onBackspace = onBackspace,
                        onBackToText = { currentMode = KeyboardMode.TEXT },
                        keyHeight = panelHeight
                    )
                }

                KeyboardMode.CLIPBOARD -> {
                    ClipboardPanel(
                        theme = theme,
                        showKeyBorders = settings.showKeyBorders,
                        items = clipboardItems,
                        panelHeight = panelHeight,
                        onPasteItem = { entry ->
                            onPasteClipboardItem(entry)
                        },
                        onTogglePin = onToggleClipboardPin,
                        onDeleteItem = onDeleteClipboardItem,
                        onClearUnpinned = onClearUnpinnedClipboard,
                        onBackToText = { currentMode = KeyboardMode.TEXT }
                    )
                }

                KeyboardMode.EDITING -> {
                    TextEditingPanel(
                        theme = theme,
                        showKeyBorders = settings.showKeyBorders,
                        isSelectMode = isEditSelectMode,
                        panelHeight = panelHeight,
                        onToggleSelectMode = onToggleEditSelectMode,
                        onNavAction = onEditNavAction,
                        onClipAction = onEditClipAction,
                        onBackspace = onBackspace,
                        onBackToText = { currentMode = KeyboardMode.TEXT }
                    )
                }
            }
        }
    }

    when {
        isFloating && allowFreeFloatingWindow -> {
            LaunchedEffect(Unit) { }
            FloatingKeyboardWorkspace(
                settings = settings,
                theme = theme,
                onUpdateSettings = onUpdateSettings,
                onFloatingBoundsChanged = onFloatingBoundsChanged,
                keyboardContent = { kbMod -> keyboardBody(kbMod) }
            )
        }

        isFloating && !allowFreeFloatingWindow -> {
            LaunchedEffect(Unit) { onFloatingBoundsChanged(null) }
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.08f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(settings.floatingWidthPercent / 100f)
                        .shadow(10.dp, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, Color(theme.accentColor).copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                ) {
                    keyboardBody(Modifier.fillMaxWidth())
                    FloatingControlBar(
                        theme = theme,
                        onDock = { onUpdateSettings(settings.copy(layoutMode = KeyboardSettings.LAYOUT_NORMAL)) },
                        onDragDelta = { _, _ -> },
                        onDragEnd = {},
                        onResizeDelta = { dx, _ ->
                            val newWidth = (settings.floatingWidthPercent + (dx / 6f).toInt()).coerceIn(65, 96)
                            onUpdateSettings(settings.copy(floatingWidthPercent = newWidth))
                        },
                        onResizeEnd = {}
                    )
                }
            }
        }

        isOneHandedLeft || isOneHandedRight -> {
            LaunchedEffect(Unit) { onFloatingBoundsChanged(null) }
            val widthFraction = (settings.oneHandedWidthPercent / 100f).coerceIn(0.70f, 0.92f)
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .background(Color(theme.suggestionBgColor))
                    .testTag("one_handed_container"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isOneHandedRight) {
                    OneHandedSideControls(
                        theme = theme,
                        isRightAligned = true,
                        modifier = Modifier.weight(1f - widthFraction),
                        onExpandNormal = { onUpdateSettings(settings.copy(layoutMode = KeyboardSettings.LAYOUT_NORMAL)) },
                        onFlipSide = { onUpdateSettings(settings.copy(layoutMode = KeyboardSettings.LAYOUT_ONE_HANDED_LEFT)) },
                        onSwitchFloating = { onUpdateSettings(settings.copy(layoutMode = KeyboardSettings.LAYOUT_FLOATING)) }
                    )
                }

                keyboardBody(Modifier.weight(widthFraction))

                if (isOneHandedLeft) {
                    OneHandedSideControls(
                        theme = theme,
                        isRightAligned = false,
                        modifier = Modifier.weight(1f - widthFraction),
                        onExpandNormal = { onUpdateSettings(settings.copy(layoutMode = KeyboardSettings.LAYOUT_NORMAL)) },
                        onFlipSide = { onUpdateSettings(settings.copy(layoutMode = KeyboardSettings.LAYOUT_ONE_HANDED_RIGHT)) },
                        onSwitchFloating = { onUpdateSettings(settings.copy(layoutMode = KeyboardSettings.LAYOUT_FLOATING)) }
                    )
                }
            }
        }

        else -> {
            LaunchedEffect(Unit) { onFloatingBoundsChanged(null) }
            keyboardBody(modifier.fillMaxWidth().testTag("smart_keyboard_container"))
        }
    }
}

@Composable
private fun KeyboardSurfaceContainer(
    theme: ThemeColorPalette,
    customBgImagePath: String,
    customBgDimAlpha: Float,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val bgBitmap = remember(customBgImagePath) {
        if (customBgImagePath.isBlank()) null
        else try {
            val f = File(customBgImagePath)
            if (f.exists()) BitmapFactory.decodeFile(customBgImagePath)?.asImageBitmap() else null
        } catch (_: Exception) {
            null
        }
    }

    val bgModifier = if (theme.backgroundColorEnd != null) {
        Modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    Color(theme.backgroundColor),
                    Color(theme.backgroundColorEnd)
                )
            )
        )
    } else {
        Modifier.background(Color(theme.backgroundColor))
    }

    Box(
        modifier = modifier
            .then(bgModifier)
            .height(IntrinsicSize.Min)
    ) {
        if (bgBitmap != null) {
            Image(
                bitmap = bgBitmap,
                contentDescription = "Latar Belakang Keyboard",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = customBgDimAlpha.coerceIn(0f, 0.85f)))
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

@Composable
private fun OneHandedSideControls(
    theme: ThemeColorPalette,
    isRightAligned: Boolean,
    modifier: Modifier = Modifier,
    onExpandNormal: () -> Unit,
    onFlipSide: () -> Unit,
    onSwitchFloating: () -> Unit
) {
    Column(
        modifier = modifier
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
    ) {
        IconButton(
            onClick = onExpandNormal,
            modifier = Modifier.size(40.dp).testTag("one_handed_expand_btn")
        ) {
            Icon(
                imageVector = Icons.Default.OpenInFull,
                contentDescription = "Mode Penuh",
                tint = Color(theme.keyTextColor),
                modifier = Modifier.size(20.dp)
            )
        }

        IconButton(
            onClick = onFlipSide,
            modifier = Modifier.size(40.dp).testTag("one_handed_flip_btn")
        ) {
            Icon(
                imageVector = if (isRightAligned) Icons.AutoMirrored.Filled.KeyboardArrowLeft else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Pindah Sisi",
                tint = Color(theme.accentColor),
                modifier = Modifier.size(24.dp)
            )
        }

        IconButton(
            onClick = onSwitchFloating,
            modifier = Modifier.size(40.dp).testTag("one_handed_float_btn")
        ) {
            Icon(
                imageVector = Icons.Default.PictureInPictureAlt,
                contentDescription = "Mode Mengambang",
                tint = Color(theme.keySubTextColor),
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun FloatingKeyboardWorkspace(
    settings: KeyboardSettings,
    theme: ThemeColorPalette,
    onUpdateSettings: (KeyboardSettings) -> Unit,
    onFloatingBoundsChanged: (Rect?) -> Unit,
    keyboardContent: @Composable (Modifier) -> Unit
) {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenHeightDp = configuration.screenHeightDp.dp

    var offsetXPx by remember { mutableFloatStateOf(with(density) { settings.floatingOffsetX.dp.toPx() }) }
    var offsetFromBottomPx by remember { mutableFloatStateOf(with(density) { settings.floatingOffsetY.dp.toPx() }) }
    var liveWidthPercent by remember { mutableIntStateOf(settings.floatingWidthPercent) }
    var liveHeightPercent by remember { mutableIntStateOf(settings.keyHeightPercent) }

    LaunchedEffect(settings.floatingOffsetX, settings.floatingOffsetY, settings.floatingWidthPercent, settings.keyHeightPercent) {
        offsetXPx = with(density) { settings.floatingOffsetX.dp.toPx() }
        offsetFromBottomPx = with(density) { settings.floatingOffsetY.dp.toPx() }
        liveWidthPercent = settings.floatingWidthPercent
        liveHeightPercent = settings.keyHeightPercent
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height((screenHeightDp * 0.85f).coerceAtLeast(440.dp))
            .background(Color.Transparent)
            .testTag("floating_workspace")
    ) {
        val maxW = constraints.maxWidth.toFloat()
        val maxH = constraints.maxHeight.toFloat()
        val cardWidthPx = maxW * (liveWidthPercent / 100f).coerceIn(0.65f, 0.96f)
        var cardHeightPx by remember { mutableFloatStateOf(with(density) { 290.dp.toPx() }) }

        val clampedX = offsetXPx.coerceIn(0f, (maxW - cardWidthPx).coerceAtLeast(0f))
        val clampedBottom = offsetFromBottomPx.coerceIn(8f, (maxH - cardHeightPx - 8f).coerceAtLeast(8f))
        val topY = (maxH - cardHeightPx - clampedBottom).coerceAtLeast(0f)

        Column(
            modifier = Modifier
                .width(with(density) { cardWidthPx.toDp() })
                .offset { IntOffset(clampedX.roundToInt(), topY.roundToInt()) }
                .onGloballyPositioned { coords ->
                    cardHeightPx = coords.size.height.toFloat()
                    val bounds = coords.boundsInWindow()
                    onFloatingBoundsChanged(
                        Rect(
                            bounds.left.roundToInt(),
                            bounds.top.roundToInt(),
                            bounds.right.roundToInt(),
                            bounds.bottom.roundToInt()
                        )
                    )
                }
                .shadow(14.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .border(1.2.dp, Color(theme.accentColor).copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                .testTag("floating_keyboard_card")
        ) {
            keyboardContent(Modifier.fillMaxWidth())
            FloatingControlBar(
                theme = theme,
                onDock = {
                    onFloatingBoundsChanged(null)
                    onUpdateSettings(settings.copy(layoutMode = KeyboardSettings.LAYOUT_NORMAL))
                },
                onDragDelta = { dx, dy ->
                    offsetXPx = (offsetXPx + dx).coerceIn(0f, (maxW - cardWidthPx).coerceAtLeast(0f))
                    offsetFromBottomPx = (offsetFromBottomPx - dy).coerceIn(8f, (maxH - cardHeightPx - 8f).coerceAtLeast(8f))
                },
                onDragEnd = {
                    val savedX = with(density) { offsetXPx.toDp().value }
                    val savedY = with(density) { offsetFromBottomPx.toDp().value }
                    onUpdateSettings(
                        settings.copy(
                            floatingOffsetX = savedX,
                            floatingOffsetY = savedY
                        )
                    )
                },
                onResizeDelta = { dx, dy ->
                    val widthDeltaPct = (dx / maxW * 100f).roundToInt()
                    val heightDeltaPct = (dy / 4f).roundToInt()
                    liveWidthPercent = (liveWidthPercent + widthDeltaPct).coerceIn(65, 96)
                    liveHeightPercent = (liveHeightPercent + heightDeltaPct).coerceIn(75, 130)
                },
                onResizeEnd = {
                    onUpdateSettings(
                        settings.copy(
                            floatingWidthPercent = liveWidthPercent,
                            keyHeightPercent = liveHeightPercent
                        )
                    )
                }
            )
        }
    }
}

@Composable
private fun FloatingControlBar(
    theme: ThemeColorPalette,
    onDock: () -> Unit,
    onDragDelta: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onResizeDelta: (Float, Float) -> Unit,
    onResizeEnd: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(Color(theme.suggestionBgColor))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onDock,
            modifier = Modifier.size(30.dp).testTag("floating_dock_btn")
        ) {
            Icon(
                imageVector = Icons.Default.VerticalAlignBottom,
                contentDescription = "Tempel ke Bawah",
                tint = Color(theme.keySubTextColor),
                modifier = Modifier.size(18.dp)
            )
        }

        // Center Drag Grip
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragEnd
                    ) { change, dragAmount ->
                        change.consume()
                        onDragDelta(dragAmount.x, dragAmount.y)
                    }
                }
                .testTag("floating_drag_handle"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(46.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(theme.accentColor).copy(alpha = 0.7f))
            )
        }

        // Resize Corner Grip
        Box(
            modifier = Modifier
                .size(30.dp)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = onResizeEnd,
                        onDragCancel = onResizeEnd
                    ) { change, dragAmount ->
                        change.consume()
                        onResizeDelta(dragAmount.x, dragAmount.y)
                    }
                }
                .testTag("floating_resize_handle"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.OpenInFull,
                contentDescription = "Ubah Ukuran",
                tint = Color(theme.accentColor),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun QwertyRows(
    theme: ThemeColorPalette,
    showKeyBorders: Boolean,
    keyAlpha: Float,
    shiftState: ShiftState,
    cornerRadius: Dp,
    keyHeight: Dp,
    onKeyPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onShiftToggle: () -> Unit,
    onGestureDeleteStart: () -> Unit,
    onGestureDeleteUpdate: (Int, Boolean) -> Unit,
    onGestureDeleteCommit: (Int, Boolean) -> Unit,
    onGestureDeleteCancel: () -> Unit
) {
    val isUpper = shiftState != ShiftState.OFF
    val row1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
    val row1Alts = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")

    val row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    val row2Alts = listOf("@", "#", "$", "%", "&", "-", "+", "(", ")")

    val row3 = listOf("z", "x", "c", "v", "b", "n", "m")
    val row3Alts = listOf("*", "\"", "'", ":", ";", "!", "?")

    val keyBg = Color(theme.keyBackgroundColor).copy(alpha = keyAlpha)
    val altBg = Color(theme.keyAltBackgroundColor).copy(alpha = keyAlpha)
    val borderCol = if (showKeyBorders) Color(theme.keyBorderColor) else Color.Transparent

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        row1.forEachIndexed { i, char ->
            val display = if (isUpper) char.uppercase() else char
            KeyButtonWithSubtext(
                primaryText = display,
                subText = row1Alts[i],
                modifier = Modifier.weight(1f),
                height = keyHeight,
                backgroundColor = keyBg,
                textColor = Color(theme.keyTextColor),
                subTextColor = Color(theme.keySubTextColor),
                cornerRadius = cornerRadius,
                borderColor = borderCol,
                showBorder = showKeyBorders,
                onClick = { onKeyPress(display) },
                onLongClick = { onKeyPress(row1Alts[i]) }
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        row2.forEachIndexed { i, char ->
            val display = if (isUpper) char.uppercase() else char
            KeyButtonWithSubtext(
                primaryText = display,
                subText = row2Alts[i],
                modifier = Modifier.weight(1f),
                height = keyHeight,
                backgroundColor = keyBg,
                textColor = Color(theme.keyTextColor),
                subTextColor = Color(theme.keySubTextColor),
                cornerRadius = cornerRadius,
                borderColor = borderCol,
                showBorder = showKeyBorders,
                onClick = { onKeyPress(display) },
                onLongClick = { onKeyPress(row2Alts[i]) }
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        val shiftBg = when (shiftState) {
            ShiftState.CAPS_LOCK -> Color(theme.accentColor)
            ShiftState.ON, ShiftState.OFF -> altBg
        }
        val shiftIconColor = when (shiftState) {
            ShiftState.CAPS_LOCK -> Color(theme.accentTextColor)
            ShiftState.ON -> Color(theme.accentColor)
            ShiftState.OFF -> Color(theme.keyTextColor)
        }

        KeyIconButton(
            modifier = Modifier.weight(1.4f).testTag("key_shift"),
            height = keyHeight,
            backgroundColor = shiftBg,
            cornerRadius = cornerRadius,
            borderColor = borderCol,
            showBorder = showKeyBorders,
            onClick = onShiftToggle
        ) {
            Icon(
                imageVector = if (shiftState == ShiftState.CAPS_LOCK) Icons.Default.VerticalAlignTop else Icons.Default.ArrowUpward,
                contentDescription = "Shift",
                tint = shiftIconColor,
                modifier = Modifier.size(20.dp)
            )
        }

        row3.forEachIndexed { i, char ->
            val display = if (isUpper) char.uppercase() else char
            KeyButtonWithSubtext(
                primaryText = display,
                subText = row3Alts[i],
                modifier = Modifier.weight(1f),
                height = keyHeight,
                backgroundColor = keyBg,
                textColor = Color(theme.keyTextColor),
                subTextColor = Color(theme.keySubTextColor),
                cornerRadius = cornerRadius,
                borderColor = borderCol,
                showBorder = showKeyBorders,
                onClick = { onKeyPress(display) },
                onLongClick = { onKeyPress(row3Alts[i]) }
            )
        }

        GestureBackspaceKeyButton(
            modifier = Modifier.weight(1.4f),
            height = keyHeight,
            backgroundColor = altBg,
            accentColor = Color(theme.accentColor),
            cornerRadius = cornerRadius,
            borderColor = borderCol,
            showBorder = showKeyBorders,
            onBackspace = onBackspace,
            onGestureDeleteStart = onGestureDeleteStart,
            onGestureDeleteUpdate = onGestureDeleteUpdate,
            onGestureDeleteCommit = onGestureDeleteCommit,
            onGestureDeleteCancel = onGestureDeleteCancel
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Backspace,
                contentDescription = "Backspace",
                tint = Color(theme.keyTextColor),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun SymbolsRows(
    theme: ThemeColorPalette,
    showKeyBorders: Boolean,
    keyAlpha: Float,
    page: Int,
    cornerRadius: Dp,
    keyHeight: Dp,
    onKeyPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onToggleSymbolsPage: () -> Unit,
    onOpenSettings: () -> Unit,
    onGestureDeleteStart: () -> Unit,
    onGestureDeleteUpdate: (Int, Boolean) -> Unit,
    onGestureDeleteCommit: (Int, Boolean) -> Unit,
    onGestureDeleteCancel: () -> Unit
) {
    val r1 = if (page == 1) listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    else listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "∆")

    val r2 = if (page == 1) listOf("@", "#", "$", "%", "&", "-", "+", "(", ")", "/")
    else listOf("£", "€", "¥", "¢", "^", "°", "=", "{", "}", "\\")

    val r3 = if (page == 1) listOf("*", "\"", "'", ":", ";", "!", "?")
    else listOf("%", "©", "®", "™", "[", "]", "<", ">")

    val keyBg = Color(theme.keyBackgroundColor).copy(alpha = keyAlpha)
    val altBg = Color(theme.keyAltBackgroundColor).copy(alpha = keyAlpha)
    val borderCol = if (showKeyBorders) Color(theme.keyBorderColor) else Color.Transparent

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        r1.forEach { char ->
            KeyButton(
                text = char,
                modifier = Modifier.weight(1f),
                height = keyHeight,
                backgroundColor = keyBg,
                textColor = Color(theme.keyTextColor),
                cornerRadius = cornerRadius,
                borderColor = borderCol,
                showBorder = showKeyBorders,
                onClick = { onKeyPress(char) }
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        r2.forEach { char ->
            KeyButton(
                text = char,
                modifier = Modifier.weight(1f),
                height = keyHeight,
                backgroundColor = keyBg,
                textColor = Color(theme.keyTextColor),
                cornerRadius = cornerRadius,
                borderColor = borderCol,
                showBorder = showKeyBorders,
                onClick = { onKeyPress(char) }
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        KeyButton(
            text = if (page == 1) "=\\<" else "?123",
            modifier = Modifier.weight(1.4f),
            height = keyHeight,
            backgroundColor = altBg,
            textColor = Color(theme.accentColor),
            cornerRadius = cornerRadius,
            borderColor = borderCol,
            showBorder = showKeyBorders,
            onClick = onToggleSymbolsPage,
            onLongClick = if (page != 1) onOpenSettings else null
        )

        r3.forEach { char ->
            KeyButton(
                text = char,
                modifier = Modifier.weight(1f),
                height = keyHeight,
                backgroundColor = keyBg,
                textColor = Color(theme.keyTextColor),
                cornerRadius = cornerRadius,
                borderColor = borderCol,
                showBorder = showKeyBorders,
                onClick = { onKeyPress(char) }
            )
        }

        GestureBackspaceKeyButton(
            modifier = Modifier.weight(1.4f),
            height = keyHeight,
            backgroundColor = altBg,
            accentColor = Color(theme.accentColor),
            cornerRadius = cornerRadius,
            borderColor = borderCol,
            showBorder = showKeyBorders,
            onBackspace = onBackspace,
            onGestureDeleteStart = onGestureDeleteStart,
            onGestureDeleteUpdate = onGestureDeleteUpdate,
            onGestureDeleteCommit = onGestureDeleteCommit,
            onGestureDeleteCancel = onGestureDeleteCancel
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Backspace,
                contentDescription = "Backspace",
                tint = Color(theme.keyTextColor),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun BottomRow(
    theme: ThemeColorPalette,
    showKeyBorders: Boolean,
    keyAlpha: Float,
    cornerRadius: Dp,
    keyHeight: Dp,
    imeActionLabel: String,
    isSymbolsMode: Boolean,
    onModeToggle: () -> Unit,
    onEmojiToggle: () -> Unit,
    onSpace: () -> Unit,
    onMoveCursor: (Int) -> Unit,
    onEnter: () -> Unit,
    onKeyPress: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val altBg = Color(theme.keyAltBackgroundColor).copy(alpha = keyAlpha)
    val borderCol = if (showKeyBorders) Color(theme.keyBorderColor) else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 3.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KeyButton(
            text = if (isSymbolsMode) "ABC" else "?123",
            modifier = Modifier.weight(1.3f),
            height = keyHeight,
            backgroundColor = altBg,
            textColor = Color(theme.keyTextColor),
            cornerRadius = cornerRadius,
            borderColor = borderCol,
            showBorder = showKeyBorders,
            onClick = onModeToggle,
            onLongClick = onOpenSettings
        )

        KeyButton(
            text = ",",
            modifier = Modifier.weight(0.9f),
            height = keyHeight,
            backgroundColor = altBg,
            textColor = Color(theme.keyTextColor),
            cornerRadius = cornerRadius,
            borderColor = borderCol,
            showBorder = showKeyBorders,
            onClick = { onKeyPress(",") }
        )

        KeyButton(
            text = "😀",
            modifier = Modifier.weight(0.9f),
            height = keyHeight,
            backgroundColor = altBg,
            textColor = Color(theme.keyTextColor),
            cornerRadius = cornerRadius,
            borderColor = borderCol,
            showBorder = showKeyBorders,
            onClick = onEmojiToggle
        )

        CursorControlSpaceBar(
            theme = theme,
            showKeyBorders = showKeyBorders,
            keyAlpha = keyAlpha,
            cornerRadius = cornerRadius,
            keyHeight = keyHeight,
            modifier = Modifier.weight(4.2f),
            onSpace = onSpace,
            onMoveCursor = onMoveCursor
        )

        KeyButton(
            text = ".",
            modifier = Modifier.weight(0.9f),
            height = keyHeight,
            backgroundColor = altBg,
            textColor = Color(theme.keyTextColor),
            cornerRadius = cornerRadius,
            borderColor = borderCol,
            showBorder = showKeyBorders,
            onClick = { onKeyPress(".") }
        )

        KeyIconButton(
            modifier = Modifier.weight(1.4f),
            height = keyHeight,
            backgroundColor = Color(theme.accentColor),
            cornerRadius = cornerRadius,
            borderColor = borderCol,
            showBorder = showKeyBorders,
            onClick = onEnter
        ) {
            Icon(
                imageVector = when (imeActionLabel.lowercase()) {
                    "search" -> Icons.Default.Search
                    "send" -> Icons.AutoMirrored.Filled.Send
                    "done", "go" -> Icons.Default.Check
                    else -> Icons.AutoMirrored.Filled.KeyboardReturn
                },
                contentDescription = imeActionLabel,
                tint = Color(theme.accentTextColor),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun EmojiPickerView(
    theme: ThemeColorPalette,
    showKeyBorders: Boolean,
    selectedCategory: Int,
    onSelectCategory: (Int) -> Unit,
    onEmojiSelected: (String) -> Unit,
    onBackspace: () -> Unit,
    onBackToText: () -> Unit,
    keyHeight: Dp
) {
    val categories = EmojiData.categories
    val currentCategory = categories.getOrElse(selectedCategory) { categories.first() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(keyHeight)
            .background(Color.Transparent)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(theme.keyAltBackgroundColor))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            categories.forEachIndexed { index, cat ->
                val isSelected = index == selectedCategory
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSelected) Color(theme.accentColor).copy(alpha = 0.25f) else Color.Transparent)
                        .clickable { onSelectCategory(index) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(text = cat.icon, fontSize = 16.sp)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(4.dp)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 40.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(4.dp)
            ) {
                items(currentCategory.emojis) { emoji ->
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onEmojiSelected(emoji) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = emoji,
                            fontSize = if (currentCategory.title == "Kaomoji") 11.sp else 22.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(Color(theme.suggestionBgColor))
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onBackToText,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(theme.keyAltBackgroundColor),
                    contentColor = Color(theme.keyTextColor)
                ),
                shape = RoundedCornerShape(6.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Text("ABC", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }

            Text(
                text = currentCategory.title,
                color = Color(theme.keySubTextColor),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            GestureBackspaceKeyButton(
                modifier = Modifier.size(40.dp),
                height = 36.dp,
                backgroundColor = Color(theme.keyAltBackgroundColor),
                accentColor = Color(theme.accentColor),
                cornerRadius = 6.dp,
                borderColor = if (showKeyBorders) Color(theme.keyBorderColor) else Color.Transparent,
                showBorder = showKeyBorders,
                onBackspace = onBackspace
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Backspace",
                    tint = Color(theme.keyTextColor),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

enum class ShiftState {
    OFF,
    ON,
    CAPS_LOCK
}
