package com.wateera.app.feature.calendar

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.core.auth.GoogleAccountSyncManager
import com.wateera.app.data.local.CalendarEventEntity
import com.wateera.app.data.local.HabitEntity
import com.wateera.app.data.local.TaskEntity
import com.wateera.app.data.repository.TrashUndoCoordinator
import com.wateera.app.domain.engine.ConflictDetector
import com.wateera.app.domain.repository.CalendarRepository
import com.wateera.app.domain.repository.HabitRepository
import com.wateera.app.domain.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class CalendarViewMode { DAY, THREE_DAY, WEEK, MONTH, HABITS, AGENDA }
enum class CalendarSourceFilter { ALL, LOCAL, GOOGLE }

@Immutable
data class CalendarUiState(
    val viewMode: CalendarViewMode = CalendarViewMode.DAY,
    val sourceFilter: CalendarSourceFilter = CalendarSourceFilter.ALL,
    val zoomScale: Float = 1.0f, // 0.7f (compact) .. 2.2f (detailed)
    val selectedDayOffset: Int = 0,
    val events: List<CalendarEventEntity> = emptyList(),
    val dayEvents: List<CalendarEventEntity> = emptyList(),
    val dayTasks: List<TaskEntity> = emptyList(),
    val conflictingIds: Set<String> = emptySet(),
    val eventDays: Set<Long> = emptySet(),
    val eventCountsByDay: Map<Long, Int> = emptyMap(),
    val habits: List<HabitEntity> = emptyList(),
    val habitLogsByHabitId: Map<String, Set<Long>> = emptyMap()
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val calendarRepo: CalendarRepository,
    private val taskRepo: TaskRepository,
    private val habitRepo: HabitRepository,
    private val trashCoordinator: TrashUndoCoordinator
) : ViewModel() {
    private val _selectedDayOffset = MutableStateFlow(0)
    private val _viewMode = MutableStateFlow(CalendarViewMode.DAY)
    private val _sourceFilter = MutableStateFlow(CalendarSourceFilter.ALL)
    private val _zoomScale = MutableStateFlow(1.0f)

    private val controlsFlow = combine(_selectedDayOffset, _viewMode, _sourceFilter, _zoomScale) { off, mode, src, zoom ->
        Controls(off, mode, src, zoom)
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        calendarRepo.observeEvents(),
        taskRepo.observeActive(),
        habitRepo.observeHabits(),
        habitRepo.observeLogs(),
        controlsFlow
    ) { allEvents, allTasks, allHabits, allHabitLogs, ctrl ->
        val logsByHabit = allHabitLogs.groupBy { it.habitId }.mapValues { (_, list) -> list.map { it.epochDay }.toSet() }
        val filteredEvents = when (ctrl.sourceFilter) {
            CalendarSourceFilter.ALL -> allEvents
            CalendarSourceFilter.LOCAL -> allEvents.filter { !it.id.startsWith("gcal_") && !it.moduleLabel.equals("Google Calendar", ignoreCase = true) }
            CalendarSourceFilter.GOOGLE -> allEvents.filter { it.id.startsWith("gcal_") || it.moduleLabel.equals("Google Calendar", ignoreCase = true) }
        }.sortedWith(compareBy<CalendarEventEntity> { it.epochDay }.thenBy { it.startHour })

        val selectedEpoch = LocalDate.now().plusDays(ctrl.offset.toLong()).toEpochDay()
        val forDay = filteredEvents.filter { it.epochDay == selectedEpoch }
        val tasksForDay = allTasks.filter { it.dueEpochDay == selectedEpoch }
        val timedForDay = forDay.filter { !it.timeDisplay.equals("All day", ignoreCase = true) && it.startHour > 0 }

        val counts = mutableMapOf<Long, Int>()
        filteredEvents.forEach { counts[it.epochDay] = (counts[it.epochDay] ?: 0) + 1 }
        allTasks.mapNotNull { it.dueEpochDay }.forEach { counts[it] = (counts[it] ?: 0) + 1 }

        CalendarUiState(
            viewMode = ctrl.mode,
            sourceFilter = ctrl.sourceFilter,
            zoomScale = ctrl.zoom,
            selectedDayOffset = ctrl.offset,
            events = filteredEvents,
            dayEvents = forDay,
            dayTasks = tasksForDay,
            conflictingIds = ConflictDetector.findOverlappingIds(
                timedForDay.map { ev ->
                    val startMin = ev.startHour * 60 + parseMinute(ev.timeDisplay)
                    com.wateera.app.domain.engine.TimeSlot(ev.id, ev.epochDay, startMin, startMin + ev.durationMinutes)
                }
            ),
            eventDays = counts.keys,
            eventCountsByDay = counts,
            habits = allHabits,
            habitLogsByHabitId = logsByHabit
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarUiState())

    fun selectDayOffset(offset: Int) { _selectedDayOffset.value = offset }
    fun shiftDays(delta: Int) { _selectedDayOffset.value += delta }
    fun jumpToToday() { _selectedDayOffset.value = 0 }
    fun selectViewMode(mode: CalendarViewMode) { _viewMode.value = mode }
    fun selectSourceFilter(filter: CalendarSourceFilter) { _sourceFilter.value = filter }

    fun adjustZoom(factor: Float) {
        _zoomScale.value = (_zoomScale.value * factor).coerceIn(0.68f, 2.2f)
    }

    fun zoomIn() { _zoomScale.value = (_zoomScale.value + 0.28f).coerceIn(0.68f, 2.2f) }
    fun zoomOut() { _zoomScale.value = (_zoomScale.value - 0.28f).coerceIn(0.68f, 2.2f) }
    fun resetZoom() { _zoomScale.value = 1.0f }

    fun addEvent(
        title: String,
        location: String,
        moduleLabel: String,
        startHour: Int,
        startMinute: Int = 0,
        durationMinutes: Int = 60,
        isAllDay: Boolean = false,
        syncToGoogle: Boolean = false,
        onGoogleSynced: (Boolean) -> Unit = {}
    ) = viewModelScope.launch {
        if (title.isBlank()) return@launch
        val clampedHour = if (isAllDay) 0 else startHour.coerceIn(0, 23)
        val clampedMin = if (isAllDay) 0 else startMinute.coerceIn(0, 59)
        val epoch = LocalDate.now().plusDays(_selectedDayOffset.value.toLong()).toEpochDay()
        val display = if (isAllDay) {
            "All day"
        } else {
            val amPm = if (clampedHour < 12) "AM" else "PM"
            val displayH = when { clampedHour == 0 -> 12; clampedHour > 12 -> clampedHour - 12; else -> clampedHour }
            String.format("%02d:%02d %s · %dm", displayH, clampedMin, amPm, durationMinutes)
        }
        val event = CalendarEventEntity(
            title = title.trim(),
            moduleLabel = moduleLabel.ifBlank { "Work" },
            location = location.trim().ifBlank { "Local" },
            epochDay = epoch,
            startHour = clampedHour,
            durationMinutes = durationMinutes.coerceIn(15, 360),
            timeDisplay = display,
            toneIndex = (if (isAllDay) 1 else clampedHour) % 3
        )
        calendarRepo.saveEvent(event)
        if (syncToGoogle && GoogleAccountSyncManager.getLastSignedInProfile(appContext) != null) {
            val pushRes = GoogleAccountSyncManager.pushEventToGoogleCalendar(
                context = appContext,
                title = event.title,
                location = event.location,
                epochDay = event.epochDay,
                startHour = clampedHour,
                durationMinutes = event.durationMinutes,
                startMinute = clampedMin,
                isAllDay = isAllDay
            )
            pushRes.onSuccess { googleId ->
                calendarRepo.markLocalEventSyncedToGoogle(event, googleId)
                onGoogleSynced(true)
            }.onFailure {
                onGoogleSynced(false)
            }
        }
    }

    fun deleteEvent(event: CalendarEventEntity) = viewModelScope.launch {
        calendarRepo.deleteEvent(event.id)
        trashCoordinator.notifyDeleted("EVENT", event.id, event.title, event.timeDisplay)
    }

    fun deleteEvent(eventId: String) = viewModelScope.launch {
        calendarRepo.deleteEvent(eventId)
        trashCoordinator.notifyDeleted("EVENT", eventId, "")
    }

    private fun parseMinute(display: String): Int =
        Regex(""":(\d{2})""").find(display)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0

    private data class Controls(
        val offset: Int,
        val mode: CalendarViewMode,
        val sourceFilter: CalendarSourceFilter,
        val zoom: Float
    )

    fun toggleHabitToday(habitId: String) = viewModelScope.launch { habitRepo.toggleToday(habitId) }
    fun toggleHabitOnDate(habitId: String, epochDay: Long) = viewModelScope.launch { habitRepo.toggleOnDate(habitId, epochDay) }
}
