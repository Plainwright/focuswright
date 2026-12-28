package app.plainwright.focus.block

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Process
import android.provider.Settings
import android.telecom.TelecomManager
import androidx.core.net.toUri
import app.plainwright.focus.data.Store
import app.plainwright.focus.model.MINUTE
import app.plainwright.focus.model.Phase
import app.plainwright.focus.model.Run
import java.util.concurrent.ConcurrentHashMap

/** Decides when other apps are closed: only while a session runs, only the apps someone picked, and only if both permissions are there. */
object Blocker {
    /** Until when someone let themselves into an app, on the phone's steady clock. Forgotten with the session. */
    private val passes = ConcurrentHashMap<String, Long>()

    fun wanted(store: Store, run: Run?): Boolean = store.blocking && store.blocked.isNotEmpty() && run != null && run.phase == Phase.FOCUS && !run.paused

    /** Starts or stops the watch, whichever fits. */
    fun sync(context: Context, store: Store, run: Run?) {
        val watch = Intent(context, WatchService::class.java)
        if (run == null) passes.clear()
        if (!wanted(store, run) || !allowed(context)) {
            context.stopService(watch)
            return
        }
        try {
            context.startForegroundService(watch)
        } catch (_: IllegalStateException) {
            // Android didn't let it start from the background. It starts when FocusWright is opened the next time.
        }
    }

    fun pass(app: String, now: Long) {
        passes[app] = now + PASS
    }

    fun closed(store: Store, app: String, now: Long): Boolean = app in store.blocked && (passes[app] ?: 0) <= now

    /** Whether it may see which app is open. */
    fun canSee(context: Context): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java)
        @Suppress("DEPRECATION") // The new name of the same thing needs Android 10.
        val mode = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Whether it may put its own screen in front of another app. */
    fun canCover(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun allowed(context: Context): Boolean = canSee(context) && canCover(context)

    fun seeSettings(context: Context): Intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, "package:${context.packageName}".toUri())

    fun coverSettings(context: Context): Intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri())

    const val PASS = 5 * MINUTE
}

/** An app that can be picked. */
class App(val name: String, val id: String, val icon: Drawable)

/** Everything with an icon in the app drawer, by name. The phone itself, its settings and the home screen always stay open. */
fun apps(context: Context): List<App> {
    val packages = context.packageManager
    val home = packages.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
    val phone = context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage
    val settings = packages.resolveActivity(Intent(Settings.ACTION_SETTINGS), 0)?.activityInfo?.packageName
    val open = setOfNotNull(context.packageName, home, phone, settings)
    return packages.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        .filter { it.activityInfo.packageName !in open }.distinctBy { it.activityInfo.packageName }
        .map { App(it.loadLabel(packages).toString(), it.activityInfo.packageName, it.loadIcon(packages)) }.sortedBy { it.name.lowercase() }
}
