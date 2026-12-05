package ru.protokol.app.feature.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.protokol.app.domain.repository.TaskRepository
import javax.inject.Inject

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
) : ViewModel() {

    private val filter = MutableStateFlow(TasksFilter.ACTIVE)

    val uiState: StateFlow<TasksUiState> = combine(taskRepository.observeTasks(), filter) { tasks, f ->
        val (done, active) = tasks.partition { it.isDone }
        TasksUiState(
            filter = f,
            tasks = if (f == TasksFilter.ACTIVE) active else done,
            activeCount = active.size,
            doneCount = done.size,
            isLoading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasksUiState())

    fun onFilterChange(value: TasksFilter) {
        filter.value = value
    }

    fun onTaskCheckedChange(taskId: String, isDone: Boolean) {
        viewModelScope.launch { taskRepository.setDone(taskId, isDone) }
    }
}
