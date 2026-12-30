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
    private const val BACKUP_FILENAME = "wateera_cloud_backup_v4.json"
    private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
    private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"

    fun getSignInClient(context: Context): GoogleSignInClient {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestProfile()
            .requestScopes(Scope(DRIVE_APPDATA_SCOPE))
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
}
