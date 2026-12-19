package ru.protokol.app.feature.meetingdetails

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.feature.tasks.TaskEditSheet
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.InkPressed
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.Radius
import ru.protokol.app.core.designsystem.component.ButtonKind
import ru.protokol.app.core.designsystem.component.CardTone
import ru.protokol.app.core.designsystem.component.EmptyState
import ru.protokol.app.core.designsystem.component.HeaderIconButton
import ru.protokol.app.core.designsystem.component.IconBadge
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.component.PCard
import ru.protokol.app.core.designsystem.component.PSegmented
import ru.protokol.app.core.designsystem.component.PTextField
import ru.protokol.app.core.designsystem.component.PToggle
import ru.protokol.app.core.designsystem.component.RowDivider
import ru.protokol.app.core.designsystem.component.SectionLabel
import ru.protokol.app.core.designsystem.component.stageRes
import ru.protokol.app.core.designsystem.formatDuration
import ru.protokol.app.core.designsystem.formatMeetingDate
import ru.protokol.app.core.designsystem.formatTimecode
import ru.protokol.app.core.designsystem.speakerColor
import ru.protokol.app.core.ui.asString
import ru.protokol.app.data.fake.FakeData
import ru.protokol.app.domain.model.ExportFormat
import ru.protokol.app.domain.model.LocalFile
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.MeetingDocument
import ru.protokol.app.domain.model.MeetingStatus
import ru.protokol.app.domain.model.Segment
import ru.protokol.app.domain.model.Speaker
import ru.protokol.app.domain.model.Task
import ru.protokol.app.feature.meetings.SearchField
import ru.protokol.app.feature.tasks.TaskItem
import java.io.File

/** Открыть правку задачи — задаётся экраном встречи, чтобы не протягивать колбэк через все вкладки. */
private val LocalTaskEdit = staticCompositionLocalOf<((Task) -> Unit)?> { null }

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
    CompositionLocalProvider(LocalTaskEdit provides { task -> editingTask = task }) {
    MeetingDetailsContent(
        state = state,
        onBack = onBack,
        onTabSelect = viewModel::onTabSelect,
        onSpeakerClick = viewModel::onSpeakerClick,
        onTaskCheckedChange = viewModel::onTaskCheckedChange,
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
    }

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
private data class DocumentActions(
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
    onTaskCheckedChange: (String, Boolean) -> Unit,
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
                    onTaskCheckedChange = onTaskCheckedChange,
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
                else -> tasksItems(state.tasks, onTaskCheckedChange)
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

/** Шапка: «назад» слева; справа поиск (на вкладке «Текст») и «…» с меню «Переименовать / Удалить». */
@Composable
private fun DetailsHeader(
    hasMeeting: Boolean,
    canSearch: Boolean,
    isDeleting: Boolean,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val c = ProtokolTheme.colors
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = Dimens.ScreenPadding, end = Dimens.ScreenPadding, top = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HeaderIconButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.action_back), onBack)
        Spacer(Modifier.weight(1f))
        if (canSearch) {
            HeaderIconButton(Icons.Rounded.Search, stringResource(R.string.meetings_cd_search_transcript), onSearch)
            Spacer(Modifier.width(8.dp))
        }
        if (hasMeeting) {
            Box {
                HeaderIconButton(Icons.Rounded.MoreHoriz, stringResource(R.string.meetings_cd_more), { menuOpen = true })
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    offset = DpOffset(0.dp, 8.dp),
                    shape = RoundedCornerShape(Radius.lg),
                    containerColor = c.surface,
                    border = BorderStroke(1.dp, c.border),
                    shadowElevation = 8.dp,
                ) {
                    MenuItem(Icons.Outlined.Edit, stringResource(R.string.meetings_menu_rename), color = c.ink) {
                        menuOpen = false
                        onRename()
                    }
                    MenuItem(Icons.Outlined.Delete, stringResource(R.string.meetings_menu_delete), color = c.danger, enabled = !isDeleting) {
                        menuOpen = false
                        onDelete()
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuItem(icon: ImageVector, text: String, color: Color, enabled: Boolean = true, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text, style = ProtokolType.bodyStrong, color = color) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp)) },
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 16.dp),
    )
}

