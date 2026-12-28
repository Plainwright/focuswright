package app.plainwright.focus.widget

import app.plainwright.focus.model.MINUTE
import app.plainwright.focus.model.Moment
import app.plainwright.focus.model.Phase
import app.plainwright.focus.timer.TimerState

/** What a button on the widget does. */
enum class Act { START, PAUSE, RESUME, STOP, FINISH, SKIP }

/** What the widget shows: the time, whether it is running and which way, and its one or two buttons. */
data class Face(val phase: Phase, val tag: String, val ms: Long, val running: Boolean, val up: Boolean, val main: Act, val other: Act?)

fun face(state: TimerState, now: Moment): Face {
    val run = state.run
    if (run == null) {
        val up = state.up && state.next == Phase.FOCUS
        return Face(state.next, if (state.next == Phase.FOCUS) state.tag else "", if (up) 0 else state.lengths.of(state.next) * MINUTE, false, up, Act.START, Act.SKIP.takeIf { state.next != Phase.FOCUS })
    }
    return Face(
        run.phase, run.tag, if (run.up) run.ran(now) else run.leftAt(now), !run.paused, run.up,
        if (run.paused) Act.RESUME else Act.PAUSE, if (run.up) Act.FINISH else Act.STOP,
    )
}
