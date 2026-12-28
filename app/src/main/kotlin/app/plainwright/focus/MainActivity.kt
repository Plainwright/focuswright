package app.plainwright.focus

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
import app.plainwright.focus.ui.FocusScreen
import app.plainwright.focus.ui.StatsScreen

/** FocusWright's colour: orange, with ink text on top of it. */
val FocusOrange = Color(0xFFEA580C)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as FocusWrightApp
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
                    if (showStats) {
                        BackHandler { showStats = false }
                        StatsScreen(app, onBack = { showStats = false })
                    } else {
                        FocusScreen(app, onStats = { showStats = true }, onAbout = { showAbout = true })
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // The alarm may have been late or lost, such as after the phone restarted.
        (application as FocusWrightApp).timer.restore()
    }
}
