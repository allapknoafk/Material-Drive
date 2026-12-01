package app.materialdrive.ui.places

import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.Place
import app.materialdrive.core.places.ReviewSummary
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaceViewsTest {
    @Test
    fun plain_drive_without_a_place() {
        assertEquals("Drive", driveButtonLabel(null))
    }

    @Test
    fun names_the_picked_place() {
        assertEquals("Drive · Big Sur Bakery", driveButtonLabel(Place("Big Sur Bakery", LatLon(36.27, -121.8))))
    }

    @Test
    fun names_only_the_short_part_of_a_long_search_result() {
        assertEquals(
            "Drive · Monterey",
            driveButtonLabel(Place("Monterey, Monterey County, California, United States", LatLon(36.6, -121.89))),
        )
    }

    private fun headline(count: Int) = reviewsHeadline(ReviewSummary(null, count, emptyList()))

    @Test
    fun reviews_headline_counts() {
        assertEquals("1 review", headline(1))
        assertEquals("7 reviews", headline(7))
        assertEquals("0 reviews", headline(0))
    }

    @Test
    fun reviews_headline_marks_the_server_cap() {
        assertEquals("20+ reviews", headline(20))
    }
}
