package ru.protokol.app.core.network

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import ru.protokol.app.core.network.dto.ErrorDetailDto
import ru.protokol.app.core.network.dto.ErrorDto
import java.io.IOException

/**
 * Ошибка сервера в формате контракта. [code] — машинный код (`invalid_credentials`, `not_found`...),
 * [message] — текст для пользователя на русском, [details] — ошибки по полям для `validation_error`.
 */
class ApiException(
    val httpCode: Int,
    val code: String,
    override val message: String,
    val details: List<ErrorDetailDto> = emptyList(),
) : IOException(message) {

    val isUnauthorized: Boolean get() = httpCode == 401
    val isNotFound: Boolean get() = httpCode == 404

    companion object {
        private val lenientJson = Json { ignoreUnknownKeys = true }

        /** Разбирает тело [HttpException]; если тело не в формате контракта, даёт общий код `http_error`. */
        fun from(e: HttpException): ApiException {
            val raw = runCatching { e.response()?.errorBody()?.string() }.getOrNull().orEmpty()
            val dto = runCatching { lenientJson.decodeFromString<ErrorDto>(raw) }
                .getOrElse { err ->
                    if (err !is SerializationException && err !is IllegalArgumentException) throw err
                    null
                }
            return ApiException(
                httpCode = e.code(),
                code = dto?.code ?: "http_error",
                message = dto?.message ?: "Ошибка сервера (${e.code()})",
                details = dto?.details.orEmpty(),
            )
        }
    }
}

/**
 * Выполняет запрос и превращает [HttpException] в [ApiException], а сетевые сбои оставляет [IOException].
 * Удобно в репозиториях: `runApi { api.getMe() }`.
 */
suspend inline fun <T> runApi(crossinline block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: HttpException) {
    Result.failure(ApiException.from(e))
} catch (e: IOException) {
    Result.failure(e)
}
