package ru.protokol.app.feature.meetingdetails

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.Radius
import ru.protokol.app.core.designsystem.component.EmptyState
import ru.protokol.app.core.designsystem.component.HeaderIconButton
import ru.protokol.app.core.designsystem.component.stageRes
import ru.protokol.app.core.designsystem.formatDuration
import ru.protokol.app.core.designsystem.formatMeetingDate
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.MeetingStatus

/** Шапка: «назад» слева; справа поиск (на вкладке «Текст») и «…» с меню «Переименовать / Удалить». */
@Composable
internal fun DetailsHeader(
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
internal fun TitleBlock(meeting: Meeting) {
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
internal fun NotReady(meeting: Meeting) {
    val failed = meeting.status == MeetingStatus.FAILED
    EmptyState(
        icon = if (failed) Icons.Outlined.ErrorOutline else Icons.Outlined.HourglassTop,
        title = stringResource(meeting.status.stageRes()),
        text = meeting.error?.takeIf { failed } ?: stringResource(R.string.meeting_not_ready),
        error = failed,
        modifier = Modifier.padding(top = 32.dp),
    )
}
