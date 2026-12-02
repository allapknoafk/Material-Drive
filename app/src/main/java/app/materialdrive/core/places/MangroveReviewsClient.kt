package app.materialdrive.core.places

import app.materialdrive.core.nav.RouteFailure
import app.materialdrive.core.net.await
import app.materialdrive.core.settings.Servers
import java.io.IOException
import java.time.Instant
import kotlin.math.roundToInt
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

class MangroveReviewsClient(
    private val http: OkHttpClient,
    private val userAgent: String,
    private val baseUrl: () -> String = { Servers.REVIEWS },
    private val radiusM: Int = 30,
    private val max: Int = 20,
) : ReviewsClient {

    override suspend fun reviews(place: NearbyPlace): ReviewsResult {
        val at = "${plainCoord(place.at.lat)},${plainCoord(place.at.lon)}"
        val subject = "geo:$at?q=${percentEncode(place.name)}&u=$radiusM"
        val url = baseUrl().toHttpUrlOrNull()?.newBuilder()
            ?.addPathSegment("reviews")
            ?.addQueryParameter("sub", subject)
            ?.addQueryParameter("limit", max.toString())
            ?.build()
            ?: return ReviewsResult.Failure(RouteFailure.OTHER)
        val request = Request.Builder().url(url).header("User-Agent", userAgent).build()

        return try {
            http.newCall(request).await().use { response ->
                when (response.code) {
                    200 -> {
                        val reviews = decode(response.body?.string().orEmpty())
                            ?: return@use ReviewsResult.Failure(RouteFailure.OTHER)
                        ReviewsResult.Ok(summarize(reviews))
                    }
                    429, 504 -> ReviewsResult.Failure(RouteFailure.RATE_LIMITED)
                    else -> ReviewsResult.Failure(RouteFailure.OTHER)
                }
            }
        } catch (e: IOException) {
            ReviewsResult.Failure(RouteFailure.NETWORK)
        }
    }

    private fun summarize(reviews: List<Review>): ReviewSummary {
        val stars = reviews.mapNotNull { it.stars }
        return ReviewSummary(stars.takeIf { it.isNotEmpty() }?.average(), reviews.size, reviews)
    }

    private fun decode(text: String): List<Review>? = try {
        val list = (json.parseToJsonElement(text) as JsonObject)["reviews"] as JsonArray
        list.mapNotNull { ((it as? JsonObject)?.get("payload") as? JsonObject) }
            .map { p ->
                val rating = (p["rating"] as? JsonPrimitive)?.doubleOrNull?.takeIf { it.isFinite() }
                val opinion = (p["opinion"] as? JsonPrimitive)?.takeIf { it.isString }?.content
                Review(
                    stars = rating?.let { (it / 20.0).roundToInt().coerceIn(1, 5) },
                    text = opinion?.takeIf { it.isNotBlank() },
                    date = (p["iat"] as? JsonPrimitive)?.longOrNull?.let { Instant.ofEpochSecond(it) },
                )
            }
            .sortedWith(compareByDescending<Review> { it.date != null }.thenByDescending { it.date })
            .take(max)
    } catch (e: Exception) {
        null
    }

    // Stored subjects carry the name percent-encoded, and a raw & or ? would cut the subject short.
    private fun percentEncode(text: String): String = buildString {
        for (b in text.toByteArray(Charsets.UTF_8)) {
            val c = b.toInt().toChar()
            val unreserved = b >= 0 && (c.isLetterOrDigit() || c in "-._~")
            if (unreserved) append(c) else append("%%%02X".format(b.toInt() and 0xFF))
        }
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}
