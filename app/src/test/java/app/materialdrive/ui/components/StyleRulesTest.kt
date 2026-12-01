package app.materialdrive.ui.components

import app.materialdrive.core.settings.UiStyle
import app.materialdrive.ui.drive.DriveAlert
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StyleRulesTest {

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

    @Test
    fun readout_tone_follows_the_speed_alert() {
        assertEquals(ReadoutTone.NORMAL, readoutTone(DriveAlert.NONE))
        assertEquals(ReadoutTone.NORMAL, readoutTone(DriveAlert.GPS_LOST))
        assertEquals(ReadoutTone.WARNING, readoutTone(DriveAlert.OVER_SPEED))
        assertEquals(ReadoutTone.DANGER, readoutTone(DriveAlert.DANGER_SPEED))
    }
}
