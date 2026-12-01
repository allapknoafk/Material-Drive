package app.materialdrive.ui.theme

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class SpacingTest {
    @Test
    fun scaleValues() {
        assertEquals(4.dp, Space.xs)
        assertEquals(8.dp, Space.s)
        assertEquals(12.dp, Space.m)
        assertEquals(16.dp, Space.l)
        assertEquals(24.dp, Space.xl)
        assertEquals(32.dp, Space.xxl)
    }

    @Test
    fun marginGrowsAtTabletWidth() {
        assertEquals(16.dp, screenMargin(411))
        assertEquals(16.dp, screenMargin(599))
        assertEquals(24.dp, screenMargin(600))
    }
}
