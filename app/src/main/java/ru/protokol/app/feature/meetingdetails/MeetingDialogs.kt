package ru.protokol.app.feature.meetingdetails

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.Radius
import ru.protokol.app.core.designsystem.component.ButtonKind
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.component.PTextField

/** Подтверждение удаления встречи. */
@Composable
internal fun DeleteMeetingDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val c = ProtokolTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = RoundedCornerShape(Radius.xxl),
        title = { Text(stringResource(R.string.delete_meeting_title), style = ProtokolType.heading, color = c.ink) },
        text = { Text(stringResource(R.string.delete_meeting_text), style = ProtokolType.body, color = c.textMuted) },
        confirmButton = {
            PButton(stringResource(R.string.action_delete), onClick = onConfirm, kind = ButtonKind.Danger, small = true)
        },
        dismissButton = {
            PButton(stringResource(R.string.action_cancel), onClick = onDismiss, kind = ButtonKind.Text, small = true)
        },
    )
}

/** Диалог с одним полем ввода: переименование спикера или встречи. */
@Composable
internal fun TextInputDialog(
    key: String,
    title: String,
    label: String,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val c = ProtokolTheme.colors
    var value by rememberSaveable(key) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = RoundedCornerShape(Radius.xxl),
        title = { Text(title, style = ProtokolType.heading, color = c.ink) },
        text = { PTextField(value = value, onValueChange = { value = it }, label = label) },
        confirmButton = {
            PButton(stringResource(R.string.action_save), onClick = { onConfirm(value) }, enabled = value.isNotBlank(), small = true)
        },
        dismissButton = {
            PButton(stringResource(R.string.action_cancel), onClick = onDismiss, kind = ButtonKind.Text, small = true)
        },
    )
}
