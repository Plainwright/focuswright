package app.plainwright.focus.ui

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import app.plainwright.focus.FocusWrightApp
import app.plainwright.focus.R
import app.plainwright.focus.data.Session
import app.plainwright.focus.data.SessionDao
import app.plainwright.focus.model.MINUTE
import app.plainwright.focus.model.Moment
import app.plainwright.focus.model.Phase
import app.plainwright.focus.model.clock
import app.plainwright.focus.model.clockUp
import app.plainwright.focus.timer.Notices
import app.plainwright.focus.timer.TimerState
import app.plainwright.focus.widget.FocusWidget
import java.text.DateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusScreen(app: FocusWrightApp, onStats: () -> Unit, onBlock: () -> Unit, onAbout: () -> Unit) {
    val state by app.timer.state.collectAsStateWithLifecycle()
    var now by remember { mutableStateOf(app.timer.now()) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(state.run, owner) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = app.timer.now()
                val run = state.run
                if (run != null && run.done(now)) app.timer.settle()
                // Wakes just after the shown second changes; without a count-down, only to notice a new day.
                delay(if (run == null || run.paused) 20_000 else (if (run.up) 1000 - run.ran(now) % 1000 else run.leftAt(now) % 1000).coerceAtLeast(16) + 1)
            }
        }
    }
    val today = remember(now.wall / MINUTE) { LocalDate.now() }
    val sessions by remember(today) {
        app.database.sessions().since(today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())
    }.collectAsStateWithLifecycle(emptyList())

    var showLengths by rememberSaveable { mutableStateOf(false) }
    var showTags by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var big by rememberSaveable { mutableStateOf(false) }
    var asked by rememberSaveable { mutableStateOf(false) }
    var naming by rememberSaveable { mutableStateOf(false) }
    var showGoal by rememberSaveable { mutableStateOf(false) }
    var showSound by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    // Asked with the first session, when it is clear what it is for. The timer runs whatever the answer.
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { app.timer.restore() }
    val start = {
        app.timer.start()
        if (!asked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Notices.allowed(context)) {
            asked = true
            ask.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val scope = rememberCoroutineScope()
    val bar = remember { SnackbarHostState() }
    val resources = LocalResources.current

    val backups = backupMenu(app, bar)

    if (big) {
        BigClock(state.time(now), stringResource(if (state.run?.paused == true) R.string.paused else Notices.name(state.run?.phase ?: state.next)), minute = now.wall / MINUTE, onClose = { big = false })
        return
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name), fontWeight = FontWeight.ExtraBold) },
                actions = {
                    IconButton(onClick = onBlock) { Icon(Icons.Outlined.Block, stringResource(R.string.block_apps)) }
                    IconButton(onClick = onStats) { Icon(Icons.Outlined.BarChart, stringResource(R.string.stats)) }
                    IconButton(onClick = { showLengths = true }) { Icon(Icons.Outlined.Tune, stringResource(R.string.lengths)) }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, stringResource(R.string.more)) }
                        DropdownMenu(menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.daily_goal)) }, onClick = { menu = false; showGoal = true })
                            DropdownMenuItem(text = { Text(stringResource(R.string.big_clock)) }, onClick = { menu = false; big = true })
                            val widgets = remember { AppWidgetManager.getInstance(context) }
                            if (widgets.isRequestPinAppWidgetSupported) DropdownMenuItem(
                                text = { Text(stringResource(R.string.add_widget)) },
                                onClick = { menu = false; widgets.requestPinAppWidget(ComponentName(context, FocusWidget::class.java), null, null) },
                            )
                            DropdownMenuItem(text = { Text(stringResource(R.string.edit_tags)) }, onClick = { menu = false; showTags = true })
                            backups { menu = false }
                            DropdownMenuItem(text = { Text(stringResource(R.string.about)) }, onClick = { menu = false; onAbout() })
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(bar) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val focus = state.run?.phase?.let { it == Phase.FOCUS } ?: true
            val tags = @Composable {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Tags(app.tags(), state.tag, enabled = focus, onPick = app.timer::tag)
                    val note = state.run?.takeIf { focus }?.note ?: state.note
                    Row(Modifier.padding(horizontal = 12.dp)) {
                        TextButton(onClick = { naming = true }, Modifier.weight(1f, fill = false), enabled = focus) {
                            Icon(if (note.isEmpty()) Icons.Default.Add else Icons.Outlined.Edit, null, Modifier.padding(end = 8.dp).size(18.dp))
                            Text(note.ifEmpty { stringResource(R.string.name_session) }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        TextButton(onClick = { showSound = true }) {
                            Icon(if (state.sound == null) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp, null, Modifier.padding(end = 8.dp).size(18.dp))
                            Text(state.sound?.let { stringResource(name(it)) } ?: stringResource(R.string.sound), maxLines = 1)
                        }
                    }
                }
            }
            val dial = @Composable { Dial(state, now = { now }, onShorter = { app.timer.step(-5) }, onLonger = { app.timer.step(5) }) }
            val buttons = @Composable { Buttons(state, start, app.timer::pause, app.timer::resume, { app.timer.stop() }, app.timer::skip) }
            // On its side, the ring goes next to the buttons, so that Start is on the screen.
            if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { dial() }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(28.dp)) { tags(); buttons() }
            } else {
                tags()
                Spacer(Modifier.height(12.dp))
                dial()
                Spacer(Modifier.height(20.dp))
                buttons()
            }
            Spacer(Modifier.height(28.dp))
            Today(sessions, state.goal.on(today), onGoal = { showGoal = true }, onDelete = { scope.launch { app.database.sessions().removeAsking(it, bar, resources) } })
        }
    }
    if (showLengths) LengthsSheet(app.store, state.lengths, state.up, onUp = app.timer::up, onChange = app.timer::lengths, onClose = { showLengths = false })
    if (showSound) SoundSheet(app, state.sound, onClose = { showSound = false })
    if (naming) NameDialog(state.run?.note ?: state.note, onDone = { app.timer.note(it); naming = false }, onClose = { naming = false })
    if (showGoal) GoalSheet(state.goal, onChange = app.timer::goal, onClose = { showGoal = false })
    if (showTags) TagsDialog(app.tags(), onDone = { app.setTags(it); showTags = false }, onClose = { showTags = false })
}

