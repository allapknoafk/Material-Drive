package app.materialdrive.core.nav

data class Place(val name: String, val at: LatLon)

sealed interface SearchResult {
    data class Ok(val places: List<Place>) : SearchResult
    data class Failure(val reason: RouteFailure) : SearchResult
}

interface Geocoder {
    /** Search runs on submit, never per keystroke. */
    suspend fun search(query: String): SearchResult
}
