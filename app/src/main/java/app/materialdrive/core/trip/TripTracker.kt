package app.materialdrive.core.trip

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class LocationFix(
    val lat: Double,
    val lon: Double,
    val speedMps: Float?,
    val accuracyM: Float,
    val bearingDeg: Float?,
    val timeMs: Long,
)

data class TripSnapshot(
    val distanceM: Double,
    val elapsedMs: Long,
    val speedMps: Float?,
)

/**
 * Accumulates distance from GPS fixes. A fix adds distance only when it is accurate enough,
 * moved at least [minMoveM] from the last accepted fix, and the GPS does not report the car as
 * stopped (speed below [minSpeedMps]). This keeps parked drift from adding phantom miles.
 */
class TripTracker(
    private val minMoveM: Double = 5.0,
    private val maxAccuracyM: Float = 30f,
    private val minSpeedMps: Float = 0.8f,
) {
    private var anchor: LocationFix? = null
    private var startMs: Long? = null
    private var distanceM = 0.0

    fun onFix(fix: LocationFix): TripSnapshot {
        val start = startMs ?: fix.timeMs.also { startMs = it }
        if (fix.accuracyM <= maxAccuracyM) {
            val a = anchor
            if (a == null) {
                anchor = fix
            } else {
                val moved = haversineMeters(a.lat, a.lon, fix.lat, fix.lon)
                val speed = fix.speedMps
                val notStopped = speed == null || speed >= minSpeedMps
                if (moved >= minMoveM && notStopped) {
                    distanceM += moved
                    anchor = fix
                }
            }
        }
        return TripSnapshot(distanceM, fix.timeMs - start, fix.speedMps)
    }

    fun reset() {
        anchor = null
        startMs = null
        distanceM = 0.0
    }
}

private const val EARTH_RADIUS_M = 6_371_008.8

fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val p1 = Math.toRadians(lat1)
    val p2 = Math.toRadians(lat2)
    val dLat = p2 - p1
    val dLon = Math.toRadians(lon2 - lon1)
    val h = sin(dLat / 2).pow(2) + cos(p1) * cos(p2) * sin(dLon / 2).pow(2)
    return 2 * EARTH_RADIUS_M * asin(sqrt(h))
}
