package ru.protokol.app.feature.meetingdetails

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.core.content.FileProvider
import ru.protokol.app.domain.model.ExportFormat
import ru.protokol.app.domain.model.LocalFile
import java.io.File
import ru.protokol.app.core.ui.asString
import ru.protokol.app.domain.model.MeetingDocument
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
        topics = stringResource(R.string.section_topics),
    )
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
    MeetingDetailsContent(
        state = state,
        onBack = onBack,
        onTabSelect = viewModel::onTabSelect,
        onSpeakerClick = viewModel::onSpeakerClick,
        onTaskCheckedChange = viewModel::onTaskCheckedChange,
        onShare = viewModel::onShareClick,
        onRenameMeeting = viewModel::onRenameMeetingClick,
        onDelete = viewModel::onDeleteClick,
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
        RenameSpeakerDialog(
            speaker = speaker,
            onDismiss = viewModel::onRenameDismiss,
            onConfirm = viewModel::onRenameConfirm,
        )
    }
    if (state.isConfirmingDelete) {
        AlertDialog(
            onDismissRequest = viewModel::onDeleteDismiss,
            title = { Text(stringResource(R.string.delete_meeting_title), style = MaterialTheme.typography.titleMedium) },
            text = { Text(stringResource(R.string.delete_meeting_text)) },
            confirmButton = {
                TextButton(onClick = viewModel::onDeleteConfirm) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onDeleteDismiss) { Text(stringResource(R.string.action_cancel)) }
            },
        )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MeetingDetailsContent(
    state: MeetingDetailsUiState,
    onBack: () -> Unit,
    onTabSelect: (MeetingTab) -> Unit,
    onSpeakerClick: (Speaker) -> Unit,
    onTaskCheckedChange: (String, Boolean) -> Unit,
    onShare: () -> Unit,
    onRenameMeeting: () -> Unit = {},
    onDelete: () -> Unit = {},
    documentActions: DocumentActions = DocumentActions(),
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
            actions = {
                if (meeting != null) {
                    IconButton(onClick = onRenameMeeting) {
                        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.rename_meeting_title))
                    }
                    IconButton(onClick = onDelete, enabled = !state.isDeleting) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.delete_meeting_title))
                    }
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
                meeting.status != MeetingStatus.READY && !state.isResummarizing -> NotReady(meeting.status)
                state.selectedTab == MeetingTab.SUMMARY ->
                    SummaryTab(meeting, state, onTaskCheckedChange, onShare, documentActions)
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

/** Действия с документами встречи. */
private data class DocumentActions(
    val onAdd: () -> Unit = {},
    val onRemove: (String) -> Unit = {},
    val onResummarize: () -> Unit = {},
)