@Composable
private fun Tags(tags: List<String>, chosen: String, enabled: Boolean, onPick: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        // A tag that was removed while it was chosen still shows until another is picked.
        (if (chosen.isEmpty() || chosen in tags) tags else tags + chosen).forEach { tag ->
            FilterChip(selected = tag == chosen, enabled = enabled, onClick = { onPick(if (tag == chosen) "" else tag) }, label = { Text(tag) })
        }
    }
}

/** The time on the dial: what is left, or what has passed when it counts up. */
private fun TimerState.time(now: Moment): String {
    val run = run ?: return if (up && next == Phase.FOCUS) clockUp(0) else clock(lengths.of(next) * MINUTE)
    return if (run.up) clockUp(run.ran(now)) else clock(run.leftAt(now))
}

/** The ring: full at the start and empty at the end, with the time that is left inside it. */
@Composable
private fun Dial(state: TimerState, now: () -> Moment, onShorter: () -> Unit, onLonger: () -> Unit) {
    val run = state.run
    val phase = run?.phase ?: state.next
    val length = run?.length ?: (state.lengths.of(phase) * MINUTE)
    val left = run?.leftAt(now()) ?: length
    val up = run?.up ?: (state.up && phase == Phase.FOCUS)
    val accent = if (phase == Phase.FOCUS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        // On its side, the phone is not even that high.
        val side = min(min(maxWidth * 0.78f, 320.dp), LocalConfiguration.current.screenHeightDp.dp * 0.66f)
        Box(Modifier.size(side), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 14.dp.toPx()
                val box = Size(size.width - stroke, size.height - stroke)
                val corner = Offset(stroke / 2, stroke / 2)
                drawArc(track, 0f, 360f, false, corner, box, style = Stroke(stroke))
                // Counting up, the ring goes round once an hour.
                val part = if (up) (run?.ran(now()) ?: 0) % (60 * MINUTE) / (60f * MINUTE) else if (length > 0) left.toFloat() / length else 0f
                if (part > 0f) drawArc(accent, -90f, 360f * part, false, corner, box, style = Stroke(stroke, cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(Notices.name(phase)), style = MaterialTheme.typography.titleMedium)
                val time = state.time(now())
                val spoken = stringResource(if (up) R.string.time_passed else R.string.time_left, time)
                Text(
                    time,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
                    style = TextStyle(fontSize = if (time.length > 5) 48.sp else 64.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum"),
                )
                when {
                    run?.paused == true -> Text(stringResource(R.string.paused), style = MaterialTheme.typography.bodyMedium)
                    run == null && up -> Text(stringResource(R.string.until_stopped), style = MaterialTheme.typography.bodyMedium)
                    run == null && phase == Phase.FOCUS -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedIconButton(onClick = onShorter) { Icon(Icons.Default.Remove, stringResource(R.string.shorter)) }
                        OutlinedIconButton(onClick = onLonger) { Icon(Icons.Default.Add, stringResource(R.string.longer)) }
                    }
                    else -> RoundDots(state, phase)
                }
            }
        }
    }
}

/** One dot for each session before the long break, filled for the ones done. */
@Composable
private fun RoundDots(state: TimerState, phase: Phase) {
    val total = state.lengths.rounds
    val done = state.round.coerceAtMost(total)
    val on = MaterialTheme.colorScheme.primary
    val off = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
    val spoken = stringResource(R.string.round_of, if (phase == Phase.FOCUS) (done + 1).coerceAtMost(total) else done, total)
    Canvas(Modifier.padding(top = 10.dp).size((total * 16).dp, 10.dp).clearAndSetSemantics { contentDescription = spoken }) {
        repeat(total) { i -> drawCircle(if (i < done) on else off, 4.dp.toPx(), Offset((i * 16 + 8).dp.toPx(), size.height / 2)) }
    }
}

