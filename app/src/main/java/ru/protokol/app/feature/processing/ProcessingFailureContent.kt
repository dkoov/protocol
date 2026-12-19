package ru.protokol.app.feature.processing

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.ButtonKind
import ru.protokol.app.core.designsystem.component.ListRow
import ru.protokol.app.core.designsystem.component.MicGlyph
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.component.PCard
import ru.protokol.app.core.designsystem.component.PTag
import ru.protokol.app.core.designsystem.component.RowDivider
import ru.protokol.app.core.designsystem.component.SectionLabel
import ru.protokol.app.core.designsystem.component.TagTone

/** Ошибка распознавания: перечёркнутый микрофон, возможные причины, «Записать заново» и «Удалить запись». */
@Composable
internal fun FailedContent(
    state: ProcessingUiState,
    onBack: () -> Unit,
    onRecordAgain: () -> Unit,
    onDelete: () -> Unit,
) {
    val c = ProtokolTheme.colors
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        ProcessingHeader(onBack = onBack, onClose = null)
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
private fun FailedPreview() {
    ProtokolTheme {
        FailedContent(ProcessingUiState("Новая встреча", durationSec = 6, failure = ""), onBack = {}, onRecordAgain = {}, onDelete = {})
    }
}