@Composable
private fun SummaryTab(
    meeting: Meeting,
    state: MeetingDetailsUiState,
    onTaskCheckedChange: (String, Boolean) -> Unit,
    onShare: () -> Unit,
    documentActions: DocumentActions,
) {
    val tasks = state.tasks
    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(Dimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.ItemSpacing),
        ) {
            if (state.isResummarizing) {
                item {
                    ProtokolCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(stringResource(R.string.resummarizing), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else if (meeting.error != null) {
                item {
                    Text(
                        meeting.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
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
            val topics = meeting.summary?.topics.orEmpty()
            if (topics.isNotEmpty()) {
                item {
                    ProtokolCard {
                        Text(stringResource(R.string.section_topics), style = MaterialTheme.typography.titleSmall)
                        topics.forEachIndexed { index, topic ->
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "${index + 1}. ${topic.title}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(topic.summary, style = MaterialTheme.typography.bodyMedium)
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
            item {
                DocumentsCard(
                    documents = state.documents,
                    isAdding = state.isAddingDocument,
                    canResummarize = !state.isResummarizing && meeting.status == MeetingStatus.READY,
                    actions = documentActions,
                )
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
private fun DocumentsCard(
    documents: List<MeetingDocument>,
    isAdding: Boolean,
    canResummarize: Boolean,
    actions: DocumentActions,
) {
    ProtokolCard {
        Text(stringResource(R.string.section_documents), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.documents_hint),
            style = MaterialTheme.typography.bodySmall,
            color = ProtokolTheme.colors.textSecondary,
        )
        documents.forEach { doc ->
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(doc.filename, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (doc.charCount < 1000) {
                            stringResource(R.string.document_chars_small, doc.charCount)
                        } else {
                            stringResource(R.string.document_chars, doc.charCount / 1000)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ProtokolTheme.colors.textSecondary,
                    )
                }
                IconButton(onClick = { actions.onRemove(doc.id) }) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_remove_document))
                }
            }
        }
        TextButton(onClick = actions.onAdd, enabled = !isAdding) {
            if (isAdding) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.action_add_document), style = MaterialTheme.typography.labelLarge)
        }
        if (documents.isNotEmpty() && canResummarize) {
            OutlinedButton(onClick = actions.onResummarize, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_resummarize))
            }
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
    TextInputDialog(
        key = speaker.id,
        title = stringResource(R.string.rename_speaker_title),
        label = stringResource(R.string.rename_speaker_hint),
        initial = speaker.name,
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}

/** Диалог с одним полем ввода: переименование спикера или встречи. */
@Composable
private fun TextInputDialog(
    key: String,
    title: String,
    label: String,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by rememberSaveable(key) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value) }, enabled = value.isNotBlank()) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

private data class ShareHeaders(
    val summary: String,
    val decisions: String,
    val tasks: String,
    val chooser: String,
    val topics: String,
)

/** Окно выбора: отправить протокол текстом или файлом Word/PDF. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShareSheet(
    exporting: ExportFormat?,
    onDismiss: () -> Unit,
    onShareText: () -> Unit,
    onExport: (ExportFormat, Boolean) -> Unit,
) {
    var withTranscript by rememberSaveable { mutableStateOf(true) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(horizontal = Dimens.ScreenPadding).padding(bottom = 24.dp)) {
            Text(stringResource(R.string.share_sheet_title), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            ShareOption(Icons.AutoMirrored.Rounded.Notes, stringResource(R.string.share_as_text),
                stringResource(R.string.share_as_text_hint), loading = false, enabled = exporting == null, onClick = onShareText)
            ShareOption(Icons.Rounded.Description, stringResource(R.string.share_as_docx),
                stringResource(R.string.share_as_docx_hint), loading = exporting == ExportFormat.DOCX,
                enabled = exporting == null, onClick = { onExport(ExportFormat.DOCX, withTranscript) })
            ShareOption(Icons.Rounded.PictureAsPdf, stringResource(R.string.share_as_pdf),
                stringResource(R.string.share_as_pdf_hint), loading = exporting == ExportFormat.PDF,
                enabled = exporting == null, onClick = { onExport(ExportFormat.PDF, withTranscript) })
            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = ProtokolTheme.colors.line)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { withTranscript = !withTranscript }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.share_with_transcript), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(R.string.share_with_transcript_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = ProtokolTheme.colors.textSecondary,
                    )
                }
                Switch(checked = withTranscript, onCheckedChange = { withTranscript = it })
            }
        }
    }
}

@Composable
private fun ShareOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    hint: String,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            if (loading) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = ProtokolTheme.colors.textSecondary)
        }
    }
}

/** Отдаёт скачанный файл протокола в системное «Поделиться» (почта, мессенджеры, диск). */
private fun shareFile(context: Context, file: LocalFile, chooserTitle: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", File(file.path))
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = file.mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, file.displayName.substringBeforeLast('.'))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, chooserTitle))
}

/** Отправка протокола текстом через системный шаринг. */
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
            if (summary.topics.isNotEmpty()) {
                appendLine()
                appendLine(headers.topics)
                summary.topics.forEachIndexed { i, topic -> appendLine("${i + 1}. ${topic.title}. ${topic.summary}") }
            }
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
