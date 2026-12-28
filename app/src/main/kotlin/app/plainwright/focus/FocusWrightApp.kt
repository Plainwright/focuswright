package app.plainwright.focus

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import app.plainwright.focus.data.FocusDatabase
import app.plainwright.focus.data.Store
import app.plainwright.focus.timer.FocusTimer
import app.plainwright.focus.timer.Notices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Holds the one timer, database and settings store the whole app shares. */
class FocusWrightApp : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val database: FocusDatabase by lazy { FocusDatabase.create(this) }
    val store: Store by lazy { Store(this) }
    val timer: FocusTimer by lazy { FocusTimer(this, store, database.sessions(), scope) }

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
    }
}
