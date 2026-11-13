package app.materialdrive.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JiggleTest {

    @Test
    fun at_rest_nothing_is_scaled() {
        val s = jiggleScale(0f)
        assertEquals(1f, s.x, 0f)
        assertEquals(1f, s.y, 0f)
    }

    @Test
    fun a_press_squeezes_height_more_than_width() {
        val s = jiggleScale(1f)
        assertTrue(s.y < 1f && s.x < 1f)
        assertTrue("height squeeze ${1f - s.y} vs width ${1f - s.x}", (1f - s.x) <= 0.5f * (1f - s.y))
    }

    @Test
    fun the_rebound_stretches_up_and_down_more_than_sideways() {
        val s = jiggleScale(-0.6f)
        assertTrue(s.y > 1f && s.x > 1f)
        assertTrue("height stretch ${s.y - 1f} vs width ${s.x - 1f}", (s.x - 1f) <= 0.5f * (s.y - 1f))
    }

    @Test
    fun strength_scales_the_whole_effect() {
        val full = jiggleScale(1f, 1f)
        val half = jiggleScale(1f, 0.5f)
        assertEquals((full.y - 1f) / 2f, half.y - 1f, 1e-5f)
        assertEquals((full.x - 1f) / 2f, half.x - 1f, 1e-5f)
    }
}

class QuickTapTest {

    @Test
    fun a_tap_too_short_to_squeeze_still_starts_from_a_visible_squeeze() {
        assertTrue(releaseStart(0f) >= 0.6f)
    }

    @Test
    fun a_long_press_rebounds_from_where_it_got_to() {
        assertEquals(1f, releaseStart(1f), 0f)
        assertEquals(0.9f, releaseStart(0.9f), 0f)
    }
}

class TiltTest {

    @Test
    fun each_tap_tilts_the_other_way() {
        assertTrue(jiggleTilt(1, 1f) > 0f)
        assertEquals(-jiggleTilt(1, 1f), jiggleTilt(-1, 1f), 0f)
    }

    @Test
    fun the_tilt_is_clearly_visible_on_main_buttons() {
        assertTrue(jiggleTilt(1, 1f) >= 8f)
    }

    @Test
    fun softer_controls_tilt_less() {
        assertEquals(jiggleTilt(1, 1f) * 0.5f, jiggleTilt(1, 0.5f), 1e-4f)
    }

    @Test
    fun selection_controls_are_close_to_full_strength() {
        assertTrue(SELECTION_JIGGLE >= 0.85f)
    }

    @Test
    fun the_units_choice_is_calmer_than_other_selections() {
        assertTrue(CHOICE_JIGGLE in 0.2f..0.5f)
    }
}
