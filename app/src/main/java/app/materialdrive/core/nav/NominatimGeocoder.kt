package app.materialdrive.core.nav

import app.materialdrive.core.net.await
import app.materialdrive.core.settings.Servers
import java.io.IOException
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

// OSM usage policy: max one request per second, identifying User-Agent, cached, no autocomplete.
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

    override suspend fun search(query: String, near: LatLon?): SearchResult {
        val text = query.trim().lowercase()
        if (text.isEmpty()) return SearchResult.Ok(emptyList())
        val base = baseUrl()
        val viewbox = near?.let { viewboxAround(it) }
        val key = "$base|$text|${viewbox.orEmpty()}"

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
                ?.apply {
                    if (viewbox != null) {
                        addQueryParameter("viewbox", viewbox)
                        // 0 only ranks nearby hits higher; a distant place is still found
                        addQueryParameter("bounded", "0")
                    }
                }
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

fun viewboxAround(at: LatLon, km: Double = 30.0): String {
    val dLat = km / KM_PER_DEGREE
    val dLon = dLat / cos(at.lat * PI / 180)
    fun f(v: Double) = String.format(Locale.US, "%.4f", v)
    return "${f(at.lon - dLon)},${f(at.lat + dLat)},${f(at.lon + dLon)},${f(at.lat - dLat)}"
}

private const val KM_PER_DEGREE = 111.32

@Serializable
private class NominatimHit(
    @SerialName("display_name") val displayName: String,
    val lat: String,
    val lon: String,
)
