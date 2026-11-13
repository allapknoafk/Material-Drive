package app.materialdrive.core.nav

import app.materialdrive.core.trip.LocationFix
import app.materialdrive.core.trip.haversineMeters
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sqrt

const val OFF_ROUTE_M = 50.0
const val OFF_ROUTE_MS = 5_000L
const val ANNOUNCE_FAR_M = 500.0
const val ANNOUNCE_NEAR_M = 100.0
const val ARRIVE_M = 30.0

enum class Announcement { FAR, NEAR, NONE }

data class GuidanceState(
    val next: Maneuver?,
    val distanceToNextM: Double,
    val remainingM: Double,
    val remainingS: Double,
    val offRoute: Boolean,
    val arrived: Boolean,
    val announcement: Announcement,
    /** The step after [next] (shown as "then ..."), and how far after [next] it comes. */
    val then: Maneuver? = null,
    val thenDistanceM: Double = 0.0,
)

/**
 * Follows [route] with GPS fixes: where the car is on the route, the next maneuver and its distance,
 * when to announce it (once at [farM], once at [nearM]), when the car has left the route
 * (more than [offRouteM] away for at least [offRouteMs]) and when it has arrived.
 */
class GuidanceEngine(
    private val route: Route,
    private val offRouteM: Double = OFF_ROUTE_M,
    private val offRouteMs: Long = OFF_ROUTE_MS,
    private val farM: Double = ANNOUNCE_FAR_M,
    private val nearM: Double = ANNOUNCE_NEAR_M,
    private val arriveM: Double = ARRIVE_M,
) {
    private val points = route.points
    private val cum = DoubleArray(points.size)
    private val total: Double
    private val upcoming = route.maneuvers.withIndex().filter { it.value.type != ManeuverType.DEPART }

    private var seg = 0
    private var along = 0.0
    private var offSince: Long? = null
    private val farDone = HashSet<Int>()
    private val nearDone = HashSet<Int>()

    init {
        require(points.size >= 2) { "a route needs at least two points" }
        for (i in 1 until points.size) {
            cum[i] = cum[i - 1] + haversineMeters(points[i - 1].lat, points[i - 1].lon, points[i].lat, points[i].lon)
        }
        total = cum.last()
    }

    fun onFix(fix: LocationFix): GuidanceState {
        val wasOff = offSince != null
        val lastSeg = points.size - 2
        val from = if (wasOff) 0 else seg
        var to = from
        while (to < lastSeg && (wasOff || cum[to + 1] <= cum[seg] + SEARCH_AHEAD_M)) to++

        var bestDist = Double.MAX_VALUE
        var bestSeg = seg
        var bestAlong = along
        for (s in from..to) {
            val (dist, t) = project(fix, s)
            if (dist < bestDist) {
                bestDist = dist
                bestSeg = s
                bestAlong = cum[s] + t * (cum[s + 1] - cum[s])
            }
        }

        val offRoute: Boolean
        if (bestDist <= offRouteM) {
            seg = bestSeg
            along = max(along, bestAlong)
            offSince = null
            offRoute = false
        } else {
            val since = offSince ?: fix.timeMs.also { offSince = it }
            offRoute = fix.timeMs - since >= offRouteMs
        }

        val remaining = (total - along).coerceAtLeast(0.0)
        val arrived = remaining <= arriveM
        val next = upcoming.firstOrNull { cum[it.value.pointIndex] - along >= 0.0 }
        val distanceToNext = next?.let { (cum[it.value.pointIndex] - along).coerceAtLeast(0.0) } ?: 0.0

        val following = next?.let { n -> upcoming.firstOrNull { it.index > n.index } }
        val followingDistance = if (next != null && following != null) {
            (cum[following.value.pointIndex] - cum[next.value.pointIndex]).coerceAtLeast(0.0)
        } else {
            0.0
        }

        var announcement = Announcement.NONE
        if (next != null) {
            val id = next.index
            if (distanceToNext <= nearM && id !in nearDone) {
                nearDone += id
                farDone += id
                announcement = Announcement.NEAR
            } else if (distanceToNext <= farM && id !in farDone && id !in nearDone) {
                farDone += id
                announcement = Announcement.FAR
            }
        }

        return GuidanceState(
            next = next?.value,
            distanceToNextM = distanceToNext,
            remainingM = remaining,
            remainingS = if (total > 0.0) route.durationS * remaining / total else 0.0,
            offRoute = offRoute,
            arrived = arrived,
            announcement = announcement,
            then = following?.value,
            thenDistanceM = followingDistance,
        )
    }

    /** Distance in metres from the fix to segment [s], and the 0..1 position of the closest point on it. */
    private fun project(fix: LocationFix, s: Int): Pair<Double, Double> {
        val a = points[s]
        val b = points[s + 1]
        val k = cos(Math.toRadians(a.lat))
        val bx = (b.lon - a.lon) * k * METERS_PER_DEGREE
        val by = (b.lat - a.lat) * METERS_PER_DEGREE
        val px = (fix.lon - a.lon) * k * METERS_PER_DEGREE
        val py = (fix.lat - a.lat) * METERS_PER_DEGREE
        val len2 = bx * bx + by * by
        val t = if (len2 == 0.0) 0.0 else ((px * bx + py * by) / len2).coerceIn(0.0, 1.0)
        val dx = px - t * bx
        val dy = py - t * by
        return sqrt(dx * dx + dy * dy) to t
    }

    private companion object {
        const val METERS_PER_DEGREE = 111_194.93
        const val SEARCH_AHEAD_M = 1000.0
    }
}