@Composable
private fun Buttons(state: TimerState, onStart: () -> Unit, onPause: () -> Unit, onResume: () -> Unit, onStop: () -> Unit, onSkip: () -> Unit) {
    val run = state.run
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        when {
            run == null && state.next == Phase.FOCUS -> Big(stringResource(R.string.start_focus), onStart)
            run == null -> {
                OutlinedButton(onClick = onSkip, modifier = Modifier.height(56.dp)) { Text(stringResource(R.string.skip_break)) }
                Big(stringResource(R.string.start_break), onStart)
            }
            else -> {
                OutlinedButton(onClick = onStop, modifier = Modifier.height(56.dp)) {
                    Text(stringResource(if (run.up) R.string.finish else if (run.phase == Phase.FOCUS) R.string.stop else R.string.end_break))
                }
                Big(stringResource(if (run.paused) R.string.resume else R.string.pause), if (run.paused) onResume else onPause)
            }
        }
    }
}

@Composable
private fun Big(text: String, onClick: () -> Unit) = Button(onClick = onClick, modifier = Modifier.height(56.dp).widthIn(min = 140.dp)) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

@Composable
private fun Today(sessions: List<Session>, goal: Long, onGoal: () -> Unit, onDelete: (Session) -> Unit) {
    Column(Modifier.fillMaxWidth().widthIn(max = 560.dp).padding(horizontal = 20.dp)) {
        Text(stringResource(R.string.today), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (goal > 0) GoalBar(sessions.sumOf(Session::focused), goal, onGoal)
        if (sessions.isEmpty()) {
            Text(stringResource(R.string.today_empty), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium)
            return
        }
        Text(
            pluralStringResource(R.plurals.sessions, sessions.size, sessions.size) + " · " + spell(sessions.sumOf(Session::focused)),
            Modifier.padding(top = 4.dp, bottom = 8.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
        sessions.forEach { s -> SessionRow(s, onDelete) }
    }
}

/** How far today is on the way to the goal. */
@Composable
private fun GoalBar(done: Long, goal: Long, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
    val text = if (done >= goal) stringResource(R.string.goal_reached, spell(done)) else stringResource(R.string.goal_progress, spell(done), spell(goal))
    Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(onClick = onClick).padding(vertical = 8.dp)) {
        Text(text, style = MaterialTheme.typography.bodyLarge, fontWeight = if (done >= goal) FontWeight.Bold else FontWeight.Normal)
        Canvas(Modifier.fillMaxWidth().padding(top = 8.dp).height(10.dp)) {
            drawRoundRect(track, cornerRadius = CornerRadius(size.height))
            if (done > 0) drawRoundRect(accent, size = Size((size.width * done / goal).coerceIn(size.height, size.width), size.height), cornerRadius = CornerRadius(size.height))
        }
    }
}

/** Deletes a session at once, and offers to bring it back. */
internal suspend fun SessionDao.removeAsking(session: Session, bar: SnackbarHostState, resources: Resources) {
    remove(session)
    bar.currentSnackbarData?.dismiss()
    if (bar.showSnackbar(resources.getString(R.string.deleted), resources.getString(R.string.undo), duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) add(session)
}

/** What it was for, from when to when, and how long; with a button to delete it. */
@Composable
internal fun SessionRow(s: Session, onDelete: (Session) -> Unit) {
    val time = remember { DateFormat.getTimeInstance(DateFormat.SHORT) }
    HorizontalDivider()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text(s.note.ifEmpty { s.tag }.ifEmpty { stringResource(R.string.focus) }, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val range = stringResource(R.string.from_to, time.format(Date(s.startedAt)), time.format(Date(s.endedAt)))
            Text(listOfNotNull(s.tag.takeIf { it.isNotEmpty() && s.note.isNotEmpty() }, range, if (s.finished) null else stringResource(R.string.stopped_early)).joinToString(" · "), style = MaterialTheme.typography.bodySmall)
        }
        Text(spell(s.focused), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.End)
        IconButton(onClick = { onDelete(s) }) { Icon(Icons.Outlined.Delete, stringResource(R.string.delete_session)) }
    }
}

/** "50 min", "2 h" or "1 h 15 min". */
@Composable
internal fun spell(ms: Long): String {
    val minutes = ms / MINUTE
    return if (minutes < 60) stringResource(R.string.minutes, minutes) else if (minutes % 60 == 0L) stringResource(R.string.hours, minutes / 60) else stringResource(R.string.hours_minutes, minutes / 60, minutes % 60)
}
