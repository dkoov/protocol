package ru.protokol.app.feature.recorder

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDateTime
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.ButtonKind
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.formatMeetingDate
import ru.protokol.app.core.designsystem.formatTimecode
import ru.protokol.app.core.ui.ConfirmProcessingDialog
import ru.protokol.app.core.ui.asString
import ru.protokol.app.domain.model.TranscriptionLanguage

@Composable
fun RecorderScreen(
    onFinished: (meetingId: String) -> Unit,
    viewModel: RecorderViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val defaultTitle = stringResource(R.string.recorder_default_title)

    LaunchedEffect(state.finishedMeetingId) {
        state.finishedMeetingId?.let { id ->
            viewModel.onNavigated()
            onFinished(id)
        }
    }

    // Микрофон обязателен; уведомления нужны, чтобы видеть запись в шторке (Android 13+).
    // Если запись уже идёт (вернулись на экран), ViewModel новую не начнёт.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result -> viewModel.onPermissionResult(result[Manifest.permission.RECORD_AUDIO] == true) }
    val startRecording = {
        val permissions = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(permissions.toTypedArray())
    }
    // Запись начинается только по нажатию на микрофон на этом экране.

    if (state.showConfirm) {
        ConfirmProcessingDialog(
            title = state.title.trim().ifBlank { defaultTitle },
            durationMs = state.elapsedMs,
            dismissText = stringResource(R.string.confirm_processing_back),
            onConfirm = { viewModel.onConfirmStart(defaultTitle) },
            onDismiss = viewModel::onConfirmDismiss,
        )
    }
    if (state.showTooShort) {
        AlertDialog(
            onDismissRequest = viewModel::onTooShortDismiss,
            title = { Text(stringResource(R.string.recorder_too_short_title)) },
            text = { Text(stringResource(R.string.recorder_too_short_text)) },
            confirmButton = {
                TextButton(onClick = viewModel::onTooShortContinue) {
                    Text(stringResource(R.string.recorder_too_short_continue))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.onTooShortDismiss()
                    viewModel.onCancel()
                }) {
                    Text(stringResource(R.string.recorder_too_short_delete), color = ProtokolTheme.colors.danger)
                }
            },
        )
    }

    val pickDocument = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        viewModel.onDocumentPicked(uri)
    }

    var confirmCancel by rememberSaveable { mutableStateOf(false) }
    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            title = { Text(stringResource(R.string.recorder_cancel_title)) },
            text = { Text(stringResource(R.string.recorder_cancel_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmCancel = false
                    viewModel.onCancel()
                }) {
                    Text(stringResource(R.string.recorder_cancel), color = ProtokolTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmCancel = false }) {
                    Text(stringResource(R.string.recorder_cancel_keep))
                }
            },
        )
    }

    RecorderContent(
        state = state,
        onAttachDocument = { pickDocument.launch("*/*") },
        // Крестик только закрывает экран: запись продолжается и видна на главной.
        onCancelRecording = { confirmCancel = true },
        onTitleChange = viewModel::onTitleChange,
        onMark = viewModel::onMark,
        onFinish = { viewModel.onFinish(defaultTitle) },
        onTogglePause = viewModel::onTogglePause,
        onStart = startRecording,
    )
}

