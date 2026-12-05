package ru.protokol.app.feature.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.component.TaskRow
import ru.protokol.app.data.fake.FakeData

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
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Column(Modifier.padding(horizontal = Dimens.ScreenPadding)) {
            Text(
                stringResource(R.string.tasks_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(top = 16.dp, bottom = 12.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TasksFilter.entries.forEach { filter ->
                    val count = if (filter == TasksFilter.ACTIVE) state.activeCount else state.doneCount
                    FilterChip(
                        selected = state.filter == filter,
                        onClick = { onFilterChange(filter) },
                        label = {
                            Text("${stringResource(filter.labelRes)} · $count", style = MaterialTheme.typography.labelMedium)
                        },
                        shape = MaterialTheme.shapes.small,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.filter == filter,
                            borderColor = ProtokolTheme.colors.line,
                            selectedBorderColor = Color.Transparent,
                        ),
                    )
                }
            }
        }

        if (!state.isLoading && state.tasks.isEmpty()) {
            Text(
                stringResource(if (state.filter == TasksFilter.ACTIVE) R.string.tasks_empty_active else R.string.tasks_empty_done),
                style = MaterialTheme.typography.bodyMedium,
                color = ProtokolTheme.colors.textSecondary,
                modifier = Modifier.padding(Dimens.ScreenPadding),
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = Dimens.ScreenPadding - 12.dp, end = Dimens.ScreenPadding, top = 8.dp, bottom = 16.dp),
        ) {
            items(state.tasks, key = { it.id }) { task ->
                TaskRow(task = task, onCheckedChange = { onTaskCheckedChange(task.id, it) })
                HorizontalDivider(color = ProtokolTheme.colors.line, modifier = Modifier.padding(start = 48.dp))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TasksPreview() {
    ProtokolTheme {
        val tasks = FakeData.tasks()
        TasksContent(
            state = TasksUiState(tasks = tasks.filterNot { it.isDone }, activeCount = 5, doneCount = 2, isLoading = false),
            onFilterChange = {}, onTaskCheckedChange = { _, _ -> },
        )
    }
}
