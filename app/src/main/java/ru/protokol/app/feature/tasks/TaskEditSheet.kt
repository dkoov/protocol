package ru.protokol.app.feature.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.ButtonKind
import ru.protokol.app.core.designsystem.component.IconBadge
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.component.PTextField
import ru.protokol.app.domain.model.Task
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Окно правки задачи: текст, ответственный и срок. Срок можно поменять в календаре или убрать совсем.
 * [onSave] получает новый текст, ответственного и срок (null — без срока).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TaskEditSheet(
    task: Task,
    onDismiss: () -> Unit,
    onSave: (title: String, assignee: String, dueDate: LocalDate?) -> Unit,
) {
    val c = ProtokolTheme.colors
    var title by rememberSaveable(task.id) { mutableStateOf(task.title) }
    var assignee by rememberSaveable(task.id) { mutableStateOf(task.assignee) }
    var due by rememberSaveable(task.id) { mutableStateOf(task.dueDate?.toString()) }
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    val dueDate = due?.let(LocalDate::parse)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
        ) {
            Text(stringResource(R.string.task_edit_title), style = ProtokolType.titleS, color = c.ink)
            Spacer(Modifier.height(16.dp))
            PTextField(
                value = title,
                onValueChange = { title = it.take(500) },
                label = stringResource(R.string.task_edit_text),
                singleLine = false,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            Spacer(Modifier.height(14.dp))
            PTextField(
                value = assignee,
                onValueChange = { assignee = it.take(100) },
                label = stringResource(R.string.task_edit_assignee),
                placeholder = stringResource(R.string.task_edit_assignee_hint),
                leadingIcon = Icons.Outlined.Person,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            )
            Spacer(Modifier.height(14.dp))
            Text(stringResource(R.string.task_edit_due), style = ProtokolType.captionStrong, color = c.textMuted)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconBadge(Icons.Outlined.CalendarToday, size = 40.dp)
                Spacer(Modifier.width(4.dp))
                Text(
                    dueDate?.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ru")))
                        ?: stringResource(R.string.task_edit_no_due),
                    style = ProtokolType.bodyStrong,
                    color = if (dueDate == null) c.textMuted else c.ink,
                    modifier = Modifier.weight(1f),
                )
                PButton(
                    text = stringResource(if (dueDate == null) R.string.task_edit_set_due else R.string.task_edit_change_due),
                    onClick = { pickingDate = true },
                    kind = ButtonKind.Secondary,
                    small = true,
                )
            }
            if (dueDate != null) {
                PButton(
                    text = stringResource(R.string.task_edit_clear_due),
                    onClick = { due = null },
                    kind = ButtonKind.Text,
                    icon = Icons.Outlined.Close,
                    small = true,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Spacer(Modifier.height(20.dp))
            PButton(
                text = stringResource(R.string.action_save),
                onClick = { onSave(title.trim(), assignee.trim(), dueDate) },
                enabled = title.isNotBlank(),
            )
        }
    }

    if (pickingDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (dueDate ?: LocalDate.now()).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        due = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    }
                    pickingDate = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pickingDate = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        ) {
            DatePicker(state = state)
        }
    }
}
