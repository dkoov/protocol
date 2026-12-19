package ru.protokol.app.feature.processing

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.HeaderIconButton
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
internal fun ProcessingHeader(onBack: () -> Unit, onClose: (() -> Unit)?) {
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
