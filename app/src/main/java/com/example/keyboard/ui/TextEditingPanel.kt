package com.example.keyboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ThemeColorPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

enum class EditNavAction {
    UP,
    DOWN,
    LEFT,
    RIGHT,
    HOME,
    END,
    WORD_LEFT,
    WORD_RIGHT
}

enum class EditClipAction {
    SELECT_ALL,
    CUT,
    COPY,
    PASTE
}

@Composable
fun TextEditingPanel(
    theme: ThemeColorPalette,
    showKeyBorders: Boolean,
    isSelectMode: Boolean,
    panelHeight: Dp,
    onToggleSelectMode: () -> Unit,
    onNavAction: (EditNavAction) -> Unit,
    onClipAction: (EditClipAction) -> Unit,
    onBackspace: () -> Unit,
    onBackToText: () -> Unit
) {
    val cornerRadius = theme.keyCornerRadiusDp.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("text_editing_panel"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Header strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Color(theme.keyAltBackgroundColor),
                shape = RoundedCornerShape(cornerRadius),
                modifier = Modifier
                    .clip(RoundedCornerShape(cornerRadius))
                    .clickable { onBackToText() }
                    .testTag("editing_back_abc")
            ) {
                Text(
                    text = "ABC",
                    color = Color(theme.keyTextColor),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            Text(
                text = if (isSelectMode) "Mode Blok Teks Aktif" else "Panel Edit Teks",
                color = if (isSelectMode) Color(theme.accentColor) else Color(theme.keySubTextColor),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.width(44.dp))
        }

        // Main 2-part grid: Left D-Pad + Right Clipboard Actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Left: D-Pad Navigation Grid (3x3)
            Column(
                modifier = Modifier
                    .weight(1.45f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Row 1: Awal Baris | Up | Akhir Baris
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    EditRepeatKey(
                        label = "Awal",
                        icon = Icons.Default.FirstPage,
                        theme = theme,
                        showKeyBorders = showKeyBorders,
                        cornerRadius = cornerRadius,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onAction = { onNavAction(EditNavAction.HOME) }
                    )
                    EditRepeatKey(
                        label = null,
                        icon = Icons.Default.KeyboardArrowUp,
                        theme = theme,
                        showKeyBorders = showKeyBorders,
                        cornerRadius = cornerRadius,
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("edit_arrow_up"),
                        onAction = { onNavAction(EditNavAction.UP) }
                    )
                    EditRepeatKey(
                        label = "Akhir",
                        icon = Icons.Default.LastPage,
                        theme = theme,
                        showKeyBorders = showKeyBorders,
                        cornerRadius = cornerRadius,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onAction = { onNavAction(EditNavAction.END) }
                    )
                }

                // Row 2: Left | Select Toggle | Right
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    EditRepeatKey(
                        label = null,
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        theme = theme,
                        showKeyBorders = showKeyBorders,
                        cornerRadius = cornerRadius,
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("edit_arrow_left"),
                        onAction = { onNavAction(EditNavAction.LEFT) }
                    )
                    EditActionKey(
                        label = "Pilih",
                        icon = Icons.Default.HighlightAlt,
                        isHighlighted = isSelectMode,
                        theme = theme,
                        showKeyBorders = showKeyBorders,
                        cornerRadius = cornerRadius,
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("edit_select_toggle"),
                        onClick = onToggleSelectMode
                    )
                    EditRepeatKey(
                        label = null,
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        theme = theme,
                        showKeyBorders = showKeyBorders,
                        cornerRadius = cornerRadius,
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("edit_arrow_right"),
                        onAction = { onNavAction(EditNavAction.RIGHT) }
                    )
                }

                // Row 3: Word Left | Down | Word Right
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    EditRepeatKey(
                        label = "Kata ◀",
                        icon = null,
                        theme = theme,
                        showKeyBorders = showKeyBorders,
                        cornerRadius = cornerRadius,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onAction = { onNavAction(EditNavAction.WORD_LEFT) }
                    )
                    EditRepeatKey(
                        label = null,
                        icon = Icons.Default.KeyboardArrowDown,
                        theme = theme,
                        showKeyBorders = showKeyBorders,
                        cornerRadius = cornerRadius,
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("edit_arrow_down"),
                        onAction = { onNavAction(EditNavAction.DOWN) }
                    )
                    EditRepeatKey(
                        label = "▶ Kata",
                        icon = null,
                        theme = theme,
                        showKeyBorders = showKeyBorders,
                        cornerRadius = cornerRadius,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onAction = { onNavAction(EditNavAction.WORD_RIGHT) }
                    )
                }
            }

            // Right: Select All, Cut, Copy, Paste & Backspace
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    EditActionKey(
                        label = "Semua",
                        icon = Icons.Default.SelectAll,
                        isHighlighted = false,
                        theme = theme,
                        showKeyBorders = showKeyBorders,
                        cornerRadius = cornerRadius,
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("edit_select_all"),
                        onClick = { onClipAction(EditClipAction.SELECT_ALL) }
                    )
                    EditActionKey(
                        label = "Salin",
                        icon = Icons.Default.ContentCopy,
                        isHighlighted = false,
                        theme = theme,
                        showKeyBorders = showKeyBorders,
                        cornerRadius = cornerRadius,
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("edit_copy"),
                        onClick = { onClipAction(EditClipAction.COPY) }
                    )
                }

                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    EditActionKey(
                        label = "Potong",
                        icon = Icons.Default.ContentCut,
                        isHighlighted = false,
                        theme = theme,
                        showKeyBorders = showKeyBorders,
                        cornerRadius = cornerRadius,
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("edit_cut"),
                        onClick = { onClipAction(EditClipAction.CUT) }
                    )
                    EditActionKey(
                        label = "Tempel",
                        icon = Icons.Default.ContentPaste,
                        isHighlighted = false,
                        theme = theme,
                        showKeyBorders = showKeyBorders,
                        cornerRadius = cornerRadius,
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("edit_paste"),
                        onClick = { onClipAction(EditClipAction.PASTE) }
                    )
                }

                EditRepeatKey(
                    label = "Hapus",
                    icon = Icons.AutoMirrored.Filled.Backspace,
                    theme = theme,
                    showKeyBorders = showKeyBorders,
                    cornerRadius = cornerRadius,
                    modifier = Modifier.weight(0.9f).fillMaxWidth().testTag("edit_backspace"),
                    onAction = onBackspace
                )
            }
        }
    }
}

