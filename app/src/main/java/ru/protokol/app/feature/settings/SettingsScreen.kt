package ru.protokol.app.feature.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import ru.protokol.app.core.ui.LegalLinks
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.component.PrimaryButton
import ru.protokol.app.core.designsystem.component.ProtokolCard
import ru.protokol.app.domain.model.TranscriptionLanguage

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onChangePassword: (email: String) -> Unit,
    onOpenOnboarding: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Системный запрет уведомлений проверяем при каждом возвращении на экран: его меняют в настройках телефона.
    var systemNotificationsOn by remember { mutableStateOf(true) }
    LifecycleResumeEffect(Unit) {
        systemNotificationsOn = NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose { }
    }
    SettingsContent(
        state = state,
        systemNotificationsOn = systemNotificationsOn,
        onBack = onBack,
        actions = SettingsActions(
            onNotifyChange = viewModel::onNotifyChange,
            onOpenSystemNotifications = { openNotificationSettings(context) },
            onLanguageSelect = viewModel::onLanguageSelect,
            onChangePassword = { onChangePassword(state.email) },
            onWriteSupport = { writeSupport(context) },
            onOpenOnboarding = onOpenOnboarding,
        ),
    )
}

private data class SettingsActions(
    val onNotifyChange: (Boolean) -> Unit = {},
    val onOpenSystemNotifications: () -> Unit = {},
    val onLanguageSelect: (TranscriptionLanguage) -> Unit = {},
    val onChangePassword: () -> Unit = {},
    val onWriteSupport: () -> Unit = {},
    val onOpenOnboarding: () -> Unit = {},
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsContent(
    state: SettingsUiState,
    systemNotificationsOn: Boolean,
    onBack: () -> Unit,
    actions: SettingsActions,
) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(state.section.titleRes), style = MaterialTheme.typography.titleMedium) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = Dimens.ScreenPadding)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (state.section) {
                SettingsSection.NOTIFICATIONS -> Notifications(state, systemNotificationsOn, actions)
                SettingsSection.LANGUAGE -> Language(state, actions)
                SettingsSection.PRIVACY -> Privacy(state, actions)
                SettingsSection.HELP -> Help(actions)
            }
        }
    }
}

// ---------------------------------------------------------------- разделы

@Composable
private fun ColumnScope.Notifications(state: SettingsUiState, systemOn: Boolean, actions: SettingsActions) {
    ProtokolCard {
        SwitchRow(
            title = stringResource(R.string.settings_notify_ready),
            hint = stringResource(R.string.settings_notify_ready_hint),
            checked = state.notifyWhenReady,
            onChange = actions.onNotifyChange,
        )
    }
    if (!systemOn) {
        Hint(stringResource(R.string.settings_notify_system_off))
    }
    Hint(stringResource(R.string.settings_notify_recording_hint))
    OutlinedButton(onClick = actions.onOpenSystemNotifications, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.settings_notify_system))
    }
}

@Composable
private fun ColumnScope.Language(state: SettingsUiState, actions: SettingsActions) {
    Hint(stringResource(R.string.settings_language_intro))
    ProtokolCard {
        val options = listOf(
            TranscriptionLanguage.RU to R.string.language_ru,
            TranscriptionLanguage.EN to R.string.language_en,
            TranscriptionLanguage.AUTO to R.string.language_auto,
        )
        options.forEachIndexed { i, (language, title) ->
            if (i > 0) HorizontalDivider(color = ProtokolTheme.colors.line)
            ChoiceRow(
                title = stringResource(title),
                hint = if (language == TranscriptionLanguage.AUTO) stringResource(R.string.language_auto_hint) else null,
                selected = state.language == language,
                onClick = { actions.onLanguageSelect(language) },
            )
        }
    }
    Hint(stringResource(R.string.settings_language_note))
}

@Composable
private fun ColumnScope.Privacy(state: SettingsUiState, actions: SettingsActions) {
    ProtokolCard {
        Paragraph(R.string.privacy_what_title, R.string.privacy_what_text)
        Paragraph(R.string.privacy_audio_title, R.string.privacy_audio_text)
        Paragraph(R.string.privacy_where_title, R.string.privacy_where_text)
        Paragraph(R.string.privacy_delete_title, R.string.privacy_delete_text)
    }
    val uriHandler = LocalUriHandler.current
    OutlinedButton(onClick = { uriHandler.openUri(LegalLinks.privacy) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.legal_privacy))
    }
    OutlinedButton(onClick = { uriHandler.openUri(LegalLinks.terms) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.legal_terms))
    }
    if (state.canChangePassword) {
        OutlinedButton(onClick = actions.onChangePassword, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.privacy_change_password))
        }
        Hint(stringResource(R.string.privacy_change_password_hint, state.email))
    }
}

@Composable
private fun ColumnScope.Help(actions: SettingsActions) {
    val faq = listOf(
        R.string.faq_q_how to R.string.faq_a_how,
        R.string.faq_q_time to R.string.faq_a_time,
        R.string.faq_q_speakers to R.string.faq_a_speakers,
        R.string.faq_q_documents to R.string.faq_a_documents,
        R.string.faq_q_minutes to R.string.faq_a_minutes,
        R.string.faq_q_access to R.string.faq_a_access,
        R.string.faq_q_offline to R.string.faq_a_offline,
    )
    OutlinedButton(onClick = actions.onOpenOnboarding, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.help_show_onboarding))
    }
    ProtokolCard {
        faq.forEachIndexed { i, (q, a) ->
            if (i > 0) HorizontalDivider(color = ProtokolTheme.colors.line)
            FaqItem(stringResource(q), stringResource(a))
        }
    }
    PrimaryButton(
        text = stringResource(R.string.help_write_support),
        onClick = actions.onWriteSupport,
        icon = Icons.Rounded.Email,
    )
    Hint(stringResource(R.string.help_support_hint, stringResource(R.string.support_email)))
}

// ---------------------------------------------------------------- строки разделов

@Composable
private fun SwitchRow(title: String, hint: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = ProtokolTheme.colors.textSecondary)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ChoiceRow(title: String, hint: String?, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (hint != null) {
                Text(hint, style = MaterialTheme.typography.bodySmall, color = ProtokolTheme.colors.textSecondary)
            }
        }
    }
}

@Composable
private fun Paragraph(title: Int, text: Int) {
    Text(stringResource(title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
    Spacer(Modifier.height(4.dp))
    Text(stringResource(text), style = MaterialTheme.typography.bodyMedium, color = ProtokolTheme.colors.textSecondary)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun FaqItem(question: String, answer: String) {
    var open by rememberSaveable(question) { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .clickable { open = !open }
            .padding(vertical = 12.dp),
    ) {
        Text(question, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
        if (open) {
            Spacer(Modifier.height(6.dp))
            Text(answer, style = MaterialTheme.typography.bodyMedium, color = ProtokolTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = ProtokolTheme.colors.textSecondary)
}

// ---------------------------------------------------------------- системные экраны

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    runCatching { context.startActivity(intent) }.onFailure {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
        )
    }
}

private fun writeSupport(context: Context) {
    val email = context.getString(R.string.support_email)
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email"))
        .putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.help_mail_subject))
    runCatching { context.startActivity(Intent.createChooser(intent, null)) }
}

@Preview(showBackground = true, heightDp = 700)
@Composable
private fun SettingsLanguagePreview() {
    ProtokolTheme {
        SettingsContent(SettingsUiState(section = SettingsSection.LANGUAGE), true, {}, SettingsActions())
    }
}
