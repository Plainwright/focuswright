package app.plainwright.focus.timer

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.plainwright.focus.MainActivity
import app.plainwright.focus.R
import app.plainwright.focus.model.Moment
import app.plainwright.focus.model.Phase
import app.plainwright.focus.model.Run
import app.plainwright.focus.model.clock
import app.plainwright.focus.model.clockUp

/** The quiet notification that counts down, and the one that rings at the end. Without permission both are simply left out. */
object Notices {
    private const val RUNNING = "running"
    private const val DONE = "done"
    private const val ID_RUNNING = 1
    private const val ID_DONE = 2
    private const val BLOCKING = "blocking"
    const val ID_BLOCKING = 3
    private const val SOUND = "sound"
    const val ID_SOUND = 4

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(RUNNING, context.getString(R.string.channel_running), NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) },
        )
        manager.createNotificationChannel(
            NotificationChannel(DONE, context.getString(R.string.channel_done), NotificationManager.IMPORTANCE_HIGH).apply { enableVibration(true) },
        )
        manager.createNotificationChannel(NotificationChannel(SOUND, context.getString(R.string.channel_sound), NotificationManager.IMPORTANCE_MIN).apply { setShowBadge(false) })
        manager.createNotificationChannel(NotificationChannel(BLOCKING, context.getString(R.string.channel_blocking), NotificationManager.IMPORTANCE_MIN).apply { setShowBadge(false) })
    }

    /** Android wants one for as long as an app watches which other one is open. It is as quiet as they get. */
    fun blocking(context: Context, apps: Int): Notification = base(context, BLOCKING, context.resources.getQuantityString(R.plurals.blocking_apps, apps, apps)).setOngoing(true).setSilent(true).build()

    /** And one for as long as a sound plays. */
    fun sound(context: Context): Notification = base(context, SOUND, context.getString(R.string.sound_playing)).setOngoing(true).setSilent(true).build()

    fun allowed(context: Context): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun running(context: Context, run: Run?, now: Moment) {
        if (run == null) return NotificationManagerCompat.from(context).cancel(ID_RUNNING)
        val shown = if (run.up) clockUp(run.ran(now)) else clock(run.leftAt(now))
        val title = context.getString(name(run.phase)) + (run.note.ifEmpty { run.tag }).let { if (it.isEmpty()) "" else " · $it" }
        val builder = base(context, RUNNING, title).setOngoing(true).setSilent(true)
        if (run.paused) {
            builder.setContentText(context.getString(if (run.up) R.string.paused_after else R.string.paused_at, shown)).setShowWhen(false)
            builder.addAction(0, context.getString(R.string.resume), TimerReceiver.intent(context, TimerReceiver.ACTION_RESUME))
        } else {
            builder.setWhen(if (run.up) now.wall - run.ran(now) else now.wall + run.leftAt(now)).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(!run.up)
            builder.addAction(0, context.getString(R.string.pause), TimerReceiver.intent(context, TimerReceiver.ACTION_PAUSE))
        }
        builder.addAction(0, context.getString(if (run.up) R.string.finish else if (run.phase == Phase.FOCUS) R.string.stop else R.string.end_break), TimerReceiver.intent(context, TimerReceiver.ACTION_STOP))
        show(context, ID_RUNNING, builder)
    }

    fun done(context: Context, ended: Phase, next: Phase, minutes: Int) {
        val builder = base(context, DONE, context.getString(if (ended == Phase.FOCUS) R.string.session_done else R.string.break_done))
            .setAutoCancel(true).setCategory(NotificationCompat.CATEGORY_ALARM).setPriority(NotificationCompat.PRIORITY_HIGH)
        if (next == Phase.FOCUS) {
            builder.setContentText(context.getString(R.string.next_focus))
            builder.addAction(0, context.getString(R.string.start_focus), TimerReceiver.intent(context, TimerReceiver.ACTION_NEXT))
        } else {
            builder.setContentText(context.resources.getQuantityString(R.plurals.next_break, minutes, minutes))
            builder.addAction(0, context.getString(R.string.start_break), TimerReceiver.intent(context, TimerReceiver.ACTION_NEXT))
            builder.addAction(0, context.getString(R.string.skip_break), TimerReceiver.intent(context, TimerReceiver.ACTION_SKIP))
        }
        show(context, ID_DONE, builder)
    }

    fun clearDone(context: Context) = NotificationManagerCompat.from(context).cancel(ID_DONE)

    fun name(phase: Phase): Int = when (phase) {
        Phase.FOCUS -> R.string.focus
        Phase.SHORT_BREAK -> R.string.short_break
        Phase.LONG_BREAK -> R.string.long_break
    }

    private fun base(context: Context, channel: String, title: String) = NotificationCompat.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_stat_focus)
        .setColor(ContextCompat.getColor(context, R.color.focus_orange))
        .setContentTitle(title)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setContentIntent(
            PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            ),
        )

    @SuppressLint("MissingPermission") // allowed() is that check
    private fun show(context: Context, id: Int, builder: NotificationCompat.Builder) {
        if (allowed(context)) NotificationManagerCompat.from(context).notify(id, builder.build())
    }
}
