package com.wateera.app.feature.hub

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wateera.app.data.local.*
import com.wateera.app.data.repository.TrashUndoCoordinator
import com.wateera.app.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class LifeHubUiState(
    val tasks: List<TaskEntity> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val transactions: List<FinanceTransactionEntity> = emptyList()
) {
    val netBalanceMinor: Long get() = transactions.sumOf { if (it.isIncome) it.amountMinorUnits else -it.amountMinorUnits }
}

@HiltViewModel
class LifeHubViewModel @Inject constructor(
    taskRepo: TaskRepository,
    private val planningRepo: PlanningRepository,
    private val financeRepo: FinanceRepository,
    private val trashCoordinator: TrashUndoCoordinator
) : ViewModel() {

    val uiState: StateFlow<LifeHubUiState> = combine(
        taskRepo.observeActive(),
        planningRepo.observeProjects(),
        planningRepo.observeGoals(),
        financeRepo.observeTransactions()
    ) { tasks, projects, goals, transactions ->
        LifeHubUiState(
            tasks = tasks,
            projects = projects,
            goals = goals,
            transactions = transactions
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LifeHubUiState())

    fun addProject(name: String, desc: String, area: String) = viewModelScope.launch { planningRepo.saveProject(name, desc, area) }
    fun updateProject(p: ProjectEntity, name: String, desc: String, area: String, progress: Int) = viewModelScope.launch {
        planningRepo.updateProject(p, name, desc, area, progress)
    }
    fun advanceProject(p: ProjectEntity) = viewModelScope.launch { planningRepo.advanceProject(p) }
    fun deleteProject(p: ProjectEntity) = viewModelScope.launch {
        planningRepo.deleteProject(p.id)
        trashCoordinator.notifyDeleted("PROJECT", p.id, p.name, p.lifeArea)
    }

    fun addGoal(title: String, target: Int, unit: String) = viewModelScope.launch { planningRepo.saveGoal(title, target, unit) }
    fun updateGoal(g: GoalEntity, title: String, target: Int, unit: String, area: String) = viewModelScope.launch {
        planningRepo.updateGoal(g, title, target, unit, area)
    }
    fun adjustGoal(g: GoalEntity, delta: Int) = viewModelScope.launch { planningRepo.adjustGoal(g, delta) }
    fun deleteGoal(g: GoalEntity) = viewModelScope.launch {
        planningRepo.deleteGoal(g.id)
        trashCoordinator.notifyDeleted("GOAL", g.id, g.title, g.lifeArea)
    }

    fun addTransaction(title: String, minor: Long, isIncome: Boolean, cat: String) = viewModelScope.launch {
        financeRepo.saveTransaction(title, minor, isIncome, cat)
    }
    fun deleteTransaction(tx: FinanceTransactionEntity) = viewModelScope.launch {
        financeRepo.deleteTransaction(tx.id)
        trashCoordinator.notifyDeleted("FINANCE", tx.id, tx.title, tx.category)
    }
    fun exportFinanceCsv(onReady: (String) -> Unit) = viewModelScope.launch { onReady(financeRepo.exportCsv()) }
}