/** Название встречи (Playfair) и «Сегодня, 10:00 · 42 мин · 5 участников». */
@Composable
private fun TitleBlock(meeting: Meeting) {
    val c = ProtokolTheme.colors
    val parts = mutableListOf(formatMeetingDate(meeting.startedAt), formatDuration(meeting.durationSec))
    if (meeting.speakers.isNotEmpty()) {
        parts += pluralStringResource(R.plurals.meetings_participants_count, meeting.speakers.size, meeting.speakers.size)
    }
    Column(Modifier.padding(top = 16.dp)) {
        Text(meeting.title, style = ProtokolType.titleS, color = c.ink)
        Spacer(Modifier.height(4.dp))
        Text(parts.joinToString(" · "), style = ProtokolType.caption.copy(fontSize = 14.sp), color = c.textMuted)
    }
}

/** Встреча ещё обрабатывается или обработка не удалась. */
@Composable
private fun NotReady(meeting: Meeting) {
    val failed = meeting.status == MeetingStatus.FAILED
    EmptyState(
        icon = if (failed) Icons.Outlined.ErrorOutline else Icons.Outlined.HourglassTop,
        title = stringResource(meeting.status.stageRes()),
        text = meeting.error?.takeIf { failed } ?: stringResource(R.string.meeting_not_ready),
        error = failed,
        modifier = Modifier.padding(top = 32.dp),
    )
}

// ------------------------------------------------------------------ Итоги

