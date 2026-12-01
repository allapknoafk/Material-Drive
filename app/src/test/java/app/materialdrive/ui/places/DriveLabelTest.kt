package app.materialdrive.ui.places

import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.Place
import org.junit.Assert.assertEquals
import org.junit.Test

class DriveLabelTest {
    @Test
    fun plain_drive_without_a_place() {
        assertEquals("Drive", driveButtonLabel(null))
    }

    @Test
    fun names_the_picked_place() {
        assertEquals("Drive · Big Sur Bakery", driveButtonLabel(Place("Big Sur Bakery", LatLon(36.27, -121.8))))
    }
}
