package app.materialdrive.core.nav

import app.materialdrive.core.trip.LocationFix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Test route on the equator: 1000 m north (points 0..10, every 100 m), a right turn at point 10,
 * then 500 m east (points 11..15). Total 1500 m, 150 s.
 */
class GuidanceEngineTest {

    private val metersPerDegree = 111_194.93
    private val step = 100.0 / metersPerDegree

    private val points: List<LatLon> =
        (0..10).map { LatLon(it * step, 0.0) } + (1..5).map { LatLon(10 * step, it * step) }

    private val route = Route(
        points = points,
        maneuvers = listOf(
            Maneuver(ManeuverType.DEPART, "Head north", "Main Street", 0, 1000.0),
            Maneuver(ManeuverType.TURN_RIGHT, "Turn right onto Oak Avenue", "Oak Avenue", 10, 500.0),
            Maneuver(ManeuverType.ARRIVE, "Arrive", null, 15, 0.0),
        ),
        distanceM = 1500.0,
        durationS = 150.0,
    )

    /** A fix [alongM] metres along the route (0..1500), [offsetM] metres to the side, at [t] ms. */
    private fun fixAt(alongM: Double, t: Long, offsetM: Double = 0.0): LocationFix {
        val (lat, lon) = if (alongM <= 1000.0) {
            (alongM / metersPerDegree) to (offsetM / metersPerDegree) // offset east of the north leg
        } else {
            (1000.0 / metersPerDegree - offsetM / metersPerDegree) to ((alongM - 1000.0) / metersPerDegree)
        }
        return LocationFix(lat, lon, 12f, 5f, null, t)
    }

    private fun engine() = GuidanceEngine(route)

    @Test
    fun reports_next_maneuver_and_distance() {
        val state = engine().onFix(fixAt(300.0, 0))
        assertEquals(ManeuverType.TURN_RIGHT, state.next?.type)
        assertEquals(700.0, state.distanceToNextM, 3.0)
        assertEquals(1200.0, state.remainingM, 3.0)
        assertEquals(120.0, state.remainingS, 1.0)
        assertFalse(state.offRoute)
        assertFalse(state.arrived)
    }

    @Test
    fun reports_the_step_after_next_and_how_far_after() {
        val state = engine().onFix(fixAt(300.0, 0))
        assertEquals(ManeuverType.TURN_RIGHT, state.next?.type)
        assertEquals(ManeuverType.ARRIVE, state.then?.type)
        assertEquals(500.0, state.thenDistanceM, 3.0) // from the right turn to the end
    }

    @Test
    fun there_is_no_step_after_the_last_one() {
        val e = engine()
        e.onFix(fixAt(990.0, 0))
        val state = e.onFix(fixAt(1030.0, 1000))
        assertEquals(ManeuverType.ARRIVE, state.next?.type)
        assertEquals(null, state.then)
    }

    @Test
    fun announces_FAR_once_at_500m_and_NEAR_once_at_100m() {
        val e = engine()
        assertEquals(Announcement.NONE, e.onFix(fixAt(400.0, 0)).announcement)    // 600 m away
        assertEquals(Announcement.FAR, e.onFix(fixAt(520.0, 1000)).announcement)  // 480 m away
        assertEquals(Announcement.NONE, e.onFix(fixAt(540.0, 2000)).announcement) // FAR is only once
        assertEquals(Announcement.NEAR, e.onFix(fixAt(910.0, 3000)).announcement) // 90 m away
        assertEquals(Announcement.NONE, e.onFix(fixAt(950.0, 4000)).announcement) // NEAR is only once
    }

    @Test
    fun advances_to_next_maneuver_after_passing() {
        val e = engine()
        e.onFix(fixAt(990.0, 0))
        val state = e.onFix(fixAt(1030.0, 1000))
        assertEquals(ManeuverType.ARRIVE, state.next?.type)
        assertEquals(470.0, state.distanceToNextM, 3.0)
    }

    @Test
    fun off_route_only_after_50m_for_5s() {
        // 45 m off for 10 s: still on route
        val near = engine()
        near.onFix(fixAt(300.0, 0, offsetM = 45.0))
        assertFalse(near.onFix(fixAt(310.0, 10_000, offsetM = 45.0)).offRoute)

        // 60 m off for only 4 s: still on route
        val brief = engine()
        brief.onFix(fixAt(300.0, 0, offsetM = 60.0))
        assertFalse(brief.onFix(fixAt(310.0, 4_000, offsetM = 60.0)).offRoute)

        // 60 m off for 6 s: off route
        val far = engine()
        far.onFix(fixAt(300.0, 0, offsetM = 60.0))
        assertTrue(far.onFix(fixAt(310.0, 6_000, offsetM = 60.0)).offRoute)
    }

    @Test
    fun returning_to_route_clears_offRoute() {
        val e = engine()
        e.onFix(fixAt(300.0, 0, offsetM = 60.0))
        assertTrue(e.onFix(fixAt(320.0, 6_000, offsetM = 60.0)).offRoute)
        assertFalse(e.onFix(fixAt(340.0, 7_000, offsetM = 5.0)).offRoute)
    }

    @Test
    fun arrived_within_30m_of_end() {
        val e = engine()
        assertFalse(e.onFix(fixAt(1400.0, 0)).arrived)
        val state = e.onFix(fixAt(1480.0, 1000))
        assertTrue(state.arrived)
        assertNotNull(state.next)
    }

    @Test
    fun gps_gap_does_not_flag_offRoute_by_itself() {
        val e = engine()
        e.onFix(fixAt(300.0, 0))
        // a minute of silence (tunnel), then a normal on-route fix further along
        assertFalse(e.onFix(fixAt(900.0, 60_000)).offRoute)
    }

    @Test
    fun progress_never_moves_backwards_on_gps_jitter() {
        val e = engine()
        val ahead = e.onFix(fixAt(600.0, 0))
        val jitter = e.onFix(fixAt(590.0, 1000))
        assertTrue(jitter.remainingM <= ahead.remainingM + 0.001)
    }
}
