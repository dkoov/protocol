package ru.protokol.app.feature.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.HeaderIconButton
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

internal data class SettingsActions(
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
    val intent = Intent(Intent.ACTION_SENDTO, "mailto:$email".toUri())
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
