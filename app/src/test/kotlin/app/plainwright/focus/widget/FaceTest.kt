package app.plainwright.focus.widget

import app.plainwright.focus.model.Lengths
import app.plainwright.focus.model.MINUTE
import app.plainwright.focus.model.Moment
import app.plainwright.focus.model.Phase
import app.plainwright.focus.model.Run
import app.plainwright.focus.timer.TimerState
import org.junit.Assert.assertEquals
import org.junit.Test

class FaceTest {
    private val start = Moment(1_000_000, 5_000, 1)
    private fun later(ms: Long) = Moment(start.wall + ms, start.up + ms, 1)
    private fun state(run: Run? = null, next: Phase = Phase.FOCUS, up: Boolean = false) = TimerState(run, next, 0, Lengths(), "Study", up)

    @Test fun beforeASession() {
        assertEquals(Face(Phase.FOCUS, "Study", 25 * MINUTE, false, false, Act.START, null), face(state(), start))
        assertEquals(Face(Phase.FOCUS, "Study", 0, false, true, Act.START, null), face(state(up = true), start))
    }

    @Test fun beforeABreak() {
        assertEquals(Face(Phase.SHORT_BREAK, "", 5 * MINUTE, false, false, Act.START, Act.SKIP), face(state(next = Phase.SHORT_BREAK, up = true), start))
    }

    @Test fun whileItRunsAndStands() {
        val run = Run.start(Phase.FOCUS, 25, start, "Work")
        assertEquals(Face(Phase.FOCUS, "Work", 15 * MINUTE, true, false, Act.PAUSE, Act.STOP), face(state(run), later(10 * MINUTE)))
        assertEquals(Face(Phase.FOCUS, "Work", 15 * MINUTE, false, false, Act.RESUME, Act.STOP), face(state(run.pause(later(10 * MINUTE))), later(20 * MINUTE)))
    }

    @Test fun whileItCountsUp() {
        assertEquals(Face(Phase.FOCUS, "", 7 * MINUTE, true, true, Act.PAUSE, Act.FINISH), face(state(Run.open(start)), later(7 * MINUTE)))
    }
}
