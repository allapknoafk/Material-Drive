package app.materialdrive.core.places

import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.RouteFailure
import app.materialdrive.core.trip.haversineMeters
import app.materialdrive.fakes.fakeHttp
import app.materialdrive.fakes.readResource
import app.materialdrive.fakes.respond
import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.Request
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OverpassPlacesClientTest {

    private val here = LatLon(36.6002, -121.8947)

    private fun Request.form(): String = Buffer().also { body!!.writeTo(it) }.readUtf8()

    private fun client(handler: (Request) -> okhttp3.Response) = OverpassPlacesClient(
        http = fakeHttp(handler),
        userAgent = "MaterialDrive/1.0.5",
    )

    private fun ok(places: PlacesResult) = (places as PlacesResult.Ok).places

    @Test
    fun parses_names_tags_and_way_centers_sorted_by_distance() = runTest {
        val restaurants = client { it.respond(200, readResource("overpass_restaurants.json")) }
        val places = ok(restaurants.nearby(PlaceCategory.RESTAURANT, here))

        val distances = places.map { it.distanceM }
        assertEquals(distances.sorted(), distances)

        val toribashi = places.single { it.name == "Toribashi" }
        assertEquals("way/152295671", toribashi.id)
        assertEquals(PlaceCategory.RESTAURANT, toribashi.category)
        assertEquals("ramen;japanese;korean", toribashi.cuisine)
        assertEquals("Mo-Fr 11:00-14:00,17:00-20:00; Sa-Su 11:00-14:30,17:00-20:30", toribashi.openingHours)
        assertEquals("+1-831-643-9556", toribashi.phone)
        assertEquals("https://toribashi.com", toribashi.website)
        assertEquals("487 Alvarado Street, Monterey", toribashi.address)
        assertEquals("no", toribashi.outdoorSeating)
        assertEquals(
            haversineMeters(here.lat, here.lon, toribashi.at.lat, toribashi.at.lon),
            toribashi.distanceM,
            0.001,
        )
        assertTrue(toribashi.at.lat in 36.5..36.7 && toribashi.at.lon in -122.0..-121.8)

        val rosine = places.single { it.name == "Rosine's" }
        assertEquals("node/1648518353", rosine.id)
        assertEquals("yes", rosine.outdoorSeating)
        assertNull(rosine.cuisine)
    }

    @Test
    fun keeps_accents_and_raw_phone_and_website_values() = runTest {
        val restaurants = client { it.respond(200, readResource("overpass_restaurants.json")) }
        val places = ok(restaurants.nearby(PlaceCategory.RESTAURANT, here))
        assertTrue(places.any { it.name == "Taquería de Mar" })
        assertEquals("+1-831-649-8050;+1-831-649-8051", places.single { it.name == "Sly McFly's" }.phone)
        assertEquals("www.konamonterey.com", places.single { it.name == "Kona" }.website)
        assertEquals("530 Lighthouse Avenue", places.single { it.name == "Taquería de Mar" }.address)
        assertNull(places.single { it.name == "Kona" }.address)
    }

    @Test
    fun drops_unnamed_elements() = runTest {
        val restaurants = client { it.respond(200, readResource("overpass_restaurants.json")) }
        val places = ok(restaurants.nearby(PlaceCategory.RESTAURANT, here))
        assertEquals(9, places.size)
        assertFalse(places.any { it.id == "node/1648518414" })
    }

    @Test
    fun reads_the_contact_and_diet_tags_when_present() = runTest {
        val tags = """{"name":"A","contact:phone":"+1 555","contact:website":"a.example",""" +
            """"diet:vegetarian":"yes","takeaway":"only","wheelchair":"limited"}"""
        val body = """{"elements":[{"type":"node","id":7,"lat":36.6,"lon":-121.89,"tags":$tags}]}"""
        val source = OverpassPlacesClient(fakeHttp { it.respond(200, body) }, "ua", minResults = 1)
        val place = ok(source.nearby(PlaceCategory.CAFE, here)).single()
        assertEquals("+1 555", place.phone)
        assertEquals("a.example", place.website)
        assertEquals("yes", place.vegetarian)
        assertEquals("only", place.takeaway)
        assertEquals("limited", place.wheelchair)
        assertEquals(PlaceCategory.CAFE, place.category)
    }

    @Test
    fun posts_the_query_with_tag_radius_and_user_agent() = runTest {
        val calls = mutableListOf<Request>()
        client { calls += it; it.respond(200, readResource("overpass_restaurants.json")) }.nearby(
            PlaceCategory.RESTAURANT,
            here,
        )
        val req = calls.single()
        assertEquals("POST", req.method)
        assertEquals("MaterialDrive/1.0.5", req.header("User-Agent"))
        val body = java.net.URLDecoder.decode(req.form(), "UTF-8")
        assertTrue(body, body.startsWith("data="))
        assertTrue(body, body.contains("amenity\"=\"restaurant\""))
        assertTrue(body, body.contains("around:2000,36.6002,-121.8947"))
        assertTrue(body, body.contains("[out:json][timeout:15];"))
        assertTrue(body, body.contains("out center tags 80;"))
    }

    @Test
    fun retries_once_with_the_larger_radius_when_few_results() = runTest {
        val few = """{"elements":[
            {"type":"node","id":1,"lat":36.601,"lon":-121.895,"tags":{"name":"One"}},
            {"type":"node","id":2,"lat":36.602,"lon":-121.896,"tags":{"name":"Two"}},
            {"type":"node","id":3,"lat":36.603,"lon":-121.897,"tags":{"name":"Three"}}]}"""
        val bodies = mutableListOf<String>()
        val result = client { bodies += java.net.URLDecoder.decode(it.form(), "UTF-8"); it.respond(200, few) }
            .nearby(PlaceCategory.FUEL, here)
        assertEquals(2, bodies.size)
        assertTrue(bodies[0].contains("around:2000,"))
        assertTrue(bodies[1].contains("around:6000,"))
        assertTrue(bodies[1].contains("\"amenity\"=\"fuel\""))
        assertEquals(3, ok(result).size)
    }

    @Test
    fun a_failed_retry_keeps_the_first_results() = runTest {
        val few = """{"elements":[{"type":"node","id":1,"lat":36.601,"lon":-121.895,"tags":{"name":"One"}}]}"""
        var n = 0
        val result = client { if (n++ == 0) it.respond(200, few) else it.respond(504, "<html>busy</html>") }
            .nearby(PlaceCategory.FUEL, here)
        assertEquals(listOf("One"), ok(result).map { it.name })
    }

    @Test
    fun busy_html_replies_map_to_RATE_LIMITED() = runTest {
        for (code in listOf(504, 429)) {
            val result = client { it.respond(code, "<html><body>busy</body></html>", "text/html") }.nearby(
                PlaceCategory.CAFE,
                here,
            )
            assertEquals(PlacesResult.Failure(RouteFailure.RATE_LIMITED), result)
        }
    }

    @Test
    fun a_timeout_remark_with_a_200_maps_to_RATE_LIMITED() = runTest {
        for (remark in listOf("runtime error: Query timed out in query at line 3", "runtime error: out of memory")) {
            val body = """{"elements":[],"remark":"$remark"}"""
            assertEquals(
                PlacesResult.Failure(RouteFailure.RATE_LIMITED),
                client { it.respond(200, body) }.nearby(PlaceCategory.CAFE, here),
            )
        }
    }

    @Test
    fun small_coordinates_are_written_as_plain_decimals() = runTest {
        val bodies = mutableListOf<String>()
        client { bodies += java.net.URLDecoder.decode(it.form(), "UTF-8"); it.respond(200, """{"elements":[]}""") }
            .nearby(PlaceCategory.CAFE, LatLon(0.0005, -0.00001))
        assertTrue(bodies[0], bodies[0].contains("around:2000,0.0005,-0.00001)"))
    }

    @Test
    fun junk_maps_to_OTHER_and_io_errors_to_NETWORK() = runTest {
        assertEquals(
            PlacesResult.Failure(RouteFailure.OTHER),
            client { it.respond(200, "<html>nope</html>", "text/html") }.nearby(PlaceCategory.CAFE, here),
        )
        assertEquals(
            PlacesResult.Failure(RouteFailure.OTHER),
            client { it.respond(500, "{}") }.nearby(PlaceCategory.CAFE, here),
        )
        assertEquals(
            PlacesResult.Failure(RouteFailure.NETWORK),
            client { throw IOException("offline") }.nearby(PlaceCategory.CAFE, here),
        )
    }

    @Test
    fun uses_the_custom_server() = runTest {
        val calls = mutableListOf<Request>()
        val client = OverpassPlacesClient(
            http = fakeHttp { calls += it; it.respond(200, readResource("overpass_restaurants.json")) },
            userAgent = "ua",
            baseUrl = { "https://overpass.example.org/api/interpreter" },
        )
        client.nearby(PlaceCategory.RESTAURANT, here)
        assertEquals("overpass.example.org", calls.single().url.host)
        assertEquals("/api/interpreter", calls.single().url.encodedPath)
    }
}
