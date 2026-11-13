package app.materialdrive.core.demo

import app.materialdrive.core.location.SwitchingLocationSource
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.RouteResult
import app.materialdrive.core.trip.haversineMeters
import app.materialdrive.fakes.FakeLocationSource
import app.materialdrive.core.trip.LocationFix
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoSourcesTest {

    @Test
    fun the_demo_routing_client_always_returns_the_canned_route() = runTest {
        val r = DemoRoutingClient().route(LatLon(0.0, 0.0), LatLon(1.0, 1.0))
        assertEquals(DemoDrive.route, (r as RouteResult.Ok).route)
    }

    @Test
    fun the_switch_uses_the_real_gps_when_demo_is_off() = runTest {
        val real = FakeLocationSource()
        val source = SwitchingLocationSource(real, DemoLocationSource(), isDemo = { false })
        var got: LocationFix? = null
        val job = launch { got = source.fixes().first() }
        runCurrent()
        real.emit(LocationFix(1.0, 2.0, 3f, 4f, 5f, 6L)); runCurrent()
        job.join()
        assertEquals(1.0, got!!.lat, 0.0)
    }

    @Test
    fun the_switch_replays_the_demo_drive_when_demo_is_on() = runTest {
        val source = SwitchingLocationSource(FakeLocationSource(), DemoLocationSource(), isDemo = { true })
        val f = source.fixes().first()
        val p = DemoDrive.route.points[0]
        assertTrue(haversineMeters(f.lat, f.lon, p.lat, p.lon) < 30.0)
    }

    @Test
    fun the_switch_is_decided_each_time_a_drive_starts() = runTest {
        var demo = false
        val real = FakeLocationSource()
        val source = SwitchingLocationSource(real, DemoLocationSource(), isDemo = { demo })
        demo = true
        val f = source.fixes().first()
        val p = DemoDrive.route.points[0]
        assertTrue(haversineMeters(f.lat, f.lon, p.lat, p.lon) < 30.0)
    }
}
