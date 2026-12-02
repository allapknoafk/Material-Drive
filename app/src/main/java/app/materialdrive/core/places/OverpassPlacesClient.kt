package app.materialdrive.core.places

import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.RouteFailure
import app.materialdrive.core.net.await
import app.materialdrive.core.settings.Servers
import app.materialdrive.core.trip.haversineMeters
import java.io.IOException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

class OverpassPlacesClient(
    private val http: OkHttpClient,
    private val userAgent: String,
    private val baseUrl: () -> String = { Servers.PLACES },
    private val smallRadiusM: Int = 2000,
    private val largeRadiusM: Int = 6000,
    private val minResults: Int = 8,
) : PlacesClient {

    override suspend fun nearby(category: PlaceCategory, at: LatLon): PlacesResult {
        val first = query(category, at, smallRadiusM)
        if (first !is PlacesResult.Ok || first.places.size >= minResults) return first
        // A failed second try should not hide what the first one found.
        return query(category, at, largeRadiusM).takeIf { it is PlacesResult.Ok } ?: first
    }

    private suspend fun query(category: PlaceCategory, at: LatLon, radiusM: Int): PlacesResult {
        val url = baseUrl().toHttpUrlOrNull() ?: return PlacesResult.Failure(RouteFailure.OTHER)
        val around = "around:$radiusM,${plainCoord(at.lat)},${plainCoord(at.lon)}"
        val ql = "[out:json][timeout:15];" +
            "nwr[\"amenity\"=\"${category.tag}\"]($around);out center tags 80;"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .post(FormBody.Builder().add("data", ql).build())
            .build()

        return try {
            http.newCall(request).await().use { response ->
                when (response.code) {
                    200 -> {
                        val reply = decode(response.body?.string().orEmpty())
                            ?: return@use PlacesResult.Failure(RouteFailure.OTHER)
                        // The server answers 200 with a remark when it gives up part way.
                        val overloaded = reply.remark?.let { isOverloaded(it) } == true
                        if (overloaded) return@use PlacesResult.Failure(RouteFailure.RATE_LIMITED)
                        PlacesResult.Ok(places(reply, category, at))
                    }
                    429, 504 -> PlacesResult.Failure(RouteFailure.RATE_LIMITED)
                    else -> PlacesResult.Failure(RouteFailure.OTHER)
                }
            }
        } catch (e: IOException) {
            PlacesResult.Failure(RouteFailure.NETWORK)
        }
    }

    private fun isOverloaded(remark: String): Boolean =
        remark.contains("timed out", ignoreCase = true) || remark.contains("runtime error", ignoreCase = true)

    private fun decode(text: String): OverpassReply? = try {
        json.decodeFromString<OverpassReply>(text)
    } catch (e: Exception) {
        null
    }

    private fun places(reply: OverpassReply, category: PlaceCategory, at: LatLon): List<NearbyPlace> =
        reply.elements.mapNotNull { element ->
            val tags = element.tags
            val name = tags["name"]?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val lat = element.lat ?: element.center?.lat ?: return@mapNotNull null
            val lon = element.lon ?: element.center?.lon ?: return@mapNotNull null
            NearbyPlace(
                id = "${element.type}/${element.id}",
                name = name,
                at = LatLon(lat, lon),
                category = category,
                cuisine = tags["cuisine"],
                openingHours = tags["opening_hours"],
                phone = tags["phone"] ?: tags["contact:phone"],
                website = tags["website"] ?: tags["contact:website"],
                address = address(tags),
                wheelchair = tags["wheelchair"],
                vegetarian = tags["diet:vegetarian"],
                takeaway = tags["takeaway"],
                outdoorSeating = tags["outdoor_seating"],
                distanceM = haversineMeters(at.lat, at.lon, lat, lon),
            )
        }.sortedBy { it.distanceM }

    private fun address(tags: Map<String, String>): String? {
        val line = listOfNotNull(tags["addr:housenumber"], tags["addr:street"]).joinToString(" ")
        return listOf(line, tags["addr:city"].orEmpty()).filter { it.isNotBlank() }.joinToString(", ").ifEmpty { null }
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}

@Serializable
private class OverpassReply(val elements: List<OverpassElement>, val remark: String? = null)

@Serializable
private class OverpassElement(
    val type: String,
    val id: Long,
    val lat: Double? = null,
    val lon: Double? = null,
    val center: OverpassCenter? = null,
    val tags: Map<String, String> = emptyMap(),
)

@Serializable
private class OverpassCenter(val lat: Double, val lon: Double)
