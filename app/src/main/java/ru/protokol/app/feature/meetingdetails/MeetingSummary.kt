package ru.protokol.app.feature.meetingdetails

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.InkPressed
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.Radius
import ru.protokol.app.core.designsystem.component.ButtonKind
import ru.protokol.app.core.designsystem.component.CardTone
import ru.protokol.app.core.designsystem.component.IconBadge
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.component.PCard
import ru.protokol.app.core.designsystem.component.SectionLabel
import ru.protokol.app.core.designsystem.speakerColor
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.MeetingDocument
import ru.protokol.app.domain.model.MeetingStatus
import ru.protokol.app.domain.model.Speaker

internal fun LazyListScope.summaryItems(
    meeting: Meeting,
    state: MeetingDetailsUiState,
    onSpeakerClick: (Speaker) -> Unit,
    taskActions: TaskActions,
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
            TasksPreviewCard(state.tasks, taskActions, onAllTasks, Modifier.padding(top = 12.dp))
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
