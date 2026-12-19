package ru.protokol.app.data.remote

import java.time.LocalDate
import kotlinx.serialization.json.encodeToJsonElement
import org.junit.Assert.assertEquals
import org.junit.Test
import ru.protokol.app.core.network.NetworkModule

class TaskEditRequestTest {
    private val json = NetworkModule.provideJson()

    @Test
    fun clearsAssigneeWithoutChangingDueDate() {
        for (name in listOf("", "   ")) {
            val request = taskEditRequest("Отчёт", name, LocalDate.of(2026, 12, 21))
            assertEquals(
                json.parseToJsonElement("""{"title":"Отчёт","assignee":null,"dueDate":"2026-12-21"}"""),
                json.encodeToJsonElement(request),
            )
        }
    }

    @Test
    fun keepsAssigneeWhenClearingDueDate() {
        val request = taskEditRequest("Отчёт", "Анна", null)
        assertEquals(
            json.parseToJsonElement("""{"title":"Отчёт","assignee":"Анна","dueDate":null}"""),
            json.encodeToJsonElement(request),
        )
    }
}
