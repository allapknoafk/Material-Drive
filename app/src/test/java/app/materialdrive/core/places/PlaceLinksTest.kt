package app.materialdrive.core.places

import app.materialdrive.core.nav.LatLon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaceLinksTest {

    private fun place(name: String = "Place", address: String? = null) = NearbyPlace(
        id = "node/1", name = name, at = LatLon(0.0, 0.0), category = PlaceCategory.RESTAURANT,
        cuisine = null, openingHours = null, phone = null, website = null, address = address,
        wheelchair = null, vegetarian = null, takeaway = null, outdoorSeating = null,
        distanceM = 100.0,
    )

    @Test
    fun website_gets_https_when_it_has_no_scheme() {
        assertEquals("https://example.org", websiteUri("example.org"))
        assertEquals("https://example.org", websiteUri("  example.org "))
        assertEquals("https://example.org:8080/menu", websiteUri("example.org:8080/menu"))
    }

    @Test
    fun website_keeps_http_and_https() {
        assertEquals("http://x.org/a", websiteUri("http://x.org/a"))
        assertEquals("HTTPS://x.org", websiteUri("HTTPS://x.org"))
    }

    @Test
    fun website_rejects_other_schemes_and_blank() {
        assertNull(websiteUri("javascript:alert(1)"))
        assertNull(websiteUri("mailto:a@b.org"))
        assertNull(websiteUri(" "))
        assertNull(websiteUri(null))
    }

    @Test
    fun dial_strips_spaces() {
        assertEquals("tel:+18315550100", dialUri("+1 831 555 0100"))
    }

    @Test
    fun web_search_uses_name_address_and_reviews() {
        assertEquals(
            "https://duckduckgo.com/?q=Caf%C3%A9+Rouge+Monterey+reviews",
            webSearchUrl(place(name = "Café Rouge", address = "Monterey")),
        )
    }

    @Test
    fun web_search_without_address_uses_the_name_only() {
        assertEquals("https://duckduckgo.com/?q=Oak+reviews", webSearchUrl(place(name = "Oak")))
        assertEquals("https://duckduckgo.com/?q=Oak+reviews", webSearchUrl(place(name = "Oak", address = " ")))
    }
}
