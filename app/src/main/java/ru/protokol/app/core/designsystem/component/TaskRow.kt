package ru.protokol.app.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.formatShortDate
import ru.protokol.app.domain.model.Task
import java.time.LocalDate

/** Задача с чекбоксом: «Подготовить КП» / «Олег · до 15 нояб. · Планёрка». */
@Composable
fun TaskRow(
    task: Task,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showMeeting: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!task.isDone) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Checkbox(
            checked = task.isDone,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = ProtokolTheme.colors.success,
                uncheckedColor = ProtokolTheme.colors.line,
            ),
        )
        Column(
            Modifier
                .weight(1f)
                .padding(top = 12.dp, end = 4.dp),
        ) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (task.isDone) ProtokolTheme.colors.textSecondary else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
            )
            val parts = buildList {
                add(task.assignee)
                task.dueDate?.let { add(stringResource(R.string.task_due, formatShortDate(it))) }
                if (showMeeting) add(task.meetingTitle)
            }
            val overdue = !task.isDone && task.dueDate?.isBefore(LocalDate.now()) == true
            Text(
                text = parts.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = if (overdue) MaterialTheme.colorScheme.error else ProtokolTheme.colors.textSecondary,
            )
        }
    }
}
