package app.materialdrive

import app.materialdrive.ui.drive.DrivePanel
import app.materialdrive.ui.drive.shouldRipplePanel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RipplePolicyTest {

    @Test
    fun the_app_opening_and_leaving_a_drive_ripple() {
        assertTrue(shouldRippleScreen(null, Screen.HOME))
        assertTrue(shouldRippleScreen(Screen.DRIVE, Screen.HOME))
    }

    @Test
    fun starting_a_drive_ripples_too_but_stays_solid_while_the_map_drops_in() {
        assertTrue(shouldRippleScreen(Screen.HOME, Screen.DRIVE))
        assertTrue(shouldStaySolid(Screen.HOME, Screen.DRIVE))
    }

    @Test
    fun other_screens_fade_in_see_through() {
        assertFalse(shouldStaySolid(Screen.DRIVE, Screen.HOME))
        assertFalse(shouldStaySolid(null, Screen.HOME))
    }

    @Test
    fun settings_never_ripples_in_or_out() {
        assertFalse(shouldRippleScreen(Screen.HOME, Screen.SETTINGS))
        assertFalse(shouldRippleScreen(Screen.SETTINGS, Screen.HOME))
    }

    @Test
    fun only_opening_the_full_screen_map_ripples_within_drive() {
        assertTrue(shouldRipplePanel(DrivePanel.COMPACT, DrivePanel.MAP))
        assertFalse(shouldRipplePanel(DrivePanel.COMPACT, DrivePanel.MUSIC))
        assertFalse(shouldRipplePanel(DrivePanel.MUSIC, DrivePanel.COMPACT))
        assertFalse(shouldRipplePanel(DrivePanel.MAP, DrivePanel.COMPACT))
    }
}
