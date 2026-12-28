package app.plainwright.focus.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class StatsTest {
    private val sunday = LocalDate.of(2026, 12, 27)

    @Test fun periodsMeetWithoutGaps() {
        for (span in Span.entries) for (first in listOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY)) {
            var p = Period.of(span, sunday, first)
            repeat(30) {
                assertTrue(p.from <= p.until)
                assertEquals(p.from, p.earlier().until)
                assertEquals(p, p.earlier().later())
                (0 until p.bars).forEach { b -> assertEquals(b, p.bar(p.day(b))) }
                assertEquals(p.bars - 1, p.bar(p.until.minusDays(1)))
                p = p.earlier()
            }
        }
    }

    @Test fun aWeekStartsWhereThePhoneSays() {
        assertEquals(LocalDate.of(2026, 12, 21), Period.of(Span.WEEK, sunday, DayOfWeek.MONDAY).from)
        assertEquals(sunday, Period.of(Span.WEEK, sunday, DayOfWeek.SUNDAY).from)
        assertEquals(28, Period.of(Span.MONTH, LocalDate.of(2027, 2, 9), DayOfWeek.MONDAY).bars)
        assertEquals(12, Period.of(Span.YEAR, sunday, DayOfWeek.MONDAY).bars)
    }

    @Test fun addsUp() {
        val p = Period.of(Span.WEEK, sunday, DayOfWeek.MONDAY)
        val s = summary(p, listOf(Done(sunday, 25 * MINUTE, "Work"), Done(sunday, 5 * MINUTE, ""), Done(sunday.minusDays(2), 50 * MINUTE, "Study"), Done(sunday.minusDays(9), 99 * MINUTE, "Work")))
        assertEquals(80 * MINUTE, s.total)
        assertEquals(3, s.sessions)
        assertEquals(2, s.days)
        assertEquals(40 * MINUTE, s.perDay)
        assertEquals(listOf(0L, 0, 0, 0, 50 * MINUTE, 0, 30 * MINUTE), s.bars)
        assertEquals(listOf("Study", "Work", ""), s.tags.map { it.first })
        assertEquals(Summary(0, 0, 0, 0, List(7) { 0L }, emptyList()), summary(p, emptyList()))
    }

    @Test fun theChartIsTallEnough() {
        for (m in listOf(0L, 1, 9, 10, 11, 59, 61, 500, 5000, 30000)) assertTrue("$m", ceiling(m * MINUTE) >= m * MINUTE && ceiling(m * MINUTE) > 0)
        assertEquals(60 * MINUTE, ceiling(45 * MINUTE))
    }
}
