package com.example.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.model.CustomWordEntry
import com.example.model.KeyboardSettings
import com.example.update.UpdateUiState
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    repository: com.example.data.repository.KeyboardRepository,
    settings: KeyboardSettings,
    onUpdateSettings: (KeyboardSettings) -> Unit,
    customWords: List<CustomWordEntry> = emptyList(),
    onAddCustomWord: ((String) -> Unit)? = null,
    onDeleteCustomWord: ((CustomWordEntry) -> Unit)? = null,
    onClearCustomWords: (() -> Unit)? = null,
    updateState: UpdateUiState = UpdateUiState.Idle,
    onCheckUpdates: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var showDictionaryDialog by remember { mutableStateOf(false) }
    var showReleaseNotesDialog by remember { mutableStateOf(false) }

    fun testVibrate(ms: Int) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(ms.toLong(), VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(ms.toLong())
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Typing & Prediction Settings
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = CardDefaults.outlinedCardBorder(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Prediksi Teks & Auto-Text",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                // Prediction Enabled
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Saran & Prediksi Kata", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Tampilkan bilah saran kata & pintasan Auto-Text di atas keyboard",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.predictionEnabled,
                        onCheckedChange = { onUpdateSettings(settings.copy(predictionEnabled = it)) }
                    )
                }

                HorizontalDivider()

                // Auto-Capitalize
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Kapitalisasi Otomatis", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Otomatis huruf besar di awal kalimat dan setelah tanda titik",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.autoCapitalize,
                        onCheckedChange = { onUpdateSettings(settings.copy(autoCapitalize = it)) }
                    )
                }

                HorizontalDivider()

                // Auto-space after shortcut expansion
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Spasi Otomatis Setelah Auto-Text", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Menambahkan spasi otomatis setelah shortcut diganti dengan teks panjang",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.autoSpaceAfterShortcut,
                        onCheckedChange = { onUpdateSettings(settings.copy(autoSpaceAfterShortcut = it)) }
                    )
                }

                HorizontalDivider()

                // Auto-Learn Words
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pelajari Kata Baru Otomatis", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Otomatis menyimpan kata yang Anda ketik ke kamus pribadi agar muncul di saran preview berikutnya",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.autoLearnWords,
                        onCheckedChange = { onUpdateSettings(settings.copy(autoLearnWords = it)) },
                        modifier = Modifier.testTag("auto_learn_words_toggle")
                    )
                }

                OutlinedButton(
                    onClick = { showDictionaryDialog = true },
                    modifier = Modifier.fillMaxWidth().testTag("manage_dictionary_btn"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.MenuBook, contentDescription = "Kamus", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Kelola Kamus")
                }
            }
        }

        if (showDictionaryDialog) {
            DictionarySettingsDialog(
                repository = repository,
                onDismiss = { showDictionaryDialog = false }
            )
        }


        // Haptic & Vibration Settings
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = CardDefaults.outlinedCardBorder(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Umpan Balik Haptik & Getaran",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                // Vibrate toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Getar Saat Tekan Tombol", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Respons haptik nyaman untuk mengetik responsif",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.vibrateOnPress,
                        onCheckedChange = { onUpdateSettings(settings.copy(vibrateOnPress = it)) },
                        modifier = Modifier.testTag("vibrate_toggle")
                    )
                }

                if (settings.vibrateOnPress) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Durasi Getaran Haptik: ${settings.vibrationDurationMs} ms")
                            TextButton(onClick = { testVibrate(settings.vibrationDurationMs) }) {
                                Icon(Icons.Default.Vibration, contentDescription = "Test", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Tes Getar")
                            }
                        }
                        Slider(
                            value = settings.vibrationDurationMs.toFloat(),
                            onValueChange = { onUpdateSettings(settings.copy(vibrationDurationMs = it.toInt())) },
                            valueRange = 5f..80f,
                            steps = 14,
                            modifier = Modifier.testTag("vibration_duration_slider")
                        )
                    }
                }

                HorizontalDivider()

                // Sound feedback
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bunyi Saat Tekan Tombol", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Bunyi klik mekanik standar Android",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.soundOnPress,
                        onCheckedChange = { onUpdateSettings(settings.copy(soundOnPress = it)) }
                    )
                }
            }
        }

        // crDroid / J7 Prime Optimization Note
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Speed, contentDescription = "Performance", tint = MaterialTheme.colorScheme.primary)
                    Text("Optimasi Samsung Galaxy J7 Prime", fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "Aplikasi ini dirancang khusus tanpa proses background berat. Sangat hemat daya baterai dan lancar dijalankan di custom ROM crDroid 6.21 (Android 10) dengan arsitektur Exynos 7870.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // App Version, What's New & Changelog Card
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = CardDefaults.outlinedCardBorder(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("about_changelog_card")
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NewReleases,
                            contentDescription = "Info Versi & Pembaruan",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Smart Keyboard Pro",
                                fontWeight = FontWeight.Bold
                            )
                            val statusText = when (updateState) {
                                is UpdateUiState.Available -> "Tersedia v${updateState.release.versionName} di GitHub"
                                is UpdateUiState.Checking -> "Memeriksa pembaruan..."
                                is UpdateUiState.Downloading -> {
                                    val pct = updateState.progressFraction?.let { "${(it * 100).toInt()}%" } ?: "..."
                                    "Mengunduh v${updateState.release.versionName} ($pct)"
                                }
                                is UpdateUiState.ReadyToInstall -> "v${updateState.release.versionName} siap dipasang"
                                is UpdateUiState.UpToDate -> "v${BuildConfig.VERSION_NAME} • Paling baru ✓"
                                else -> "Versi ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
                            }
                            Text(
                                text = statusText,
                                fontSize = 12.sp,
                                color = if (updateState is UpdateUiState.Available ||
                                    updateState is UpdateUiState.Downloading ||
                                    updateState is UpdateUiState.ReadyToInstall
                                ) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onCheckUpdates != null) {
                        Button(
                            onClick = onCheckUpdates,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("check_updates_btn")
                        ) {
                            Icon(
                                imageVector = if (updateState is UpdateUiState.ReadyToInstall) {
                                    Icons.Default.InstallMobile
                                } else {
                                    Icons.Default.SystemUpdate
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            val btnText = when (updateState) {
                                is UpdateUiState.Available -> "Update Tersedia"
                                is UpdateUiState.Downloading -> "Progres Unduhan"
                                is UpdateUiState.ReadyToInstall -> "Pasang Update"
                                else -> "Cek Pembaruan"
                            }
                            Text(btnText)
                        }
                    }
                    FilledTonalButton(
                        onClick = { showReleaseNotesDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("open_changelog_btn")
                    ) {
                        Text("What's New")
                    }
                }
            }
        }
    }

    if (showDictionaryDialog) {
        LearnedDictionaryDialog(
            customWords = customWords,
            onDismiss = { showDictionaryDialog = false },
            onAddWord = { word -> onAddCustomWord?.invoke(word) },
            onDeleteWord = { entry -> onDeleteCustomWord?.invoke(entry) },
            onClearAll = { onClearCustomWords?.invoke() }
        )
    }

    if (showReleaseNotesDialog) {
        ReleaseNotesDialog(
            onDismiss = { showReleaseNotesDialog = false }
        )
    }
}

