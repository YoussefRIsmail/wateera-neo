package com.wateera.app.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.wateera.app.R
import com.wateera.app.core.prayer.PrayerTimeCalculator
import com.wateera.app.data.local.TaskEntity
import com.wateera.app.data.local.UserPreferencesStore
import com.wateera.app.data.local.UserPrefs
import com.wateera.app.data.work.WateeraReminderWorker
import com.wateera.app.domain.repository.TaskRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object WateeraAlarmScheduler {
    const val ACTION_PRAYER_ALARM = "com.wateera.app.action.PRAYER_ALARM"
    const val ACTION_TASK_ALARM = "com.wateera.app.action.TASK_ALARM"
    const val ACTION_FOCUS_ALARM = "com.wateera.app.action.FOCUS_ALARM"

    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_PRAYER_KEY = "extra_prayer_key"
    const val EXTRA_TASK_ID = "extra_task_id"

    private const val REQ_FOCUS_ALARM = 70999
    private val PRAYER_KEYS = listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA")

    private fun prayerRequestCode(prayerKey: String): Int =
        7101 + PRAYER_KEYS.indexOf(prayerKey.uppercase()).coerceAtLeast(0)

    private fun taskRequestCode(taskId: String): Int =
        80000 + (taskId.hashCode() and 0xFFFF)

    private fun scheduleExactOrInexact(alarmManager: AlarmManager, triggerAtMillis: Long, pendingIntent: PendingIntent) {
        if (triggerAtMillis <= System.currentTimeMillis() + 500L) return
        runCatching {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }
    }

    fun reschedulePrayerNotifications(context: Context, prefs: UserPrefs) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        // Always cancel all 5 slots first so disabled prayers never fire
        PRAYER_KEYS.forEach { key ->
            val cancelIntent = Intent(context, WateeraAlarmReceiver::class.java).apply {
                action = ACTION_PRAYER_ALARM
            }
            val pi = PendingIntent.getBroadcast(
                context,
                prayerRequestCode(key),
                cancelIntent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                am.cancel(pi)
                pi.cancel()
            }
        }

        val enabledSet = prefs.prayerNotifyCsv
            .split(",")
            .map { it.trim().uppercase() }
            .filter { it in PRAYER_KEYS }
            .toSet()

        if (enabledSet.isEmpty()) return
        if (prefs.religion == "OTHER" || prefs.religion == "SKIPPED") return
        if (prefs.excuseActive && prefs.religion == "MUSLIM" && prefs.gender == "FEMALE") return

        val city = PrayerTimeCalculator.cityById(prefs.prayerCityId)
        val authority = PrayerTimeCalculator.authorityById(prefs.prayerAuthorityId)
        val zone = runCatching { ZoneId.of(city.tzId) }.getOrDefault(ZoneId.systemDefault())
        val nowZdt = LocalDateTime.now(zone).atZone(zone)
        val today = nowZdt.toLocalDate()
        val tomorrow = today.plusDays(1)
        val schedToday = PrayerTimeCalculator.calculate(today, city, authority, prefs.hanafiAsr)
        val schedTomorrow = PrayerTimeCalculator.calculate(tomorrow, city, authority, prefs.hanafiAsr)

        fun timeForKey(key: String, s: com.wateera.app.core.prayer.DailyPrayerSchedule): LocalTime = when (key) {
            "FAJR" -> s.fajr
            "DHUHR" -> s.dhuhr
            "ASR" -> s.asr
            "MAGHRIB" -> s.maghrib
            else -> s.isha
        }

        fun prayerName(key: String): String = when (key) {
            "FAJR" -> context.getString(R.string.prayer_fajr)
            "DHUHR" -> context.getString(R.string.prayer_dhuhr)
            "ASR" -> context.getString(R.string.prayer_asr)
            "MAGHRIB" -> context.getString(R.string.prayer_maghrib)
            else -> context.getString(R.string.prayer_isha)
        }

        enabledSet.forEach { key ->
            val candidateToday = today.atTime(timeForKey(key, schedToday)).atZone(zone)
            val triggerZdt = if (candidateToday.isAfter(nowZdt.plusSeconds(10))) {
                candidateToday
            } else {
                tomorrow.atTime(timeForKey(key, schedTomorrow)).atZone(zone)
            }
            val label = prayerName(key)
            val intent = Intent(context, WateeraAlarmReceiver::class.java).apply {
                action = ACTION_PRAYER_ALARM
                putExtra(EXTRA_PRAYER_KEY, key)
                putExtra(EXTRA_TITLE, context.getString(R.string.prayer_notif_title, label))
                putExtra(EXTRA_BODY, context.getString(R.string.prayer_notif_body, label))
            }
            val pi = PendingIntent.getBroadcast(
                context,
                prayerRequestCode(key),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            scheduleExactOrInexact(am, triggerZdt.toInstant().toEpochMilli(), pi)
        }
    }

    fun scheduleTaskAlarm(context: Context, task: TaskEntity) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        cancelTaskAlarm(context, task.id)
        if (task.isCompleted || task.deletedAtUtc != null || task.isArchived) return
        val epochDay = task.dueEpochDay ?: return
        val time = parseLocalTime(task.dueTimeLabel) ?: return
        val leadMinutes = when (task.reminderLabel.uppercase()) {
            "15M_BEFORE" -> 15L
            "30M_BEFORE" -> 30L
            "1H_BEFORE" -> 60L
            "NONE" -> return
            else -> 0L
        }
        val zone = ZoneId.systemDefault()
        val triggerMillis = LocalDate.ofEpochDay(epochDay)
            .atTime(time)
            .minusMinutes(leadMinutes)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        if (triggerMillis <= System.currentTimeMillis() + 5_000L) return

        val intent = Intent(context, WateeraAlarmReceiver::class.java).apply {
            action = ACTION_TASK_ALARM
            putExtra(EXTRA_TASK_ID, task.id)
            putExtra(EXTRA_TITLE, task.title)
            putExtra(EXTRA_BODY, "${task.dueTimeLabel} · ${task.lifeArea}")
        }
        val pi = PendingIntent.getBroadcast(
            context,
            taskRequestCode(task.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactOrInexact(am, triggerMillis, pi)
    }

    fun cancelTaskAlarm(context: Context, taskId: String) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, WateeraAlarmReceiver::class.java).apply {
            action = ACTION_TASK_ALARM
        }
        val pi = PendingIntent.getBroadcast(
            context,
            taskRequestCode(taskId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }

    fun scheduleFocusAlarm(context: Context, triggerAtMillis: Long, minutes: Int, taskTitle: String) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        cancelFocusAlarm(context)
        val body = if (taskTitle.isNotBlank()) {
            "$taskTitle · ${context.getString(R.string.focus_done_notif_body, minutes)}"
        } else {
            context.getString(R.string.focus_done_notif_body, minutes)
        }
        val intent = Intent(context, WateeraAlarmReceiver::class.java).apply {
            action = ACTION_FOCUS_ALARM
            putExtra(EXTRA_TITLE, context.getString(R.string.focus_done_notif_title))
            putExtra(EXTRA_BODY, body)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_FOCUS_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactOrInexact(am, triggerAtMillis, pi)
    }

    fun cancelFocusAlarm(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, WateeraAlarmReceiver::class.java).apply {
            action = ACTION_FOCUS_ALARM
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_FOCUS_ALARM,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }

    fun parseLocalTime(raw: String): LocalTime? {
        val match = Regex("""(\d{1,2}):(\d{2})""").find(raw.trim()) ?: return null
        val h = match.groupValues[1].toIntOrNull() ?: return null
        val m = match.groupValues[2].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return LocalTime.of(h, m)
    }
}

class WateeraAlarmReceiver : BroadcastReceiver() {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface AlarmEntryPoint {
        fun prefsStore(): UserPreferencesStore
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val title = intent.getStringExtra(WateeraAlarmScheduler.EXTRA_TITLE).orEmpty()
        val body = intent.getStringExtra(WateeraAlarmScheduler.EXTRA_BODY).orEmpty()
        if (title.isNotBlank()) {
            WateeraReminderWorker.showImmediateNotification(context, title, body)
        }
        if (action == WateeraAlarmScheduler.ACTION_PRAYER_ALARM) {
            val pendingResult = goAsync()
            CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val ep = EntryPointAccessors.fromApplication(context.applicationContext, AlarmEntryPoint::class.java)
                    val prefs = ep.prefsStore().prefsFlow.first()
                    WateeraAlarmScheduler.reschedulePrayerNotifications(context.applicationContext, prefs)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}

class WateeraBootReceiver : BroadcastReceiver() {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface BootEntryPoint {
        fun prefsStore(): UserPreferencesStore
        fun taskRepo(): TaskRepository
    }

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO).launch {
            try {
                val appCtx = context.applicationContext
                val ep = EntryPointAccessors.fromApplication(appCtx, BootEntryPoint::class.java)
                val prefs = ep.prefsStore().prefsFlow.first()
                WateeraAlarmScheduler.reschedulePrayerNotifications(appCtx, prefs)
                ep.taskRepo().observeActive().first()
                    .filter { !it.isCompleted && it.dueEpochDay != null && it.dueTimeLabel.isNotBlank() }
                    .forEach { WateeraAlarmScheduler.scheduleTaskAlarm(appCtx, it) }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
