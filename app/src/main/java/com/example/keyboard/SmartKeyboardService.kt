package com.example.keyboard

import android.content.ClipDescription
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import android.widget.Toast
import androidx.compose.runtime.*
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import com.example.SmartKeyboardApp
import com.example.data.prediction.SuggestionResult
import com.example.data.repository.KeyboardRepository
import com.example.keyboard.ui.EditClipAction
import com.example.keyboard.ui.EditNavAction
import com.example.keyboard.ui.ShiftState
import com.example.keyboard.ui.SmartKeyboardView
import com.example.model.AutoTextEntry
import com.example.model.ClipboardEntry
import com.example.model.KeyboardSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Locale

class SmartKeyboardService : LifecycleInputMethodService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var repository: KeyboardRepository

    private var currentWord = StringBuilder()
    private val currentSuggestions = mutableStateListOf<String>()
    private var matchedAutoTextState = mutableStateOf<AutoTextEntry?>(null)
    private var shiftState = mutableStateOf(ShiftState.OFF)
    private var imeActionLabel = mutableStateOf("Enter")
    private var isEditSelectMode = mutableStateOf(false)
    private var gestureDeleteHint = mutableStateOf<String?>(null)

    // Gesture delete session state
    private var gestureSnapshotBefore: String = ""
    private var gestureAnchorEnd: Int = -1
    private var lastGestureStep: Int = -1

    // Floating keyboard bounds in window coordinates for touch passthrough
    @Volatile
    private var floatingBoundsRect: Rect? = null
    private var rootComposeView: ComposeView? = null

    private var vibrator: Vibrator? = null
    private var audioManager: AudioManager? = null

    override fun onCreate() {
        super.onCreate()
        repository = (applicationContext as? SmartKeyboardApp)?.repository
            ?: KeyboardRepository(applicationContext)
        repository.clipboardManager.startListening()

        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        val isFloating = repository.settingsFlow.value.layoutMode == KeyboardSettings.LAYOUT_FLOATING
        val bounds = floatingBoundsRect
        val viewHeight = rootComposeView?.height ?: 0
        if (isFloating && bounds != null && !bounds.isEmpty && viewHeight > 0) {
            outInsets.contentTopInsets = viewHeight
            outInsets.visibleTopInsets = viewHeight
            outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
            outInsets.touchableRegion.set(bounds)
        }
    }

    override fun onCreateInputView(): View {
        val composeView = ComposeView(this)
        rootComposeView = composeView
        setupViewTree(composeView)

        composeView.setContent {
            val settings by repository.settingsFlow.collectAsState()
            val cachedAutoTexts by repository.cachedAutoTexts.collectAsState()
            val clipboardItems by repository.clipboardItemsFlow.collectAsState(initial = emptyList())

            val suggestions = remember { currentSuggestions }
            val matchedAutoText by remember { matchedAutoTextState }
            val currentShift by remember { shiftState }
            val actionLabel by remember { imeActionLabel }
            val editSelectActive by remember { isEditSelectMode }
            val deleteHint by remember { gestureDeleteHint }

            SmartKeyboardView(
                settings = settings,
                suggestions = suggestions.toList(),
                matchedAutoText = matchedAutoText,
                shiftState = currentShift,
                imeActionLabel = actionLabel,
                clipboardItems = clipboardItems,
                isEditSelectMode = editSelectActive,
                gestureDeleteHint = deleteHint,
                allowFreeFloatingWindow = true,
                onKeyPress = { text ->
                    handleKeyPress(text, settings, cachedAutoTexts)
                },
                onBackspace = {
                    handleBackspace(settings, cachedAutoTexts)
                },
                onSpace = {
                    handleSpace(settings, cachedAutoTexts)
                },
                onEnter = {
                    handleEnter(settings)
                },
                onShiftToggle = {
                    toggleShiftOrCycleCase(settings)
                },
                onSuggestionClick = { word ->
                    applySuggestion(word, settings)
                },
                onOpenSettings = {
                    openSettingsActivity()
                },
                onSwitchIme = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        switchToNextInputMethod(false)
                    }
                },
                onMoveCursor = { offset ->
                    moveCursorBySpaceDrag(offset, settings)
                },
                onGestureDeleteStart = {
                    startGestureDelete(settings)
                },
                onGestureDeleteUpdate = { wordSteps, isSentence ->
                    updateGestureDelete(wordSteps, isSentence, settings)
                },
                onGestureDeleteCommit = { wordSteps, isSentence ->
                    commitGestureDelete(wordSteps, isSentence, settings, cachedAutoTexts)
                },
                onGestureDeleteCancel = {
                    cancelGestureDelete()
                },
                onPasteClipboardItem = { entry ->
                    pasteClipboardEntry(entry, settings)
                },
                onToggleClipboardPin = { entry ->
                    serviceScope.launch { repository.clipboardManager.togglePin(entry) }
                },
                onDeleteClipboardItem = { entry ->
                    serviceScope.launch { repository.clipboardManager.deleteEntry(entry) }
                },
                onClearUnpinnedClipboard = {
                    serviceScope.launch { repository.clipboardManager.clearUnpinned() }
                },
                onToggleEditSelectMode = {
                    isEditSelectMode.value = !isEditSelectMode.value
                    playTickFeedback(settings)
                },
                onEditNavAction = { action ->
                    handleEditNavAction(action, settings)
                },
                onEditClipAction = { action ->
                    handleEditClipAction(action, settings)
                },
                onUpdateSettings = { updated ->
                    serviceScope.launch { repository.updateSettings(updated) }
                },
                onFloatingBoundsChanged = { rect ->
                    val changed = floatingBoundsRect != rect
                    floatingBoundsRect = rect
                    if (changed) {
                        window?.window?.decorView?.requestLayout()
                    }
                }
            )
        }

        return composeView
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        currentWord.clear()
        currentSuggestions.clear()
        matchedAutoTextState.value = null
        isEditSelectMode.value = false
        gestureDeleteHint.value = null
        repository.clipboardManager.captureCurrentPrimaryClip()

        imeActionLabel.value = when (attribute?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)) {
            EditorInfo.IME_ACTION_SEARCH -> "Search"
            EditorInfo.IME_ACTION_GO -> "Go"
            EditorInfo.IME_ACTION_SEND -> "Send"
            EditorInfo.IME_ACTION_NEXT -> "Next"
            EditorInfo.IME_ACTION_DONE -> "Done"
            else -> "Enter"
        }

        val settings = repository.settingsFlow.value
        if (settings.autoCapitalize) {
            shiftState.value = ShiftState.ON
        }

        updatePredictions(settings, repository.cachedAutoTexts.value)
    }

    private fun handleKeyPress(text: String, settings: KeyboardSettings, activeAutoTexts: List<AutoTextEntry>) {
        playFeedback(settings)
        val ic: InputConnection = currentInputConnection ?: return

        if (text in listOf(".", ",", "!", "?", ":", ";", "\n")) {
            val wordToTest = currentWord.toString().trim()
            val autoTextMatch = activeAutoTexts.firstOrNull {
                it.shortcut.equals(wordToTest, ignoreCase = true)
            }

            if (autoTextMatch != null) {
                ic.deleteSurroundingText(wordToTest.length, 0)
                ic.commitText(autoTextMatch.replacement, 1)
                if (settings.autoSpaceAfterShortcut) {
                    ic.commitText(" ", 1)
                }
            } else if (settings.autoLearnWords && wordToTest.isNotEmpty()) {
                serviceScope.launch {
                    repository.learnWord(wordToTest)
                }
            }

            ic.commitText(text, 1)
            currentWord.clear()
            currentSuggestions.clear()
            matchedAutoTextState.value = null

            if (settings.autoCapitalize && (text == "." || text == "!" || text == "?")) {
                shiftState.value = ShiftState.ON
            }
            return
        }

        ic.commitText(text, 1)
        currentWord.append(text)

        if (shiftState.value == ShiftState.ON) {
            shiftState.value = ShiftState.OFF
        }

        updatePredictions(settings, activeAutoTexts)
    }

    private fun handleSpace(settings: KeyboardSettings, activeAutoTexts: List<AutoTextEntry>) {
        playFeedback(settings)
        val ic = currentInputConnection ?: return

        val wordToTest = currentWord.toString().trim()
        val autoTextMatch = activeAutoTexts.firstOrNull {
            it.shortcut.equals(wordToTest, ignoreCase = true)
        }

        if (autoTextMatch != null) {
            ic.deleteSurroundingText(wordToTest.length, 0)
            ic.commitText(autoTextMatch.replacement, 1)
            if (settings.autoSpaceAfterShortcut) {
                ic.commitText(" ", 1)
            }
        } else {
            if (wordToTest.isNotEmpty()) {
                serviceScope.launch {
                    repository.learnWord(wordToTest)
                }
            }
            ic.commitText(" ", 1)
        }

        currentWord.clear()
        matchedAutoTextState.value = null
        updatePredictions(settings, activeAutoTexts)
    }

    private fun handleBackspace(settings: KeyboardSettings, activeAutoTexts: List<AutoTextEntry>) {
        playFeedback(settings)
        val ic = currentInputConnection ?: return

        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
            currentWord.clear()
        } else {
            if (currentWord.isNotEmpty()) {
                currentWord.deleteCharAt(currentWord.length - 1)
            }
            ic.deleteSurroundingText(1, 0)
        }
        updatePredictions(settings, activeAutoTexts)
    }

    private fun handleEnter(settings: KeyboardSettings) {
        playFeedback(settings)
        val ic = currentInputConnection ?: return

        val wordToTest = currentWord.toString().trim()
        if (wordToTest.isNotEmpty()) {
            serviceScope.launch { repository.learnWord(wordToTest) }
        }

        currentWord.clear()
        currentSuggestions.clear()
        matchedAutoTextState.value = null

        val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
        if (action != null && action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(action)
        } else {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
    }

    private fun toggleShiftOrCycleCase(settings: KeyboardSettings) {
        val ic = currentInputConnection
        val selected = ic?.getSelectedText(0)?.toString()
        if (ic != null && !selected.isNullOrEmpty()) {
            playTickFeedback(settings)
            val transformed = cycleCaseFormat(selected)
            val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)
            ic.beginBatchEdit()
            ic.commitText(transformed, 1)
            if (extracted != null && extracted.selectionStart >= 0 && extracted.selectionEnd >= 0) {
                val start = minOf(extracted.selectionStart, extracted.selectionEnd).coerceAtLeast(0)
                ic.setSelection(start, start + transformed.length)
            }
            ic.endBatchEdit()
            return
        }

        shiftState.value = when (shiftState.value) {
            ShiftState.OFF -> ShiftState.ON
            ShiftState.ON -> ShiftState.CAPS_LOCK
            ShiftState.CAPS_LOCK -> ShiftState.OFF
        }
    }

    private fun cycleCaseFormat(text: String): String {
        val letters = text.filter { it.isLetter() }
        if (letters.isEmpty()) return text
        val isAllUpper = letters.all { it.isUpperCase() }
        val isTitleCase = !isAllUpper && text.split(Regex("\\s+"))
            .filter { token -> token.any { it.isLetter() } }
            .all { token ->
                val firstLetterIdx = token.indexOfFirst { it.isLetter() }
                if (firstLetterIdx < 0) true
                else {
                    val firstUpper = token[firstLetterIdx].isUpperCase()
                    val restLower = token.substring(firstLetterIdx + 1).all { !it.isLetter() || it.isLowerCase() }
                    firstUpper && restLower
                }
            }

        return when {
            isAllUpper -> text.lowercase(Locale.getDefault())
            isTitleCase -> text.uppercase(Locale.getDefault())
            else -> toTitleCase(text)
        }
    }

    private fun toTitleCase(text: String): String {
        val sb = StringBuilder(text.length)
        var capitalizeNext = true
        for (ch in text) {
            if (ch.isLetter()) {
                sb.append(if (capitalizeNext) ch.uppercaseChar() else ch.lowercaseChar())
                capitalizeNext = false
            } else {
                sb.append(ch)
                if (ch.isWhitespace() || ch == '-' || ch == '/' || ch == '(') {
                    capitalizeNext = true
                }
            }
        }
        return sb.toString()
    }

    private fun moveCursorBySpaceDrag(offset: Int, settings: KeyboardSettings) {
        val ic = currentInputConnection ?: return
        currentWord.clear()
        matchedAutoTextState.value = null
        playTickFeedback(settings)
        val keyCode = if (offset < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
        sendKeyTap(ic, keyCode, withShift = false)
    }

    private fun startGestureDelete(settings: KeyboardSettings) {
        val ic = currentInputConnection ?: return
        gestureSnapshotBefore = ic.getTextBeforeCursor(600, 0)?.toString() ?: ""
        val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)
        gestureAnchorEnd = if (extracted != null && extracted.selectionEnd >= 0) {
            maxOf(extracted.selectionStart, extracted.selectionEnd)
        } else {
            -1
        }
        lastGestureStep = -1
        playTickFeedback(settings)
    }

    private fun updateGestureDelete(wordSteps: Int, isSentenceMode: Boolean, settings: KeyboardSettings) {
        val ic = currentInputConnection ?: return
        val charCount = computeDeleteCharCount(gestureSnapshotBefore, wordSteps, isSentenceMode)

        gestureDeleteHint.value = when {
            wordSteps <= 0 && !isSentenceMode -> "Lepas untuk batal"
            isSentenceMode -> "Hapus 1 kalimat ($charCount kar)"
            else -> "Hapus $wordSteps kata"
        }

        if (gestureAnchorEnd >= 0) {
            val start = (gestureAnchorEnd - charCount).coerceAtLeast(0)
            ic.setSelection(start, gestureAnchorEnd)
        }

        if (wordSteps != lastGestureStep) {
            lastGestureStep = wordSteps
            playTickFeedback(settings)
        }
    }

    private fun commitGestureDelete(
        wordSteps: Int,
        isSentenceMode: Boolean,
        settings: KeyboardSettings,
        activeAutoTexts: List<AutoTextEntry>
    ) {
        val ic = currentInputConnection ?: run {
            gestureDeleteHint.value = null
            return
        }
        val charCount = computeDeleteCharCount(gestureSnapshotBefore, wordSteps, isSentenceMode)
        if (charCount > 0) {
            if (gestureAnchorEnd >= 0) {
                val start = (gestureAnchorEnd - charCount).coerceAtLeast(0)
                ic.setSelection(start, gestureAnchorEnd)
                ic.commitText("", 1)
            } else {
                ic.deleteSurroundingText(charCount, 0)
            }
            playFeedback(settings)
        } else if (gestureAnchorEnd >= 0) {
            ic.setSelection(gestureAnchorEnd, gestureAnchorEnd)
        }
        currentWord.clear()
        gestureSnapshotBefore = ""
        gestureAnchorEnd = -1
        lastGestureStep = -1
        gestureDeleteHint.value = null
        updatePredictions(settings, activeAutoTexts)
    }

    private fun cancelGestureDelete() {
        val ic = currentInputConnection
        if (ic != null && gestureAnchorEnd >= 0) {
            ic.setSelection(gestureAnchorEnd, gestureAnchorEnd)
        }
        gestureSnapshotBefore = ""
        gestureAnchorEnd = -1
        lastGestureStep = -1
        gestureDeleteHint.value = null
    }

    private fun computeDeleteCharCount(textBefore: String, wordSteps: Int, isSentenceMode: Boolean): Int {
        if (textBefore.isEmpty() || (wordSteps <= 0 && !isSentenceMode)) return 0
        var idx = textBefore.length

        if (isSentenceMode) {
            // Skip trailing whitespace first
            while (idx > 0 && textBefore[idx - 1].isWhitespace() && textBefore[idx - 1] != '\n') {
                idx--
            }
            if (idx > 0 && textBefore[idx - 1] in charArrayOf('.', '!', '?')) {
                idx--
            }
            while (idx > 0) {
                val ch = textBefore[idx - 1]
                if (ch == '.' || ch == '!' || ch == '?' || ch == '\n') {
                    break
                }
                idx--
            }
            // Trim leading spaces after punctuation if any
            while (idx < textBefore.length && textBefore[idx] == ' ') {
                idx++
            }
            return (textBefore.length - idx).coerceAtLeast(1)
        }

        var wordsRemaining = wordSteps
        while (idx > 0 && wordsRemaining > 0) {
            while (idx > 0 && textBefore[idx - 1].isWhitespace()) {
                if (textBefore[idx - 1] == '\n' && idx == textBefore.length) {
                    return 1
                }
                idx--
            }
            while (idx > 0 && !textBefore[idx - 1].isWhitespace()) {
                idx--
            }
            wordsRemaining--
        }
        return (textBefore.length - idx).coerceAtLeast(0)
    }

    private fun handleEditNavAction(action: EditNavAction, settings: KeyboardSettings) {
        val ic = currentInputConnection ?: return
        playTickFeedback(settings)
        val selecting = isEditSelectMode.value
        when (action) {
            EditNavAction.UP -> sendKeyTap(ic, KeyEvent.KEYCODE_DPAD_UP, withShift = selecting)
            EditNavAction.DOWN -> sendKeyTap(ic, KeyEvent.KEYCODE_DPAD_DOWN, withShift = selecting)
            EditNavAction.LEFT -> sendKeyTap(ic, KeyEvent.KEYCODE_DPAD_LEFT, withShift = selecting)
            EditNavAction.RIGHT -> sendKeyTap(ic, KeyEvent.KEYCODE_DPAD_RIGHT, withShift = selecting)
            EditNavAction.HOME -> sendKeyTap(ic, KeyEvent.KEYCODE_MOVE_HOME, withShift = selecting)
            EditNavAction.END -> sendKeyTap(ic, KeyEvent.KEYCODE_MOVE_END, withShift = selecting)
            EditNavAction.WORD_LEFT -> sendKeyTap(ic, KeyEvent.KEYCODE_DPAD_LEFT, withShift = selecting, withCtrl = true)
            EditNavAction.WORD_RIGHT -> sendKeyTap(ic, KeyEvent.KEYCODE_DPAD_RIGHT, withShift = selecting, withCtrl = true)
        }
    }

    private fun handleEditClipAction(action: EditClipAction, settings: KeyboardSettings) {
        val ic = currentInputConnection ?: return
        playFeedback(settings)
        when (action) {
            EditClipAction.SELECT_ALL -> {
                ic.performContextMenuAction(android.R.id.selectAll)
                isEditSelectMode.value = true
            }
            EditClipAction.CUT -> {
                ic.performContextMenuAction(android.R.id.cut)
                isEditSelectMode.value = false
                serviceScope.launch {
                    kotlinx.coroutines.delay(120L)
                    repository.clipboardManager.captureCurrentPrimaryClip()
                }
            }
            EditClipAction.COPY -> {
                ic.performContextMenuAction(android.R.id.copy)
                isEditSelectMode.value = false
                serviceScope.launch {
                    kotlinx.coroutines.delay(120L)
                    repository.clipboardManager.captureCurrentPrimaryClip()
                }
            }
            EditClipAction.PASTE -> {
                ic.performContextMenuAction(android.R.id.paste)
                isEditSelectMode.value = false
            }
        }
    }

    private fun sendKeyTap(ic: InputConnection, keyCode: Int, withShift: Boolean, withCtrl: Boolean = false) {
        val now = SystemClock.uptimeMillis()
        var meta = 0
        if (withShift) {
            meta = meta or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SHIFT_LEFT, 0, meta))
        }
        if (withCtrl) {
            meta = meta or KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_CTRL_LEFT, 0, meta))
        }
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, meta))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, meta))
        if (withCtrl) {
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_CTRL_LEFT, 0, 0))
        }
        if (withShift) {
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SHIFT_LEFT, 0, 0))
        }
    }

    private fun pasteClipboardEntry(entry: ClipboardEntry, settings: KeyboardSettings) {
        playFeedback(settings)
        val ic = currentInputConnection ?: return
        if (entry.type == ClipboardEntry.TYPE_TEXT) {
            ic.commitText(entry.textContent, 1)
            currentWord.clear()
            updatePredictions(settings, repository.cachedAutoTexts.value)
            return
        }

        val uri = repository.clipboardManager.copyEntryToSystemClipboard(entry)
        val editorInfo = currentInputEditorInfo
        if (uri != null && editorInfo != null) {
            val acceptedMimes = EditorInfoCompat.getContentMimeTypes(editorInfo)
            val supportsImage = acceptedMimes.any {
                it.equals("image/*", ignoreCase = true) ||
                    it.equals("image/jpeg", ignoreCase = true) ||
                    it.equals("image/png", ignoreCase = true)
            }
            if (supportsImage) {
                val contentInfo = InputContentInfoCompat(
                    uri,
                    ClipDescription("SmartKeyboardImage", arrayOf("image/jpeg")),
                    null
                )
                val committed = InputConnectionCompat.commitContent(
                    ic,
                    editorInfo,
                    contentInfo,
                    InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,
                    null
                )
                if (committed) return
            }
        }
        Toast.makeText(
            this,
            "Gambar disalin ke clipboard — tempel lewat menu Tempel aplikasi",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun applySuggestion(replacement: String, settings: KeyboardSettings) {
        playFeedback(settings)
        val ic = currentInputConnection ?: return

        val isPunctuationSymbol = replacement in listOf("?", "!", ":", "&", ",", ".")

        if (currentWord.isNotEmpty()) {
            ic.deleteSurroundingText(currentWord.length, 0)
        }
        ic.commitText(replacement, 1)
        if (settings.autoSpaceAfterShortcut && !isPunctuationSymbol) {
            ic.commitText(" ", 1)
        }

        if (settings.autoLearnWords && replacement.isNotEmpty() && !isPunctuationSymbol) {
            serviceScope.launch {
                repository.learnWord(replacement)
            }
        }

        currentWord.clear()
        matchedAutoTextState.value = null
        val cachedAutoTexts = repository.cachedAutoTexts.value
        updatePredictions(settings, cachedAutoTexts)
    }

    private fun updatePredictions(settings: KeyboardSettings, activeAutoTexts: List<AutoTextEntry>) {
        if (!settings.predictionEnabled) {
            currentSuggestions.clear()
            matchedAutoTextState.value = null
            return
        }

        if (currentWord.isEmpty()) {
            currentSuggestions.clear()
            currentSuggestions.addAll(listOf("?", "!", ":", "&", ",", "."))
            matchedAutoTextState.value = null
            return
        }

        val prefix = currentWord.toString()
        val result: SuggestionResult = repository.predictionEngine.getSuggestions(prefix, activeAutoTexts)

        currentSuggestions.clear()
        currentSuggestions.addAll(result.suggestions)
        matchedAutoTextState.value = result.matchedAutoText
    }

    private fun playFeedback(settings: KeyboardSettings) {
        if (settings.vibrateOnPress && vibrator != null) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(
                        VibrationEffect.createOneShot(
                            settings.vibrationDurationMs.toLong().coerceAtLeast(5L),
                            VibrationEffect.DEFAULT_AMPLITUDE
                        )
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(settings.vibrationDurationMs.toLong().coerceAtLeast(5L))
                }
            } catch (_: Exception) {
            }
        }

        if (settings.soundOnPress && audioManager != null) {
            try {
                audioManager?.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, settings.soundVolume)
            } catch (_: Exception) {
            }
        }
    }

    private fun playTickFeedback(settings: KeyboardSettings) {
        if (settings.vibrateOnPress && vibrator != null) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(8L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(8L)
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun openSettingsActivity() {
        val intent = Intent(this, com.example.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        startActivity(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
