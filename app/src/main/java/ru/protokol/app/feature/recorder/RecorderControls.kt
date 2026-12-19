package ru.protokol.app.feature.recorder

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.ButtonKind
import ru.protokol.app.core.designsystem.component.CardTone
import ru.protokol.app.core.designsystem.component.MicButton
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.component.PCard
import ru.protokol.app.core.designsystem.component.PTag
import ru.protokol.app.core.designsystem.formatTimecode

/** Красный микрофон 120 на розовом круге 220; круг «дышит» в такт громкости. Тап — пауза/продолжить. */
@Composable
internal fun MicHalo(level: Float, active: Boolean, onClick: () -> Unit, idle: Boolean = false) {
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
internal fun RecordingIndicator(isPaused: Boolean, isStopped: Boolean, isIdle: Boolean = false) {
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
internal fun ControlButton(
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

/** «Пусть каждый представится» — так расшифровка и задачи сразу получат имена, а не «Спикер 1». */
@Composable
internal fun IntroHint(onClose: () -> Unit, modifier: Modifier = Modifier) {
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

@Composable
internal fun RecordingActions(
    state: RecorderUiState,
    onMark: () -> Unit,
    onFinish: () -> Unit,
    onTogglePause: () -> Unit,
) {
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
            enabled = state.canFinish,
        )
        ControlButton(
            icon = if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
            label = stringResource(if (state.isPaused) R.string.recorder_resume else R.string.recorder_pause),
            onClick = onTogglePause,
            enabled = state.isRecording,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RecordingMarks(marks: List<Long>) {
    if (marks.isNotEmpty()) {
        Spacer(Modifier.height(20.dp))
        FlowRow(
            modifier = Modifier.padding(horizontal = Dimens.ScreenPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            marks.forEach { mark ->
                PTag(
                    text = stringResource(R.string.recorder_mark_tag, formatTimecode(mark)),
                    icon = Icons.Outlined.Flag,
                )
            }
        }
    }
}

@Composable
internal fun RecordingDocuments(
    state: RecorderUiState,
    onAttachDocument: () -> Unit,
    onCancelRecording: () -> Unit,
) {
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
        if (state.hasRecording) {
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
