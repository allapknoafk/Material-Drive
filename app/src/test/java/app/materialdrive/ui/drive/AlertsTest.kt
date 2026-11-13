package app.materialdrive.ui.drive

import app.materialdrive.core.units.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertsTest {

    @Test
    fun speeding_starts_above_the_limit() {
        assertFalse(speedOver(false, 65, 65))
        assertTrue(speedOver(false, 66, 65))
    }

    @Test
    fun speeding_ends_only_a_couple_of_units_below_the_limit() {
        assertTrue(speedOver(true, 64, 65))
        assertTrue(speedOver(true, 64, 65, margin = 2))
        assertFalse(speedOver(true, 63, 65, margin = 2))
    }

    @Test
    fun no_limit_or_no_speed_means_no_speeding() {
        assertFalse(speedOver(true, 120, 0))
        assertFalse(speedOver(true, null, 65))
    }

    @Test
    fun lost_gps_outranks_speeding_because_the_speed_is_stale() {
        assertEquals(DriveAlert.NONE, alertFor(gpsLost = false, overSpeed = false, dangerSpeed = false))
        assertEquals(DriveAlert.OVER_SPEED, alertFor(gpsLost = false, overSpeed = true, dangerSpeed = false))
        assertEquals(DriveAlert.GPS_LOST, alertFor(gpsLost = true, overSpeed = true, dangerSpeed = false))
    }

    @Test
    fun the_screen_only_shakes_when_a_warning_starts_or_changes() {
        assertTrue(shouldDisrupt(DriveAlert.NONE, DriveAlert.OVER_SPEED))
        assertTrue(shouldDisrupt(DriveAlert.OVER_SPEED, DriveAlert.GPS_LOST))
        assertFalse(shouldDisrupt(DriveAlert.OVER_SPEED, DriveAlert.OVER_SPEED))
        assertFalse(shouldDisrupt(DriveAlert.OVER_SPEED, DriveAlert.NONE))
        assertFalse(shouldDisrupt(null, DriveAlert.NONE))
    }

    @Test
    fun a_turn_is_imminent_inside_the_near_announcement_distance() {
        assertTrue(isTurnImminent(100.0))
        assertTrue(isTurnImminent(30.0))
        assertFalse(isTurnImminent(101.0))
        assertFalse(isTurnImminent(null))
    }

    @Test
    fun speed_alert_choices_depend_on_the_units() {
        assertEquals(listOf(45, 55, 65, 75, 85), speedAlertChoices(UnitSystem.MILES))
        assertEquals(listOf(70, 90, 105, 120, 135), speedAlertChoices(UnitSystem.KM))
    }

    @Test
    fun changing_units_converts_the_limit_to_the_nearest_five() {
        assertEquals(105, convertSpeedAlert(65, UnitSystem.MILES, UnitSystem.KM))
        assertEquals(65, convertSpeedAlert(105, UnitSystem.KM, UnitSystem.MILES))
        assertEquals(0, convertSpeedAlert(0, UnitSystem.MILES, UnitSystem.KM))
    }

    @Test
    fun every_mile_choice_round_trips_to_a_kilometer_choice() {
        for ((mph, kmh) in speedAlertChoices(UnitSystem.MILES).zip(speedAlertChoices(UnitSystem.KM))) {
            assertEquals(kmh, convertSpeedAlert(mph, UnitSystem.MILES, UnitSystem.KM))
        }
    }

    // ---- the danger tier above 75 mph (120 km/h) ----

    @Test
    fun the_danger_tier_starts_above_75_mph_and_ends_a_couple_below() {
        assertFalse(speedDanger(false, 75, 55, UnitSystem.MILES))
        assertTrue(speedDanger(false, 76, 55, UnitSystem.MILES))
        assertTrue(speedDanger(true, 74, 55, UnitSystem.MILES))
        assertFalse(speedDanger(true, 73, 55, UnitSystem.MILES))
    }

    @Test
    fun the_danger_tier_uses_120_in_kilometers() {
        assertFalse(speedDanger(false, 119, 100, UnitSystem.KM))
        assertTrue(speedDanger(false, 121, 100, UnitSystem.KM))
    }

    @Test
    fun the_danger_tier_needs_the_speed_alert_switched_on() {
        assertFalse(speedDanger(false, 100, 0, UnitSystem.MILES))
        assertFalse(speedDanger(true, null, 55, UnitSystem.MILES))
    }

    @Test
    fun a_limit_above_75_means_danger_starts_at_that_limit() {
        assertFalse(speedDanger(false, 80, 85, UnitSystem.MILES))
        assertTrue(speedDanger(false, 86, 85, UnitSystem.MILES))
    }

    @Test
    fun danger_outranks_speeding_but_lost_gps_outranks_both() {
        assertEquals(DriveAlert.DANGER_SPEED, alertFor(gpsLost = false, overSpeed = true, dangerSpeed = true))
        assertEquals(DriveAlert.OVER_SPEED, alertFor(gpsLost = false, overSpeed = true, dangerSpeed = false))
        assertEquals(DriveAlert.GPS_LOST, alertFor(gpsLost = true, overSpeed = true, dangerSpeed = true))
    }

    @Test
    fun moving_up_to_danger_shakes_the_screen_again() {
        assertTrue(shouldDisrupt(DriveAlert.OVER_SPEED, DriveAlert.DANGER_SPEED))
    }

    @Test
    fun only_the_danger_tier_jiggles_continuously() {
        assertTrue(shakesContinuously(DriveAlert.DANGER_SPEED))
        assertFalse(shakesContinuously(DriveAlert.OVER_SPEED))
        assertFalse(shakesContinuously(DriveAlert.GPS_LOST))
        assertFalse(shakesContinuously(DriveAlert.NONE))
    }

    // ---- the GPS pill ----

    @Test
    fun looking_for_gps_and_gps_lost_get_the_small_pill_not_a_banner() {
        assertTrue(DriveMessage.NO_FIX.isGpsStatus())
        assertTrue(DriveMessage.GPS_LOST.isGpsStatus())
    }

    @Test
    fun every_other_notice_stays_a_banner() {
        for (m in DriveMessage.entries) {
            if (m != DriveMessage.NO_FIX && m != DriveMessage.GPS_LOST) assertFalse(m.name, m.isGpsStatus())
        }
    }
}
