package app.plainwright.focus.ui

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.plainwright.focus.R

/**
 * Only the time, as big as fits, on black, with the screen kept on: for a phone standing on the desk. A tap goes back.
 * It moves a little with every [minute], so that no part of the screen is lit all the time.
 */
@Composable
fun BigClock(time: String, note: String, minute: Long, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val activity = LocalActivity.current
    DisposableEffect(activity) {
        activity?.quiet(true)
        onDispose { activity?.quiet(false) }
    }
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color.Black).clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = stringResource(R.string.leave_clock), onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        // A digit is a little over half as wide as the letters are high.
        val size = min(maxWidth / (time.length * 0.62f), maxHeight * 0.6f)
        Column(Modifier.offset(((minute % 5) * 5 - 10).toInt().dp, ((minute % 7) * 8 - 24).toInt().dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(time, color = Color(0xFFF2EEE6), maxLines = 1, softWrap = false, style = TextStyle(fontSize = with(LocalDensity.current) { size.toSp() }, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum"))
            Text(note, Modifier.padding(top = 8.dp), color = Color(0x99F2EEE6), style = MaterialTheme.typography.titleMedium)
        }
    }
}

private fun Activity.quiet(on: Boolean) {
    val bars = WindowCompat.getInsetsController(window, window.decorView)
    if (on) {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars.hide(WindowInsetsCompat.Type.systemBars())
    } else {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        bars.show(WindowInsetsCompat.Type.systemBars())
    }
}
