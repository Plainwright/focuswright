package app.plainwright.focus.block

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.plainwright.common.theme.PlainwrightColors
import app.plainwright.common.theme.PlainwrightTheme
import app.plainwright.focus.FocusOrange
import app.plainwright.focus.FocusWrightApp
import app.plainwright.focus.R
import app.plainwright.focus.model.Phase
import app.plainwright.focus.model.clock
import app.plainwright.focus.model.clockUp
import kotlinx.coroutines.delay

/** What stands in front of an app that is closed for now: how long it still is, and the way back. */
class BlockActivity : ComponentActivity() {
    private val shown = mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        shown.value = intent.getStringExtra(APP).orEmpty()
        val app = application as FocusWrightApp
        setContent {
            PlainwrightTheme(accent = FocusOrange, onAccent = PlainwrightColors.Ink) {
                BackHandler { home() }
                val state by app.timer.state.collectAsStateWithLifecycle()
                var now by remember { mutableStateOf(app.timer.now()) }
                // Counts from when it came up, so that the way in is never the quick one.
                var wait by remember(shown.value) { mutableIntStateOf(WAIT) }
                LaunchedEffect(shown.value) {
                    while (true) {
                        now = app.timer.now()
                        delay(1000)
                        if (wait > 0) wait--
                    }
                }
                val run = state.run
                LaunchedEffect(run == null || run.phase != Phase.FOCUS || run.paused) { if (run == null || run.phase != Phase.FOCUS || run.paused) finish() }
                Surface(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    ) {
                        Text(if (run == null) "" else if (run.up) clockUp(run.ran(now)) else clock(run.leftAt(now)), style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        Text(stringResource(R.string.closed_for_now, remember(shown.value) { label(shown.value) }), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Text(run?.note?.ifEmpty { null }?.let { stringResource(R.string.you_wanted, it) } ?: stringResource(R.string.closed_note), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                        Button(onClick = ::home, modifier = Modifier.padding(top = 20.dp).widthIn(max = 420.dp).fillMaxWidth().height(60.dp), shape = MaterialTheme.shapes.large) {
                            Text(stringResource(R.string.back_to_work), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = { Blocker.pass(shown.value, SystemClock.elapsedRealtime()); finish() }, enabled = wait == 0) {
                            Text(if (wait > 0) stringResource(R.string.let_me_in_wait, wait) else stringResource(R.string.let_me_in))
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        shown.value = intent.getStringExtra(APP).orEmpty()
    }

    private fun label(app: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(app, 0)).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        app
    }

    private fun home() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    companion object {
        private const val APP = "app"
        private const val WAIT = 10

        fun show(context: Context, app: String) = context.startActivity(
            Intent(context, BlockActivity::class.java).putExtra(APP, app).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NO_ANIMATION),
        )
    }
}
