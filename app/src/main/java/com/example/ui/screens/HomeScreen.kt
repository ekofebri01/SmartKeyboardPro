package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyboard.ui.EditClipAction
import com.example.keyboard.ui.EditNavAction
import com.example.keyboard.ui.ShiftState
import com.example.keyboard.ui.SmartKeyboardView
import com.example.model.AutoTextEntry
import com.example.model.ClipboardEntry
import com.example.model.KeyboardSettings
import java.util.Locale

@Composable
fun HomeScreen(
    settings: KeyboardSettings,
    autoTextCount: Int,
    activeAutoTexts: List<AutoTextEntry>,
    clipboardItems: List<ClipboardEntry> = emptyList(),
    onNavigateToAutoText: () -> Unit,
    onNavigateToBackup: () -> Unit,
    onNavigateToThemes: () -> Unit,
    onUpdateSettings: (KeyboardSettings) -> Unit = {},
    onToggleClipboardPin: (ClipboardEntry) -> Unit = {},
    onDeleteClipboardItem: (ClipboardEntry) -> Unit = {},
    onClearUnpinnedClipboard: () -> Unit = {},
    onLearnWord: ((String) -> Unit)? = null,
    getSuggestions: ((String, List<AutoTextEntry>) -> com.example.data.prediction.SuggestionResult)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    // Testing typing state with full cursor & selection support
    var testField by remember { mutableStateOf(TextFieldValue("")) }
    var currentComposingWord by remember { mutableStateOf("") }
    var testShiftState by remember { mutableStateOf(ShiftState.OFF) }
    var testerSelectMode by remember { mutableStateOf(false) }
    var testerGestureHint by remember { mutableStateOf<String?>(null) }
    var testerGestureSnapshot by remember { mutableStateOf("") }
    var testerGestureAnchor by remember { mutableIntStateOf(0) }

    // System IME status
    var isImeEnabled by remember { mutableStateOf(false) }
    var isImeDefault by remember { mutableStateOf(false) }

    val activity = context as? androidx.activity.ComponentActivity
    DisposableEffect(activity) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                if (imm != null) {
                    val enabledList = imm.enabledInputMethodList
                    val myPackage = context.packageName
                    isImeEnabled = enabledList.any { it.packageName == myPackage }

                    val defaultIme = Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
                    isImeDefault = defaultIme != null && defaultIme.contains(myPackage)
                }
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }

    fun replaceSelection(replacement: String, selectResult: Boolean = false) {
        val text = testField.text
        val minSel = minOf(testField.selection.start, testField.selection.end).coerceIn(0, text.length)
        val maxSel = maxOf(testField.selection.start, testField.selection.end).coerceIn(0, text.length)
        val newText = text.substring(0, minSel) + replacement + text.substring(maxSel)
        val newSelection = if (selectResult) {
            TextRange(minSel, minSel + replacement.length)
        } else {
            TextRange(minSel + replacement.length)
        }
        testField = TextFieldValue(newText, newSelection)
    }

    fun computeWordDeleteCount(textBefore: String, wordSteps: Int, isSentence: Boolean): Int {
        if (textBefore.isEmpty() || (wordSteps <= 0 && !isSentence)) return 0
        var idx = textBefore.length
        if (isSentence) {
            while (idx > 0 && textBefore[idx - 1].isWhitespace() && textBefore[idx - 1] != '\n') idx--
            if (idx > 0 && textBefore[idx - 1] in charArrayOf('.', '!', '?')) idx--
            while (idx > 0 && textBefore[idx - 1] !in charArrayOf('.', '!', '?', '\n')) idx--
            while (idx < textBefore.length && textBefore[idx] == ' ') idx++
            return (textBefore.length - idx).coerceAtLeast(1)
        }
        var words = wordSteps
        while (idx > 0 && words > 0) {
            while (idx > 0 && textBefore[idx - 1].isWhitespace()) idx--
            while (idx > 0 && !textBefore[idx - 1].isWhitespace()) idx--
            words--
        }
        return (textBefore.length - idx).coerceAtLeast(0)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Device Compatibility Card (Galaxy J7 Prime & crDroid 6.21)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("device_compat_card")
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PhoneAndroid,
                            contentDescription = "Device",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Smart Keyboard Pro",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "crDroid 6.21 • Android 10 • SM-G610F",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Performa Ringan, Responsif & Cepat untuk Exynos 7870",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Setup & Activation Section
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = CardDefaults.outlinedCardBorder(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Aktivasi Keyboard Sistem",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("1. Aktifkan di Pengaturan", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(
                            text = if (isImeEnabled) "Sudah Aktif di Sistem ✓" else "Ketuk untuk membuka daftar keyboard crDroid",
                            fontSize = 12.sp,
                            color = if (isImeEnabled) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            try {
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    })
                                }
                            }
                        },
                        colors = if (isImeEnabled) ButtonDefaults.outlinedButtonColors() else ButtonDefaults.buttonColors(),
                        modifier = Modifier.testTag("enable_ime_btn")
                    ) {
                        Text(if (isImeEnabled) "Buka" else "Aktifkan")
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("2. Pilih Smart Keyboard Pro", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(
                            text = if (isImeDefault) "Keyboard Utama Aktif ✓" else "Pilih Smart Keyboard Pro sebagai default",
                            fontSize = 12.sp,
                            color = if (isImeDefault) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                            imm?.showInputMethodPicker()
                        },
                        modifier = Modifier.testTag("select_ime_btn")
                    ) {
                        Text("Pilih")
                    }
                }
            }
        }

        // Quick Stats & Direct Shortcuts
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                onClick = onNavigateToAutoText,
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.weight(1f).testTag("home_autotext_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = "Auto-Text",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "$autoTextCount Shortcut",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Auto-Text Kustom", style = MaterialTheme.typography.bodySmall)
                }
            }

            Card(
                onClick = onNavigateToBackup,
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                modifier = Modifier.weight(1f).testTag("home_backup_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Icon(
                        imageVector = Icons.Default.Restore,
                        contentDescription = "Backup",
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "File Backup",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Restore & Cadangan", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Live Interactive Keyboard Testing Box
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = CardDefaults.outlinedCardBorder(),
            modifier = Modifier.fillMaxWidth().testTag("interactive_tester_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Uji Coba Ketik & Auto-Text Langsung",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (testField.text.isNotEmpty()) {
                        TextButton(onClick = {
                            testField = TextFieldValue("")
                            currentComposingWord = ""
                        }) {
                            Text("Hapus")
                        }
                    }
                }

                // Editable Output field showing cursor & selection
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (testField.text.isEmpty()) {
                        Text(
                            text = "Ketik 'otw', 'dgn', 'thx' + spasi, geser spasi untuk kursor, atau geser backspace ke kiri...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            fontSize = 13.sp
                        )
                    }
                    BasicTextField(
                        value = testField,
                        onValueChange = { testField = it },
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 15.sp
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Embedded Live Keyboard View
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                ) {
                    val currentWordClean = currentComposingWord.trim()
                    val suggestionResult = remember(currentWordClean, activeAutoTexts, settings) {
                        if (currentWordClean.isEmpty()) {
                            com.example.data.prediction.SuggestionResult(emptyList(), null)
                        } else if (getSuggestions != null) {
                            getSuggestions(currentWordClean, activeAutoTexts)
                        } else {
                            val list = mutableListOf<String>()
                            val match = activeAutoTexts.firstOrNull { it.shortcut.equals(currentWordClean, true) }
                            if (match != null) list.add(match.replacement)
                            list.add(currentWordClean)
                            com.example.data.prediction.SuggestionResult(list, match)
                        }
                    }

                    SmartKeyboardView(
                        settings = settings,
                        suggestions = suggestionResult.suggestions,
                        matchedAutoText = suggestionResult.matchedAutoText,
                        shiftState = testShiftState,
                        imeActionLabel = "Enter",
                        clipboardItems = clipboardItems,
                        isEditSelectMode = testerSelectMode,
                        gestureDeleteHint = testerGestureHint,
                        allowFreeFloatingWindow = false,
                        onKeyPress = { char ->
                            if (char in listOf(".", ",", "!", "?", "\n")) {
                                val match = activeAutoTexts.firstOrNull { it.shortcut.equals(currentComposingWord.trim(), true) }
                                val cursor = testField.selection.start.coerceIn(0, testField.text.length)
                                if (match != null && cursor >= currentComposingWord.length) {
                                    val beforeWord = testField.text.substring(0, cursor - currentComposingWord.length)
                                    val after = testField.text.substring(cursor)
                                    val inserted = match.replacement + (if (settings.autoSpaceAfterShortcut) " " else "") + char
                                    testField = TextFieldValue(
                                        beforeWord + inserted + after,
                                        TextRange(beforeWord.length + inserted.length)
                                    )
                                } else {
                                    if (currentComposingWord.isNotBlank()) {
                                        onLearnWord?.invoke(currentComposingWord)
                                    }
                                    replaceSelection(char)
                                }
                                currentComposingWord = ""
                            } else {
                                replaceSelection(char)
                                currentComposingWord += char
                            }
                            if (testShiftState == ShiftState.ON) {
                                testShiftState = ShiftState.OFF
                            }
                        },
                        onBackspace = {
                            val t = testField.text
                            val start = minOf(testField.selection.start, testField.selection.end).coerceIn(0, t.length)
                            val end = maxOf(testField.selection.start, testField.selection.end).coerceIn(0, t.length)
                            if (start != end) {
                                replaceSelection("")
                                currentComposingWord = ""
                            } else if (start > 0) {
                                val newT = t.substring(0, start - 1) + t.substring(start)
                                testField = TextFieldValue(newT, TextRange(start - 1))
                                if (currentComposingWord.isNotEmpty()) {
                                    currentComposingWord = currentComposingWord.dropLast(1)
                                }
                            }
                        },
                        onSpace = {
                            val match = activeAutoTexts.firstOrNull { it.shortcut.equals(currentComposingWord.trim(), true) }
                            val cursor = testField.selection.start.coerceIn(0, testField.text.length)
                            if (match != null && cursor >= currentComposingWord.length) {
                                val beforeWord = testField.text.substring(0, cursor - currentComposingWord.length)
                                val after = testField.text.substring(cursor)
                                val inserted = match.replacement + if (settings.autoSpaceAfterShortcut) " " else ""
                                testField = TextFieldValue(
                                    beforeWord + inserted + after,
                                    TextRange(beforeWord.length + inserted.length)
                                )
                            } else {
                                if (currentComposingWord.isNotBlank()) {
                                    onLearnWord?.invoke(currentComposingWord)
                                }
                                replaceSelection(" ")
                            }
                            currentComposingWord = ""
                        },
                        onEnter = {
                            if (currentComposingWord.isNotBlank()) {
                                onLearnWord?.invoke(currentComposingWord)
                            }
                            replaceSelection("\n")
                            currentComposingWord = ""
                        },
                        onShiftToggle = {
                            val s = minOf(testField.selection.start, testField.selection.end).coerceIn(0, testField.text.length)
                            val e = maxOf(testField.selection.start, testField.selection.end).coerceIn(0, testField.text.length)
                            if (s < e) {
                                val selected = testField.text.substring(s, e)
                                val letters = selected.filter { it.isLetter() }
                                val isAllUpper = letters.isNotEmpty() && letters.all { it.isUpperCase() }
                                val isTitle = !isAllUpper && selected.split(Regex("\\s+")).filter { tok -> tok.any { it.isLetter() } }
                                    .all { tok ->
                                        val i = tok.indexOfFirst { it.isLetter() }
                                        i < 0 || (tok[i].isUpperCase() && tok.substring(i + 1).all { !it.isLetter() || it.isLowerCase() })
                                    }
                                val nextText = when {
                                    isAllUpper -> selected.lowercase(Locale.getDefault())
                                    isTitle -> selected.uppercase(Locale.getDefault())
                                    else -> selected.split(" ").joinToString(" ") { part ->
                                        part.lowercase(Locale.getDefault()).replaceFirstChar { it.uppercase() }
                                    }
                                }
                                replaceSelection(nextText, selectResult = true)
                            } else {
                                testShiftState = when (testShiftState) {
                                    ShiftState.OFF -> ShiftState.ON
                                    ShiftState.ON -> ShiftState.CAPS_LOCK
                                    ShiftState.CAPS_LOCK -> ShiftState.OFF
                                }
                            }
                        },
                        onSuggestionClick = { word ->
                            val cursor = testField.selection.start.coerceIn(0, testField.text.length)
                            if (cursor >= currentComposingWord.length) {
                                val beforeWord = testField.text.substring(0, cursor - currentComposingWord.length)
                                val after = testField.text.substring(cursor)
                                val inserted = word + (if (settings.autoSpaceAfterShortcut) " " else "")
                                testField = TextFieldValue(
                                    beforeWord + inserted + after,
                                    TextRange(beforeWord.length + inserted.length)
                                )
                            } else {
                                replaceSelection(word)
                            }
                            if (currentComposingWord.isNotBlank()) onLearnWord?.invoke(word)
                            currentComposingWord = ""
                        },
                        onOpenSettings = onNavigateToThemes,
                        onSwitchIme = {},
                        onMoveCursor = { offset ->
                            val newPos = (testField.selection.end + offset).coerceIn(0, testField.text.length)
                            testField = testField.copy(selection = TextRange(newPos))
                            currentComposingWord = ""
                        },
                        onGestureDeleteStart = {
                            val end = maxOf(testField.selection.start, testField.selection.end).coerceIn(0, testField.text.length)
                            testerGestureAnchor = end
                            testerGestureSnapshot = testField.text.substring(0, end)
                        },
                        onGestureDeleteUpdate = { words, isSentence ->
                            val count = computeWordDeleteCount(testerGestureSnapshot, words, isSentence)
                            testerGestureHint = when {
                                words <= 0 && !isSentence -> "Lepas untuk batal"
                                isSentence -> "Hapus 1 kalimat ($count kar)"
                                else -> "Hapus $words kata"
                            }
                            val start = (testerGestureAnchor - count).coerceAtLeast(0)
                            testField = testField.copy(selection = TextRange(start, testerGestureAnchor))
                        },
                        onGestureDeleteCommit = { words, isSentence ->
                            val count = computeWordDeleteCount(testerGestureSnapshot, words, isSentence)
                            val start = (testerGestureAnchor - count).coerceAtLeast(0)
                            if (count > 0) {
                                val newT = testField.text.removeRange(start, testerGestureAnchor)
                                testField = TextFieldValue(newT, TextRange(start))
                            } else {
                                testField = testField.copy(selection = TextRange(testerGestureAnchor))
                            }
                            testerGestureHint = null
                            currentComposingWord = ""
                        },
                        onGestureDeleteCancel = {
                            testField = testField.copy(selection = TextRange(testerGestureAnchor))
                            testerGestureHint = null
                        },
                        onPasteClipboardItem = { entry ->
                            if (entry.type == ClipboardEntry.TYPE_TEXT) {
                                replaceSelection(entry.textContent)
                            } else {
                                Toast.makeText(context, "Item gambar tersedia di Clipboard keyboard", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onToggleClipboardPin = onToggleClipboardPin,
                        onDeleteClipboardItem = onDeleteClipboardItem,
                        onClearUnpinnedClipboard = onClearUnpinnedClipboard,
                        onToggleEditSelectMode = { testerSelectMode = !testerSelectMode },
                        onEditNavAction = { action ->
                            val text = testField.text
                            val anchor = testField.selection.start.coerceIn(0, text.length)
                            val head = testField.selection.end.coerceIn(0, text.length)
                            val newHead = when (action) {
                                EditNavAction.LEFT -> (head - 1).coerceAtLeast(0)
                                EditNavAction.RIGHT -> (head + 1).coerceAtMost(text.length)
                                EditNavAction.HOME -> {
                                    val nl = text.lastIndexOf('\n', (head - 1).coerceAtLeast(0))
                                    if (nl >= 0) nl + 1 else 0
                                }
                                EditNavAction.END -> {
                                    val nl = text.indexOf('\n', head)
                                    if (nl >= 0) nl else text.length
                                }
                                EditNavAction.WORD_LEFT -> {
                                    var i = head
                                    while (i > 0 && text[i - 1].isWhitespace()) i--
                                    while (i > 0 && !text[i - 1].isWhitespace()) i--
                                    i
                                }
                                EditNavAction.WORD_RIGHT -> {
                                    var i = head
                                    while (i < text.length && !text[i].isWhitespace()) i++
                                    while (i < text.length && text[i].isWhitespace()) i++
                                    i
                                }
                                EditNavAction.UP -> (head - 20).coerceAtLeast(0)
                                EditNavAction.DOWN -> (head + 20).coerceAtMost(text.length)
                            }
                            testField = testField.copy(
                                selection = if (testerSelectMode) TextRange(anchor, newHead) else TextRange(newHead)
                            )
                        },
                        onEditClipAction = { action ->
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val s = minOf(testField.selection.start, testField.selection.end).coerceIn(0, testField.text.length)
                            val e = maxOf(testField.selection.start, testField.selection.end).coerceIn(0, testField.text.length)
                            when (action) {
                                EditClipAction.SELECT_ALL -> {
                                    testField = testField.copy(selection = TextRange(0, testField.text.length))
                                    testerSelectMode = true
                                }
                                EditClipAction.COPY -> {
                                    if (s < e) {
                                        cm?.setPrimaryClip(ClipData.newPlainText("SmartKeyboard", testField.text.substring(s, e)))
                                        Toast.makeText(context, "Teks disalin", Toast.LENGTH_SHORT).show()
                                    }
                                    testerSelectMode = false
                                }
                                EditClipAction.CUT -> {
                                    if (s < e) {
                                        cm?.setPrimaryClip(ClipData.newPlainText("SmartKeyboard", testField.text.substring(s, e)))
                                        replaceSelection("")
                                    }
                                    testerSelectMode = false
                                }
                                EditClipAction.PASTE -> {
                                    val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                                    if (!clipText.isNullOrEmpty()) replaceSelection(clipText)
                                    testerSelectMode = false
                                }
                            }
                        },
                        onUpdateSettings = onUpdateSettings
                    )
                }
            }
        }
    }
}
