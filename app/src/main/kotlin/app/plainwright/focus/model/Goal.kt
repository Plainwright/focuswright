package app.plainwright.focus.model

import java.time.DayOfWeek
import java.time.LocalDate

/** How many [minutes] of focus someone wants on each of [days]; 0 for no goal. */
data class Goal(val minutes: Int = 0, val days: Set<DayOfWeek> = DayOfWeek.entries.toSet()) {
    /** The goal for one day in milliseconds, or 0 when there is none that day. */
    fun on(day: LocalDate): Long = if (day.dayOfWeek in days) minutes * MINUTE else 0

    /** A quarter of an hour more or less, from none to twelve hours. */
    fun step(by: Int): Goal = copy(minutes = stepped(minutes, by * 15, 0..MOST))

    /** With [day] added, or taken away if it was there. One day always stays. */
    fun toggle(day: DayOfWeek): Goal = copy(days = if (day !in days) days + day else if (days.size > 1) days - day else days)

    fun pack(): Int = days.sumOf { 1 shl it.ordinal }

    companion object {
        const val MOST = 720

        fun unpack(minutes: Int, days: Int): Goal {
            val set = DayOfWeek.entries.filter { days shr it.ordinal and 1 == 1 }.toSet()
            return Goal(minutes.coerceIn(0, MOST), set.ifEmpty { DayOfWeek.entries.toSet() })
        }
    }
}

/** How many of the days up to [today] had a goal, and on how many it was reached. [bars] is the focus of each day of [period]. */
fun reached(goal: Goal, period: Period, bars: List<Long>, today: LocalDate): Pair<Int, Int> {
    val days = bars.indices.filter { val day = period.day(it); day <= today && goal.on(day) > 0 }
    return days.count { bars[it] >= goal.on(period.day(it)) } to days.size
}

/** What someone wrote or shared as the name of a session: one line, and not too long. */
fun named(text: String): String = text.lines().firstOrNull(String::isNotBlank).orEmpty().replace(Regex("^[\\s\\-*\u2022\u2610\u2611\\[\\]]+"), "").trim().take(80)
