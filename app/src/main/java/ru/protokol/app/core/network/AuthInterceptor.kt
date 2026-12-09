package ru.protokol.app.core.network

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import ru.protokol.app.core.datastore.UserPreferencesDataSource
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Подставляет заголовок `Authorization: Bearer <accessToken>` во все запросы,
 * кроме публичных методов auth (регистрация, вход, refresh).
 *
 * Осторожно с KDoc: последовательность «слэш-звёздочка» внутри комментария
 * открывает вложенный комментарий и ломает KSP, поэтому пути вида auth-со-звёздочкой здесь не пишем.
 */
@Singleton
class AuthInterceptor @Inject constructor(
    private val prefs: UserPreferencesDataSource,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.header(AuthHeader.NAME) != null) return chain.proceed(request)
        if (AuthHeader.isPublicEndpoint(request.url.encodedPath)) return chain.proceed(request)
        val token = runBlocking { prefs.accessToken.first() } ?: return chain.proceed(request)
        return chain.proceed(request.newBuilder().header(AuthHeader.NAME, AuthHeader.bearer(token)).build())
    }
}

/** Общее для интерсептора и аутентификатора. */
object AuthHeader {
    const val NAME = "Authorization"

    fun bearer(token: String): String = "Bearer $token"

    /** Методы auth токена не требуют, кроме `auth/logout`. */
    fun isPublicEndpoint(path: String): Boolean =
        path.contains("/auth/") && !path.endsWith("/auth/logout")
}
