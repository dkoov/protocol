package ru.protokol.app.feature.meetingdetails

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.Radius
import ru.protokol.app.core.designsystem.component.EmptyState
import ru.protokol.app.core.designsystem.formatTimecode
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.Segment
import ru.protokol.app.domain.model.Speaker
import ru.protokol.app.feature.meetings.SearchField

internal fun LazyListScope.transcriptItems(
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
