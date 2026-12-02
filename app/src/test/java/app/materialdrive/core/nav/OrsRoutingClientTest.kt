package app.materialdrive.core.nav

import app.materialdrive.fakes.fakeHttp
import app.materialdrive.fakes.readResource
import app.materialdrive.fakes.respond
import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.Request
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrsRoutingClientTest {

    private val from = LatLon(39.78, -89.65)
    private val to = LatLon(39.783, -89.647)

    private fun client(
        key: String = "KEY",
        calls: MutableList<Request> = mutableListOf(),
        base: String = "https://api.openrouteservice.org",
        handler: (Request) -> okhttp3.Response,
    ) = OrsRoutingClient(
        http = fakeHttp { req -> calls += req; handler(req) },
        keyProvider = { key },
        baseUrl = { base },
    )

    @Test
    fun a_custom_server_works_without_a_key_and_sends_no_auth_header() = runTest {
        val calls = mutableListOf<Request>()
        val result = client(key = "", calls = calls, base = "https://ors.example.org/ors") {
            it.respond(200, readResource("ors_route_ok.json"))
        }.route(from, to)

        assertTrue(result is RouteResult.Ok)
        val req = calls.single()
        assertEquals("ors.example.org", req.url.host)
        assertEquals("/ors/v2/directions/driving-car/geojson", req.url.encodedPath)
        assertEquals(null, req.header("Authorization"))
    }

    @Test
    fun parses_points_and_maneuvers() = runTest {
        val calls = mutableListOf<Request>()
        val result = client(calls = calls) { it.respond(200, readResource("ors_route_ok.json")) }.route(from, to)

        val route = (result as RouteResult.Ok).route
        assertEquals(7, route.points.size)
        assertEquals(LatLon(39.78, -89.65), route.points.first())
        assertEquals(700.0, route.distanceM, 0.0)
        assertEquals(70.0, route.durationS, 0.0)
        assertEquals(
            listOf(ManeuverType.DEPART, ManeuverType.TURN_RIGHT, ManeuverType.ARRIVE),
            route.maneuvers.map { it.type },
        )
        assertEquals(listOf(0, 3, 6), route.maneuvers.map { it.pointIndex })
        assertEquals("Turn right onto Oak Avenue", route.maneuvers[1].instruction)
        assertEquals("Oak Avenue", route.maneuvers[1].street)
        assertEquals(null, route.maneuvers[2].street) // "-" means unnamed
        assertTrue(route.maneuvers.all { it.pointIndex in route.points.indices })
    }

    @Test
    fun sends_key_profile_and_lon_lat_order() = runTest {
        val calls = mutableListOf<Request>()
        client(calls = calls) { it.respond(200, readResource("ors_route_ok.json")) }.route(from, to)

        val req = calls.single()
        assertEquals("POST", req.method)
        assertEquals("KEY", req.header("Authorization"))
        assertEquals("/v2/directions/driving-car/geojson", req.url.encodedPath)
        val body = Buffer().also { req.body!!.writeTo(it) }.readUtf8()
        assertTrue(body, body.contains("\"coordinates\":[[-89.65,39.78],[-89.647,39.783]]"))
        assertTrue(body, body.contains("\"instructions\":true"))
    }

    @Test
    fun empty_key_returns_NO_KEY_without_network_call() = runTest {
        val calls = mutableListOf<Request>()
        val result = client(key = "  ", calls = calls) { it.respond(200) }.route(from, to)
        assertEquals(RouteResult.Failure(RouteFailure.NO_KEY), result)
        assertEquals(0, calls.size)
    }

    @Test
    fun http_401_and_403_return_BAD_KEY() = runTest {
        for (code in listOf(401, 403)) {
            val body = """{"error":"Access to this API has been disallowed"}"""
            val result = client { it.respond(code, body) }.route(from, to)
            assertEquals("code $code", RouteResult.Failure(RouteFailure.BAD_KEY), result)
        }
    }

    @Test
    fun http_429_returns_RATE_LIMITED() = runTest {
        val result = client { it.respond(429, """{"error":"Rate limit exceeded"}""") }.route(from, to)
        assertEquals(RouteResult.Failure(RouteFailure.RATE_LIMITED), result)
    }

    @Test
    fun route_not_found_returns_NO_ROUTE() = runTest {
        val notFoundBody = """{"error":{"code":2010,"message":"Could not find routable point"}}"""
        val notFound = client { it.respond(404, notFoundBody) }.route(from, to)
        assertEquals(RouteResult.Failure(RouteFailure.NO_ROUTE), notFound)
        val noRouteBody = """{"error":{"code":2009,"message":"Route could not be found"}}"""
        val noRoute = client { it.respond(400, noRouteBody) }.route(from, to)
        assertEquals(RouteResult.Failure(RouteFailure.NO_ROUTE), noRoute)
    }

    @Test
    fun io_error_returns_NETWORK() = runTest {
        val result = client { throw IOException("offline") }.route(from, to)
        assertEquals(RouteResult.Failure(RouteFailure.NETWORK), result)
    }

    @Test
    fun server_error_and_garbage_return_OTHER() = runTest {
        assertEquals(RouteResult.Failure(RouteFailure.OTHER), client { it.respond(500) }.route(from, to))
        assertEquals(RouteResult.Failure(RouteFailure.OTHER), client { it.respond(200, "not json") }.route(from, to))
    }
}
