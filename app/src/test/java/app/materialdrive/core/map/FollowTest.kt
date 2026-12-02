package app.materialdrive.core.map

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FollowTest {
    @Test
    fun follows_when_nobody_has_panned() {
        assertTrue(shouldFollow(null, 1_000))
    }

    @Test
    fun auto_resume_waits_the_full_window() {
        assertFalse(shouldFollow(lastGestureMs = 0, nowMs = 14_999))
        assertTrue(shouldFollow(lastGestureMs = 0, nowMs = 15_000))
    }
}
