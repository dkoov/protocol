package ru.protokol.app.feature.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import java.time.LocalTime
import java.time.LocalDateTime
import ru.protokol.app.domain.model.MeetingStatus
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.core.designsystem.component.approxProgress
import ru.protokol.app.core.designsystem.component.stageRes
import ru.protokol.app.core.designsystem.component.TagTone
import ru.protokol.app.core.designsystem.component.PTag
import ru.protokol.app.core.designsystem.formatDuration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.CalendarToday
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.ui.ConfirmProcessingDialog
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.Avatar
import ru.protokol.app.core.designsystem.component.ButtonKind
import ru.protokol.app.core.designsystem.component.CardTone
import ru.protokol.app.core.designsystem.component.HeaderIconButton
import ru.protokol.app.core.designsystem.component.IconBadge
import ru.protokol.app.core.designsystem.component.MeetingRow
import ru.protokol.app.core.designsystem.component.MicButton
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.component.PCard
import ru.protokol.app.core.designsystem.component.SectionLabel
import ru.protokol.app.core.designsystem.formatTimecode
import ru.protokol.app.core.ui.asString
import ru.protokol.app.data.fake.FakeData
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    onStartRecording: () -> Unit,
    onMeetingClick: (String) -> Unit,
    onAllMeetings: () -> Unit,
    onProfileClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onImported: (meetingId: String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val pickAudio = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        viewModel.onAudioPicked(uri)
    }
    // Уведомление «итоги готовы» на Android 13+ требует разрешения — спрашиваем при первом импорте.
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        pickAudio.launch("audio/*")
    }

    LaunchedEffect(state.importedMeetingId) {
        state.importedMeetingId?.let { id ->
            viewModel.onNavigated()
            onImported(id)
        }
    }
    state.error?.let { error ->
        val text = error.asString()
        LaunchedEffect(error) {
            Toast.makeText(context, text, Toast.LENGTH_LONG).show()
            viewModel.onErrorShown()
        }
    }

    state.pendingImport?.let { pending ->
        ConfirmProcessingDialog(
            title = pending.title,
            durationMs = pending.durationMs,
            dismissText = stringResource(R.string.action_cancel),
            onConfirm = viewModel::onImportConfirm,
            onDismiss = viewModel::onImportDismiss,
        )
    }

    HomeContent(
        state = state,
        onStartRecording = onStartRecording,
        onUploadFile = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                pickAudio.launch("audio/*")
            }
        },
        onMeetingClick = onMeetingClick,
        onAllMeetings = onAllMeetings,
        onProfileClick = onProfileClick,
        onNotificationsClick = onNotificationsClick,
    )
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    onStartRecording: () -> Unit,
    onUploadFile: () -> Unit,
    onMeetingClick: (String) -> Unit,
    onAllMeetings: () -> Unit,
    onProfileClick: () -> Unit,
    onNotificationsClick: () -> Unit,
) {
    val c = ProtokolTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.ScreenPadding)
            .padding(top = 16.dp, bottom = Dimens.TabBarClearance),
    ) {
        // Шапка: аватар слева, колокольчик справа
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Avatar(
                name = state.userName.ifBlank { "?" },
                size = 40.dp,
                color = c.accent,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onProfileClick),
            )
            Spacer(Modifier.weight(1f))
            HeaderIconButton(
                icon = Icons.Outlined.Notifications,
                contentDescription = stringResource(R.string.cd_notifications),
                onClick = onNotificationsClick,
            )
        }

        // «Добрый вечер, Анна» — приветствие по времени суток
        Spacer(Modifier.height(16.dp))
        val firstName = state.userName.trim().substringBefore(' ')
        Text(
            if (firstName.isBlank()) stringResource(greetingRes()) else stringResource(R.string.home_greeting_named, stringResource(greetingRes()), firstName),
            style = ProtokolType.title,
            color = c.ink,
        )
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.home_glad_to_see), style = ProtokolType.body, color = c.textMuted)

        Spacer(Modifier.height(24.dp))
        if (state.isRecording) {
            RecordingCard(
                title = state.recordingTitle.ifBlank { stringResource(R.string.recorder_default_title) },
                elapsedMs = state.recordingElapsedMs,
                onOpen = onStartRecording,
            )
        } else {
            NewRecordingCard(onStartRecording = onStartRecording)
        }

        // Последняя встреча
        Spacer(Modifier.height(Dimens.BlockSpacing))
        SectionLabel(
            text = stringResource(R.string.home_last_meeting),
            action = stringResource(R.string.action_all),
            onAction = onAllMeetings,
        )
        Spacer(Modifier.height(12.dp))
        val last = state.recentMeetings.firstOrNull()
        if (last == null) {
            PCard {
                Text(stringResource(R.string.home_no_meetings), style = ProtokolType.body, color = c.textMuted)
            }
        } else {
            LastMeetingCard(last, onClick = { onMeetingClick(last.id) })
        }

        // Быстрый доступ
        Spacer(Modifier.height(Dimens.BlockSpacing))
        SectionLabel(text = stringResource(R.string.home_quick_access))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickAction(
                icon = Icons.Outlined.CalendarToday,
                text = stringResource(R.string.home_my_meetings),
                onClick = onAllMeetings,
                modifier = Modifier.weight(1f),
            )
            QuickAction(
                icon = Icons.Outlined.CloudUpload,
                text = stringResource(if (state.isImporting) R.string.home_importing else R.string.home_upload_audio),
                onClick = onUploadFile,
                loading = state.isImporting,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Доброе утро (5–11), добрый день (12–17), добрый вечер (18–22), доброй ночи. */
private fun greetingRes(): Int = when (LocalTime.now().hour) {
    in 5..11 -> R.string.home_greeting_morning
    in 12..17 -> R.string.home_greeting_day
    in 18..22 -> R.string.home_greeting_evening
    else -> R.string.home_greeting_night
}

/** Последняя встреча: иконка, название, «Сегодня · 42 мин», тег «Протокол готов» (или ход обработки), стрелка. */
@Composable
private fun LastMeetingCard(meeting: Meeting, onClick: () -> Unit) {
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
private fun QuickAction(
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
private fun NewRecordingCard(onStartRecording: () -> Unit) {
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
private fun RecordingCard(title: String, elapsedMs: Long, onOpen: () -> Unit) {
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

@Preview(showBackground = true, heightDp = 860)
@Composable
private fun HomePreview() {
    ProtokolTheme {
        HomeContent(
            state = HomeUiState("Анна Смирнова", FakeData.meetings().take(3)),
            onStartRecording = {}, onUploadFile = {}, onMeetingClick = {}, onAllMeetings = {}, onProfileClick = {},
            onNotificationsClick = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 860)
@Composable
private fun HomeRecordingPreview() {
    ProtokolTheme {
        HomeContent(
            state = HomeUiState(
                "Анна Смирнова",
                FakeData.meetings().take(3),
                isRecording = true,
                recordingTitle = "Планёрка отдела продаж",
                recordingElapsedMs = 767_000,
            ),
            onStartRecording = {}, onUploadFile = {}, onMeetingClick = {}, onAllMeetings = {}, onProfileClick = {},
            onNotificationsClick = {},
        )
    }
}
