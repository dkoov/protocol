package ru.protokol.app.core.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.protokol.app.R

/**
 * «Начать обработку?» — перед тем как отправить запись ИИ. Минуты списываются только после «Начать».
 * Используется после выбора файла на главной и после «Завершить» на экране записи.
 */
@Composable
fun ConfirmProcessingDialog(
    title: String,
    durationMs: Long,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val seconds = (durationMs / 1000).toInt()
    val minutes = (seconds + 59) / 60
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.confirm_processing_title)) },
        text = { Text(stringResource(R.string.confirm_processing_text, title, "%d:%02d".format(seconds / 60, seconds % 60), minutes)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.confirm_processing_start)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(dismissText) }
        },
    )
}
