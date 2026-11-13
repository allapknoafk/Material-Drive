package app.materialdrive.fakes

import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.Maneuver
import app.materialdrive.core.nav.ManeuverType
import app.materialdrive.core.nav.Place
import app.materialdrive.core.nav.Route
import app.materialdrive.core.trip.LocationFix

/** 1000 m north, a right turn, then 500 m east (the same shape as the guidance tests). */
object TestRoute {
    private const val METERS_PER_DEGREE = 111_194.93
    private const val STEP = 100.0 / METERS_PER_DEGREE

    val route = Route(
        points = (0..10).map { LatLon(it * STEP, 0.0) } + (1..5).map { LatLon(10 * STEP, it * STEP) },
        maneuvers = listOf(
            Maneuver(ManeuverType.DEPART, "Head north", "Main Street", 0, 1000.0),
            Maneuver(ManeuverType.TURN_RIGHT, "Turn right onto Oak Avenue", "Oak Avenue", 10, 500.0),
            Maneuver(ManeuverType.ARRIVE, "Arrive at your destination", null, 15, 0.0),
        ),
        distanceM = 1500.0,
        durationS = 150.0,
    )

    val destination = Place("Oak Avenue", LatLon(10 * STEP, 5 * STEP))

    /** A fix [alongM] metres along the route, [offsetM] metres to the side, at [t] ms. */
    fun fixAt(alongM: Double, t: Long, offsetM: Double = 0.0, speedMps: Float? = 12f): LocationFix {
        val (lat, lon) = if (alongM <= 1000.0) {
            (alongM / METERS_PER_DEGREE) to (offsetM / METERS_PER_DEGREE)
        } else {
            (1000.0 / METERS_PER_DEGREE - offsetM / METERS_PER_DEGREE) to ((alongM - 1000.0) / METERS_PER_DEGREE)
        }
        return LocationFix(lat, lon, speedMps, 5f, null, t)
    }
}
