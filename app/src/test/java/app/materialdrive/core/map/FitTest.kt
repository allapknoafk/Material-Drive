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

    @Test
    fun a_picked_place_is_fitted_on_its_own() {
        assertEquals(listOf(a), homeFit(me, emptyList(), a))
    }

    @Test
    fun an_open_list_wins_over_the_pick() {
        assertEquals(listOf(me, b), homeFit(me, listOf(b), a))
    }

    @Test
    fun nothing_to_fit_without_a_list_or_a_pick() {
        assertNull(homeFit(me, emptyList(), null))
    }
}
