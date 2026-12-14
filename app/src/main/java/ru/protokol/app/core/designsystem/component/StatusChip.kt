package ru.protokol.app.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.domain.model.MeetingStatus

@Composable
fun StatusChip(status: MeetingStatus, modifier: Modifier = Modifier) {
    val color = when (status) {
        MeetingStatus.READY -> ProtokolTheme.colors.success
        MeetingStatus.FAILED -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    Row(
        modifier = modifier
            .background(color.copy(alpha = 0.10f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            Modifier
                .size(6.dp)
                .background(color, CircleShape),
        )
        Text(
            text = stringResource(status.labelRes()),
            style = MaterialTheme.typography.labelSmall,
            color = color,
        )
    }
}

fun MeetingStatus.labelRes(): Int = when (this) {
    MeetingStatus.UPLOADING -> R.string.status_uploading
    MeetingStatus.UPLOADED -> R.string.status_uploaded
    MeetingStatus.TRANSCRIBING -> R.string.status_transcribing
    MeetingStatus.DIARIZING -> R.string.status_diarizing
    MeetingStatus.SUMMARIZING -> R.string.status_summarizing
    MeetingStatus.READY -> R.string.status_ready
    MeetingStatus.FAILED -> R.string.status_failed
}