@Composable
fun ReleaseNotesDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }

    val whatsNewText = remember {
        runCatching {
            context.assets.open("WHATSNEW.md").bufferedReader().use { it.readText() }
        }.getOrElse {
            "Versi ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})\nBelum ada catatan pembaruan."
        }
    }

    val changelogText = remember {
        runCatching {
            context.assets.open("CHANGELOG.md").bufferedReader().use { it.readText() }
        }.getOrElse {
            "Riwayat perubahan versi tidak tersedia."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.NewReleases,
                    contentDescription = "Pembaruan",
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Pembaruan Aplikasi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} • Build ${BuildConfig.VERSION_CODE}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("What's New") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Changelog") }
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 4.dp)
                ) {
                    Text(
                        text = if (selectedTab == 0) whatsNewText else changelogText,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}

@Composable
fun LearnedDictionaryDialog(
    customWords: List<CustomWordEntry>,
    onDismiss: () -> Unit,
    onAddWord: (String) -> Unit,
    onDeleteWord: (CustomWordEntry) -> Unit,
    onClearAll: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var newWordInput by remember { mutableStateOf("") }

    val filteredWords = remember(customWords, searchQuery) {
        if (searchQuery.isBlank()) customWords
        else customWords.filter { it.word.contains(searchQuery.trim(), ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.MenuBook, contentDescription = "Kamus", tint = MaterialTheme.colorScheme.primary)
                Text("Kamus Kata Pribadi (${customWords.size})", style = MaterialTheme.typography.titleMedium)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Kata-kata di bawah ini dipelajari otomatis saat Anda mengetik atau dapat ditambahkan secara manual:",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Add Word input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newWordInput,
                        onValueChange = { newWordInput = it },
                        placeholder = { Text("Tambah kata manual...", fontSize = 13.sp) },
                        modifier = Modifier.weight(1f).testTag("add_custom_word_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )
                    Button(
                        onClick = {
                            if (newWordInput.isNotBlank()) {
                                onAddWord(newWordInput.trim())
                                newWordInput = ""
                            }
                        },
                        enabled = newWordInput.isNotBlank(),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("add_custom_word_btn")
                    ) {
                        Text("Tambah", fontSize = 12.sp)
                    }
                }

                // Search Bar if list is large
                if (customWords.size > 5) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Cari kata dalam kamus...", fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )
                }

                // List of words
                if (filteredWords.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (customWords.isEmpty()) "Belum ada kata yang dipelajari.\nKetik kalimat di keyboard untuk mulai belajar!" else "Tidak ada kata yang cocok.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredWords, key = { it.id }) { entry ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.word,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            text = "Dipakai ${entry.frequency} kali",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteWord(entry) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Hapus",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        },
        dismissButton = {
            if (customWords.isNotEmpty()) {
                TextButton(
                    onClick = onClearAll,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Hapus Semua")
                }
            }
        }
    )
}

@Composable
fun DictionarySettingsDialog(
    repository: com.example.data.repository.KeyboardRepository,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val dictionaryManager = repository.dictionaryManager
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<com.example.data.dictionary.DownloadStatus>(com.example.data.dictionary.DownloadStatus.Idle) }

    LaunchedEffect(Unit) {
        dictionaryManager.downloadStatus.collect { status = it }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kelola Kamus") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                com.example.data.dictionary.DictionaryLanguage.values().forEach { lang ->
                    val isInstalled = dictionaryManager.isDictionaryInstalled(lang)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(lang.displayName)
                        if (isInstalled) {
                            TextButton(onClick = { 
                                dictionaryManager.deleteDictionary(lang)
                                // Trigger refresh if needed
                            }) {
                                Text("Hapus", color = MaterialTheme.colorScheme.error)
                            }
                        } else {
                            Button(onClick = {
                                scope.launch {
                                    dictionaryManager.downloadDictionary(lang) { _, _ -> }
                                }
                            }) {
                                Text("Download")
                            }
                        }
                    }
                }
                
                if (status is com.example.data.dictionary.DownloadStatus.Downloading) {
                    val s = status as com.example.data.dictionary.DownloadStatus.Downloading
                    Text(s.message, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}
