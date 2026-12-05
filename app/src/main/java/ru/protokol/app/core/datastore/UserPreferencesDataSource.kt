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
 * Настройки пользователя и токен сессии.
 * TODO: токен хранить зашифрованно (Tink / EncryptedFile), здесь — только заготовка.
 */
@Singleton
class UserPreferencesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val authToken: Flow<String?> = dataStore.data.map { it[Keys.AUTH_TOKEN] }

    val transcriptionLanguage: Flow<String> = dataStore.data.map { it[Keys.LANGUAGE] ?: "ru" }

    suspend fun setAuthToken(token: String?) {
        dataStore.edit { prefs ->
            if (token == null) prefs.remove(Keys.AUTH_TOKEN) else prefs[Keys.AUTH_TOKEN] = token
        }
    }

    suspend fun setTranscriptionLanguage(language: String) {
        dataStore.edit { it[Keys.LANGUAGE] = language }
    }

    private object Keys {
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val LANGUAGE = stringPreferencesKey("transcription_language")
    }
}
