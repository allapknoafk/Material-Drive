package app.materialdrive.ui.components

import app.materialdrive.ui.drive.DriveAlert
import org.junit.Assert.assertEquals
import org.junit.Test

class SpeedReadoutTest {
    @Test
    fun readout_tone_follows_the_speed_alert() {
        assertEquals(ReadoutTone.NORMAL, readoutTone(DriveAlert.NONE))
        assertEquals(ReadoutTone.NORMAL, readoutTone(DriveAlert.GPS_LOST))
        assertEquals(ReadoutTone.WARNING, readoutTone(DriveAlert.OVER_SPEED))
        assertEquals(ReadoutTone.DANGER, readoutTone(DriveAlert.DANGER_SPEED))
    }
}
