package app.materialdrive.ui.home

import app.materialdrive.core.location.LocationSource
import app.materialdrive.core.nav.Geocoder
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.Place
import app.materialdrive.core.nav.RouteFailure
import app.materialdrive.core.nav.SearchResult
import app.materialdrive.core.places.NearbyPlace
import app.materialdrive.core.places.PlaceCategory
import app.materialdrive.core.places.PlacesClient
import app.materialdrive.core.places.PlacesResult
import app.materialdrive.core.places.ReviewSummary
import app.materialdrive.core.places.ReviewsClient
import app.materialdrive.core.places.ReviewsResult
import app.materialdrive.core.trip.LocationFix
import app.materialdrive.core.trip.TripSnapshot
import app.materialdrive.fakes.FakeLocationSource
import app.materialdrive.fakes.FakeMedia
import app.materialdrive.fakes.FakeSettingsStore
import app.materialdrive.fakes.FakeTripStore
import app.materialdrive.fakes.TestRoute
import app.materialdrive.fakes.ThrowingLocationSource
import kotlin.coroutines.Continuation
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.flow.emptyFlow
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
        val nears = mutableListOf<LatLon?>()
        override suspend fun search(query: String, near: LatLon?): SearchResult {
            queries += query
            nears += near
            return result
        }
    }

    private class FakePlacesClient(var result: PlacesResult) : PlacesClient {
        val calls = mutableListOf<Pair<PlaceCategory, LatLon>>()
        override suspend fun nearby(category: PlaceCategory, at: LatLon): PlacesResult {
            calls += category to at
            return result
        }
    }

    private class FakeReviewsClient(var result: ReviewsResult) : ReviewsClient {
        val calls = mutableListOf<NearbyPlace>()
        val gate = CompletableDeferred<Unit>()
        override suspend fun reviews(place: NearbyPlace): ReviewsResult {
            calls += place
            gate.await()
            return result
        }
    }

    // A reply that still lands after its job is cancelled, like a call that ignores cancellation.
    private class StubbornReviewsClient(private val result: ReviewsResult) : ReviewsClient {
        private var reply: Continuation<Unit>? = null
        override suspend fun reviews(place: NearbyPlace): ReviewsResult {
            suspendCoroutine { reply = it }
            return result
        }
        fun answer() = reply!!.resume(Unit)
    }

    // Runs on the test scheduler but marks what it runs, standing in for the IO pool.
    private class MarkingDispatcher(private val inner: CoroutineDispatcher) : CoroutineDispatcher() {
        var active = false
        override fun dispatch(context: CoroutineContext, block: Runnable) = inner.dispatch(context) {
            active = true
            try { block.run() } finally { active = false }
        }
    }

    private fun nearbyPlace(id: String, name: String, cuisine: String? = null) = NearbyPlace(
        id = id, name = name, at = LatLon(39.80, -89.60), category = PlaceCategory.RESTAURANT,
        cuisine = cuisine, openingHours = null, phone = null, website = null, address = null,
        wheelchair = null, vegetarian = null, takeaway = null, outdoorSeating = null, distanceM = 400.0,
    )

    private val luigi = nearbyPlace("node/1", "Luigi's", "italian")
    private val taqueria = nearbyPlace("node/2", "La Taquería", "mexican")
    private val summary = ReviewSummary(4.5, 2, emptyList())

    private val main = Place("Main Street, Springfield", LatLon(39.78, -89.65))
    private val oak = Place("Oak Avenue, Springfield", LatLon(39.79, -89.66))

    private class Rig(result: SearchResult, io: CoroutineDispatcher) {
        val geocoder = FakeGeocoder(result)
        val places = FakePlacesClient(PlacesResult.Ok(emptyList()))
        val reviews = FakeReviewsClient(ReviewsResult.Ok(ReviewSummary(null, 0, emptyList())))
        val location = FakeLocationSource()
        val trips = FakeTripStore()
        val media = FakeMedia()
        val vm = HomeViewModel(geocoder, location, trips, media, FakeSettingsStore(), places, reviews, io)
        val ui get() = vm.ui.value
    }

    private fun rig(result: SearchResult = SearchResult.Ok(listOf(main, oak))) = Rig(result, dispatcher)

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
            FakePlacesClient(PlacesResult.Ok(emptyList())), FakeReviewsClient(ReviewsResult.Ok(summary)), dispatcher,
        )
        vm.startPreview(); runCurrent()
        assertNull(vm.ui.value.position)
    }

    @Test
    fun the_last_known_location_is_read_off_the_main_thread() = runTest(dispatcher) {
        val io = MarkingDispatcher(dispatcher)
        val readOnIo = mutableListOf<Boolean>()
        val source = object : LocationSource {
            override fun fixes() = emptyFlow<LocationFix>()
            override fun lastKnown(): LatLon {
                readOnIo += io.active
                return LatLon(1.0, 2.0)
            }
        }
        val vm = HomeViewModel(
            FakeGeocoder(SearchResult.Ok(emptyList())), source, FakeTripStore(), FakeMedia(), FakeSettingsStore(),
            FakePlacesClient(PlacesResult.Ok(emptyList())), FakeReviewsClient(ReviewsResult.Ok(summary)), io,
        )
        vm.startPreview(); runCurrent()
        assertEquals(listOf(true), readOnIo)
        assertEquals(LatLon(1.0, 2.0), vm.ui.value.position)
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

    private fun Rig.withPosition() {
        location.lastKnown = LatLon(39.78, -89.65)
        vm.startPreview(); dispatcher.scheduler.runCurrent()
    }

    @Test
    fun opening_a_category_loads_places_for_the_current_position() = runTest(dispatcher) {
        val r = rig()
        r.places.result = PlacesResult.Ok(listOf(luigi, taqueria))
        r.withPosition()
        r.vm.openCategory(PlaceCategory.CAFE)
        assertTrue(r.ui.nearbyLoading)
        runCurrent()
        assertEquals(listOf(PlaceCategory.CAFE to LatLon(39.78, -89.65)), r.places.calls)
        assertEquals(PlaceCategory.CAFE, r.ui.category)
        assertEquals(listOf(luigi, taqueria), r.ui.nearby)
        assertTrue(!r.ui.nearbyLoading)
        assertNull(r.ui.nearbyError)
    }

    @Test
    fun without_a_position_nearby_waits_for_location_and_sends_nothing() = runTest(dispatcher) {
        val r = rig()
        r.vm.openCategory(PlaceCategory.FUEL); runCurrent()
        assertTrue(r.ui.nearbyNeedsLocation)
        assertTrue(!r.ui.nearbyLoading)
        assertEquals(0, r.places.calls.size)
    }

    @Test
    fun a_first_fix_starts_the_waiting_search() = runTest(dispatcher) {
        val r = rig()
        r.places.result = PlacesResult.Ok(listOf(luigi))
        r.vm.startPreview(); runCurrent()
        r.vm.openCategory(PlaceCategory.FUEL); runCurrent()
        r.location.emit(TestRoute.fixAt(0.0, 0)); runCurrent()
        assertEquals(1, r.places.calls.size)
        assertTrue(!r.ui.nearbyNeedsLocation)
        assertEquals(listOf(luigi), r.ui.nearby)
    }

    @Test
    fun a_position_from_the_drive_moves_search_and_starts_the_waiting_list() = runTest(dispatcher) {
        val r = rig()
        r.vm.openCategory(PlaceCategory.FUEL); runCurrent()
        val here = LatLon(39.70, -89.50)
        r.vm.setPosition(here); runCurrent()
        assertEquals(here, r.ui.position)
        assertEquals(listOf(PlaceCategory.FUEL to here), r.places.calls)
        assertTrue(!r.ui.nearbyNeedsLocation)
    }

    @Test
    fun the_filter_narrows_the_list_locally() = runTest(dispatcher) {
        val r = rig()
        r.places.result = PlacesResult.Ok(listOf(luigi, taqueria))
        r.withPosition()
        r.vm.openCategory(PlaceCategory.RESTAURANT); runCurrent()
        r.vm.onFilterChange("taqueria")
        assertEquals(listOf(taqueria), r.ui.filtered)
        r.vm.onFilterChange("ITAL")
        assertEquals(listOf(luigi), r.ui.filtered)
        r.vm.onFilterChange("")
        assertEquals(listOf(luigi, taqueria), r.ui.filtered)
        assertEquals(1, r.places.calls.size)
    }

    @Test
    fun selecting_a_place_makes_it_the_destination() = runTest(dispatcher) {
        val r = rig()
        r.vm.selectNearby(luigi)
        assertEquals(luigi, r.ui.place)
        assertEquals(Place("Luigi's", luigi.at), r.ui.selected)
        assertEquals(ReviewsState.Idle, r.ui.reviews)
    }

    @Test
    fun reviews_load_on_request() = runTest(dispatcher) {
        val r = rig()
        r.reviews.result = ReviewsResult.Ok(summary)
        r.vm.selectNearby(luigi)
        r.vm.loadReviews(); runCurrent()
        assertEquals(ReviewsState.Loading, r.ui.reviews)
        r.reviews.gate.complete(Unit); runCurrent()
        assertEquals(ReviewsState.Loaded(summary), r.ui.reviews)
        assertEquals(listOf(luigi), r.reviews.calls)
    }

    @Test
    fun clearing_the_place_drops_destination_and_pending_reviews() = runTest(dispatcher) {
        val r = rig()
        r.vm.selectNearby(luigi)
        r.vm.loadReviews(); runCurrent()
        r.vm.clearPlace()
        r.reviews.gate.complete(Unit); runCurrent()
        assertNull(r.ui.place)
        assertNull(r.ui.selected)
        assertEquals(ReviewsState.Idle, r.ui.reviews)
    }

    @Test
    fun a_failed_reviews_request_is_shown() = runTest(dispatcher) {
        val r = rig()
        r.reviews.result = ReviewsResult.Failure(RouteFailure.NETWORK)
        r.reviews.gate.complete(Unit)
        r.vm.selectNearby(luigi)
        r.vm.loadReviews(); runCurrent()
        assertEquals(ReviewsState.Failed(RouteFailure.NETWORK), r.ui.reviews)
    }

    @Test
    fun picking_another_place_drops_the_pending_reviews() = runTest(dispatcher) {
        val r = rig()
        r.vm.selectNearby(luigi)
        r.vm.loadReviews(); runCurrent()
        r.vm.selectNearby(taqueria)
        r.reviews.gate.complete(Unit); runCurrent()
        assertEquals(taqueria, r.ui.place)
        assertEquals(ReviewsState.Idle, r.ui.reviews)
    }

    @Test
    fun a_late_reply_for_another_place_is_dropped() = runTest(dispatcher) {
        val reviews = StubbornReviewsClient(ReviewsResult.Ok(summary))
        val vm = HomeViewModel(
            FakeGeocoder(SearchResult.Ok(emptyList())), FakeLocationSource(), FakeTripStore(), FakeMedia(),
            FakeSettingsStore(), FakePlacesClient(PlacesResult.Ok(emptyList())), reviews, dispatcher,
        )
        vm.selectNearby(luigi)
        vm.loadReviews(); runCurrent()
        vm.selectNearby(taqueria)
        reviews.answer(); runCurrent()
        assertEquals(taqueria, vm.ui.value.place)
        assertEquals(ReviewsState.Idle, vm.ui.value.reviews)
    }

    @Test
    fun nearby_failures_are_shown() = runTest(dispatcher) {
        val r = rig()
        r.places.result = PlacesResult.Failure(RouteFailure.RATE_LIMITED)
        r.withPosition()
        r.vm.openCategory(PlaceCategory.PARKING); runCurrent()
        assertEquals(RouteFailure.RATE_LIMITED, r.ui.nearbyError)
        assertTrue(r.ui.nearby.isEmpty())
        assertTrue(!r.ui.nearbyLoading)
    }

    @Test
    fun search_is_biased_to_the_current_area() = runTest(dispatcher) {
        val r = rig()
        r.withPosition()
        r.vm.onQueryChange("main"); r.vm.search(); runCurrent()
        assertEquals(listOf<LatLon?>(LatLon(39.8, -89.65)), r.geocoder.nears)
    }

    @Test
    fun search_without_a_position_is_not_biased() = runTest(dispatcher) {
        val r = rig()
        r.vm.onQueryChange("main"); r.vm.search(); runCurrent()
        assertEquals(listOf<LatLon?>(null), r.geocoder.nears)
    }

    @Test
    fun closing_nearby_clears_results_and_filter() = runTest(dispatcher) {
        val r = rig()
        r.places.result = PlacesResult.Ok(listOf(luigi, taqueria))
        r.withPosition()
        r.vm.openCategory(PlaceCategory.RESTAURANT); runCurrent()
        r.vm.onFilterChange("lui")
        r.vm.closeNearby()
        assertNull(r.ui.category)
        assertTrue(r.ui.nearby.isEmpty())
        assertEquals("", r.ui.filter)
        assertNull(r.ui.nearbyError)
        assertTrue(!r.ui.nearbyNeedsLocation)
    }

    @Test
    fun closing_nearby_keeps_the_chosen_place() = runTest(dispatcher) {
        val r = rig()
        r.places.result = PlacesResult.Ok(listOf(luigi))
        r.withPosition()
        r.vm.openCategory(PlaceCategory.RESTAURANT); runCurrent()
        r.vm.selectNearby(luigi)
        r.vm.closeNearby()
        assertEquals(luigi, r.ui.place)
        assertEquals(Place("Luigi's", luigi.at), r.ui.selected)
    }

    @Test
    fun typing_a_new_query_clears_the_nearby_place_and_its_reviews() = runTest(dispatcher) {
        val r = rig()
        r.vm.selectNearby(luigi)
        r.vm.loadReviews(); runCurrent()
        r.vm.onQueryChange("main")
        r.reviews.gate.complete(Unit); runCurrent()
        assertNull(r.ui.place)
        assertNull(r.ui.selected)
        assertEquals(ReviewsState.Idle, r.ui.reviews)
    }

    @Test
    fun selecting_a_search_result_clears_the_nearby_place_and_its_reviews() = runTest(dispatcher) {
        val r = rig()
        r.vm.selectNearby(luigi)
        r.vm.loadReviews(); runCurrent()
        r.vm.select(main)
        r.reviews.gate.complete(Unit); runCurrent()
        assertNull(r.ui.place)
        assertEquals(main, r.ui.selected)
        assertEquals(ReviewsState.Idle, r.ui.reviews)
    }

    @Test
    fun searches_from_nearly_the_same_spot_use_the_same_area() = runTest(dispatcher) {
        val r = rig()
        r.vm.startPreview(); runCurrent()
        r.location.emit(fix(39.78, -89.65)); runCurrent()
        r.vm.onQueryChange("main"); r.vm.search(); runCurrent()
        r.location.emit(fix(39.79, -89.64)); runCurrent()
        r.vm.onQueryChange("main"); r.vm.search(); runCurrent()
        val area = LatLon(39.8, -89.65)
        assertEquals(listOf<LatLon?>(area, area), r.geocoder.nears)
    }

    private fun fix(lat: Double, lon: Double) = LocationFix(lat, lon, 0f, 5f, null, 0L)
}
