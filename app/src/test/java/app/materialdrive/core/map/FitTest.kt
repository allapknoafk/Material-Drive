package app.materialdrive.core.map

import app.materialdrive.core.nav.LatLon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FitTest {
    private val me = LatLon(36.60, -121.89)
    private val a = LatLon(36.61, -121.90)
    private val b = LatLon(36.59, -121.88)

    @Test
    fun fits_position_and_pins() {
        assertEquals(listOf(me, a, b), fitPoints(me, listOf(a, b)))
    }

    @Test
    fun fits_pins_only_without_a_position() {
        assertEquals(listOf(a, b), fitPoints(null, listOf(a, b)))
    }

    @Test
    fun nothing_to_fit_without_pins() {
        assertNull(fitPoints(me, emptyList()))
        assertNull(fitPoints(null, emptyList()))
    }
}
