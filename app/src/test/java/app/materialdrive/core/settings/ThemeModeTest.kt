package app.materialdrive.core.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {

    @Test
    fun amoled_only_counts_in_dark() {
        assertEquals(ThemeMode.LIGHT, themeOf(dark = false, amoled = false))
        assertEquals(ThemeMode.LIGHT, themeOf(dark = false, amoled = true))
        assertEquals(ThemeMode.DARK, themeOf(dark = true, amoled = false))
        assertEquals(ThemeMode.AMOLED, themeOf(dark = true, amoled = true))
    }

    @Test
    fun a_mode_sets_both_switches() {
        Settings().withTheme(ThemeMode.LIGHT).let {
            assertFalse(it.dark)
            assertFalse(it.amoled)
        }
        Settings().withTheme(ThemeMode.DARK).let {
            assertTrue(it.dark)
            assertFalse(it.amoled)
        }
        Settings().withTheme(ThemeMode.AMOLED).let {
            assertTrue(it.dark)
            assertTrue(it.amoled)
        }
    }
}
