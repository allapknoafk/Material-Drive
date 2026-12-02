package app.materialdrive.core.location

import app.materialdrive.fakes.TestRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlatformLocationSourceTest {
    private fun fix(t: Long) = TestRoute.fixAt(0.0, t)

    @Test
    fun no_fixes_gives_null() {
        assertNull(newestFix(listOf(null, null)))
        assertNull(newestFix(emptyList()))
    }

    @Test
    fun the_newest_fix_wins_and_nulls_are_ignored() {
        assertEquals(2_000L, newestFix(listOf(fix(t = 1_000), null, fix(t = 2_000)))?.timeMs)
    }
}
