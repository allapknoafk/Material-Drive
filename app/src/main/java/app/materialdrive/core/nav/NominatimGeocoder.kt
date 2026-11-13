package app.materialdrive.core.nav

import app.materialdrive.core.settings.Servers
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Nominatim search, on the public OSM server unless a custom one is set. Follows the OSM usage policy:
 * at most one request per second, a User-Agent that identifies the app, results cached, search only on
 * submit (no autocomplete).
 */
class NominatimGeocoder(
    private val http: OkHttpClient,
    private val userAgent: String,
    private val clock: () -> Long = System::currentTimeMillis,
    private val pause: suspend (Long) -> Unit = { delay(it) },
    private val baseUrl: () -> String = { Servers.SEARCH },
    private val limit: Int = 5,
) : Geocoder {

    private val mutex = Mutex()
    private var lastRequestAt: Long? = null
    private val cache = object : LinkedHashMap<String, List<Place>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<Place>>?) = size > MAX_CACHED
    }

    override suspend fun search(query: String): SearchResult {
        val text = query.trim().lowercase()
        if (text.isEmpty()) return SearchResult.Ok(emptyList())
        val base = baseUrl()
        val key = "$base|$text"

        return mutex.withLock {
            cache[key]?.let { return@withLock SearchResult.Ok(it) }

            lastRequestAt?.let { last ->
                val wait = last + MIN_INTERVAL_MS - clock()
                if (wait > 0) pause(wait)
            }
            lastRequestAt = clock()

            val url = base.toHttpUrlOrNull()?.newBuilder()
                ?.addPathSegment("search")
                ?.addQueryParameter("q", query.trim())
                ?.addQueryParameter("format", "jsonv2")
                ?.addQueryParameter("limit", limit.toString())
                ?.build()
                ?: return@withLock SearchResult.Failure(RouteFailure.OTHER)
            val request = Request.Builder().url(url).header("User-Agent", userAgent).build()

            try {
                http.newCall(request).await().use { response ->
                    when (response.code) {
                        200 -> {
                            val places = decode(response.body?.string().orEmpty())
                                ?: return@use SearchResult.Failure(RouteFailure.OTHER)
                            cache[key] = places
                            SearchResult.Ok(places)
                        }
                        429, 403 -> SearchResult.Failure(RouteFailure.RATE_LIMITED)
                        else -> SearchResult.Failure(RouteFailure.OTHER)
                    }
                }
            } catch (e: IOException) {
                SearchResult.Failure(RouteFailure.NETWORK)
            }
        }
    }

    private fun decode(text: String): List<Place>? = try {
        json.decodeFromString<List<NominatimHit>>(text).mapNotNull { hit ->
            val lat = hit.lat.toDoubleOrNull()
            val lon = hit.lon.toDoubleOrNull()
            if (lat == null || lon == null) null else Place(hit.displayName, LatLon(lat, lon))
        }
    } catch (e: Exception) {
        null
    }

    private companion object {
        const val MIN_INTERVAL_MS = 1000L
        const val MAX_CACHED = 50
        val json = Json { ignoreUnknownKeys = true }
    }
}

@Serializable
private class NominatimHit(
    @SerialName("display_name") val displayName: String,
    val lat: String,
    val lon: String,
)
