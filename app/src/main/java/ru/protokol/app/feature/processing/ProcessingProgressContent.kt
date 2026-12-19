package ru.protokol.app.feature.processing

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.ButtonKind
import ru.protokol.app.core.designsystem.component.CardTone
import ru.protokol.app.core.designsystem.component.CheckCircle
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.component.PCard
import ru.protokol.app.core.designsystem.component.RowDivider
import ru.protokol.app.core.designsystem.formatDuration

@Composable
internal fun ProcessingContent(state: ProcessingUiState, onClose: () -> Unit, onStop: () -> Unit) {
    val c = ProtokolTheme.colors
    val progress by animateFloatAsState(state.progress, label = "progress")
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        ProcessingHeader(onBack = onClose, onClose = onClose)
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

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun ProcessingPreview() {
    ProtokolTheme {
        ProcessingContent(ProcessingUiState("Планёрка отдела продаж", durationSec = 2520, currentStage = 2, progress = 0.68f), onClose = {}, onStop = {})
    }
}
