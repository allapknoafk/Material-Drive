package app.materialdrive.ui.theme

import app.materialdrive.core.settings.UiStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StyleTest {

    @Test
    fun only_animated_expressive_gets_expressive_motion() {
        assertTrue(expressiveMotion(UiStyle.EXPRESSIVE, animated = true))
        assertFalse(expressiveMotion(UiStyle.EXPRESSIVE, animated = false))
        assertFalse(expressiveMotion(UiStyle.MODERN, animated = true))
    }

    @Test
    fun modern_navigates_without_waiting_for_the_press() {
        assertEquals(200L, navDelayMs(UiStyle.EXPRESSIVE))
        assertEquals(0L, navDelayMs(UiStyle.MODERN))
    }
}
