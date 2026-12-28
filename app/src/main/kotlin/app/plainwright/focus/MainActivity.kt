package app.plainwright.focus

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import app.plainwright.common.about.AboutPlainwrightScreen
import app.plainwright.common.theme.PlainwrightColors
import app.plainwright.common.theme.PlainwrightTheme
import app.plainwright.focus.model.named
import app.plainwright.focus.ui.BlockScreen
import app.plainwright.focus.ui.FocusScreen
import app.plainwright.focus.ui.StatsScreen

/** FocusWright's colour: orange, with ink text on top of it. */
val FocusOrange = Color(0xFFEA580C)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as FocusWrightApp
        if (savedInstanceState == null) take(intent)
        setContent {
            PlainwrightTheme(accent = FocusOrange, onAccent = PlainwrightColors.Ink) {
                var showAbout by rememberSaveable { mutableStateOf(false) }
                if (showAbout) {
                    BackHandler { showAbout = false }
                    AboutPlainwrightScreen(
                        appName = getString(R.string.app_name),
                        versionName = BuildConfig.VERSION_NAME,
                        repo = "focuswright",
                        onBack = { showAbout = false },
                    )
                } else {
                    var showStats by rememberSaveable { mutableStateOf(false) }
                    var showBlock by rememberSaveable { mutableStateOf(false) }
                    if (showBlock) {
                        BackHandler { showBlock = false }
                        BlockScreen(app, onBack = { showBlock = false })
                    } else if (showStats) {
                        BackHandler { showStats = false }
                        StatsScreen(app, onBack = { showStats = false })
                    } else {
                        FocusScreen(app, onStats = { showStats = true }, onBlock = { showBlock = true }, onAbout = { showAbout = true })
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        take(intent)
    }

    /** Text shared from another app, such as a task from TaskWright: the next session is about it. */
    private fun take(intent: Intent) {
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0 || intent.action != Intent.ACTION_SEND) return
        val name = named(intent.getStringExtra(Intent.EXTRA_TEXT) ?: intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty())
        if (name.isNotEmpty()) (application as FocusWrightApp).timer.note(name)
    }

    override fun onStart() {
        super.onStart()
        // The alarm may have been late or lost, such as after the phone restarted.
        (application as FocusWrightApp).timer.restore()
    }
}
