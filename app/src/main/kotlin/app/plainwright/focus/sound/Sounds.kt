package app.plainwright.focus.sound

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/** Something calm to hear while working. All of it is worked out on the phone as it plays: there are no recordings in the app. */
enum class Sound { RAIN, WAVES, WIND, FIRE, BROWN, PINK, WHITE }

/** The numbers of one [sound], for the left and the right ear, that never repeat. The same [seed] gives the same ones. */
class Noise(private val sound: Sound, seed: Int = Random.nextInt()) {
    private val left = Ear(sound, Random(seed))
    private val right = Ear(sound, Random(seed xor 0x5bd1e995))
    /** Waves and gusts come for both ears at once. */
    private val swell = Swell(Random(seed + 1), if (sound == Sound.WAVES) 7f to 13f else 4f to 11f)
    private val gust = Swell(Random(seed + 2), 9f to 23f)

    /** Fills [out] with left and right by turns, from -1 to 1. */
    fun fill(out: FloatArray) {
        for (i in 0 until out.size - 1 step 2) {
            val a = swell.next()
            val b = gust.next()
            out[i] = left.next(a, b)
            out[i + 1] = right.next(a, b)
        }
    }

    /** Goes softly up and down between 0 and 1, each time taking a number of seconds from [seconds]. */
    private class Swell(private val random: Random, private val seconds: Pair<Float, Float>) {
        private var at = 0f
        private var step = 0f
        private var from = 0.4f
        private var to = 0.4f

        init { turn() }

        private fun turn() {
            from = to
            to = if (from > 0.5f) random.nextFloat() * 0.3f else 0.65f + random.nextFloat() * 0.35f
            at = 0f
            step = 2f / (RATE * (seconds.first + random.nextFloat() * (seconds.second - seconds.first)))
        }

        fun next(): Float {
            at += step
            if (at >= 1f) turn()
            return from + (to - from) * (1 - cos(at * PI.toFloat())) / 2
        }
    }

    private class Ear(private val sound: Sound, private val random: Random) {
        private var b0 = 0f
        private var b1 = 0f
        private var b2 = 0f
        private var brown = 0f
        private var low = 0f
        private var soft = 0f
        private var band = 0f
        /** A drop or a crackle: how loud it still is, how it fades, and its tone. */
        private val loud = FloatArray(6)
        private val fade = FloatArray(6)
        private val turnBy = FloatArray(6)
        private val turn = FloatArray(6)
        private var nextOne = 0

        private fun white() = random.nextFloat() * 2 - 1

        /** Every octave as loud as the next, after Paul Kellet. */
        private fun pink(w: Float): Float {
            b0 = 0.99765f * b0 + w * 0.0990460f
            b1 = 0.96300f * b1 + w * 0.2965164f
            b2 = 0.57000f * b2 + w * 1.0526913f
            return (b0 + b1 + b2 + w * 0.1848f) * 0.16f
        }

        private fun brown(w: Float): Float {
            brown = brown * 0.9965f + w * 0.03f
            return brown * 1.05f
        }

        fun next(swell: Float, gust: Float): Float {
            val w = white()
            val out = when (sound) {
                Sound.WHITE -> w * 0.32f
                Sound.PINK -> pink(w) * 0.95f
                Sound.BROWN -> brown(w)
                Sound.RAIN -> {
                    // A hiss without its lowest part, and drops here and there.
                    val p = pink(w)
                    low += (p - low) * 0.03f
                    (p - low) * (0.75f + 0.25f * gust) + drops(chance = 90f, strength = 0.22f, from = 900f, to = 5200f, fadeMs = 5f)
                }
                Sound.WAVES -> {
                    // As a wave comes in it gets louder and brighter, and it goes out with a hiss.
                    val height = swell * swell
                    soft += (pink(w) * 1.6f - soft) * (0.02f + 0.5f * height)
                    brown(w) * (0.5f + 0.5f * gust) + soft * (0.12f + 0.88f * height)
                }
                Sound.WIND -> {
                    // A soft whistle that moves with the gusts.
                    val f = 2 * sin(PI.toFloat() * (160f + 520f * swell * swell) / RATE)
                    val input = pink(w)
                    low += f * band
                    val high = input - low - 0.55f * band
                    band += f * high
                    band * (0.35f + 1.25f * swell) + brown(w) * 0.7f
                }
                Sound.FIRE -> brown(w) * (0.9f + 0.6f * gust) + drops(chance = 7f, strength = 0.75f, from = 700f, to = 3800f, fadeMs = 3f)
            }
            // Rounded off rather than cut, should it ever get too loud.
            return tanh(out)
        }

        /** Short sounds that fade at once: about [chance] of them a second. */
        private fun drops(chance: Float, strength: Float, from: Float, to: Float, fadeMs: Float): Float {
            if (random.nextFloat() < chance / RATE) {
                val i = nextOne
                nextOne = (nextOne + 1) % loud.size
                loud[i] = strength * random.nextFloat().pow(3)
                fade[i] = exp(-1000f / (RATE * fadeMs * (0.5f + random.nextFloat() * 1.5f)))
                turnBy[i] = 2 * PI.toFloat() * (from + (to - from) * random.nextFloat()) / RATE
                turn[i] = 0f
            }
            var sum = 0f
            for (i in loud.indices) if (abs(loud[i]) > 0.0005f) {
                sum += sin(turn[i]) * loud[i]
                turn[i] += turnBy[i]
                loud[i] *= fade[i]
            }
            return sum
        }
    }

    companion object {
        const val RATE = 44_100
    }
}
