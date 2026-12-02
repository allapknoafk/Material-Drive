package app.materialdrive.core.nav

import app.materialdrive.fakes.fakeHttp
import app.materialdrive.fakes.readResource
import app.materialdrive.fakes.respond
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NominatimGeocoderTest {

    private fun TestScope.geocoder(
        calls: MutableList<Pair<Long, Request>> = mutableListOf(),
        handler: (Request) -> okhttp3.Response = { it.respond(200, readResource("nominatim_ok.json")) },
    ) = NominatimGeocoder(
        http = fakeHttp { req -> calls += currentTime to req; handler(req) },
        userAgent = "MaterialDrive/0.1.0",
        clock = { currentTime },
        pause = { delay(it) },
    )

    @Test
    fun sends_identifying_user_agent_and_query() = runTest {
        val calls = mutableListOf<Pair<Long, Request>>()
        geocoder(calls).search("main street")
        val req = calls.single().second
        assertEquals("MaterialDrive/0.1.0", req.header("User-Agent"))
        assertEquals("main street", req.url.queryParameter("q"))
        assertEquals("jsonv2", req.url.queryParameter("format"))
        assertEquals("nominatim.openstreetmap.org", req.url.host)
    }

    @Test
    fun parses_places() = runTest {
        val result = geocoder().search("main street") as SearchResult.Ok
        assertEquals(2, result.places.size)
        assertEquals("Main Street, Springfield, Illinois, United States", result.places[0].name)
        assertEquals(LatLon(39.7817, -89.6501), result.places[0].at)
    }

    @Test
    fun same_query_is_served_from_cache() = runTest {
        val calls = mutableListOf<Pair<Long, Request>>()
        val g = geocoder(calls)
        g.search("Main Street")
        g.search("  main street ")
        assertEquals(1, calls.size)
    }

    @Test
    fun enforces_one_request_per_second() = runTest {
        val calls = mutableListOf<Pair<Long, Request>>()
        val g = geocoder(calls)
        g.search("alpha")
        delay(100)
        g.search("beta")
        assertEquals(2, calls.size)
        assertTrue("gap was ${calls[1].first - calls[0].first}", calls[1].first - calls[0].first >= 1000)
    }

    @Test
    fun blank_query_makes_no_request() = runTest {
        val calls = mutableListOf<Pair<Long, Request>>()
        val result = geocoder(calls).search("   ")
        assertEquals(SearchResult.Ok(emptyList()), result)
        assertEquals(0, calls.size)
    }

    @Test
    fun http_429_returns_RATE_LIMITED() = runTest {
        val result = geocoder(handler = { it.respond(429) }).search("x")
        assertEquals(SearchResult.Failure(RouteFailure.RATE_LIMITED), result)
    }

    @Test
    fun io_error_returns_NETWORK_and_is_not_cached() = runTest {
        var fail = true
        val g = geocoder(handler = {
            if (fail) throw IOException("offline") else it.respond(200, readResource("nominatim_ok.json"))
        })
        assertEquals(SearchResult.Failure(RouteFailure.NETWORK), g.search("x"))
        fail = false
        assertTrue(g.search("x") is SearchResult.Ok)
    }

    @Test
    fun a_custom_server_is_used_and_cached_separately() = runTest {
        val calls = mutableListOf<Request>()
        var base = "https://nominatim.openstreetmap.org"
        val g = NominatimGeocoder(
            http = fakeHttp { req -> calls += req; req.respond(200, readResource("nominatim_ok.json")) },
            userAgent = "MaterialDrive/0.1.0",
            clock = { currentTime },
            pause = { delay(it) },
            baseUrl = { base },
        )
        g.search("main street")
        base = "https://geo.example.org/nominatim"
        g.search("main street")

        assertEquals(2, calls.size)
        assertEquals("geo.example.org", calls[1].url.host)
        assertEquals("/nominatim/search", calls[1].url.encodedPath)
    }

    @Test
    fun the_viewbox_widens_in_longitude_away_from_the_equator() {
        assertEquals("-0.2695,0.2695,0.2695,-0.2695", viewboxAround(LatLon(0.0, 0.0)))
        assertEquals("9.4610,60.2695,10.5390,59.7305", viewboxAround(LatLon(60.0, 10.0)))
    }

    @Test
    fun search_near_a_position_sends_viewbox_and_bounded_0() = runTest {
        val calls = mutableListOf<Pair<Long, Request>>()
        geocoder(calls).search("main street", near = LatLon(0.0, 0.0))
        val url = calls.single().second.url
        assertEquals("-0.2695,0.2695,0.2695,-0.2695", url.queryParameter("viewbox"))
        assertEquals("0", url.queryParameter("bounded"))
    }

    @Test
    fun search_without_a_position_sends_no_viewbox() = runTest {
        val calls = mutableListOf<Pair<Long, Request>>()
        geocoder(calls).search("main street")
        val url = calls.single().second.url
        assertNull(url.queryParameter("viewbox"))
        assertNull(url.queryParameter("bounded"))
    }

    @Test
    fun the_cache_tells_apart_searches_around_different_places() = runTest {
        val calls = mutableListOf<Pair<Long, Request>>()
        val g = geocoder(calls)
        g.search("main street", near = LatLon(0.0, 0.0))
        g.search("main street", near = LatLon(40.0, -90.0))
        g.search("main street", near = LatLon(0.0, 0.0))
        assertEquals(2, calls.size)
    }
}
