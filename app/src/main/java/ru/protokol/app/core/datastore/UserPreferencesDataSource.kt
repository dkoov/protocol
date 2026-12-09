package ru.protokol.app.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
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

    val transcriptionLanguage: Flow<String> = dataStore.data.map { it[Keys.LANGUAGE] ?: "ru" }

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

    suspend fun setTranscriptionLanguage(language: String) {
        dataStore.edit { it[Keys.LANGUAGE] = language }
    }

    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val LANGUAGE = stringPreferencesKey("transcription_language")
    }
}
