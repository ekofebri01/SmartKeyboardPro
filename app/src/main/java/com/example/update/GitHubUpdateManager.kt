package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class GitHubReleaseInfo(
    val versionName: String,
    val tagName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val publishedAt: String
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val currentVersion: String) : UpdateUiState
    data class Available(val release: GitHubReleaseInfo) : UpdateUiState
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

    private var hasAutoCheckedThisSession = false

    fun autoCheckOnLaunch() {
        if (hasAutoCheckedThisSession) return
        hasAutoCheckedThisSession = true
        checkForUpdates(silentIfUpToDate = true)
    }

    fun checkForUpdates(silentIfUpToDate: Boolean = false) {
        if (_state.value is UpdateUiState.Checking) {
            if (!silentIfUpToDate) _showUpdateDialog.value = true
            return
        }

        activeJob?.cancel()
        if (!silentIfUpToDate) {
            _showUpdateDialog.value = true
        }
        _state.value = UpdateUiState.Checking

        activeJob = scope.launch {
            try {
                val release = fetchLatestRelease()
                if (release == null) {
                    if (silentIfUpToDate) {
                        _state.value = UpdateUiState.Idle
                    } else {
                        _state.value = UpdateUiState.UpToDate(BuildConfig.VERSION_NAME)
                    }
                    return@launch
                }

                if (isNewerVersion(release.versionName, BuildConfig.VERSION_NAME)) {
                    _state.value = UpdateUiState.Available(release)
                    _showUpdateDialog.value = true
                } else {
                    _state.value = UpdateUiState.UpToDate(BuildConfig.VERSION_NAME)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (silentIfUpToDate) {
                    _state.value = UpdateUiState.Idle
                } else {
                    _state.value = UpdateUiState.Error(
                        message = e.message ?: "Gagal memeriksa pembaruan dari GitHub."
                    )
                }
            }
        }
    }

    fun dismissDialog() {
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

            GitHubReleaseInfo(
                versionName = cleanVersion,
                tagName = tagName,
                releaseTitle = json.optString("name", tagName).ifBlank { tagName },
                releaseNotes = json.optString("body", "Pembaruan rilis resmi tersedia di GitHub dan F-Droid.").trim(),
                htmlUrl = json.optString("html_url", "https://github.com/$repoOwner/$repoName/releases"),
                publishedAt = json.optString("published_at", "")
            )
        } finally {
            conn.disconnect()
        }
    }

    companion object {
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
