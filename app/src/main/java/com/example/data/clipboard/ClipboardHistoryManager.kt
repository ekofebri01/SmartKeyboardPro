package com.example.data.clipboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.db.ClipboardDao
import com.example.model.ClipboardEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ClipboardHistoryManager(
    private val context: Context,
    private val clipboardDao: ClipboardDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val systemClipboard =
        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager

    private val imagesDir: File by lazy {
        File(context.filesDir, "clipboard_images").apply { if (!exists()) mkdirs() }
    }

    @Volatile
    private var isListening = false

    @Volatile
    private var lastSignature: String? = null

    @Volatile
    private var lastSignatureTimeMs: Long = 0L

    @Volatile
    private var ignoreNextText: String? = null

    val clipboardItemsFlow: Flow<List<ClipboardEntry>> = clipboardDao.getAllFlow()

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        captureCurrentPrimaryClip()
    }

    fun startListening() {
        if (isListening || systemClipboard == null) return
        try {
            systemClipboard.addPrimaryClipChangedListener(clipListener)
            isListening = true
            captureCurrentPrimaryClip()
        } catch (_: Exception) {
        }
    }

    fun stopListening() {
        if (!isListening || systemClipboard == null) return
        try {
            systemClipboard.removePrimaryClipChangedListener(clipListener)
        } catch (_: Exception) {
        } finally {
            isListening = false
        }
    }

    fun captureCurrentPrimaryClip() {
        val cm = systemClipboard ?: return
        val clip = try {
            cm.primaryClip
        } catch (_: Exception) {
            null
        } ?: return
        if (clip.itemCount <= 0) return

        val item = clip.getItemAt(0) ?: return
        val description = clip.description
        val uri = item.uri

        if (uri != null && isImageClip(uri, description)) {
            val sig = "IMG:$uri"
            val now = System.currentTimeMillis()
            if (sig == lastSignature && (now - lastSignatureTimeMs) < 1500L) return
            lastSignature = sig
            lastSignatureTimeMs = now

            scope.launch {
                saveImageClip(uri)
            }
            return
        }

        val text = try {
            item.text?.toString() ?: item.coerceToText(context)?.toString()
        } catch (_: Exception) {
            null
        }?.trimEnd('\u0000') ?: return

        if (text.isBlank()) return

        if (ignoreNextText == text) {
            ignoreNextText = null
            return
        }

        val sig = "TXT:$text"
        val now = System.currentTimeMillis()
        if (sig == lastSignature && (now - lastSignatureTimeMs) < 1200L) return
        lastSignature = sig
        lastSignatureTimeMs = now

        scope.launch {
            saveTextClip(text)
        }
    }

    private fun isImageClip(uri: Uri, description: android.content.ClipDescription?): Boolean {
        if (description != null) {
            for (i in 0 until description.mimeTypeCount) {
                if (description.getMimeType(i).startsWith("image/", ignoreCase = true)) {
                    return true
                }
            }
        }
        val resolvedType = try {
            context.contentResolver.getType(uri)
        } catch (_: Exception) {
            null
        }
        return resolvedType?.startsWith("image/", ignoreCase = true) == true
    }

    private suspend fun saveTextClip(text: String) {
        val existing = clipboardDao.findByText(text)
        if (existing != null) {
            clipboardDao.update(existing.copy(timestamp = System.currentTimeMillis()))
        } else {
            clipboardDao.insert(
                ClipboardEntry(
                    type = ClipboardEntry.TYPE_TEXT,
                    textContent = text,
                    timestamp = System.currentTimeMillis()
                )
            )
            pruneUnpinnedItems()
        }
    }

    private suspend fun saveImageClip(uri: Uri) {
        try {
            // Avoid duplicating our own re-copied FileProvider URI
            if (uri.authority == "${context.packageName}.fileprovider") return

            val outFile = File(imagesDir, "clip_${System.currentTimeMillis()}.jpg")
            val saved = context.contentResolver.openInputStream(uri)?.use { stream ->
                val rawBitmap = BitmapFactory.decodeStream(stream) ?: return@use false
                val scaled = scaleBitmapIfNeeded(rawBitmap, 1080)
                FileOutputStream(outFile).use { fos ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 85, fos)
                }
                if (scaled !== rawBitmap) rawBitmap.recycle()
                scaled.recycle()
                true
            } ?: false

            if (saved && outFile.exists() && outFile.length() > 0L) {
                clipboardDao.insert(
                    ClipboardEntry(
                        type = ClipboardEntry.TYPE_IMAGE,
                        imagePath = outFile.absolutePath,
                        timestamp = System.currentTimeMillis()
                    )
                )
                pruneUnpinnedItems()
            } else {
                outFile.delete()
            }
        } catch (_: Exception) {
        }
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    private suspend fun pruneUnpinnedItems() {
        val unpinned = clipboardDao.getUnpinnedSorted()
        if (unpinned.size > MAX_UNPINNED_ITEMS) {
            val toRemove = unpinned.drop(MAX_UNPINNED_ITEMS)
            toRemove.forEach { entry ->
                deleteEntryInternal(entry)
            }
        }
    }

    suspend fun togglePin(entry: ClipboardEntry) {
        withContext(Dispatchers.IO) {
            clipboardDao.update(entry.copy(isPinned = !entry.isPinned))
        }
    }

    suspend fun deleteEntry(entry: ClipboardEntry) {
        withContext(Dispatchers.IO) {
            deleteEntryInternal(entry)
        }
    }

    private suspend fun deleteEntryInternal(entry: ClipboardEntry) {
        if (entry.type == ClipboardEntry.TYPE_IMAGE && entry.imagePath.isNotBlank()) {
            try {
                File(entry.imagePath).delete()
            } catch (_: Exception) {
            }
        }
        clipboardDao.delete(entry)
    }

    suspend fun clearUnpinned() {
        withContext(Dispatchers.IO) {
            val unpinned = clipboardDao.getUnpinnedSorted()
            unpinned.forEach { entry ->
                if (entry.type == ClipboardEntry.TYPE_IMAGE && entry.imagePath.isNotBlank()) {
                    try {
                        File(entry.imagePath).delete()
                    } catch (_: Exception) {
                    }
                }
            }
            clipboardDao.clearUnpinned()
        }
    }

    fun copyEntryToSystemClipboard(entry: ClipboardEntry): Uri? {
        val cm = systemClipboard ?: return null
        return try {
            if (entry.type == ClipboardEntry.TYPE_IMAGE && entry.imagePath.isNotBlank()) {
                val file = File(entry.imagePath)
                if (!file.exists()) return null
                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                cm.setPrimaryClip(ClipData.newUri(context.contentResolver, "SmartKeyboardImage", contentUri))
                contentUri
            } else {
                ignoreNextText = entry.textContent
                cm.setPrimaryClip(ClipData.newPlainText("SmartKeyboardText", entry.textContent))
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val MAX_UNPINNED_ITEMS = 30
    }
}
