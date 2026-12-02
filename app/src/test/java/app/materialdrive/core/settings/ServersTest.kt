package app.materialdrive.core.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServersTest {

    @Test
    fun blank_settings_use_the_built_in_servers() {
        val s = Settings()
        assertEquals(Servers.ROUTING, Servers.routing(s))
        assertEquals(Servers.SEARCH, Servers.search(s))
        assertEquals(Servers.MAP_STYLE_LIGHT, Servers.mapStyleLight(s))
        assertEquals(Servers.MAP_STYLE_DARK, Servers.mapStyleDark(s))
        assertFalse(Servers.customRouting(s))
    }

    @Test
    fun custom_https_addresses_are_used_without_a_trailing_slash() {
        val s = Settings(routingServer = " https://ors.example.org/ors/ ", searchServer = "https://geo.example.org")
        assertEquals("https://ors.example.org/ors", Servers.routing(s))
        assertEquals("https://geo.example.org", Servers.search(s))
        assertTrue(Servers.customRouting(s))
    }

    @Test
    fun http_and_junk_fall_back_to_the_built_in_servers() {
        val s = Settings(
            routingServer = "http://ors.example.org",
            searchServer = "not a url",
            mapStyleLight = "ftp://x",
        )
        assertEquals(Servers.ROUTING, Servers.routing(s))
        assertEquals(Servers.SEARCH, Servers.search(s))
        assertEquals(Servers.MAP_STYLE_LIGHT, Servers.mapStyleLight(s))
        assertFalse(Servers.customRouting(s))
        assertFalse(Servers.isValid("http://ors.example.org"))
        assertTrue(Servers.isValid(""))
        assertTrue(Servers.isValid("https://ors.example.org"))
    }

    @Test
    fun a_custom_light_style_is_used_for_dark_too_unless_dark_is_set() {
        val light = "https://tiles.example.org/style.json"
        assertEquals(light, Servers.mapStyleDark(Settings(mapStyleLight = light)))
        val dark = "https://tiles.example.org/dark.json"
        assertEquals(dark, Servers.mapStyleDark(Settings(mapStyleLight = light, mapStyleDark = dark)))
    }

    @Test
    fun places_and_reviews_use_custom_https_addresses_or_the_built_in_ones() {
        assertEquals(Servers.PLACES, Servers.places(Settings()))
        assertEquals(
            "https://op.example.org/api/interpreter",
            Servers.places(Settings(placesServer = "https://op.example.org/api/interpreter/")),
        )
        assertEquals(Servers.REVIEWS, Servers.reviews(Settings()))
        assertEquals(Servers.REVIEWS, Servers.reviews(Settings(reviewsServer = "http://insecure.example.org")))
    }
}
