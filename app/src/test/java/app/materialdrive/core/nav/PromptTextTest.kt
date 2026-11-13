package app.materialdrive.core.nav

import app.materialdrive.core.units.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PromptTextTest {

    private val turn = Maneuver(ManeuverType.TURN_LEFT, "Turn left onto Main Street", "Main Street", 5, 400.0)
    private val arrive = Maneuver(ManeuverType.ARRIVE, "Arrive at your destination, on the right", null, 9, 0.0)

    private fun state(
        announcement: Announcement,
        distanceM: Double,
        next: Maneuver? = turn,
    ) = GuidanceState(
        next = next,
        distanceToNextM = distanceM,
        remainingM = 2000.0,
        remainingS = 200.0,
        offRoute = false,
        arrived = false,
        announcement = announcement,
    )

    @Test
    fun far_prompt_in_km_uses_meters_and_lowercases_the_instruction() {
        assertEquals(
            "In 500 meters, turn left onto Main Street",
            promptText(state(Announcement.FAR, 497.0), UnitSystem.KM),
        )
    }

    @Test
    fun far_prompt_in_km_over_a_kilometer() {
        assertEquals(
            "In 1.5 kilometers, turn left onto Main Street",
            promptText(state(Announcement.FAR, 1500.0), UnitSystem.KM),
        )
    }

    @Test
    fun far_prompt_in_miles_uses_tenths_of_a_mile() {
        assertEquals(
            "In 0.3 miles, turn left onto Main Street",
            promptText(state(Announcement.FAR, 500.0), UnitSystem.MILES),
        )
    }

    @Test
    fun far_prompt_in_miles_switches_to_feet_when_close() {
        assertEquals(
            "In 400 feet, turn left onto Main Street",
            promptText(state(Announcement.FAR, 120.0), UnitSystem.MILES),
        )
    }

    @Test
    fun far_prompt_for_arrival() {
        assertEquals(
            "In 500 meters, arrive at your destination, on the right",
            promptText(state(Announcement.FAR, 500.0, arrive), UnitSystem.KM),
        )
    }

    @Test
    fun near_prompt_is_just_the_instruction() {
        assertEquals(
            "Turn left onto Main Street",
            promptText(state(Announcement.NEAR, 90.0), UnitSystem.KM),
        )
    }

    @Test
    fun none_returns_null() {
        assertNull(promptText(state(Announcement.NONE, 300.0), UnitSystem.KM))
    }

    @Test
    fun no_next_maneuver_returns_null() {
        assertNull(promptText(state(Announcement.FAR, 300.0, next = null), UnitSystem.KM))
    }
}
