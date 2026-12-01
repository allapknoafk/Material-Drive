package app.materialdrive.ui.home

import app.materialdrive.core.nav.Geocoder
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.Place
import app.materialdrive.core.nav.RouteFailure
import app.materialdrive.core.nav.SearchResult
import app.materialdrive.core.trip.TripSnapshot
import app.materialdrive.fakes.FakeLocationSource
import app.materialdrive.fakes.FakeMedia
import app.materialdrive.fakes.FakeSettingsStore
import app.materialdrive.fakes.FakeTripStore
import app.materialdrive.fakes.TestRoute
import app.materialdrive.fakes.ThrowingLocationSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private class FakeGeocoder(var result: SearchResult) : Geocoder {
        val queries = mutableListOf<String>()
        override suspend fun search(query: String): SearchResult {
            queries += query
            return result
        }
    }

    private val main = Place("Main Street, Springfield", LatLon(39.78, -89.65))
    private val oak = Place("Oak Avenue, Springfield", LatLon(39.79, -89.66))

    private class Rig(result: SearchResult) {
        val geocoder = FakeGeocoder(result)
        val location = FakeLocationSource()
        val trips = FakeTripStore()
        val media = FakeMedia()
        val vm = HomeViewModel(geocoder, location, trips, media, FakeSettingsStore())
        val ui get() = vm.ui.value
    }

    private fun rig(result: SearchResult = SearchResult.Ok(listOf(main, oak))) = Rig(result)

    @Test
    fun typing_clears_selection_results_and_error() = runTest(dispatcher) {
        val r = rig()
        r.vm.onQueryChange("main"); r.vm.search(); runCurrent()
        r.vm.select(main)
        r.vm.onQueryChange("mai")
        assertNull(r.ui.selected)
        assertTrue(r.ui.results.isEmpty())
        assertNull(r.ui.error)
        assertEquals("mai", r.ui.query)
    }

    @Test
    fun search_blank_makes_no_request() = runTest(dispatcher) {
        val r = rig()
        r.vm.onQueryChange("   "); r.vm.search(); runCurrent()
        assertEquals(0, r.geocoder.queries.size)
    }

    @Test
    fun search_success_shows_results() = runTest(dispatcher) {
        val r = rig()
        r.vm.onQueryChange("main"); r.vm.search(); runCurrent()
        assertEquals(listOf("main"), r.geocoder.queries)
        assertEquals(listOf(main, oak), r.ui.results)
        assertTrue(!r.ui.searching)
        assertNull(r.ui.error)
    }

    @Test
    fun search_failure_sets_the_error() = runTest(dispatcher) {
        val r = rig(SearchResult.Failure(RouteFailure.NETWORK))
        r.vm.onQueryChange("main"); r.vm.search(); runCurrent()
        assertEquals(RouteFailure.NETWORK, r.ui.error)
        assertTrue(r.ui.results.isEmpty())
    }

    @Test
    fun no_places_found_sets_NO_ROUTE_error() = runTest(dispatcher) {
        val r = rig(SearchResult.Ok(emptyList()))
        r.vm.onQueryChange("zzzz"); r.vm.search(); runCurrent()
        assertEquals(RouteFailure.NO_ROUTE, r.ui.error)
    }

    @Test
    fun select_sets_selected_and_query_and_clears_results() = runTest(dispatcher) {
        val r = rig()
        r.vm.onQueryChange("main"); r.vm.search(); runCurrent()
        r.vm.select(oak)
        assertEquals(oak, r.ui.selected)
        assertEquals("Oak Avenue, Springfield", r.ui.query)
        assertTrue(r.ui.results.isEmpty())
    }

    @Test
    fun preview_updates_position_and_speed_until_stopped() = runTest(dispatcher) {
        val r = rig()
        r.vm.startPreview(); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0, speedMps = 13.4112f)); runCurrent()
        assertEquals(LatLon(0.0, 0.0), r.ui.position)
        assertEquals(30, r.ui.speed)
        r.vm.stopPreview(); runCurrent()
        r.location.emit(TestRoute.fixAt(100.0, 1000, speedMps = 0f)); runCurrent()
        assertEquals(30, r.ui.speed) // no longer listening
    }

    @Test
    fun preview_starts_at_the_systems_last_known_location() = runTest(dispatcher) {
        val r = rig()
        r.location.lastKnown = LatLon(1.0, 2.0)
        r.vm.startPreview(); runCurrent()
        assertEquals(LatLon(1.0, 2.0), r.ui.position)
    }

    @Test
    fun preview_falls_back_to_the_saved_position() = runTest(dispatcher) {
        val r = rig()
        r.trips.lastPos = LatLon(3.0, 4.0)
        r.vm.startPreview(); runCurrent()
        assertEquals(LatLon(3.0, 4.0), r.ui.position)
    }

    @Test
    fun a_throwing_last_known_location_does_not_crash() = runTest(dispatcher) {
        val r = rig()
        r.location.lastKnownThrows = true
        r.vm.startPreview(); runCurrent()
        assertNull(r.ui.position)
        r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
        assertEquals(LatLon(0.0, 0.0), r.ui.position)
    }

    @Test
    fun preview_on_a_device_with_no_gps_does_not_crash() = runTest(dispatcher) {
        val vm = HomeViewModel(
            FakeGeocoder(SearchResult.Ok(emptyList())),
            ThrowingLocationSource(IllegalArgumentException("provider doesn't exist: gps")),
            FakeTripStore(), FakeMedia(), FakeSettingsStore(),
        )
        vm.startPreview(); runCurrent()
        assertNull(vm.ui.value.position)
    }

    @Test
    fun last_trip_and_lifetime_are_loaded() = runTest(dispatcher) {
        val r = rig()
        r.trips.lifetime.value = 160_934.4
        r.trips.last.value = TripSnapshot(5000.0, 600_000, null)
        r.vm.startPreview(); runCurrent()
        assertEquals(160_934.4, r.ui.lifetimeMeters, 0.01)
        assertEquals(5000.0, r.ui.lastTrip!!.distanceM, 0.0)
    }
}
