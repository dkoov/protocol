package ru.protokol.app.feature.recorder

import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import android.Manifest
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.rounded.AttachFile
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import ru.protokol.app.core.ui.asString
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.formatTimer

@Composable
fun RecorderScreen(
    onClose: () -> Unit,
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
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result -> viewModel.onPermissionResult(result[Manifest.permission.RECORD_AUDIO] == true) }
    LaunchedEffect(Unit) {
        val permissions = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(permissions.toTypedArray())
    }

    val pickDocument = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        viewModel.onDocumentPicked(uri)
    }

    RecorderContent(
        state = state,
        onAttachDocument = { pickDocument.launch("*/*") },
        onClose = {
            viewModel.onCancel()
            onClose()
        },
        onTitleChange = viewModel::onTitleChange,
        onMark = viewModel::onMark,
        onFinish = { viewModel.onFinish(defaultTitle) },
        onTogglePause = viewModel::onTogglePause,
    )
}

@Composable
private fun RecorderContent(
    state: RecorderUiState,
    onAttachDocument: () -> Unit,
    onClose: () -> Unit,
    onTitleChange: (String) -> Unit,
    onMark: () -> Unit,
    onFinish: () -> Unit,
    onTogglePause: () -> Unit,
) {
    val recording = ProtokolTheme.colors.recording
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
            }
        }

        // Название встречи (редактируемое)
        BasicTextField(
            value = state.title,
            onValueChange = onTitleChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.titleLarge.copy(
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.ScreenPadding, vertical = 8.dp),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.Center) {
                    if (state.title.isEmpty()) {
                        Text(
                            stringResource(R.string.recorder_title_hint),
                            style = MaterialTheme.typography.titleLarge,
                            color = ProtokolTheme.colors.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                    inner()
                }
            },
        )

        // Подсказка в первые полторы минуты: если участники назовут себя, нейросеть подпишет их по именам.
        var introHidden by rememberSaveable { mutableStateOf(false) }
        if (!introHidden && state.elapsedMs < INTRO_HINT_MS) {
            IntroHint(
                onClose = { introHidden = true },
                modifier = Modifier.padding(horizontal = Dimens.ScreenPadding, vertical = 8.dp),
            )
        }

        Spacer(Modifier.weight(1f))

        // Запись остановлена (например, «Завершить» без сети) — не мигаем и честно пишем, что она сохранена.
        RecordingIndicator(isPaused = state.isPaused, isStopped = !state.isRecording && state.elapsedMs > 0)
        Spacer(Modifier.height(12.dp))
        Text(
            text = formatTimer(state.elapsedSec),
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (state.marks.isNotEmpty()) {
            Text(
                stringResource(R.string.recorder_marks_count, state.marks.size),
                style = MaterialTheme.typography.bodySmall,
                color = ProtokolTheme.colors.textSecondary,
            )
        }
        TextButton(onClick = onAttachDocument, enabled = !state.isFinishing) {
            Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                if (state.documentNames.isEmpty()) {
                    stringResource(R.string.recorder_add_document)
                } else {
                    stringResource(R.string.recorder_documents, state.documentNames.size)
                },
                style = MaterialTheme.typography.labelLarge,
            )
        }
        Spacer(Modifier.height(32.dp))
        Waveform(
            amplitudes = state.amplitudes,
            color = if (state.isPaused) ProtokolTheme.colors.line else MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .padding(horizontal = Dimens.ScreenPadding),
        )
        state.error?.let {
            Text(
                it.asString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 12.dp),
            )
        }

        Spacer(Modifier.weight(1.3f))

        // Управление: Метка / Завершить / Пауза
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 28.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ControlButton(
                icon = Icons.Rounded.Flag,
                label = stringResource(R.string.recorder_mark),
                onClick = onMark,
                enabled = !state.isPaused,
            )
            ControlButton(
                icon = Icons.Rounded.Stop,
                label = stringResource(R.string.recorder_finish),
                onClick = onFinish,
                size = 80.dp,
                containerColor = recording,
                contentColor = Color.White,
                enabled = !state.isFinishing,
            )
            ControlButton(
                icon = if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                label = stringResource(if (state.isPaused) R.string.recorder_resume else R.string.recorder_pause),
                onClick = onTogglePause,
            )
        }
    }
}

@Composable
private fun RecordingIndicator(isPaused: Boolean, isStopped: Boolean = false) {
    val still = isPaused || isStopped
    val transition = rememberInfiniteTransition(label = "blink")
    val blink by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "blink",
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .alpha(if (still) 1f else blink)
                .background(
                    if (still) ProtokolTheme.colors.textSecondary else ProtokolTheme.colors.recording,
                    CircleShape,
                ),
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
            style = MaterialTheme.typography.labelLarge,
            color = ProtokolTheme.colors.textSecondary,
        )
    }
}

/** Столбики амплитуды, симметричные относительно центра. */
@Composable
private fun Waveform(amplitudes: List<Float>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        if (amplitudes.isEmpty()) return@Canvas
        val gap = 3.dp.toPx()
        val barWidth = ((size.width - gap * (amplitudes.size - 1)) / amplitudes.size).coerceAtLeast(1f)
        val centerY = size.height / 2
        amplitudes.forEachIndexed { i, amp ->
            val h = (size.height * amp).coerceAtLeast(barWidth)
            drawRoundRect(
                color = color.copy(alpha = 0.35f + 0.65f * (i + 1) / amplitudes.size),
                topLeft = Offset(i * (barWidth + gap), centerY - h / 2),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2),
            )
        }
    }
}

@Composable
private fun ControlButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    size: Dp = 60.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
) {
    val border = if (containerColor == MaterialTheme.colorScheme.surface) BorderStroke(1.dp, ProtokolTheme.colors.line) else null
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(size)
                .alpha(if (enabled) 1f else 0.5f)
                .clip(CircleShape)
                .background(containerColor)
                .then(if (border != null) Modifier.border(border, CircleShape) else Modifier)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(size * 0.42f))
        }
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = ProtokolTheme.colors.textSecondary)
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun RecorderPreview() {
    ProtokolTheme {
        RecorderContent(
            state = RecorderUiState(
                title = "Планёрка отдела продаж",
                elapsedMs = 754_000,
                marks = listOf(1000, 2000),
                amplitudes = List(48) { ((it * 37) % 100) / 100f },
            ),
            onAttachDocument = {}, onClose = {}, onTitleChange = {}, onMark = {}, onFinish = {}, onTogglePause = {},
        )
    }
}

private const val INTRO_HINT_MS = 90_000L

/** «Попросите каждого представиться» — так расшифровка и задачи сразу получат имена, а не «Спикер 1». */
@Composable
private fun IntroHint(onClose: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(ProtokolTheme.colors.surfaceSoft, MaterialTheme.shapes.medium)
            .padding(start = 14.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Rounded.RecordVoiceOver,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Column(
            Modifier
                .weight(1f)
                .padding(start = 12.dp),
        ) {
            Text(stringResource(R.string.recorder_intro_title), style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(R.string.recorder_intro_text),
                style = MaterialTheme.typography.bodySmall,
                color = ProtokolTheme.colors.textSecondary,
            )
        }
        IconButton(onClick = onClose) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close), modifier = Modifier.size(18.dp))
        }
    }
}
