package app.plainwright.focus.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.plainwright.focus.FocusWrightApp
import app.plainwright.focus.R
import app.plainwright.focus.model.Done
import app.plainwright.focus.model.MINUTE
import app.plainwright.focus.model.Period
import app.plainwright.focus.model.Span
import app.plainwright.focus.model.Summary
import app.plainwright.focus.model.ceiling
import app.plainwright.focus.model.reached
import app.plainwright.focus.model.summary
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.max
import kotlinx.coroutines.launch

/** Looking back: how long, on which days and on what. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(app: FocusWrightApp, onBack: () -> Unit) {
    var span by rememberSaveable { mutableStateOf(Span.WEEK) }
    // How many spans back from today.
    var back by rememberSaveable { mutableLongStateOf(0) }
    val today = LocalDate.now()
    val first = remember { WeekFields.of(Locale.getDefault()).firstDayOfWeek }
    val period = remember(span, back, today) { generateSequence(Period.of(span, today, first), Period::earlier).elementAt(back.toInt()) }
    val zone = ZoneId.systemDefault()
    val sessions by remember(period, zone) {
        app.database.sessions().between(period.from.atStartOfDay(zone).toInstant().toEpochMilli(), period.until.atStartOfDay(zone).toInstant().toEpochMilli())
    }.collectAsStateWithLifecycle(emptyList())
    val sum = remember(period, sessions) { summary(period, sessions.map { Done(Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate(), it.focused, it.tag) }) }

    val scope = rememberCoroutineScope()
    val bar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    Scaffold(
        snackbarHost = { SnackbarHost(bar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.stats), fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 560.dp)) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    Span.entries.forEachIndexed { i, s ->
                        SegmentedButton(span == s, onClick = { span = s; back = 0 }, shape = SegmentedButtonDefaults.itemShape(i, Span.entries.size)) {
                            Text(stringResource(when (s) { Span.WEEK -> R.string.week; Span.MONTH -> R.string.month; Span.YEAR -> R.string.year }))
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { back++ }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.earlier)) }
                    Text(title(period), Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { back-- }, enabled = back > 0) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.later)) }
                }
                Text(spell(sum.total), Modifier.padding(top = 12.dp), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.ExtraBold)
                Text(
                    pluralStringResource(R.plurals.sessions, sum.sessions, sum.sessions) + if (sum.days > 0) " · " + stringResource(R.string.per_day, spell(sum.perDay)) else "",
                    style = MaterialTheme.typography.bodyLarge,
                )
                val goal = remember { app.store.goal }
                val (hit, of) = reached(goal, period, sum.bars, today).takeIf { span != Span.YEAR } ?: (0 to 0)
                if (of > 0) Text(pluralStringResource(R.plurals.goal_days, of, hit, of), Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Bars(period, sum, today, if (span == Span.YEAR) 0 else goal.minutes * MINUTE)
                if (sum.tags.any { it.first.isNotEmpty() }) {
                    Text(stringResource(R.string.by_tag), Modifier.padding(top = 24.dp, bottom = 4.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    sum.tags.forEach { (tag, time) -> TagRow(tag.ifEmpty { stringResource(R.string.no_tag) }, time, sum.total) }
                }
                // Only for a week: a month of them is a long way to scroll.
                if (span == Span.WEEK && sessions.isNotEmpty()) {
                    Text(stringResource(R.string.sessions_title), Modifier.padding(top = 24.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val name = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL) }
                    sessions.asReversed().groupBy { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() }.forEach { (day, list) ->
                        Text(name.format(day), Modifier.padding(top = 14.dp, bottom = 4.dp), style = MaterialTheme.typography.labelLarge)
                        list.forEach { s -> SessionRow(s, onDelete = { scope.launch { app.database.sessions().removeAsking(it, bar, resources) } }) }
                    }
                }
            }
        }
    }
}

/** "21 to 27 Dec", "December 2026" or "2026", in the phone's own way of writing dates. */
@Composable
private fun title(period: Period): String {
    val locale = Locale.getDefault()
    return when (period.span) {
        Span.WEEK -> DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).let { stringResource(R.string.from_to, it.format(period.from), it.format(period.until.minusDays(1))) }
        Span.MONTH -> DateTimeFormatter.ofPattern("LLLL yyyy", locale).format(period.from).replaceFirstChar { it.titlecase(locale) }
        Span.YEAR -> period.from.year.toString()
    }
}

