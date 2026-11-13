package app.materialdrive.ui.drive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveRevealTest {

    @Test
    fun the_ripple_starts_at_full_size_and_settles_to_nothing() {
        assertEquals(40f, waveAmplitude(0f, 40f), 0.001f)
        assertEquals(0f, waveAmplitude(1f, 40f), 0.001f)
    }

    @Test
    fun the_ripple_lingers_and_fades_gradually() {
        // about a third of it is still there at the halfway point, and it never grows back
        assertEquals(14.14f, waveAmplitude(0.5f, 40f), 0.05f)
        var last = Float.MAX_VALUE
        for (i in 0..10) {
            val a = waveAmplitude(i / 10f, 40f)
            assertTrue("step $i", a <= last)
            last = a
        }
    }

    @Test
    fun a_spring_overshoot_past_one_gives_no_ripple_not_a_negative_one() {
        assertEquals(0f, waveAmplitude(1.12f, 40f), 0.001f)
        assertEquals(40f, waveAmplitude(-0.2f, 40f), 0.001f)
    }

    @Test
    fun the_screen_fades_in_and_is_solid_before_the_ripple_ends() {
        assertEquals(0f, waveAlpha(0f), 0.001f)
        assertEquals(0.8f, waveAlpha(0.5f), 0.001f)
        assertEquals(1f, waveAlpha(0.7f), 0.001f)
        assertEquals(1f, waveAlpha(1.1f), 0.001f)
    }

    @Test
    fun the_wave_travels_as_it_settles() {
        assertTrue(wavePhase(0.8f) > wavePhase(0.2f))
    }
}
