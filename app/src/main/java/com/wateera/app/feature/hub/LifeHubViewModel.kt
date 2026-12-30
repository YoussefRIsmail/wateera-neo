package com.wateera.app.feature.hub

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.data.local.*
import com.wateera.app.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LifeHubUiState(
    val tasks: List<TaskEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val routines: List<RoutineEntity> = emptyList(),
    val resources: List<ResourceEntity> = emptyList(),
    val transactions: List<FinanceTransactionEntity> = emptyList()
) {
    val netBalanceMinor: Long get() = transactions.sumOf { if (it.isIncome) it.amountMinorUnits else -it.amountMinorUnits }
}

@HiltViewModel
class LifeHubViewModel @Inject constructor(
    taskRepo: TaskRepository,
    private val planningRepo: PlanningRepository,
    private val knowledgeRepo: KnowledgeRepository,
    private val financeRepo: FinanceRepository
) : ViewModel() {

    val uiState: StateFlow<LifeHubUiState> = combine(
        taskRepo.observeActive(),
        knowledgeRepo.observeNotes(),
        planningRepo.observeProjects(),
        planningRepo.observeGoals(),
        planningRepo.observeRoutines(),
        knowledgeRepo.observeResources(),
        financeRepo.observeTransactions()
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        LifeHubUiState(
            tasks = arr[0] as List<TaskEntity>,
            notes = arr[1] as List<NoteEntity>,
            projects = arr[2] as List<ProjectEntity>,
            goals = arr[3] as List<GoalEntity>,
            routines = arr[4] as List<RoutineEntity>,
            resources = arr[5] as List<ResourceEntity>,
            transactions = arr[6] as List<FinanceTransactionEntity>
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LifeHubUiState())

    fun updateNote(note: NoteEntity, title: String, content: String) = viewModelScope.launch { knowledgeRepo.updateNote(note, title, content) }
    fun deleteNote(id: String) = viewModelScope.launch { knowledgeRepo.deleteNote(id) }
    fun advanceProject(p: ProjectEntity) = viewModelScope.launch { planningRepo.advanceProject(p) }
    fun deleteProject(id: String) = viewModelScope.launch { planningRepo.deleteProject(id) }
    fun adjustGoal(g: GoalEntity, delta: Int) = viewModelScope.launch { planningRepo.adjustGoal(g, delta) }
    fun deleteGoal(id: String) = viewModelScope.launch { planningRepo.deleteGoal(id) }
    fun toggleRoutineStep(r: RoutineEntity, idx: Int) = viewModelScope.launch { planningRepo.toggleRoutineStep(r, idx) }
    fun resetRoutine(r: RoutineEntity) = viewModelScope.launch { planningRepo.resetRoutine(r) }
    fun deleteRoutine(id: String) = viewModelScope.launch { planningRepo.deleteRoutine(id) }
    fun cycleResourceStatus(r: ResourceEntity) = viewModelScope.launch { knowledgeRepo.cycleResourceStatus(r) }
    fun deleteResource(id: String) = viewModelScope.launch { knowledgeRepo.deleteResource(id) }
    fun addTransaction(title: String, minor: Long, isIncome: Boolean, cat: String) = viewModelScope.launch { financeRepo.saveTransaction(title, minor, isIncome, cat) }
    fun deleteTransaction(id: String) = viewModelScope.launch { financeRepo.deleteTransaction(id) }
    fun exportFinanceCsv(onReady: (String) -> Unit) = viewModelScope.launch { onReady(financeRepo.exportCsv()) }
}
