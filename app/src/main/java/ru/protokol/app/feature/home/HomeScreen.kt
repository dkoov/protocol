package ru.protokol.app.feature.home

import android.widget.Toast
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.core.content.ContextCompat
import ru.protokol.app.core.ui.asString
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.component.AppLogo
import ru.protokol.app.core.designsystem.component.Avatar
import ru.protokol.app.core.designsystem.component.MeetingRow
import ru.protokol.app.core.designsystem.component.ProtokolCard
import ru.protokol.app.core.designsystem.component.SectionHeader
import ru.protokol.app.data.fake.FakeData

@Composable
fun HomeScreen(
    onStartRecording: () -> Unit,
    onMeetingClick: (String) -> Unit,
    onAllMeetings: () -> Unit,
    onProfileClick: () -> Unit,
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
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.ScreenPadding),
    ) {
        // Шапка: логотип + название + аватар
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppLogo()
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Avatar(
                name = state.userName.ifBlank { "?" },
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onProfileClick),
            )
        }

        // Центр: большая кнопка записи
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RecordButton(onClick = onStartRecording)
            Spacer(Modifier.height(20.dp))
            Text(stringResource(R.string.home_start_recording), style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onUploadFile, enabled = !state.isImporting) {
                if (state.isImporting) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(if (state.isImporting) R.string.home_importing else R.string.home_upload_file),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        // Низ: недавние встречи
        ProtokolCard {
            SectionHeader(
                title = stringResource(R.string.home_recent_meetings),
                actionText = stringResource(R.string.action_all),
                onAction = onAllMeetings,
            )
            Spacer(Modifier.height(4.dp))
            if (state.recentMeetings.isEmpty()) {
                Text(
                    stringResource(R.string.home_no_meetings),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ProtokolTheme.colors.textSecondary,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
            state.recentMeetings.forEachIndexed { index, meeting ->
                if (index > 0) HorizontalDivider(color = ProtokolTheme.colors.line)
                MeetingRow(meeting = meeting, onClick = { onMeetingClick(meeting.id) })
            }
        }
        Spacer(Modifier.height(Dimens.ScreenPadding))
    }
}

/** Круглая градиентная кнопка с «дышащими» кругами вокруг. */
@Composable
private fun RecordButton(onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse",
    )
    val primary = MaterialTheme.colorScheme.primary
    Box(modifier = Modifier.size(240.dp), contentAlignment = Alignment.Center) {
        // Статичные мягкие круги
        Box(
            Modifier
                .size(232.dp)
                .background(primary.copy(alpha = 0.05f), CircleShape),
        )
        Box(
            Modifier
                .size(196.dp)
                .background(primary.copy(alpha = 0.08f), CircleShape),
        )
        // Расходящаяся волна
        Box(
            Modifier
                .size(160.dp)
                .scale(1f + pulse * 0.45f)
                .graphicsLayer { alpha = (1f - pulse) * 0.5f }
                .background(primary.copy(alpha = 0.25f), CircleShape),
        )
        Box(
            modifier = Modifier
                .size(160.dp)
                .clip(CircleShape)
                .background(ProtokolTheme.colors.brandGradient)
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Mic,
                contentDescription = stringResource(R.string.cd_start_recording),
                tint = Color.White,
                modifier = Modifier.size(64.dp),
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 860)
@Composable
private fun HomePreview() {
    ProtokolTheme {
        HomeContent(
            state = HomeUiState("Анна Смирнова", FakeData.meetings().take(3)),
            onStartRecording = {}, onUploadFile = {}, onMeetingClick = {}, onAllMeetings = {}, onProfileClick = {},
        )
    }
}
