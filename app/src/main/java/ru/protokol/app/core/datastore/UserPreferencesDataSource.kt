package ru.protokol.app.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.protokol.app.domain.model.AudioQuality
import ru.protokol.app.domain.model.TranscriptionLanguage
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Настройки пользователя и токены сессии.
 * TODO: токены хранить зашифрованно (Tink / EncryptedFile), сейчас — обычный DataStore.
 */
@Singleton
class UserPreferencesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val accessToken: Flow<String?> = dataStore.data.map { it[Keys.ACCESS_TOKEN] }

    val refreshToken: Flow<String?> = dataStore.data.map { it[Keys.REFRESH_TOKEN] }

    /** true, если есть сохранённая сессия (решаем, показывать вход или главную). */
    val isLoggedIn: Flow<Boolean> = refreshToken.map { it != null }

    val transcriptionLanguage: Flow<TranscriptionLanguage> =
        dataStore.data.map { TranscriptionLanguage.of(it[Keys.LANGUAGE]) }

    val audioQuality: Flow<AudioQuality> = dataStore.data.map { AudioQuality.of(it[Keys.AUDIO_QUALITY]) }

    /** Присылать уведомление, когда протокол готов (если приложение свёрнуто). */
    val notifyWhenReady: Flow<Boolean> = dataStore.data.map { it[Keys.NOTIFY_READY] ?: true }

    suspend fun setTokens(accessToken: String, refreshToken: String) {
        dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = accessToken
            prefs[Keys.REFRESH_TOKEN] = refreshToken
        }
    }

    suspend fun clearSession() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
        }
    }

    suspend fun setTranscriptionLanguage(language: TranscriptionLanguage) {
        dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setAudioQuality(quality: AudioQuality) {
        dataStore.edit { it[Keys.AUDIO_QUALITY] = quality.name }
    }

    suspend fun setNotifyWhenReady(enabled: Boolean) {
        dataStore.edit { it[Keys.NOTIFY_READY] = enabled }
    }

    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val LANGUAGE = stringPreferencesKey("transcription_language")
        val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val NOTIFY_READY = booleanPreferencesKey("notify_when_ready")
    }
}
