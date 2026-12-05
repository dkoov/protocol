package ru.protokol.app.core.network

import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Path

/**
 * Описание API сервера. Сейчас нигде не вызывается — приложение работает на fake-репозиториях.
 * TODO: согласовать контракт с бэкендом (загрузка аудио multipart, статусы обработки, авторизация).
 */
interface ProtokolApi {

    @GET("meetings")
    suspend fun getMeetings(): List<MeetingDto>

    @GET("meetings/{id}")
    suspend fun getMeeting(@Path("id") id: String): MeetingDto
}

@Serializable
data class MeetingDto(
    val id: String,
    val title: String,
    val startedAt: String,
    val durationSec: Int,
    val status: String,
)
