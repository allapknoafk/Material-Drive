package app.materialdrive.core.nav

interface RoutingClient {
    suspend fun route(from: LatLon, to: LatLon): RouteResult
}
