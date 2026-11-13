package app.materialdrive.core.demo

import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.Maneuver
import app.materialdrive.core.nav.ManeuverType
import app.materialdrive.core.nav.Place
import app.materialdrive.core.nav.Route
import app.materialdrive.core.trip.LocationFix
import app.materialdrive.core.trip.haversineMeters
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * A scripted drive for trying the app indoors and for screenshots: a real stretch of Highway 1 in Big Sur,
 * replayed at one GPS fix a second. It speeds up, holds a speed, goes over 80 mph for a while (so both speed
 * alert tiers fire), slows down, loses the GPS for 12 seconds, then cruises to a left turn and stops at the
 * destination. Nothing here talks to the real GPS or to any routing service.
 */
object DemoDrive {
    private const val MPH_TO_MPS = 0.44704
    private const val BRAKE_MPS2 = 2.5

    private val points: List<LatLon> = DEMO_ROUTE_LAT_LON.toList().chunked(2).map { LatLon(it[0], it[1]) }

    val destination = Place("Bixby Creek Bridge, Big Sur", points.last())

    val route = Route(
        points = points,
        maneuvers = listOf(
            Maneuver(ManeuverType.DEPART, "Head south on Cabrillo Highway", "Cabrillo Highway", 0, DEMO_HIGHWAY_M),
            Maneuver(ManeuverType.TURN_LEFT, "Turn left onto Coast Road", "Coast Road", DEMO_TURN_POINT, DEMO_TURN_ROAD_M),
            Maneuver(ManeuverType.ARRIVE, "Arrive at Bixby Creek Bridge", null, points.lastIndex, 0.0),
        ),
        distanceM = DEMO_TOTAL_M,
        durationS = DEMO_DURATION_S,
    )

    /** Seconds (from the start) with no GPS fix: long enough for the "GPS lost" notice. */
    val dropout: IntRange = 110..121

    /** Metres along the route at each metre-marker of the polyline. */
    private val along: DoubleArray = DoubleArray(points.size).also { a ->
        for (i in 1 until points.size) {
            a[i] = a[i - 1] + haversineMeters(points[i - 1].lat, points[i - 1].lon, points[i].lat, points[i].lon)
        }
    }
    private val length = along.last()

    private fun scriptedMph(t: Int): Double = when {
        t < 15 -> 40.0 * t / 15
        t < 45 -> 40.0 + 12.0 * (t - 15) / 30
        t < 70 -> 52.0 + 30.0 * (t - 45) / 25
        t < 95 -> 82.0 - 32.0 * (t - 70) / 25
        else -> 50.0
    }

    /** Distance travelled and speed (mph) at every second of the trip, until the car has stopped at the end. */
    private val distanceAt = ArrayList<Double>()
    private val mphAt = ArrayList<Double>()

    /** Second at which the car has arrived and stopped. */
    val tripSeconds: Int

    init {
        var d = 0.0
        var t = 0
        while (true) {
            val remaining = length - d
            if (remaining <= 6.0) {
                distanceAt += length
                mphAt += 0.0
                break
            }
            val brakeMps = sqrt(2 * BRAKE_MPS2 * remaining)
            val mps = minOf(scriptedMph(t) * MPH_TO_MPS, brakeMps)
            distanceAt += d
            mphAt += mps / MPH_TO_MPS
            d += mps
            t++
        }
        tripSeconds = distanceAt.lastIndex
    }

    fun speedMphAt(second: Int): Double = mphAt.getOrElse(second.coerceAtLeast(0)) { 0.0 }

    private fun metresAt(second: Int): Double = distanceAt.getOrElse(second.coerceAtLeast(0)) { length }

    /** The fix for [second] of the trip, or null while the GPS is dropped. [startMs] is the clock time of second 0. */
    fun fixAt(second: Int, startMs: Long): LocationFix? {
        if (second in dropout) return null
        val d = metresAt(second).coerceIn(0.0, length)
        var i = along.indexOfFirst { it >= d }.coerceAtLeast(1)
        if (i >= points.size) i = points.lastIndex
        val a = points[i - 1]
        val b = points[i]
        val span = along[i] - along[i - 1]
        val f = if (span <= 0.0) 0.0 else (d - along[i - 1]) / span
        return LocationFix(
            lat = a.lat + (b.lat - a.lat) * f,
            lon = a.lon + (b.lon - a.lon) * f,
            speedMps = (speedMphAt(second) * MPH_TO_MPS).toFloat(),
            accuracyM = 5f,
            bearingDeg = bearing(a, b),
            timeMs = startMs + second * 1000L,
        )
    }

    /** One fix a second in real time, forever (the car stays parked at the destination once it arrives). */
    fun fixes(): Flow<LocationFix> = flow {
        val start = System.currentTimeMillis()
        var second = 0
        while (true) {
            fixAt(second, start)?.let { emit(it) }
            delay(1_000)
            second++
        }
    }

    private fun bearing(a: LatLon, b: LatLon): Float {
        val p1 = Math.toRadians(a.lat)
        val p2 = Math.toRadians(b.lat)
        val dl = Math.toRadians(b.lon - a.lon)
        val y = sin(dl) * cos(p2)
        val x = cos(p1) * sin(p2) - sin(p1) * cos(p2) * cos(dl)
        return ((Math.toDegrees(atan2(y, x)) + 360.0) % 360.0).toFloat()
    }
}
