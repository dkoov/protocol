package ru.protokol.app.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.formatDuration
import ru.protokol.app.core.designsystem.formatMeetingDate
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.MeetingStatus

/**
 * Карточка встречи из макета (MeetingRow / ProgressRow): иконка в сиреневом квадрате, название,
 * «Сегодня, 10:00 · 42 мин · 5 чел.» и тег «Готово». Пока идёт обработка — этап, процент и полоска.
 */
@Composable
fun MeetingRow(
    meeting: Meeting,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = ProtokolTheme.colors
    val processing = meeting.status.isProcessing
    val failed = meeting.status == MeetingStatus.FAILED
    PCard(modifier = modifier, onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(
                icon = when {
                    failed -> Icons.Outlined.ErrorOutline
                    processing -> Icons.Rounded.MonitorHeart
                    else -> Icons.Outlined.Description
                },
                size = 44.dp,
                tint = if (failed) c.danger else c.accent,
                background = if (failed) c.dangerSoft else c.accentSoft,
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        meeting.title,
                        style = ProtokolType.bodyStrong.copy(fontSize = ProtokolType.subheading.fontSize, lineHeight = ProtokolType.subheading.lineHeight),
                        color = c.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (processing) {
                        Text(
                            "${(meeting.status.approxProgress() * 100).toInt()}%",
                            style = ProtokolType.captionStrong.copy(fontSize = ProtokolType.body.fontSize),
                            color = c.accent,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    if (processing) stringResource(meeting.status.stageRes()) else meetingMeta(meeting),
                    style = ProtokolType.caption,
                    color = c.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (processing) {
                    LinearProgressIndicator(
                        progress = { meeting.status.approxProgress() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .height(4.dp),
                        color = c.accent,
                        trackColor = c.field,
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                    )
                }
            }
            when {
                failed -> PTag(stringResource(R.string.status_failed), Modifier.padding(start = 8.dp), tone = TagTone.Danger)
                !processing -> PTag(stringResource(R.string.status_ready), Modifier.padding(start = 8.dp), tone = TagTone.Success, icon = Icons.Rounded.Check)
            }
        }
    }
}

/** «Сегодня, 10:00 · 42 мин · 5 чел.» (участники — если известны). */
@Composable
fun meetingMeta(meeting: Meeting): String {
    val parts = mutableListOf(formatMeetingDate(meeting.startedAt), formatDuration(meeting.durationSec))
    if (meeting.speakers.isNotEmpty()) {
        parts += pluralStringResource(R.plurals.people_count, meeting.speakers.size, meeting.speakers.size)
    }
    return parts.joinToString(" · ")
}

/** Что сейчас делает сервер — подпись под названием встречи в обработке. */
fun MeetingStatus.stageRes(): Int = when (this) {
    MeetingStatus.UPLOADING -> R.string.stage_uploading
    MeetingStatus.UPLOADED -> R.string.stage_queued
    MeetingStatus.TRANSCRIBING -> R.string.stage_transcribing
    MeetingStatus.DIARIZING -> R.string.stage_diarizing
    MeetingStatus.SUMMARIZING -> R.string.stage_summarizing
    MeetingStatus.READY -> R.string.status_ready
    MeetingStatus.FAILED -> R.string.status_failed
}

/**
 * Примерная готовность по этапу обработки — для списка встреч, где точный процент не опрашивается.
 * Шкала та же, что на экране обработки: загрузка → расшифровка → участники → итоги.
 */
fun MeetingStatus.approxProgress(): Float = when (this) {
    MeetingStatus.UPLOADING -> 0.05f
    MeetingStatus.UPLOADED -> 0.15f
    MeetingStatus.TRANSCRIBING -> 0.35f
    MeetingStatus.DIARIZING -> 0.6f
    MeetingStatus.SUMMARIZING -> 0.85f
    MeetingStatus.READY, MeetingStatus.FAILED -> 1f
}
