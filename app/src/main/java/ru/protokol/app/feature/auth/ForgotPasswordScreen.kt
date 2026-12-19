package ru.protokol.app.feature.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.ButtonKind
import ru.protokol.app.core.designsystem.component.HeaderIconButton
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.component.PTextField
import ru.protokol.app.core.ui.asString

/** «Забыли пароль?»: шаг 1 - почта, шаг 2 - код из письма и новый пароль. */
@Composable
fun ForgotPasswordScreen(
    onDone: () -> Unit,
    onBack: () -> Unit,
    viewModel: ForgotPasswordViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.isDone) {
        if (state.isDone) {
            viewModel.onNavigated()
            onDone()
        }
    }
    // На шаге 2 «назад» возвращает к вводу почты, а не уводит с экрана.
    BackHandler(enabled = state.codeSent) { viewModel.onEditEmail() }
    val c = ProtokolTheme.colors
    AuthFrame(
        header = {
            HeaderIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                onClick = { if (state.codeSent) viewModel.onEditEmail() else onBack() },
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 16.dp),
            )
        },
    ) {
        AuthStepper(step = if (state.codeSent) 2 else 1)
        Text(
            stringResource(R.string.auth_step_of, if (state.codeSent) 2 else 1).uppercase(),
            style = ProtokolType.label,
            color = c.textMuted,
            modifier = Modifier.padding(top = 8.dp),
        )
        Spacer(Modifier.height(24.dp))
        Text(
            stringResource(if (state.codeSent) R.string.reset_title else R.string.auth_forgot_title),
            style = ProtokolType.title.copy(fontSize = 38.sp, lineHeight = 46.sp),
            color = c.ink,
        )
        Spacer(Modifier.height(6.dp))
        AuthSubtitle(
            if (state.codeSent) stringResource(R.string.auth_code_sent_to, state.email.trim()) else stringResource(R.string.auth_forgot_subtitle),
        )
        Spacer(Modifier.height(24.dp))
        if (!state.codeSent) {
            PTextField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = stringResource(R.string.auth_email_hint),
                placeholder = stringResource(R.string.auth_email_placeholder),
                leadingIcon = Icons.Outlined.Email,
                error = state.error?.asString(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
            )
            Spacer(Modifier.height(24.dp))
            PButton(text = stringResource(R.string.auth_send_code), onClick = viewModel::onSubmit, loading = state.isLoading)
            PButton(
                text = stringResource(R.string.auth_remembered),
                onClick = onBack,
                kind = ButtonKind.Text,
                modifier = Modifier.padding(top = 0.dp),
            )
        } else {
            Text(stringResource(R.string.auth_code_label), style = ProtokolType.captionStrong, color = c.textMuted, modifier = Modifier.padding(bottom = 8.dp))
            AuthCodeInput(code = state.code, onCodeChange = viewModel::onCodeChange, isError = state.error != null && state.code.length != CODE_LENGTH, autoFocus = true)
            AuthResendLine(state.resendInSec, viewModel::onResend)
            Spacer(Modifier.height(16.dp))
            PTextField(
                value = state.newPassword,
                onValueChange = viewModel::onPasswordChange,
                label = stringResource(R.string.field_new_password),
                placeholder = stringResource(R.string.auth_password_rule),
                leadingIcon = Icons.Outlined.Lock,
                isPassword = true,
                error = state.error?.asString(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            )
            Spacer(Modifier.height(24.dp))
            PButton(text = stringResource(R.string.action_save_password), onClick = viewModel::onSubmit, loading = state.isLoading)
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** «Отправить код ещё раз через 0:42»; по окончании таймера - нажимаемая ссылка. */
@Composable
internal fun AuthResendLine(resendInSec: Int, onResend: () -> Unit) {
    val c = ProtokolTheme.colors
    if (resendInSec > 0) {
        Text(
            stringResource(R.string.auth_resend_in, formatResend(resendInSec)),
            style = ProtokolType.caption.copy(fontSize = 14.sp),
            color = c.textMuted,
            modifier = Modifier.padding(top = 12.dp),
        )
    } else {
        Text(
            stringResource(R.string.resend_code),
            style = ProtokolType.captionStrong.copy(fontSize = 14.sp),
            color = c.ink,
            modifier = Modifier.padding(top = 12.dp).clickable(onClick = onResend),
        )
    }
}
