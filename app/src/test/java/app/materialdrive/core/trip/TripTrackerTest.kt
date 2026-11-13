package app.materialdrive.core.trip

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TripTrackerTest {

    // 0.0008993 degrees of latitude is about 100 m.
    private val hundredMetersLat = 0.0008993

    private fun fix(
        lat: Double,
        t: Long,
        speed: Float? = 15f,
        accuracy: Float = 8f,
        lon: Double = 0.0,
    ) = LocationFix(lat, lon, speed, accuracy, null, t)

    @Test
    fun parked_jitter_adds_no_distance() {
        val tracker = TripTracker()
        var snap = tracker.onFix(fix(0.0, 0, speed = 0f))
        for (i in 1..50) {
            // alternate +/- about 2 m
            val lat = if (i % 2 == 0) 0.00002 else -0.00002
            snap = tracker.onFix(fix(lat, i * 1000L, speed = 0f))
        }
        assertEquals(0.0, snap.distanceM, 0.0)
    }

    @Test
    fun drift_with_zero_speed_adds_nothing_even_when_far_from_anchor() {
        val tracker = TripTracker()
        tracker.onFix(fix(0.0, 0, speed = 0f))
        val snap = tracker.onFix(fix(0.00007, 1000, speed = 0f)) // about 8 m, GPS says stopped
        assertEquals(0.0, snap.distanceM, 0.0)
    }

    @Test
    fun ignores_low_accuracy_fixes() {
        val tracker = TripTracker()
        tracker.onFix(fix(0.0, 0))
        val snap = tracker.onFix(fix(hundredMetersLat, 1000, accuracy = 80f))
        assertEquals(0.0, snap.distanceM, 0.0)
    }

    @Test
    fun accumulates_real_movement() {
        val tracker = TripTracker()
        tracker.onFix(fix(0.0, 0))
        tracker.onFix(fix(hundredMetersLat, 7000))
        val snap = tracker.onFix(fix(2 * hundredMetersLat, 14000))
        assertEquals(200.0, snap.distanceM, 2.0)
    }

    @Test
    fun elapsed_counts_from_first_fix() {
        val tracker = TripTracker()
        tracker.onFix(fix(0.0, 1000))
        val snap = tracker.onFix(fix(0.0, 6000, speed = 0f))
        assertEquals(5000L, snap.elapsedMs)
    }

    @Test
    fun null_speed_is_passed_through() {
        val tracker = TripTracker()
        val snap = tracker.onFix(fix(0.0, 0, speed = null))
        assertNull(snap.speedMps)
    }

    @Test
    fun null_speed_still_counts_real_movement() {
        val tracker = TripTracker()
        tracker.onFix(fix(0.0, 0, speed = null))
        val snap = tracker.onFix(fix(hundredMetersLat, 7000, speed = null))
        assertEquals(100.0, snap.distanceM, 1.0)
    }

    @Test
    fun reset_clears_distance_and_elapsed() {
        val tracker = TripTracker()
        tracker.onFix(fix(0.0, 0))
        tracker.onFix(fix(hundredMetersLat, 7000))
        tracker.reset()
        val snap = tracker.onFix(fix(0.0, 20000, speed = 0f))
        assertEquals(0.0, snap.distanceM, 0.0)
        assertEquals(0L, snap.elapsedMs)
    }
}
