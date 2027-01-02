package app.plainwright.focus

import android.app.Application
import android.content.BroadcastReceiver
import androidx.compose.runtime.mutableStateOf
import app.plainwright.focus.data.FocusDatabase
import app.plainwright.focus.data.Store
import app.plainwright.focus.sound.Player
import app.plainwright.focus.timer.FocusTimer
import app.plainwright.focus.timer.Notices
import app.plainwright.focus.widget.FocusWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

/** Holds the one timer, database and settings store the whole app shares. */
class FocusWrightApp : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val database: FocusDatabase by lazy { FocusDatabase.create(this) }
    val store: Store by lazy { Store(this) }
    val timer: FocusTimer by lazy { FocusTimer(this, store, database.sessions(), scope) }

    val player: Player by lazy { Player(this).also { it.volume = store.volume } }

    private val tagList by lazy { mutableStateOf(store.tags ?: resources.getStringArray(R.array.first_tags).toList()) }

    /** The tags to pick from: the ones the app comes with until someone changes them. */
    fun tags(): List<String> = tagList.value

    fun setTags(tags: List<String>) {
        store.tags = tags
        tagList.value = tags
        if (timer.state.value.run == null && timer.state.value.tag !in tags) timer.tag("")
    }

    override fun onCreate() {
        super.onCreate()
        Notices.createChannels(this)
        // While the app runs, the widget follows the timer and the sessions.
        scope.launch { merge(timer.state, database.sessions().count()).conflate().collect { FocusWidget.refresh(this@FocusWrightApp) } }
    }

    /** Lets a broadcast end only after [saving] is done and the widget is drawn; Android may close the app right after. */
    fun finish(broadcast: BroadcastReceiver.PendingResult, saving: Job? = null) {
        scope.launch {
            try {
                saving?.join()
                FocusWidget.refresh(this@FocusWrightApp)
            } finally {
                broadcast.finish()
            }
        }
    }
}
