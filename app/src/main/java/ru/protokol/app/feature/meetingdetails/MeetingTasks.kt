package ru.protokol.app.feature.meetingdetails

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.component.EmptyState
import ru.protokol.app.core.designsystem.component.PCard
import ru.protokol.app.core.designsystem.component.RowDivider
import ru.protokol.app.core.designsystem.component.SectionLabel
import ru.protokol.app.domain.model.Task
import ru.protokol.app.feature.tasks.TaskItem

internal data class TaskActions(
    val onCheckedChange: (String, Boolean) -> Unit,
    val onEdit: (Task) -> Unit,
)

@Composable
private fun MeetingTask(task: Task, actions: TaskActions) {
    TaskItem(
        task = task,
        onCheckedChange = { actions.onCheckedChange(task.id, it) },
        onEdit = { actions.onEdit(task) },
    )
}

/** Карточка «ЗАДАЧИ · Все N»: первые задачи встречи; «Все» открывает вкладку «Задачи». */
@Composable
internal fun TasksPreviewCard(
    tasks: List<Task>,
    actions: TaskActions,
    onAllTasks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PCard(modifier = modifier, contentPadding = PaddingValues(top = 16.dp, bottom = 2.dp)) {
        SectionLabel(
            stringResource(R.string.section_tasks),
            action = stringResource(R.string.meetings_tasks_all, tasks.size),
            onAction = onAllTasks,
            modifier = Modifier.padding(start = 16.dp, end = 12.dp),
        )
        tasks.take(TASKS_PREVIEW).forEachIndexed { i, task ->
            if (i > 0) RowDivider()
            MeetingTask(task, actions)
        }
    }
}

private const val TASKS_PREVIEW = 3

internal fun LazyListScope.tasksItems(tasks: List<Task>, actions: TaskActions) {
    if (tasks.isEmpty()) {
        item(key = "tasks_empty") {
            EmptyState(
                icon = Icons.Outlined.TaskAlt,
                title = stringResource(R.string.meeting_no_tasks),
                modifier = Modifier.padding(top = 24.dp),
            )
        }
        return
    }
    item(key = "tasks_card") {
        PCard(modifier = Modifier.padding(top = 20.dp), contentPadding = PaddingValues(0.dp)) {
            tasks.forEachIndexed { i, task ->
                if (i > 0) RowDivider()
                MeetingTask(task, actions)
            }
        }
    }
}
