package ru.protokol.app.feature.auth

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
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
    AuthScaffold(
        selectedTab = AuthTab.LOGIN,
        onSelectTab = { if (it == AuthTab.REGISTER) onCreateAccount() },
    ) {
        AuthPillField(
            value = state.email,
            onValueChange = onEmailChange,
            placeholder = stringResource(R.string.auth_email_hint),
            icon = Icons.Outlined.Email,
            keyboardType = KeyboardType.Email,
        )
        AuthPillField(
            value = state.password,
            onValueChange = onPasswordChange,
            placeholder = stringResource(R.string.field_password),
            icon = Icons.Outlined.Lock,
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
            isPassword = true,
        )
        // «Забыли пароль?» - по центру и тонким шрифтом, как на макете.
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                stringResource(R.string.forgot_password),
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
                color = AuthColors.Link,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onForgotPassword)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        state.error?.let { AuthError(it.asString()) }
        AuthPrimaryButton(
            text = stringResource(R.string.action_login),
            onClick = onLogin,
            enabled = true,
            loading = state.isLoading,
        )
        if (state.providers.yandex) {
            AuthOrDivider()
            AuthYandexButton(onClick = { onExternalLogin("yandex") })
            // Через Яндекс аккаунт создаётся без формы регистрации, поэтому условия - прямо под кнопкой.
            Text(
                authLinkedText(
                    listOf(
                        stringResource(R.string.login_yandex_note_start) to null,
                        stringResource(R.string.login_yandex_note_terms) to LegalLinks.terms,
                        stringResource(R.string.login_yandex_note_middle) to null,
                        stringResource(R.string.login_yandex_note_privacy) to LegalLinks.privacy,
                    ),
                ),
                style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Medium, lineHeight = 15.sp),
                color = androidx.compose.ui.graphics.Color(0xFF5A6799),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun LoginPreview() {
    LoginContent(LoginUiState(providers = LoginProviders(yandex = true)), {}, {}, {}, {})
}
