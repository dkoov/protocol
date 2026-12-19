package ru.protokol.app.feature.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.ButtonKind
import ru.protokol.app.core.designsystem.component.CardTone
import ru.protokol.app.core.designsystem.component.HeaderIconButton
import ru.protokol.app.core.designsystem.component.IconBadge
import ru.protokol.app.core.designsystem.component.ListRow
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.component.PCard
import ru.protokol.app.core.designsystem.component.PToggle
import ru.protokol.app.core.designsystem.component.RowDivider
import ru.protokol.app.core.designsystem.component.SectionLabel
import ru.protokol.app.core.ui.LegalLinks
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

@Composable
private fun SettingsContent(
    state: SettingsUiState,
    systemNotificationsOn: Boolean,
    onBack: () -> Unit,
    actions: SettingsActions,
) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = Dimens.ScreenPadding)
            .padding(top = 8.dp, bottom = 24.dp),
    ) {
        // Шапка: «назад» и заголовок Playfair в одной строке
        Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            HeaderIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                onClick = onBack,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(state.section.titleRes),
                style = ProtokolType.title.copy(fontSize = 28.sp, lineHeight = 36.sp),
                color = ProtokolTheme.colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
    PCard {
        Row(
            Modifier.fillMaxWidth().selectable(state.notifyWhenReady, role = Role.Switch) { actions.onNotifyChange(!state.notifyWhenReady) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.settings_notify_ready), style = ProtokolType.bodyStrong.copy(fontSize = 17.sp), color = ProtokolTheme.colors.ink)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.settings_notify_ready_hint), style = ProtokolType.body.copy(fontSize = 14.sp, lineHeight = 18.sp), color = ProtokolTheme.colors.textMuted)
            }
            Spacer(Modifier.width(16.dp))
            PToggle(checked = state.notifyWhenReady, onCheckedChange = actions.onNotifyChange)
        }
    }
    if (!systemOn) {
        InfoPlate(stringResource(R.string.settings_notify_system_off))
    }
    InfoPlate(stringResource(R.string.settings_notify_recording_hint))
    PButton(
        text = stringResource(R.string.settings_notify_system),
        onClick = actions.onOpenSystemNotifications,
        kind = ButtonKind.Secondary,
        icon = Icons.Outlined.Settings,
    )
}

@Composable
private fun ColumnScope.Language(state: SettingsUiState, actions: SettingsActions) {
    Hint(stringResource(R.string.settings_language_intro))
    PCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
        val options = listOf(
            TranscriptionLanguage.RU to R.string.language_ru,
            TranscriptionLanguage.EN to R.string.language_en,
            TranscriptionLanguage.AUTO to R.string.language_auto,
        )
        options.forEachIndexed { i, (language, title) ->
            if (i > 0) RowDivider(startIndent = 0.dp)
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
    PCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
        PrivacyItem(Icons.Outlined.Description, R.string.privacy_what_title, R.string.privacy_what_text)
        RowDivider(startIndent = 0.dp)
        PrivacyItem(Icons.Outlined.Mic, R.string.privacy_audio_title, R.string.privacy_audio_text)
        RowDivider(startIndent = 0.dp)
        PrivacyItem(Icons.Outlined.Storage, R.string.privacy_where_title, R.string.privacy_where_text)
        RowDivider(startIndent = 0.dp)
        PrivacyItem(Icons.Outlined.DeleteOutline, R.string.privacy_delete_title, R.string.privacy_delete_text)
    }
    val uriHandler = LocalUriHandler.current
    PCard(contentPadding = PaddingValues(0.dp)) {
        ListRow(
            icon = Icons.Outlined.VerifiedUser,
            title = stringResource(R.string.legal_privacy),
            onClick = { uriHandler.openUri(LegalLinks.privacy) },
        )
        RowDivider()
        ListRow(
            icon = Icons.Outlined.InsertDriveFile,
            title = stringResource(R.string.legal_terms),
            onClick = { uriHandler.openUri(LegalLinks.terms) },
        )
        if (state.canChangePassword) {
            RowDivider()
            ListRow(
                icon = Icons.Outlined.VpnKey,
                title = stringResource(R.string.privacy_change_password),
                subtitle = stringResource(R.string.settings_password_sub, state.email),
                onClick = actions.onChangePassword,
            )
        }
    }
    if (state.canChangePassword) Hint(stringResource(R.string.settings_privacy_note))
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
    PCard(tone = CardTone.Dark, onClick = actions.onOpenOnboarding) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(56.dp).background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.help_tour_title), style = ProtokolType.subheading, color = Color.White)
                Text(stringResource(R.string.help_tour_sub), style = ProtokolType.caption.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.6f))
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                null,
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }
    }
    SectionLabel(stringResource(R.string.help_faq_header), Modifier.padding(top = 4.dp))
    PCard(contentPadding = PaddingValues(0.dp)) {
        faq.forEachIndexed { i, (q, a) ->
            if (i > 0) RowDivider()
            FaqItem(stringResource(q), stringResource(a))
        }
    }
    PButton(
        text = stringResource(R.string.help_write_support),
        onClick = actions.onWriteSupport,
        icon = Icons.Outlined.Email,
    )
    Hint(stringResource(R.string.help_support_hint, stringResource(R.string.support_email)))
}

// ---------------------------------------------------------------- строки разделов

@Composable
private fun ChoiceRow(title: String, hint: String?, selected: Boolean, onClick: () -> Unit) {
    val c = ProtokolTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(22.dp).border(if (selected) 2.dp else 1.5.dp, if (selected) c.ink else c.textSubtle, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Box(Modifier.size(11.dp).background(c.ink, CircleShape))
        }
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, style = ProtokolType.bodyStrong.copy(fontSize = 17.sp), color = c.ink)
            if (hint != null) Text(hint, style = ProtokolType.body.copy(fontSize = 14.sp, lineHeight = 18.sp), color = c.textMuted)
        }
    }
}

@Composable
private fun PrivacyItem(icon: ImageVector, title: Int, text: Int) {
    Row(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        IconBadge(icon)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = ProtokolType.bodyStrong.copy(fontSize = 17.sp), color = ProtokolTheme.colors.ink)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(text), style = ProtokolType.body.copy(fontSize = 14.sp, lineHeight = 18.sp), color = ProtokolTheme.colors.textMuted)
        }
    }
}

@Composable
private fun FaqItem(question: String, answer: String) {
    var open by rememberSaveable(question) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        ListRow(title = question, onClick = { open = !open })
        if (open) {
            Text(
                answer,
                style = ProtokolType.body.copy(fontSize = 14.sp, lineHeight = 20.sp),
                color = ProtokolTheme.colors.textMuted,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
            )
        }
    }
}

/** Плашка-пояснение на AccentSoft с иконкой info. */
@Composable
private fun InfoPlate(text: String) {
    PCard(tone = CardTone.AccentSoft, contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.Info, null, tint = ProtokolTheme.colors.accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text(text, style = ProtokolType.body.copy(fontSize = 14.sp, lineHeight = 18.sp), color = ProtokolTheme.colors.ink)
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = ProtokolType.body.copy(fontSize = 14.sp, lineHeight = 18.sp), color = ProtokolTheme.colors.textMuted)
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
