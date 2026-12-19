package ru.protokol.app.feature.tasks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.ui.asString
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.CheckCircle
import ru.protokol.app.core.designsystem.component.EmptyState
import ru.protokol.app.core.designsystem.component.PCard
import ru.protokol.app.core.designsystem.component.PChip
import ru.protokol.app.core.designsystem.component.RowDivider
import ru.protokol.app.core.designsystem.component.ScreenTitle
import ru.protokol.app.core.designsystem.formatShortDate
import ru.protokol.app.data.fake.FakeData
import ru.protokol.app.domain.model.Task
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TasksScreen(viewModel: TasksViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    TasksContent(
        state = state,
        onFilterChange = viewModel::onFilterChange,
        onTaskCheckedChange = viewModel::onTaskCheckedChange,
        onEditTask = viewModel::onEditTask,
    )
    state.editing?.let { task ->
        TaskEditSheet(task = task, onDismiss = viewModel::onEditDismiss, onSave = viewModel::onEditSave)
    }
    state.error?.let { error ->
        val text = error.asString()
        LaunchedEffect(error) {
            Toast.makeText(context, text, Toast.LENGTH_LONG).show()
            viewModel.onErrorShown()
        }
    }
}

/** Экран «Задачи» (макет 14): фильтры и задачи, сгруппированные по встречам. */
@Composable
private fun TasksContent(
    state: TasksUiState,
    onFilterChange: (TasksFilter) -> Unit,
    onTaskCheckedChange: (String, Boolean) -> Unit,
    onEditTask: (Task) -> Unit = {},
) {
    val c = ProtokolTheme.colors
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        // Снизу место под плавающее меню.
        contentPadding = PaddingValues(
            start = Dimens.ScreenPadding,
            end = Dimens.ScreenPadding,
            top = 20.dp,
            bottom = Dimens.TabBarClearance,
        ),
    ) {
        item(key = "header") {
            ScreenTitle(stringResource(R.string.tasks_title)) {
                if (state.activeCount > 0) {
                    Text(
                        pluralStringResource(R.plurals.tasks_active_count, state.activeCount, state.activeCount),
                        style = ProtokolType.body,
                        color = c.textMuted,
                    )
                }
            }
        }
        item(key = "filters") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 16.dp),
            ) {
                TasksFilter.entries.forEach { filter ->
                    PChip(
                        text = stringResource(filter.labelRes),
                        selected = state.filter == filter,
                        onClick = { onFilterChange(filter) },
                    )
                }
            }
        }

        if (!state.isLoading && state.isEmpty) {
            item(key = "empty") {
                EmptyState(
                    icon = Icons.Outlined.TaskAlt,
                    title = stringResource(emptyTextRes(state)),
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
        }

        state.groups.forEachIndexed { index, group ->
            item(key = "group_${group.meetingId}") {
                Column(Modifier.padding(top = if (index == 0) 24.dp else 28.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 10.dp),
                    ) {
                        Text(
                            group.meetingTitle,
                            style = ProtokolType.subheading,
                            color = c.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        group.meetingStartedAt?.let {
                            Text(
                                meetingDayLabel(it),
                                style = ProtokolType.caption.copy(fontSize = 14.sp),
                                color = c.textMuted,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                    PCard(contentPadding = PaddingValues(0.dp), modifier = Modifier.animateContentSize()) {
                        group.tasks.forEachIndexed { i, task ->
                            key(task.id) {
                                // Отмеченная задача сначала видна зачёркнутой, потом сворачивается и исчезает.
                                AnimatedVisibility(
                                    visible = task.id !in state.hidingIds,
                                    exit = shrinkVertically(tween(300)) + fadeOut(tween(250)),
                                ) {
                                    Column {
                                        if (i > 0) RowDivider()
                                        TaskItem(
                                            task = task,
                                            onCheckedChange = { onTaskCheckedChange(task.id, it) },
                                            onEdit = { onEditTask(task) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun emptyTextRes(state: TasksUiState): Int = when (state.filter) {
    TasksFilter.ACTIVE -> R.string.tasks_empty_active
    TasksFilter.MINE -> if (state.hasUserName) R.string.tasks_empty_mine else R.string.tasks_empty_mine_no_name
    TasksFilter.DONE -> R.string.tasks_empty_done
}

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

private val RuLocale: Locale = Locale.forLanguageTag("ru")
private val DayFormatter = DateTimeFormatter.ofPattern("EE, d MMM", RuLocale)

/** «Сегодня», «Вчера» или «Вт, 24 нояб.» */
@Composable
private fun meetingDayLabel(startedAt: LocalDateTime): String {
    val date = startedAt.toLocalDate()
    val today = LocalDate.now()
    return when (date) {
        today -> stringResource(R.string.day_today)
        today.minusDays(1) -> stringResource(R.string.day_yesterday)
        else -> date.format(DayFormatter).replaceFirstChar { it.titlecase(RuLocale) }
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

@Preview(showBackground = true, backgroundColor = 0xFFF3F7FC, heightDp = 800)
@Composable
private fun TasksPreview() {
    ProtokolTheme {
        val tasks = FakeData.tasks()
        TasksContent(
            state = TasksUiState(
                groups = tasks.groupBy { it.meetingId }.map { (id, items) ->
                    TaskGroup(id, items.first().meetingTitle, LocalDateTime.now(), items)
                },
                activeCount = tasks.count { !it.isDone },
                isLoading = false,
            ),
            onFilterChange = {}, onTaskCheckedChange = { _, _ -> },
        )
    }
}
