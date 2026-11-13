package app.materialdrive.core.units

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UnitsTest {

    @Test
    fun mpsToSpeed_converts_and_rounds() {
        assertEquals(30, mpsToSpeed(13.4112f, UnitSystem.MILES))
        assertEquals(48, mpsToSpeed(13.4112f, UnitSystem.KM))
    }

    @Test
    fun mpsToSpeed_null_stays_null() {
        assertNull(mpsToSpeed(null, UnitSystem.MILES))
    }

    @Test
    fun mpsToSpeed_negative_clamps_to_zero() {
        assertEquals(0, mpsToSpeed(-2f, UnitSystem.KM))
    }

    @Test
    fun metersToDistance_one_mile() {
        assertEquals(1.0, metersToDistance(1609.344, UnitSystem.MILES), 1e-9)
    }

    @Test
    fun metersToDistance_one_km() {
        assertEquals(1.0, metersToDistance(1000.0, UnitSystem.KM), 1e-9)
    }

    @Test
    fun speedLabel_matches_units() {
        assertEquals("mph", speedLabel(UnitSystem.MILES))
        assertEquals("km/h", speedLabel(UnitSystem.KM))
    }

    @Test
    fun odometerDigits_zero_is_single_digit() {
        assertEquals(listOf(0), odometerDigits(0))
    }

    @Test
    fun odometerDigits_99_to_100_changes_length() {
        assertEquals(listOf(9, 9), odometerDigits(99))
        assertEquals(listOf(1, 0, 0), odometerDigits(100))
    }

    @Test
    fun odometerDigits_negative_clamps_to_zero() {
        assertEquals(listOf(0), odometerDigits(-5))
    }

    @Test
    fun shortDistance_km_uses_meters_then_one_decimal_km() {
        assertEquals("450 m", shortDistance(447.0, UnitSystem.KM))
        assertEquals("1.5 km", shortDistance(1500.0, UnitSystem.KM))
    }

    @Test
    fun shortDistance_miles_uses_feet_when_close_then_tenths() {
        assertEquals("0.3 mi", shortDistance(500.0, UnitSystem.MILES))
        assertEquals("400 ft", shortDistance(120.0, UnitSystem.MILES))
    }

    @Test
    fun formatElapsed_minutes_and_hours() {
        assertEquals("0:00", formatElapsed(0))
        assertEquals("12:34", formatElapsed(754_000))
        assertEquals("1:02:05", formatElapsed(3_725_000))
        assertEquals("0:00", formatElapsed(-5))
    }

    @Test
    fun formatTripDistance_one_decimal_with_unit() {
        assertEquals("1.0 mi", formatTripDistance(1609.344, UnitSystem.MILES))
        assertEquals("1.5 km", formatTripDistance(1500.0, UnitSystem.KM))
        assertEquals("0.0 mi", formatTripDistance(0.0, UnitSystem.MILES))
    }

    @Test
    fun formatLifetime_whole_numbers_with_grouping() {
        assertEquals("1,000 mi", formatLifetime(1_609_344.0, UnitSystem.MILES))
        assertEquals("0 km", formatLifetime(0.0, UnitSystem.KM))
    }
}
