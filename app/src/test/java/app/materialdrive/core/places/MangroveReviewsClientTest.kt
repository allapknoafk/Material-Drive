package app.materialdrive.core.places

import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.RouteFailure
import app.materialdrive.fakes.fakeHttp
import app.materialdrive.fakes.readResource
import app.materialdrive.fakes.respond
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.test.runTest
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MangroveReviewsClientTest {

    private fun place(name: String = "Café Metropol") = NearbyPlace(
        id = "node/1", name = name, at = LatLon(50.1102271, 8.6855445), category = PlaceCategory.CAFE,
        cuisine = null, openingHours = null, phone = null, website = null, address = null,
        wheelchair = null, vegetarian = null, takeaway = null, outdoorSeating = null, distanceM = 120.0,
    )

    private fun client(handler: (Request) -> okhttp3.Response) =
        MangroveReviewsClient(fakeHttp(handler), "MaterialDrive/1.0.5")

    private fun ok(result: ReviewsResult) = (result as ReviewsResult.Ok).summary

    private fun fixture(request: Request) = request.respond(200, readResource("mangrove_reviews.json"))

    @Test
    fun asks_for_the_geo_subject_with_name_and_radius() = runTest {
        val calls = mutableListOf<Request>()
        client { calls += it; fixture(it) }.reviews(place("Ben & Jerry's? #1 100%"))
        val req = calls.single()
        assertEquals("GET", req.method)
        assertEquals("MaterialDrive/1.0.5", req.header("User-Agent"))
        assertEquals("api.mangrove.reviews", req.url.host)
        assertEquals("/reviews", req.url.encodedPath)
        assertEquals(
            "geo:50.1102271,8.6855445?q=Ben%20%26%20Jerry%27s%3F%20%231%20100%25&u=30",
            req.url.queryParameter("sub"),
        )
        assertEquals("20", req.url.queryParameter("limit"))
    }

    @Test
    fun parses_stars_text_and_dates_newest_first() = runTest {
        val reviews = ok(client(::fixture).reviews(place())).reviews
        val dates = reviews.map { it.date!! }
        assertEquals(dates.sortedDescending(), dates)
        val newest = reviews.first()
        assertEquals(4, newest.stars)
        assertEquals(Instant.ofEpochSecond(1796108196), newest.date)
        assertTrue(newest.text!!.startsWith("Schöner Irish Pub"))
    }

    @Test
    fun stars_round_the_hundred_point_rating_into_one_to_five() = runTest {
        suspend fun stars(rating: String?): Int? {
            val rating = rating?.let { "\"rating\":$it," }.orEmpty()
            val body = """{"reviews":[{"payload":{"sub":"geo:1,2",$rating"iat":1}}]}"""
            return ok(client { it.respond(200, body) }.reviews(place())).reviews.single().stars
        }
        assertEquals(1, stars("0"))
        assertEquals(1, stars("10"))
        assertEquals(2, stars("30"))
        assertEquals(3, stars("50"))
        assertEquals(4, stars("75"))
        assertEquals(5, stars("100"))
        assertNull(stars(null))
    }

    @Test
    fun accents_in_the_name_are_percent_encoded_in_the_subject() = runTest {
        val calls = mutableListOf<Request>()
        client { calls += it; fixture(it) }.reviews(place("Café Metropol"))
        assertEquals("geo:50.1102271,8.6855445?q=Caf%C3%A9%20Metropol&u=30", calls.single().url.queryParameter("sub"))
    }

    @Test
    fun a_malformed_review_only_loses_its_own_bad_fields() = runTest {
        val body = """{"reviews":[
            {"payload":{"sub":"geo:1,2","rating":"80","opinion":12345,"iat":200}},
            {"payload":{"sub":"geo:1,2","rating":"great","opinion":"fine","iat":"soon"}},
            {"payload":"junk"},
            "junk",
            {"payload":{"sub":"geo:1,2","rating":100,"opinion":"best","iat":300}}]}"""
        val reviews = ok(client { it.respond(200, body) }.reviews(place())).reviews
        assertEquals(listOf(5, 4, null), reviews.map { it.stars })
        assertEquals(listOf("best", null, "fine"), reviews.map { it.text })
        assertEquals(listOf(Instant.ofEpochSecond(300), Instant.ofEpochSecond(200), null), reviews.map { it.date })
    }

    @Test
    fun a_non_finite_rating_only_loses_that_reviews_stars() = runTest {
        val body = """{"reviews":[
            {"payload":{"sub":"geo:1,2","rating":"NaN","opinion":"odd","iat":200}},
            {"payload":{"sub":"geo:1,2","rating":"Infinity","opinion":"odder","iat":100}},
            {"payload":{"sub":"geo:1,2","rating":80,"opinion":"fine","iat":300}}]}"""
        val reviews = ok(client { it.respond(200, body) }.reviews(place())).reviews
        assertEquals(listOf(4, null, null), reviews.map { it.stars })
        assertEquals(listOf("fine", "odd", "odder"), reviews.map { it.text })
    }

    @Test
    fun missing_opinion_is_null_text() = runTest {
        val reviews = ok(client(::fixture).reviews(place())).reviews
        assertTrue(reviews.any { it.text == null })
        assertTrue(reviews.any { it.stars == null })
    }

    @Test
    fun average_and_count_are_computed() = runTest {
        val summary = ok(client(::fixture).reviews(place()))
        assertEquals(10, summary.count)
        // 30,100,75,80,75,50,80,-,80,100 -> 2,5,4,4,4,3,4,-,4,5
        assertEquals(35.0 / 9.0, summary.average!!, 1e-9)
    }

    @Test
    fun no_reviews_is_ok_with_count_zero() = runTest {
        val summary = ok(client { it.respond(200, """{"reviews":[],"issuers":{}}""") }.reviews(place()))
        assertEquals(0, summary.count)
        assertNull(summary.average)
        assertTrue(summary.reviews.isEmpty())
    }

    @Test
    fun caps_at_twenty_reviews() = runTest {
        val one = """{"payload":{"sub":"geo:1,2","rating":80,"opinion":"fine","iat":%d}}"""
        val body = """{"reviews":[${(1..30).joinToString(",") { one.format(1000L + it) }}]}"""
        val summary = ok(client { it.respond(200, body) }.reviews(place()))
        assertEquals(20, summary.reviews.size)
        assertEquals(20, summary.count)
        assertEquals(Instant.ofEpochSecond(1030), summary.reviews.first().date)
    }

    @Test
    fun errors_map_like_search() = runTest {
        for (code in listOf(429, 504)) {
            assertEquals(
                ReviewsResult.Failure(RouteFailure.RATE_LIMITED),
                client { it.respond(code, "<html></html>", "text/html") }.reviews(place()),
            )
        }
        assertEquals(ReviewsResult.Failure(RouteFailure.OTHER), client { it.respond(500, "{}") }.reviews(place()))
        assertEquals(
            ReviewsResult.Failure(RouteFailure.OTHER),
            client { it.respond(200, "<html>nope</html>", "text/html") }.reviews(place()),
        )
        assertEquals(
            ReviewsResult.Failure(RouteFailure.NETWORK),
            client { throw IOException("offline") }.reviews(place()),
        )
    }

    @Test
    fun uses_the_custom_server() = runTest {
        val calls = mutableListOf<Request>()
        val client = MangroveReviewsClient(
            http = fakeHttp { calls += it; fixture(it) },
            userAgent = "ua",
            baseUrl = { "https://reviews.example.org" },
        )
        client.reviews(place())
        assertEquals("reviews.example.org", calls.single().url.host)
        assertEquals("/reviews", calls.single().url.encodedPath)
    }
}
