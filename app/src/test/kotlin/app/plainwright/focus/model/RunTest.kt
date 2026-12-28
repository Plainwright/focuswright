package app.plainwright.focus.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RunTest {
    private val start = Moment(wall = 1_000_000_000, up = 5_000, boot = 3)
    private fun after(ms: Long, wallJump: Long = 0) = Moment(start.wall + ms + wallJump, start.up + ms, 3)

    @Test fun countsDownAndEnds() {
        val run = Run.start(Phase.FOCUS, 25, start)
        assertEquals(25 * MINUTE, run.leftAt(start))
        assertEquals(24 * MINUTE, run.leftAt(after(MINUTE)))
        assertFalse(run.done(after(25 * MINUTE - 1)))
        assertTrue(run.done(after(25 * MINUTE)))
        assertEquals(-MINUTE, run.rest(after(26 * MINUTE)))
        assertEquals(0, run.leftAt(after(26 * MINUTE)))
    }

    @Test fun changingThePhonesClockDoesNotMoveIt() {
        val run = Run.start(Phase.FOCUS, 25, start)
        assertEquals(20 * MINUTE, run.leftAt(after(5 * MINUTE, wallJump = 3 * 60 * MINUTE)))
        assertEquals(20 * MINUTE, run.leftAt(after(5 * MINUTE, wallJump = -3 * 60 * MINUTE)))
    }

    @Test fun goesOnAfterThePhoneRestarts() {
        val run = Run.start(Phase.FOCUS, 25, start)
        val restarted = Moment(start.wall + 10 * MINUTE, up = 2_000, boot = 4)
        assertEquals(15 * MINUTE, run.leftAt(restarted))
        // A clock that went backwards over the restart never gives more than there was.
        assertEquals(25 * MINUTE, run.leftAt(Moment(start.wall - MINUTE, 2_000, 4)))
    }

    @Test fun pauseKeepsWhatIsLeft() {
        val paused = Run.start(Phase.FOCUS, 25, start).pause(after(5 * MINUTE))
        assertTrue(paused.paused)
        assertFalse(paused.done(after(500 * MINUTE)))
        assertEquals(20 * MINUTE, paused.leftAt(after(500 * MINUTE)))
        val resumed = paused.resume(after(60 * MINUTE))
        assertEquals(19 * MINUTE, resumed.leftAt(after(61 * MINUTE)))
        assertEquals(paused, paused.pause(after(70 * MINUTE)))
        assertEquals(resumed, resumed.resume(after(70 * MINUTE)))
    }

    @Test fun longBreakAfterFourSessions() {
        var rounds = Rounds()
        var wall = 0L
        val phases = mutableListOf<Phase>()
        var phase = Phase.FOCUS
        repeat(9) {
            phases += phase
            wall += 25 * MINUTE
            val (next, r) = rounds.after(phase, wall, 4)
            phase = next
            rounds = r
        }
        val f = Phase.FOCUS
        val s = Phase.SHORT_BREAK
        assertEquals(listOf(f, s, f, s, f, s, f, Phase.LONG_BREAK, f), phases)
        assertEquals(1, rounds.round)
    }

    @Test fun sessionsAreForgottenAfterALongTime() {
        val rounds = Rounds(3, at = 1_000)
        assertEquals(3, rounds.now(1_000 + MINUTE))
        assertEquals(0, rounds.now(1_000 + Rounds.FORGET + 1))
        assertEquals(Phase.SHORT_BREAK, rounds.after(Phase.FOCUS, 1_000 + 10 * 60 * MINUTE, 4).first)
        assertEquals(Phase.LONG_BREAK, rounds.after(Phase.FOCUS, 1_000 + 30 * MINUTE, 4).first)
    }

    @Test fun clockReadsRight() {
        assertEquals("25:00", clock(25 * MINUTE))
        assertEquals("24:59", clock(25 * MINUTE - 1_000))
        assertEquals("00:01", clock(1))
        assertEquals("00:00", clock(0))
        assertEquals("00:00", clock(-5))
        assertEquals("1:05:00", clock(65 * MINUTE))
    }

    @Test fun steppingLandsOnRoundNumbers() {
        assertEquals(listOf(5, 10), listOf(stepped(1, 5, 1..180), stepped(5, 5, 1..180)))
        assertEquals(listOf(25, 20, 1, 1), listOf(stepped(27, -5, 1..180), stepped(25, -5, 1..180), stepped(5, -5, 1..180), stepped(1, -5, 1..180)))
        assertEquals(180, stepped(180, 5, 1..180))
        assertEquals(Lengths(1, 1, 1, 2), Lengths(0, -4, 0, 0).checked())
    }

    @Test fun countsUpUntilForgotten() {
        val run = Run.open(start, "Study")
        assertEquals(0, run.ran(start))
        assertEquals(90 * MINUTE, run.ran(after(90 * MINUTE)))
        assertFalse(run.done(after(11 * 60 * MINUTE)))
        assertTrue(run.done(after(12 * 60 * MINUTE)))
        assertEquals(10 * MINUTE, run.pause(after(10 * MINUTE)).ran(after(99 * MINUTE)))
        assertEquals("00:59", clockUp(59_999))
        assertEquals("1:00:00", clockUp(60 * MINUTE))
    }
}
