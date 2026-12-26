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

/** FocusWright's colour: orange, with ink text on top of it. */
val FocusOrange = Color(0xFFEA580C)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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
                    FocusHomeScreen(onAbout = { showAbout = true })
                }
            }
        }
    }
}
