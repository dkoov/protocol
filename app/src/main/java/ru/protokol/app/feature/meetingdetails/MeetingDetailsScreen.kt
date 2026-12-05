package ru.protokol.app.feature.meetingdetails

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.component.PrimaryButton
import ru.protokol.app.core.designsystem.component.ProtokolCard
import ru.protokol.app.core.designsystem.component.StatusChip
import ru.protokol.app.core.designsystem.component.TaskRow
import ru.protokol.app.core.designsystem.formatDuration
import ru.protokol.app.core.designsystem.formatMeetingDate
import ru.protokol.app.core.designsystem.formatTimecode
import ru.protokol.app.core.designsystem.speakerColor
import ru.protokol.app.data.fake.FakeData
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.MeetingStatus
import ru.protokol.app.domain.model.Speaker
import ru.protokol.app.domain.model.Task

@Composable
fun MeetingDetailsScreen(
    onBack: () -> Unit,
    viewModel: MeetingDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val headers = ShareHeaders(
        summary = stringResource(R.string.share_summary_header),
        decisions = stringResource(R.string.share_decisions_header),
        tasks = stringResource(R.string.share_tasks_header),
        chooser = stringResource(R.string.share_chooser_title),
    )
    MeetingDetailsContent(
        state = state,
        onBack = onBack,
        onTabSelect = viewModel::onTabSelect,
        onSpeakerClick = viewModel::onSpeakerClick,
        onTaskCheckedChange = viewModel::onTaskCheckedChange,
        onShare = { state.meeting?.let { shareProtocol(context, it, state.tasks, headers) } },
    )

    state.renamingSpeaker?.let { speaker ->
        RenameSpeakerDialog(
            speaker = speaker,
            onDismiss = viewModel::onRenameDismiss,
            onConfirm = viewModel::onRenameConfirm,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MeetingDetailsContent(
    state: MeetingDetailsUiState,
    onBack: () -> Unit,
    onTabSelect: (MeetingTab) -> Unit,
    onSpeakerClick: (Speaker) -> Unit,
    onTaskCheckedChange: (String, Boolean) -> Unit,
    onShare: () -> Unit,
) {
    val meeting = state.meeting
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        meeting?.title.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (meeting != null) {
                        Text(
                            "${formatMeetingDate(meeting.startedAt)} · ${formatDuration(meeting.durationSec)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ProtokolTheme.colors.textSecondary,
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )

        if (meeting == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (state.isLoading) CircularProgressIndicator()
            }
            return@Column
        }

        PrimaryTabRow(
            selectedTabIndex = state.selectedTab.ordinal,
            containerColor = MaterialTheme.colorScheme.background,
            divider = { HorizontalDivider(color = ProtokolTheme.colors.line) },
        ) {
            MeetingTab.entries.forEach { tab ->
                Tab(
                    selected = state.selectedTab == tab,
                    onClick = { onTabSelect(tab) },
                    text = { Text(stringResource(tab.labelRes), style = MaterialTheme.typography.labelLarge) },
                    unselectedContentColor = ProtokolTheme.colors.textSecondary,
                )
            }
        }

        Box(Modifier.weight(1f)) {
            when {
                meeting.status != MeetingStatus.READY -> NotReady(meeting.status)
                state.selectedTab == MeetingTab.SUMMARY -> SummaryTab(meeting, state.tasks, onTaskCheckedChange, onShare)
                state.selectedTab == MeetingTab.TRANSCRIPT -> TranscriptTab(meeting, state.speakersById, onSpeakerClick)
                else -> TasksTab(state.tasks, onTaskCheckedChange)
            }
        }
    }
}

@Composable
private fun NotReady(status: MeetingStatus) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(Dimens.ScreenPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        StatusChip(status)
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.meeting_not_ready),
            style = MaterialTheme.typography.bodyMedium,
            color = ProtokolTheme.colors.textSecondary,
        )
    }
}

