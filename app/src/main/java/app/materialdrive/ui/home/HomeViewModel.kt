package app.materialdrive.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.materialdrive.core.location.LocationSource
import app.materialdrive.core.media.MediaController
import app.materialdrive.core.nav.Geocoder
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.Place
import app.materialdrive.core.nav.RouteFailure
import app.materialdrive.core.nav.SearchResult
import app.materialdrive.core.places.NearbyPlace
import app.materialdrive.core.places.PlaceCategory
import app.materialdrive.core.places.PlacesClient
import app.materialdrive.core.places.PlacesResult
import app.materialdrive.core.places.ReviewsClient
import app.materialdrive.core.places.ReviewsResult
import app.materialdrive.core.settings.Settings
import app.materialdrive.core.settings.SettingsStore
import app.materialdrive.core.trip.TripStore
import app.materialdrive.core.units.mpsToSpeed
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeViewModel(
    private val geocoder: Geocoder,
    private val location: LocationSource,
    private val tripStore: TripStore,
    private val media: MediaController,
    private val settings: SettingsStore,
    private val places: PlacesClient,
    private val reviews: ReviewsClient,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _ui = MutableStateFlow(HomeUiState())
    val ui: StateFlow<HomeUiState> = _ui.asStateFlow()

    private var current = Settings()
    private var searchJob: Job? = null
    private var previewJob: Job? = null
    private var nearbyJob: Job? = null
    private var reviewsJob: Job? = null

    init {
        viewModelScope.launch { settings.settings.collect { current = it } }
        viewModelScope.launch { media.state.collect { m -> _ui.update { it.copy(media = m) } } }
    }

    fun onQueryChange(text: String) {
        searchJob?.cancel()
        reviewsJob?.cancel()
        _ui.update {
            it.copy(
                query = text, selected = null, results = emptyList(), error = null, searching = false,
                place = null, reviews = ReviewsState.Idle,
            )
        }
    }

    fun search() {
        val query = _ui.value.query.trim()
        if (query.isEmpty()) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _ui.update { it.copy(searching = true, error = null) }
            when (val result = geocoder.search(query, near = _ui.value.position?.let(::coarse))) {
                is SearchResult.Ok -> _ui.update {
                    it.copy(
                        searching = false,
                        results = result.places,
                        error = if (result.places.isEmpty()) RouteFailure.NO_ROUTE else null,
                    )
                }
                is SearchResult.Failure -> _ui.update {
                    it.copy(searching = false, results = emptyList(), error = result.reason)
                }
            }
        }
    }

    fun select(place: Place) {
        reviewsJob?.cancel()
        _ui.update {
            it.copy(
                selected = place, query = place.name, results = emptyList(), error = null,
                place = null, reviews = ReviewsState.Idle,
            )
        }
    }

    fun openCategory(c: PlaceCategory) {
        nearbyJob?.cancel()
        _ui.update {
            it.copy(
                category = c, nearby = emptyList(), filter = "", nearbyError = null,
                nearbyLoading = it.position != null, nearbyNeedsLocation = it.position == null,
            )
        }
        loadNearby()
    }

    fun closeNearby() {
        nearbyJob?.cancel()
        _ui.update {
            it.copy(
                category = null, nearby = emptyList(), filter = "", nearbyError = null,
                nearbyLoading = false, nearbyNeedsLocation = false,
            )
        }
    }

    fun onFilterChange(text: String) {
        _ui.update { it.copy(filter = text) }
    }

    fun selectNearby(p: NearbyPlace) {
        reviewsJob?.cancel()
        _ui.update { it.copy(place = p, selected = Place(p.name, p.at), reviews = ReviewsState.Idle) }
    }

    fun clearPlace() {
        reviewsJob?.cancel()
        _ui.update { it.copy(place = null, selected = null, reviews = ReviewsState.Idle) }
    }

    fun loadReviews() {
        val p = _ui.value.place ?: return
        reviewsJob?.cancel()
        reviewsJob = viewModelScope.launch {
            _ui.update { it.copy(reviews = ReviewsState.Loading) }
            val state = when (val result = reviews.reviews(p)) {
                is ReviewsResult.Ok -> ReviewsState.Loaded(result.summary)
                is ReviewsResult.Failure -> ReviewsState.Failed(result.reason)
            }
            _ui.update { if (it.place == p) it.copy(reviews = state) else it }
        }
    }

    private fun loadNearby() {
        val state = _ui.value
        val category = state.category ?: return
        val at = state.position ?: return
        nearbyJob?.cancel()
        nearbyJob = viewModelScope.launch {
            _ui.update { it.copy(nearbyLoading = true, nearbyNeedsLocation = false, nearbyError = null) }
            when (val result = places.nearby(category, at)) {
                is PlacesResult.Ok -> _ui.update { it.copy(nearbyLoading = false, nearby = result.places) }
                is PlacesResult.Failure -> _ui.update { it.copy(nearbyLoading = false, nearbyError = result.reason) }
            }
        }
    }

    fun setPosition(at: LatLon) {
        _ui.update { it.copy(position = at) }
        if (_ui.value.nearbyNeedsLocation) loadNearby()
    }

    fun startPreview() {
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            val lifetime = tripStore.lifetimeMeters.first()
            val last = tripStore.lastTrip.first()
            val start = withContext(io) { lastKnownOrNull() } ?: tripStore.lastPosition.first()
            _ui.update { it.copy(lifetimeMeters = lifetime, lastTrip = last, position = start ?: it.position) }
            if (_ui.value.nearbyNeedsLocation) loadNearby()
            try {
                location.fixes().collect { fix ->
                    _ui.update {
                        it.copy(position = LatLon(fix.lat, fix.lon), speed = mpsToSpeed(fix.speedMps, current.units))
                    }
                    if (_ui.value.nearbyNeedsLocation) loadNearby()
                }
            } catch (e: SecurityException) {
                // Home works without a fix; the drive screen is where a missing permission is shown.
            } catch (e: IllegalArgumentException) {
                // No GPS provider on this device.
            }
        }
    }

    private fun lastKnownOrNull(): LatLon? = try {
        location.lastKnown()
    } catch (e: SecurityException) {
        null
    }

    fun stopPreview() {
        previewJob?.cancel()
        previewJob = null
    }

    fun play() = media.play()
    fun pause() = media.pause()
    fun next() = media.next()
    fun previous() = media.previous()
}

// Rounded so GPS jitter between searches still hits the geocoder cache.
private fun coarse(p: LatLon) = LatLon(Math.round(p.lat * 20) / 20.0, Math.round(p.lon * 20) / 20.0)
