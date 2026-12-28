package app.plainwright.focus.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import app.plainwright.focus.model.Goal
import app.plainwright.focus.model.Kept
import app.plainwright.focus.model.Lengths
import app.plainwright.focus.model.Moment
import app.plainwright.focus.model.Phase
import app.plainwright.focus.model.Rounds
import app.plainwright.focus.model.Run
import app.plainwright.focus.sound.Sound

/** What has to survive the app being closed: the running count-down, what comes next, the lengths and the tags. */
class Store(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("focus", Context.MODE_PRIVATE)

    var lengths: Lengths
        get() = Lengths().let { d ->
            Lengths(prefs.getInt("focus", d.focus), prefs.getInt("short", d.short), prefs.getInt("long", d.long), prefs.getInt("rounds", d.rounds)).checked()
        }
        set(value) = prefs.edit { putInt("focus", value.focus); putInt("short", value.short); putInt("long", value.long); putInt("rounds", value.rounds) }

    var next: Phase
        get() = phase(prefs.getString("next", null))
        set(value) = prefs.edit { putString("next", value.name) }

    var rounds: Rounds
        get() = Rounds(prefs.getInt("round", 0), prefs.getLong("roundAt", 0))
        set(value) = prefs.edit { putInt("round", value.round); putLong("roundAt", value.at) }

    /** Whether sessions count up until they are stopped, instead of down. */
    var up: Boolean
        get() = prefs.getBoolean("up", false)
        set(value) = prefs.edit { putBoolean("up", value) }

    /** The chosen tag, empty for none. */
    var tag: String
        get() = prefs.getString("tag", "").orEmpty()
        set(value) = prefs.edit { putString("tag", value) }

    /** What the next session will be about; empty for nothing in particular. */
    var note: String
        get() = prefs.getString("note", "").orEmpty()
        set(value) = prefs.edit { putString("note", value) }

    var goal: Goal
        get() = Goal.unpack(prefs.getInt("goal", 0), prefs.getInt("goalDays", 127))
        set(value) = prefs.edit { putInt("goal", value.minutes); putInt("goalDays", value.pack()) }

    /** The apps that are closed during a session, by their package names. */
    var blocked: Set<String>
        get() = prefs.getStringSet("blocked", null)?.toSet().orEmpty()
        set(value) = prefs.edit { putStringSet("blocked", value) }

    var blocking: Boolean
        get() = prefs.getBoolean("blocking", false)
        set(value) = prefs.edit { putBoolean("blocking", value) }

    /** What plays with a session, or null for nothing. */
    var sound: Sound?
        get() = Sound.entries.firstOrNull { it.name == prefs.getString("sound", null) }
        set(value) = prefs.edit { putString("sound", value?.name) }

    /** How loud it plays, from 0 to 1, on top of the phone's own volume. */
    var volume: Float
        get() = prefs.getFloat("volume", 0.6f).coerceIn(0f, 1f)
        set(value) = prefs.edit { putFloat("volume", value) }

    /** The timers someone keeps, besides the ones the app comes with. */
    var timers: List<Kept>
        get() = Kept.parse(prefs.getString("timers", null))
        set(value) = prefs.edit { putString("timers", Kept.format(value)) }

    /** Every tag, in the order they were made; null until someone changes the ones the app comes with. */
    var tags: List<String>?
        get() = prefs.getString("tags", null)?.split('\n')?.filter(String::isNotBlank)
        set(value) = prefs.edit { putString("tags", value?.joinToString("\n")) }

    var run: Run?
        get() {
            if (!prefs.contains("run.phase")) return null
            val since = if (prefs.getBoolean("run.paused", true)) null
            else Moment(prefs.getLong("run.wall", 0), prefs.getLong("run.up", 0), prefs.getInt("run.boot", 0))
            return Run(
                phase(prefs.getString("run.phase", null)), prefs.getLong("run.length", 0), prefs.getLong("run.started", 0),
                prefs.getLong("run.left", 0), since, prefs.getString("run.tag", "").orEmpty(), prefs.getBoolean("run.open", false), prefs.getString("run.note", "").orEmpty(),
            )
        }
        // Written at once, not later: the alarm that ends it may find a new process.
        set(value) = prefs.edit(commit = true) {
            if (value == null) {
                RUN.forEach { remove("run.$it") }
            } else {
                putString("run.phase", value.phase.name)
                putLong("run.length", value.length)
                putLong("run.started", value.startedAt)
                putLong("run.left", value.left)
                putString("run.tag", value.tag)
                putBoolean("run.paused", value.paused)
                putBoolean("run.open", value.up)
                putString("run.note", value.note)
                value.since?.let { putLong("run.wall", it.wall); putLong("run.up", it.up); putInt("run.boot", it.boot) }
            }
        }

    private fun phase(name: String?) = Phase.entries.firstOrNull { it.name == name } ?: Phase.FOCUS

    private companion object {
        val RUN = listOf("phase", "length", "started", "left", "tag", "paused", "wall", "up", "boot", "open", "note")
    }
}
