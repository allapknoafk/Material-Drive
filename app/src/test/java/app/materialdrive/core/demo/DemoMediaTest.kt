package app.materialdrive.core.demo

import app.materialdrive.core.media.SwitchingMediaController
import app.materialdrive.fakes.FakeMedia
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DemoMediaTest {

    @Test
    fun the_demo_player_shows_a_song_instead_of_asking_you_to_connect_an_app() = runTest {
        val m = DemoMedia(backgroundScope)
        val s = m.state.value
        assertTrue(s.hasAccess)
        assertNotNull(s.title)
        assertNotNull(s.artist)
        assertTrue(s.isPlaying)
        assertTrue(s.durationMs > 0)
    }

    @Test
    fun the_song_moves_along_while_it_plays() = runTest {
        val m = DemoMedia(backgroundScope)
        val start = m.state.value.positionMs
        advanceTimeBy(5_000); runCurrent()
        assertEquals(start + 5_000, m.state.value.positionMs)
    }

    @Test
    fun pausing_holds_the_position_and_playing_carries_on() = runTest {
        val m = DemoMedia(backgroundScope)
        advanceTimeBy(3_000); runCurrent()
        m.pause()
        val held = m.state.value.positionMs
        assertFalse(m.state.value.isPlaying)
        advanceTimeBy(4_000); runCurrent()
        assertEquals(held, m.state.value.positionMs)
        m.play()
        advanceTimeBy(2_000); runCurrent()
        assertEquals(held + 2_000, m.state.value.positionMs)
    }

    @Test
    fun next_goes_to_another_song_from_the_start_and_wraps_round() = runTest {
        val m = DemoMedia(backgroundScope)
        val first = m.state.value.title
        m.next()
        assertNotEquals(first, m.state.value.title)
        assertEquals(0L, m.state.value.positionMs)
        repeat(DemoMedia.TRACK_COUNT - 1) { m.next() }
        assertEquals(first, m.state.value.title)
    }

    @Test
    fun previous_restarts_the_song_if_it_is_well_underway_and_otherwise_goes_back() = runTest {
        val m = DemoMedia(backgroundScope)
        m.next()
        val second = m.state.value.title
        advanceTimeBy(10_000); runCurrent()
        m.previous() // well into the song: restart it
        assertEquals(second, m.state.value.title)
        assertEquals(0L, m.state.value.positionMs)
        m.previous() // at the start: go back
        assertNotEquals(second, m.state.value.title)
    }

    @Test
    fun a_finished_song_rolls_on_to_the_next_one() = runTest {
        val m = DemoMedia(backgroundScope)
        val first = m.state.value.title
        val remaining = m.state.value.durationMs - m.state.value.positionMs
        advanceTimeBy(remaining + 1_500); runCurrent()
        assertNotEquals(first, m.state.value.title)
    }

    // ---- switching between the real player and the demo ----

    @Test
    fun the_switch_shows_the_real_player_normally_and_the_demo_in_demo_mode() = runTest {
        val real = FakeMedia()
        val demo = DemoMedia(backgroundScope)
        val isDemo = MutableStateFlow(false)
        val sw = SwitchingMediaController(real, demo, isDemo, backgroundScope)
        runCurrent()
        assertEquals(null, sw.state.value.title) // the fake real player has nothing playing
        isDemo.value = true; runCurrent()
        assertEquals(demo.state.value.title, sw.state.value.title)
        isDemo.value = false; runCurrent()
        assertEquals(null, sw.state.value.title)
    }

    @Test
    fun the_buttons_control_whichever_player_is_showing() = runTest {
        val real = FakeMedia()
        val demo = DemoMedia(backgroundScope)
        val isDemo = MutableStateFlow(false)
        val sw = SwitchingMediaController(real, demo, isDemo, backgroundScope)
        sw.next()
        assertEquals(listOf("next"), real.commands)
        isDemo.value = true
        val before = demo.state.value.title
        sw.next()
        assertNotEquals(before, demo.state.value.title)
        assertEquals(listOf("next"), real.commands) // the real player was not touched
    }
}