private fun LazyListScope.summaryItems(
    meeting: Meeting,
    state: MeetingDetailsUiState,
    onSpeakerClick: (Speaker) -> Unit,
    onTaskCheckedChange: (String, Boolean) -> Unit,
    onAllTasks: () -> Unit,
    onCopySummary: (String) -> Unit,
    documentActions: DocumentActions,
) {
    val summary = meeting.summary
    if (state.isResummarizing) {
        item(key = "resummarizing") {
            PCard(tone = CardTone.AccentSoft, modifier = Modifier.padding(top = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = ProtokolTheme.colors.accent, strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.resummarizing), style = ProtokolType.bodyStrong, color = ProtokolTheme.colors.accent)
                }
            }
        }
    } else if (meeting.error != null) {
        item(key = "error") {
            Text(
                meeting.error,
                style = ProtokolType.caption,
                color = ProtokolTheme.colors.danger,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
    if (meeting.speakers.isNotEmpty()) {
        item(key = "participants") {
            ParticipantsRow(meeting.speakers, onSpeakerClick, Modifier.padding(top = 18.dp))
        }
    }
    val overview = summary?.overview.orEmpty()
    if (overview.isNotBlank()) {
        item(key = "brief") {
            BriefCard(overview, onCopy = { onCopySummary(overview) }, modifier = Modifier.padding(top = 16.dp))
        }
    }
    val decisions = summary?.decisions.orEmpty()
    if (decisions.isNotEmpty()) {
        item(key = "decisions") { DecisionsCard(decisions, Modifier.padding(top = 12.dp)) }
    }
    if (state.tasks.isNotEmpty()) {
        item(key = "tasks") {
            TasksPreviewCard(state.tasks, onTaskCheckedChange, onAllTasks, Modifier.padding(top = 12.dp))
        }
    }
    val topics = summary?.topics.orEmpty()
    if (topics.isNotEmpty()) {
        item(key = "topics") {
            PCard(modifier = Modifier.padding(top = 12.dp)) {
                SectionLabel(stringResource(R.string.section_topics))
                topics.forEachIndexed { index, topic ->
                    Spacer(Modifier.height(if (index == 0) 10.dp else 14.dp))
                    Text("${index + 1}. ${topic.title}", style = ProtokolType.bodyStrong, color = ProtokolTheme.colors.ink)
                    Spacer(Modifier.height(2.dp))
                    Text(topic.summary, style = ProtokolType.body, color = ProtokolTheme.colors.textMuted)
                }
            }
        }
    }
    item(key = "documents") {
        DocumentsCard(
            documents = state.documents,
            isAdding = state.isAddingDocument,
            canResummarize = !state.isResummarizing && meeting.status == MeetingStatus.READY,
            actions = documentActions,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

/**
 * Участники: перекрывающиеся кружки с инициалами (до трёх и «+N») и «Анна, Игорь и ещё 3».
 * Тап по кружку — переименовать участника; по «+N» или подписи — список всех участников.
 */
@Composable
private fun ParticipantsRow(speakers: List<Speaker>, onSpeakerClick: (Speaker) -> Unit, modifier: Modifier = Modifier) {
    val c = ProtokolTheme.colors
    var listOpen by remember { mutableStateOf(false) }
    val shown = speakers.take(3)
    val rest = speakers.size - shown.size
    val names = speakers.map { it.shortName }
    val label = when (names.size) {
        1 -> names[0]
        2 -> stringResource(R.string.meetings_speakers_two, names[0], names[1])
        else -> stringResource(R.string.meetings_speakers_more, names[0], names[1], names.size - 2)
    }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box {
            shown.forEachIndexed { i, speaker ->
                SpeakerAvatar(
                    speaker = speaker,
                    size = 28.dp,
                    ring = true,
                    onClick = { onSpeakerClick(speaker) },
                    modifier = Modifier.padding(start = 24.dp * i),
                )
            }
            if (rest > 0) {
                Box(
                    Modifier
                        .padding(start = 24.dp * shown.size)
                        .size(28.dp)
                        .border(2.dp, c.background, CircleShape)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(c.field)
                        .clickable { listOpen = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+$rest", style = ProtokolType.tag.copy(fontSize = 11.sp), color = c.textMuted)
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            Text(
                label,
                style = ProtokolType.caption.copy(fontSize = 14.sp),
                color = c.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius.xs))
                    .clickable { listOpen = true }
                    .padding(horizontal = 2.dp, vertical = 4.dp),
            )
            DropdownMenu(
                expanded = listOpen,
                onDismissRequest = { listOpen = false },
                shape = RoundedCornerShape(Radius.lg),
                containerColor = c.surface,
                border = BorderStroke(1.dp, c.border),
                shadowElevation = 8.dp,
            ) {
                speakers.forEach { speaker ->
                    DropdownMenuItem(
                        text = { Text(speaker.name, style = ProtokolType.bodyStrong, color = c.ink) },
                        leadingIcon = { SpeakerAvatar(speaker, size = 28.dp) },
                        trailingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, tint = c.textSubtle, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            listOpen = false
                            onSpeakerClick(speaker)
                        },
                    )
                }
            }
        }
    }
}

/** Тёмная карточка «✦ КРАТКО» с кнопкой копирования резюме. */
@Composable
private fun BriefCard(overview: String, onCopy: () -> Unit, modifier: Modifier = Modifier) {
    val c = ProtokolTheme.colors
    PCard(
        modifier = modifier,
        tone = CardTone.Dark,
        contentPadding = PaddingValues(start = 18.dp, end = 10.dp, top = 10.dp, bottom = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Светло-сиреневая звёздочка — цвет из палитры спикеров.
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = speakerColor(4), modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.meetings_brief).uppercase(), style = ProtokolType.label, color = c.textSubtle, modifier = Modifier.weight(1f))
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(Radius.sm))
                    .background(InkPressed)
                    .clickable(onClick = onCopy),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.ContentCopy,
                    contentDescription = stringResource(R.string.meetings_cd_copy_summary),
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            overview,
            style = ProtokolType.body.copy(fontSize = 16.sp),
            color = Color.White,
            modifier = Modifier.padding(end = 8.dp),
        )
    }
}

/** Карточка «РЕШЕНИЯ»: список с синими галочками в кружках. */
@Composable
private fun DecisionsCard(decisions: List<String>, modifier: Modifier = Modifier) {
    val c = ProtokolTheme.colors
    PCard(modifier = modifier, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 18.dp)) {
        SectionLabel(stringResource(R.string.section_decisions))
        decisions.forEach { decision ->
            Row(Modifier.padding(top = 12.dp)) {
                Box(
                    Modifier
                        .padding(top = 2.dp)
                        .size(18.dp)
                        .background(c.accent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(decision, style = ProtokolType.body.copy(fontSize = 16.sp), color = c.ink)
            }
        }
    }
}

/** Карточка «ЗАДАЧИ · Все N»: первые задачи встречи; «Все» открывает вкладку «Задачи». */
@Composable
private fun TasksPreviewCard(
    tasks: List<Task>,
    onTaskCheckedChange: (String, Boolean) -> Unit,
    onAllTasks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PCard(modifier = modifier, contentPadding = PaddingValues(top = 16.dp, bottom = 2.dp)) {
        SectionLabel(
            stringResource(R.string.section_tasks),
            action = stringResource(R.string.meetings_tasks_all, tasks.size),
            onAction = onAllTasks,
            modifier = Modifier.padding(start = 16.dp, end = 12.dp),
        )
        tasks.take(TASKS_PREVIEW).forEachIndexed { i, task ->
            if (i > 0) RowDivider()
            TaskItem(task = task, onCheckedChange = { onTaskCheckedChange(task.id, it) }, onEdit = LocalTaskEdit.current?.let { edit -> { edit(task) } })
        }
    }
}

private const val TASKS_PREVIEW = 3

@Composable
private fun DocumentsCard(
    documents: List<MeetingDocument>,
    isAdding: Boolean,
    canResummarize: Boolean,
    actions: DocumentActions,
    modifier: Modifier = Modifier,
) {
    val c = ProtokolTheme.colors
    PCard(modifier = modifier) {
        SectionLabel(stringResource(R.string.section_documents))
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.documents_hint), style = ProtokolType.caption, color = c.textMuted)
        documents.forEach { doc ->
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Outlined.Description, size = 36.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(doc.filename, style = ProtokolType.bodyStrong, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (doc.charCount < 1000) {
                            stringResource(R.string.document_chars_small, doc.charCount)
                        } else {
                            stringResource(R.string.document_chars, doc.charCount / 1000)
                        },
                        style = ProtokolType.caption,
                        color = c.textMuted,
                    )
                }
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { actions.onRemove(doc.id) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_remove_document),
                        tint = c.textMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        PButton(
            text = stringResource(R.string.action_add_document),
            onClick = actions.onAdd,
            kind = ButtonKind.Secondary,
            icon = Icons.Outlined.AttachFile,
            loading = isAdding,
            small = true,
        )
        if (documents.isNotEmpty() && canResummarize) {
            Spacer(Modifier.height(10.dp))
            PButton(
                text = stringResource(R.string.action_resummarize),
                onClick = actions.onResummarize,
                kind = ButtonKind.Accent,
                icon = Icons.Rounded.Refresh,
            )
        }
    }
}

