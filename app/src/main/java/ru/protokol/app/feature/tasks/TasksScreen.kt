package ru.protokol.app.feature.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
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
    TasksContent(
        state = state,
        onFilterChange = viewModel::onFilterChange,
        onTaskCheckedChange = viewModel::onTaskCheckedChange,
    )
}

@Composable
private fun TasksContent(
    state: TasksUiState,
    onFilterChange: (TasksFilter) -> Unit,
    onTaskCheckedChange: (String, Boolean) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.tasks_title),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f),
                )
                if (state.activeCount > 0) {
                    Text(
                        pluralStringResource(R.plurals.tasks_active_count, state.activeCount, state.activeCount),
                        style = MaterialTheme.typography.labelLarge,
                        color = ProtokolTheme.colors.textSecondary,
                    )
                }
            }
        }
        item(key = "filters") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TasksFilter.entries.forEach { filter ->
                    FilterPill(
                        text = stringResource(filter.labelRes),
                        selected = state.filter == filter,
                        onClick = { onFilterChange(filter) },
                    )
                }
            }
        }

        if (!state.isLoading && state.isEmpty) {
            item(key = "empty") {
                Text(
                    stringResource(emptyTextRes(state)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ProtokolTheme.colors.textSecondary,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }

        state.groups.forEach { group ->
            item(key = "group_${group.meetingId}") {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                    ) {
                        Text(
                            group.meetingTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        group.meetingStartedAt?.let {
                            Text(
                                meetingDayLabel(it),
                                style = MaterialTheme.typography.bodyMedium,
                                color = ProtokolTheme.colors.textSecondary,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, ProtokolTheme.colors.line),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    ) {
                        group.tasks.forEachIndexed { index, task ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = ProtokolTheme.colors.line,
                                    modifier = Modifier.padding(start = 56.dp, end = 16.dp),
                                )
                            }
                            TaskItem(task = task, onCheckedChange = { onTaskCheckedChange(task.id, it) })
                        }
                    }
                }
            }
        }
        item(key = "bottom") { Spacer(Modifier.height(80.dp)) }
    }
}

private fun emptyTextRes(state: TasksUiState): Int = when (state.filter) {
    TasksFilter.ACTIVE -> R.string.tasks_empty_active
    TasksFilter.MINE -> if (state.hasUserName) R.string.tasks_empty_mine else R.string.tasks_empty_mine_no_name
    TasksFilter.DONE -> R.string.tasks_empty_done
}

@Composable
private fun FilterPill(text: String, selected: Boolean, onClick: () -> Unit) {
    val container = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surface
    val content = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .background(container, CircleShape)
            .border(1.dp, if (selected) Color.Transparent else ProtokolTheme.colors.line, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = content)
    }
}

/** Строка задачи: кружок-отметка, название, ответственный и срок справа. Просроченная — красным. */
@Composable
private fun TaskItem(task: Task, onCheckedChange: (Boolean) -> Unit) {
    val today = LocalDate.now()
    val overdue = !task.isDone && task.dueDate?.isBefore(today) == true
    val danger = MaterialTheme.colorScheme.error
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!task.isDone) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CheckCircle(checked = task.isDone, overdue = overdue)
        Column(
            Modifier
                .weight(1f)
                .padding(start = 16.dp, end = 8.dp),
        ) {
            Text(
                task.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = if (task.isDone) ProtokolTheme.colors.textSecondary else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
            )
            if (task.assignee.isNotBlank()) {
                Text(
                    task.assignee,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ProtokolTheme.colors.textSecondary,
                )
            }
        }
        task.dueDate?.let { due ->
            Text(
                dueLabel(due, today),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (overdue) danger else ProtokolTheme.colors.textSecondary,
            )
        }
    }
}

@Composable
private fun CheckCircle(checked: Boolean, overdue: Boolean) {
    val ink = MaterialTheme.colorScheme.onSurface
    val borderColor = when {
        checked -> ink
        overdue -> MaterialTheme.colorScheme.error
        else -> ProtokolTheme.colors.textSecondary.copy(alpha = 0.6f)
    }
    Box(
        modifier = Modifier
            .size(26.dp)
            .background(if (checked) ink else Color.Transparent, CircleShape)
            .border(1.8.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.surface, modifier = Modifier.size(16.dp))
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

@Preview(showBackground = true)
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
