package ru.protokol.app.feature.processing

import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import androidx.compose.material.icons.rounded.Check
import ru.protokol.app.core.designsystem.component.TagTone
import ru.protokol.app.core.designsystem.component.PTag
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.ButtonKind
import ru.protokol.app.core.designsystem.component.CardTone
import ru.protokol.app.core.designsystem.component.CheckCircle
import ru.protokol.app.core.designsystem.component.HeaderIconButton
import ru.protokol.app.core.designsystem.component.ListRow
import ru.protokol.app.core.designsystem.component.MicGlyph
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.component.PCard
import ru.protokol.app.core.designsystem.component.RowDivider
import ru.protokol.app.core.designsystem.component.SectionLabel
import ru.protokol.app.core.designsystem.formatDuration
import ru.protokol.app.core.ui.asString

@Composable
fun ProcessingScreen(
    onClose: () -> Unit,
    onDone: (meetingId: String) -> Unit,
    onRecordAgain: () -> Unit,
    viewModel: ProcessingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.isDone) {
        if (state.isDone) {
            viewModel.onNavigated()
            onDone(viewModel.meetingId)
        }
    }
    LaunchedEffect(state.isDeleted) {
        if (state.isDeleted) onClose()
    }
    state.error?.let { error ->
        val text = error.asString()
        LaunchedEffect(error) {
            Toast.makeText(context, text, Toast.LENGTH_LONG).show()
            viewModel.onErrorShown()
        }
    }

    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_meeting_title)) },
            text = { Text(stringResource(R.string.delete_meeting_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.onDelete()
                }) { Text(stringResource(R.string.action_delete), color = ProtokolTheme.colors.danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    var confirmStop by rememberSaveable { mutableStateOf(false) }
    if (confirmStop) {
        AlertDialog(
            onDismissRequest = { confirmStop = false },
            title = { Text(stringResource(R.string.processing_stop_title)) },
            text = { Text(stringResource(R.string.processing_stop_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmStop = false
                    viewModel.onCancelProcessing()
                }) { Text(stringResource(R.string.processing_stop_confirm), color = ProtokolTheme.colors.danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmStop = false }) { Text(stringResource(R.string.processing_stop_continue)) }
            },
        )
    }

    if (state.failure != null) {
        FailedContent(
            state = state,
            onBack = onClose,
            onRecordAgain = onRecordAgain,
            onDelete = { confirmDelete = true },
        )
    } else {
        ProcessingContent(state = state, onClose = onClose, onStop = { confirmStop = true })
    }
}

/** Шапка экрана: назад, «ОБРАБОТКА» по центру, справа необязательный крестик. */
@Composable
private fun Header(onBack: () -> Unit, onClose: (() -> Unit)?) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = Dimens.ScreenPadding, end = Dimens.ScreenPadding, top = 16.dp),
    ) {
        HeaderIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.action_back),
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        Text(
            stringResource(R.string.processing_header).uppercase(),
            style = ProtokolType.label,
            color = ProtokolTheme.colors.textMuted,
            modifier = Modifier.align(Alignment.Center),
        )
        if (onClose != null) {
            HeaderIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.action_close),
                onClick = onClose,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

@Composable
private fun ProcessingContent(state: ProcessingUiState, onClose: () -> Unit, onStop: () -> Unit) {
    val c = ProtokolTheme.colors
    val progress by animateFloatAsState(state.progress, label = "progress")
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Header(onBack = onClose, onClose = onClose)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenPadding)
                .padding(top = 24.dp, bottom = Dimens.TabBarClearance),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Круговой прогресс 140 с процентом Playfair
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(140.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 6.dp.toPx()
                    val inset = stroke / 2
                    val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
                    drawArc(c.field, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                    drawArc(c.accent, -90f, 360f * progress, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                }
                Text(stringResource(R.string.percent, (progress * 100).toInt()), style = ProtokolType.display, color = c.ink)
            }
            Spacer(Modifier.height(28.dp))
            Text(stringResource(R.string.processing_preparing), style = ProtokolType.titleS, color = c.ink)
            Spacer(Modifier.height(4.dp))
            Text(
                if (state.meetingTitle.isBlank()) {
                    stringResource(R.string.processing_eta_short)
                } else {
                    stringResource(R.string.processing_eta, state.meetingTitle)
                },
                style = ProtokolType.caption,
                color = c.textMuted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))

            // Этапы
            PCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                ProcessingStage.entries.forEachIndexed { index, stage ->
                    if (index > 0) RowDivider()
                    StageRow(
                        number = index + 1,
                        label = stringResource(stage.labelRes),
                        state = state.stateOf(stage),
                        // Подробности — только то, что действительно знаем: длительность записи.
                        detail = if (stage == ProcessingStage.UPLOAD && state.durationSec > 0) formatDuration(state.durationSec) else null,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            PCard(tone = CardTone.AccentSoft, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Notifications, contentDescription = null, tint = c.accent, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    val bold = stringResource(R.string.processing_can_close_bold)
                    val rest = stringResource(R.string.processing_can_close_text)
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(bold) }
                            append(" ")
                            append(rest)
                        },
                        style = ProtokolType.body,
                        color = c.ink,
                    )
                }
            }

            // Пока протокол не готов, обработку можно остановить (например, выбрали не тот файл).
            if (!state.isDone && state.currentStage < ProcessingStage.entries.size) {
                Spacer(Modifier.height(12.dp))
                PButton(
                    text = stringResource(R.string.processing_stop),
                    onClick = onStop,
                    kind = ButtonKind.Text,
                    icon = Icons.Rounded.StopCircle,
                    loading = state.isCancelling,
                )
            }
        }
    }
}

