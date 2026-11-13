package app.materialdrive.ui.drive

import androidx.compose.ui.graphics.Color
import app.materialdrive.core.settings.DriveView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteProgressTest {

    @Test
    fun progress_is_how_much_of_the_trip_is_behind_you() {
        assertEquals(0f, tripProgress(0.0, 10_000.0)!!, 1e-6f)
        assertEquals(0.25f, tripProgress(2_500.0, 7_500.0)!!, 1e-6f)
        assertEquals(1f, tripProgress(10_000.0, 0.0)!!, 1e-6f)
    }

    @Test
    fun a_wrong_turn_dips_the_progress_a_little_instead_of_resetting_it() {
        val before = tripProgress(8_000.0, 2_000.0)!!
        val afterDetour = tripProgress(8_500.0, 3_000.0)!! // drove 500 m the wrong way, new route is 3 km
        assertEquals(0.8f, before, 1e-6f)
        assertTrue("dipped from $before to $afterDetour", afterDetour < before && afterDetour > 0.7f)
    }

    @Test
    fun progress_stays_between_zero_and_one() {
        assertEquals(1f, tripProgress(5_000.0, -5.0)!!, 0f)
        assertEquals(0f, tripProgress(-1.0, 5_000.0)!!, 0f)
    }

    @Test
    fun there_is_no_progress_without_a_route() {
        assertNull(tripProgress(1_000.0, null))
        assertNull(tripProgress(0.0, 0.0))
    }

    @Test
    fun the_percentage_rounds_to_the_nearest_whole_number() {
        assertEquals(0, percentOf(0f))
        assertEquals(76, percentOf(0.756f))
        assertEquals(99, percentOf(0.994f))
        assertEquals(100, percentOf(0.996f))
        assertEquals(100, percentOf(1f))
    }

    @Test
    fun a_milestone_is_reported_when_a_quarter_is_crossed_going_forward() {
        assertEquals(25, milestoneCrossed(0.24f, 0.26f))
        assertEquals(75, milestoneCrossed(0.74f, 0.76f))
        assertEquals(100, milestoneCrossed(0.99f, 1f))
    }

    @Test
    fun no_milestone_between_quarters_or_when_going_backwards() {
        assertNull(milestoneCrossed(0.5f, 0.51f))
        assertNull(milestoneCrossed(0.8f, 0.2f))
        assertNull(milestoneCrossed(0.3f, 0.3f))
    }

    @Test
    fun a_big_jump_reports_the_furthest_milestone_passed() {
        assertEquals(75, milestoneCrossed(0.1f, 0.8f))
    }

    @Test
    fun the_exact_milestone_counts_once_when_reached() {
        assertEquals(50, milestoneCrossed(0.49f, 0.5f))
        assertNull(milestoneCrossed(0.5f, 0.55f))
    }

    @Test
    fun the_progress_colour_moves_from_the_start_colour_to_the_finish_colour() {
        val start = Color(0xFFFF0000)
        val finish = Color(0xFF0000FF)
        assertEquals(start, progressColor(0f, start, finish))
        assertEquals(finish, progressColor(1f, start, finish))
        val mid = progressColor(0.5f, start, finish)
        assertEquals(0.5f, mid.red, 0.01f)
        assertEquals(0.5f, mid.blue, 0.01f)
    }

    // ---- the progress card next to the directions ----

    @Test
    fun the_card_sits_next_to_the_directions_in_the_compact_and_music_layouts() {
        assertTrue(showProgressCard(DrivePanel.COMPACT, DriveView.MAP, hasProgress = true))
        assertTrue(showProgressCard(DrivePanel.MUSIC, DriveView.MAP, hasProgress = true))
    }

    @Test
    fun the_card_is_left_out_where_the_percentage_is_already_big_or_has_its_own_pill() {
        assertFalse(showProgressCard(DrivePanel.STATS, DriveView.MAP, hasProgress = true))
        assertFalse(showProgressCard(DrivePanel.MAP, DriveView.MAP, hasProgress = true))
        assertFalse(showProgressCard(DrivePanel.COMPACT, DriveView.PROGRESS, hasProgress = true))
    }

    @Test
    fun there_is_no_card_without_a_route_to_measure() {
        assertFalse(showProgressCard(DrivePanel.COMPACT, DriveView.MAP, hasProgress = false))
    }
}
