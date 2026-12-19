package ru.protokol.app.feature.profile

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Icon
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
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
import ru.protokol.app.core.designsystem.component.ListRow
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.component.PCard
import ru.protokol.app.core.designsystem.component.RowDivider
import ru.protokol.app.core.designsystem.component.ScreenTitle
import ru.protokol.app.core.designsystem.component.SectionLabel
import ru.protokol.app.core.ui.asString
import ru.protokol.app.data.fake.FakeData
import ru.protokol.app.domain.model.TranscriptionLanguage
import ru.protokol.app.feature.settings.SettingsSection
import java.util.Calendar

@Composable
fun ProfileScreen(
    onOpenSettings: (SettingsSection) -> Unit,
    onOpenBilling: () -> Unit,
    onLoggedOut: () -> Unit,
    onEditProfile: () -> Unit = {},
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
        onEditProfile = onEditProfile,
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
                    Text(stringResource(R.string.action_delete), color = ProtokolTheme.colors.danger)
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
    SettingsSection.NOTIFICATIONS to Icons.Outlined.Notifications,
    SettingsSection.LANGUAGE to Icons.Outlined.Translate,
    SettingsSection.PRIVACY to Icons.Outlined.Lock,
    SettingsSection.HELP to Icons.AutoMirrored.Outlined.HelpOutline,
)

@Composable
private fun ProfileContent(
    state: ProfileUiState,
    onSettingClick: (SettingsSection) -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
    onOpenBilling: () -> Unit = {},
    onEditProfile: () -> Unit = {},
) {
    val c = ProtokolTheme.colors
    val user = state.user
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.ScreenPadding)
            .padding(top = 8.dp, bottom = Dimens.TabBarClearance),
    ) {
        ScreenTitle(stringResource(R.string.profile_title)) {
            HeaderIconButton(
                icon = Icons.Outlined.Notifications,
                contentDescription = stringResource(R.string.settings_notifications),
                onClick = { onSettingClick(SettingsSection.NOTIFICATIONS) },
            )
        }
        Spacer(Modifier.height(14.dp))

        // Имя и email; тап — «Изменить профиль»
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onEditProfile),
        ) {
            Box(Modifier.size(60.dp).background(c.accent, CircleShape), contentAlignment = Alignment.Center) {
                Text(initials(user?.name.orEmpty()), style = ProtokolType.heading, color = Color.White)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(user?.name.orEmpty(), style = ProtokolType.heading, color = c.ink)
                Text(user?.email.orEmpty(), style = ProtokolType.body, color = c.textMuted)
            }
            HeaderIconButton(
                icon = Icons.Outlined.Edit,
                contentDescription = stringResource(R.string.profile_edit_open),
                onClick = onEditProfile,
            )
        }
        Spacer(Modifier.height(24.dp))

        // Минуты в месяце (тёмная карточка)
        val limit = user?.minutesLimit ?: 0
        val left = user?.monthlyLeft ?: 0
        val month = stringArrayResource(R.array.months_prepositional)[Calendar.getInstance().get(Calendar.MONTH)]
        val muted = Color.White.copy(alpha = 0.6f)
        PCard(tone = CardTone.Dark, contentPadding = PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.profile_minutes_in_month, month).uppercase(),
                    style = ProtokolType.label,
                    color = muted,
                    modifier = Modifier.weight(1f),
                )
                Text(stringResource(R.string.profile_free_plan), style = ProtokolType.caption.copy(fontSize = 14.sp), color = muted)
            }
            Spacer(Modifier.height(16.dp))
            // «Остаток 16/20 мин»: сколько бесплатных минут осталось в этом месяце из лимита.
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    stringResource(R.string.profile_minutes_rest),
                    style = ProtokolType.body.copy(fontSize = 16.sp),
                    color = muted,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.profile_minutes_ratio, left, limit), style = ProtokolType.titleS, color = Color.White)
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.profile_minutes_unit),
                    style = ProtokolType.body.copy(fontSize = 16.sp),
                    color = muted,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            val progress = if (limit == 0) 0f else (left.toFloat() / limit).coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f))) {
                Box(Modifier.fillMaxWidth(progress).height(6.dp).background(c.accentSoft, CircleShape))
            }
            Spacer(Modifier.height(12.dp))
            val hint = buildList {
                if ((user?.bonusMinutes ?: 0) > 0) add(stringResource(R.string.profile_bonus, user?.bonusMinutes ?: 0))
                add(stringResource(R.string.profile_limit_reset))
            }.joinToString(" · ")
            Text(hint, style = ProtokolType.body.copy(fontSize = 14.sp, lineHeight = 18.sp), color = muted)
            Spacer(Modifier.height(16.dp))
            // Белая кнопка на тёмной карточке
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .clickable(onClick = onOpenBilling),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Add, null, tint = c.ink, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.profile_buy_minutes), style = ProtokolType.button.copy(fontSize = 16.sp), color = c.ink)
            }
        }
        Spacer(Modifier.height(28.dp))

        // Настройки
        SectionLabel(stringResource(R.string.settings_header))
        Spacer(Modifier.height(12.dp))
        PCard(contentPadding = PaddingValues(0.dp)) {
            SettingsSection.entries.forEachIndexed { index, section ->
                if (index > 0) RowDivider()
                ListRow(
                    icon = settingIcons.getValue(section),
                    title = stringResource(section.titleRes),
                    subtitle = when (section) {
                        SettingsSection.NOTIFICATIONS -> stringResource(R.string.profile_notifications_sub)
                        SettingsSection.PRIVACY -> stringResource(R.string.profile_privacy_sub)
                        else -> null
                    },
                    value = if (section == SettingsSection.LANGUAGE) stringResource(languageTitle(state.language)) else null,
                    onClick = { onSettingClick(section) },
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        PCard(contentPadding = PaddingValues(0.dp)) {
            ListRow(
                icon = Icons.AutoMirrored.Outlined.Logout,
                title = stringResource(R.string.action_logout),
                onClick = onLogout,
            )
            RowDivider()
            ListRow(
                icon = Icons.Outlined.DeleteOutline,
                title = stringResource(R.string.action_delete_account),
                danger = true,
                onClick = onDeleteAccount,
            )
        }
        Text(
            stringResource(R.string.app_version, state.appVersion),
            style = ProtokolType.caption,
            color = c.textSubtle,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 20.dp),
        )
    }
}

private fun languageTitle(language: TranscriptionLanguage): Int = when (language) {
    TranscriptionLanguage.RU -> R.string.language_ru
    TranscriptionLanguage.EN -> R.string.language_en
    TranscriptionLanguage.AUTO -> R.string.language_auto
}

/** Инициалы для аватара: первые буквы первых двух слов имени. */
private fun initials(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { it.first().uppercase() }.ifEmpty { "?" }

@Preview(showBackground = true, heightDp = 980)
@Composable
private fun ProfilePreview() {
    ProtokolTheme {
        ProfileContent(ProfileUiState(user = FakeData.user, appVersion = "0.1.0"), {}, {}, {})
    }
}
