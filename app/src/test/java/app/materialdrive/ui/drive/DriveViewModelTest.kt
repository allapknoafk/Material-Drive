package app.materialdrive.ui.drive

import androidx.lifecycle.viewModelScope
import app.materialdrive.core.map.DEFAULT_ZOOM
import app.materialdrive.core.map.MAX_ZOOM
import app.materialdrive.core.map.MIN_ZOOM
import app.materialdrive.core.nav.ARRIVED_TEXT
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.ManeuverType
import app.materialdrive.core.nav.Place
import app.materialdrive.core.nav.RerouteGate
import app.materialdrive.core.nav.RouteFailure
import app.materialdrive.core.nav.RouteResult
import app.materialdrive.core.settings.Settings
import app.materialdrive.core.trip.LocationFix
import app.materialdrive.core.trip.TripTracker
import app.materialdrive.fakes.FakeLocationSource
import app.materialdrive.fakes.FakeMedia
import app.materialdrive.fakes.FakeRoutingClient
import app.materialdrive.fakes.FakeSettingsStore
import app.materialdrive.fakes.FakeTripStore
import app.materialdrive.fakes.FakeVoice
import app.materialdrive.fakes.TestRoute
import app.materialdrive.fakes.ThrowingLocationSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DriveViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private val rigs = mutableListOf<Rig>()

    private inner class Rig(
        route: RouteResult = RouteResult.Ok(TestRoute.route),
        settings: Settings = Settings(),
        startingLifetimeM: Double = 0.0,
    ) {
        val location = FakeLocationSource()
        val routing = FakeRoutingClient(route)
        val voice = FakeVoice()
        val media = FakeMedia()
        val trips = FakeTripStore().also { it.lifetime.value = startingLifetimeM }
        val settingsStore = FakeSettingsStore(settings)
        var now = 0L
        val vm = DriveViewModel(
            location = location, tracker = TripTracker(), tripStore = trips, routing = routing,
            voice = voice, media = media, settings = settingsStore,
            gate = RerouteGate(now = { now }), autosaveEveryMs = 30_000, now = { now },
        )
        val ui get() = vm.ui.value
        init { rigs += this }
    }

    // The autosave loop re-schedules itself forever; cancel each view model's scope so runTest can finish.
    private fun drive(body: suspend TestScope.() -> Unit) = runTest(dispatcher) {
        try {
            body()
        } finally {
            rigs.forEach { it.vm.viewModelScope.cancel() }
            rigs.clear()
        }
    }

    @Test
    fun start_without_destination_has_no_route_and_no_message() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
        assertNull(r.ui.route)
        assertNull(r.ui.message)
        assertEquals(0, r.routing.calls)
        assertTrue(r.ui.hasFix)
    }

    @Test
    fun no_fix_shows_dash_speed_and_NO_FIX_message() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        assertNull(r.ui.speed)
        assertFalse(r.ui.hasFix)
        assertEquals(DriveMessage.NO_FIX, r.ui.message)
    }

    @Test
    fun fixes_update_speed_trip_and_hasFix() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0, speedMps = 13.4112f)); runCurrent()
        assertEquals(30, r.ui.speed) // default units are miles
        r.location.emit(TestRoute.fixAt(100.0, 7000, speedMps = 13.4112f)); runCurrent()
        assertEquals(100.0, r.ui.trip.distanceM, 2.0)
        assertTrue(r.ui.hasFix)
        assertNull(r.ui.message)
    }

    @Test
    fun speed_is_null_when_the_gps_reports_no_speed() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0, speedMps = null)); runCurrent()
        assertNull(r.ui.speed)
        assertTrue(r.ui.hasFix)
    }

    @Test
    fun destination_requests_route_and_populates_guidance() = drive {
        val r = Rig()
        r.vm.start(TestRoute.destination); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
        assertEquals(1, r.routing.calls)
        assertNotNull(r.ui.route)
        assertEquals(ManeuverType.TURN_RIGHT, r.ui.guidance?.next?.type)
    }

    @Test
    fun missing_key_sets_NO_KEY_but_keeps_driving() = drive {
        val r = Rig(route = RouteResult.Failure(RouteFailure.NO_KEY))
        r.vm.start(TestRoute.destination); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
        r.location.emit(TestRoute.fixAt(100.0, 7000)); runCurrent()
        r.location.emit(TestRoute.fixAt(200.0, 14000)); runCurrent()
        assertEquals(DriveMessage.NO_KEY, r.ui.message)
        assertEquals(1, r.routing.calls) // no request on every fix
        assertEquals(200.0, r.ui.trip.distanceM, 3.0)
        assertNotNull(r.ui.speed)
    }

    @Test
    fun quota_error_sets_RATE_LIMITED() = drive {
        val r = Rig(route = RouteResult.Failure(RouteFailure.RATE_LIMITED))
        r.vm.start(TestRoute.destination); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
        assertEquals(DriveMessage.RATE_LIMITED, r.ui.message)
    }

    @Test
    fun failures_map_to_messages() = drive {
        val expected = mapOf(
            RouteFailure.BAD_KEY to DriveMessage.BAD_KEY,
            RouteFailure.NO_ROUTE to DriveMessage.NO_ROUTE,
            RouteFailure.NETWORK to DriveMessage.NO_INTERNET,
            RouteFailure.OTHER to DriveMessage.NO_ROUTE,
        )
        for ((failure, message) in expected) {
            val r = Rig(route = RouteResult.Failure(failure))
            r.vm.start(TestRoute.destination); runCurrent()
            r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
            assertEquals("for $failure", message, r.ui.message)
        }
    }

    @Test
    fun retryRoute_asks_again_after_a_failure() = drive {
        val r = Rig(route = RouteResult.Failure(RouteFailure.NETWORK))
        r.vm.start(TestRoute.destination); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
        r.routing.result = RouteResult.Ok(TestRoute.route)
        r.vm.retryRoute(); runCurrent()
        assertEquals(2, r.routing.calls)
        assertNotNull(r.ui.route)
        assertNull(r.ui.message)
    }

    @Test
    fun off_route_triggers_one_reroute_then_gate_blocks_storm() = drive {
        val r = Rig()
        r.vm.start(TestRoute.destination); runCurrent()
        r.location.emit(TestRoute.fixAt(300.0, 0)); runCurrent()           // initial route: call 1
        r.location.emit(TestRoute.fixAt(310.0, 1000, offsetM = 60.0)); runCurrent()
        r.location.emit(TestRoute.fixAt(320.0, 7000, offsetM = 60.0)); runCurrent() // off route -> reroute: call 2
        assertEquals(2, r.routing.calls)
        r.location.emit(TestRoute.fixAt(330.0, 8000, offsetM = 60.0)); runCurrent()
        r.location.emit(TestRoute.fixAt(340.0, 14000, offsetM = 60.0)); runCurrent() // off again, gate refuses
        r.location.emit(TestRoute.fixAt(350.0, 20000, offsetM = 60.0)); runCurrent()
        assertEquals(2, r.routing.calls)
        r.now += 15_000
        r.location.emit(TestRoute.fixAt(360.0, 26000, offsetM = 60.0)); runCurrent() // interval passed
        assertEquals(3, r.routing.calls)
    }

    @Test
    fun endDrive_adds_meters_to_lifetime_and_saves_trip() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
        r.location.emit(TestRoute.fixAt(100.0, 7000)); runCurrent()
        r.vm.endDrive(); runCurrent()
        assertEquals(100.0, r.trips.lifetime.value, 2.0)
        assertEquals(100.0, r.trips.last.value!!.distanceM, 2.0)
        assertFalse(r.ui.hasFix) // back to the initial state
    }

    @Test
    fun setPanel_survives_more_fixes() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        r.vm.setPanel(DrivePanel.MUSIC)
        r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
        assertEquals(DrivePanel.MUSIC, r.ui.panel)
        r.vm.setPanel(DrivePanel.MAP)
        assertEquals(DrivePanel.MAP, r.ui.panel)
    }

    @Test
    fun autosave_runs_while_driving() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
        r.location.emit(TestRoute.fixAt(100.0, 7000)); runCurrent()
        advanceTimeBy(30_001); runCurrent()
        assertEquals(100.0, r.trips.lifetime.value, 2.0)
        assertNotNull(r.trips.last.value)
    }

    @Test
    fun the_position_is_saved_every_30_seconds_and_at_the_end() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
        r.location.emit(TestRoute.fixAt(100.0, 10_000)); runCurrent()
        r.location.emit(TestRoute.fixAt(300.0, 31_000)); runCurrent()
        assertEquals(2, r.trips.positionSaves)
        r.vm.endDrive(); runCurrent()
        assertEquals(3, r.trips.positionSaves)
    }

    @Test
    fun a_demo_drive_does_not_save_its_position() = drive {
        val r = Rig(settings = Settings(demo = true))
        r.vm.start(null); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
        r.location.emit(TestRoute.fixAt(300.0, 31_000)); runCurrent()
        r.vm.endDrive(); runCurrent()
        assertEquals(0, r.trips.positionSaves)
    }

    @Test
    fun miles_shows_the_stored_lifetime_before_the_first_fix() = drive {
        val r = Rig(startingLifetimeM = 5000.0)
        r.vm.start(null); runCurrent()
        assertEquals(5000.0, r.ui.lifetimeMeters, 0.0)
    }

    @Test
    fun miles_shows_lifetime_at_start_plus_current_trip() = drive {
        val r = Rig(startingLifetimeM = 5000.0)
        r.vm.start(null); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
        r.location.emit(TestRoute.fixAt(100.0, 7000)); runCurrent()
        assertEquals(5100.0, r.ui.lifetimeMeters, 2.0)
        advanceTimeBy(30_001); runCurrent() // autosave credits 100 m to the store
        r.location.emit(TestRoute.fixAt(120.0, 8000)); runCurrent()
        assertEquals(5120.0, r.ui.lifetimeMeters, 3.0) // not counted twice
    }

    @Test
    fun speaks_prompt_once_when_voice_on() = drive {
        val r = Rig()
        r.vm.start(TestRoute.destination); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
        assertEquals(0, r.voice.spoken.size)
        r.location.emit(TestRoute.fixAt(520.0, 40_000)); runCurrent() // 480 m from the turn
        assertEquals(1, r.voice.spoken.size)
        assertTrue(r.voice.spoken[0], r.voice.spoken[0].startsWith("In 0.3 miles, turn right onto Oak Avenue"))
        r.location.emit(TestRoute.fixAt(540.0, 41_000)); runCurrent()
        assertEquals(1, r.voice.spoken.size)
    }

    @Test
    fun silent_when_voice_off() = drive {
        val r = Rig(settings = Settings(voice = false))
        r.vm.start(TestRoute.destination); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
        r.location.emit(TestRoute.fixAt(520.0, 40_000)); runCurrent()
        assertEquals(0, r.voice.spoken.size)
    }

    @Test
    fun speaks_arrival_once() = drive {
        val r = Rig()
        r.vm.start(TestRoute.destination); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
        r.location.emit(TestRoute.fixAt(1480.0, 100_000)); runCurrent()
        r.location.emit(TestRoute.fixAt(1485.0, 101_000)); runCurrent()
        assertEquals(1, r.voice.spoken.count { it == ARRIVED_TEXT })
    }

    @Test
    fun route_that_arrives_after_the_fix_still_announces_the_next_maneuver() = drive {
        val r = Rig()
        r.vm.start(TestRoute.destination); runCurrent()
        // First fix is already 480 m from the turn; the route only exists after the request returns.
        r.location.emit(TestRoute.fixAt(520.0, 0)); runCurrent()
        assertEquals(1, r.voice.spoken.size)
        assertTrue(r.voice.spoken[0], r.voice.spoken[0].startsWith("In 0.3 miles, turn right"))
    }

    @Test
    fun a_device_with_no_gps_does_not_crash_and_says_so() = drive {
        val rig = Rig()
        val vm = DriveViewModel(
            location = ThrowingLocationSource(IllegalArgumentException("provider doesn't exist: gps")),
            tracker = TripTracker(), tripStore = rig.trips, routing = rig.routing, voice = rig.voice,
            media = rig.media, settings = rig.settingsStore, gate = RerouteGate(now = { 0L }),
        )
        vm.start(null); runCurrent()
        assertEquals(DriveMessage.NO_GPS, vm.ui.value.message)
        assertFalse(vm.ui.value.hasFix)
        vm.viewModelScope.cancel()
    }

    @Test
    fun panning_stops_following_and_recenter_resumes() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        assertTrue(r.ui.following)
        r.vm.onUserPan()
        assertFalse(r.ui.following)
        r.vm.recenter()
        assertTrue(r.ui.following)
    }

    @Test
    fun a_map_button_while_panned_resumes_following_with_the_new_value() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        r.vm.onUserPan()
        r.vm.zoomIn()
        assertTrue(r.ui.following)
        assertEquals(DEFAULT_ZOOM + 1, r.ui.zoom, 1e-9)
        r.vm.onUserPan()
        r.vm.toggleTilt()
        assertTrue(r.ui.following)
        assertTrue(r.ui.tilted)
    }

    @Test
    fun following_resumes_15_seconds_after_the_last_pan() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        r.vm.onUserPan()
        r.now = 14_000
        advanceTimeBy(14_000); runCurrent()
        assertFalse(r.ui.following)
        r.now = 15_000
        advanceTimeBy(1_000); runCurrent()
        assertTrue(r.ui.following)
    }

    @Test
    fun zoom_buttons_change_the_zoom_within_limits_and_it_survives_panel_changes() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        assertEquals(DEFAULT_ZOOM, r.ui.zoom, 0.0)
        r.vm.zoomIn()
        assertEquals(DEFAULT_ZOOM + 1, r.ui.zoom, 1e-9)
        r.vm.setPanel(DrivePanel.MAP)
        assertEquals(DEFAULT_ZOOM + 1, r.ui.zoom, 1e-9)
        repeat(30) { r.vm.zoomOut() }
        assertEquals(MIN_ZOOM, r.ui.zoom, 0.0)
        repeat(30) { r.vm.zoomIn() }
        assertEquals(MAX_ZOOM, r.ui.zoom, 0.0)
    }

    @Test
    fun a_new_drive_starts_at_the_default_zoom() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        r.vm.zoomIn()
        r.vm.endDrive(); runCurrent()
        r.vm.start(null); runCurrent()
        assertEquals(DEFAULT_ZOOM, r.ui.zoom, 0.0)
    }

    private fun movingFix(t: Long, speed: Float, bearing: Float?) =
        LocationFix(0.0, 0.0, speed, 5f, bearing, t)

    @Test
    fun heading_follows_the_gps_bearing_only_while_moving() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        assertNull(r.ui.bearingDeg)
        r.location.emit(movingFix(0, speed = 12f, bearing = 90f)); runCurrent()
        assertEquals(90f, r.ui.bearingDeg!!, 0.01f)
        r.location.emit(movingFix(1000, speed = 0.2f, bearing = 10f)); runCurrent() // stopped: bearing is noise
        assertEquals(90f, r.ui.bearingDeg!!, 0.01f)
        r.location.emit(movingFix(2000, speed = 12f, bearing = null)); runCurrent()  // no bearing reported
        assertEquals(90f, r.ui.bearingDeg!!, 0.01f)
    }

    @Test
    fun the_map_follows_the_heading_by_default_and_can_be_switched_to_north_up() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        assertTrue(r.ui.headingUp)
        r.vm.toggleHeadingUp()
        assertFalse(r.ui.headingUp)
        r.vm.toggleHeadingUp()
        assertTrue(r.ui.headingUp)
    }

    @Test
    fun the_tilted_3d_view_is_off_by_default_toggles_and_resets_for_a_new_drive() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        assertFalse(r.ui.tilted)
        r.vm.toggleTilt()
        assertTrue(r.ui.tilted)
        r.vm.endDrive(); runCurrent()
        r.vm.start(null); runCurrent()
        assertFalse(r.ui.tilted)
    }

    @Test
    fun isRunning_is_true_between_start_and_end() = drive {
        val r = Rig()
        assertFalse(r.vm.isRunning)
        r.vm.start(null); runCurrent()
        assertTrue(r.vm.isRunning)
        r.vm.endDrive(); runCurrent()
        assertFalse(r.vm.isRunning)
    }

    @Test
    fun media_state_flows_into_the_ui() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        r.media.state.value = r.media.state.value.copy(title = "Song", isPlaying = true)
        runCurrent()
        assertEquals("Song", r.ui.media.title)
    }

    @Test
    fun transport_commands_reach_the_music_app() = drive {
        val r = Rig()
        r.vm.play(); r.vm.pause(); r.vm.next(); r.vm.previous()
        assertEquals(listOf("play", "pause", "next", "previous"), r.media.commands)
    }

    // ---- warnings ----

    private val mps70 = 31.2928f // 70 mph
    private val mps64 = 28.6154f // 64 mph
    private val mps60 = 26.8224f // 60 mph

    @Test
    fun speeding_warns_above_the_limit_and_clears_a_little_below_it() = drive {
        val r = Rig(settings = Settings(speedAlert = 65))
        r.vm.start(null); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0, speedMps = mps70)); runCurrent()
        assertTrue(r.ui.overSpeed)
        assertEquals(DriveAlert.OVER_SPEED, r.ui.alert)
        r.location.emit(TestRoute.fixAt(30.0, 1000, speedMps = mps64)); runCurrent()
        assertTrue("64 is still within the margin of 65", r.ui.overSpeed)
        r.location.emit(TestRoute.fixAt(60.0, 2000, speedMps = mps60)); runCurrent()
        assertFalse(r.ui.overSpeed)
        assertEquals(DriveAlert.NONE, r.ui.alert)
    }

    @Test
    fun a_limit_of_zero_never_warns() = drive {
        val r = Rig(settings = Settings(speedAlert = 0))
        r.vm.start(null); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0, speedMps = 40f)); runCurrent()
        assertFalse(r.ui.overSpeed)
    }

    @Test
    fun gps_counts_as_lost_after_eight_quiet_seconds_and_recovers_with_the_next_fix() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
        advanceTimeBy(7_000); runCurrent()
        assertFalse(r.ui.gpsLost)
        advanceTimeBy(2_000); runCurrent()
        assertTrue(r.ui.gpsLost)
        assertEquals(DriveAlert.GPS_LOST, r.ui.alert)
        r.location.emit(TestRoute.fixAt(10.0, 12_000)); runCurrent()
        assertFalse(r.ui.gpsLost)
    }

    @Test
    fun before_the_first_fix_it_is_not_reported_as_lost() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        advanceTimeBy(30_000); runCurrent()
        assertFalse(r.ui.gpsLost)
        assertEquals(DriveMessage.NO_FIX, r.ui.message)
    }

    @Test
    fun lost_gps_hides_a_stale_speeding_warning() = drive {
        val r = Rig(settings = Settings(speedAlert = 65))
        r.vm.start(null); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0, speedMps = mps70)); runCurrent()
        advanceTimeBy(9_000); runCurrent()
        assertEquals(DriveAlert.GPS_LOST, r.ui.alert)
    }

    @Test
    fun ending_the_drive_clears_the_warnings() = drive {
        val r = Rig(settings = Settings(speedAlert = 65))
        r.vm.start(null); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0, speedMps = mps70)); runCurrent()
        r.vm.endDrive(); runCurrent()
        assertEquals(DriveAlert.NONE, r.ui.alert)
    }

    @Test
    fun the_drive_says_when_it_is_a_demo_and_not_otherwise() = drive {
        val demo = Rig(settings = Settings(demo = true))
        demo.vm.start(null); runCurrent()
        assertTrue(demo.ui.demo)
        val real = Rig(settings = Settings(demo = false))
        real.vm.start(null); runCurrent()
        assertFalse(real.ui.demo)
    }

    @Test
    fun the_stats_panel_can_be_opened_and_closed() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        r.vm.setPanel(DrivePanel.STATS)
        assertEquals(DrivePanel.STATS, r.ui.panel)
        r.vm.setPanel(DrivePanel.COMPACT)
        assertEquals(DrivePanel.COMPACT, r.ui.panel)
    }

    @Test
    fun going_above_75_mph_with_the_alert_on_is_a_danger_speed() = drive {
        val r = Rig(settings = Settings(speedAlert = 55))
        r.vm.start(null); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0, speedMps = 31.2928f)); runCurrent() // 70 mph
        assertEquals(DriveAlert.OVER_SPEED, r.ui.alert)
        r.location.emit(TestRoute.fixAt(30.0, 1000, speedMps = 35.763f)); runCurrent() // 80 mph
        assertTrue(r.ui.dangerSpeed)
        assertEquals(DriveAlert.DANGER_SPEED, r.ui.alert)
        r.location.emit(TestRoute.fixAt(60.0, 2000, speedMps = 26.8224f)); runCurrent() // 60 mph
        assertEquals(DriveAlert.OVER_SPEED, r.ui.alert)
    }

    @Test
    fun with_the_alert_off_there_is_no_danger_speed() = drive {
        val r = Rig(settings = Settings(speedAlert = 0))
        r.vm.start(null); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0, speedMps = 40f)); runCurrent()
        assertFalse(r.ui.dangerSpeed)
    }

    private val bakery = Place("Bakery", LatLon(0.002, 0.003))

    @Test
    fun changing_destination_mid_drive_reroutes_and_keeps_the_trip() = drive {
        val r = Rig()
        r.vm.start(TestRoute.destination); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
        r.location.emit(TestRoute.fixAt(100.0, 7000)); runCurrent()
        assertNotNull(r.ui.guidance)
        val trip = r.ui.trip.distanceM
        val last = r.ui.position

        r.vm.changeDestination(bakery)
        assertEquals(bakery, r.ui.destination)
        assertNull(r.ui.route)
        assertNull(r.ui.guidance)

        runCurrent()
        assertEquals(2, r.routing.calls)
        assertEquals(last to bakery.at, r.routing.requests.last())
        assertNotNull(r.ui.route)
        assertEquals(trip, r.ui.trip.distanceM, 0.0)
    }

    @Test
    fun changing_destination_before_a_fix_routes_on_the_first_fix() = drive {
        val r = Rig()
        r.vm.start(null); runCurrent()
        r.vm.changeDestination(bakery); runCurrent()
        assertEquals(0, r.routing.calls)
        r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
        assertEquals(1, r.routing.calls)
        assertEquals(bakery.at, r.routing.requests.last().second)
    }

    @Test
    fun a_new_destination_is_announced_on_arrival_again() = drive {
        val r = Rig()
        r.vm.start(TestRoute.destination); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
        r.location.emit(TestRoute.fixAt(1480.0, 100_000)); runCurrent()
        r.location.emit(TestRoute.fixAt(1485.0, 101_000)); runCurrent()
        assertEquals(1, r.voice.spoken.count { it == ARRIVED_TEXT })
        r.vm.changeDestination(TestRoute.destination.copy(name = "Oak Avenue again")); runCurrent()
        r.location.emit(TestRoute.fixAt(1488.0, 102_000)); runCurrent()
        r.location.emit(TestRoute.fixAt(1490.0, 103_000)); runCurrent()
        assertEquals(2, r.voice.spoken.count { it == ARRIVED_TEXT })
    }
}
