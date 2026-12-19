package ru.protokol.app.feature.auth

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.AppIcon
import ru.protokol.app.core.designsystem.component.ButtonKind
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.component.PTextField
import ru.protokol.app.core.ui.LegalLinks
import ru.protokol.app.core.ui.asString
import ru.protokol.app.domain.model.LoginProviders

@Composable
fun LoginScreen(
    onLoggedIn: () -> Unit,
    onCreateAccount: () -> Unit,
    onVerifyEmail: (email: String) -> Unit,
    onForgotPassword: (email: String) -> Unit,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.isLoggedIn, state.verifyEmail) {
        when {
            state.isLoggedIn -> {
                viewModel.onNavigated()
                onLoggedIn()
            }
            state.verifyEmail != null -> {
                val email = state.verifyEmail.orEmpty()
                viewModel.onNavigated()
                onVerifyEmail(email)
            }
        }
    }

    LoginContent(
        state = state,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onLogin = viewModel::onLogin,
        onCreateAccount = onCreateAccount,
        onForgotPassword = { onForgotPassword(state.email.trim()) },
        onExternalLogin = { provider ->
            // Вход идёт в браузере, назад в приложение вернёт ссылка protokol://auth?code=…
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(viewModel.externalLoginUrl(provider))))
        },
    )
}

@Composable
private fun LoginContent(
    state: LoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLogin: () -> Unit,
    onCreateAccount: () -> Unit,
    onForgotPassword: () -> Unit = {},
    onExternalLogin: (String) -> Unit = {},
) {
    val c = ProtokolTheme.colors
    AuthFrame(
        footer = {
            Text(
                authLinkedText(
                    listOf(
                        stringResource(R.string.auth_footer_start) to null,
                        stringResource(R.string.auth_footer_terms) to LegalLinks.terms,
                        stringResource(R.string.auth_footer_middle) to null,
                        stringResource(R.string.auth_footer_privacy) to LegalLinks.privacy,
                    ),
                ),
                style = ProtokolType.caption.copy(fontSize = 14.sp, lineHeight = 16.sp),
                color = c.textMuted,
                textAlign = TextAlign.Center,
            )
        },
    ) {
        Spacer(Modifier.height(40.dp))
        AppIcon(Modifier.align(Alignment.CenterHorizontally), size = 92.dp)
        Spacer(Modifier.height(20.dp))
        Text(
            stringResource(R.string.app_name),
            style = ProtokolType.title.copy(fontSize = 40.sp, lineHeight = 48.sp),
            color = c.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        AuthSubtitle(stringResource(R.string.auth_slogan), Modifier.fillMaxWidth(), center = true)
        Spacer(Modifier.height(36.dp))
        PTextField(
            value = state.email,
            onValueChange = onEmailChange,
            label = stringResource(R.string.field_email),
            placeholder = stringResource(R.string.auth_email_placeholder),
            leadingIcon = Icons.Outlined.Email,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )
        Spacer(Modifier.height(16.dp))
        // Ошибка входа показывается в поле пароля.
        PTextField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.field_password),
            placeholder = stringResource(R.string.auth_password_placeholder),
            leadingIcon = Icons.Outlined.Lock,
            isPassword = true,
            error = state.error?.asString(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        )
        Text(
            stringResource(R.string.forgot_password),
            style = ProtokolType.captionStrong,
            color = c.ink,
            modifier = Modifier
                .align(Alignment.End)
                .padding(top = 12.dp)
                .clickable(onClick = onForgotPassword),
        )
        Spacer(Modifier.height(24.dp))
        PButton(text = stringResource(R.string.action_login), onClick = onLogin, loading = state.isLoading)
        if (state.providers.yandex) {
            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(1.dp).background(c.border))
                Text(
                    stringResource(R.string.login_or),
                    style = ProtokolType.caption,
                    color = c.textMuted,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Box(Modifier.weight(1f).height(1.dp).background(c.border))
            }
            PButton(
                text = stringResource(R.string.login_with_yandex),
                onClick = { onExternalLogin("yandex") },
                kind = ButtonKind.Secondary,
                leading = {
                    Box(Modifier.size(26.dp).background(Color(0xFFFC3F1D), CircleShape), contentAlignment = Alignment.Center) {
                        Text("Я", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 15.sp)
                    }
                },
            )
        }
        Row(Modifier.align(Alignment.CenterHorizontally).padding(top = 16.dp).clickable(onClick = onCreateAccount)) {
            Text(stringResource(R.string.auth_no_account), style = ProtokolType.body, color = c.textMuted)
            Text(stringResource(R.string.auth_create), style = ProtokolType.bodyStrong, color = c.ink)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun LoginPreview() {
    LoginContent(LoginUiState(providers = LoginProviders(yandex = true)), {}, {}, {}, {})
}
