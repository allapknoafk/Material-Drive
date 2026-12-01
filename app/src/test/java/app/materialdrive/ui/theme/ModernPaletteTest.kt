package app.materialdrive.ui.theme

import androidx.compose.ui.graphics.Color
import app.materialdrive.core.settings.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModernPaletteTest {
    private fun check(mode: ThemeMode) {
        val s = modernPalette(mode).scheme
        assertTrue("$mode text on card", contrastRatio(s.onSurface, s.surfaceContainer) >= 4.5)
        assertTrue("$mode secondary on card", contrastRatio(s.onSurfaceVariant, s.surfaceContainer) >= 4.5)
        assertTrue("$mode secondary on background", contrastRatio(s.onSurfaceVariant, s.background) >= 4.5)
        assertTrue("$mode text on background", contrastRatio(s.onSurface, s.background) >= 4.5)
        assertTrue("$mode accent on card", contrastRatio(s.primary, s.surfaceContainer) >= 3.0)
        assertTrue("$mode on accent", contrastRatio(s.onPrimary, s.primary) >= 4.5)
    }

    @Test fun light() = check(ThemeMode.LIGHT)
    @Test fun dark() = check(ThemeMode.DARK)
    @Test fun amoled() = check(ThemeMode.AMOLED)

    @Test
    fun amoledIsBlackAndDarkIsMatte() {
        assertEquals(Color.Black, modernPalette(ThemeMode.AMOLED).scheme.background)
        assertNotEquals(Color.Black, modernPalette(ThemeMode.DARK).scheme.background)
    }

    @Test
    fun semanticRolesReadOnTheirContainers() {
        for (mode in ThemeMode.values()) {
            val m = modernPalette(mode).semantic
            assertTrue("$mode danger", contrastRatio(m.onDanger, m.danger) >= 4.5)
            assertTrue("$mode warning", contrastRatio(m.onWarning, m.warning) >= 4.5)
        }
    }
}
