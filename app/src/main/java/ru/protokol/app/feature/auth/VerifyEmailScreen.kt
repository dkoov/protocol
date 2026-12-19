package ru.protokol.app.feature.auth

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.HeaderIconButton
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.ui.asString

/** Ввод 6-значного кода из письма после регистрации (или при входе с неподтверждённой почтой). */
@Composable
fun VerifyEmailScreen(
    onVerified: () -> Unit,
    onBack: () -> Unit,
    viewModel: VerifyEmailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.isDone) {
        if (state.isDone) {
            viewModel.onNavigated()
            onVerified()
        }
    }
    val c = ProtokolTheme.colors
    AuthFrame(
        header = {
            HeaderIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                onClick = onBack,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 16.dp),
            )
        },
    ) {
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.verify_title),
            style = ProtokolType.title.copy(fontSize = 38.sp, lineHeight = 46.sp),
            color = c.ink,
        )
        Spacer(Modifier.height(6.dp))
        AuthSubtitle(stringResource(R.string.verify_subtitle, state.email))
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.auth_code_label), style = ProtokolType.captionStrong, color = c.textMuted, modifier = Modifier.padding(bottom = 8.dp))
        AuthCodeInput(code = state.code, onCodeChange = viewModel::onCodeChange, isError = state.error != null, autoFocus = true)
        state.error?.let { AuthFieldError(it.asString(), Modifier.padding(top = 8.dp)) }
        AuthResendLine(state.resendInSec, viewModel::onResend)
        Spacer(Modifier.height(24.dp))
        PButton(
            text = stringResource(R.string.action_confirm),
            onClick = viewModel::onConfirm,
            enabled = state.code.length == CODE_LENGTH,
            loading = state.isLoading,
        )
        Spacer(Modifier.height(16.dp))
    }
}
