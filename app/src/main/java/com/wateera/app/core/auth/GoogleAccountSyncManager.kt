@file:Suppress("DEPRECATION")
package com.wateera.app.core.auth

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class SignedInGoogleProfile(
    val displayName: String,
    val email: String
)

sealed interface GoogleSignInOutcome {
    data class Success(val profile: SignedInGoogleProfile) : GoogleSignInOutcome
    data class DeveloperError(val sha1: String, val packageName: String) : GoogleSignInOutcome
    data object Cancelled : GoogleSignInOutcome
    data object NetworkError : GoogleSignInOutcome
    data class OtherError(val code: Int, val message: String) : GoogleSignInOutcome
}

/**
 * Free per-user Google Sign-In + Google Drive AppData (hidden personal folder) backup/restore.
 * Includes live APK SHA-1 fingerprint inspection to diagnose and resolve OAuth Error 10 cleanly.
 */
object GoogleAccountSyncManager {
    private const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    private const val CALENDAR_READONLY_SCOPE = "https://www.googleapis.com/auth/calendar.events"
    private const val CALENDAR_LIST_SCOPE = "https://www.googleapis.com/auth/calendar.calendarlist.readonly"
    private const val BACKUP_FILENAME = "wateera_cloud_backup_v4.json"
    private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
    private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
    private const val CALENDAR_EVENTS_URL = "https://www.googleapis.com/calendar/v3/calendars/primary/events"

    fun getSignInClient(context: Context): GoogleSignInClient {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestProfile()
            .requestScopes(Scope(DRIVE_APPDATA_SCOPE), Scope(CALENDAR_READONLY_SCOPE), Scope(CALENDAR_LIST_SCOPE))
            .build()
        return GoogleSignIn.getClient(context, gso)
    }

