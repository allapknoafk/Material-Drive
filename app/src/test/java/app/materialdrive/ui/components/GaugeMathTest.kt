package app.materialdrive.ui.components

import app.materialdrive.core.units.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GaugeMathTest {

    @Test
    fun ring_at_zero_is_a_gentle_visible_squiggle_that_drifts_slowly() {
        val p = ringParams(0f)
        assertEquals(0f, p.progress, 0f)
        assertTrue("amplitude ${p.amplitude}", p.amplitude in 0.3f..0.6f)
        assertTrue("wave speed ${p.waveSpeedDpPerS}", p.waveSpeedDpPerS in 8f..20f)
    }

    @Test
    fun ring_is_most_wavy_and_fastest_at_full_scale() {
        val p = ringParams(120f)
        assertEquals(1f, p.amplitude, 0.001f)
        assertTrue(p.waveSpeedDpPerS > 60f)
    }

    @Test
    fun ring_at_60_is_half_progress() {
        assertEquals(0.5f, ringParams(60f).progress, 1e-6f)
    }

    @Test
    fun ring_clamps_above_full_scale() {
        val p = ringParams(200f)
        assertEquals(1f, p.progress, 0f)
        assertTrue(p.amplitude <= 1f)
    }

    @Test
    fun wave_speed_increases_with_speed() {
        assertTrue(ringParams(30f).waveSpeedDpPerS < ringParams(60f).waveSpeedDpPerS)
        assertTrue(ringParams(60f).waveSpeedDpPerS < ringParams(120f).waveSpeedDpPerS)
    }

    @Test
    fun null_and_negative_speed_are_calm_like_zero() {
        assertEquals(ringParams(0f), ringParams(null))
        assertEquals(ringParams(0f), ringParams(-10f))
    }

    @Test
    fun speed_is_converted_to_mph_for_the_ring() {
        assertEquals(60.27f, speedMphFor(97, UnitSystem.KM)!!, 0.05f)
        assertEquals(60f, speedMphFor(60, UnitSystem.MILES)!!, 0f)
        assertNull(speedMphFor(null, UnitSystem.KM))
    }
}
