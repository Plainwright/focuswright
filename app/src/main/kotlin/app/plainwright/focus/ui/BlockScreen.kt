package app.plainwright.focus.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.plainwright.focus.FocusWrightApp
import app.plainwright.focus.R
import app.plainwright.focus.block.App
import app.plainwright.focus.block.Blocker
import app.plainwright.focus.block.apps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Which apps are closed during a session, and the two permissions that takes, each with what it is for. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockScreen(app: FocusWrightApp, onBack: () -> Unit) {
    val context = LocalContext.current
    var on by remember { mutableStateOf(app.store.blocking) }
    var chosen by remember { mutableStateOf(app.store.blocked) }
    var search by rememberSaveable { mutableStateOf("") }
    var sees by remember { mutableStateOf(Blocker.canSee(context)) }
    var covers by remember { mutableStateOf(Blocker.canCover(context)) }
    // Both are given in Android's settings, so they are looked up again on the way back.
    LifecycleResumeEffect(Unit) {
        sees = Blocker.canSee(context)
        covers = Blocker.canCover(context)
        app.timer.restore()
        onPauseOrDispose {}
    }
    val all by produceState<List<App>?>(null) { value = withContext(Dispatchers.IO) { apps(context) } }
    fun open(intent: Intent, plain: String) {
        // Some phones only have the list of all apps.
        try { context.startActivity(intent) } catch (_: ActivityNotFoundException) { runCatching { context.startActivity(Intent(plain)) } }
    }
    fun keep() {
        app.store.blocking = on
        app.store.blocked = chosen
        app.timer.restore()
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.block_apps), fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Row(Modifier.fillMaxWidth().toggleable(on, role = Role.Switch) { on = it; keep() }.padding(horizontal = 24.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.block_switch), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.block_note), style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(on, onCheckedChange = null, modifier = Modifier.padding(start = 16.dp))
                }
            }
            if (on) {
                if (!sees || !covers) item { Text(stringResource(R.string.two_permissions), Modifier.padding(horizontal = 24.dp, vertical = 8.dp), style = MaterialTheme.typography.bodyMedium) }
                item { Permission(R.string.usage_title, R.string.usage_why, sees) { open(Blocker.seeSettings(context), Settings.ACTION_USAGE_ACCESS_SETTINGS) } }
                item { Permission(R.string.cover_title, R.string.cover_why, covers) { open(Blocker.coverSettings(context), Settings.ACTION_MANAGE_OVERLAY_PERMISSION) } }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && (!sees || !covers)) item {
                    Text(stringResource(R.string.restricted), Modifier.padding(horizontal = 24.dp, vertical = 8.dp), style = MaterialTheme.typography.bodySmall)
                }
                item {
                    Text(pluralStringResource(R.plurals.blocked_count, chosen.size, chosen.size), Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(search, onValueChange = { search = it }, Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), singleLine = true, label = { Text(stringResource(R.string.search_apps)) })
                }
                val list = all
                if (list == null) item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
                // The picked ones first, as they were when the page was opened: a list that moves under the finger is no help.
                else items(list.filter { it.name.contains(search.trim(), ignoreCase = true) }.sortedByDescending { it.id in app.store.blocked && search.isBlank() }, key = App::id) { a ->
                    val picked = a.id in chosen
                    Row(
                        Modifier.fillMaxWidth().toggleable(picked, role = Role.Checkbox) { chosen = if (it) chosen + a.id else chosen - a.id; keep() }.padding(horizontal = 24.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(remember(a.id) { a.icon.toBitmap(96, 96).asImageBitmap() }, null, Modifier.size(40.dp))
                        Text(a.name, Modifier.weight(1f).padding(horizontal = 16.dp), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Checkbox(picked, onCheckedChange = null)
                    }
                }
            }
        }
    }
}

@Composable
private fun Permission(title: Int, why: Int, given: Boolean, onOpen: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
            Text(stringResource(why), style = MaterialTheme.typography.bodyMedium)
        }
        if (given) Icon(Icons.Default.CheckCircle, stringResource(R.string.given), Modifier.padding(start = 16.dp), tint = MaterialTheme.colorScheme.primary)
        else Button(onClick = onOpen, modifier = Modifier.padding(start = 16.dp)) { Text(stringResource(R.string.allow)) }
    }
}
