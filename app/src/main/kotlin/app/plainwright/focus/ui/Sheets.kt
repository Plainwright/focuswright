package app.plainwright.focus.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import app.plainwright.focus.model.Lengths
import app.plainwright.focus.model.stepped

/** How long everything takes. Changes count from the next session or break on. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LengthsSheet(lengths: Lengths, up: Boolean, onUp: (Boolean) -> Unit, onChange: (Lengths) -> Unit, onClose: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onClose) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
            Text(stringResource(R.string.lengths), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