@Composable
private fun EditRepeatKey(
    label: String?,
    icon: ImageVector?,
    theme: ThemeColorPalette,
    showKeyBorders: Boolean,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    onAction: () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val currentAction by rememberUpdatedState(onAction)

    LaunchedEffect(isPressed) {
        if (isPressed) {
            currentAction()
            delay(360L)
            while (isPressed && isActive) {
                currentAction()
                delay(75L)
            }
        }
    }

    val shape = RoundedCornerShape(cornerRadius)
    val bg = Color(theme.keyBackgroundColor)
    val borderMod = if (showKeyBorders) Modifier.border(1.dp, Color(theme.keyBorderColor), shape) else Modifier

    Box(
        modifier = modifier
            .clip(shape)
            .background(if (isPressed) bg.copy(alpha = 0.65f) else bg)
            .then(borderMod)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isPressed = true
                    val up = waitForUpOrCancellation()
                    up?.consume()
                    isPressed = false
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label ?: "Navigasi",
                    tint = Color(theme.keyTextColor),
                    modifier = Modifier.size(19.dp)
                )
            }
            if (label != null) {
                Text(
                    text = label,
                    color = Color(theme.keyTextColor),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EditActionKey(
    label: String,
    icon: ImageVector,
    isHighlighted: Boolean,
    theme: ThemeColorPalette,
    showKeyBorders: Boolean,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val bg = if (isHighlighted) Color(theme.accentColor) else Color(theme.keyAltBackgroundColor)
    val fg = if (isHighlighted) Color(theme.accentTextColor) else Color(theme.keyTextColor)
    val borderMod = if (showKeyBorders) Modifier.border(1.dp, Color(theme.keyBorderColor), shape) else Modifier

    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .then(borderMod)
            .clickable { onClick() }
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                color = fg,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
