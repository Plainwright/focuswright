package app.plainwright.focus.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class GoalTest {
    private val monday = LocalDate.of(2026, 12, 28)

    @Test fun onlyOnItsDays() {
        val goal = Goal(120, setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY))
        assertEquals(120 * MINUTE, goal.on(monday))
        assertEquals(0L, goal.on(monday.plusDays(1)))
        assertEquals(goal, Goal.unpack(120, goal.pack()))
        assertEquals(Goal(), Goal.unpack(0, 0))
        assertEquals(setOf(DayOfWeek.FRIDAY), goal.toggle(DayOfWeek.MONDAY).days)
        assertEquals(setOf(DayOfWeek.FRIDAY), goal.toggle(DayOfWeek.MONDAY).toggle(DayOfWeek.FRIDAY).days)
        assertEquals(15, Goal().step(1).minutes)
        assertEquals(0, Goal(15).step(-1).minutes)
    }

    @Test fun daysToComeDoNotCount() {
        val week = Period.of(Span.WEEK, monday, DayOfWeek.MONDAY)
        val bars = listOf(60 * MINUTE, 200 * MINUTE, 119 * MINUTE, 0L, 0L, 0L, 0L)
        assertEquals(1 to 3, reached(Goal(120), week, bars, monday.plusDays(2)))
        assertEquals(1 to 1, reached(Goal(120, setOf(DayOfWeek.TUESDAY)), week, bars, monday.plusDays(6)))
        assertEquals(0 to 0, reached(Goal(0), week, bars, monday.plusDays(6)))
    }

    @Test fun namesFromOtherApps() {
        assertEquals("Buy milk", named("\n- [ ] Buy milk\nand bread"))
        assertEquals("Read chapter 3", named("\u2610 Read chapter 3"))
        assertEquals(80, named("x".repeat(300)).length)
        assertEquals("", named("  \n "))
    }
}
