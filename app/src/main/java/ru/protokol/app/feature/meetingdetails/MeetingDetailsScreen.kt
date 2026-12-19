package ru.protokol.app.feature.meetingdetails

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.component.PSegmented
import ru.protokol.app.core.ui.asString
import ru.protokol.app.data.fake.FakeData
import ru.protokol.app.domain.model.MeetingStatus
import ru.protokol.app.domain.model.Speaker
import ru.protokol.app.domain.model.Task
import ru.protokol.app.feature.tasks.TaskEditSheet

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
        topics = stringResource(R.string.section_topics),
    )
    val copiedText = stringResource(R.string.meetings_summary_copied)
    val pickDocument = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        viewModel.onDocumentPicked(uri)
    }
    if (state.isDeleted) {
        LaunchedEffect(Unit) { onBack() }
    }
    state.message?.let { message ->
        val text = message.asString()
        LaunchedEffect(message) {
            Toast.makeText(context, text, Toast.LENGTH_LONG).show()
            viewModel.onMessageShown()
        }
    }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    editingTask?.let { task ->
        TaskEditSheet(
            task = task,
            onDismiss = { editingTask = null },
            onSave = { title, assignee, due ->
                editingTask = null
                viewModel.onEditTask(task.id, title, assignee, due)
            },
        )
    }
    MeetingDetailsContent(
        state = state,
        onBack = onBack,
        onTabSelect = viewModel::onTabSelect,
        onSpeakerClick = viewModel::onSpeakerClick,
        taskActions = TaskActions(viewModel::onTaskCheckedChange) { editingTask = it },
        onShare = viewModel::onShareClick,
        onRenameMeeting = viewModel::onRenameMeetingClick,
        onDelete = viewModel::onDeleteClick,
        onCopySummary = { text -> copyToClipboard(context, text, copiedText) },
        documentActions = DocumentActions(
            onAdd = { pickDocument.launch("*/*") },
            onRemove = viewModel::onDocumentRemove,
            onResummarize = viewModel::onResummarize,
        ),
    )

    if (state.isShareSheetOpen) {
        ShareSheet(
            exporting = state.exportingFormat,
            onDismiss = viewModel::onShareDismiss,
            onShareText = {
                viewModel.onShareDismiss()
                state.meeting?.let { shareProtocol(context, it, state.tasks, headers) }
            },
            onExport = viewModel::onExport,
        )
    }
    state.exportedFile?.let { file ->
        LaunchedEffect(file) {
            shareFile(context, file, headers.chooser)
            viewModel.onExportShared()
        }
    }

    state.renamingSpeaker?.let { speaker ->
        TextInputDialog(
            key = speaker.id,
            title = stringResource(R.string.rename_speaker_title),
            label = stringResource(R.string.rename_speaker_hint),
            initial = if (speaker.isUnnamed) "" else speaker.name,
            onDismiss = viewModel::onRenameDismiss,
            onConfirm = viewModel::onRenameConfirm,
        )
    }
    if (state.isConfirmingDelete) {
        DeleteMeetingDialog(onDismiss = viewModel::onDeleteDismiss, onConfirm = viewModel::onDeleteConfirm)
    }
    if (state.isRenamingMeeting) {
        state.meeting?.let { meeting ->
            TextInputDialog(
                key = meeting.id,
                title = stringResource(R.string.rename_meeting_title),
                label = stringResource(R.string.rename_meeting_hint),
                initial = meeting.title,
                onDismiss = viewModel::onRenameMeetingDismiss,
                onConfirm = viewModel::onRenameMeetingConfirm,
            )
        }
    }
}

/** Действия с документами встречи. */
internal data class DocumentActions(
    val onAdd: () -> Unit = {},
    val onRemove: (String) -> Unit = {},
    val onResummarize: () -> Unit = {},
)

