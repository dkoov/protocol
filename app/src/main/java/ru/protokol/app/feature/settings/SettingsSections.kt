package ru.protokol.app.feature.settings

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.ButtonKind
import ru.protokol.app.core.designsystem.component.CardTone
import ru.protokol.app.core.designsystem.component.ListRow
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.component.PCard
import ru.protokol.app.core.designsystem.component.PToggle
import ru.protokol.app.core.designsystem.component.RowDivider
import ru.protokol.app.core.designsystem.component.SectionLabel
import ru.protokol.app.core.ui.LegalLinks
import ru.protokol.app.core.ui.languageTitle
import ru.protokol.app.domain.model.TranscriptionLanguage

@Composable
internal fun ColumnScope.Notifications(state: SettingsUiState, systemOn: Boolean, actions: SettingsActions) {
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
internal fun ColumnScope.Language(state: SettingsUiState, actions: SettingsActions) {
    Hint(stringResource(R.string.settings_language_intro))
    PCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
        TranscriptionLanguage.entries.forEachIndexed { i, language ->
            if (i > 0) RowDivider(startIndent = 0.dp)
            ChoiceRow(
                title = stringResource(languageTitle(language)),
                hint = if (language == TranscriptionLanguage.AUTO) stringResource(R.string.language_auto_hint) else null,
                selected = state.language == language,
                onClick = { actions.onLanguageSelect(language) },
            )
        }
    }
    Hint(stringResource(R.string.settings_language_note))
}

@Composable
internal fun ColumnScope.Privacy(state: SettingsUiState, actions: SettingsActions) {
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
            icon = Icons.AutoMirrored.Outlined.InsertDriveFile,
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
internal fun ColumnScope.Help(actions: SettingsActions) {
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
