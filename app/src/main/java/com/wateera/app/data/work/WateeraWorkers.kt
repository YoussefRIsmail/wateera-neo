package com.wateera.app.data.work

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.wateera.app.MainActivity
import com.wateera.app.R
import com.wateera.app.core.notifications.AdminBroadcastManager
import com.wateera.app.core.permissions.WateeraPermissionManager
import kotlinx.coroutines.runBlocking
import java.util.concurrent.TimeUnit

class WateeraReminderWorker(appContext: Context, params: WorkerParameters) : Worker(appContext, params) {
    override fun doWork(): Result {
        val title = inputData.getString(KEY_TITLE) ?: inputData.getString("title") ?: return Result.success()
        val body = inputData.getString(KEY_BODY) ?: inputData.getString("body").orEmpty()
        WateeraPermissionManager.ensureAllNotificationChannels(applicationContext)
        if (!WateeraPermissionManager.isNotificationPermissionGranted(applicationContext)) {
            return Result.success()
        }
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val tapIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            applicationContext,
            title.hashCode(),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_wateera)
            .setColor(0xFF0D7A6E.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().setBigContentTitle(title).bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        manager.notify(title.hashCode(), n)
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "wateera_reminders"
        const val KEY_TITLE = "reminder_title"
        const val KEY_BODY = "reminder_body"

        fun schedule(context: Context, title: String, body: String, delayMinutes: Long = 30L) {
            val req = OneTimeWorkRequestBuilder<WateeraReminderWorker>()
                .setInitialDelay(delayMinutes.coerceAtLeast(1L), TimeUnit.MINUTES)
                .setInputData(workDataOf(KEY_TITLE to title, KEY_BODY to body))
                .build()
            WorkManager.getInstance(context).enqueue(req)
        }
    }
}

class WateeraBroadcastWorker(appContext: Context, params: WorkerParameters) : Worker(appContext, params) {
    override fun doWork(): Result {
        WateeraPermissionManager.ensureAllNotificationChannels(applicationContext)
        // Do not consume/mark announcements as seen while notifications are blocked by OS
        if (!WateeraPermissionManager.isNotificationPermissionGranted(applicationContext)) {
            return Result.success()
        }
        val latest = runBlocking { AdminBroadcastManager.fetchLatestAnnouncement() } ?: return Result.success()
        val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastSeen = prefs.getString(KEY_LAST_ID, "").orEmpty()
        val currentEmail = prefs.getString("current_user_email", "").orEmpty()
        if (latest.id.isNotBlank() && latest.id != lastSeen && AdminBroadcastManager.matchesAudience(latest.targetAudience, currentEmail, latest.targetEmail)) {
            AdminBroadcastManager.showRichNotification(applicationContext, latest)
            prefs.edit().putString(KEY_LAST_ID, latest.id).apply()
        }
        return Result.success()
    }

    companion object {
        private const val PREFS_NAME = "wateera_broadcast_state"
        private const val KEY_LAST_ID = "last_seen_broadcast_id"

        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            val req = PeriodicWorkRequestBuilder<WateeraBroadcastWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "wateera_broadcast_poller",
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }

        fun checkNow(context: Context) {
            val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            val req = OneTimeWorkRequestBuilder<WateeraBroadcastWorker>().setConstraints(constraints).build()
            WorkManager.getInstance(context).enqueueUniqueWork("wateera_broadcast_once", ExistingWorkPolicy.REPLACE, req)
        }
    }
}

class WateeraSyncWorker(appContext: Context, params: WorkerParameters) : Worker(appContext, params) {
    override fun doWork(): Result = Result.success()

    companion object {
        private const val PERIODIC_DRIVE_WORK = "wateera_auto_drive_sync"
        private const val PERIODIC_CAL_WORK = "wateera_calendar_sync"

        fun enqueueNow(context: Context) {
            val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            val req = OneTimeWorkRequestBuilder<WateeraSyncWorker>().setConstraints(constraints).build()
            WorkManager.getInstance(context).enqueueUniqueWork("wateera_sync", ExistingWorkPolicy.KEEP, req)
        }

        fun setAutoDriveSyncEnabled(context: Context, enabled: Boolean) {
            val wm = WorkManager.getInstance(context)
            if (enabled) {
                val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                val req = PeriodicWorkRequestBuilder<WateeraSyncWorker>(24, TimeUnit.HOURS)
                    .setConstraints(constraints)
                    .build()
                wm.enqueueUniquePeriodicWork(PERIODIC_DRIVE_WORK, ExistingPeriodicWorkPolicy.UPDATE, req)
            } else {
                wm.cancelUniqueWork(PERIODIC_DRIVE_WORK)
            }
        }

        fun setCalendarSyncInterval(context: Context, hours: Int) {
            val wm = WorkManager.getInstance(context)
            if (hours <= 0) {
                wm.cancelUniqueWork(PERIODIC_CAL_WORK)
            } else {
                val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                val req = PeriodicWorkRequestBuilder<WateeraSyncWorker>(hours.toLong(), TimeUnit.HOURS)
                    .setConstraints(constraints)
                    .build()
                wm.enqueueUniquePeriodicWork(PERIODIC_CAL_WORK, ExistingPeriodicWorkPolicy.UPDATE, req)
            }
        }
    }
}
