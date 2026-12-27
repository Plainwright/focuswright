package app.plainwright.focus.timer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import app.plainwright.focus.FocusWrightApp
import kotlinx.coroutines.launch

/** Wakes the phone when the count-down ends, so nothing has to keep running until then. */
object Alarm {
    /** Rings at [at] on the phone's steady clock, instead of any alarm set before; null for none. */
    fun set(context: Context, at: Long?) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val pending = TimerReceiver.intent(context, TimerReceiver.ACTION_DONE)
        if (at == null) return manager.cancel(pending)
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
        if (exact) manager.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pending)
        else manager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pending)
    }
}

/** The alarm ringing, and the buttons on the notifications. Only FocusWright itself can send these. */
class TimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as FocusWrightApp
        val saving = when (intent.action) {
            ACTION_DONE -> app.timer.settle()
            ACTION_PAUSE -> { app.timer.pause(); null }
            ACTION_RESUME -> { app.timer.resume(); null }
            ACTION_STOP -> app.timer.stop()
            ACTION_NEXT -> { app.timer.start(); null }
            ACTION_SKIP -> { app.timer.skip(); null }
            Intent.ACTION_MY_PACKAGE_REPLACED -> { app.timer.restore(); null }
            else -> null
        } ?: return
        val pending = goAsync()
        app.scope.launch {
            try {
                saving.join()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_DONE = "app.plainwright.focus.DONE"
        const val ACTION_PAUSE = "app.plainwright.focus.PAUSE"
        const val ACTION_RESUME = "app.plainwright.focus.RESUME"
        const val ACTION_STOP = "app.plainwright.focus.STOP"
        const val ACTION_NEXT = "app.plainwright.focus.NEXT"
        const val ACTION_SKIP = "app.plainwright.focus.SKIP"

        fun intent(context: Context, action: String): PendingIntent = PendingIntent.getBroadcast(
            context, 0, Intent(context, TimerReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
