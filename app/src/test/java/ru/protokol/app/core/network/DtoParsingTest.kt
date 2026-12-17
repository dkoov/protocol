package ru.protokol.app.core.network

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.protokol.app.core.network.dto.ErrorDto
import ru.protokol.app.core.network.dto.MeetingDto
import ru.protokol.app.core.network.dto.MeetingStatusDto
import ru.protokol.app.core.network.dto.TaskDto
import ru.protokol.app.core.network.dto.TaskPatchRequest
import ru.protokol.app.core.network.mapper.parseLocalDateTime
import ru.protokol.app.core.network.mapper.toDomain
import ru.protokol.app.core.network.mapper.toIsoUtc
import ru.protokol.app.domain.model.MeetingStatus
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Проверяем, что DTO читают ответы сервера в формате контракта (camelCase, snake_case-статусы). */
class DtoParsingTest {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    @Test
    fun `meeting from server is parsed and mapped`() {
        val raw = """
            {"id":"86f5d8e2-1eb4-4cd3-9065-fc13622b327b","title":"Сквозной тест",
             "startedAt":"2026-11-17T03:00:00Z","durationSec":120,"status":"transcribing",
             "createdAt":"2026-11-16T23:07:19.095900Z",
             "speakers":[{"id":"spk_0","name":"Спикер 1","colorIndex":0}],
             "summary":null,"marks":[5000],"error":null,"unknownField":1}
        """.trimIndent()
        val dto = json.decodeFromString<MeetingDto>(raw)
        assertEquals(MeetingStatusDto.TRANSCRIBING, dto.status)
        assertNull(dto.summary)

        val meeting = dto.toDomain()
        assertEquals(MeetingStatus.TRANSCRIBING, meeting.status)
        assertTrue(meeting.status.isProcessing)
        assertEquals("Спикер 1", meeting.speakers.single().name)
        assertEquals(parseLocalDateTime("2026-11-17T03:00:00Z"), meeting.startedAt)
    }

    @Test
    fun `task with null assignee and done date`() {
        val raw = """
            {"id":"t1","meetingId":"m1","meetingTitle":"Планёрка","title":"Позвонить",
             "assignee":null,"dueDate":"2026-11-20","isDone":true,"source":"manual",
             "createdAt":"2026-11-17T00:00:00Z","doneAt":"2026-11-17T01:00:00Z"}
        """.trimIndent()
        val task = json.decodeFromString<TaskDto>(raw).toDomain()
        assertEquals("", task.assignee)
        assertEquals(LocalDate.of(2026, 11, 20), task.dueDate)
        assertTrue(task.isDone)
    }

    @Test
    fun `error body is parsed with details`() {
        val raw = """{"code":"validation_error","message":"Некорректные данные",
            "details":[{"field":"email","message":"Неверный формат email"}]}"""
        val err = json.decodeFromString<ErrorDto>(raw)
        assertEquals("validation_error", err.code)
        assertEquals("email", err.details!!.single().field)
    }

    @Test
    fun `patch request omits untouched fields`() {
        val body = json.encodeToString(TaskPatchRequest.serializer(), TaskPatchRequest(isDone = true))
        assertEquals("""{"isDone":true}""", body)
    }

    @Test
    fun `unexpected response becomes failure instead of crash`() = kotlinx.coroutines.runBlocking {
        // Так выглядел вылет: старое приложение ждало токены, а сервер ответил «подтвердите почту».
        val result = runApi { json.decodeFromString<ru.protokol.app.core.network.dto.AuthResponseDto>("""{"verificationRequired":true}""") }
        assertTrue(result.isFailure)
    }

    @Test
    fun `local time round-trips through utc`() {
        val moscow = ZoneId.of("Europe/Moscow")
        val local = LocalDateTime.of(2026, 11, 17, 13, 0)
        val iso = local.toIsoUtc(moscow)
        assertEquals("2026-11-17T10:00:00Z", iso)
        assertEquals(local, parseLocalDateTime(iso, moscow))
        assertEquals(local, parseLocalDateTime("2026-11-17T10:00:00+00:00", moscow))
    }
}
