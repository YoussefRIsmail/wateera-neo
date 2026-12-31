package com.wateera.app.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.core.app.NotificationCompat
import com.wateera.app.MainActivity
import com.wateera.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class BroadcastAnnouncement(
    val id: String,
    val title: String,
    val body: String,
    val targetAudience: String = "ALL", // ALL, GMAIL_USERS, OFFLINE_GUESTS, SPECIFIC_EMAIL
    val targetEmail: String = "",
    val senderEmail: String = "yousefzaky25@gmail.com",
    val actionUrl: String = "",
    val publishedAtUtc: Long = System.currentTimeMillis()
)

object AdminBroadcastManager {
    const val MASTER_ADMIN_EMAIL = "yousefzaky25@gmail.com"
    const val CHANNEL_ID = "wateera_announcements"
    const val AUDIENCE_ALL = "ALL"
    const val AUDIENCE_GMAIL = "GMAIL_USERS"
    const val AUDIENCE_OFFLINE_GUEST = "OFFLINE_GUESTS"
    const val AUDIENCE_SPECIFIC_EMAIL = "SPECIFIC_EMAIL"
    private const val INBOX_PREFS = "wateera_admin_inbox"
    private const val KEY_INBOX_JSON = "messages_json"

    private const val REPO_OWNER = "YoussefRIsmail"
    private const val REPO_NAME = "wateera-neo"
    private const val FEED_RAW_URL = "https://raw.githubusercontent.com/$REPO_OWNER/$REPO_NAME/main/announcements.json"
    private const val CONTENTS_API_URL = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/contents/announcements.json"
    const val GITHUB_EDIT_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/edit/main/announcements.json"

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    fun isMasterAdmin(email: String?): Boolean =
        email?.trim()?.equals(MASTER_ADMIN_EMAIL, ignoreCase = true) == true

    /**
     * Evaluates whether the current device user (either signed in with Gmail or using Offline/Guest mode)
     * should receive this broadcast notification.
     */
    fun matchesAudience(targetAudience: String, userEmail: String?, targetEmail: String = ""): Boolean {
        val email = userEmail?.trim()?.lowercase().orEmpty()
        val isGmailSignedIn = email.endsWith("@gmail.com") || email.endsWith("@googlemail.com")
        val isOfflineGuest = email.isBlank()
        return when (targetAudience.uppercase()) {
            AUDIENCE_GMAIL -> isGmailSignedIn
            AUDIENCE_OFFLINE_GUEST -> isOfflineGuest
            AUDIENCE_SPECIFIC_EMAIL -> targetEmail.trim().isNotEmpty() && email.equals(targetEmail.trim(), ignoreCase = true)
            else -> true // ALL: delivers to both Gmail users and Offline/Non-signed-in users
        }
    }

    fun saveToInbox(context: Context, announcement: BroadcastAnnouncement) {
        val prefs = context.getSharedPreferences(INBOX_PREFS, Context.MODE_PRIVATE)
        val current = getInboxMessages(context).filterNot { it.id == announcement.id }.toMutableList()
        current.add(0, announcement)
        val trimmed = current.take(25)
        prefs.edit().putString(KEY_INBOX_JSON, json.encodeToString(trimmed)).apply()
    }

    fun getInboxMessages(context: Context): List<BroadcastAnnouncement> {
        val raw = context.getSharedPreferences(INBOX_PREFS, Context.MODE_PRIVATE).getString(KEY_INBOX_JSON, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<BroadcastAnnouncement>>(raw) }.getOrDefault(emptyList())
    }

    fun encodePayload(announcement: BroadcastAnnouncement): String = json.encodeToString(announcement)

    fun showRichNotification(context: Context, announcement: BroadcastAnnouncement) {
        if (!com.wateera.app.core.permissions.WateeraPermissionManager.isNotificationPermissionGranted(context)) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.channel_announcements_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_announcements_desc)
            }
            manager.createNotificationChannel(channel)
        }

        val tapIntent = if (announcement.actionUrl.startsWith("https://")) {
            Intent(Intent.ACTION_VIEW, Uri.parse(announcement.actionUrl))
        } else {
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            announcement.id.hashCode(),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_wateera)
            .setColor(0xFF0D7A6E.toInt())
            .setContentTitle(announcement.title)
            .setContentText(announcement.body)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(announcement.title)
                    .bigText(announcement.body)
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        saveToInbox(context, announcement)
        manager.notify(announcement.id.hashCode(), notification)
    }

    suspend fun fetchLatestAnnouncement(): BroadcastAnnouncement? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(FEED_RAW_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Cache-Control", "no-cache")
            }
            try {
                if (conn.responseCode in 200..299) {
                    val text = conn.inputStream.bufferedReader().use { it.readText() }
                    json.decodeFromString<BroadcastAnnouncement>(text)
                } else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    suspend fun publishAnnouncementToGitHub(
        patToken: String,
        announcement: BroadcastAnnouncement
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val token = patToken.trim()
            require(token.isNotEmpty()) { "GitHub token is required for direct publish" }

            var existingSha: String? = null
            val getConn = (URL(CONTENTS_API_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Accept", "application/vnd.github+json")
            }
            try {
                if (getConn.responseCode in 200..299) {
                    val body = getConn.inputStream.bufferedReader().use { it.readText() }
                    existingSha = JSONObject(body).optString("sha", "").ifBlank { null }
                }
            } finally {
                getConn.disconnect()
            }

            val encodedContent = Base64.encodeToString(encodePayload(announcement).toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            val reqJson = JSONObject().apply {
                put("message", "broadcast: ${announcement.title.take(48)}")
                put("content", encodedContent)
                put("branch", "main")
                if (existingSha != null) put("sha", existingSha)
            }

            val putConn = (URL(CONTENTS_API_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                doOutput = true
                connectTimeout = 12_000
                readTimeout = 12_000
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("Content-Type", "application/json")
            }
            try {
                putConn.outputStream.use { it.write(reqJson.toString().toByteArray(Charsets.UTF_8)) }
                if (putConn.responseCode !in 200..299) {
                    val err = putConn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    throw IllegalStateException("GitHub API ${putConn.responseCode}: ${err.take(160)}")
                }
                "Published"
            } finally {
                putConn.disconnect()
            }
        }
    }
}