@Composable
private fun SummaryTab(
    meeting: Meeting,
    tasks: List<Task>,
    onTaskCheckedChange: (String, Boolean) -> Unit,
    onShare: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(Dimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.ItemSpacing),
        ) {
            item {
                ProtokolCard {
                    Text(stringResource(R.string.section_summary), style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    Text(meeting.summary?.overview.orEmpty(), style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(12.dp))
                    SpeakersRow(meeting.speakers)
                }
            }
            item {
                ProtokolCard {
                    Text(stringResource(R.string.section_decisions), style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    meeting.summary?.decisions.orEmpty().forEach { decision ->
                        Row(Modifier.padding(vertical = 4.dp)) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ProtokolTheme.colors.success,
                                modifier = Modifier
                                    .size(16.dp)
                                    .padding(top = 2.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(decision, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
            if (tasks.isNotEmpty()) {
                item {
                    ProtokolCard {
                        Text(stringResource(R.string.section_tasks), style = MaterialTheme.typography.titleSmall)
                        tasks.forEach { task ->
                            TaskRow(task, onCheckedChange = { onTaskCheckedChange(task.id, it) }, showMeeting = false)
                        }
                    }
                }
            }
        }
        // Кнопка внизу экрана
        Box(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .navigationBarsPadding()
                .padding(horizontal = Dimens.ScreenPadding, vertical = 12.dp),
        ) {
            PrimaryButton(
                text = stringResource(R.string.action_share_protocol),
                onClick = onShare,
                icon = Icons.Rounded.Share,
            )
        }
    }
}

@Composable
private fun SpeakersRow(speakers: List<Speaker>) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        speakers.forEach { speaker ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(8.dp)
                        .background(speakerColor(speaker.colorIndex), CircleShape),
                )
                Spacer(Modifier.width(5.dp))
                Text(speaker.name, style = MaterialTheme.typography.bodySmall, color = ProtokolTheme.colors.textSecondary)
            }
        }
    }
}

@Composable
private fun TranscriptTab(
    meeting: Meeting,
    speakers: Map<String, Speaker>,
    onSpeakerClick: (Speaker) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Dimens.ScreenPadding,
            end = Dimens.ScreenPadding,
            top = 12.dp,
            bottom = 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(meeting.segments, key = { it.id }) { segment ->
            val speaker = speakers[segment.speakerId]
            val color = speakerColor(speaker?.colorIndex ?: 0)
            Row {
                Box(
                    Modifier
                        .padding(top = 3.dp)
                        .size(width = 3.dp, height = 36.dp)
                        .background(color, MaterialTheme.shapes.extraSmall),
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            speaker?.name ?: segment.speakerId,
                            style = MaterialTheme.typography.titleSmall,
                            color = color,
                            modifier = Modifier.clickable(enabled = speaker != null) { speaker?.let(onSpeakerClick) },
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            formatTimecode(segment.startMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = ProtokolTheme.colors.textSecondary,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(segment.text, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun TasksTab(tasks: List<Task>, onTaskCheckedChange: (String, Boolean) -> Unit) {
    if (tasks.isEmpty()) {
        Text(
            stringResource(R.string.meeting_no_tasks),
            style = MaterialTheme.typography.bodyMedium,
            color = ProtokolTheme.colors.textSecondary,
            modifier = Modifier.padding(Dimens.ScreenPadding),
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding - 12.dp, vertical = 8.dp),
    ) {
        items(tasks, key = { it.id }) { task ->
            TaskRow(task, onCheckedChange = { onTaskCheckedChange(task.id, it) }, showMeeting = false)
        }
    }
}

@Composable
private fun RenameSpeakerDialog(
    speaker: Speaker,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by rememberSaveable(speaker.id) { mutableStateOf(speaker.name) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rename_speaker_title), style = MaterialTheme.typography.titleMedium) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.rename_speaker_hint)) },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

private data class ShareHeaders(val summary: String, val decisions: String, val tasks: String, val chooser: String)

/** Отправка протокола текстом через системный шаринг. TODO: PDF/DOCX-экспорт с сервера. */
private fun shareProtocol(context: Context, meeting: Meeting, tasks: List<Task>, headers: ShareHeaders) {
    val text = buildString {
        appendLine(meeting.title)
        appendLine()
        meeting.summary?.let { summary ->
            appendLine(headers.summary)
            appendLine(summary.overview)
            appendLine()
            appendLine(headers.decisions)
            summary.decisions.forEach { appendLine("• $it") }
        }
        if (tasks.isNotEmpty()) {
            appendLine()
            appendLine(headers.tasks)
            tasks.forEach { appendLine("• ${it.title} — ${it.assignee}") }
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, meeting.title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, headers.chooser))
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun MeetingDetailsPreview() {
    ProtokolTheme {
        val meeting = FakeData.meetings().first()
        MeetingDetailsContent(
            state = MeetingDetailsUiState(
                meeting = meeting,
                tasks = FakeData.tasks().filter { it.meetingId == meeting.id },
                isLoading = false,
            ),
            onBack = {}, onTabSelect = {}, onSpeakerClick = {}, onTaskCheckedChange = { _, _ -> }, onShare = {},
        )
    }
}
