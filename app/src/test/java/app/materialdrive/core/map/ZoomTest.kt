package app.materialdrive.core.map

import org.junit.Assert.assertEquals
import org.junit.Test

class ZoomTest {
    @Test
    fun default_is_a_close_street_level_view() {
        assertEquals(17.0, DEFAULT_ZOOM, 0.0)
    }

    @Test
    fun adjust_moves_by_the_step() {
        assertEquals(18.0, adjustZoom(17.0, +1.0), 1e-9)
        assertEquals(16.0, adjustZoom(17.0, -1.0), 1e-9)
    }

    @Test
    fun adjust_stays_within_the_limits() {
        assertEquals(MAX_ZOOM, adjustZoom(MAX_ZOOM, +1.0), 0.0)
        assertEquals(MIN_ZOOM, adjustZoom(MIN_ZOOM, -1.0), 0.0)
        assertEquals(MAX_ZOOM, adjustZoom(MAX_ZOOM - 0.4, +1.0), 0.0)
    }
}
