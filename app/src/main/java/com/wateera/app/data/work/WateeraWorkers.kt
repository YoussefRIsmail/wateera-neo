package com.wateera.app.data.work

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.wateera.app.MainActivity
import com.wateera.app.R
import com.wateera.app.core.auth.GoogleAccountSyncManager
import com.wateera.app.core.notifications.AdminBroadcastManager
import com.wateera.app.core.permissions.WateeraPermissionManager
import com.wateera.app.core.widget.WateeraWidgetProvider
import com.wateera.app.data.local.CalendarEventEntity
import com.wateera.app.data.local.UserPreferencesStore
import com.wateera.app.domain.repository.BackupSyncRepository
import com.wateera.app.domain.repository.CalendarRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.concurrent.TimeUnit

class WateeraReminderWorker(appContext: Context, params: WorkerParameters) : Worker(appContext, params) {
    override fun doWork(): Result {
        val title = inputData.getString(KEY_TITLE) ?: inputData.getString("title") ?: return Result.success()
        val body = inputData.getString(KEY_BODY) ?: inputData.getString("body").orEmpty()
        showImmediateNotification(applicationContext, title, body)
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "wateera_reminders"
        const val KEY_TITLE = "reminder_title"
        const val KEY_BODY = "reminder_body"

        fun showImmediateNotification(context: Context, title: String, body: String) {
            WateeraPermissionManager.ensureAllNotificationChannels(context)
            if (!WateeraPermissionManager.isNotificationPermissionGranted(context)) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val tapIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                context,
                (title + body).hashCode(),
                tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val n = NotificationCompat.Builder(context, CHANNEL_ID)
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
            manager.notify((title + body).hashCode(), n)
        }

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
        if (!WateeraPermissionManager.isNotificationPermissionGranted(applicationContext)) {
            return Result.success()
        }
        val latest = runBlocking { AdminBroadcastManager.fetchLatestAnnouncement() } ?: return Result.success()
        val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastSeen = prefs.getString(KEY_LAST_ID, "").orEmpty()
        val ep = EntryPointAccessors.fromApplication(applicationContext, WateeraSyncWorker.SyncWorkerEntryPoint::class.java)
        val currentEmail = runBlocking { runCatching { ep.prefsStore().prefsFlow.first().userEmail }.getOrDefault("") }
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

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface SyncWorkerEntryPoint {
        fun backupSyncRepo(): BackupSyncRepository
        fun calendarRepo(): CalendarRepository
        fun prefsStore(): UserPreferencesStore
    }

    override fun doWork(): Result {
        val mode = inputData.getString(KEY_MODE) ?: MODE_ALL
        val ep = EntryPointAccessors.fromApplication(applicationContext, SyncWorkerEntryPoint::class.java)
        val signedIn = GoogleAccountSyncManager.getLastSignedInProfile(applicationContext) != null

        var hadTransientError = false
        runBlocking {
            if (signedIn && (mode == MODE_DRIVE || mode == MODE_ALL)) {
                runCatching {
                    val json = ep.backupSyncRepo().exportFullBackupJson()
                    val res = GoogleAccountSyncManager.uploadBackupToDrive(applicationContext, json)
                    if (res.isSuccess) {
                        ep.backupSyncRepo().markQueueSynced()
                    } else {
                        hadTransientError = true
                    }
                }.onFailure { hadTransientError = true }
            }
            if (signedIn && (mode == MODE_CALENDAR || mode == MODE_ALL)) {
                runCatching {
                    val res = GoogleAccountSyncManager.fetchUpcomingCalendarEvents(applicationContext)
                    if (res.isSuccess) {
                        val entities = res.getOrNull().orEmpty().map { ev ->
                            CalendarEventEntity(
                                id = ev.id,
                                title = ev.title,
                                moduleLabel = "Google Calendar",
                                location = ev.location,
                                epochDay = ev.epochDay,
                                startHour = ev.startHour,
                                durationMinutes = ev.durationMinutes,
                                timeDisplay = ev.timeDisplay,
                                toneIndex = 1
                            )
                        }
                        ep.calendarRepo().savePulledEvents(entities)
                    } else {
                        hadTransientError = true
                    }
                }.onFailure { hadTransientError = true }
            }
            WateeraWidgetProvider.requestUpdate(applicationContext)
        }
        return if (hadTransientError && runAttemptCount < 3) Result.retry() else Result.success()
    }

    companion object {
        private const val PERIODIC_DRIVE_WORK = "wateera_auto_drive_sync"
        private const val PERIODIC_CAL_WORK = "wateera_calendar_sync"
        private const val KEY_MODE = "sync_mode"
        private const val MODE_ALL = "ALL"
        private const val MODE_DRIVE = "DRIVE"
        private const val MODE_CALENDAR = "CALENDAR"

        fun enqueueNow(context: Context) {
            val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            val req = OneTimeWorkRequestBuilder<WateeraSyncWorker>()
                .setConstraints(constraints)
                .setInputData(workDataOf(KEY_MODE to MODE_ALL))
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork("wateera_sync", ExistingWorkPolicy.KEEP, req)
        }

        fun setAutoDriveSyncEnabled(context: Context, enabled: Boolean) {
            val wm = WorkManager.getInstance(context)
            if (enabled) {
                val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                val req = PeriodicWorkRequestBuilder<WateeraSyncWorker>(24, TimeUnit.HOURS)
                    .setConstraints(constraints)
                    .setInputData(workDataOf(KEY_MODE to MODE_DRIVE))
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
                    .setInputData(workDataOf(KEY_MODE to MODE_CALENDAR))
                    .build()
                wm.enqueueUniquePeriodicWork(PERIODIC_CAL_WORK, ExistingPeriodicWorkPolicy.UPDATE, req)
            }
        }
    }
}
