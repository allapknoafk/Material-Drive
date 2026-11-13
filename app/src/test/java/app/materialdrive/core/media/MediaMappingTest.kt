package app.materialdrive.core.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaMappingTest {

    @Test
    fun no_access_gives_hasAccess_false_and_empty_text() {
        val s = mapPlayback("Song", "Artist", playing = true, positionMs = 1000, durationMs = 5000, hasAccess = false)
        assertFalse(s.hasAccess)
        assertNull(s.title)
        assertNull(s.artist)
        assertFalse(s.isPlaying)
    }

    @Test
    fun with_access_passes_values_through() {
        val s = mapPlayback("Song", "Artist", playing = true, positionMs = 1000, durationMs = 5000, hasAccess = true)
        assertTrue(s.hasAccess)
        assertEquals("Song", s.title)
        assertEquals("Artist", s.artist)
        assertTrue(s.isPlaying)
        assertEquals(1000L, s.positionMs)
        assertEquals(5000L, s.durationMs)
    }

    @Test
    fun blank_title_and_artist_become_null() {
        val s = mapPlayback("   ", "", playing = false, positionMs = 0, durationMs = 0, hasAccess = true)
        assertNull(s.title)
        assertNull(s.artist)
    }

    @Test
    fun negative_position_clamps_to_zero() {
        val s = mapPlayback("A", "B", playing = true, positionMs = -5000, durationMs = 1000, hasAccess = true)
        assertEquals(0L, s.positionMs)
    }

    @Test
    fun duration_unknown_is_zero() {
        val s = mapPlayback("A", "B", playing = true, positionMs = 2000, durationMs = -1, hasAccess = true)
        assertEquals(0L, s.durationMs)
        assertEquals(2000L, s.positionMs) // position is kept when the length is unknown
    }

    @Test
    fun position_past_the_end_clamps_to_duration() {
        val s = mapPlayback("A", "B", playing = true, positionMs = 9000, durationMs = 5000, hasAccess = true)
        assertEquals(5000L, s.positionMs)
    }
}
