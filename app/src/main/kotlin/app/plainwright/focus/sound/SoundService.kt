package app.plainwright.focus.sound

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import app.plainwright.focus.FocusWrightApp
import app.plainwright.focus.data.Store
import app.plainwright.focus.model.Phase
import app.plainwright.focus.model.Run
import app.plainwright.focus.timer.Notices

/** Keeps the sound playing while another app is open or the screen is off. Android wants a notification for that. */
class SoundService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as FocusWrightApp
        ServiceCompat.startForeground(
            this, Notices.ID_SOUND, Notices.sound(this),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0,
        )
        val sound = wanted(app.store, app.store.run)
        app.player.play(sound)
        if (sound == null) stopSelf()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        (application as FocusWrightApp).player.play(null)
        super.onDestroy()
    }

    companion object {
        /** It plays with a session, and is quiet in breaks and pauses. */
        internal fun wanted(store: Store, run: Run?): Sound? = store.sound.takeIf { run != null && !run.paused && run.phase == Phase.FOCUS }

        /** Starts, changes or stops the sound, whatever fits what the timer does now. */
        fun sync(context: Context, store: Store, run: Run?) {
            val service = Intent(context, SoundService::class.java)
            if (wanted(store, run) == null) {
                context.stopService(service)
                return
            }
            try {
                context.startForegroundService(service)
            } catch (_: IllegalStateException) {
                // Android didn't let it start from the background. It starts when FocusWright is opened the next time.
            }
        }
    }
}
