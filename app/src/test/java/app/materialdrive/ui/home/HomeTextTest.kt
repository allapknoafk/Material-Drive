package app.materialdrive.ui.home

import app.materialdrive.core.trip.TripSnapshot
import app.materialdrive.core.units.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeTextTest {
    @Test
    fun last_trip_then_lifetime_in_miles() {
        assertEquals(
            "Last trip 12.4 mi · 24:00 · 1,204 mi total",
            homeStatsLine(TripSnapshot(19_956.0, 1_440_000, null), 1_937_664.0, UnitSystem.MILES),
        )
    }

    @Test
    fun only_lifetime_without_a_last_trip() {
        assertEquals("1,204 mi total", homeStatsLine(null, 1_937_664.0, UnitSystem.MILES))
    }

    @Test
    fun kilometres_and_long_trips() {
        assertEquals(
            "Last trip 12.3 km · 1:02:05 · 1,500 km total",
            homeStatsLine(TripSnapshot(12_300.0, 3_725_000, null), 1_500_000.0, UnitSystem.KM),
        )
    }

    @Test
    fun result_name_splits_at_the_first_comma() {
        assertEquals(
            "Big Sur Bakery" to "Highway 1, Big Sur, California",
            resultLines("Big Sur Bakery, Highway 1, Big Sur, California"),
        )
        assertEquals("Carmel" to "", resultLines("Carmel"))
        assertEquals("Monterey" to "California", resultLines(" Monterey ,  California "))
    }
}
