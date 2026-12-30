package com.wateera.app.feature.detail

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.wateera.app.data.local.SubtaskEntity
import com.wateera.app.data.local.TaskEntity
import com.wateera.app.data.work.WateeraReminderWorker
import com.wateera.app.domain.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltViewModel
class ItemDetailViewModel @Inject constructor(
    private val taskRepo: TaskRepository
) : ViewModel() {
    fun observeTask(id: String): Flow<TaskEntity?> = taskRepo.observeById(id)
    fun observeSubtasks(id: String): Flow<List<SubtaskEntity>> = taskRepo.observeSubtasks(id)

    fun toggleFavorite(task: TaskEntity) = viewModelScope.launch { taskRepo.toggleFavorite(task.id, task.isFavorite) }
    fun toggleSubtask(sub: SubtaskEntity) = viewModelScope.launch { taskRepo.toggleSubtask(sub.id, sub.isCompleted) }
    fun deleteSubtask(subId: String) = viewModelScope.launch { taskRepo.deleteSubtask(subId) }
    fun addSubtask(taskId: String, title: String, subtitle: String, tone: Int) = viewModelScope.launch {
        taskRepo.addSubtask(taskId, title, subtitle, tone)
    }
    fun duplicate(task: TaskEntity) = viewModelScope.launch { taskRepo.duplicate(task) }
    fun archive(taskId: String) = viewModelScope.launch { taskRepo.archive(taskId) }
    fun softDelete(taskId: String) = viewModelScope.launch { taskRepo.softDelete(taskId) }

    fun scheduleReminderIn30m(context: Context, task: TaskEntity) {
        val data = Data.Builder().putString("title", task.title).putString("body", "${task.lifeArea} · ${task.priority}").build()
        val req = OneTimeWorkRequestBuilder<WateeraReminderWorker>().setInitialDelay(30, TimeUnit.MINUTES).setInputData(data).build()
        WorkManager.getInstance(context).enqueue(req)
    }
}
