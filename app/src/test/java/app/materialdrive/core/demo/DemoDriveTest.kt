package app.materialdrive.core.demo

import app.materialdrive.core.nav.Announcement
import app.materialdrive.core.nav.GuidanceEngine
import app.materialdrive.core.nav.ManeuverType
import app.materialdrive.core.trip.haversineMeters
import app.materialdrive.ui.drive.GPS_QUIET_LIMIT_S
import app.materialdrive.ui.drive.isTurnImminent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoDriveTest {

    private val start = 1_000_000L
    private val route = DemoDrive.route
    private val last get() = route.points.last()

    private fun fix(second: Int) = DemoDrive.fixAt(second, start)

    @Test
    fun the_route_is_a_real_highway_with_a_turn_and_an_arrival() {
        assertTrue(route.points.size >= 100)
        assertEquals(
            listOf(ManeuverType.DEPART, ManeuverType.TURN_LEFT, ManeuverType.ARRIVE),
            route.maneuvers.map { it.type },
        )
        val idx = route.maneuvers.map { it.pointIndex }
        assertTrue(idx == idx.sorted() && idx.last() == route.points.lastIndex)
        assertTrue(route.points.all { it.lat in 36.3..36.5 && it.lon in -122.0..-121.8 })
        assertEquals("Turn left onto Coast Road", route.maneuvers[1].instruction)
    }

    @Test
    fun the_trip_starts_stopped_at_the_start_of_the_route() {
        val f = fix(0)!!
        assertEquals(0.0, f.speedMps!!.toDouble(), 0.01)
        assertTrue(haversineMeters(f.lat, f.lon, route.points[0].lat, route.points[0].lon) < 30.0)
    }

    @Test
    fun the_trip_ends_stopped_at_the_destination_and_stays_there() {
        val end = DemoDrive.tripSeconds
        for (s in listOf(end, end + 30)) {
            val f = fix(s)!!
            assertEquals(0.0, f.speedMps!!.toDouble(), 0.01)
            assertTrue("second $s", haversineMeters(f.lat, f.lon, last.lat, last.lon) < 30.0)
        }
    }

    @Test
    fun fixes_are_one_second_apart_with_speed_in_meters_per_second() {
        val a = fix(30)!!
        val b = fix(31)!!
        assertEquals(1000L, b.timeMs - a.timeMs)
        assertEquals(DemoDrive.speedMphAt(30) * 0.44704, a.speedMps!!.toDouble(), 0.02)
    }

    @Test
    fun there_is_a_speeding_burst_but_never_a_crazy_speed() {
        val speeds = (0..DemoDrive.tripSeconds).map { DemoDrive.speedMphAt(it) }
        assertTrue("peak ${speeds.max()}", speeds.max() in 77.0..88.0) // over the 75 mph danger tier, never crazy
        assertTrue(speeds.any { it in 45.0..55.0 })
    }

    @Test
    fun the_gps_drops_out_long_enough_for_the_lost_notice() {
        val gap = DemoDrive.dropout
        assertTrue(gap.last - gap.first + 1 >= GPS_QUIET_LIMIT_S + 2)
        for (s in gap) assertNull("second $s", fix(s))
        assertNotNull(fix(gap.first - 1))
        assertNotNull(fix(gap.last + 1))
    }

    @Test
    fun the_car_stays_on_the_route_and_the_app_follows_it_to_arrival() {
        val engine = GuidanceEngine(route)
        var farSeen = false
        var nearSeen = false
        var imminentSeen = false
        var lastRemaining = Double.MAX_VALUE
        var arrived = false
        for (s in 0..DemoDrive.tripSeconds + 5) {
            val f = fix(s) ?: continue
            val g = engine.onFix(f)
            assertFalse("off route at second $s", g.offRoute)
            assertTrue("went backwards at $s", g.remainingM <= lastRemaining + 1.0)
            lastRemaining = g.remainingM
            farSeen = farSeen || g.announcement == Announcement.FAR
            nearSeen = nearSeen || g.announcement == Announcement.NEAR
            imminentSeen = imminentSeen || (g.next?.type == ManeuverType.TURN_LEFT && isTurnImminent(g.distanceToNextM))
            arrived = arrived || g.arrived
        }
        assertTrue(farSeen && nearSeen)
        assertTrue("the turn banner never became imminent", imminentSeen)
        assertTrue(arrived)
    }

    @Test
    fun the_whole_trip_takes_a_sensible_time() {
        assertTrue("${DemoDrive.tripSeconds} s", DemoDrive.tripSeconds in 300..700)
    }

    @Test
    fun the_demo_destination_is_where_the_route_ends() {
        val end = DemoDrive.destination.at
        assertTrue(haversineMeters(end.lat, end.lon, last.lat, last.lon) < 50.0)
    }
}
