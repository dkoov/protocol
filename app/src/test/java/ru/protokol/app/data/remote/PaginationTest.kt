package ru.protokol.app.data.remote

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class PaginationTest {
    @Test
    fun keepsOrderAcrossEmptyPages() = runBlocking {
        val pages = mapOf(
            null to Page(listOf(1, 2), "a"),
            "a" to Page(emptyList(), "b"),
            "b" to Page(listOf(3), null),
        )
        assertEquals(listOf(1, 2, 3), loadAllPages { pages.getValue(it) })
    }

    @Test(expected = IllegalStateException::class)
    fun stopsOnCursorCycle() {
        var requests = 0
        runBlocking {
            loadAllPages {
                if (++requests > 3) throw AssertionError("Лишний запрос")
                Page(listOf(requests), if (it == "a") "b" else "a")
            }
        }
    }
}