@Composable
private fun StageRow(number: Int, label: String, state: StageState, detail: String?) {
    val c = ProtokolTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
            when (state) {
                StageState.DONE -> CheckCircle(checked = true, size = 28.dp)
                StageState.ACTIVE -> CircularProgressIndicator(
                    modifier = Modifier.size(26.dp),
                    color = c.accent,
                    trackColor = c.border,
                    strokeWidth = 2.5.dp,
                    strokeCap = StrokeCap.Round,
                )
                StageState.PENDING -> Box(
                    Modifier
                        .size(28.dp)
                        .border(1.5.dp, c.border, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(number.toString(), style = ProtokolType.tag, color = c.textSubtle)
                }
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                label,
                style = ProtokolType.bodyStrong.copy(fontSize = ProtokolType.subheading.fontSize),
                color = if (state == StageState.PENDING) c.textSubtle else c.ink,
            )
            when (state) {
                StageState.DONE -> Text(detail ?: stringResource(R.string.stage_done), style = ProtokolType.caption, color = c.textMuted)
                StageState.ACTIVE -> Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = c.accent, fontWeight = FontWeight.SemiBold)) {
                            append(stringResource(R.string.stage_in_progress))
                        }
                        if (detail != null) append(" · $detail")
                    },
                    style = ProtokolType.caption,
                    color = c.textMuted,
                )
                StageState.PENDING -> Text(stringResource(R.string.stage_waiting), style = ProtokolType.caption, color = c.textSubtle)
            }
        }
    }
}

/** Ошибка распознавания: перечёркнутый микрофон, возможные причины, «Записать заново» и «Удалить запись». */
@Composable
private fun FailedContent(
    state: ProcessingUiState,
    onBack: () -> Unit,
    onRecordAgain: () -> Unit,
    onDelete: () -> Unit,
) {
    val c = ProtokolTheme.colors
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Header(onBack = onBack, onClose = null)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenPadding)
                .padding(top = 20.dp, bottom = Dimens.TabBarClearance),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(104.dp)
                    .background(c.dangerSoft, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(84.dp)
                        .background(c.danger, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    MicGlyph(Modifier.size(68.dp), recording = true)
                    // Перечёркивание
                    Canvas(Modifier.size(84.dp)) {
                        val w = size.width
                        drawLine(c.danger, Offset(w * 0.28f, w * 0.24f), Offset(w * 0.76f, w * 0.72f), strokeWidth = 7.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(Color.White, Offset(w * 0.28f, w * 0.24f), Offset(w * 0.76f, w * 0.72f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(stringResource(R.string.failed_title), style = ProtokolType.titleS, color = c.ink, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            val title = state.meetingTitle.ifBlank { stringResource(R.string.recorder_default_title) }
            Text(
                if (state.durationSec > 0) {
                    stringResource(R.string.failed_subtitle, title, "%d:%02d".format(state.durationSec / 60, state.durationSec % 60))
                } else {
                    "«$title»"
                },
                style = ProtokolType.caption,
                color = c.textMuted,
                textAlign = TextAlign.Center,
            )
            if (state.minutesRefunded) {
                Spacer(Modifier.height(10.dp))
                PTag(
                    stringResource(R.string.processing_minutes_refunded),
                    tone = TagTone.Success,
                    icon = Icons.Rounded.Check,
                )
            }
            // Причина с сервера или от загрузки файла — если есть.
            state.failure?.takeIf { it.isNotBlank() }?.let { reason ->
                Spacer(Modifier.height(4.dp))
                Text(reason, style = ProtokolType.caption, color = c.danger, textAlign = TextAlign.Center)
            }

            Spacer(Modifier.height(24.dp))
            SectionLabel(stringResource(R.string.failed_reasons))
            Spacer(Modifier.height(12.dp))
            PCard(contentPadding = PaddingValues(vertical = 2.dp)) {
                ListRow(stringResource(R.string.failed_short_title), icon = Icons.Outlined.Schedule, subtitle = stringResource(R.string.failed_short_text), chevron = false)
                RowDivider()
                ListRow(stringResource(R.string.failed_quiet_title), icon = Icons.AutoMirrored.Outlined.VolumeOff, subtitle = stringResource(R.string.failed_quiet_text), chevron = false)
                RowDivider()
                ListRow(stringResource(R.string.failed_noise_title), icon = Icons.Outlined.MusicNote, subtitle = stringResource(R.string.failed_noise_text), chevron = false)
            }

            Spacer(Modifier.height(20.dp))
            PButton(
                text = stringResource(R.string.failed_record_again),
                onClick = onRecordAgain,
                kind = ButtonKind.Accent,
                icon = Icons.Rounded.Mic,
            )
            Spacer(Modifier.height(6.dp))
            PButton(
                text = stringResource(R.string.failed_delete),
                onClick = onDelete,
                kind = ButtonKind.Text,
                icon = Icons.Outlined.DeleteOutline,
                loading = state.isDeleting,
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun ProcessingPreview() {
    ProtokolTheme {
        ProcessingContent(ProcessingUiState("Планёрка отдела продаж", durationSec = 2520, currentStage = 2, progress = 0.68f), onClose = {}, onStop = {})
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun FailedPreview() {
    ProtokolTheme {
        FailedContent(ProcessingUiState("Новая встреча", durationSec = 6, failure = ""), onBack = {}, onRecordAgain = {}, onDelete = {})
    }
}
