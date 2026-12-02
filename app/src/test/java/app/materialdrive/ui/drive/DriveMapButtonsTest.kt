package app.materialdrive.ui.drive

import org.junit.Assert.assertEquals
import org.junit.Test

class DriveMapButtonsTest {

    @Test
    fun each_map_panel_gets_search_end_and_a_view_switch() {
        assertEquals(listOf(MapButton.SEARCH, MapButton.END, MapButton.COMPACT), driveMapButtons(DrivePanel.MAP))
        assertEquals(listOf(MapButton.SEARCH, MapButton.END, MapButton.EXPAND), driveMapButtons(DrivePanel.COMPACT))
        assertEquals(listOf(MapButton.SEARCH, MapButton.END, MapButton.COMPACT), driveMapButtons(DrivePanel.MUSIC))
    }

    @Test
    fun stats_has_no_map_so_no_map_buttons() {
        assertEquals(emptyList<MapButton>(), driveMapButtons(DrivePanel.STATS))
    }

    @Test
    fun end_drive_comes_second_so_the_knob_reaches_it_early() {
        for (panel in DrivePanel.entries.filter { it != DrivePanel.STATS }) {
            assertEquals(MapButton.END, driveMapButtons(panel)[1])
        }
    }
}
