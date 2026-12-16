package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class GitHubReleaseInfo(
    val versionName: String,
    val tagName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val publishedAt: String,
    val apkDownloadUrl: String? = null,
    val apkFileName: String? = null,
    val apkSizeBytes: Long = -1L
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val currentVersion: String) : UpdateUiState
    data class Available(val release: GitHubReleaseInfo) : UpdateUiState
    data class Downloading(
        val release: GitHubReleaseInfo,
        val progressFraction: Float?,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val speedBytesPerSec: Long,
        val etaSeconds: Long?
    ) : UpdateUiState
    data class ReadyToInstall(
        val release: GitHubReleaseInfo,
        val apkFile: File,
        val needsPermission: Boolean
    ) : UpdateUiState
    data class Error(
        val message: String,
        val release: GitHubReleaseInfo? = null
    ) : UpdateUiState
}

class GitHubUpdateManager(
    private val context: Context,
    private val repoOwner: String = "ekofebri01",
    private val repoName: String = "SmartKeyboardPro"
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var activeJob: Job? = null

    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private val updatesDir: File
        get() = File(context.cacheDir, "updates").apply {
            if (!exists()) mkdirs()
        }

    fun checkForUpdates() {
        val current = _state.value
        if (current is UpdateUiState.Checking || current is UpdateUiState.Downloading) {
            _showUpdateDialog.value = true
            return
        }

        activeJob?.cancel()
        _showUpdateDialog.value = true
        _state.value = UpdateUiState.Checking

        activeJob = scope.launch {
            try {
                val release = fetchLatestRelease()
                if (release == null) {
                    _state.value = UpdateUiState.UpToDate(BuildConfig.VERSION_NAME)
                    return@launch
                }

                if (isNewerVersion(release.versionName, BuildConfig.VERSION_NAME)) {
                    _state.value = UpdateUiState.Available(release)
                } else {
                    _state.value = UpdateUiState.UpToDate(BuildConfig.VERSION_NAME)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = UpdateUiState.Error(
                    message = e.message ?: "Gagal memeriksa pembaruan dari GitHub."
                )
            }
        }
    }

    fun startDownload(release: GitHubReleaseInfo) {
        val downloadUrl = release.apkDownloadUrl
        if (downloadUrl.isNullOrBlank()) {
            _state.value = UpdateUiState.Error(
                message = "Berkas APK rilis tidak ditemukan pada rilis ${release.tagName}. Silakan unduh manual melalui GitHub.",
                release = release
            )
            return
        }

        if (_state.value is UpdateUiState.Downloading) return

        activeJob?.cancel()
        _showUpdateDialog.value = true
        _state.value = UpdateUiState.Downloading(
            release = release,
            progressFraction = if (release.apkSizeBytes > 0L) 0f else null,
            downloadedBytes = 0L,
            totalBytes = release.apkSizeBytes,
            speedBytesPerSec = 0L,
            etaSeconds = null
        )

        activeJob = scope.launch {
            try {
                val apkFile = downloadApkFile(release, downloadUrl)
                val needsPermission = !canInstallPackages()
                _state.value = UpdateUiState.ReadyToInstall(
                    release = release,
                    apkFile = apkFile,
                    needsPermission = needsPermission
                )
                if (!needsPermission) {
                    launchInstaller(apkFile)
                }
            } catch (e: CancellationException) {
                withContext(Dispatchers.IO) {
                    cleanupPartialDownloads()
                }
                if (_state.value is UpdateUiState.Downloading) {
                    _state.value = UpdateUiState.Available(release)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.IO) {
                    cleanupPartialDownloads()
                }
                _state.value = UpdateUiState.Error(
                    message = e.message ?: "Gagal mengunduh paket pembaruan APK.",
                    release = release
                )
            }
        }
    }

    fun cancelDownload() {
        val current = _state.value
        if (current is UpdateUiState.Downloading) {
            activeJob?.cancel()
            activeJob = null
            scope.launch(Dispatchers.IO) {
                cleanupPartialDownloads()
            }
            _state.value = UpdateUiState.Available(current.release)
        }
    }

    fun canInstallPackages(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openUnknownSourcesSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
            }
        }
    }

    fun onResumeCheckInstallPermission() {
        val current = _state.value
        if (current is UpdateUiState.ReadyToInstall && current.needsPermission && canInstallPackages()) {
            if (current.apkFile.exists() && current.apkFile.length() > 0L) {
                _state.value = current.copy(needsPermission = false)
                launchInstaller(current.apkFile)
            } else {
                _state.value = UpdateUiState.Available(current.release)
            }
        }
    }

    fun installDownloadedApk() {
        val current = _state.value
        if (current is UpdateUiState.ReadyToInstall) {
            if (!canInstallPackages()) {
                _state.value = current.copy(needsPermission = true)
                openUnknownSourcesSettings()
                return
            }
            if (!current.apkFile.exists() || current.apkFile.length() <= 0L) {
                _state.value = UpdateUiState.Error(
                    message = "Berkas APK tidak ditemukan di cache. Silakan unduh ulang.",
                    release = current.release
                )
                return
            }
            launchInstaller(current.apkFile)
        }
    }

    fun launchInstaller(apkFile: File) {
        try {
            val authority = "${context.packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(context, authority, apkFile)
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
        } catch (e: Exception) {
            val release = (_state.value as? UpdateUiState.ReadyToInstall)?.release
            _state.value = UpdateUiState.Error(
                message = "Gagal membuka pemasang sistem: ${e.message ?: "kesalahan tidak diketahui"}",
                release = release
            )
        }
    }

    fun dismissDialog() {
        if (_state.value is UpdateUiState.Downloading) {
            // Keep download running in background if dismissed, or user can tap Update badge to reopen
            _showUpdateDialog.value = false
            return
        }
        _showUpdateDialog.value = false
    }

    fun reopenDialog() {
        _showUpdateDialog.value = true
    }

    fun openReleaseInBrowser(url: String) {
        val targetUrl = url.ifBlank { "https://github.com/$repoOwner/$repoName/releases" }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private suspend fun fetchLatestRelease(): GitHubReleaseInfo? = withContext(Dispatchers.IO) {
        val endpoint = "https://api.github.com/repos/$repoOwner/$repoName/releases/latest"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "SmartKeyboardPro-Android/${BuildConfig.VERSION_NAME}")
        }

        try {
            val code = conn.responseCode
            if (code == 404) {
                return@withContext null
            }
            if (code !in 200..299) {
                throw IllegalStateException("GitHub API merespons HTTP $code")
            }

            val bodyText = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(bodyText)

            val tagName = json.optString("tag_name", "").trim()
            val cleanVersion = tagName.removePrefix("v").removePrefix("V").trim()
            if (cleanVersion.isEmpty()) return@withContext null

            val selectedAsset = selectBestApkAsset(json.optJSONArray("assets"), cleanVersion)

            GitHubReleaseInfo(
                versionName = cleanVersion,
                tagName = tagName,
                releaseTitle = json.optString("name", tagName).ifBlank { tagName },
                releaseNotes = json.optString("body", "Pembaruan aplikasi tersedia.").trim(),
                htmlUrl = json.optString("html_url", "https://github.com/$repoOwner/$repoName/releases"),
                publishedAt = json.optString("published_at", ""),
                apkDownloadUrl = selectedAsset?.downloadUrl,
                apkFileName = selectedAsset?.fileName,
                apkSizeBytes = selectedAsset?.sizeBytes ?: -1L
            )
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun downloadApkFile(
        release: GitHubReleaseInfo,
        downloadUrl: String
    ): File = withContext(Dispatchers.IO) {
        cleanupOldUpdates()

        val rawName = release.apkFileName ?: "SmartKeyboardPro-v${release.versionName}.apk"
        val safeName = File(rawName).name
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .let { if (it.endsWith(".apk", ignoreCase = true)) it else "$it.apk" }

        val targetFile = File(updatesDir, safeName)
        val partFile = File(updatesDir, "$safeName.part")
        if (partFile.exists()) partFile.delete()

        val conn = openConnectionFollowingRedirects(downloadUrl)
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Server unduhan merespons HTTP $code")
            }

            val headerLength = conn.contentLengthLong
            val totalBytes = when {
                headerLength > 0L -> headerLength
                release.apkSizeBytes > 0L -> release.apkSizeBytes
                else -> -1L
            }

            val buffer = ByteArray(16 * 1024)
            var downloadedBytes = 0L
            var lastEmitTime = System.currentTimeMillis()
            var lastEmitBytes = 0L
            var smoothedSpeed = 0L

            conn.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    while (true) {
                        ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read

                        val now = System.currentTimeMillis()
                        val elapsedMs = now - lastEmitTime
                        if (elapsedMs >= 200L) {
                            val bytesDelta = downloadedBytes - lastEmitBytes
                            val instantSpeed = if (elapsedMs > 0L) (bytesDelta * 1000L) / elapsedMs else 0L
                            smoothedSpeed = if (smoothedSpeed == 0L) {
                                instantSpeed
                            } else {
                                ((smoothedSpeed * 6) + (instantSpeed * 4)) / 10
                            }
                            val progress = if (totalBytes > 0L) {
                                (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                null
                            }
                            val etaSeconds = if (totalBytes > 0L && smoothedSpeed > 0L) {
                                ((totalBytes - downloadedBytes).coerceAtLeast(0L)) / smoothedSpeed
                            } else {
                                null
                            }

                            _state.value = UpdateUiState.Downloading(
                                release = release,
                                progressFraction = progress,
                                downloadedBytes = downloadedBytes,
                                totalBytes = totalBytes,
                                speedBytesPerSec = smoothedSpeed,
                                etaSeconds = etaSeconds
                            )

                            lastEmitTime = now
                            lastEmitBytes = downloadedBytes
                        }
                    }
                    output.flush()
                }
            }

            if (downloadedBytes <= 0L) {
                throw IllegalStateException("Berkas APK yang diunduh kosong.")
            }

            if (targetFile.exists()) targetFile.delete()
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }

            _state.value = UpdateUiState.Downloading(
                release = release,
                progressFraction = 1f,
                downloadedBytes = downloadedBytes,
                totalBytes = if (totalBytes > 0L) totalBytes else downloadedBytes,
                speedBytesPerSec = smoothedSpeed,
                etaSeconds = 0L
            )

            targetFile
        } finally {
            conn.disconnect()
        }
    }

    private fun openConnectionFollowingRedirects(startUrl: String): HttpURLConnection {
        var currentUrl = startUrl
        repeat(6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "SmartKeyboardPro-Android/${BuildConfig.VERSION_NAME}")
                setRequestProperty("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Redirect URL kosong saat mengunduh APK.")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("Terlalu banyak pengalihan URL saat mengunduh APK.")
    }

    private fun cleanupOldUpdates() {
        updatesDir.listFiles()?.forEach { file ->
            runCatching { file.delete() }
        }
    }

    private fun cleanupPartialDownloads() {
        updatesDir.listFiles()?.forEach { file ->
            if (file.name.endsWith(".part")) {
                runCatching { file.delete() }
            }
        }
    }

    internal data class SelectedApkAsset(
        val fileName: String,
        val downloadUrl: String,
        val sizeBytes: Long
    )

    companion object {
        internal fun selectBestApkAsset(assets: JSONArray?, version: String): SelectedApkAsset? {
            if (assets == null || assets.length() == 0) return null

            val apkCandidates = mutableListOf<SelectedApkAsset>()
            for (i in 0 until assets.length()) {
                val item = assets.optJSONObject(i) ?: continue
                val name = item.optString("name", "").trim()
                val url = item.optString("browser_download_url", "").trim()
                val size = item.optLong("size", -1L)
                if (name.endsWith(".apk", ignoreCase = true) && url.isNotEmpty()) {
                    apkCandidates.add(SelectedApkAsset(name, url, size))
                }
            }

            if (apkCandidates.isEmpty()) return null

            val nonDebug = apkCandidates.filterNot { it.fileName.contains("debug", ignoreCase = true) }
            val pool = nonDebug.ifEmpty { apkCandidates }

            return pool.firstOrNull {
                it.fileName.contains("release", ignoreCase = true) ||
                    it.fileName.contains("universal", ignoreCase = true) ||
                    it.fileName.contains(version, ignoreCase = true)
            } ?: pool.first()
        }

        fun isNewerVersion(remote: String, local: String): Boolean {
            val remoteParts = remote.split(".", "-", "_").mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
            val localParts = local.split(".", "-", "_").mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
            val maxLen = maxOf(remoteParts.size, localParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val l = localParts.getOrElse(i) { 0 }
                if (r > l) return true
                if (r < l) return false
            }
            return false
        }
    }
}
