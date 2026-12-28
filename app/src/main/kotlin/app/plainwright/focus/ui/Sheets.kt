package app.plainwright.focus.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.plainwright.focus.R
import app.plainwright.focus.data.Store
import app.plainwright.focus.model.Goal
import app.plainwright.focus.model.Kept
import app.plainwright.focus.model.Lengths
import app.plainwright.focus.model.MINUTE
import app.plainwright.focus.model.stepped
import java.time.format.TextStyle as JavaTextStyle
import java.time.temporal.WeekFields
import java.util.Locale
import kotlinx.coroutines.flow.map

/** How long everything takes. Changes count from the next session or break on. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LengthsSheet(store: Store, lengths: Lengths, up: Boolean, onUp: (Boolean) -> Unit, onChange: (Lengths) -> Unit, onClose: () -> Unit) {
    var kept by remember { mutableStateOf(store.timers) }
    var keeping by rememberSaveable { mutableStateOf(false) }
    val own = listOf(Kept(stringResource(R.string.timer_classic), Lengths()), Kept(stringResource(R.string.timer_long), Lengths(50, 10, 30, 3)), Kept(stringResource(R.string.timer_short), Lengths(15, 3, 15, 4)))
    ModalBottomSheet(onDismissRequest = onClose) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
            Text(stringResource(R.string.lengths), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            FlowRow(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                own.forEach { FilterChip(it.lengths == lengths, onClick = { onChange(it.lengths) }, label = { Text(it.name) }) }
                kept.forEach { timer ->
                    InputChip(
                        timer.lengths == lengths, onClick = { onChange(timer.lengths) }, label = { Text(timer.name) },
                        trailingIcon = {
                            Icon(Icons.Default.Close, stringResource(R.string.remove_tag, timer.name), Modifier.size(18.dp).clickable { kept = kept - timer; store.timers = kept })
                        },
                    )
                }
                if ((own + kept).none { it.lengths == lengths } && kept.size < Kept.MOST) AssistChip(onClick = { keeping = true }, label = { Text(stringResource(R.string.keep_timer)) }, leadingIcon = { Icon(Icons.Default.Add, null, Modifier.size(18.dp)) })
            }
            val minutes = R.string.minutes
            Stepper(stringResource(R.string.focus), stringResource(minutes, lengths.focus), lengths.focus, Lengths.FOCUS, 5) { onChange(lengths.copy(focus = it)) }
            Stepper(stringResource(R.string.short_break), stringResource(minutes, lengths.short), lengths.short, Lengths.SHORT, 1) { onChange(lengths.copy(short = it)) }
            Stepper(stringResource(R.string.long_break), stringResource(minutes, lengths.long), lengths.long, Lengths.LONG, 5) { onChange(lengths.copy(long = it)) }
            Stepper(stringResource(R.string.rounds), lengths.rounds.toString(), lengths.rounds, Lengths.ROUNDS, 1) { onChange(lengths.copy(rounds = it)) }
            Row(Modifier.fillMaxWidth().toggleable(up, role = Role.Switch, onValueChange = onUp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.count_up), style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(R.string.count_up_note), style = MaterialTheme.typography.bodySmall)
                }
                Switch(up, onCheckedChange = null)
            }
            Text(stringResource(R.string.lengths_note), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall)
        }
    }
    if (keeping) KeepDialog(
        onDone = { name ->
            kept = kept.filterNot { it.name.equals(name, ignoreCase = true) } + Kept(name, lengths)
            store.timers = kept
            keeping = false
        },
        onClose = { keeping = false },
    )
}

@Composable
private fun KeepDialog(onDone: (String) -> Unit, onClose: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.keep_timer_title)) },
        text = {
            OutlinedTextField(
                text, onValueChange = { text = it.replace("\n", " ").take(24) }, singleLine = true, label = { Text(stringResource(R.string.name_label)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { if (text.isNotBlank()) onDone(text.trim()) }),
            )
        },
        confirmButton = { TextButton(onClick = { onDone(text.trim()) }, enabled = text.isNotBlank()) { Text(stringResource(R.string.keep)) } },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun Stepper(label: String, shown: String, value: Int, range: IntRange, step: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        IconButton(onClick = { onChange(stepped(value, -step, range)) }, enabled = value > range.first) {
            Icon(Icons.Default.Remove, stringResource(R.string.less_of, label))
        }
        Text(shown, Modifier.widthIn(min = 64.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
        IconButton(onClick = { onChange(stepped(value, step, range)) }, enabled = value < range.last) {
            Icon(Icons.Default.Add, stringResource(R.string.more_of, label))
        }
    }
}

/** How much focus someone wants a day, and on which days. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalSheet(goal: Goal, onChange: (Goal) -> Unit, onClose: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onClose) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            Text(stringResource(R.string.daily_goal), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Stepper(stringResource(R.string.goal_a_day), if (goal.minutes == 0) stringResource(R.string.no_goal) else spell(goal.minutes * MINUTE), goal.minutes, 0..Goal.MOST, 15) { onChange(goal.copy(minutes = it)) }
            if (goal.minutes > 0) {
                val locale = Locale.getDefault()
                val first = WeekFields.of(locale).firstDayOfWeek
                FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (0L..6).map(first::plus).forEach { day -> FilterChip(day in goal.days, onClick = { onChange(goal.toggle(day)) }, label = { Text(day.getDisplayName(JavaTextStyle.SHORT_STANDALONE, locale)) }) }
                }
            }
            Text(stringResource(R.string.goal_note), Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun NameDialog(note: String, onDone: (String) -> Unit, onClose: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(note) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.name_title)) },
        text = {
            OutlinedTextField(
                text, onValueChange = { text = it.replace("\n", " ").take(80) }, singleLine = true, label = { Text(stringResource(R.string.name_label)) }, supportingText = { Text(stringResource(R.string.name_note)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { onDone(text.trim()) }),
            )
        },
        confirmButton = { TextButton(onClick = { onDone(text.trim()) }) { Text(stringResource(R.string.done)) } },
        dismissButton = { TextButton(onClick = { onDone("") }) { Text(stringResource(R.string.no_name)) } },
    )
}

@Composable
fun TagsDialog(tags: List<String>, onDone: (List<String>) -> Unit, onClose: () -> Unit) {
    var list by rememberSaveable { mutableStateOf(tags) }
    var text by rememberSaveable { mutableStateOf("") }
    val added = { text.trim().take(24).let { t -> if (t.isEmpty() || list.any { it.equals(t, ignoreCase = true) }) list else list + t } }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.edit_tags)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                list.forEach { tag ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(tag, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        IconButton(onClick = { list = list - tag }) { Icon(Icons.Default.Close, stringResource(R.string.remove_tag, tag)) }
                    }
                }
                OutlinedTextField(
                    value = text, onValueChange = { text = it.replace("\n", "") }, singleLine = true, label = { Text(stringResource(R.string.new_tag)) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { list = added(); text = "" }),
                    trailingIcon = { IconButton(onClick = { list = added(); text = "" }) { Icon(Icons.Default.Add, stringResource(R.string.add_tag)) } },
                )
            }
        },
        confirmButton = { TextButton(onClick = { onDone(added()) }) { Text(stringResource(R.string.done)) } },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) } },
    )
}
