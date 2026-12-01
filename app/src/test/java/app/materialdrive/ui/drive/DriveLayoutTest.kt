package app.materialdrive.ui.drive

import app.materialdrive.core.media.mapPlayback
import org.junit.Assert.assertEquals
import org.junit.Test

class DriveLayoutTest {

    @Test
    fun taller_than_wide_is_upright_and_short_landscape_is_the_phone_layout() {
        assertEquals(DriveLayout.UPRIGHT, driveLayout(411, 892))
        assertEquals(DriveLayout.LANDSCAPE, driveLayout(892, 411))
        assertEquals(DriveLayout.LARGE_LANDSCAPE, driveLayout(1280, 720))
    }

    @Test
    fun landscape_switches_to_large_at_520_dp_tall() {
        assertEquals(DriveLayout.LANDSCAPE, driveLayout(1000, 519))
        assertEquals(DriveLayout.LARGE_LANDSCAPE, driveLayout(1000, 520))
    }

    @Test
    fun a_square_window_is_landscape() {
        assertEquals(DriveLayout.LARGE_LANDSCAPE, driveLayout(600, 600))
    }

    @Test
    fun music_empty_state_follows_access_then_title() {
        assertEquals(MusicEmpty.GRANT_ACCESS, musicEmpty(mapPlayback(null, null, false, 0, 0, hasAccess = false)))
        assertEquals(MusicEmpty.PLAY_SOMETHING, musicEmpty(mapPlayback(null, null, false, 0, 0, hasAccess = true)))
        assertEquals(MusicEmpty.NONE, musicEmpty(mapPlayback("Song", "Artist", true, 0, 1000, hasAccess = true)))
    }

    @Test
    fun the_top_row_floats_over_the_map_when_the_map_is_full_or_upright() {
        assertEquals(TopRowPlacement.OVER_MAP, topRowPlacement(DrivePanel.MAP, DriveLayout.LANDSCAPE))
        assertEquals(TopRowPlacement.OVER_MAP, topRowPlacement(DrivePanel.MAP, DriveLayout.LARGE_LANDSCAPE))
        DrivePanel.entries.forEach { assertEquals(TopRowPlacement.OVER_MAP, topRowPlacement(it, DriveLayout.UPRIGHT)) }
    }

    @Test
    fun split_panels_in_landscape_split_the_top_row() {
        listOf(DrivePanel.COMPACT, DrivePanel.MUSIC, DrivePanel.STATS).forEach { panel ->
            assertEquals(TopRowPlacement.SPLIT, topRowPlacement(panel, DriveLayout.LANDSCAPE))
            assertEquals(TopRowPlacement.SPLIT, topRowPlacement(panel, DriveLayout.LARGE_LANDSCAPE))
        }
    }

    @Test
    fun map_weights_match_the_bigger_map() {
        assertEquals(0.72f, MAP_WEIGHT_PHONE)
        assertEquals(0.70f, MAP_WEIGHT_LARGE)
    }
}