// ------------------------------------------------------------------ Текст

private fun LazyListScope.transcriptItems(
    meeting: Meeting,
    speakers: Map<String, Speaker>,
    searchOpen: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onSpeakerClick: (Speaker) -> Unit,
) {
    if (searchOpen) {
        item(key = "search") {
            val focus = remember { FocusRequester() }
            LaunchedEffect(Unit) { focus.requestFocus() }
            SearchField(
                query = query,
                onQueryChange = onQueryChange,
                placeholder = stringResource(R.string.meetings_transcript_search_hint),
                modifier = Modifier
                    .padding(top = 16.dp)
                    .focusRequester(focus),
            )
        }
    }
    val q = query.trim()
    val segments = if (!searchOpen || q.isEmpty()) {
        meeting.segments
    } else {
        meeting.segments.filter { s ->
            s.text.contains(q, ignoreCase = true) || speakers[s.speakerId]?.name?.contains(q, ignoreCase = true) == true
        }
    }
    if (segments.isEmpty()) {
        item(key = "transcript_empty") {
            EmptyState(
                icon = Icons.Outlined.SearchOff,
                title = stringResource(if (meeting.segments.isEmpty()) R.string.meetings_transcript_empty else R.string.meetings_transcript_nothing),
                modifier = Modifier.padding(top = 24.dp),
            )
        }
        return
    }
    items(segments, key = { it.id }) { segment ->
        TranscriptLine(segment, speakers[segment.speakerId], onSpeakerClick, Modifier.padding(top = 20.dp))
    }
}

