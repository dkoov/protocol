package ru.protokol.app.feature.settings

import androidx.annotation.StringRes
import ru.protokol.app.R
import ru.protokol.app.domain.model.AudioQuality
import ru.protokol.app.domain.model.TranscriptionLanguage

/** Разделы настроек из профиля. Каждый — отдельный экран с общим ViewModel. */
enum class SettingsSection(@StringRes val titleRes: Int) {
    NOTIFICATIONS(R.string.settings_notifications),
    LANGUAGE(R.string.settings_language),
    AUDIO(R.string.settings_audio_quality),
    STORAGE(R.string.settings_storage),
    PRIVACY(R.string.settings_privacy),
    HELP(R.string.settings_help),
}

data class SettingsUiState(
    val section: SettingsSection = SettingsSection.NOTIFICATIONS,
    val notifyWhenReady: Boolean = true,
    val language: TranscriptionLanguage = TranscriptionLanguage.RU,
    val audioQuality: AudioQuality = AudioQuality.STANDARD,
    /** Записи на телефоне, которые ещё ждут отправки на сервер. */
    val pendingRecordings: Int = 0,
    val pendingBytes: Long = 0,
    /** Временные файлы: выгрузки протоколов, документы перед отправкой. */
    val cacheBytes: Long = 0,
    val isCacheCleared: Boolean = false,
    val email: String = "",
    /** Пароль есть только у тех, кто регистрировался по почте. */
    val canChangePassword: Boolean = true,
)
