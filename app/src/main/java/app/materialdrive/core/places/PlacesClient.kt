package app.materialdrive.core.places

import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.RouteFailure

sealed interface PlacesResult {
    data class Ok(val places: List<NearbyPlace>) : PlacesResult
    data class Failure(val reason: RouteFailure) : PlacesResult
}

interface PlacesClient {
    suspend fun nearby(category: PlaceCategory, at: LatLon): PlacesResult
}
