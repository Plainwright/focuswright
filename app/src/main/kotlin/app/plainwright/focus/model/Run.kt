package app.plainwright.focus.model

/** What the timer is counting. */
enum class Phase { FOCUS, SHORT_BREAK, LONG_BREAK }

/**
 * A moment on both of the phone's clocks. [up] counts on through sleep and can't be changed by hand, but starts again when the phone
 * does; [boot] tells whether it did. [wall] is the clock people see.
 */
data class Moment(val wall: Long, val up: Long, val boot: Int) {
    /** Milliseconds from this moment to [now], from the steady clock whenever both are from the same start of the phone. */
    fun until(now: Moment): Long = (if (boot == now.boot) now.up - up else now.wall - wall).coerceAtLeast(0)
}

/**
 * One count-down. It never ticks: how much is left always follows from when it was set going, so it stays right while the app is
 * closed. [since] is null while it is paused, and [left] is what was left then. A run that counts [up] has no end of its own: its
 * [length] is only the most it may take, in case someone forgets it. [note] is what someone said they would do.
 */
data class Run(val phase: Phase, val length: Long, val startedAt: Long, val left: Long, val since: Moment?, val tag: String = "", val up: Boolean = false, val note: String = "") {
    val paused: Boolean get() = since == null

    /** May be below zero: that is how long ago it ended. */
    fun rest(now: Moment): Long = left - (since?.until(now) ?: 0)

    fun leftAt(now: Moment): Long = rest(now).coerceIn(0, length)

    /** How long it has run, without the pauses. */
    fun ran(now: Moment): Long = length - leftAt(now)

    fun done(now: Moment): Boolean = !paused && rest(now) <= 0

    fun pause(now: Moment): Run = if (paused) this else copy(left = leftAt(now), since = null)

    fun resume(now: Moment): Run = if (paused) copy(since = now) else this

    companion object {
        fun start(phase: Phase, minutes: Int, now: Moment, tag: String = "", note: String = ""): Run {
            val length = minutes * MINUTE
            return Run(phase, length, startedAt = now.wall, left = length, since = now, tag = tag, note = note)
        }

        /** Focus until it is stopped. */
        fun open(now: Moment, tag: String = "", note: String = "") = Run(Phase.FOCUS, FORGOTTEN, startedAt = now.wall, left = FORGOTTEN, since = now, tag = tag, up = true, note = note)

        private const val FORGOTTEN = 12 * 60 * MINUTE
    }
}

const val MINUTE = 60_000L

/** The lengths people choose, in minutes, and how many sessions come before a long break. */
data class Lengths(val focus: Int = 25, val short: Int = 5, val long: Int = 15, val rounds: Int = 4) {
    fun of(phase: Phase): Int = when (phase) {
        Phase.FOCUS -> focus
        Phase.SHORT_BREAK -> short
        Phase.LONG_BREAK -> long
    }

    fun checked() = Lengths(focus.coerceIn(FOCUS), short.coerceIn(SHORT), long.coerceIn(LONG), rounds.coerceIn(ROUNDS))

    companion object {
        val FOCUS = 1..180
        val SHORT = 1..30
        val LONG = 1..60
        val ROUNDS = 2..8
    }
}

/** Where someone is in a stretch of sessions: [round] sessions finished since the last long break, the last of them at [at]. */
data class Rounds(val round: Int = 0, val at: Long = 0) {
    /** A long pause starts a new stretch: yesterday's sessions don't earn a long break this morning. */
    fun now(wall: Long): Int = if (wall - at in 0..FORGET) round else 0

    /** What comes after [phase] ended at [wall], and the rounds from then on. */
    fun after(phase: Phase, wall: Long, rounds: Int): Pair<Phase, Rounds> = when (phase) {
        Phase.FOCUS -> {
            val done = now(wall) + 1
            (if (done >= rounds) Phase.LONG_BREAK else Phase.SHORT_BREAK) to Rounds(done, wall)
        }
        Phase.SHORT_BREAK -> Phase.FOCUS to copy(at = wall)
        Phase.LONG_BREAK -> Phase.FOCUS to Rounds(0, wall)
    }

    companion object {
        const val FORGET = 3 * 60 * MINUTE
    }
}

/** "25:00", or "1:05:00" from an hour on. A part of a second counts as a whole one, so it only shows 0:00 at the end. */
fun clock(ms: Long): String = seconds((ms.coerceAtLeast(0) + 999) / 1000)

/** The same for time that has passed: only whole seconds count. */
fun clockUp(ms: Long): String = seconds(ms.coerceAtLeast(0) / 1000)

private fun seconds(s: Long): String {
    val two = { n: Long -> n.toString().padStart(2, '0') }
    return if (s >= 3600) "${s / 3600}:${two(s / 60 % 60)}:${two(s % 60)}" else "${two(s / 60)}:${two(s % 60)}"
}

/** The next multiple of the step up or down, so 1 goes to 5 and 10, and back to 5 and 1. */
fun stepped(value: Int, by: Int, range: IntRange): Int {
    val step = kotlin.math.abs(by)
    val next = if (by > 0) (value / step + 1) * step else ((value - 1) / step) * step
    return next.coerceIn(range)
}
