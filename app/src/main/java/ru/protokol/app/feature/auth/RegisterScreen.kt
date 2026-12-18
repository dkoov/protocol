package ru.protokol.app.feature.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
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
    AuthScaffold(
        selectedTab = AuthTab.REGISTER,
        onSelectTab = { if (it == AuthTab.LOGIN) onLogin() },
    ) {
        AuthPillField(state.name, onNameChange, stringResource(R.string.field_name), Icons.Outlined.Person)
        AuthPillField(
            state.email,
            onEmailChange,
            stringResource(R.string.auth_email_hint),
            Icons.Outlined.Email,
            keyboardType = KeyboardType.Email,
        )
        AuthPillField(
            state.password,
            onPasswordChange,
            stringResource(R.string.auth_password_hint),
            Icons.Outlined.Lock,
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
            isPassword = true,
        )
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
        state.error?.let { AuthError(it.asString()) }
        AuthPrimaryButton(
            text = stringResource(R.string.action_register),
            onClick = onRegister,
            enabled = state.canSubmit,
            loading = state.isLoading,
        )
    }
}

@Composable
private fun ConsentRow(checked: Boolean, onChange: (Boolean) -> Unit, text: AnnotatedString) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onChange(!checked) }
            .padding(end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onChange,
            colors = CheckboxDefaults.colors(
                checkedColor = AuthColors.Link,
                uncheckedColor = AuthColors.Icon,
                checkmarkColor = Color.White,
            ),
        )
        Text(
            text,
            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 17.sp),
            color = AuthColors.Muted,
        )
    }
}

@Preview(showBackground = true, heightDp = 960)
@Composable
private fun RegisterPreview() {
    RegisterContent(RegisterUiState(name = "Анна"), {}, {}, {}, {}, {}, {}, {})
}
