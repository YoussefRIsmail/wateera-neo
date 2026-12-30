package com.wateera.app.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.data.local.CalendarEventEntity
import com.wateera.app.domain.engine.ConflictDetector
import com.wateera.app.domain.engine.TimeSlot
import com.wateera.app.domain.repository.CalendarRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class CalendarUiState(
    val events: List<CalendarEventEntity> = emptyList(),
    val selectedDayOffset: Int = 0,
    val conflictingIds: Set<String> = emptySet()
) {
    val selectedEpochDay: Long get() = LocalDate.now().toEpochDay() + selectedDayOffset
    val dayEvents: List<CalendarEventEntity> get() = events.filter { it.epochDay == selectedEpochDay }
}

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val calendarRepo: CalendarRepository
) : ViewModel() {
    private val dayOffsetFlow = MutableStateFlow(0)

    val uiState: StateFlow<CalendarUiState> = combine(calendarRepo.observeEvents(), dayOffsetFlow) { events, offset ->
        val slots = events.map { TimeSlot(it.id, it.epochDay, it.startHour * 60, it.startHour * 60 + it.durationMinutes) }
        CalendarUiState(events, offset, ConflictDetector.findOverlappingIds(slots))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarUiState())

    fun selectDayOffset(offset: Int) { dayOffsetFlow.value = offset }

    fun addEvent(title: String, location: String, hour: Int) = viewModelScope.launch {
        if (title.isBlank()) return@launch
        val safeHour = hour.coerceIn(0, 23)
        val day = uiState.value.selectedEpochDay
        calendarRepo.saveEvent(
            CalendarEventEntity(
                title = title.trim(),
                moduleLabel = "Personal",
                location = location.trim().ifBlank { "Local" },
                epochDay = day,
                startHour = safeHour,
                timeDisplay = String.format("%02d:00 · %s", safeHour, location.ifBlank { "Local" }),
                toneIndex = (0..2).random()
            )
        )
    }

    fun deleteEvent(eventId: String) = viewModelScope.launch { calendarRepo.deleteEvent(eventId) }
}
