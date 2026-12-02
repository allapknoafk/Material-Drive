package app.materialdrive.core.nav

interface RoutingClient {
    suspend fun route(from: LatLon, to: LatLon): RouteResult
}

class SwitchingRoutingClient(
    private val real: RoutingClient,
    private val demo: RoutingClient,
    private val isDemo: () -> Boolean,
) : RoutingClient {
    override suspend fun route(from: LatLon, to: LatLon): RouteResult =
        if (isDemo()) demo.route(from, to) else real.route(from, to)
}
