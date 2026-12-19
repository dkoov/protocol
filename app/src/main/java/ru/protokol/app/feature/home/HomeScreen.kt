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
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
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
        // Шапка: аватар, дата и приветствие, колокольчик
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Avatar(
                name = state.userName.ifBlank { "?" },
                size = 40.dp,
                color = c.accent,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onProfileClick),
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(todayLabel(), style = ProtokolType.caption.copy(fontSize = 14.sp), color = c.textMuted)
                val firstName = state.userName.trim().substringBefore(' ')
                Text(
                    if (firstName.isBlank()) {
                        stringResource(R.string.home_hello_anonymous)
                    } else {
                        stringResource(R.string.home_hello, firstName)
                    },
                    style = ProtokolType.heading,
                    color = c.ink,
                    maxLines = 1,
                )
            }
            HeaderIconButton(
                icon = Icons.Outlined.Notifications,
                contentDescription = stringResource(R.string.cd_notifications),
                onClick = onNotificationsClick,
            )
        }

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

        // Загрузить готовый файл
        Spacer(Modifier.height(12.dp))
        PCard(
            onClick = if (state.isImporting) null else onUploadFile,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.isImporting) {
                    Box(Modifier.size(40.dp).background(c.accentSoft, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = c.accent, strokeWidth = 2.dp)
                    }
                } else {
                    IconBadge(Icons.Outlined.CloudUpload)
                }
                Spacer(Modifier.width(14.dp))
                Text(
                    stringResource(if (state.isImporting) R.string.home_importing else R.string.home_upload_audio),
                    style = ProtokolType.bodyStrong.copy(fontSize = 16.sp),
                    color = c.ink,
                )
            }
        }

        // Недавние встречи
        Spacer(Modifier.height(Dimens.BlockSpacing))
        SectionLabel(
            text = stringResource(R.string.home_recent_meetings),
            action = stringResource(R.string.action_all),
            onAction = onAllMeetings,
        )
        Spacer(Modifier.height(12.dp))
        if (state.recentMeetings.isEmpty()) {
            Text(
                stringResource(R.string.home_no_meetings),
                style = ProtokolType.body,
                color = c.textMuted,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.ItemSpacing)) {
            state.recentMeetings.forEach { meeting ->
                MeetingRow(meeting = meeting, onClick = { onMeetingClick(meeting.id) })
            }
        }
    }
}

/** «Воскресенье, 6 декабря». */
@Composable
private fun todayLabel(): String = remember {
    LocalDate.now()
        .format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("ru")))
        .replaceFirstChar { it.titlecase(Locale.forLanguageTag("ru")) }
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
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.home_ready_text), style = ProtokolType.body, color = Color.White.copy(alpha = 0.7f))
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
