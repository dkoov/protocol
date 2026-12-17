package ru.protokol.app.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.content.Intent
import android.net.Uri
import ru.protokol.app.R
import ru.protokol.app.core.ui.asString
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.component.AppLogo
import ru.protokol.app.core.designsystem.component.PrimaryButton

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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.ScreenPadding),
    ) {
        Spacer(Modifier.height(56.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppLogo(size = 36.dp)
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.height(32.dp))
        Text(stringResource(R.string.login_title), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.login_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = ProtokolTheme.colors.textSecondary,
        )
        Spacer(Modifier.height(28.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AuthTextField(
                value = state.email,
                onValueChange = onEmailChange,
                label = stringResource(R.string.field_email),
                keyboardType = KeyboardType.Email,
            )
            AuthTextField(
                value = state.password,
                onValueChange = onPasswordChange,
                label = stringResource(R.string.field_password),
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
                isPassword = true,
            )
        }
        TextButton(
            onClick = onForgotPassword,
            modifier = Modifier.align(Alignment.End),
        ) {
            Text(stringResource(R.string.forgot_password), style = MaterialTheme.typography.labelLarge)
        }
        state.error?.let {
            Text(it.asString(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            text = stringResource(R.string.action_login),
            onClick = onLogin,
            loading = state.isLoading,
        )
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = onCreateAccount,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = MaterialTheme.shapes.small,
        ) {
            Text(stringResource(R.string.action_create_account), style = MaterialTheme.typography.labelLarge)
        }
        if (state.providers.vk || state.providers.yandex) {
            Spacer(Modifier.height(20.dp))
            Text(
                stringResource(R.string.login_or),
                style = MaterialTheme.typography.bodySmall,
                color = ProtokolTheme.colors.textSecondary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(12.dp))
            if (state.providers.yandex) {
                ExternalLoginButton(
                    text = stringResource(R.string.login_with_yandex),
                    color = Color(0xFF000000),
                    logo = { YandexLogo() },
                    onClick = { onExternalLogin("yandex") },
                )
                Spacer(Modifier.height(10.dp))
            }
            if (state.providers.vk) {
                ExternalLoginButton(
                    text = stringResource(R.string.login_with_vk),
                    color = Color(0xFF0077FF),
                    logo = { VkLogo() },
                    onClick = { onExternalLogin("vk") },
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ExternalLoginButton(text: String, color: Color, logo: @Composable () -> Unit, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
    ) {
        logo()
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
    }
}

/** Знак Яндекса: белая «Я» в красном круге — как на официальной кнопке «Войти с Яндекс ID». */
@Composable
private fun YandexLogo() {
    Box(
        Modifier
            .size(24.dp)
            .background(Color(0xFFFC3F1D), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "Я",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 15.sp,
        )
    }
}

/** Знак VK: белая плашка с синими буквами. */
@Composable
private fun VkLogo() {
    Box(
        Modifier
            .size(24.dp)
            .background(Color.White, RoundedCornerShape(7.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "VK",
            color = Color(0xFF0077FF),
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 11.sp,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginPreview() {
    ProtokolTheme {
        LoginContent(LoginUiState(email = "anna@example.ru"), {}, {}, {}, {})
    }
}
