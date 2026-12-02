package app.materialdrive.ui.drive

import app.materialdrive.core.trip.TripSnapshot
import app.materialdrive.core.units.UnitSystem
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class DriveTextTest {
    @Test
    fun arrival_is_now_plus_the_time_left() {
        assertEquals("6:53 PM", arrivalClock(LocalTime.of(18, 41), 12 * 60.0))
        assertEquals("12:05 AM", arrivalClock(LocalTime.of(23, 50), 15 * 60.0))
    }

    @Test
    fun minutes_round_up_and_never_show_zero_while_driving() {
        assertEquals(12, minutesLeft(11 * 60 + 1.0))
        assertEquals(1, minutesLeft(20.0))
        assertEquals(0, minutesLeft(0.0))
        assertEquals(0, minutesLeft(-5.0))
    }

    @Test
    fun just_driving_shows_the_trip_and_lifetime() {
        assertEquals(
            "12.4 mi · 24:00 · 1,204 mi total",
            tripLine(TripSnapshot(19_956.0, 1_440_000, null), 1_937_664.0, UnitSystem.MILES),
        )
    }
}
