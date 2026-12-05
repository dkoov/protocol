package ru.protokol.app.feature.tasks

import androidx.annotation.StringRes
import ru.protokol.app.R
import ru.protokol.app.domain.model.Task

enum class TasksFilter(@StringRes val labelRes: Int) {
    ACTIVE(R.string.tasks_active),
    DONE(R.string.tasks_done),
}

data class TasksUiState(
    val filter: TasksFilter = TasksFilter.ACTIVE,
    val tasks: List<Task> = emptyList(),
    val activeCount: Int = 0,
    val doneCount: Int = 0,
    val isLoading: Boolean = true,
)