/** Реплика: аватар 36, имя, время справа и текст. Неназванный спикер — пунктирный «?» и тег «Имя?». */
@Composable
private fun TranscriptLine(segment: Segment, speaker: Speaker?, onSpeakerClick: (Speaker) -> Unit, modifier: Modifier = Modifier) {
    val c = ProtokolTheme.colors
    val rename = speaker?.let { { onSpeakerClick(it) } }
    Row(modifier.fillMaxWidth()) {
        if (speaker != null) {
            SpeakerAvatar(speaker, size = 36.dp, onClick = rename)
        } else {
            UnknownAvatar(36.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    speaker?.name ?: segment.speakerId,
                    style = ProtokolType.bodyStrong.copy(fontSize = 16.sp),
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .then(if (rename != null) Modifier.clickable(onClick = rename) else Modifier),
                )
                if (speaker != null && speaker.isUnnamed) {
                    Spacer(Modifier.width(8.dp))
                    DashedTag(stringResource(R.string.meetings_speaker_name_tag), onClick = { onSpeakerClick(speaker) })
                }
                Spacer(Modifier.weight(1f))
                Text(formatTimecode(segment.startMs), style = ProtokolType.caption, color = c.textSubtle, modifier = Modifier.padding(start = 8.dp))
            }
            Spacer(Modifier.height(2.dp))
            Text(segment.text, style = ProtokolType.body.copy(fontSize = 16.sp), color = c.ink)
        }
    }
}

/** Пунктирный тег «Имя?» — подсказка назвать спикера. */
@Composable
private fun DashedTag(text: String, onClick: () -> Unit) {
    val c = ProtokolTheme.colors
    Box(
        Modifier
            .clip(RoundedCornerShape(Radius.xs))
            .clickable(onClick = onClick)
            .drawBehind {
                drawRoundRect(
                    color = c.textMuted,
                    cornerRadius = CornerRadius(Radius.xs.toPx()),
                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))),
                )
            }
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(text, style = ProtokolType.tag.copy(fontSize = 13.sp), color = c.ink)
    }
}

// ------------------------------------------------------------------ Задачи

private fun LazyListScope.tasksItems(tasks: List<Task>, onTaskCheckedChange: (String, Boolean) -> Unit) {
    if (tasks.isEmpty()) {
        item(key = "tasks_empty") {
            EmptyState(
                icon = Icons.Outlined.TaskAlt,
                title = stringResource(R.string.meeting_no_tasks),
                modifier = Modifier.padding(top = 24.dp),
            )
        }
        return
    }
    item(key = "tasks_card") {
        PCard(modifier = Modifier.padding(top = 20.dp), contentPadding = PaddingValues(0.dp)) {
            tasks.forEachIndexed { i, task ->
                if (i > 0) RowDivider()
                TaskItem(task = task, onCheckedChange = { onTaskCheckedChange(task.id, it) }, onEdit = LocalTaskEdit.current?.let { edit -> { edit(task) } })
            }
        }
    }
}

