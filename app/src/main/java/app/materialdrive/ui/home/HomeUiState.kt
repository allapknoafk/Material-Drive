package app.materialdrive.ui.home

import app.materialdrive.core.map.MapPin
import app.materialdrive.core.media.MediaState
import app.materialdrive.core.media.mapPlayback
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.Place
import app.materialdrive.core.nav.RouteFailure
import app.materialdrive.core.places.NearbyPlace
import app.materialdrive.core.places.PlaceCategory
import app.materialdrive.core.places.ReviewSummary
import app.materialdrive.core.places.matchesFilter
import app.materialdrive.core.trip.TripSnapshot

sealed interface ReviewsState {
    data object Idle : ReviewsState
    data object Loading : ReviewsState
    data class Loaded(val summary: ReviewSummary) : ReviewsState
    data class Failed(val reason: RouteFailure) : ReviewsState
}

data class HomeUiState(
    val query: String = "",
    val results: List<Place> = emptyList(),
    val selected: Place? = null,
    val searching: Boolean = false,
    val error: RouteFailure? = null,
    val position: LatLon? = null,
    val speed: Int? = null,
    val lastTrip: TripSnapshot? = null,
    val lifetimeMeters: Double = 0.0,
    val media: MediaState = mapPlayback(null, null, false, 0, 0, hasAccess = false),
    val category: PlaceCategory? = null,
    val nearby: List<NearbyPlace> = emptyList(),
    val nearbyLoading: Boolean = false,
    val nearbyError: RouteFailure? = null,
    val nearbyNeedsLocation: Boolean = false,
    val filter: String = "",
    val place: NearbyPlace? = null,
    val reviews: ReviewsState = ReviewsState.Idle,
)

val HomeUiState.filtered: List<NearbyPlace> get() = nearby.filter { matchesFilter(it, filter) }

const val PICK_PIN = "pick"

private val HomeUiState.pick get() = selected?.takeIf { place == null }

fun homePins(state: HomeUiState, filtered: List<NearbyPlace>): List<MapPin> {
    val list = if (state.category != null) filtered else emptyList()
    val pins = list.map { MapPin(it.id, it.at) }
    state.place?.let { p -> return if (list.any { it.id == p.id }) pins else pins + MapPin(p.id, p.at) }
    return state.pick?.let { pins + MapPin(PICK_PIN, it.at) } ?: pins
}

fun homeSelectedPin(state: HomeUiState): String? = state.place?.id ?: state.pick?.let { PICK_PIN }

enum class BackStep { CLEAR_PLACE, CLOSE_LIST, COLLAPSE, CLEAR_PICK }

fun backStep(state: HomeUiState, sheetOpen: Boolean): BackStep? = when {
    state.place != null -> BackStep.CLEAR_PLACE
    state.category != null -> BackStep.CLOSE_LIST
    sheetOpen -> BackStep.COLLAPSE
    state.selected != null -> BackStep.CLEAR_PICK
    else -> null
}
