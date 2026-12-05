package ru.protokol.app.feature.meetings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import ru.protokol.app.core.designsystem.component.MeetingRow
import ru.protokol.app.core.designsystem.component.SectionHeader
import ru.protokol.app.data.fake.FakeData

@Composable
fun MeetingsScreen(
    onMeetingClick: (String) -> Unit,
    viewModel: MeetingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    MeetingsContent(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onFilterChange = viewModel::onFilterChange,
        onMeetingClick = onMeetingClick,
    )
}

@Composable
private fun MeetingsContent(
    state: MeetingsUiState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (MeetingsFilter) -> Unit,
    onMeetingClick: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Column(Modifier.padding(horizontal = Dimens.ScreenPadding)) {
            Text(
                stringResource(R.string.meetings_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(top = 16.dp, bottom = 12.dp),
            )
            SearchField(query = state.query, onQueryChange = onQueryChange)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 10.dp),
            ) {
                MeetingsFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = state.filter == filter,
                        onClick = { onFilterChange(filter) },
                        label = { Text(stringResource(filter.labelRes), style = MaterialTheme.typography.labelMedium) },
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

        if (state.isEmpty) {
            Text(
                stringResource(R.string.meetings_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = ProtokolTheme.colors.textSecondary,
                modifier = Modifier.padding(Dimens.ScreenPadding),
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding, vertical = 8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            state.groups.forEach { group ->
                item(key = "header_${group.group}") {
                    SectionHeader(
                        title = stringResource(group.group.labelRes),
                        uppercase = true,
                        modifier = Modifier.padding(top = 14.dp, bottom = 2.dp),
                    )
                }
                items(group.meetings, key = { it.id }) { meeting ->
                    MeetingRow(meeting = meeting, onClick = { onMeetingClick(meeting.id) })
                    HorizontalDivider(color = ProtokolTheme.colors.line)
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.meetings_search_hint), style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                }
            }
        } else {
            null
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = ProtokolTheme.colors.surfaceSoft,
            unfocusedContainerColor = ProtokolTheme.colors.surfaceSoft,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            unfocusedLeadingIconColor = ProtokolTheme.colors.textSecondary,
            focusedLeadingIconColor = ProtokolTheme.colors.textSecondary,
        ),
    )
}

@Preview(showBackground = true)
@Composable
private fun MeetingsPreview() {
    ProtokolTheme {
        MeetingsContent(
            state = MeetingsUiState(
                groups = listOf(MeetingGroup(DateGroup.TODAY, FakeData.meetings().take(2))),
                isLoading = false,
            ),
            onQueryChange = {}, onFilterChange = {}, onMeetingClick = {},
        )
    }
}