    fun getAppSigningSha1(context: Context): String = runCatching {
        val pm = context.packageManager
        val sigBytes: ByteArray = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo
            val sigs = if (signingInfo?.hasMultipleSigners() == true) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo?.signingCertificateHistory
            }
            sigs?.firstOrNull()?.toByteArray() ?: return "UNAVAILABLE"
        } else {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            info.signatures?.firstOrNull()?.toByteArray() ?: return "UNAVAILABLE"
        }
        val digest = MessageDigest.getInstance("SHA-1").digest(sigBytes)
        digest.joinToString(":") { "%02X".format(it) }
    }.getOrDefault("UNAVAILABLE")

    fun getLastSignedInProfile(context: Context): SignedInGoogleProfile? {
        val acc = GoogleSignIn.getLastSignedInAccount(context) ?: return null
        val email = acc.email?.trim().orEmpty()
        if (email.isBlank()) return null
        return SignedInGoogleProfile(
            displayName = acc.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@"),
            email = email
        )
    }

    fun parseSignInOutcome(context: Context, data: Intent?): GoogleSignInOutcome {
        return try {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            val account = task.getResult(ApiException::class.java)
            val email = account.email?.trim().orEmpty()
            if (email.isBlank()) {
                GoogleSignInOutcome.OtherError(-1, "Google account email unavailable")
            } else {
                GoogleSignInOutcome.Success(
                    SignedInGoogleProfile(
                        displayName = account.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@"),
                        email = email
                    )
                )
            }
        } catch (e: ApiException) {
            when (e.statusCode) {
                CommonStatusCodes.DEVELOPER_ERROR -> GoogleSignInOutcome.DeveloperError(
                    sha1 = getAppSigningSha1(context),
                    packageName = context.packageName
                )
                GoogleSignInStatusCodes.SIGN_IN_CANCELLED,
                CommonStatusCodes.CANCELED -> GoogleSignInOutcome.Cancelled
                CommonStatusCodes.NETWORK_ERROR -> GoogleSignInOutcome.NetworkError
                else -> GoogleSignInOutcome.OtherError(e.statusCode, e.localizedMessage ?: "Error ${e.statusCode}")
            }
        } catch (t: Throwable) {
            GoogleSignInOutcome.OtherError(-1, t.localizedMessage ?: "Sign-in failed")
        }
    }

    fun parseSignInResult(data: Intent?): Result<SignedInGoogleProfile> = runCatching {
        val task = GoogleSignIn.getSignedInAccountFromIntent(data)
        val account = task.getResult(ApiException::class.java)
        val email = account.email?.trim().orEmpty()
        require(email.isNotBlank()) { "Google account email unavailable" }
        SignedInGoogleProfile(
            displayName = account.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@"),
            email = email
        )
    }

    fun signOut(context: Context, onComplete: () -> Unit = {}) {
        getSignInClient(context).signOut().addOnCompleteListener { onComplete() }
    }

    private fun fetchAccessToken(context: Context): String {
        val account: GoogleSignInAccount = GoogleSignIn.getLastSignedInAccount(context)
            ?: throw IllegalStateException("Please sign in with Google first")
        val androidAccount = account.account
            ?: throw IllegalStateException("Google account handle unavailable")
        return GoogleAuthUtil.getToken(context, androidAccount, "oauth2:$DRIVE_APPDATA_SCOPE")
    }

    private fun findExistingBackupFileId(token: String): String? {
        val queryUrl = "$DRIVE_FILES_URL?spaces=appDataFolder&fields=files(id,name,modifiedTime)&q=name%3D'$BACKUP_FILENAME'&pageSize=1"
        val conn = (URL(queryUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Authorization", "Bearer $token")
        }
        return try {
            if (conn.responseCode in 200..299) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val files = JSONObject(body).optJSONArray("files")
                if (files != null && files.length() > 0) files.getJSONObject(0).optString("id", "").ifBlank { null } else null
            } else null
        } finally {
            conn.disconnect()
        }
    }

    suspend fun uploadBackupToDrive(context: Context, jsonPayload: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val token = fetchAccessToken(context)
            val existingId = findExistingBackupFileId(token)
            if (existingId != null) {
                val conn = (URL("$DRIVE_UPLOAD_URL/$existingId?uploadType=media").openConnection() as HttpURLConnection).apply {
                    requestMethod = "PATCH"
                    doOutput = true
                    connectTimeout = 15_000
                    readTimeout = 15_000
                    setRequestProperty("Authorization", "Bearer $token")
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
                try {
                    conn.outputStream.use { it.write(jsonPayload.toByteArray(Charsets.UTF_8)) }
                    if (conn.responseCode !in 200..299) {
                        throw IllegalStateException("Drive update failed (${conn.responseCode})")
                    }
                    "Updated"
                } finally {
                    conn.disconnect()
                }
            } else {
                val boundary = "wateera_boundary_${System.currentTimeMillis()}"
                val metaJson = JSONObject().put("name", BACKUP_FILENAME).put("parents", org.json.JSONArray().put("appDataFolder")).toString()
                val multipart = buildString {
                    append("--$boundary\r\n")
                    append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                    append(metaJson).append("\r\n")
                    append("--$boundary\r\n")
                    append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                    append(jsonPayload).append("\r\n")
                    append("--$boundary--\r\n")
                }
                val conn = (URL("$DRIVE_UPLOAD_URL?uploadType=multipart").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 15_000
                    readTimeout = 15_000
                    setRequestProperty("Authorization", "Bearer $token")
                    setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
                }
                try {
                    conn.outputStream.use { it.write(multipart.toByteArray(Charsets.UTF_8)) }
                    if (conn.responseCode !in 200..299) {
                        throw IllegalStateException("Drive upload failed (${conn.responseCode})")
                    }
                    "Created"
                } finally {
                    conn.disconnect()
                }
            }
        }
    }

    suspend fun downloadBackupFromDrive(context: Context): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val token = fetchAccessToken(context)
            val existingId = findExistingBackupFileId(token)
                ?: throw IllegalStateException("No Wateera backup found in your Google Drive yet")
            val conn = (URL("$DRIVE_FILES_URL/$existingId?alt=media").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("Authorization", "Bearer $token")
            }
            try {
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("Drive download failed (${conn.responseCode})")
                }
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }
    }

    data class ImportedGoogleEvent(
        val id: String,
        val title: String,
        val location: String,
        val epochDay: Long,
        val startHour: Int,
        val durationMinutes: Int,
        val timeDisplay: String
    )

    private fun readHttpErrorDetail(conn: HttpURLConnection): String {
        val raw = runCatching { conn.errorStream?.bufferedReader()?.use { it.readText() } }.getOrNull().orEmpty()
        return runCatching {
            val errObj = JSONObject(raw).optJSONObject("error")
            val msg = errObj?.optString("message", "").orEmpty()
            val status = errObj?.optString("status", "").orEmpty()
            when {
                msg.contains("has not been used", ignoreCase = true) || msg.contains("is disabled", ignoreCase = true) ->
                    "Google Calendar API is disabled in Google Cloud Console (enable Calendar API)"
                msg.contains("insufficient", ignoreCase = true) || status == "PERMISSION_DENIED" ->
                    "Calendar permission missing — please Sign Out & Sign In again with Google"
                msg.isNotBlank() -> msg.take(140)
                else -> "HTTP ${conn.responseCode}"
            }
        }.getOrDefault("HTTP ${conn.responseCode}")
    }

    suspend fun fetchUpcomingCalendarEvents(context: Context): Result<List<ImportedGoogleEvent>> = withContext(Dispatchers.IO) {
        runCatching {
            val account = GoogleSignIn.getLastSignedInAccount(context)
                ?: throw IllegalStateException("Please sign in with Google first")
            if (!GoogleSignIn.hasPermissions(account, Scope(CALENDAR_READONLY_SCOPE))) {
                throw IllegalStateException("Calendar permission not granted — please Sign Out and Sign In again to allow Google Calendar access")
            }
            val androidAccount = account.account
                ?: throw IllegalStateException("Google account handle unavailable")
            val token = GoogleAuthUtil.getToken(context, androidAccount, "oauth2:$CALENDAR_READONLY_SCOPE")
            val timeMinIso = java.time.Instant.now().minus(java.time.Duration.ofDays(7)).toString()
            val timeMaxIso = java.time.Instant.now().plus(java.time.Duration.ofDays(90)).toString()
            val encMin = java.net.URLEncoder.encode(timeMinIso, "UTF-8")
            val encMax = java.net.URLEncoder.encode(timeMaxIso, "UTF-8")

            // Discover all selected calendars (primary + personal/work/holidays), fallback to primary
            val calendarIds = mutableListOf<String>()
            runCatching {
                val listConn = (URL("https://www.googleapis.com/calendar/v3/users/me/calendarList?minAccessRole=reader").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    setRequestProperty("Authorization", "Bearer $token")
                }
                try {
                    if (listConn.responseCode in 200..299) {
                        val body = listConn.inputStream.bufferedReader().use { it.readText() }
                        val arr = JSONObject(body).optJSONArray("items")
                        if (arr != null) {
                            for (i in 0 until arr.length()) {
                                val cal = arr.optJSONObject(i)
                                val id = cal?.optString("id", "").orEmpty()
                                val selected = cal?.optBoolean("selected", true) ?: true
                                val hidden = cal?.optBoolean("hidden", false) ?: false
                                if (id.isNotBlank() && selected && !hidden) {
                                    calendarIds.add(id)
                                }
                            }
                        }
                    }
                } finally {
                    listConn.disconnect()
                }
            }
            if (calendarIds.isEmpty()) calendarIds.add("primary")

            val seenIds = mutableSetOf<String>()
            val out = mutableListOf<ImportedGoogleEvent>()
            val fmt = java.time.format.DateTimeFormatter.ofPattern("hh:mm a")

            calendarIds.take(6).forEach { calId ->
                val encCal = java.net.URLEncoder.encode(calId, "UTF-8")
                val url = "https://www.googleapis.com/calendar/v3/calendars/$encCal/events?singleEvents=true&orderBy=startTime&maxResults=100&timeMin=$encMin&timeMax=$encMax"
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 15_000
                    setRequestProperty("Authorization", "Bearer $token")
                }
                try {
                    if (conn.responseCode !in 200..299) {
                        if (calId == "primary" || calendarIds.size == 1) {
                            throw IllegalStateException("Google Calendar sync failed (${conn.responseCode}): ${readHttpErrorDetail(conn)}")
                        }
                    } else {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        val items = JSONObject(body).optJSONArray("items") ?: org.json.JSONArray()
                        for (i in 0 until items.length()) {
                            val obj = items.optJSONObject(i)
                            val rawId = obj?.optString("id", "").orEmpty()
                            val startObj = obj?.optJSONObject("start")
                            val endObj = obj?.optJSONObject("end")
                            if (obj != null && rawId.isNotBlank() && startObj != null) {
                                val uniqueKey = "gcal_${calId.hashCode()}_$rawId"
                                if (seenIds.add(uniqueKey)) {
                                    val title = obj.optString("summary", "").ifBlank { "Google Event" }
                                    val location = obj.optString("location", "")
                                    val dtStr = startObj.optString("dateTime", "")
                                    val dStr = startObj.optString("date", "")
                                    val parsed: Triple<Long, Int, String>? = when {
                                        dtStr.isNotBlank() -> {
                                            val zdt = runCatching { java.time.OffsetDateTime.parse(dtStr).atZoneSameInstant(java.time.ZoneId.systemDefault()) }.getOrNull()
                                            if (zdt != null) {
                                                Triple(zdt.toLocalDate().toEpochDay(), zdt.hour, zdt.format(fmt))
                                            } else {
                                                Triple(java.time.LocalDate.now().toEpochDay(), 9, dtStr.take(16))
                                            }
                                        }
                                        dStr.isNotBlank() -> {
                                            val ld = runCatching { java.time.LocalDate.parse(dStr) }.getOrDefault(java.time.LocalDate.now())
                                            Triple(ld.toEpochDay(), 0, "All day")
                                        }
                                        else -> null
                                    }
                                    val durationMin = if (dtStr.isNotBlank() && endObj != null) {
                                        val endDt = endObj.optString("dateTime", "")
                                        runCatching {
                                            val s = java.time.OffsetDateTime.parse(dtStr)
                                            val e = java.time.OffsetDateTime.parse(endDt)
                                            java.time.Duration.between(s, e).toMinutes().toInt().coerceIn(15, 480)
                                        }.getOrDefault(60)
                                    } else 60
                                    if (parsed != null) {
                                        out.add(
                                            ImportedGoogleEvent(
                                                id = uniqueKey,
                                                title = title,
                                                location = location,
                                                epochDay = parsed.first,
                                                startHour = parsed.second,
                                                durationMinutes = durationMin,
                                                timeDisplay = parsed.third
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                } finally {
                    conn.disconnect()
                }
            }
            out.sortedWith(compareBy<ImportedGoogleEvent> { it.epochDay }.thenBy { it.startHour })
        }
    }

    suspend fun pushEventToGoogleCalendar(
        context: Context,
        title: String,
        location: String,
        epochDay: Long,
        startHour: Int,
        durationMinutes: Int = 60
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val account = GoogleSignIn.getLastSignedInAccount(context)
                ?: throw IllegalStateException("Please sign in with Google first")
            val androidAccount = account.account
                ?: throw IllegalStateException("Google account handle unavailable")
            val token = GoogleAuthUtil.getToken(context, androidAccount, "oauth2:$CALENDAR_READONLY_SCOPE")
            val zone = java.time.ZoneId.systemDefault()
            val startZdt = java.time.LocalDate.ofEpochDay(epochDay)
                .atTime(startHour.coerceIn(0, 23), 0)
                .atZone(zone)
            val endZdt = startZdt.plusMinutes(durationMinutes.coerceAtLeast(15).toLong())
            val payload = JSONObject()
                .put("summary", title)
                .put("location", location)
                .put("start", JSONObject().put("dateTime", startZdt.toOffsetDateTime().toString()).put("timeZone", zone.id))
                .put("end", JSONObject().put("dateTime", endZdt.toOffsetDateTime().toString()).put("timeZone", zone.id))
                .toString()
            val conn = (URL(CALENDAR_EVENTS_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            try {
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("Google Calendar push failed (${conn.responseCode})")
                }
                val resp = conn.inputStream.bufferedReader().use { it.readText() }
                JSONObject(resp).optString("id", "created")
            } finally {
                conn.disconnect()
            }
        }
    }
}
