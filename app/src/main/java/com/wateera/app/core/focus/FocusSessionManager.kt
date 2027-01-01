package com.wateera.app.core.focus

import android.content.Context
import android.os.SystemClock
import com.wateera.app.R
import com.wateera.app.core.notifications.WateeraAlarmScheduler
import com.wateera.app.data.work.WateeraReminderWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

data class FocusSessionState(
    val presetMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val linkedTaskId: String? = null,
    val linkedTaskTitle: String = ""
)

/**
 * Process-wide monotonic Focus/Pomodoro session manager.
 * Uses SystemClock.elapsedRealtime() so turning off the screen or navigating between screens
 * never drifts or resets the countdown, backed by an AlarmManager completion alert.
 */
@Singleton
class FocusSessionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(FocusSessionState())
    val state: StateFlow<FocusSessionState> = _state.asStateFlow()

    private var endElapsedRealtimeMs: Long = 0L
    private var tickJob: Job? = null

    fun setPreset(minutes: Int) {
        val safeMin = minutes.coerceIn(5, 120)
        tickJob?.cancel()
        WateeraAlarmScheduler.cancelFocusAlarm(context)
        endElapsedRealtimeMs = 0L
        _state.update {
            it.copy(
                presetMinutes = safeMin,
                remainingSeconds = safeMin * 60,
                isRunning = false
            )
        }
    }

    fun linkTask(taskId: String, taskTitle: String) {
        _state.update { it.copy(linkedTaskId = taskId, linkedTaskTitle = taskTitle) }
    }

    fun unlinkTask() {
        _state.update { it.copy(linkedTaskId = null, linkedTaskTitle = "") }
    }

    fun startForTask(taskId: String, taskTitle: String, minutes: Int = 25) {
        val safeMin = minutes.coerceIn(5, 120)
        tickJob?.cancel()
        WateeraAlarmScheduler.cancelFocusAlarm(context)
        _state.value = FocusSessionState(
            presetMinutes = safeMin,
            remainingSeconds = safeMin * 60,
            isRunning = false,
            linkedTaskId = taskId,
            linkedTaskTitle = taskTitle
        )
        start()
    }

    fun toggleStartPause() {
        if (_state.value.isRunning) pause() else start()
    }

    fun start() {
        val current = _state.value
        val startSeconds = if (current.remainingSeconds <= 0) current.presetMinutes * 60 else current.remainingSeconds
        val durationMs = startSeconds * 1000L
        endElapsedRealtimeMs = SystemClock.elapsedRealtime() + durationMs
        val triggerWallMs = System.currentTimeMillis() + durationMs

        _state.update { it.copy(remainingSeconds = startSeconds, isRunning = true) }
        WateeraAlarmScheduler.scheduleFocusAlarm(
            context = context,
            triggerAtMillis = triggerWallMs,
            minutes = current.presetMinutes,
            taskTitle = current.linkedTaskTitle
        )

        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive && _state.value.isRunning) {
                val leftMs = endElapsedRealtimeMs - SystemClock.elapsedRealtime()
                val leftSec = ((leftMs + 999L) / 1000L).toInt().coerceAtLeast(0)
                _state.update { it.copy(remainingSeconds = leftSec) }
                if (leftSec <= 0) {
                    onCompleted()
                    break
                }
                delay(500L)
            }
        }
    }

    fun pause() {
        tickJob?.cancel()
        WateeraAlarmScheduler.cancelFocusAlarm(context)
        val leftSec = if (endElapsedRealtimeMs > 0L) {
            ((endElapsedRealtimeMs - SystemClock.elapsedRealtime() + 999L) / 1000L).toInt().coerceAtLeast(0)
        } else {
            _state.value.remainingSeconds
        }
        endElapsedRealtimeMs = 0L
        _state.update { it.copy(remainingSeconds = leftSec, isRunning = false) }
    }

    fun reset() {
        tickJob?.cancel()
        WateeraAlarmScheduler.cancelFocusAlarm(context)
        endElapsedRealtimeMs = 0L
        _state.update {
            it.copy(remainingSeconds = it.presetMinutes * 60, isRunning = false)
        }
    }

    private fun onCompleted() {
        val current = _state.value
        endElapsedRealtimeMs = 0L
        WateeraAlarmScheduler.cancelFocusAlarm(context)
        _state.update { it.copy(remainingSeconds = 0, isRunning = false) }
        val body = if (current.linkedTaskTitle.isNotBlank()) {
            "${current.linkedTaskTitle} · ${context.getString(R.string.focus_done_notif_body, current.presetMinutes)}"
        } else {
            context.getString(R.string.focus_done_notif_body, current.presetMinutes)
        }
        WateeraReminderWorker.showImmediateNotification(
            context,
            context.getString(R.string.focus_done_notif_title),
            body
        )
    }
}
