package app.materialdrive.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import app.materialdrive.core.settings.ThemeMode
import app.materialdrive.ui.theme.contrastRatio
import app.materialdrive.ui.theme.modernPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModernCardTest {
    @Test
    fun glass_is_a_little_clearer_on_amoled() {
        assertEquals(0.92f, glassAlpha(ThemeMode.LIGHT))
        assertEquals(0.92f, glassAlpha(ThemeMode.DARK))
        assertEquals(0.90f, glassAlpha(ThemeMode.AMOLED))
    }

    @Test
    fun text_reads_on_glass_over_white_and_black() {
        for (mode in ThemeMode.entries) {
            val scheme = modernPalette(mode).scheme
            val glass = scheme.surfaceContainer.copy(alpha = glassAlpha(mode))
            for (backdrop in listOf(Color.White, Color.Black)) {
                val ratio = contrastRatio(scheme.onSurface, glass.compositeOver(backdrop))
                assertTrue("$mode over $backdrop: $ratio", ratio >= 4.5)
            }
            val matching = if (mode == ThemeMode.LIGHT) Color.White else Color.Black
            val secondary = contrastRatio(scheme.onSurfaceVariant, glass.compositeOver(matching))
            assertTrue("$mode secondary over its own map: $secondary", secondary >= 4.5)
        }
    }
}
