package ru.protokol.app.feature.recorder

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.ui.ConfirmProcessingDialog
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.ButtonKind
import ru.protokol.app.core.designsystem.component.CardTone
import ru.protokol.app.core.designsystem.component.HeaderIconButton
import ru.protokol.app.core.designsystem.component.MicButton
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.component.PCard
import ru.protokol.app.core.designsystem.component.PTag
import ru.protokol.app.core.designsystem.formatMeetingDate
import ru.protokol.app.core.designsystem.formatTimecode
import ru.protokol.app.core.ui.asString
import ru.protokol.app.domain.model.TranscriptionLanguage
import java.time.LocalDateTime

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

@OptIn(ExperimentalLayoutApi::class)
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
    val isStopped = !state.isRecording && state.elapsedMs > 0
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
            // Название встречи (редактируемое)
            BasicTextField(
                value = state.title,
                onValueChange = onTitleChange,
                singleLine = true,
                textStyle = ProtokolType.titleS.copy(color = c.ink, textAlign = TextAlign.Center),
                cursorBrush = SolidColor(c.ink),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.ScreenPadding),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.Center) {
                        if (state.title.isEmpty()) {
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
            if (!introHidden && !isStopped && state.elapsedMs < INTRO_HINT_MS) {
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
            RecordingIndicator(isPaused = state.isPaused, isStopped = isStopped, isIdle = state.isIdle)

            // Управление: Метка / Завершить / Пауза
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 40.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                ControlButton(
                    icon = Icons.Outlined.Flag,
                    label = stringResource(R.string.recorder_mark),
                    onClick = onMark,
                    enabled = state.isRecording && !state.isPaused,
                )
                ControlButton(
                    icon = Icons.Rounded.Stop,
                    label = stringResource(R.string.recorder_finish),
                    onClick = onFinish,
                    size = 72.dp,
                    dark = true,
                    enabled = !state.isFinishing && (state.isRecording || isStopped),
                )
                ControlButton(
                    icon = if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    label = stringResource(if (state.isPaused) R.string.recorder_resume else R.string.recorder_pause),
                    onClick = onTogglePause,
                    enabled = state.isRecording,
                )
            }

            // Метки: «⚑ 03:40 · Метка»
            if (state.marks.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                FlowRow(
                    modifier = Modifier.padding(horizontal = Dimens.ScreenPadding),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.marks.forEach { mark ->
                        PTag(
                            text = stringResource(R.string.recorder_mark_tag, formatTimecode(mark)),
                            icon = Icons.Outlined.Flag,
                        )
                    }
                }
            }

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
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PButton(
                    text = if (state.documentNames.isEmpty()) {
                        stringResource(R.string.recorder_add_document)
                    } else {
                        stringResource(R.string.recorder_documents, state.documentNames.size)
                    },
                    onClick = onAttachDocument,
                    kind = ButtonKind.Text,
                    icon = Icons.Outlined.AttachFile,
                    small = true,
                    enabled = !state.isFinishing,
                )
                if (state.isRecording || isStopped) {
                    PButton(
                        text = stringResource(R.string.recorder_cancel),
                        onClick = onCancelRecording,
                        kind = ButtonKind.Text,
                        small = true,
                        enabled = !state.isFinishing,
                    )
                }
            }
        }
    }
}

private fun TranscriptionLanguage.recorderLabel(): Int = when (this) {
    TranscriptionLanguage.RU -> R.string.recorder_language_ru
    TranscriptionLanguage.EN -> R.string.recorder_language_en
    TranscriptionLanguage.AUTO -> R.string.recorder_language_auto
}

/** Красный микрофон 120 на розовом круге 220; круг «дышит» в такт громкости. Тап — пауза/продолжить. */
@Composable
private fun MicHalo(level: Float, active: Boolean, onClick: () -> Unit, idle: Boolean = false) {
    val scale by animateFloatAsState(
        targetValue = if (active) 0.9f + 0.1f * level.coerceIn(0f, 1f) else 0.9f,
        animationSpec = tween(120),
        label = "halo",
    )
    Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(220.dp)
                .scale(scale)
                .background(if (idle) ProtokolTheme.colors.accentSoft else ProtokolTheme.colors.dangerSoft, CircleShape),
        )
        MicButton(
            onClick = onClick,
            size = 120.dp,
            recording = !idle,
            contentDescription = stringResource(if (idle) R.string.recorder_start else R.string.recorder_pause),
        )
    }
}

@Composable
private fun RecordingIndicator(isPaused: Boolean, isStopped: Boolean, isIdle: Boolean = false) {
    if (isIdle) {
        Text(
            stringResource(R.string.recorder_tap_to_start),
            style = ProtokolType.bodyStrong,
            color = ProtokolTheme.colors.textMuted,
        )
        return
    }
    val c = ProtokolTheme.colors
    val still = isPaused || isStopped
    val transition = rememberInfiniteTransition(label = "blink")
    val blink by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "blink",
    )
    val color = if (still) c.textMuted else c.danger
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .alpha(if (still) 1f else blink)
                .background(color, CircleShape),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            stringResource(
                when {
                    isStopped -> R.string.recorder_stopped
                    isPaused -> R.string.recorder_paused
                    else -> R.string.recorder_recording
                },
            ),
            style = ProtokolType.bodyStrong,
            color = color,
        )
    }
}

/** Круглая кнопка управления: белая с рамкой (56) или чёрная (72, «Завершить»), подпись снизу. */
@Composable
private fun ControlButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    size: Dp = 56.dp,
    dark: Boolean = false,
    enabled: Boolean = true,
) {
    val c = ProtokolTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(size)
                .alpha(if (enabled) 1f else 0.5f)
                .clip(CircleShape)
                .background(if (dark) c.ink else c.surface, CircleShape)
                .then(if (dark) Modifier else Modifier.border(1.dp, c.border, CircleShape))
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (dark) Color.White else c.ink,
                modifier = Modifier.size(if (dark) 32.dp else 26.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(label, style = ProtokolType.body, color = c.ink)
    }
}

private const val INTRO_HINT_MS = 90_000L

/** «Пусть каждый представится» — так расшифровка и задачи сразу получат имена, а не «Спикер 1». */
@Composable
private fun IntroHint(onClose: () -> Unit, modifier: Modifier = Modifier) {
    val c = ProtokolTheme.colors
    PCard(modifier = modifier, tone = CardTone.AccentSoft, contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                Icons.Outlined.RecordVoiceOver,
                contentDescription = null,
                tint = c.accent,
                modifier = Modifier.padding(top = 1.dp).size(22.dp),
            )
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
            ) {
                Text(stringResource(R.string.recorder_intro_title), style = ProtokolType.bodyStrong, color = c.ink)
                Text(stringResource(R.string.recorder_intro_text), style = ProtokolType.caption, color = c.textMuted)
            }
            Icon(
                Icons.Rounded.Close,
                contentDescription = stringResource(R.string.action_close),
                tint = c.textMuted,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onClose)
                    .padding(6.dp)
                    .size(18.dp),
            )
        }
    }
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
