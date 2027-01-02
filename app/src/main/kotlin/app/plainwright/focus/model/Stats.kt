package app.plainwright.focus.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToLong

/** A stretch of days to look back on. */
enum class Span { WEEK, MONTH, YEAR }

/** One span, such as this week: its first day, and the day after its last. */
data class Period(val span: Span, val from: LocalDate, val until: LocalDate) {
    fun earlier() = of(span, from.minusDays(1), from.dayOfWeek)

    fun later() = of(span, until, from.dayOfWeek)

    /** How many bars it has: a day each, or a month each for a year. */
    val bars: Int get() = if (span == Span.YEAR) 12 else ChronoUnit.DAYS.between(from, until).toInt()

    /** Which bar [day] belongs to. */
    fun bar(day: LocalDate): Int = if (span == Span.YEAR) day.monthValue - 1 else ChronoUnit.DAYS.between(from, day).toInt()

    /** The first day of a bar. */
    fun day(bar: Int): LocalDate = if (span == Span.YEAR) from.plusMonths(bar.toLong()) else from.plusDays(bar.toLong())

    companion object {
        /** The span that [day] is in. [first] is the day weeks start on, which only a week cares about. */
        fun of(span: Span, day: LocalDate, first: DayOfWeek): Period = when (span) {
            Span.WEEK -> day.with(TemporalAdjusters.previousOrSame(first)).let { Period(span, it, it.plusWeeks(1)) }
            Span.MONTH -> day.withDayOfMonth(1).let { Period(span, it, it.plusMonths(1)) }
            Span.YEAR -> day.withDayOfYear(1).let { Period(span, it, it.plusYears(1)) }
        }
    }
}

/** A session, as far as looking back is concerned. */
data class Done(val day: LocalDate, val focused: Long, val tag: String)

/** What a period comes to. [perDay] is over the days there was focus on, so a holiday doesn't pull it down. */
data class Summary(val total: Long, val sessions: Int, val days: Int, val perDay: Long, val bars: List<Long>, val tags: List<Pair<String, Long>>)

fun summary(period: Period, done: List<Done>): Summary {
    val inside = done.filter { it.day >= period.from && it.day < period.until }
    val bars = LongArray(period.bars)
    inside.forEach { bars[period.bar(it.day)] += it.focused }
    val total = inside.sumOf(Done::focused)
    val days = inside.map(Done::day).distinct().size
    val tags = inside.groupBy(Done::tag).map { (tag, list) -> tag to list.sumOf(Done::focused) }.sortedByDescending { it.second }
    return Summary(total, inside.size, days, if (days == 0) 0 else total / days, bars.toList(), tags)
}

/**
 * How much of the focus fell in each hour of the day. A session is spread over the hours it took, from [first] to [second] on the
 * clock, and [third] is how much of that was focus.
 */
fun byHour(sessions: List<Triple<LocalDateTime, LocalDateTime, Long>>): List<Long> {
    val hours = DoubleArray(24)
    for ((from, until, focused) in sessions) {
        val whole = ChronoUnit.MILLIS.between(from, until)
        if (whole <= 0) {
            hours[from.hour] += focused.toDouble()
            continue
        }
        var at = from
        while (at < until) {
            val next = minOf(at.truncatedTo(ChronoUnit.HOURS).plusHours(1), until)
            hours[at.hour] += focused.toDouble() * ChronoUnit.MILLIS.between(at, next) / whole
            at = next
        }
    }
    return hours.map { it.roundToLong() }
}

/** The hour from which two hours together had the most focus, or null when there was none. */
fun bestHours(hours: List<Long>): Int? = hours.indices.maxByOrNull { hours[it] + hours[(it + 1) % 24] }?.takeIf { hours.any { h -> h > 0 } }

/** How dark a day is in the picture of a year: 0 for nothing, up to 4 for the best days. */
fun shade(focused: Long, best: Long): Int = if (focused <= 0 || best <= 0) 0 else (focused * 4 / best).toInt().coerceIn(0, 3) + 1

/** The top of the chart for its highest bar: a round number of minutes, so that the line at half of it is one too. */
fun ceiling(highest: Long): Long {
    val minutes = (highest + MINUTE - 1) / MINUTE
    val step = listOf(10L, 20, 30, 60, 120, 240, 360, 480, 600, 900, 1200, 1800, 2400, 3600, 6000, 12000)
    return (step.firstOrNull { it >= minutes } ?: ((minutes + 5999) / 6000 * 6000)) * MINUTE
}
