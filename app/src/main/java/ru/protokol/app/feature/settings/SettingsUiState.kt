package ru.protokol.app.feature.settings

import androidx.annotation.StringRes
import ru.protokol.app.R
import ru.protokol.app.domain.model.TranscriptionLanguage

/** Разделы настроек из профиля. Каждый — отдельный экран с общим ViewModel. */
enum class SettingsSection(@StringRes val titleRes: Int) {
    NOTIFICATIONS(R.string.settings_notifications),
    LANGUAGE(R.string.settings_language),
    PRIVACY(R.string.settings_privacy),
    HELP(R.string.settings_help),
}

data class SettingsUiState(
    val section: SettingsSection = SettingsSection.NOTIFICATIONS,
    val notifyWhenReady: Boolean = true,
    val language: TranscriptionLanguage = TranscriptionLanguage.RU,
    val email: String = "",
    /** Сменить пароль можно, если у аккаунта есть почта. */
    val canChangePassword: Boolean = true,
)
