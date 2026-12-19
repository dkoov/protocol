package ru.protokol.app.core.designsystem

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {
    @Test
    fun usesFirstTwoWordsOfName() {
        assertEquals("АС", initials("  анна   смирнова Ивановна "))
        assertEquals("И", initials("Иван"))
        assertEquals("?", initials("   "))
    }
}