@Composable
private fun RecorderContent(
    state: RecorderUiState,
    onAttachDocument: () -> Unit,
    onCancelRecording: () -> Unit,
    onTitleChange: (String) -> Unit,
    onMark: () -> Unit,
    onFinish: () -> Unit,
    onTogglePause: () -> Unit,
    onStart: () -> Unit = {},
) {
    val c = ProtokolTheme.colors
    // Запись остановлена (например, «Завершить» без сети) — честно пишем, что она сохранена.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        // Шапка: «НОВАЯ ЗАПИСЬ» по центру. Крестика нет — это отдельный раздел меню, а не окно поверх.
        Box(
            Modifier
                .fillMaxWidth()
                .padding(start = Dimens.ScreenPadding, end = Dimens.ScreenPadding, top = 16.dp)
                .height(44.dp),
        ) {
            Text(
                stringResource(R.string.recorder_header).uppercase(),
                style = ProtokolType.label,
                color = c.textMuted,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = Dimens.TabBarClearance),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(16.dp))
            RecordingTitle(state.title, onTitleChange)
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(
                    R.string.recorder_subtitle,
                    formatMeetingDate(state.startedAt ?: LocalDateTime.now()),
                    stringResource(state.language.recorderLabel()),
                ),
                style = ProtokolType.caption,
                color = c.textMuted,
            )

            // Подсказка в первые полторы минуты: если участники назовут себя, нейросеть подпишет их по именам.
            var introHidden by rememberSaveable { mutableStateOf(false) }
            if (!introHidden && !state.isStopped && state.elapsedMs < INTRO_HINT_MS) {
                IntroHint(
                    onClose = { introHidden = true },
                    modifier = Modifier.padding(start = Dimens.ScreenPadding, end = Dimens.ScreenPadding, top = 16.dp),
                )
            }

            Spacer(Modifier.height(20.dp))
            MicHalo(
                level = state.level,
                active = state.isRecording && !state.isPaused,
                idle = state.isIdle,
                onClick = if (state.isIdle) onStart else onTogglePause,
            )

            Spacer(Modifier.height(20.dp))
            Text(formatTimecode(state.elapsedMs), style = ProtokolType.display, color = c.ink)
            RecordingIndicator(isPaused = state.isPaused, isStopped = state.isStopped, isIdle = state.isIdle)

            // Управление: Метка / Завершить / Пауза
            Spacer(Modifier.height(24.dp))
            RecordingActions(state, onMark, onFinish, onTogglePause)

            // Метки: «⚑ 03:40 · Метка»
            RecordingMarks(state.marks)

            state.error?.let {
                Spacer(Modifier.height(16.dp))
                Text(
                    it.asString(),
                    style = ProtokolType.captionStrong,
                    color = c.danger,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 32.dp),
                )
                if (state.canRetry) {
                    Spacer(Modifier.height(8.dp))
                    PButton(
                        text = stringResource(R.string.action_retry),
                        onClick = onFinish,
                        kind = ButtonKind.Accent,
                        small = true,
                        loading = state.isFinishing,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            if (state.isRecording) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.recorder_screen_off), style = ProtokolType.caption.copy(fontSize = ProtokolType.body.fontSize), color = c.textMuted)
                }
            }

            // Документ к встрече и отмена записи
            RecordingDocuments(state, onAttachDocument, onCancelRecording)
        }
    }
}

private fun TranscriptionLanguage.recorderLabel(): Int = when (this) {
    TranscriptionLanguage.RU -> R.string.recorder_language_ru
    TranscriptionLanguage.EN -> R.string.recorder_language_en
    TranscriptionLanguage.AUTO -> R.string.recorder_language_auto
}

private const val INTRO_HINT_MS = 90_000L

@Composable
private fun RecordingTitle(title: String, onTitleChange: (String) -> Unit) {
    val c = ProtokolTheme.colors
    BasicTextField(
        value = title,
        onValueChange = onTitleChange,
        singleLine = true,
        textStyle = ProtokolType.titleS.copy(color = c.ink, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(c.ink),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.ScreenPadding),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.Center) {
                if (title.isEmpty()) {
                    Text(
                        stringResource(R.string.recorder_title_hint),
                        style = ProtokolType.titleS,
                        color = c.textSubtle,
                        textAlign = TextAlign.Center,
                    )
                }
                inner()
            }
        },
    )
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun RecorderPreview() {
    ProtokolTheme {
        RecorderContent(
            state = RecorderUiState(
                title = "Планёрка отдела продаж",
                elapsedMs = 767_000,
                isRecording = true,
                marks = listOf(220_000, 492_000),
                level = 0.6f,
            ),
            onAttachDocument = {}, onCancelRecording = {}, onTitleChange = {}, onMark = {}, onFinish = {}, onTogglePause = {},
        )
    }
}
