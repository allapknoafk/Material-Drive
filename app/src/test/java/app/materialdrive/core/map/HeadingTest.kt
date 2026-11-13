package app.materialdrive.core.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HeadingTest {

    @Test
    fun the_first_reading_is_adopted_as_is() {
        assertEquals(90f, nextHeading(null, speedMps = 10f, bearingDeg = 90f)!!, 0.001f)
    }

    @Test
    fun a_nearly_stopped_car_keeps_its_old_heading() {
        assertEquals(90f, nextHeading(90f, speedMps = 0.3f, bearingDeg = 200f)!!, 0.001f)
        assertNull(nextHeading(null, speedMps = 0.3f, bearingDeg = 200f))
    }

    @Test
    fun a_missing_bearing_or_speed_keeps_the_old_heading() {
        assertEquals(90f, nextHeading(90f, speedMps = 10f, bearingDeg = null)!!, 0.001f)
        assertEquals(90f, nextHeading(90f, speedMps = null, bearingDeg = 200f)!!, 0.001f)
    }

    @Test
    fun it_moves_part_of_the_way_toward_the_new_bearing() {
        // 60% of the 60 degree difference
        assertEquals(126f, nextHeading(90f, speedMps = 10f, bearingDeg = 150f)!!, 0.01f)
    }

    @Test
    fun it_takes_the_short_way_across_north() {
        assertEquals(2f, nextHeading(350f, speedMps = 10f, bearingDeg = 10f)!!, 0.01f)
        assertEquals(358f, nextHeading(10f, speedMps = 10f, bearingDeg = 350f)!!, 0.01f)
    }

    @Test
    fun the_result_stays_within_0_to_360() {
        for (prev in listOf(0f, 1f, 179f, 180f, 359f)) for (target in listOf(0f, 90f, 270f, 359f)) {
            val h = nextHeading(prev, 10f, target)!!
            assert(h >= 0f && h < 360f) { "prev=$prev target=$target got $h" }
        }
    }

    @Test
    fun shortestDelta_is_between_minus_180_and_180() {
        assertEquals(20f, shortestDelta(350f, 10f), 0.001f)
        assertEquals(-20f, shortestDelta(10f, 350f), 0.001f)
        assertEquals(60f, shortestDelta(90f, 150f), 0.001f)
        assertEquals(0f, shortestDelta(45f, 45f), 0.001f)
    }
}
