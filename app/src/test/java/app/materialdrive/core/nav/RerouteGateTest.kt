package app.materialdrive.core.nav

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RerouteGateTest {

    private var now = 0L
    private fun gate() = RerouteGate(now = { now })

    @Test
    fun allows_first_request() {
        assertTrue(gate().tryAcquire())
    }

    @Test
    fun blocks_requests_within_min_interval() {
        val g = gate()
        assertTrue(g.tryAcquire())
        now += 14_999
        assertFalse(g.tryAcquire())
    }

    @Test
    fun allows_after_interval() {
        val g = gate()
        assertTrue(g.tryAcquire())
        now += 15_000
        assertTrue(g.tryAcquire())
    }

    @Test
    fun caps_requests_per_hour() {
        val g = gate()
        repeat(20) {
            assertTrue("request ${it + 1}", g.tryAcquire())
            now += 15_000
        }
        assertFalse("21st within the hour", g.tryAcquire())
        now += 3_600_000
        assertTrue("allowed again after the hour", g.tryAcquire())
    }

    @Test
    fun a_refused_request_does_not_extend_the_wait() {
        val g = gate()
        assertTrue(g.tryAcquire())
        now += 10_000
        assertFalse(g.tryAcquire())
        now += 5_000 // 15 s since the last granted request
        assertTrue(g.tryAcquire())
    }
}
