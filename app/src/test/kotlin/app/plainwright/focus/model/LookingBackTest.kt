package app.plainwright.focus.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class LookingBackTest {
    private fun at(h: Int, m: Int, day: Int = 1) = LocalDateTime.of(2026, 12, day, h, m)

    @Test fun `a session counts for the hours it took`() {
        val hours = byHour(listOf(Triple(at(9, 30), at(11, 0), 90 * MINUTE), Triple(at(23, 45), at(0, 15, 2), 20 * MINUTE), Triple(at(5, 0), at(5, 0), 3)))
        assertEquals(30 * MINUTE, hours[9])
        assertEquals(60 * MINUTE, hours[10])
        assertEquals(0, hours[11])
        assertEquals(10 * MINUTE, hours[23])
        assertEquals(10 * MINUTE, hours[0])
        assertEquals(3, hours[5])
        assertEquals(9, bestHours(hours))
        assertNull(bestHours(List(24) { 0 }))
    }

    @Test fun `the best two hours may go past midnight`() = assertEquals(23, bestHours(List(24) { if (it == 23 || it == 0) 5L else 0L }))

    @Test fun `days get darker with more focus`() {
        assertEquals(listOf(0, 1, 2, 3, 4, 4), listOf(0L, 1, 30, 60, 90, 100).map { shade(it, 100) })
        assertEquals(0, shade(5, 0))
    }

    @Test fun `timers are kept as text`() {
        val list = listOf(Kept("Deep work 90", Lengths(90, 20, 30, 2)), Kept("Übung", Lengths(1, 1, 1, 2)))
        assertEquals(list, Kept.parse(Kept.format(list)))
        assertEquals(emptyList<Kept>(), Kept.parse(null))
        assertEquals(listOf("ok"), Kept.parse("nonsense\n25 5 15\n25 5 15 4 \n999 5 15 4 ok").map { it.name })
    }
}
