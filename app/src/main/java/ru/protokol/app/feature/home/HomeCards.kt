package ru.protokol.app.feature.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.ButtonKind
import ru.protokol.app.core.designsystem.component.CardTone
import ru.protokol.app.core.designsystem.component.IconBadge
import ru.protokol.app.core.designsystem.component.MicButton
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.component.PCard
import ru.protokol.app.core.designsystem.component.PTag
import ru.protokol.app.core.designsystem.component.TagTone
import ru.protokol.app.core.designsystem.component.approxProgress
import ru.protokol.app.core.designsystem.component.stageRes
import ru.protokol.app.core.designsystem.formatDuration
import ru.protokol.app.core.designsystem.formatTimecode
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.MeetingStatus

/** Последняя встреча: иконка, название, «Сегодня · 42 мин», тег «Протокол готов» (или ход обработки), стрелка. */
@Composable
internal fun LastMeetingCard(meeting: Meeting, onClick: () -> Unit) {
    val c = ProtokolTheme.colors
    val processing = meeting.status.isProcessing
    val failed = meeting.status == MeetingStatus.FAILED
    PCard(onClick = onClick, contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(
                icon = if (failed) Icons.Outlined.ErrorOutline else Icons.Outlined.Description,
                size = 56.dp,
                tint = if (failed) c.danger else c.accent,
                background = if (failed) c.dangerSoft else c.accentSoft,
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(meeting.title, style = ProtokolType.bodyStrong.copy(fontSize = 16.sp), color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "${dayLabel(meeting.startedAt)} · ${formatDuration(meeting.durationSec)}",
                    style = ProtokolType.caption.copy(fontSize = 14.sp),
                    color = c.textMuted,
                )
                Spacer(Modifier.height(8.dp))
                when {
                    failed -> PTag(stringResource(R.string.status_failed), tone = TagTone.Danger)
                    processing -> PTag(
                        "${stringResource(meeting.status.stageRes())} · ${(meeting.status.approxProgress() * 100).toInt()}%",
                        tone = TagTone.Accent,
                    )
                    else -> PTag(stringResource(R.string.home_protocol_ready), tone = TagTone.Success, icon = Icons.Rounded.Check)
                }
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = c.textSubtle,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/** «Сегодня», «Вчера» или «3 декабря». */
@Composable
private fun dayLabel(dateTime: LocalDateTime): String {
    val date = dateTime.toLocalDate()
    val today = LocalDate.now()
    return when (date) {
        today -> stringResource(R.string.day_today)
        today.minusDays(1) -> stringResource(R.string.day_yesterday)
        else -> date.format(DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("ru")))
    }
}

/** Карточка быстрого доступа: иконка и подпись в одну строку. */
@Composable
internal fun QuickAction(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
) {
    val c = ProtokolTheme.colors
    PCard(modifier = modifier, onClick = if (loading) null else onClick, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            if (loading) {
                CircularProgressIndicator(Modifier.size(20.dp), color = c.accent, strokeWidth = 2.dp)
            } else {
                Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text(text, style = ProtokolType.bodyStrong, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Тёмная карточка «НОВАЯ ЗАПИСЬ · Готовы записать встречу?» с кнопкой «Начать запись». */
@Composable
internal fun NewRecordingCard(onStartRecording: () -> Unit) {
    PCard(tone = CardTone.Dark, contentPadding = PaddingValues(20.dp)) {
        Text(
            stringResource(R.string.home_new_recording_label).uppercase(),
            style = ProtokolType.label,
            color = Color.White.copy(alpha = 0.6f),
        )
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.home_ready_title), style = ProtokolType.titleS, color = Color.White)
        Spacer(Modifier.height(20.dp))
        PButton(
            text = stringResource(R.string.home_start_recording),
            onClick = onStartRecording,
            kind = ButtonKind.Accent,
            icon = Icons.Rounded.Mic,
        )
    }
}

/** Тёмная карточка во время записи: «● ИДЁТ ЗАПИСЬ», название, таймер и красный микрофон. */
@Composable
internal fun RecordingCard(title: String, elapsedMs: Long, onOpen: () -> Unit) {
    val c = ProtokolTheme.colors
    val transition = rememberInfiniteTransition(label = "blink")
    val blink by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "blink",
    )
    PCard(tone = CardTone.Dark, contentPadding = PaddingValues(20.dp), onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(8.dp)
                    .alpha(blink)
                    .background(c.danger, CircleShape),
            )
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.home_recording_now).uppercase(), style = ProtokolType.label, color = c.danger)
        }
        Spacer(Modifier.height(12.dp))
        Text(title, style = ProtokolType.titleS, color = Color.White, maxLines = 2)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                formatTimecode(elapsedMs),
                style = ProtokolType.display,
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            MicButton(
                onClick = onOpen,
                size = 64.dp,
                recording = true,
                contentDescription = stringResource(R.string.home_recording_open_hint),
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.home_recording_open_hint),
            style = ProtokolType.body,
            color = Color.White.copy(alpha = 0.7f),
            textAlign = TextAlign.Start,
        )
    }
}
