package app.plainwright.focus.ui

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import app.plainwright.focus.BuildConfig
import app.plainwright.focus.FocusWrightApp
import app.plainwright.focus.R
import app.plainwright.focus.data.Backup
import app.plainwright.focus.model.Kept
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Backing up, restoring, and the sessions as a table: three lines for the menu. Files go through Android's own file picker, so no permission is needed. */
@Composable
internal fun backupMenu(app: FocusWrightApp, bar: SnackbarHostState): @Composable (close: () -> Unit) -> Unit {
    val scope = rememberCoroutineScope()
    val res = LocalResources.current
    fun say(text: String) = scope.launch { bar.showSnackbar(text) }

    suspend fun save(uri: Uri, text: suspend () -> String): Boolean = withContext(Dispatchers.IO) {
        runCatching { (app.contentResolver.openOutputStream(uri, "wt") ?: error("No file")).use { it.write(text().toByteArray()) } }.isSuccess
    }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(Backup.MIME_TYPE)) { uri ->
        if (uri != null) scope.launch {
            val sessions = app.database.sessions().all()
            val ok = save(uri) { Backup.write(Backup.Contents(sessions, app.tags(), app.store.timers), BuildConfig.VERSION_NAME, System.currentTimeMillis()) }
            say(if (ok) res.getQuantityString(R.plurals.backup_saved, sessions.size, sessions.size) else res.getString(R.string.backup_failed))
        }
    }
    val table = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) scope.launch { say(res.getString(if (save(uri) { Backup.table(app.database.sessions().all()) }) R.string.table_saved else R.string.backup_failed)) }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val read = withContext(Dispatchers.IO) { runCatching { Backup.read((app.contentResolver.openInputStream(uri) ?: error("No file")).use { it.readBytes() }.decodeToString()) }.getOrNull() }
            say(
                when (read) {
                    null -> res.getString(R.string.restore_cant_open)
                    Backup.Read.NotABackup, Backup.Read.OtherApp -> res.getString(R.string.restore_not_backup)
                    Backup.Read.Newer -> res.getString(R.string.restore_newer)
                    Backup.Read.Damaged -> res.getString(R.string.restore_damaged)
                    is Backup.Read.Ok -> {
                        val dao = app.database.sessions()
                        val new = Backup.missing(dao.all(), read.contents.sessions)
                        dao.addAll(new)
                        app.setTags((app.tags() + read.contents.tags).distinctBy { it.lowercase() })
                        app.store.timers = (app.store.timers + read.contents.timers).distinctBy { it.name.lowercase() }.take(Kept.MOST)
                        if (new.isEmpty()) res.getString(R.string.restore_nothing_new) else res.getQuantityString(R.plurals.restore_done, new.size, new.size)
                    }
                },
            )
        }
    }
    fun pick(launch: () -> Unit) = try { launch() } catch (_: ActivityNotFoundException) { say(res.getString(R.string.no_file_picker)); Unit }
    return { close ->
        DropdownMenuItem(text = { Text(stringResource(R.string.back_up)) }, onClick = { close(); pick { create.launch(Backup.fileName(System.currentTimeMillis())) } })
        DropdownMenuItem(text = { Text(stringResource(R.string.restore)) }, onClick = { close(); pick { open.launch(arrayOf(Backup.MIME_TYPE, "text/plain", "application/octet-stream")) } })
        DropdownMenuItem(text = { Text(stringResource(R.string.save_table)) }, onClick = { close(); pick { table.launch("FocusWright sessions.csv") } })
    }
}
