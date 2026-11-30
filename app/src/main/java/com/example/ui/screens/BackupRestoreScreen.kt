package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.KeyboardRepository
import com.example.data.repository.RestoreResult
import com.example.model.KeyboardSettings
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun BackupRestoreScreen(
    repository: KeyboardRepository,
    settings: KeyboardSettings,
    onUpdateSettings: (KeyboardSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    // Paste JSON dialog
    var isPasteDialogOpen by remember { mutableStateOf(false) }
    var pastedJsonText by remember { mutableStateOf("") }

    // Auto-backup details
    var autoBackupDate by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(settings) {
        autoBackupDate = repository.getAutoBackupDate()
    }

    // SAF File Open Launcher (Restore from user file: ZIP, DB, or JSON)
    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val fileName = uri.lastPathSegment ?: "backup.zip"
                    val inputStream = context.contentResolver.openInputStream(uri)
                    if (inputStream != null) {
                        val result = repository.restoreFromUniversalStream(inputStream, fileName)
                        when (result) {
                            is RestoreResult.Success -> {
                                isError = false
                                statusMessage = "Berhasil memulihkan ${result.autoTextCount} shortcut dan preferensi dari ${result.backupDate}!"
                                Toast.makeText(context, "Restore Berhasil! (${result.autoTextCount} Shortcut)", Toast.LENGTH_LONG).show()
                            }
                            is RestoreResult.Error -> {
                                isError = true
                                statusMessage = "Gagal memulihkan: ${result.message}"
                                Toast.makeText(context, "Gagal memulihkan file", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                } catch (e: Exception) {
                    isError = true
                    statusMessage = "Error membaca file: ${e.localizedMessage}"
                }
            }
        }
    }

    // SAF File Create Launcher (Export to file)
    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = repository.exportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    }
                    isError = false
                    statusMessage = "Cadangan berhasil disimpan ke file!"
                    Toast.makeText(context, "File cadangan tersimpan!", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    isError = true
                    statusMessage = "Gagal menyimpan file: ${e.localizedMessage}"
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Status Banner if any
        if (statusMessage != null) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("backup_status_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isError) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                        contentDescription = "Status",
                        tint = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = statusMessage ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { statusMessage = null }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Main Restore Section (Primary User Intent)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = CardDefaults.outlinedCardBorder(),
            modifier = Modifier.fillMaxWidth().testTag("restore_section_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FileDownload,
                        contentDescription = "Restore",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Pulihkan Data dari File (Restore)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Pulihkan shortcut auto-text, tema, dan preferensi dari file backup",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider()

                // Option 1: Pick file from device storage (.zip, .db, .json)
                Button(
                    onClick = {
                        openDocumentLauncher.launch(arrayOf("*/*", "application/zip", "application/json", "application/octet-stream"))
                    },
                    modifier = Modifier.fillMaxWidth().testTag("pick_backup_file_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = "Pilih File")
                    Spacer(Modifier.width(8.dp))
                    Text("Pilih File Backup (.zip / .db / .json)")
                }

                // Option 2: 1-Tap Restore Smart Keyboard Pro Backup (40 Shortcut)
                FilledTonalButton(
                    onClick = {
                        scope.launch {
                            repository.seedDefaultShortcuts()
                            isError = false
                            statusMessage = "Berhasil memulihkan 40 shortcut bawaan Smart Keyboard Pro!"
                            Toast.makeText(context, "40 Shortcut Smart Keyboard Pro Dipulihkan!", Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("restore_skp_defaults_btn")
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = "Preset SKP")
                    Spacer(Modifier.width(8.dp))
                    Text("Pulihkan 40 Auto-Text Smart Keyboard Pro")
                }

                // Option 3: Paste JSON from Clipboard / Direct text
                OutlinedButton(
                    onClick = {
                        isPasteDialogOpen = true
                    },
                    modifier = Modifier.fillMaxWidth().testTag("paste_backup_json_btn")
                ) {
                    Icon(Icons.Default.ContentPaste, contentDescription = "Tempel Teks")
                    Spacer(Modifier.width(8.dp))
                    Text("Tempel Teks File Backup (.json)")
                }
            }
        }

        // Export / Cadangkan Section
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = CardDefaults.outlinedCardBorder(),
            modifier = Modifier.fillMaxWidth().testTag("export_section_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FileUpload,
                        contentDescription = "Backup",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Column {
                        Text(
                            text = "Cadangkan Data (Backup)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Simpan semua data pengaturan dan shortcut ke dalam satu file",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Save to SAF File
                    Button(
                        onClick = {
                            val sdf = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault())
                            val fileName = "smartkeyboardpro_backup_${sdf.format(Date())}.json"
                            createDocumentLauncher.launch(fileName)
                        },
                        modifier = Modifier.weight(1f).testTag("save_backup_file_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = "Simpan")
                        Spacer(Modifier.width(6.dp))
                        Text("Simpan File")
                    }

                    // Share File / Text
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val json = repository.exportBackupJson()
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, json)
                                    putExtra(Intent.EXTRA_SUBJECT, "SmartKeyboardPro Backup")
                                    type = "text/plain"
                                }
                                val shareIntent = Intent.createChooser(sendIntent, "Bagikan Cadangan Smart Keyboard Pro")
                                context.startActivity(shareIntent)
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("share_backup_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Bagikan")
                        Spacer(Modifier.width(6.dp))
                        Text("Bagikan")
                    }
                }

                // Copy to clipboard
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val json = repository.exportBackupJson()
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("SmartKeyboardPro Backup", json)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Data cadangan disalin ke clipboard!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Salin")
                    Spacer(Modifier.width(8.dp))
                    Text("Salin JSON ke Clipboard")
                }
            }
        }

        // Automatic Local Backup Settings
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Backup Lokal Otomatis",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Menyimpan salinan otomatis setiap ada penambahan atau pengubahan shortcut",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.autoBackupEnabled,
                        onCheckedChange = { onUpdateSettings(settings.copy(autoBackupEnabled = it)) }
                    )
                }

                if (autoBackupDate != null) {
                    Text(
                        text = "File Auto-Backup Terakhir: $autoBackupDate",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val file = repository.getAutoBackupFile()
                                if (file.exists()) {
                                    val json = file.readText()
                                    val result = repository.restoreFromJson(json)
                                    when (result) {
                                        is RestoreResult.Success -> {
                                            isError = false
                                            statusMessage = "Berhasil memulihkan ${result.autoTextCount} shortcut dari Auto-Backup lokal!"
                                            Toast.makeText(context, "Auto-Backup berhasil dipulihkan!", Toast.LENGTH_SHORT).show()
                                        }
                                        is RestoreResult.Error -> {
                                            isError = true
                                            statusMessage = "Gagal: ${result.message}"
                                        }
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = "Restore")
                        Spacer(Modifier.width(8.dp))
                        Text("Pulihkan dari Auto-Backup Lokal Terakhir")
                    }
                }
            }
        }
    }

    // Direct JSON Paste Dialog
    if (isPasteDialogOpen) {
        AlertDialog(
            onDismissRequest = { isPasteDialogOpen = false },
            title = { Text("Tempel Teks Backup JSON") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Tempel isi file backup (.json) yang Anda miliki di bawah ini:",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = pastedJsonText,
                        onValueChange = { pastedJsonText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .testTag("paste_json_textarea"),
                        placeholder = { Text("{\n  \"schemaVersion\": 1,\n  \"autoTexts\": [...]\n}") },
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                        maxLines = 12
                    )

                    // Quick Paste from Clipboard button
                    Button(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val item = clipboard.primaryClip?.getItemAt(0)
                            val text = item?.text?.toString()
                            if (!text.isNullOrBlank()) {
                                pastedJsonText = text
                            } else {
                                Toast.makeText(context, "Clipboard kosong", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.outlinedButtonColors()
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = "Paste", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tempel dari Clipboard", fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val result = repository.restoreFromJson(pastedJsonText)
                            isPasteDialogOpen = false
                            when (result) {
                                is RestoreResult.Success -> {
                                    isError = false
                                    statusMessage = "Berhasil memulihkan ${result.autoTextCount} shortcut dan preferensi dari teks JSON!"
                                    Toast.makeText(context, "Restore Berhasil!", Toast.LENGTH_LONG).show()
                                }
                                is RestoreResult.Error -> {
                                    isError = true
                                    statusMessage = "Gagal memulihkan: ${result.message}"
                                    Toast.makeText(context, "Gagal memulihkan JSON", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    },
                    enabled = pastedJsonText.isNotBlank(),
                    modifier = Modifier.testTag("confirm_restore_json_btn")
                ) {
                    Text("Pulihkan Sekarang")
                }
            },
            dismissButton = {
                TextButton(onClick = { isPasteDialogOpen = false }) {
                    Text("Batal")
                }
            }
        )
    }
}
