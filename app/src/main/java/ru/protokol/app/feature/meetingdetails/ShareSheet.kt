package ru.protokol.app.feature.meetingdetails

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.Radius
import ru.protokol.app.core.designsystem.component.IconBadge
import ru.protokol.app.core.designsystem.component.PToggle
import ru.protokol.app.domain.model.ExportFormat

/** Окно «Поделиться протоколом» (макет 12): текстом, Word или PDF; переключатель «Добавить расшифровку». */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShareSheet(
    exporting: ExportFormat?,
    onDismiss: () -> Unit,
    onShareText: () -> Unit,
    onExport: (ExportFormat, Boolean) -> Unit,
) {
    val c = ProtokolTheme.colors
    var withTranscript by rememberSaveable { mutableStateOf(true) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .background(c.surface2, CircleShape),
            )
        },
    ) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
            Text(
                stringResource(R.string.share_sheet_title),
                style = ProtokolType.titleS,
                color = c.ink,
                modifier = Modifier.padding(top = 18.dp, bottom = 12.dp),
            )
            ShareOption(
                Icons.Rounded.Menu, stringResource(R.string.share_as_text), stringResource(R.string.share_as_text_hint),
                loading = false, enabled = exporting == null, onClick = onShareText,
            )
            ShareOption(
                Icons.Outlined.Description, stringResource(R.string.share_as_docx), stringResource(R.string.share_as_docx_hint),
                loading = exporting == ExportFormat.DOCX, enabled = exporting == null,
                onClick = { onExport(ExportFormat.DOCX, withTranscript) },
            )
            ShareOption(
                Icons.Outlined.PictureAsPdf, stringResource(R.string.share_as_pdf), stringResource(R.string.share_as_pdf_hint),
                loading = exporting == ExportFormat.PDF, enabled = exporting == null,
                onClick = { onExport(ExportFormat.PDF, withTranscript) },
            )
            Box(
                Modifier
                    .padding(top = 6.dp, bottom = 8.dp)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(c.border),
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { withTranscript = !withTranscript }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.share_with_transcript), style = ProtokolType.bodyStrong.copy(fontSize = 16.sp), color = c.ink)
                    Text(stringResource(R.string.share_with_transcript_hint), style = ProtokolType.caption.copy(fontSize = 14.sp), color = c.textMuted)
                }
                Spacer(Modifier.width(12.dp))
                PToggle(checked = withTranscript, onCheckedChange = { withTranscript = it })
            }
        }
    }
}

/** Строка формата: иконка в сиреневом квадрате 44, название, описание и стрелка. */
@Composable
private fun ShareOption(
    icon: ImageVector,
    title: String,
    hint: String,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val c = ProtokolTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.md))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            Box(
                Modifier
                    .size(44.dp)
                    .background(c.accentSoft, RoundedCornerShape(Radius.md)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(Modifier.size(20.dp), color = c.accent, strokeWidth = 2.dp)
            }
        } else {
            IconBadge(icon, size = 44.dp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = ProtokolType.bodyStrong.copy(fontSize = 16.sp), color = c.ink)
            Text(hint, style = ProtokolType.caption.copy(fontSize = 14.sp), color = c.textMuted)
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = c.textSubtle,
            modifier = Modifier
                .padding(start = 8.dp)
                .size(24.dp),
        )
    }
}
