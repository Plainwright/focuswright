package app.plainwright.focus.timer

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import app.plainwright.focus.block.Blocker
import app.plainwright.focus.data.Session
import app.plainwright.focus.data.SessionDao
import app.plainwright.focus.data.Store
import app.plainwright.focus.model.Goal
import app.plainwright.focus.model.Lengths
import app.plainwright.focus.model.MINUTE
import app.plainwright.focus.model.Moment
import app.plainwright.focus.model.Phase
import app.plainwright.focus.model.Run
import app.plainwright.focus.model.stepped
import app.plainwright.focus.sound.Sound
import app.plainwright.focus.sound.SoundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Everything the screen shows about the timer. [round] sessions of [Lengths.rounds] are done; [next] is what Start begins. */
data class TimerState(val run: Run?, val next: Phase, val round: Int, val lengths: Lengths, val tag: String, val up: Boolean, val note: String = "", val goal: Goal = Goal(), val sound: Sound? = null)

/** The one timer. The screen, the notification's buttons and the alarm all go through here, so they can't disagree. */
class FocusTimer(private val context: Context, private val store: Store, private val sessions: SessionDao, private val scope: CoroutineScope) {
    private val flow = MutableStateFlow(read())
    val state: StateFlow<TimerState> = flow

    fun now() = Moment(
        System.currentTimeMillis(), SystemClock.elapsedRealtime(),
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0),
    )

    @Synchronized fun start(phase: Phase = store.next) {
        if (store.run != null) return
        // The next one after a long pause is a session, whatever was offered then.
        set(if (phase == Phase.FOCUS && store.up) Run.open(now(), store.tag, store.note) else Run.start(phase, store.lengths.of(phase), now(), if (phase == Phase.FOCUS) store.tag else "", if (phase == Phase.FOCUS) store.note else ""))
    }

    @Synchronized fun pause() {
        settle()
        store.run?.let { set(it.pause(now())) }
    }

    @Synchronized fun resume() {
        store.run?.let { set(it.resume(now())) }
    }

    /** Ends it early, or at all when it counts up. A session of a minute or more counts for the time it had. */
    @Synchronized fun stop(): Job? {
        settle()?.let { return it }
        val run = store.run ?: return null
        val now = now()
        val focused = run.ran(now)
        val job = if (run.phase == Phase.FOCUS && focused >= MINUTE) keep(run, now.wall, focused, finished = run.up) else null
        // A break cut short is over, and a session cut short is offered again. One that counted up has earned its break.
        if (run.phase == Phase.FOCUS && !run.up || focused < MINUTE && run.up) {
            store.next = Phase.FOCUS
        } else {
            val (next, rounds) = store.rounds.after(run.phase, now.wall, store.lengths.rounds)
            store.next = next
            store.rounds = rounds
        }
        set(null)
        return job
    }

    /** Not taking the break that is offered. */
    @Synchronized fun skip() {
        val next = store.next
        if (store.run != null || next == Phase.FOCUS) return
        store.rounds = store.rounds.after(next, now().wall, store.lengths.rounds).second
        store.next = Phase.FOCUS
        Notices.clearDone(context)
        flow.value = read()
    }

    /**
     * Ends the count-down if its time is up, however long ago, and says so. The alarm calls it, and so does the screen when it
     * reaches zero; whichever is second finds nothing left to do. The job is done once the session is saved.
     */
    @Synchronized fun settle(): Job? {
        val run = store.run ?: return null
        val now = now()
        if (!run.done(now)) return null
        val ended = now.wall + run.rest(now)
        val (next, rounds) = store.rounds.after(run.phase, ended, store.lengths.rounds)
        store.rounds = rounds
        store.next = next
        set(null)
        // Someone who opens the app hours later doesn't need the bell.
        if (now.wall - ended < LATE) Notices.done(context, run.phase, next, store.lengths.of(next))
        return if (run.phase == Phase.FOCUS) keep(run, ended, run.length, finished = true) else scope.launch {}
    }

    @Synchronized fun lengths(value: Lengths) {
        store.lengths = value.checked()
        flow.value = read()
    }

    /** From the next session on, count up or down. */
    @Synchronized fun up(value: Boolean) {
        store.up = value
        flow.value = read()
    }

    /** The - and + next to the time: five minutes at a time. */
    @Synchronized fun step(by: Int) = lengths(store.lengths.let { it.copy(focus = stepped(it.focus, by, Lengths.FOCUS)) })

    @Synchronized fun tag(value: String) {
        store.tag = value
        // Choosing a tag while a session runs means that session.
        store.run?.let { if (it.phase == Phase.FOCUS) store.run = it.copy(tag = value) }
        flow.value = read()
    }

    /** What the session that runs, or else the next one, is about. It stays for the ones after it until it is changed. */
    @Synchronized fun note(value: String) {
        store.note = value
        store.run?.let { if (it.phase == Phase.FOCUS) store.run = it.copy(note = value) }
        store.run?.let { Notices.running(context, it, now()) }
        flow.value = read()
    }

    @Synchronized fun goal(value: Goal) {
        store.goal = value
        flow.value = read()
    }

    /** What plays with a session, or nothing. */
    @Synchronized fun sound(value: Sound?) {
        store.sound = value
        SoundService.sync(context, store, store.run)
        flow.value = read()
    }

    /** Puts the notification and alarm back after an update or when the app was stopped. */
    @Synchronized fun restore() {
        if (settle() == null) store.run?.let(::announce)
    }

    private fun set(run: Run?) {
        store.run = run
        Notices.clearDone(context)
        announce(run)
        flow.value = read()
    }

    private fun announce(run: Run?) {
        val now = now()
        Alarm.set(context, run?.takeUnless(Run::paused)?.let { now.up + it.leftAt(now) })
        Notices.running(context, run, now)
        Blocker.sync(context, store, run)
        SoundService.sync(context, store, run)
    }

    private fun keep(run: Run, ended: Long, focused: Long, finished: Boolean) = scope.launch {
        sessions.add(Session(startedAt = run.startedAt, endedAt = ended, focused = focused, planned = if (run.up) 0 else run.length, tag = run.tag, finished = finished, note = run.note))
    }

    private fun read() = TimerState(store.run, store.next, store.rounds.now(System.currentTimeMillis()), store.lengths, store.tag, store.up, store.note, store.goal, store.sound)

    private companion object {
        const val LATE = 10 * MINUTE
    }
}
