package ru.protokol.app.feature.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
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
import ru.protokol.app.core.designsystem.component.HeaderIconButton
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.component.PCheckbox
import ru.protokol.app.core.designsystem.component.PTextField
import ru.protokol.app.core.ui.LegalLinks
import ru.protokol.app.core.ui.asString

@Composable
fun RegisterScreen(
    onRegistered: () -> Unit,
    onVerifyEmail: (email: String) -> Unit,
    onBack: () -> Unit,
    viewModel: RegisterViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isRegistered, state.verifyEmail) {
        when {
            state.isRegistered -> {
                viewModel.onNavigated()
                onRegistered()
            }
            state.verifyEmail != null -> {
                val email = state.verifyEmail.orEmpty()
                viewModel.onNavigated()
                onVerifyEmail(email)
            }
        }
    }

    RegisterContent(
        state = state,
        onNameChange = viewModel::onNameChange,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onConsentChange = viewModel::onConsentChange,
        onTermsChange = viewModel::onTermsChange,
        onRegister = viewModel::onRegister,
        onLogin = onBack,
    )
}

@Composable
private fun RegisterContent(
    state: RegisterUiState,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConsentChange: (Boolean) -> Unit,
    onTermsChange: (Boolean) -> Unit,
    onRegister: () -> Unit,
    onLogin: () -> Unit,
) {
    val c = ProtokolTheme.colors
    AuthFrame(
        header = {
            Box(Modifier.fillMaxWidth().height(116.dp)) {
                HeaderIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onLogin,
                    modifier = Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 16.dp),
                )
                AppIcon(Modifier.align(Alignment.TopCenter).padding(top = 44.dp), size = 72.dp)
            }
        },
        footer = {
            Row(Modifier.clickable(onClick = onLogin)) {
                Text(stringResource(R.string.auth_have_account), style = ProtokolType.body, color = c.textMuted)
                Text(stringResource(R.string.auth_sign_in), style = ProtokolType.bodyStrong, color = c.ink)
            }
        },
    ) {
        Spacer(Modifier.height(18.dp))
        Text(
            stringResource(R.string.register_title),
            style = ProtokolType.title.copy(fontSize = 40.sp, lineHeight = 48.sp),
            color = c.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        AuthSubtitle(stringResource(R.string.auth_register_subtitle), Modifier.fillMaxWidth(), center = true)
        Spacer(Modifier.height(24.dp))
        PTextField(
            value = state.name,
            onValueChange = onNameChange,
            label = stringResource(R.string.field_name),
            placeholder = stringResource(R.string.field_name),
            leadingIcon = Icons.Outlined.Person,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )
        Spacer(Modifier.height(16.dp))
        PTextField(
            value = state.email,
            onValueChange = onEmailChange,
            label = stringResource(R.string.auth_email_hint),
            placeholder = stringResource(R.string.auth_email_placeholder),
            leadingIcon = Icons.Outlined.Email,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )
        Spacer(Modifier.height(16.dp))
        PTextField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.field_password),
            placeholder = stringResource(R.string.auth_password_placeholder),
            leadingIcon = Icons.Outlined.Lock,
            isPassword = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            helper = {
                val ok = state.password.length >= MIN_PASSWORD_LENGTH
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (ok) c.success else c.textSubtle,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.auth_password_rule),
                        style = ProtokolType.caption,
                        color = if (ok) c.success else c.textMuted,
                    )
                }
            },
        )
        Spacer(Modifier.height(20.dp))
        // Две отдельные галочки: согласие на обработку данных по закону - отдельно от соглашения.
        ConsentRow(
            checked = state.termsAccepted,
            onChange = onTermsChange,
            text = authLinkedText(
                listOf(
                    stringResource(R.string.register_terms_start) to null,
                    stringResource(R.string.register_terms_link) to LegalLinks.terms,
                ),
            ),
        )
        Spacer(Modifier.height(16.dp))
        ConsentRow(
            checked = state.consentGiven,
            onChange = onConsentChange,
            text = authLinkedText(
                listOf(
                    stringResource(R.string.register_consent_start) to null,
                    stringResource(R.string.register_consent_link) to LegalLinks.privacy,
                ),
            ),
        )
        state.error?.let { AuthFieldError(it.asString(), Modifier.padding(top = 12.dp)) }
        Spacer(Modifier.height(24.dp))
        PButton(
            text = stringResource(R.string.action_register),
            onClick = onRegister,
            enabled = state.canSubmit,
            loading = state.isLoading,
        )
    }
}

@Composable
private fun ConsentRow(checked: Boolean, onChange: (Boolean) -> Unit, text: AnnotatedString) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        PCheckbox(checked = checked, onCheckedChange = onChange)
        Spacer(Modifier.width(14.dp))
        Text(
            text,
            style = ProtokolType.body.copy(lineHeight = 18.sp),
            color = ProtokolTheme.colors.ink,
            modifier = Modifier.weight(1f).clickable { onChange(!checked) },
        )
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun RegisterPreview() {
    RegisterContent(RegisterUiState(name = "Анна"), {}, {}, {}, {}, {}, {}, {})
}
