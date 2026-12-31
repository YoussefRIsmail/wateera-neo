package com.wateera.app.feature.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.data.local.UserPreferencesStore
import com.wateera.app.domain.engine.DomainCalculators
import com.wateera.app.domain.engine.StreakAndAnalyticsEngine
import com.wateera.app.domain.repository.HabitRepository
import com.wateera.app.domain.repository.TaskRepository
import com.wateera.app.feature.today.HabitItemUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import java.time.LocalDate
import javax.inject.Inject

data class InsightsUiState(
    val selectedRange: Int = 0,
    val bestStreak: Int = 0,
    val completedHabitsToday: Int = 0,
    val totalHabits: Int = 0,
    val completedTasks: Int = 0,
    val totalTasks: Int = 0,
    val taskCompletionPercent: Int = 0,
    val weeklyTaskSeries: List<Float> = emptyList(),
    val weeklyHabitSeries: List<Float> = emptyList(),
    val heatmap28: List<Int> = List(28) { 0 },
    val heatmap112: List<Int> = List(112) { 0 },
    val habits: List<HabitItemUi> = emptyList()
)

@HiltViewModel
class InsightsViewModel @Inject constructor(
    taskRepo: TaskRepository,
    habitRepo: HabitRepository,
    prefsStore: UserPreferencesStore
) : ViewModel() {
    private val rangeFlow = MutableStateFlow(0)

    val uiState: StateFlow<InsightsUiState> = combine(
        taskRepo.observeActive(),
        habitRepo.observeHabits(),
        habitRepo.observeLogs(),
        prefsStore.prefsFlow,
        rangeFlow
    ) { tasks, habits, logs, prefs, range ->
        val today = LocalDate.now().toEpochDay()
        val byHabit = logs.groupBy { it.habitId }
        val hItems = habits.map { h ->
            val days = byHabit[h.id].orEmpty().map { it.epochDay }.toSet()
            HabitItemUi(
                h,
                days.contains(today),
                StreakAndAnalyticsEngine.computeCurrentStreak(
                    days,
                    today,
                    prefs.streakFreezeActive,
                    prefs.streakFreezeStartEpochDay
                )
            )
        }
        val taskCounts = tasks.mapNotNull { it.completedEpochDay }.groupingBy { it }.eachCount()
        val habitCounts = logs.groupingBy { it.epochDay }.eachCount()
        val combinedCounts = (taskCounts.keys + habitCounts.keys).associateWith { (taskCounts[it] ?: 0) + (habitCounts[it] ?: 0) }
        val completedT = tasks.count { it.isCompleted }

        InsightsUiState(
            selectedRange = range,
            bestStreak = hItems.maxOfOrNull { it.currentStreak } ?: 0,
            completedHabitsToday = hItems.count { it.doneToday },
            totalHabits = hItems.size,
            completedTasks = completedT,
            totalTasks = tasks.size,
            taskCompletionPercent = DomainCalculators.completionPercent(completedT, tasks.size),
            weeklyTaskSeries = StreakAndAnalyticsEngine.lastSevenDaysSeries(taskCounts, today, tasks.size),
            weeklyHabitSeries = StreakAndAnalyticsEngine.lastSevenDaysSeries(habitCounts, today, habits.size),
            heatmap28 = StreakAndAnalyticsEngine.heatmap28Days(combinedCounts, today),
            heatmap112 = StreakAndAnalyticsEngine.heatmapDays(combinedCounts, today, 112),
            habits = hItems
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InsightsUiState())

    fun selectRange(idx: Int) { rangeFlow.value = idx }
}