@Composable
private fun Bars(period: Period, sum: Summary, today: LocalDate, goal: Long) {
    val locale = Locale.getDefault()
    val top = ceiling(maxOf(sum.bars.max(), goal))
    val accent = MaterialTheme.colorScheme.primary
    val line = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
    val spoken = stringResource(R.string.chart, sum.bars.indices.filter { sum.bars[it] > 0 }.joinToString { i ->
        val day = period.day(i)
        val name = if (period.span == Span.YEAR) day.month.getDisplayName(TextStyle.FULL_STANDALONE, locale) else DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(day)
        "$name ${sum.bars[i] / 60_000}"
    })
    Column(Modifier.padding(top = 20.dp).clearAndSetSemantics { contentDescription = spoken }) {
        Box(Modifier.fillMaxWidth().height(180.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width / sum.bars.size
                val gap = (w * 0.25f).coerceAtMost(14.dp.toPx())
                for (share in if (sum.total == 0L) listOf(1f) else listOf(0f, 0.5f, 1f)) drawLine(line, Offset(0f, size.height * share), Offset(size.width, size.height * share), 1.dp.toPx())
                if (goal > 0) (size.height * (1 - goal.toFloat() / top)).let { y -> drawLine(accent.copy(alpha = 0.8f), Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()))) }
                sum.bars.forEachIndexed { i, time ->
                    if (time <= 0) return@forEachIndexed
                    val h = (size.height * time / top).coerceAtLeast(3.dp.toPx())
                    drawRoundRect(accent, Offset(i * w + gap / 2, size.height - h), Size(w - gap, h), CornerRadius(3.dp.toPx()))
                }
            }
            if (sum.total > 0 || goal > 0) Text(spell(top), Modifier.align(Alignment.TopEnd).padding(top = 2.dp), style = MaterialTheme.typography.labelSmall)
            if (sum.total == 0L) Text(stringResource(R.string.nothing_here), Modifier.align(Alignment.Center), style = MaterialTheme.typography.bodyMedium)
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.Start) {
            sum.bars.indices.forEach { i ->
                val day = period.day(i)
                val now = if (period.span == Span.YEAR) day.month == today.month && day.year == today.year else day == today
                val text = when (period.span) {
                    Span.WEEK -> day.dayOfWeek.getDisplayName(TextStyle.SHORT_STANDALONE, locale)
                    // Not all of them fit.
                    Span.MONTH -> if (day.dayOfMonth % 5 == 1 && day.dayOfMonth < 31) day.dayOfMonth.toString() else ""
                    Span.YEAR -> day.month.getDisplayName(TextStyle.NARROW_STANDALONE, locale)
                }
                // Under the thin bars of a month, a number is wider than its bar.
                Text(
                    text, Modifier.weight(1f).wrapContentWidth(unbounded = true), maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (now) FontWeight.ExtraBold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun TagRow(name: String, time: Long, total: Long) {
    val accent = MaterialTheme.colorScheme.primary
    val line = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
    Column(Modifier.padding(vertical = 8.dp)) {
        Row { Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge); Text(spell(time), style = MaterialTheme.typography.bodyLarge) }
        Canvas(Modifier.fillMaxWidth().padding(top = 6.dp).height(6.dp)) {
            drawRoundRect(line, cornerRadius = CornerRadius(size.height))
            if (total > 0) drawRoundRect(accent, size = Size(size.width * time / total, size.height), cornerRadius = CornerRadius(size.height))
        }
    }
}
