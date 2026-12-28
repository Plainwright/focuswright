package app.plainwright.focus.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import app.plainwright.focus.FocusWrightApp
import app.plainwright.focus.MainActivity
import app.plainwright.focus.R
import app.plainwright.focus.model.MINUTE
import app.plainwright.focus.model.Phase
import app.plainwright.focus.model.clock
import app.plainwright.focus.model.clockUp
import app.plainwright.focus.timer.Notices
import app.plainwright.focus.timer.TimerReceiver
import java.time.LocalDate
import java.time.ZoneId

/** The timer on the home screen. Android counts the seconds itself; the widget is only drawn again when something changes. */
class FocusWidget : AppWidgetProvider() {
    /** The first one placed, and all of them after the phone restarts: the alarm is gone then, so it is set again too. */
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val app = context.applicationContext as FocusWrightApp
        app.timer.restore()
        app.finish(goAsync())
    }

    companion object {
        /** Draws every widget as things are now. Costs nothing when there is none. */
        suspend fun refresh(app: FocusWrightApp) {
            val manager = AppWidgetManager.getInstance(app)
            val all = ComponentName(app, FocusWidget::class.java)
            if (manager.getAppWidgetIds(all).isEmpty()) return
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val total = app.database.sessions().total(today.atStartOfDay(zone).toInstant().toEpochMilli())
            // At midnight today's time starts at nothing again. It can wait until the phone wakes by itself.
            if (total > 0) app.getSystemService(AlarmManager::class.java)
                .set(AlarmManager.RTC, today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() + 1000, TimerReceiver.intent(app, TimerReceiver.ACTION_DAY))
            manager.updateAppWidget(all, views(app, total))
        }

        private fun views(app: FocusWrightApp, total: Long): RemoteViews {
            val now = app.timer.now()
            val face = face(app.timer.state.value, now)
            val views = RemoteViews(app.packageName, R.layout.widget_focus)
            val minutes = total / MINUTE
            val name = app.getString(Notices.name(face.phase)) + if (face.tag.isEmpty()) "" else " · ${face.tag}"
            val idle = app.timer.state.value.run == null
            views.setTextViewText(
                R.id.widget_title,
                if (!idle || face.phase != Phase.FOCUS || minutes == 0L) name
                else app.getString(R.string.widget_today, if (minutes < 60) app.getString(R.string.minutes, minutes) else app.getString(R.string.hours_minutes, minutes / 60, minutes % 60)),
            )
            views.setViewVisibility(R.id.widget_running, if (face.running) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.widget_still, if (face.running) View.GONE else View.VISIBLE)
            if (face.running) {
                views.setChronometerCountDown(R.id.widget_running, !face.up)
                views.setChronometer(R.id.widget_running, if (face.up) now.up - face.ms else now.up + face.ms, null, true)
            } else {
                views.setChronometer(R.id.widget_running, now.up, null, false)
                views.setTextViewText(R.id.widget_still, if (face.up) clockUp(face.ms) else clock(face.ms))
            }
            button(app, views, R.id.widget_main, face.main, face.phase)
            views.setViewVisibility(R.id.widget_other, if (face.other == null) View.GONE else View.VISIBLE)
            face.other?.let { button(app, views, R.id.widget_other, it, face.phase) }
            views.setOnClickPendingIntent(
                android.R.id.background,
                PendingIntent.getActivity(app, 0, Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
            return views
        }

        private fun button(app: FocusWrightApp, views: RemoteViews, id: Int, act: Act, phase: Phase) {
            val focus = phase == Phase.FOCUS
            val (icon, name, action) = when (act) {
                Act.START -> Triple(R.drawable.ic_widget_play, if (focus) R.string.start_focus else R.string.start_break, TimerReceiver.ACTION_NEXT)
                Act.RESUME -> Triple(R.drawable.ic_widget_play, R.string.resume, TimerReceiver.ACTION_RESUME)
                Act.PAUSE -> Triple(R.drawable.ic_widget_pause, R.string.pause, TimerReceiver.ACTION_PAUSE)
                Act.STOP -> Triple(R.drawable.ic_widget_stop, if (focus) R.string.stop else R.string.end_break, TimerReceiver.ACTION_STOP)
                Act.FINISH -> Triple(R.drawable.ic_widget_stop, R.string.finish, TimerReceiver.ACTION_STOP)
                Act.SKIP -> Triple(R.drawable.ic_widget_skip, R.string.skip_break, TimerReceiver.ACTION_SKIP)
            }
            views.setImageViewResource(id, icon)
            views.setContentDescription(id, app.getString(name))
            views.setOnClickPendingIntent(id, TimerReceiver.intent(app, action))
        }
    }
}
