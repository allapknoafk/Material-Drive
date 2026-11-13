package app.materialdrive.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.materialdrive.core.location.LocationSource
import app.materialdrive.core.media.MediaController
import app.materialdrive.core.media.MediaState
import app.materialdrive.core.media.mapPlayback
import app.materialdrive.core.nav.Geocoder
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.Place
import app.materialdrive.core.nav.RouteFailure
import app.materialdrive.core.nav.SearchResult
import app.materialdrive.core.settings.Settings
import app.materialdrive.core.settings.SettingsStore
import app.materialdrive.core.trip.TripSnapshot
import app.materialdrive.core.trip.TripStore
import app.materialdrive.core.units.mpsToSpeed
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val query: String = "",
    val results: List<Place> = emptyList(),
    val selected: Place? = null,
    val searching: Boolean = false,
    /** Why the last search failed; NO_ROUTE here means "no places found". */
    val error: RouteFailure? = null,
    val position: LatLon? = null,
    val speed: Int? = null,
    val lastTrip: TripSnapshot? = null,
    val lifetimeMeters: Double = 0.0,
    val media: MediaState = mapPlayback(null, null, false, 0, 0, hasAccess = false),
)

/** Destination search plus a light live preview (position, speed, last trip, miles) for the Home screen. */
class HomeViewModel(
    private val geocoder: Geocoder,
    private val location: LocationSource,
    private val tripStore: TripStore,
    private val media: MediaController,
    private val settings: SettingsStore,
) : ViewModel() {

    private val _ui = MutableStateFlow(HomeUiState())
    val ui: StateFlow<HomeUiState> = _ui.asStateFlow()

    private var current = Settings()
    private var searchJob: Job? = null
    private var previewJob: Job? = null

    init {
        viewModelScope.launch { settings.settings.collect { current = it } }
        viewModelScope.launch { media.state.collect { m -> _ui.update { it.copy(media = m) } } }
    }

    fun onQueryChange(text: String) {
        searchJob?.cancel()
        _ui.update { it.copy(query = text, selected = null, results = emptyList(), error = null, searching = false) }
    }

    /** Runs on submit; there is no search-as-you-type. */
    fun search() {
        val query = _ui.value.query.trim()
        if (query.isEmpty()) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _ui.update { it.copy(searching = true, error = null) }
            when (val result = geocoder.search(query)) {
                is SearchResult.Ok -> _ui.update {
                    it.copy(
                        searching = false,
                        results = result.places,
                        error = if (result.places.isEmpty()) RouteFailure.NO_ROUTE else null,
                    )
                }
                is SearchResult.Failure -> _ui.update { it.copy(searching = false, results = emptyList(), error = result.reason) }
            }
        }
    }

    fun select(place: Place) {
        _ui.update { it.copy(selected = place, query = place.name, results = emptyList(), error = null) }
    }

    fun startPreview() {
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            val lifetime = tripStore.lifetimeMeters.first()
            val last = tripStore.lastTrip.first()
            _ui.update { it.copy(lifetimeMeters = lifetime, lastTrip = last) }
            try {
                location.fixes().collect { fix ->
                    _ui.update {
                        it.copy(position = LatLon(fix.lat, fix.lon), speed = mpsToSpeed(fix.speedMps, current.units))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // No location permission yet, or no GPS provider on this device: the preview just stays empty.
            }
        }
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
