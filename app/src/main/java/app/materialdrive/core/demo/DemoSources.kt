package app.materialdrive.core.demo

import app.materialdrive.core.location.LocationSource
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.RouteResult
import app.materialdrive.core.nav.RoutingClient
import app.materialdrive.core.trip.LocationFix
import kotlinx.coroutines.flow.Flow

/** The Demo drive as a location source. */
class DemoLocationSource : LocationSource {
    override fun fixes(): Flow<LocationFix> = DemoDrive.fixes()
}

/** Always answers with the Demo drive's canned route, so no key or connection is needed for directions. */
class DemoRoutingClient : RoutingClient {
    override suspend fun route(from: LatLon, to: LatLon): RouteResult = RouteResult.Ok(DemoDrive.route)
}