// ------------------------------------------------------------------ аватары спикеров

/** Спикер без имени: сервер называет его «Спикер 3». */
private val UnnamedSpeaker = Regex("""^Спикер\s*\d+$""")

private val Speaker.isUnnamed: Boolean get() = UnnamedSpeaker.matches(name.trim())

/** Имя для подписи «Анна, Игорь и ещё 3»: первое слово, а у неназванного — «Спикер 3» целиком. */
private val Speaker.shortName: String get() = if (isUnnamed) name.trim() else name.trim().substringBefore(' ')

/**
 * Кружок с инициалами спикера. Цвет — из палитры спикеров: тёмные цвета — заливка с белыми буквами,
 * светлые — мягкая подложка с синими буквами (как «ИК» в макете). ring — белая обводка для перекрытия.
 */
@Composable
private fun SpeakerAvatar(
    speaker: Speaker,
    size: Dp,
    modifier: Modifier = Modifier,
    ring: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    if (speaker.isUnnamed) {
        UnknownAvatar(size, modifier, ring, onClick)
        return
    }
    val c = ProtokolTheme.colors
    val color = speakerColor(speaker.colorIndex)
    val light = color.luminance() > 0.15f
    val bg = if (light) color.copy(alpha = 0.3f).compositeOver(c.surface) else color
    val fg = if (light) c.accent else Color.White
    val initials = speaker.name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
    Box(
        modifier
            .size(size)
            .then(if (ring) Modifier.border(2.dp, c.background, CircleShape).padding(2.dp) else Modifier)
            .clip(CircleShape)
            .background(bg)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(initials, style = ProtokolType.captionStrong.copy(fontSize = (size.value * 0.36f).sp), color = fg, maxLines = 1)
    }
}

/** Неназванный спикер: пунктирный кружок с «?». */
@Composable
private fun UnknownAvatar(size: Dp, modifier: Modifier = Modifier, ring: Boolean = false, onClick: (() -> Unit)? = null) {
    val c = ProtokolTheme.colors
    Box(
        modifier
            .size(size)
            .then(if (ring) Modifier.border(2.dp, c.background, CircleShape).padding(2.dp) else Modifier)
            .clip(CircleShape)
            .background(c.field)
            .drawBehind {
                drawCircle(
                    color = c.textMuted,
                    radius = this.size.minDimension / 2 - 0.5.dp.toPx(),
                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))),
                )
            }
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text("?", style = ProtokolType.captionStrong.copy(fontSize = (size.value * 0.36f).sp), color = c.textMuted)
    }
}

// ------------------------------------------------------------------ диалоги

/** Подтверждение удаления встречи. */
@Composable
private fun DeleteMeetingDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val c = ProtokolTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = RoundedCornerShape(Radius.xxl),
        title = { Text(stringResource(R.string.delete_meeting_title), style = ProtokolType.heading, color = c.ink) },
        text = { Text(stringResource(R.string.delete_meeting_text), style = ProtokolType.body, color = c.textMuted) },
        confirmButton = {
            PButton(stringResource(R.string.action_delete), onClick = onConfirm, kind = ButtonKind.Danger, small = true)
        },
        dismissButton = {
            PButton(stringResource(R.string.action_cancel), onClick = onDismiss, kind = ButtonKind.Text, small = true)
        },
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
    val c = ProtokolTheme.colors
    var value by rememberSaveable(key) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = RoundedCornerShape(Radius.xxl),
        title = { Text(title, style = ProtokolType.heading, color = c.ink) },
        text = { PTextField(value = value, onValueChange = { value = it }, label = label) },
        confirmButton = {
            PButton(stringResource(R.string.action_save), onClick = { onConfirm(value) }, enabled = value.isNotBlank(), small = true)
        },
        dismissButton = {
            PButton(stringResource(R.string.action_cancel), onClick = onDismiss, kind = ButtonKind.Text, small = true)
        },
    )
}

