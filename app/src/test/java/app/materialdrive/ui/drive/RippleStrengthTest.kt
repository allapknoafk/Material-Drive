package app.materialdrive.ui.drive

import org.junit.Assert.assertTrue
import org.junit.Test

class RippleStrengthTest {
    @Test
    fun the_ripple_is_barely_gentler_than_the_42_dp_it_was() {
        assertTrue("$RIPPLE_MAX_DP", RIPPLE_MAX_DP in 37f..41.5f)
    }
}
