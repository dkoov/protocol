package ru.protokol.app.feature.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalTime
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.Avatar
import ru.protokol.app.core.designsystem.component.HeaderIconButton
import ru.protokol.app.core.designsystem.component.PCard
import ru.protokol.app.core.designsystem.component.SectionLabel
import ru.protokol.app.core.ui.ConfirmProcessingDialog
import ru.protokol.app.core.ui.asString
import ru.protokol.app.data.fake.FakeData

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
