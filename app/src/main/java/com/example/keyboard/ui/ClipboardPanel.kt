package com.example.keyboard.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ClipboardEntry
import com.example.model.ThemeColorPalette
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ClipboardPanel(
    theme: ThemeColorPalette,
    showKeyBorders: Boolean,
    items: List<ClipboardEntry>,
    panelHeight: Dp,
    onPasteItem: (ClipboardEntry) -> Unit,
    onTogglePin: (ClipboardEntry) -> Unit,
    onDeleteItem: (ClipboardEntry) -> Unit,
    onClearUnpinned: () -> Unit,
    onBackToText: () -> Unit
) {
    var filterPinnedOnly by remember { mutableStateOf(false) }

    val visibleItems = remember(items, filterPinnedOnly) {
        if (filterPinnedOnly) items.filter { it.isPinned } else items
    }

    val unpinnedCount = remember(items) { items.count { !it.isPinned } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .background(Color.Transparent)
            .testTag("clipboard_panel")
    ) {
        // Header Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(theme.suggestionBgColor))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = Color(theme.keyAltBackgroundColor),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onBackToText() }
                        .testTag("clipboard_back_abc")
                ) {
                    Text(
                        text = "ABC",
                        color = Color(theme.keyTextColor),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                FilterChipLabel(
                    text = "Semua (${items.size})",
                    selected = !filterPinnedOnly,
                    theme = theme,
                    onClick = { filterPinnedOnly = false }
                )

                FilterChipLabel(
                    text = "Disematkan",
                    selected = filterPinnedOnly,
                    theme = theme,
                    onClick = { filterPinnedOnly = true }
                )
            }

            if (unpinnedCount > 0) {
                TextButton(
                    onClick = onClearUnpinned,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(32.dp).testTag("clipboard_clear_unpinned")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "Bersihkan Riwayat",
                        tint = Color(theme.accentColor),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Bersihkan",
                        color = Color(theme.accentColor),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Clipboard Items List
        if (visibleItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentPaste,
                        contentDescription = null,
                        tint = Color(theme.keySubTextColor),
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = if (filterPinnedOnly) "Belum ada item yang disematkan" else "Riwayat clipboard masih kosong",
                        color = Color(theme.keyTextColor),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Salin teks atau tangkapan layar agar tersimpan di sini secara otomatis",
                        color = Color(theme.keySubTextColor),
                        fontSize = 11.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(visibleItems, key = { it.id }) { entry ->
                    ClipboardItemCard(
                        entry = entry,
                        theme = theme,
                        showKeyBorders = showKeyBorders,
                        onPaste = { onPasteItem(entry) },
                        onTogglePin = { onTogglePin(entry) },
                        onDelete = { onDeleteItem(entry) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChipLabel(
    text: String,
    selected: Boolean,
    theme: ThemeColorPalette,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) Color(theme.accentColor).copy(alpha = 0.25f) else Color(theme.keyAltBackgroundColor),
        shape = RoundedCornerShape(8.dp),
        border = if (selected) androidx.compose.foundation.BorderStroke(1.dp, Color(theme.accentColor)) else null,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
    ) {
        Text(
            text = text,
            color = if (selected) Color(theme.accentColor) else Color(theme.keySubTextColor),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun ClipboardItemCard(
    entry: ClipboardEntry,
    theme: ThemeColorPalette,
    showKeyBorders: Boolean,
    onPaste: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val shape = RoundedCornerShape(theme.keyCornerRadiusDp.dp)
    val borderMod = if (showKeyBorders) {
        Modifier.border(
            width = if (entry.isPinned) 1.dp else 0.7.dp,
            color = if (entry.isPinned) Color(theme.accentColor) else Color(theme.keyBorderColor),
            shape = shape
        )
    } else Modifier

    val timeLabel = remember(entry.timestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(entry.timestamp))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(theme.keyBackgroundColor))
            .then(borderMod)
            .clickable { onPaste() }
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("clipboard_item_${entry.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (entry.type == ClipboardEntry.TYPE_IMAGE && entry.imagePath.isNotBlank()) {
            val bitmap = remember(entry.imagePath) {
                try {
                    val file = File(entry.imagePath)
                    if (file.exists()) {
                        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                        BitmapFactory.decodeFile(entry.imagePath, opts)?.asImageBitmap()
                    } else null
                } catch (_: Exception) {
                    null
                }
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "Tangkapan Layar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = "Gambar",
                    tint = Color(theme.accentColor),
                    modifier = Modifier.size(32.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tangkapan Layar / Gambar",
                    color = Color(theme.keyTextColor),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    text = "Ketuk untuk menempel • $timeLabel",
                    color = Color(theme.keySubTextColor),
                    fontSize = 10.sp
                )
            }
        } else {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.textContent,
                    color = Color(theme.keyTextColor),
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (entry.isPinned) "Disematkan • $timeLabel" else timeLabel,
                    color = if (entry.isPinned) Color(theme.accentColor) else Color(theme.keySubTextColor),
                    fontSize = 10.sp
                )
            }
        }

        // Pin / Unpin Button
        IconButton(
            onClick = onTogglePin,
            modifier = Modifier.size(34.dp).testTag("clipboard_pin_${entry.id}")
        ) {
            Icon(
                imageVector = Icons.Default.PushPin,
                contentDescription = if (entry.isPinned) "Lepas Sematan" else "Sematkan",
                tint = if (entry.isPinned) Color(theme.accentColor) else Color(theme.keySubTextColor),
                modifier = Modifier.size(18.dp)
            )
        }

        // Delete Button
        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(34.dp).testTag("clipboard_delete_${entry.id}")
        ) {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = "Hapus Item",
                tint = Color(theme.keySubTextColor),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
