package ru.protokol.app.feature.auth

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.ui.asString
import ru.protokol.app.core.ui.LegalLinks
import androidx.annotation.StringRes
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.component.PrimaryButton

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
        onBack = onBack,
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
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState()),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
        }
        Column(Modifier.padding(horizontal = Dimens.ScreenPadding)) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.register_title), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.register_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = ProtokolTheme.colors.textSecondary,
            )
            Spacer(Modifier.height(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AuthTextField(state.name, onNameChange, stringResource(R.string.field_name))
                AuthTextField(
                    state.email,
                    onEmailChange,
                    stringResource(R.string.field_email),
                    keyboardType = KeyboardType.Email,
                )
                AuthTextField(
                    state.password,
                    onPasswordChange,
                    stringResource(R.string.field_password),
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                    isPassword = true,
                )
            }
            Spacer(Modifier.height(12.dp))
            ConsentRow(
                checked = state.termsAccepted,
                onChange = onTermsChange,
                text = linkedText(R.string.register_terms_start, R.string.register_terms_link, LegalLinks.terms),
            )
            ConsentRow(
                checked = state.consentGiven,
                onChange = onConsentChange,
                text = linkedText(R.string.register_consent_start, R.string.register_consent_link, LegalLinks.privacy),
            )
            state.error?.let {
                Text(it.asString(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(20.dp))
            PrimaryButton(
                text = stringResource(R.string.action_register),
                onClick = onRegister,
                enabled = state.canSubmit,
                loading = state.isLoading,
            )
            TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(stringResource(R.string.have_account), style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Отдельная галочка: соглашение и согласие на обработку данных по закону должны быть раздельно. */
@Composable
private fun ConsentRow(checked: Boolean, onChange: (Boolean) -> Unit, text: AnnotatedString) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(text, style = MaterialTheme.typography.bodySmall, color = ProtokolTheme.colors.textSecondary)
    }
}

/** Текст с последней частью-ссылкой на документ. */
@Composable
internal fun linkedText(@StringRes start: Int, @StringRes link: Int, url: String): AnnotatedString {
    val linkStyle = TextLinkStyles(SpanStyle(color = MaterialTheme.colorScheme.primary))
    return buildAnnotatedString {
        append(stringResource(start))
        withLink(LinkAnnotation.Url(url, linkStyle)) { append(stringResource(link)) }
    }
}

@Preview(showBackground = true)
@Composable
private fun RegisterPreview() {
    ProtokolTheme {
        RegisterContent(RegisterUiState(name = "Анна"), {}, {}, {}, {}, {}, {}, {})
    }
}
