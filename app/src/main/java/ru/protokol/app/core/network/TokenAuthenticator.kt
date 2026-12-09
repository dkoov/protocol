package ru.protokol.app.core.network

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import ru.protokol.app.core.datastore.UserPreferencesDataSource
import ru.protokol.app.core.network.dto.RefreshRequest
import ru.protokol.app.core.network.dto.TokenPairDto
import javax.inject.Inject
import javax.inject.Singleton

/**
 * На 401 один раз пробует обновить пару токенов через `/auth/refresh` и повторить запрос.
 * Если refresh-токена нет или он тоже отклонён — чистит сессию, запрос завершается 401,
 * и репозиторий переводит приложение на экран входа.
 *
 * Ходит в сеть «голым» [OkHttpClient] без интерсепторов, чтобы не зациклиться.
 */
@Singleton
class TokenAuthenticator @Inject constructor(
    private val prefs: UserPreferencesDataSource,
    private val json: Json,
    private val baseUrl: ApiBaseUrl,
) : Authenticator {

    private val plainClient = OkHttpClient()

    override fun authenticate(route: okhttp3.Route?, response: Response): Request? {
        if (response.priorResponse != null) return null // уже повторяли — не зацикливаемся
        if (AuthHeader.isPublicEndpoint(response.request.url.encodedPath)) return null

        val refreshToken = runBlocking { prefs.refreshToken.first() } ?: return null

        val newTokens = synchronized(this) {
            // Пока ждали монитор, другой поток мог уже обновить токены.
            val current = runBlocking { prefs.accessToken.first() }
            val sent = response.request.header(AuthHeader.NAME)?.removePrefix("Bearer ")
            if (current != null && current != sent) return@synchronized current
            refresh(refreshToken)
        } ?: run {
            runBlocking { prefs.clearSession() }
            return null
        }

        return response.request.newBuilder()
            .header(AuthHeader.NAME, AuthHeader.bearer(newTokens))
            .build()
    }

    /** Возвращает новый access-токен или null, если обновить не удалось. */
    private fun refresh(refreshToken: String): String? {
        val body = json.encodeToString(RefreshRequest.serializer(), RefreshRequest(refreshToken))
            .toRequestBody("application/json".toMediaType())
        val request = Request.Builder().url(baseUrl.value + "auth/refresh").post(body).build()
        return runCatching {
            plainClient.newCall(request).execute().use { res ->
                if (!res.isSuccessful) return@use null
                val pair = json.decodeFromString(TokenPairDto.serializer(), res.body.string())
                runBlocking { prefs.setTokens(pair.accessToken, pair.refreshToken) }
                pair.accessToken
            }
        }.getOrNull()
    }
}

/** Базовый адрес API с завершающим `/`, например `http://10.0.2.2:8000/v1/`. Обычный класс: Dagger не умеет value class. */
class ApiBaseUrl(val value: String)
