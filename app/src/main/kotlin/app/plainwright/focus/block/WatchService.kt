package app.plainwright.focus.block

import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.ServiceCompat
import app.plainwright.focus.FocusWrightApp
import app.plainwright.focus.model.MINUTE
import app.plainwright.focus.timer.Notices
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Looks once a second which app is open, while a session runs and the screen is on, and puts [BlockActivity] in front of the ones that are
 * closed. All it learns is the name of the app; nothing of it is kept or leaves the phone.
 */
class WatchService : Service() {
    private var watching: Job? = null
    private val store by lazy { (application as FocusWrightApp).store }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ServiceCompat.startForeground(
            this, Notices.ID_BLOCKING, Notices.blocking(this, store.blocked.size),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0,
        )
        // Android may start it again by itself after closing the app; by then the session can be over.
        if (!Blocker.wanted(store, store.run) || !Blocker.allowed(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (watching?.isActive != true) watching = (application as FocusWrightApp).scope.launch { watch() }
        return START_STICKY
    }

    override fun onDestroy() {
        watching?.cancel()
        super.onDestroy()
    }

    @Suppress("DEPRECATION") // The new name of the same event needs Android 10.
    private suspend fun watch() {
        val usage = getSystemService(UsageStatsManager::class.java)
        val power = getSystemService(PowerManager::class.java)
        // What was opened a while ago may still be open.
        var from = System.currentTimeMillis() - 2 * 60 * MINUTE
        var open: String? = null
        val event = UsageEvents.Event()
        while (true) {
            if (power.isInteractive) {
                val now = System.currentTimeMillis()
                val events = usage.queryEvents(from, now)
                while (events?.getNextEvent(event) == true) if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) open = event.packageName
                // A little of the last second again: the phone writes these down late.
                from = now - 2000
                open?.let { app -> if (Blocker.closed(store, app, SystemClock.elapsedRealtime())) BlockActivity.show(this, app) }
                delay(1000)
            } else delay(3000)
        }
    }
}
