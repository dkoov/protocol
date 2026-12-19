package ru.protokol.app.feature.tasks

import androidx.annotation.StringRes
import ru.protokol.app.R
import ru.protokol.app.domain.model.Task
import java.time.LocalDateTime

enum class TasksFilter(@StringRes val labelRes: Int) {
    ACTIVE(R.string.tasks_active),

    /** Активные задачи, где ответственный назван именем пользователя из профиля. */
    MINE(R.string.tasks_mine),
    DONE(R.string.tasks_done),
}

/** Задачи одной встречи: заголовок группы — название и дата встречи. */
data class TaskGroup(
    val meetingId: String,
    val meetingTitle: String,
    /** null — встреча не нашлась в списке (например, ещё не загрузился). */
    val meetingStartedAt: LocalDateTime?,
    val tasks: List<Task>,
)

data class TasksUiState(
    val filter: TasksFilter = TasksFilter.ACTIVE,
    val groups: List<TaskGroup> = emptyList(),
    val activeCount: Int = 0,
    /** Имя из профиля пустое — фильтр «Мои» работать не может, экран подсказывает, где его указать. */
    val hasUserName: Boolean = true,
    val isLoading: Boolean = true,
    /** Только что отмеченные задачи, которые сейчас плавно исчезают из списка. */
    val hidingIds: Set<String> = emptySet(),
    /** Задача, открытая на редактирование. */
    val editing: Task? = null,
    val error: ru.protokol.app.core.ui.UiMessage? = null,
) {
    val isEmpty: Boolean get() = groups.isEmpty()
}
