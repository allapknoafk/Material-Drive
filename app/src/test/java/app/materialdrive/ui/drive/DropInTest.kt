package app.materialdrive.ui.drive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DropInTest {

    @Test
    fun it_starts_fully_above_and_ends_in_place() {
        assertEquals(-800f, dropOffset(0f, fallPx = 800f, bouncePx = 100f), 0f)
        assertEquals(0f, dropOffset(1f, fallPx = 800f, bouncePx = 100f), 0f)
    }

    @Test
    fun falling_comes_down_monotonically() {
        val a = dropOffset(0.3f, 800f, 100f)
        val b = dropOffset(0.7f, 800f, 100f)
        assertTrue(a < b && b < 0f)
    }

    @Test
    fun overshoot_dips_below_rest_by_a_small_amount_not_a_screen_height() {
        val dip = dropOffset(1.16f, fallPx = 800f, bouncePx = 150f)
        assertTrue("dip $dip", dip > 0f && dip < 40f)
    }
}
