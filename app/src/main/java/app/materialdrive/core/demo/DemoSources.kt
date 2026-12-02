package app.materialdrive.core.demo

import app.materialdrive.core.location.LocationSource
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.RouteResult
import app.materialdrive.core.nav.RoutingClient
import app.materialdrive.core.trip.LocationFix
import kotlinx.coroutines.flow.Flow

class DemoLocationSource : LocationSource {
    override fun fixes(): Flow<LocationFix> = DemoDrive.fixes()
    override fun lastKnown(): LatLon = DemoDrive.route.points.first()
}

class DemoRoutingClient : RoutingClient {
    override suspend fun route(from: LatLon, to: LatLon): RouteResult = RouteResult.Ok(DemoDrive.route)
}
