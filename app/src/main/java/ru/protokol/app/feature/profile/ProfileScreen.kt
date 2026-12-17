package ru.protokol.app.feature.profile

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.ui.asString
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.component.Avatar
import ru.protokol.app.core.designsystem.component.ProtokolCard
import ru.protokol.app.core.designsystem.component.SectionHeader
import ru.protokol.app.data.fake.FakeData
import ru.protokol.app.feature.settings.SettingsSection
import ru.protokol.app.feature.billing.formatLongDate
import ru.protokol.app.domain.model.Plan
import androidx.compose.material.icons.rounded.WorkspacePremium

@Composable
fun ProfileScreen(
    onOpenSettings: (SettingsSection) -> Unit,
    onOpenBilling: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.isLoggedOut) {
        if (state.isLoggedOut) {
            viewModel.onNavigated()
            onLoggedOut()
        }
    }

    ProfileContent(
        state = state,
        onSettingClick = onOpenSettings,
        onOpenBilling = onOpenBilling,
        onLogout = viewModel::onLogout,
        onDeleteAccount = viewModel::onDeleteAccount,
    )

    if (state.showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = viewModel::onDeleteDismiss,
            title = { Text(stringResource(R.string.delete_account_confirm_title)) },
            text = { Text(stringResource(R.string.delete_account_confirm_text)) },
            confirmButton = {
                TextButton(onClick = viewModel::onDeleteConfirm) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onDeleteDismiss) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
    state.error?.let { error ->
        val text = error.asString()
        LaunchedEffect(error) { Toast.makeText(context, text, Toast.LENGTH_LONG).show() }
    }
}

private val settingIcons = mapOf(
    SettingsSection.NOTIFICATIONS to Icons.Rounded.Notifications,
    SettingsSection.LANGUAGE to Icons.Rounded.Translate,
    SettingsSection.AUDIO to Icons.Rounded.GraphicEq,
    SettingsSection.STORAGE to Icons.Rounded.Storage,
    SettingsSection.PRIVACY to Icons.Rounded.Lock,
    SettingsSection.HELP to Icons.Rounded.SupportAgent,
)

@Composable
private fun ProfileContent(
    state: ProfileUiState,
    onSettingClick: (SettingsSection) -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
    onOpenBilling: () -> Unit = {},
) {
    val user = state.user
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.ScreenPadding),
    ) {
        Text(
            stringResource(R.string.profile_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(top = 16.dp, bottom = 16.dp),
        )

        // Имя и email
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(name = user?.name ?: "?", size = 56.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(user?.name.orEmpty(), style = MaterialTheme.typography.titleMedium)
                Text(user?.email.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = ProtokolTheme.colors.textSecondary)
            }
        }
        Spacer(Modifier.height(20.dp))

        // Минуты в месяце
        ProtokolCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.profile_minutes), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text(
                    stringResource(R.string.profile_minutes_value, user?.minutesUsed ?: 0, user?.minutesLimit ?: 0),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { state.minutesProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                trackColor = ProtokolTheme.colors.surfaceSoft,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            Spacer(Modifier.height(8.dp))
            val hint = buildList {
                val until = user?.proUntil
                if (user?.plan == Plan.PRO && until != null) add(stringResource(R.string.profile_plan_pro, formatLongDate(until)))
                if ((user?.bonusMinutes ?: 0) > 0) add(stringResource(R.string.profile_bonus, user?.bonusMinutes ?: 0))
                add(stringResource(R.string.profile_minutes_hint))
            }.joinToString(" · ")
            Text(hint, style = MaterialTheme.typography.bodySmall, color = ProtokolTheme.colors.textSecondary)
            HorizontalDivider(Modifier.padding(top = 12.dp), color = ProtokolTheme.colors.line)
            SettingRow(
                icon = Icons.Rounded.WorkspacePremium,
                title = stringResource(R.string.profile_billing),
                onClick = onOpenBilling,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(20.dp))

        // Настройки
        SectionHeader(stringResource(R.string.settings_header), uppercase = true)
        Spacer(Modifier.height(4.dp))
        ProtokolCard {
            SettingsSection.entries.forEachIndexed { index, section ->
                if (index > 0) HorizontalDivider(color = ProtokolTheme.colors.line)
                SettingRow(
                    icon = settingIcons.getValue(section),
                    title = stringResource(section.titleRes),
                    onClick = { onSettingClick(section) },
                )
            }
        }
        Spacer(Modifier.height(20.dp))

        ProtokolCard {
            SettingRow(
                icon = Icons.AutoMirrored.Rounded.Logout,
                title = stringResource(R.string.action_logout),
                onClick = onLogout,
                showChevron = false,
            )
            HorizontalDivider(color = ProtokolTheme.colors.line)
            SettingRow(
                icon = Icons.Rounded.DeleteOutline,
                title = stringResource(R.string.action_delete_account),
                onClick = onDeleteAccount,
                tint = MaterialTheme.colorScheme.error,
                showChevron = false,
            )
        }
        Text(
            stringResource(R.string.app_version, state.appVersion),
            style = MaterialTheme.typography.labelSmall,
            color = ProtokolTheme.colors.textSecondary,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(vertical = 20.dp),
        )
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    showChevron: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (tint == MaterialTheme.colorScheme.onSurface) ProtokolTheme.colors.textSecondary else tint,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, color = tint, modifier = Modifier.weight(1f))
        if (showChevron) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = ProtokolTheme.colors.textSecondary,
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun ProfilePreview() {
    ProtokolTheme {
        ProfileContent(ProfileUiState(user = FakeData.user, appVersion = "0.1.0"), {}, {}, {})
    }
}
