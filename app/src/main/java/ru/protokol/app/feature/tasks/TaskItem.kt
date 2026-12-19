package ru.protokol.app.feature.tasks

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.CheckCircle
import ru.protokol.app.core.designsystem.formatShortDate
import ru.protokol.app.domain.model.Task

/**
 * Строка задачи в карточке: кружок-отметка, название, ответственный и срок справа.
 * Просроченная — красным, выполненная — зачёркнута. Используется и на экране встречи.
 */
@Composable
internal fun TaskItem(
    task: Task,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
) {
    val c = ProtokolTheme.colors
    val today = LocalDate.now()
    val overdue = !task.isDone && task.dueDate?.isBefore(today) == true
    // Отметка «выполнено» не исчезает мгновенно: текст плавно сереет и зачёркивается.
    val textColor by animateColorAsState(if (task.isDone) c.textSubtle else c.ink, tween(250), label = "taskText")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { if (onEdit != null) onEdit() else onCheckedChange(!task.isDone) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Кружок — отдельная зона нажатия: отметить выполненной. Тап по тексту — изменить задачу.
        CheckCircle(
            checked = task.isDone,
            overdue = overdue,
            size = 22.dp,
            modifier = Modifier
                .clip(CircleShape)
                .clickable { onCheckedChange(!task.isDone) },
        )
        Column(
            Modifier
                .weight(1f)
                .padding(start = 12.dp, end = 8.dp),
        ) {
            Text(
                task.title,
                style = ProtokolType.body.copy(fontSize = 16.sp),
                color = textColor,
                textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
            )
            if (task.assignee.isNotBlank()) {
                Text(task.assignee, style = ProtokolType.caption.copy(fontSize = 14.sp), color = c.textMuted)
            }
        }
        if (!task.isDone) {
            task.dueDate?.let { due ->
                Text(
                    dueLabel(due, today),
                    style = if (overdue) ProtokolType.bodyStrong else ProtokolType.body,
                    color = if (overdue) c.danger else c.textMuted,
                )
            }
        }
    }
}

/** Срок задачи: «сегодня», «завтра», «вчера» или «2 дек.». */
@Composable
private fun dueLabel(due: LocalDate, today: LocalDate): String = when (due) {
    today -> stringResource(R.string.due_today)
    today.plusDays(1) -> stringResource(R.string.due_tomorrow)
    today.minusDays(1) -> stringResource(R.string.due_yesterday)
    else -> formatShortDate(due)
}
