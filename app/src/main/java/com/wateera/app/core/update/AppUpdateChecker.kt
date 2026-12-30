package com.wateera.app.core.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

sealed class UpdateCheckState {
    data object Idle : UpdateCheckState()
    data object Checking : UpdateCheckState()
    data class UpToDate(val currentVersion: String) : UpdateCheckState()
    data class UpdateAvailable(
        val currentVersion: String,
        val latestVersion: String,
        val releaseNotes: String,
        val apkDownloadUrl: String,
        val releasePageUrl: String
    ) : UpdateCheckState()
    data class Error(val message: String) : UpdateCheckState()
}

object AppUpdateChecker {
    private const val REPO_OWNER = "YoussefRIsmail"
    private const val REPO_NAME = "wateera-neo"
    private const val API_LATEST_URL = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    private const val RELEASES_FALLBACK_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest"
    private val json = Json { ignoreUnknownKeys = true }

    fun normalizeVersion(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")

    fun isNewerVersion(latestRaw: String, currentRaw: String): Boolean {
        val latestParts = normalizeVersion(latestRaw).split(".").map { it.toIntOrNull() ?: 0 }
        val currentParts = normalizeVersion(currentRaw).split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        return false
    }

    suspend fun checkForUpdate(currentVersion: String): UpdateCheckState = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(API_LATEST_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Wateera-Android/$currentVersion")
            }
            try {
                val code = conn.responseCode
                if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                    return@runCatching UpdateCheckState.UpToDate(currentVersion)
                }
                if (code !in 200..299) {
                    return@runCatching UpdateCheckState.Error("HTTP $code")
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = json.parseToJsonElement(body).jsonObject
                val tagName = root["tag_name"]?.jsonPrimitive?.content.orEmpty()
                val htmlUrl = root["html_url"]?.jsonPrimitive?.content ?: RELEASES_FALLBACK_URL
                val notes = root["body"]?.jsonPrimitive?.content.orEmpty().trim()
                val apkAssets = root["assets"]?.jsonArray
                    ?.mapNotNull { it.jsonObject["browser_download_url"]?.jsonPrimitive?.content }
                    ?.filter { it.endsWith(".apk", ignoreCase = true) && it.startsWith("https://") }
                    .orEmpty()
                val preferredApkUrl = apkAssets.firstOrNull {
                    it.contains("release", ignoreCase = true) && !it.contains("debug", ignoreCase = true)
                } ?: apkAssets.firstOrNull() ?: htmlUrl

                val latestClean = normalizeVersion(tagName)
                if (latestClean.isNotBlank() && isNewerVersion(latestClean, currentVersion)) {
                    UpdateCheckState.UpdateAvailable(
                        currentVersion = normalizeVersion(currentVersion),
                        latestVersion = latestClean,
                        releaseNotes = notes,
                        apkDownloadUrl = preferredApkUrl,
                        releasePageUrl = htmlUrl
                    )
                } else {
                    UpdateCheckState.UpToDate(normalizeVersion(currentVersion))
                }
            } finally {
                conn.disconnect()
            }
        }.getOrElse { err ->
            UpdateCheckState.Error(err.message ?: "Network error")
        }
    }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(downloadUrl.startsWith("https://")) { "Only HTTPS downloads are allowed" }
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val target = File(dir, "wateera-update.apk")
            if (target.exists()) target.delete()

            val conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "Wateera-Android-Updater")
            }
            try {
                if (conn.responseCode !in 200..299) {
                    error("Download failed: HTTP ${conn.responseCode}")
                }
                val total = conn.contentLengthLong.takeIf { it > 0 } ?: -1L
                var read = 0L
                val buf = ByteArray(16 * 1024)
                conn.inputStream.use { input ->
                    FileOutputStream(target).use { output ->
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                            read += n
                            if (total > 0) {
                                onProgress((read.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
                onProgress(1f)
                target
            } finally {
                conn.disconnect()
            }
        }
    }

    fun installApkIntent(context: Context, apkFile: File): Intent {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun openBrowserIntent(url: String): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
}
