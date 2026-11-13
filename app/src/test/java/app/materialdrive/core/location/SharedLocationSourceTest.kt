package app.materialdrive.core.location

import app.materialdrive.core.trip.LocationFix
import app.materialdrive.fakes.TestRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class SharedLocationSourceTest {

    /** Counts how many times the upstream (the real GPS request) is started and stopped. */
    private class CountingSource : LocationSource {
        val source = MutableSharedFlow<LocationFix>(extraBufferCapacity = 16)
        var starts = 0
        var stops = 0
        override fun fixes(): Flow<LocationFix> = flow {
            starts++
            try {
                source.collect { emit(it) }
            } finally {
                stops++
            }
        }
    }

    private fun fix(t: Long) = TestRoute.fixAt(0.0, t)

    @Test
    fun two_collectors_share_one_upstream_request() = runTest {
        val up = CountingSource()
        val shared = SharedLocationSource(up, backgroundScope, stopTimeoutMs = 15_000)
        val a = mutableListOf<Long>()
        val b = mutableListOf<Long>()
        backgroundScope.launch { shared.fixes().collect { a += it.timeMs } }
        backgroundScope.launch { shared.fixes().collect { b += it.timeMs } }
        runCurrent()
        up.source.emit(fix(1)); runCurrent()
        assertEquals(1, up.starts)
        assertEquals(listOf(1L), a)
        assertEquals(listOf(1L), b)
    }

    @Test
    fun the_request_survives_a_short_gap_between_screens() = runTest {
        val up = CountingSource()
        val shared = SharedLocationSource(up, backgroundScope, stopTimeoutMs = 15_000)
        val first = backgroundScope.launch { shared.fixes().collect { } }
        runCurrent()
        first.cancel(); runCurrent()          // Home leaves ...
        advanceTimeBy(5_000)                   // ... a few seconds pass ...
        backgroundScope.launch { shared.fixes().collect { } }  // ... Drive arrives
        runCurrent()
        assertEquals("GPS must not be restarted", 1, up.starts)
        assertEquals(0, up.stops)
    }

    @Test
    fun the_request_stops_after_the_timeout_with_no_listeners() = runTest {
        val up = CountingSource()
        val shared = SharedLocationSource(up, backgroundScope, stopTimeoutMs = 15_000)
        val job = backgroundScope.launch { shared.fixes().collect { } }
        runCurrent()
        job.cancel(); runCurrent()
        advanceTimeBy(14_000); runCurrent()
        assertEquals(0, up.stops)
        advanceTimeBy(2_000); runCurrent()
        assertEquals(1, up.stops)
    }

    @Test
    fun an_upstream_error_reaches_the_collector_and_does_not_crash_the_scope() = runTest {
        val failing = object : LocationSource {
            override fun fixes(): Flow<LocationFix> = flow { throw IllegalArgumentException("no gps provider") }
        }
        val shared = SharedLocationSource(failing, backgroundScope, stopTimeoutMs = 15_000)
        var caught: Throwable? = null
        val job: Job = backgroundScope.launch {
            try {
                shared.fixes().collect { }
            } catch (e: IllegalArgumentException) {
                caught = e
            }
        }
        runCurrent()
        assertTrue("collector should have seen the error", caught is IllegalArgumentException)
        job.cancel()
    }

    @Test
    fun a_new_collector_after_an_error_tries_again() = runTest {
        var attempts = 0
        val flaky = object : LocationSource {
            override fun fixes(): Flow<LocationFix> = flow {
                attempts++
                if (attempts == 1) throw SecurityException("no permission yet")
                emit(fix(7))
            }
        }
        val shared = SharedLocationSource(flaky, backgroundScope, stopTimeoutMs = 0)
        try {
            shared.fixes().first()
            fail("first attempt should fail")
        } catch (e: SecurityException) {
            // expected
        }
        delay(1); runCurrent()
        assertEquals(7L, shared.fixes().first().timeMs)
        assertEquals(2, attempts)
    }
}
