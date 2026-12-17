package ru.protokol.app.feature.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.component.PrimaryButton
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
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = Dimens.ScreenPadding),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.padding(top = 8.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.verify_title), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.verify_subtitle, state.email),
            style = MaterialTheme.typography.bodyMedium,
            color = ProtokolTheme.colors.textSecondary,
        )
        Spacer(Modifier.height(24.dp))
        AuthTextField(
            value = state.code,
            onValueChange = viewModel::onCodeChange,
            label = stringResource(R.string.field_code),
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Done,
        )
        state.error?.let {
            Text(
                it.asString(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            text = stringResource(R.string.action_confirm),
            onClick = viewModel::onConfirm,
            enabled = state.code.length == CODE_LENGTH,
            loading = state.isLoading,
        )
        TextButton(onClick = viewModel::onResend, enabled = state.resendInSec == 0) {
            Text(
                if (state.resendInSec > 0) {
                    stringResource(R.string.resend_code_in, state.resendInSec)
                } else {
                    stringResource(R.string.resend_code)
                },
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
