package app.plainwright.focus.sound

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

class NoiseTest {
    /** Half a minute of each: loud enough to hear, never too loud, not leaning to one side, and different in both ears. */
    @Test fun `every sound is a calm one`() = Sound.entries.forEach { sound ->
        val out = FloatArray(Noise.RATE * 2 * 30)
        Noise(sound, 7).fill(out)
        val loud = sqrt(out.sumOf { (it * it).toDouble() } / out.size)
        val lean = out.average()
        assertTrue("$sound is $loud loud", loud in 0.04..0.35)
        assertTrue("$sound leans $lean", abs(lean) < 0.03)
        assertTrue("$sound has a hole or a bang", out.all { it.isFinite() && abs(it) < 1f })
        // Never quiet for as long as a second, as a mistake in a filter would make it.
        for (s in 0 until 30) assertTrue("$sound is silent in second $s", (0 until 2000).any { abs(out[s * Noise.RATE * 2 + it]) > 0.003f })
        assertTrue("$sound is the same in both ears", (0 until 2000 step 2).any { abs(out[it] - out[it + 1]) > 0.001f })
    }

    @Test fun `the same seed gives the same sound`() {
        val a = FloatArray(1000).also { Noise(Sound.RAIN, 3).fill(it) }
        val b = FloatArray(1000).also { Noise(Sound.RAIN, 3).fill(it) }
        assertArrayEquals(a, b, 0f)
    }
}
