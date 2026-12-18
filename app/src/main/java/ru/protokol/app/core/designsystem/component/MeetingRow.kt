package ru.protokol.app.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.formatDuration
import ru.protokol.app.core.designsystem.formatMeetingDate
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.MeetingStatus

/** Строка встречи: иконка статуса, название, дата · длительность, чип статуса (если не готово). */
@Composable
fun MeetingRow(
    meeting: Meeting,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val (icon, tint) = when {
            meeting.status == MeetingStatus.FAILED -> Icons.Rounded.ErrorOutline to MaterialTheme.colorScheme.error
            meeting.status.isProcessing -> Icons.Rounded.HourglassTop to MaterialTheme.colorScheme.primary
            else -> Icons.Rounded.GraphicEq to MaterialTheme.colorScheme.primary
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(ProtokolTheme.colors.surfaceSoft, MaterialTheme.shapes.small),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = meeting.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${formatMeetingDate(meeting.startedAt)} · ${formatDuration(meeting.durationSec)}",
                style = MaterialTheme.typography.bodySmall,
                color = ProtokolTheme.colors.textSecondary,
            )
            if (meeting.status.isProcessing) {
                LinearProgressIndicator(
                    progress = { meeting.status.approxProgress() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .height(4.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = ProtokolTheme.colors.surfaceSoft,
                    strokeCap = StrokeCap.Round,
                    drawStopIndicator = {},
                )
            }
        }
        when {
            meeting.status.isProcessing -> Text(
                text = "${(meeting.status.approxProgress() * 100).toInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            meeting.status != MeetingStatus.READY -> StatusChip(meeting.status)
        }
    }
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
