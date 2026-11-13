package app.materialdrive.core.nav

import app.materialdrive.core.settings.Servers
import java.io.IOException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/*
 * openrouteservice directions, POST /v2/directions/driving-car/geojson (docs: openrouteservice.org
 * "Requests and Return Types", "Instruction Types", "Geometry Decoding").
 *  - Auth: the key is sent in the Authorization header.
 *  - Request body: coordinates are [lon, lat] pairs; "instructions": true returns turn-by-turn steps.
 *  - The /geojson endpoint returns the geometry as explicit LineString coordinates [lon, lat(, ele)],
 *    so no polyline decoding is needed. features[0].properties holds summary and segments[].steps[].
 *  - A step's way_points [i, j] are indices into the coordinates; the maneuver happens at i.
 *  - Step type codes: 0 left, 1 right, 2 sharp left, 3 sharp right, 4 slight left, 5 slight right,
 *    6 straight, 7 enter roundabout, 8 exit roundabout, 9 u-turn, 10 goal, 11 depart,
 *    12 keep left, 13 keep right. A step name of "-" means the road has no name.
 * Step field names are as in the ORS API reference.
 */
class OrsRoutingClient(
    private val http: OkHttpClient,
    private val keyProvider: () -> String,
    private val baseUrl: () -> String = { Servers.ROUTING },
) : RoutingClient {

    override suspend fun route(from: LatLon, to: LatLon): RouteResult {
        val key = keyProvider().trim()
        val base = baseUrl()
        // The public server needs a key; a self-hosted one usually has none.
        if (key.isEmpty() && base == Servers.ROUTING) return RouteResult.Failure(RouteFailure.NO_KEY)

        val body = """{"coordinates":[[${from.lon},${from.lat}],[${to.lon},${to.lat}]],"instructions":true,"units":"m"}"""
        val request = try {
            Request.Builder()
                .url("$base/v2/directions/driving-car/geojson")
                .apply { if (key.isNotEmpty()) header("Authorization", key) }
                .header("Accept", "application/geo+json, application/json")
                .post(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
        } catch (e: IllegalArgumentException) {
            return RouteResult.Failure(RouteFailure.OTHER)
        }

        return try {
            http.newCall(request).await().use { response ->
                val text = response.body?.string().orEmpty()
                when (response.code) {
                    200 -> parse(text)
                    401, 403 -> RouteResult.Failure(RouteFailure.BAD_KEY)
                    429 -> RouteResult.Failure(RouteFailure.RATE_LIMITED)
                    404 -> RouteResult.Failure(RouteFailure.NO_ROUTE)
                    400 -> if (NOT_FOUND_CODES.any { text.contains(it) }) {
                        RouteResult.Failure(RouteFailure.NO_ROUTE)
                    } else {
                        RouteResult.Failure(RouteFailure.OTHER)
                    }
                    else -> RouteResult.Failure(RouteFailure.OTHER)
                }
            }
        } catch (e: IOException) {
            RouteResult.Failure(RouteFailure.NETWORK)
        }
    }

    private fun parse(text: String): RouteResult = try {
        val feature = json.decodeFromString<OrsCollection>(text).features.firstOrNull()
        val coords = feature?.geometry?.coordinates.orEmpty()
        if (feature == null || coords.size < 2) {
            RouteResult.Failure(RouteFailure.NO_ROUTE)
        } else {
            val points = coords.map { LatLon(lat = it[1], lon = it[0]) }
            val maneuvers = feature.properties.segments.flatMap { it.steps }.map { step ->
                Maneuver(
                    type = typeFor(step.type),
                    instruction = step.instruction,
                    street = step.name?.takeIf { it.isNotBlank() && it != "-" },
                    pointIndex = step.wayPoints.first().coerceIn(points.indices),
                    distanceM = step.distance,
                )
            }
            RouteResult.Ok(
                Route(points, maneuvers, feature.properties.summary.distance, feature.properties.summary.duration),
            )
        }
    } catch (e: Exception) {
        RouteResult.Failure(RouteFailure.OTHER)
    }

    private fun typeFor(code: Int) = when (code) {
        0 -> ManeuverType.TURN_LEFT
        1 -> ManeuverType.TURN_RIGHT
        2 -> ManeuverType.SHARP_LEFT
        3 -> ManeuverType.SHARP_RIGHT
        4, 12 -> ManeuverType.SLIGHT_LEFT
        5, 13 -> ManeuverType.SLIGHT_RIGHT
        6 -> ManeuverType.STRAIGHT
        7, 8 -> ManeuverType.ROUNDABOUT
        9 -> ManeuverType.U_TURN
        10 -> ManeuverType.ARRIVE
        11 -> ManeuverType.DEPART
        else -> ManeuverType.OTHER
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
        val NOT_FOUND_CODES = listOf("2009", "2010")
    }
}

@Serializable private class OrsCollection(val features: List<OrsFeature> = emptyList())
@Serializable private class OrsFeature(val properties: OrsProps, val geometry: OrsGeometry)
@Serializable private class OrsGeometry(val coordinates: List<List<Double>> = emptyList())
@Serializable private class OrsProps(val summary: OrsSummary, val segments: List<OrsSegment> = emptyList())
@Serializable private class OrsSummary(val distance: Double, val duration: Double)
@Serializable private class OrsSegment(val steps: List<OrsStep> = emptyList())

@Serializable
private class OrsStep(
    val distance: Double,
    val type: Int,
    val instruction: String,
    val name: String? = null,
    @SerialName("way_points") val wayPoints: List<Int>,
)
