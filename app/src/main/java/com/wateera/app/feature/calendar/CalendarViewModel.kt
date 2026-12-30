package com.wateera.app.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.data.local.CalendarEventEntity
import com.wateera.app.data.local.TaskEntity
import com.wateera.app.domain.engine.ConflictDetector
import com.wateera.app.domain.repository.CalendarRepository
import com.wateera.app.domain.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class CalendarViewMode { DAY, WEEK, MONTH, AGENDA }

data class CalendarUiState(
    val viewMode: CalendarViewMode = CalendarViewMode.WEEK,
    val selectedDayOffset: Int = 0,
    val events: List<CalendarEventEntity> = emptyList(),
    val dayEvents: List<CalendarEventEntity> = emptyList(),
    val dayTasks: List<TaskEntity> = emptyList(),
    val conflictingIds: Set<String> = emptySet(),
    val eventDays: Set<Long> = emptySet()
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val calendarRepo: CalendarRepository,
    private val taskRepo: TaskRepository
) : ViewModel() {
    private val _selectedDayOffset = MutableStateFlow(0)
    private val _viewMode = MutableStateFlow(CalendarViewMode.WEEK)

    val uiState: StateFlow<CalendarUiState> = combine(
        calendarRepo.observeEvents(),
        taskRepo.observeActive(),
        _selectedDayOffset,
        _viewMode
    ) { allEvents, allTasks, offset, mode ->
        val selectedEpoch = LocalDate.now().plusDays(offset.toLong()).toEpochDay()
        val forDay = allEvents.filter { it.epochDay == selectedEpoch }
        val tasksForDay = allTasks.filter { it.dueEpochDay == selectedEpoch }
        CalendarUiState(
            viewMode = mode,
            selectedDayOffset = offset,
            events = allEvents,
            dayEvents = forDay,
            dayTasks = tasksForDay,
            conflictingIds = ConflictDetector.findOverlappingIds(
                forDay.map { ev ->
                    val startMin = ev.startHour * 60
                    com.wateera.app.domain.engine.TimeSlot(ev.id, ev.epochDay, startMin, startMin + ev.durationMinutes)
                }
            ),
            eventDays = allEvents.map { it.epochDay }.toSet() + allTasks.mapNotNull { it.dueEpochDay }.toSet()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarUiState())

    fun selectDayOffset(offset: Int) { _selectedDayOffset.value = offset }
    fun selectViewMode(mode: CalendarViewMode) { _viewMode.value = mode }

    fun addEvent(title: String, location: String, moduleLabel: String, startHour: Int, durationMinutes: Int = 60) = viewModelScope.launch {
        if (title.isBlank()) return@launch
        val clampedHour = startHour.coerceIn(6, 22)
        val epoch = LocalDate.now().plusDays(_selectedDayOffset.value.toLong()).toEpochDay()
        val amPm = if (clampedHour < 12) "AM" else "PM"
        val displayH = when { clampedHour == 0 -> 12; clampedHour > 12 -> clampedHour - 12; else -> clampedHour }
        calendarRepo.saveEvent(
            CalendarEventEntity(
                title = title.trim(),
                moduleLabel = moduleLabel.ifBlank { "Work" },
                location = location.trim().ifBlank { "Local" },
                epochDay = epoch,
                startHour = clampedHour,
                durationMinutes = durationMinutes.coerceIn(15, 240),
                timeDisplay = String.format("%02d:00 %s · %dm", displayH, amPm, durationMinutes),
                toneIndex = clampedHour % 3
            )
        )
    }

    fun deleteEvent(eventId: String) = viewModelScope.launch { calendarRepo.deleteEvent(eventId) }
}
