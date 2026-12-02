package app.materialdrive.core.places

import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.places.OpenState.OPEN
import app.materialdrive.core.places.OpenState.UNKNOWN
import app.materialdrive.core.units.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceTextTest {

    private fun place(
        name: String = "Place",
        cuisine: String? = null,
        distanceM: Double = 100.0,
    ) = NearbyPlace(
        id = "node/1", name = name, at = LatLon(0.0, 0.0), category = PlaceCategory.RESTAURANT,
        cuisine = cuisine, openingHours = null, phone = null, website = null, address = null,
        wheelchair = null, vegetarian = null, takeaway = null, outdoorSeating = null,
        distanceM = distanceM,
    )

    @Test
    fun cuisine_label_formats_and_joins() {
        assertEquals("Pizza, Italian", cuisineLabel("pizza;italian"))
        assertEquals("Coffee shop", cuisineLabel("coffee_shop"))
        assertNull(cuisineLabel(" "))
        assertNull(cuisineLabel(null))
    }

    @Test
    fun first_phone_takes_the_first_entry() {
        assertEquals("+1 831 555 0100", firstPhone("+1 831 555 0100;+1 831 555 0101"))
        assertNull(firstPhone(null))
        assertNull(firstPhone(" ; "))
    }

    @Test
    fun filter_ignores_case_and_accents() {
        assertTrue(matchesFilter(place(name = "Café Rouge"), "cafe"))
        assertTrue(matchesFilter(place(name = "Café Rouge"), "CAFÉ"))
        assertTrue(matchesFilter(place(name = "Cafe Rouge"), "café"))
    }

    @Test
    fun filter_checks_cuisine_too() {
        assertTrue(matchesFilter(place(name = "Kaito", cuisine = "sushi"), "Sushi"))
        assertFalse(matchesFilter(place(name = "Kaito"), "pizza"))
    }

    @Test
    fun blank_filter_matches_everything() {
        assertTrue(matchesFilter(place(name = "🍕 Slice"), ""))
        assertTrue(matchesFilter(place(name = "🍕 Slice"), "  "))
    }

    @Test
    fun subtitle_joins_known_parts() {
        assertEquals(
            "Pizza · 0.4 mi · Open",
            placeSubtitle(place(cuisine = "pizza", distanceM = 640.0), OPEN, UnitSystem.MILES),
        )
    }

    @Test
    fun subtitle_drops_unknown_parts() {
        assertEquals("640 m", placeSubtitle(place(distanceM = 640.0), UNKNOWN, UnitSystem.KM))
    }
}