// ------------------------------------------------------------------ «Поделиться»

private data class ShareHeaders(
    val summary: String,
    val decisions: String,
    val tasks: String,
    val chooser: String,
    val topics: String,
)

/** Окно «Поделиться протоколом» (макет 12): текстом, Word или PDF; переключатель «Добавить расшифровку». */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShareSheet(
    exporting: ExportFormat?,
    onDismiss: () -> Unit,
    onShareText: () -> Unit,
    onExport: (ExportFormat, Boolean) -> Unit,
) {
    val c = ProtokolTheme.colors
    var withTranscript by rememberSaveable { mutableStateOf(true) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .background(c.surface2, CircleShape),
            )
        },
    ) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
            Text(
                stringResource(R.string.share_sheet_title),
                style = ProtokolType.titleS,
                color = c.ink,
                modifier = Modifier.padding(top = 18.dp, bottom = 12.dp),
            )
            ShareOption(
                Icons.Rounded.Menu, stringResource(R.string.share_as_text), stringResource(R.string.share_as_text_hint),
                loading = false, enabled = exporting == null, onClick = onShareText,
            )
            ShareOption(
                Icons.Outlined.Description, stringResource(R.string.share_as_docx), stringResource(R.string.share_as_docx_hint),
                loading = exporting == ExportFormat.DOCX, enabled = exporting == null,
                onClick = { onExport(ExportFormat.DOCX, withTranscript) },
            )
            ShareOption(
                Icons.Outlined.PictureAsPdf, stringResource(R.string.share_as_pdf), stringResource(R.string.share_as_pdf_hint),
                loading = exporting == ExportFormat.PDF, enabled = exporting == null,
                onClick = { onExport(ExportFormat.PDF, withTranscript) },
            )
            Box(
                Modifier
                    .padding(top = 6.dp, bottom = 8.dp)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(c.border),
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { withTranscript = !withTranscript }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.share_with_transcript), style = ProtokolType.bodyStrong.copy(fontSize = 16.sp), color = c.ink)
                    Text(stringResource(R.string.share_with_transcript_hint), style = ProtokolType.caption.copy(fontSize = 14.sp), color = c.textMuted)
                }
                Spacer(Modifier.width(12.dp))
                PToggle(checked = withTranscript, onCheckedChange = { withTranscript = it })
            }
        }
    }
}

/** Строка формата: иконка в сиреневом квадрате 44, название, описание и стрелка. */
@Composable
private fun ShareOption(
    icon: ImageVector,
    title: String,
    hint: String,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val c = ProtokolTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.md))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            Box(
                Modifier
                    .size(44.dp)
                    .background(c.accentSoft, RoundedCornerShape(Radius.md)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(Modifier.size(20.dp), color = c.accent, strokeWidth = 2.dp)
            }
        } else {
            IconBadge(icon, size = 44.dp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = ProtokolType.bodyStrong.copy(fontSize = 16.sp), color = c.ink)
            Text(hint, style = ProtokolType.caption.copy(fontSize = 14.sp), color = c.textMuted)
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = c.textSubtle,
            modifier = Modifier
                .padding(start = 8.dp)
                .size(24.dp),
        )
    }
}

/** Копирует резюме в буфер. Android 13+ сам показывает подтверждение, на старых — свой тост. */
private fun copyToClipboard(context: Context, text: String, copiedMessage: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(copiedMessage, text))
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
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
            onBack = {}, onTabSelect = {}, onSpeakerClick = {}, onTaskCheckedChange = { _, _ -> }, onShare = {},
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
            onBack = {}, onTabSelect = {}, onSpeakerClick = {}, onTaskCheckedChange = { _, _ -> }, onShare = {},
        )
    }
}
