package ru.protokol.app.feature.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.ButtonKind
import ru.protokol.app.core.designsystem.component.CardTone
import ru.protokol.app.core.designsystem.component.HeaderIconButton
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.component.PCard
import ru.protokol.app.core.designsystem.component.PTextField
import ru.protokol.app.core.ui.asString
import ru.protokol.app.feature.auth.AuthCodeInput

/** «Изменить профиль»: имя и почта. Новая почта подтверждается кодом из письма. */
@Composable
fun EditProfileScreen(onBack: () -> Unit, viewModel: EditProfileViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.isDone) { if (state.isDone) onBack() }
    val c = ProtokolTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.ScreenPadding)
            .padding(top = 8.dp, bottom = 24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HeaderIconButton(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.action_back), onBack)
            Spacer(Modifier.width(14.dp))
            Text(stringResource(R.string.profile_edit_title), style = ProtokolType.title.copy(fontSize = ProtokolType.titleS.fontSize.times(28f / 24f)), color = c.ink)
        }
        Spacer(Modifier.height(24.dp))

        val error = state.error?.asString()
        if (state.codeSentTo == null) {
            PTextField(
                value = state.name,
                onValueChange = viewModel::onNameChange,
                label = stringResource(R.string.profile_edit_name),
                leadingIcon = Icons.Outlined.Person,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            )
            Spacer(Modifier.height(16.dp))
            PTextField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = stringResource(R.string.profile_edit_email),
                leadingIcon = Icons.Outlined.Email,
                error = error,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
            )
            Spacer(Modifier.height(12.dp))
            PCard(tone = CardTone.AccentSoft) {
                Text(stringResource(R.string.profile_edit_hint), style = ProtokolType.caption, color = c.ink)
            }
            Spacer(Modifier.height(24.dp))
            PButton(
                text = stringResource(R.string.action_save),
                onClick = viewModel::onSave,
                enabled = state.canSave,
                loading = state.isSaving,
            )
        } else {
            Text(
                stringResource(R.string.profile_edit_code_sent, state.codeSentTo.orEmpty()),
                style = ProtokolType.body,
                color = c.textMuted,
            )
            Spacer(Modifier.height(20.dp))
            AuthCodeInput(code = state.code, onCodeChange = viewModel::onCodeChange, isError = error != null, autoFocus = true)
            if (error != null) {
                Text(error, style = ProtokolType.captionStrong, color = c.danger, modifier = Modifier.padding(top = 10.dp))
            }
            Spacer(Modifier.height(24.dp))
            PButton(
                text = stringResource(R.string.profile_edit_confirm),
                onClick = viewModel::onConfirmCode,
                enabled = state.code.length == 6,
                loading = state.isSaving,
            )
            Spacer(Modifier.height(8.dp))
            PButton(text = stringResource(R.string.profile_edit_resend), onClick = viewModel::onResendCode, kind = ButtonKind.Text)
        }
    }
}
