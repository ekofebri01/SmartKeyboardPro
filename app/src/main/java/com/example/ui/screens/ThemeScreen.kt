package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.KeyboardSettings
import com.example.model.KeyboardThemes
import com.example.model.ThemeColorPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Composable
fun ThemeScreen(
    settings: KeyboardSettings,
    onUpdateSettings: (KeyboardSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val allThemes = remember { KeyboardThemes.allBuiltIn }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val savedPath = copyAndScaleBackgroundPhoto(context, uri)
                if (savedPath != null) {
                    onUpdateSettings(settings.copy(customBgImagePath = savedPath))
                    Toast.makeText(context, "Foto latar keyboard dipasang!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Gagal memuat foto terpilih", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val hasBgPhoto = settings.customBgImagePath.isNotBlank() && File(settings.customBgImagePath).exists()
    val bgPhotoBitmap = remember(settings.customBgImagePath) {
        if (!hasBgPhoto) null
        else try {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeFile(settings.customBgImagePath, opts)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Kustomisasi Tema & Ergonomi",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        // Built-in Solid & Gradient Themes (2-column non-nested layout)
        Text(
            text = "Tema Warna & Gradien",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            allThemes.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { theme ->
                        ThemeCard(
                            theme = theme,
                            isSelected = settings.themeId == theme.id,
                            showKeyBorders = settings.showKeyBorders,
                            onClick = { onUpdateSettings(settings.copy(themeId = theme.id)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Custom Gradient / Color Card
        CustomGradientCard(
            settings = settings,
            onUpdateSettings = onUpdateSettings
        )

        // Personal Photo Background Card (Zero-Permission Photo Picker)
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = CardDefaults.outlinedCardBorder(),
            modifier = Modifier.fillMaxWidth().testTag("photo_bg_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Foto Pribadi Sebagai Latar", fontWeight = FontWeight.Bold)
                        Text(
                            "Gunakan gambar dari galeri sebagai latar belakang keyboard",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (bgPhotoBitmap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp)
                            .clip(RoundedCornerShape(10.dp))
                    ) {
                        Image(
                            bitmap = bgPhotoBitmap,
                            contentDescription = "Pratinjau Latar Foto",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = settings.customBgImageDimAlpha))
                        )
                        Text(
                            text = "Pratinjau Latar Belakang",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("pick_bg_photo_btn")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (hasBgPhoto) "Ganti Foto" else "Pilih Foto")
                    }

                    if (hasBgPhoto) {
                        OutlinedButton(
                            onClick = {
                                runCatching { File(settings.customBgImagePath).delete() }
                                onUpdateSettings(settings.copy(customBgImagePath = ""))
                            },
                            modifier = Modifier.testTag("remove_bg_photo_btn")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Hapus Foto", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Hapus")
                        }
                    }
                }

                if (hasBgPhoto) {
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Kegelapan Latar (Overlay)", fontSize = 13.sp)
                            Text("${(settings.customBgImageDimAlpha * 100).toInt()}%", fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = settings.customBgImageDimAlpha,
                            onValueChange = { onUpdateSettings(settings.copy(customBgImageDimAlpha = it)) },
                            valueRange = 0.05f..0.85f
                        )
                    }

                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Opasitas Tombol", fontSize = 13.sp)
                            Text("${(settings.customKeyOpacity * 100).toInt()}%", fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = settings.customKeyOpacity,
                            onValueChange = { onUpdateSettings(settings.copy(customKeyOpacity = it)) },
                            valueRange = 0.35f..1.0f
                        )
                    }
                }
            }
        }

        // Ergonomic Layout Modes (One-Handed & Floating)
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = CardDefaults.outlinedCardBorder(),
            modifier = Modifier.fillMaxWidth().testTag("ergonomic_layout_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Tata Letak Ergonomis",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Atur posisi keyboard untuk penggunaan satu tangan atau mengambang bebas",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val modes = listOf(
                    KeyboardSettings.LAYOUT_NORMAL to "Normal",
                    KeyboardSettings.LAYOUT_ONE_HANDED_LEFT to "1 Tangan Kiri",
                    KeyboardSettings.LAYOUT_ONE_HANDED_RIGHT to "1 Tangan Kanan",
                    KeyboardSettings.LAYOUT_FLOATING to "Mengambang"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    modes.forEach { (modeKey, label) ->
                        FilterChip(
                            selected = settings.layoutMode == modeKey,
                            onClick = { onUpdateSettings(settings.copy(layoutMode = modeKey)) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("layout_chip_$modeKey")
                        )
                    }
                }

                if (settings.layoutMode == KeyboardSettings.LAYOUT_ONE_HANDED_LEFT ||
                    settings.layoutMode == KeyboardSettings.LAYOUT_ONE_HANDED_RIGHT
                ) {
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Lebar Mode Satu Tangan")
                            Text("${settings.oneHandedWidthPercent}%", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = settings.oneHandedWidthPercent.toFloat(),
                            onValueChange = { onUpdateSettings(settings.copy(oneHandedWidthPercent = it.toInt())) },
                            valueRange = 70f..92f
                        )
                    }
                }

                if (settings.layoutMode == KeyboardSettings.LAYOUT_FLOATING) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Lebar Keyboard Mengambang")
                            Text("${settings.floatingWidthPercent}%", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = settings.floatingWidthPercent.toFloat(),
                            onValueChange = { onUpdateSettings(settings.copy(floatingWidthPercent = it.toInt())) },
                            valueRange = 65f..96f
                        )
                        OutlinedButton(
                            onClick = {
                                onUpdateSettings(
                                    settings.copy(
                                        floatingOffsetX = 24f,
                                        floatingOffsetY = 90f,
                                        floatingWidthPercent = 84
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reset Posisi Mengambang")
                        }
                    }
                }
            }
        }

        // Key Dimensions, Number Row & Key Borders Card
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = CardDefaults.outlinedCardBorder(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Dimensi & Tampilan Tombol",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Tinggi Tombol (Key Height)")
                        Text(
                            text = "${settings.keyHeightPercent}%",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.keyHeightPercent.toFloat(),
                        onValueChange = { onUpdateSettings(settings.copy(keyHeightPercent = it.toInt())) },
                        valueRange = 80f..140f,
                        steps = 6,
                        modifier = Modifier.testTag("key_height_slider")
                    )
                }

                // Number row toggle
                SettingToggleRow(
                    title = "Baris Angka Permanen (0-9)",
                    subtitle = "Menampilkan baris angka di atas huruf secara permanen",
                    checked = settings.showNumberRow,
                    testTag = "number_row_toggle",
                    onCheckedChange = { onUpdateSettings(settings.copy(showNumberRow = it)) }
                )

                HorizontalDivider()

                // Key Borders toggle
                SettingToggleRow(
                    title = "Garis Batas Tombol (Key Borders)",
                    subtitle = "Aktifkan atau hilangkan batas kotak di sekeliling tombol",
                    checked = settings.showKeyBorders,
                    testTag = "key_borders_toggle",
                    onCheckedChange = { onUpdateSettings(settings.copy(showKeyBorders = it)) }
                )

                HorizontalDivider()

                // Key Preview toggle
                SettingToggleRow(
                    title = "Pratinjau Pop-up Tombol",
                    subtitle = "Menampilkan pop-up saat tombol ditekan",
                    checked = settings.showKeyPreview,
                    testTag = "key_preview_toggle",
                    onCheckedChange = { onUpdateSettings(settings.copy(showKeyPreview = it)) }
                )
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title)
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun CustomGradientCard(
    settings: KeyboardSettings,
    onUpdateSettings: (KeyboardSettings) -> Unit
) {
    val startChoices = listOf(0xFF1A1C2C, 0xFF0F172A, 0xFF1E293B, 0xFF2D142C, 0xFF0B3954, 0xFF141414)
    val endChoices = listOf<Long?>(null, 0xFF4A1942, 0xFF3B82F6, 0xFF0D9488, 0xFFE11D48, 0xFF7C3AED)
    val accentChoices = listOf(0xFF3D82F6, 0xFF10B981, 0xFFF43F5E, 0xFFF59E0B, 0xFF8B5CF6, 0xFF06B6D4)

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (settings.themeId == "custom") {
            androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            CardDefaults.outlinedCardBorder()
        },
        modifier = Modifier.fillMaxWidth().testTag("custom_theme_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Racik Warna & Gradien Kustom", fontWeight = FontWeight.Bold)
                FilterChip(
                    selected = settings.themeId == "custom",
                    onClick = { onUpdateSettings(settings.copy(themeId = "custom")) },
                    label = { Text(if (settings.themeId == "custom") "Aktif" else "Pakai") }
                )
            }

            Text("Warna Dasar Latar", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                startChoices.forEach { col ->
                    ColorCircleSwatch(
                        color = Color(col),
                        selected = settings.themeId == "custom" && settings.customBgColor == col,
                        onClick = {
                            onUpdateSettings(settings.copy(themeId = "custom", customBgColor = col))
                        }
                    )
                }
            }

            Text("Warna Kedua (Gradien)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                endChoices.forEach { col ->
                    val selected = settings.themeId == "custom" && settings.customBgColorEnd == col
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(if (col != null) Color(col) else MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            )
                            .clickable {
                                onUpdateSettings(settings.copy(themeId = "custom", customBgColorEnd = col))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (col == null) {
                            Icon(Icons.Default.Block, contentDescription = "Solid", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Text("Warna Aksen Tombol", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                accentChoices.forEach { col ->
                    ColorCircleSwatch(
                        color = Color(col),
                        selected = settings.themeId == "custom" && settings.customAccentColor == col,
                        onClick = {
                            onUpdateSettings(settings.copy(themeId = "custom", customAccentColor = col))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorCircleSwatch(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) Color.White else Color.Gray.copy(alpha = 0.5f),
                shape = CircleShape
            )
            .clickable { onClick() }
    )
}

@Composable
fun ThemeCard(
    theme: ThemeColorPalette,
    isSelected: Boolean,
    showKeyBorders: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgModifier = if (theme.backgroundColorEnd != null) {
        Modifier.background(
            Brush.linearGradient(
                colors = listOf(Color(theme.backgroundColor), Color(theme.backgroundColorEnd))
            )
        )
    } else {
        Modifier.background(Color(theme.backgroundColor))
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = if (isSelected) {
            androidx.compose.foundation.BorderStroke(2.dp, Color(theme.accentColor))
        } else {
            androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
        },
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("theme_card_${theme.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(bgModifier)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = theme.name,
                    color = Color(theme.keyTextColor),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = Color(theme.accentColor),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Q", "W").forEach { ch ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(theme.keyBackgroundColor))
                            .then(
                                if (showKeyBorders) Modifier.border(0.7.dp, Color(theme.keyBorderColor), RoundedCornerShape(4.dp))
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(ch, color = Color(theme.keyTextColor), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(theme.accentColor)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("↵", color = Color(theme.accentTextColor), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private suspend fun copyAndScaleBackgroundPhoto(context: Context, uri: Uri): String? {
    return withContext(Dispatchers.IO) {
        try {
            val outFile = File(context.filesDir, "keyboard_bg.jpg")
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val raw = BitmapFactory.decodeStream(stream) ?: return@withContext null
                val maxDim = 1280
                val ratio = minOf(maxDim.toFloat() / raw.width, maxDim.toFloat() / raw.height, 1f)
                val target = if (ratio < 1f) {
                    Bitmap.createScaledBitmap(
                        raw,
                        (raw.width * ratio).toInt().coerceAtLeast(1),
                        (raw.height * ratio).toInt().coerceAtLeast(1),
                        true
                    )
                } else raw

                FileOutputStream(outFile).use { fos ->
                    target.compress(Bitmap.CompressFormat.JPEG, 88, fos)
                }
                if (target !== raw) raw.recycle()
                target.recycle()
            }
            if (outFile.exists() && outFile.length() > 0L) outFile.absolutePath else null
        } catch (_: Exception) {
            null
        }
    }
}
