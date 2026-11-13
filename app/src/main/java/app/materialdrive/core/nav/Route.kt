package app.materialdrive.core.nav

data class LatLon(val lat: Double, val lon: Double)

enum class ManeuverType {
    DEPART, TURN_LEFT, TURN_RIGHT, SLIGHT_LEFT, SLIGHT_RIGHT, SHARP_LEFT, SHARP_RIGHT,
    STRAIGHT, ROUNDABOUT, U_TURN, ARRIVE, OTHER,
}

/**
 * One instruction. [pointIndex] is where on [Route.points] the maneuver happens;
 * [distanceM] is the length of the road that follows it until the next maneuver.
 */
data class Maneuver(
    val type: ManeuverType,
    val instruction: String,
    val street: String?,
    val pointIndex: Int,
    val distanceM: Double,
)

data class Route(
    val points: List<LatLon>,
    val maneuvers: List<Maneuver>,
    val distanceM: Double,
    val durationS: Double,
)

enum class RouteFailure { NO_KEY, BAD_KEY, RATE_LIMITED, NO_ROUTE, NETWORK, OTHER }

sealed interface RouteResult {
    data class Ok(val route: Route) : RouteResult
    data class Failure(val reason: RouteFailure) : RouteResult
}
