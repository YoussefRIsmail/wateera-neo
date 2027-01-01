package com.wateera.app.core.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.wateera.app.MainActivity
import com.wateera.app.R
import com.wateera.app.core.prayer.PrayerTimeCalculator
import com.wateera.app.data.local.TaskDao
import com.wateera.app.data.local.UserPreferencesStore
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class WateeraWidgetProvider : AppWidgetProvider() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun taskDao(): TaskDao
        fun prefsStore(): UserPreferencesStore
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val ep = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
                val prefs = ep.prefsStore().prefsFlow.first()
                val today = LocalDate.now().toEpochDay()
                val allTasks = ep.taskDao().observeActive().first()
                val todayTasks = allTasks.filter { it.dueEpochDay == null || it.dueEpochDay <= today }
                val doneCount = todayTasks.count { it.isCompleted }
                val pendingTasks = todayTasks.filter { !it.isCompleted }.take(3)

                val showPrayer = prefs.religion != "OTHER" && prefs.religion != "SKIPPED"
                val prayerLine = if (showPrayer) {
                    val city = PrayerTimeCalculator.cityById(prefs.prayerCityId)
                    val auth = PrayerTimeCalculator.authorityById(prefs.prayerAuthorityId)
                    val schedule = PrayerTimeCalculator.calculate(LocalDate.now(), city, auth, prefs.hanafiAsr)
                    val (key, time) = schedule.nextPrayer(LocalTime.now())
                    val label = prayerDisplayName(context, key)
                    val prefix = context.getString(R.string.prayer_next_label)
                    val fmt = time.format(DateTimeFormatter.ofPattern("hh:mm a"))
                    "$prefix: $label · $fmt"
                } else ""

                val openAppIntent = PendingIntent.getActivity(
                    context,
                    101,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val quickCaptureIntent = PendingIntent.getActivity(
                    context,
                    102,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(MainActivity.EXTRA_OPEN_QUICK_CAPTURE, true)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                appWidgetIds.forEach { widgetId ->
                    val views = RemoteViews(context.packageName, R.layout.widget_wateera_today)
                    views.setTextViewText(R.id.widget_title, context.getString(R.string.widget_header_today))
                    views.setTextViewText(R.id.widget_progress, "$doneCount/${todayTasks.size}")
                    views.setOnClickPendingIntent(R.id.widget_root, openAppIntent)
                    views.setOnClickPendingIntent(R.id.widget_quick_add, quickCaptureIntent)

                    if (prayerLine.isNotBlank()) {
                        views.setViewVisibility(R.id.widget_prayer_line, View.VISIBLE)
                        views.setTextViewText(R.id.widget_prayer_line, prayerLine)
                    } else {
                        views.setViewVisibility(R.id.widget_prayer_line, View.GONE)
                    }

                    val ids = listOf(R.id.widget_task_1, R.id.widget_task_2, R.id.widget_task_3)
                    if (pendingTasks.isEmpty()) {
                        views.setViewVisibility(ids[0], View.VISIBLE)
                        views.setTextViewText(ids[0], context.getString(R.string.widget_all_done))
                        views.setViewVisibility(ids[1], View.GONE)
                        views.setViewVisibility(ids[2], View.GONE)
                    } else {
                        ids.forEachIndexed { idx, viewId ->
                            val t = pendingTasks.getOrNull(idx)
                            if (t != null) {
                                views.setViewVisibility(viewId, View.VISIBLE)
                                views.setTextViewText(viewId, "• ${t.title}")
                            } else {
                                views.setViewVisibility(viewId, View.GONE)
                            }
                        }
                    }
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pending.finish()
            }
        }
    }

    private fun prayerDisplayName(context: Context, key: String): String = when (key) {
        "FAJR" -> context.getString(R.string.prayer_fajr)
        "DHUHR" -> context.getString(R.string.prayer_dhuhr)
        "ASR" -> context.getString(R.string.prayer_asr)
        "MAGHRIB" -> context.getString(R.string.prayer_maghrib)
        "ISHA" -> context.getString(R.string.prayer_isha)
        else -> key
    }

    companion object {
        fun requestUpdate(context: Context) {
            runCatching {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, WateeraWidgetProvider::class.java))
                if (ids.isNotEmpty()) {
                    val intent = Intent(context, WateeraWidgetProvider::class.java).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    }
                    context.sendBroadcast(intent)
                }
            }
        }
    }
}
