package app.plainwright.focus.sound

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Process
import androidx.core.content.ContextCompat
import kotlin.concurrent.thread

/** Plays one [Sound], coming in and going out softly. It stops for music, for a call, and when headphones are pulled out. */
class Player(private val context: Context) {
    private val manager = context.getSystemService(AudioManager::class.java)
    private var playing: Playing? = null

    /** Goes on by itself after a call or a spoken direction, but not after someone started music. */
    @Volatile private var held = false
    @Volatile var volume = 0.6f

    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(attributes).setOnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> held = false
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> held = true
            AudioManager.AUDIOFOCUS_LOSS -> play(null)
        }
    }.build()

    private val unplugged = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = play(null)
    }

    /** Plays [sound] instead of what was playing, or nothing. The same one simply goes on. */
    @Synchronized fun play(sound: Sound?) {
        val now = playing
        if (now?.sound == sound) return
        now?.stopping = true
        playing = null
        if (sound == null) {
            manager.abandonAudioFocusRequest(focus)
            runCatching { context.unregisterReceiver(unplugged) }
            return
        }
        if (now == null) {
            if (manager.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return
            ContextCompat.registerReceiver(context, unplugged, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), ContextCompat.RECEIVER_NOT_EXPORTED)
        }
        held = false
        playing = Playing(sound).also { it.start() }
    }

    private inner class Playing(val sound: Sound) {
        @Volatile var stopping = false

        fun start() = thread(name = "sound", isDaemon = true) {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            val least = AudioTrack.getMinBufferSize(Noise.RATE, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT)
            // Half a second ahead, so that the phone can sleep between and a busy moment isn't heard.
            val track = runCatching {
                AudioTrack.Builder().setAudioAttributes(attributes)
                    .setAudioFormat(AudioFormat.Builder().setSampleRate(Noise.RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build())
                    .setBufferSizeInBytes(maxOf(least, Noise.RATE * 2)).build()
            }.getOrNull() ?: return@thread
            try {
                val noise = Noise(sound)
                val numbers = FloatArray(4096)
                val out = ShortArray(numbers.size)
                var level = 0f
                track.play()
                while (!stopping || level > 0.0005f) {
                    noise.fill(numbers)
                    val to = if (stopping || held) 0f else volume * volume
                    for (i in numbers.indices) {
                        // About a third of a second to get there.
                        if (i and 1 == 0) level += (to - level) * 0.0002f
                        out[i] = (numbers[i] * level * 32_000).toInt().toShort()
                    }
                    if (track.write(out, 0, out.size) < 0) break
                }
                track.stop()
            } catch (_: IllegalStateException) {
                // The phone took the speaker away.
            } finally {
                track.release()
            }
        }
    }
}