/** Экран встречи (макеты 11 и 13): шапка, название, сегменты «Итоги · Текст · Задачи» и содержимое вкладки. */
@Composable
private fun MeetingDetailsContent(
    state: MeetingDetailsUiState,
    onBack: () -> Unit,
    onTabSelect: (MeetingTab) -> Unit,
    onSpeakerClick: (Speaker) -> Unit,
    taskActions: TaskActions,
    onShare: () -> Unit,
    onRenameMeeting: () -> Unit = {},
    onDelete: () -> Unit = {},
    onCopySummary: (String) -> Unit = {},
    documentActions: DocumentActions = DocumentActions(),
) {
    val c = ProtokolTheme.colors
    val meeting = state.meeting
    val notReady = meeting != null && meeting.status != MeetingStatus.READY && !state.isResummarizing
    val tab = state.selectedTab
    // Поиск по расшифровке — простой фильтр реплик на вкладке «Текст».
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val canSearch = meeting != null && !notReady && tab == MeetingTab.TRANSCRIPT && meeting.segments.isNotEmpty()
    val showShare = meeting != null && !notReady && tab == MeetingTab.SUMMARY

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        DetailsHeader(
            hasMeeting = meeting != null,
            canSearch = canSearch,
            isDeleting = state.isDeleting,
            onBack = onBack,
            onSearch = {
                searchOpen = !searchOpen
                if (!searchOpen) query = ""
            },
            onRename = onRenameMeeting,
            onDelete = onDelete,
        )

        if (meeting == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (state.isLoading) CircularProgressIndicator(color = c.accent)
            }
            return@Column
        }

        val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = Dimens.ScreenPadding,
                end = Dimens.ScreenPadding,
                bottom = if (showShare) 16.dp else 24.dp + bottomInset,
            ),
        ) {
            item(key = "title") { TitleBlock(meeting) }
            item(key = "tabs") {
                PSegmented(
                    items = MeetingTab.entries.map { stringResource(it.labelRes) },
                    selectedIndex = tab.ordinal,
                    onSelect = { onTabSelect(MeetingTab.entries[it]) },
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
            when {
                notReady -> item(key = "not_ready") { NotReady(meeting) }
                tab == MeetingTab.SUMMARY -> summaryItems(
                    meeting = meeting,
                    state = state,
                    onSpeakerClick = onSpeakerClick,
                    taskActions = taskActions,
                    onAllTasks = { onTabSelect(MeetingTab.TASKS) },
                    onCopySummary = onCopySummary,
                    documentActions = documentActions,
                )
                tab == MeetingTab.TRANSCRIPT -> transcriptItems(
                    meeting = meeting,
                    speakers = state.speakersById,
                    searchOpen = searchOpen && canSearch,
                    query = query,
                    onQueryChange = { query = it },
                    onSpeakerClick = onSpeakerClick,
                )
                else -> tasksItems(state.tasks, taskActions)
            }
        }

        if (showShare) {
            // Закреплённая кнопка внизу (на этом экране нижнего меню нет).
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(c.surface)
                    .navigationBarsPadding()
                    .padding(start = Dimens.ScreenPadding, end = Dimens.ScreenPadding, top = 12.dp, bottom = 16.dp),
            ) {
                PButton(
                    text = stringResource(R.string.action_share_protocol),
                    onClick = onShare,
                    icon = Icons.Outlined.Share,
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F7FC, heightDp = 1400)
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
            onBack = {}, onTabSelect = {}, onSpeakerClick = {}, taskActions = TaskActions({ _, _ -> }, {}), onShare = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F7FC, heightDp = 800)
@Composable
private fun MeetingTranscriptPreview() {
    ProtokolTheme {
        val meeting = FakeData.meetings()[1]
        MeetingDetailsContent(
            state = MeetingDetailsUiState(meeting = meeting, selectedTab = MeetingTab.TRANSCRIPT, isLoading = false),
            onBack = {}, onTabSelect = {}, onSpeakerClick = {}, taskActions = TaskActions({ _, _ -> }, {}), onShare = {},
        )
    }
}
