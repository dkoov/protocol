package ru.protokol.app.feature.meetingdetails

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.MeetingStatus
import ru.protokol.app.domain.model.Summary
import ru.protokol.app.domain.model.SummaryTopic
import ru.protokol.app.domain.model.Task

class ProtocolTextTest {
    private val headers = ShareHeaders("Итоги", "Решения", "Задачи", "Поделиться", "Темы")
    private val meeting = Meeting("m", "Защита", LocalDateTime.of(2026, 12, 1, 10, 0), 60, MeetingStatus.READY)

    @Test
    fun noSummaryOrTasks() {
        assertEquals("Защита\n\n", protocolText(meeting, emptyList(), headers))
    }

    @Test
    fun includesDecisionsTopicsAndAssignees() {
        val summary = Summary("План", listOf("Собраться"), listOf(SummaryTopic("Демо", "Запись")))
        val task = Task("t", "m", meeting.title, "Слайды", "Ира", null, false)
        val expected = """
            Защита

            Итоги
            План

            Решения
            • Собраться

            Темы
            1. Демо. Запись

            Задачи
            • Слайды — Ира
        """.trimIndent()
        assertEquals(expected + "\n", protocolText(meeting.copy(summary = summary), listOf(task), headers))
    }
}
