package app.plainwright.focus.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.plainwright.focus.FocusWrightApp
import app.plainwright.focus.R
import app.plainwright.focus.sound.Sound
import app.plainwright.focus.sound.SoundService

/** What plays with a session, and how loud. While this is open the chosen one can be heard, session or not. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundSheet(app: FocusWrightApp, chosen: Sound?, onClose: () -> Unit) {
    var volume by remember { mutableFloatStateOf(app.player.volume) }
    DisposableEffect(Unit) {
        // Back to what the timer wants: quiet, unless a session runs.
        onDispose { app.player.play(SoundService.wanted(app.store, app.store.run)) }
    }
    fun pick(sound: Sound?) {
        app.timer.sound(sound)
        app.player.play(sound)
    }
    ModalBottomSheet(onDismissRequest = onClose) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            Text(stringResource(R.string.sound), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(chosen == null, onClick = { pick(null) }, label = { Text(stringResource(R.string.no_sound)) })
                Sound.entries.forEach { sound -> FilterChip(chosen == sound, onClick = { pick(sound) }, label = { Text(stringResource(name(sound))) }) }
            }
            if (chosen != null) {
                val label = stringResource(R.string.volume)
                Text(label, Modifier.padding(top = 16.dp), style = MaterialTheme.typography.bodyLarge)
                Slider(volume, onValueChange = { volume = it; app.player.volume = it }, onValueChangeFinished = { app.store.volume = volume }, modifier = Modifier.semantics { contentDescription = label })
            }
            Text(stringResource(R.string.sound_note), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall)
        }
    }
}

internal fun name(sound: Sound): Int = when (sound) {
    Sound.RAIN -> R.string.sound_rain
    Sound.WAVES -> R.string.sound_waves
    Sound.WIND -> R.string.sound_wind
    Sound.FIRE -> R.string.sound_fire
    Sound.BROWN -> R.string.sound_brown
    Sound.PINK -> R.string.sound_pink
    Sound.WHITE -> R.string.sound_white
}
