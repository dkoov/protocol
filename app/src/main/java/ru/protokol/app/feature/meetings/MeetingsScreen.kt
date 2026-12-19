package ru.protokol.app.feature.meetings

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.Radius
import ru.protokol.app.core.designsystem.component.EmptyState
import ru.protokol.app.core.designsystem.component.MeetingRow
import ru.protokol.app.core.designsystem.component.PChip
import ru.protokol.app.core.designsystem.component.ScreenTitle
import ru.protokol.app.core.designsystem.component.SectionLabel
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

/** Экран «Встречи» (макет 07): заголовок, поиск, чипы-фильтры и встречи по датам. */
@Composable
private fun MeetingsContent(
    state: MeetingsUiState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (MeetingsFilter) -> Unit,
    onMeetingClick: (String) -> Unit,
) {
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
        verticalArrangement = Arrangement.spacedBy(Dimens.ItemSpacing),
    ) {
        item(key = "title") {
            ScreenTitle(stringResource(R.string.meetings_title))
        }
        item(key = "search") {
            SearchField(
                query = state.query,
                onQueryChange = onQueryChange,
                placeholder = stringResource(R.string.meetings_search_hint),
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        item(key = "filters") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                MeetingsFilter.entries.forEach { filter ->
                    PChip(
                        text = stringResource(filter.labelRes),
                        selected = state.filter == filter,
                        onClick = { onFilterChange(filter) },
                    )
                }
            }
        }

        if (state.isEmpty) {
            item(key = "empty") {
                val searching = state.query.isNotBlank() || state.filter != MeetingsFilter.ALL
                EmptyState(
                    icon = if (searching) Icons.Outlined.SearchOff else Icons.AutoMirrored.Outlined.EventNote,
                    title = stringResource(if (searching) R.string.meetings_empty else R.string.meetings_empty_none_title),
                    text = stringResource(if (searching) R.string.meetings_empty_found_text else R.string.meetings_empty_none_text),
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
        }

        state.groups.forEach { group ->
            item(key = "header_${group.group}") {
                SectionLabel(
                    stringResource(group.group.labelRes),
                    modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                )
            }
            items(group.meetings, key = { it.id }) { meeting ->
                MeetingRow(meeting = meeting, onClick = { onMeetingClick(meeting.id) })
            }
        }
    }
}

/**
 * Поле поиска из макета: подложка field, скругление 14, лупа слева, крестик «очистить» справа.
 * Используется и на экране встречи (поиск по расшифровке).
 */
@Composable
internal fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val c = ProtokolTheme.colors
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = ProtokolType.body.copy(color = c.ink),
        cursorBrush = SolidColor(c.ink),
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(c.field, RoundedCornerShape(Radius.md))
                    .padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(placeholder, style = ProtokolType.body, color = c.textSubtle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    inner()
                }
                if (query.isNotEmpty()) {
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { onQueryChange("") },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.meetings_cd_clear_search),
                            tint = c.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        },
    )
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F7FC, heightDp = 800)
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

@Preview(showBackground = true, backgroundColor = 0xFFF3F7FC)
@Composable
private fun MeetingsEmptyPreview() {
    ProtokolTheme {
        Column {
            MeetingsContent(
                state = MeetingsUiState(isLoading = false),
                onQueryChange = {}, onFilterChange = {}, onMeetingClick = {},
            )
        }
    }
}
