package app.materialdrive.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import app.materialdrive.core.settings.Colorway
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorwayTest {

    private val seeded = listOf(Colorway.OCEAN, Colorway.FOREST, Colorway.SUNSET, Colorway.ROSE)

    private fun contrast(a: Color, b: Color): Float {
        val hi = maxOf(a.luminance(), b.luminance())
        val lo = minOf(a.luminance(), b.luminance())
        return (hi + 0.05f) / (lo + 0.05f)
    }

    @Test
    fun mono_is_exactly_the_spec_scheme() {
        assertEquals(MonoDarkScheme, schemeFor(Colorway.MONO, dark = true))
        assertEquals(MonoLightScheme, schemeFor(Colorway.MONO, dark = false))
    }

    @Test
    fun wallpaper_falls_back_to_mono_when_there_is_no_system_palette() {
        assertEquals(MonoDarkScheme, schemeFor(Colorway.WALLPAPER, dark = true))
        assertEquals(MonoLightScheme, schemeFor(Colorway.WALLPAPER, dark = false))
    }

    @Test
    fun seeded_colorways_keep_text_readable_in_both_modes() {
        for (way in seeded) for (dark in listOf(true, false)) {
            val s = schemeFor(way, dark)
            assertTrue("$way dark=$dark primary", contrast(s.onPrimary, s.primary) >= 4.5f)
            assertTrue("$way dark=$dark primaryContainer", contrast(s.onPrimaryContainer, s.primaryContainer) >= 4.5f)
            assertTrue("$way dark=$dark surface", contrast(s.onSurface, s.surface) >= 7f)
            assertTrue(
                "$way dark=$dark secondaryContainer",
                contrast(s.onSecondaryContainer, s.secondaryContainer) >= 4.5f,
            )
        }
    }

    @Test
    fun dark_schemes_are_darker_than_light_ones() {
        for (way in seeded) {
            assertTrue(way.name, schemeFor(way, true).surface.luminance() < schemeFor(way, false).surface.luminance())
        }
    }

    private val allWays = Colorway.entries

    @Test
    fun amoled_makes_every_dark_background_pure_black() {
        for (way in allWays) {
            val s = schemeFor(way, dark = true, amoled = true)
            assertEquals("$way surface", Color.Black, s.surface)
            assertEquals("$way background", Color.Black, s.background)
            assertEquals("$way surfaceDim", Color.Black, s.surfaceDim)
            assertEquals("$way lowest", Color.Black, s.surfaceContainerLowest)
        }
    }

    @Test
    fun amoled_keeps_cards_distinguishable_from_the_black_background() {
        for (way in allWays) {
            val s = schemeFor(way, dark = true, amoled = true)
            assertTrue("$way surfaceContainerHigh", s.surfaceContainerHigh.luminance() > s.surface.luminance())
        }
    }

    @Test
    fun amoled_keeps_text_readable() {
        for (way in allWays) {
            val s = schemeFor(way, dark = true, amoled = true)
            assertTrue("$way body text", contrast(s.onSurface, s.surface) >= 7f)
            assertTrue("$way on card", contrast(s.onSurface, s.surfaceContainerHigh) >= 7f)
            assertTrue("$way primary button", contrast(s.onPrimary, s.primary) >= 4.5f)
        }
    }

    @Test
    fun amoled_does_nothing_in_light_mode() {
        // ColorScheme has no value equality, so compare the roles that AMOLED would touch.
        for (way in allWays) {
            val plain = schemeFor(way, dark = false)
            val withAmoled = schemeFor(way, dark = false, amoled = true)
            assertEquals("$way surface", plain.surface, withAmoled.surface)
            assertEquals("$way background", plain.background, withAmoled.background)
            assertEquals("$way container", plain.surfaceContainer, withAmoled.surfaceContainer)
            assertEquals("$way high", plain.surfaceContainerHigh, withAmoled.surfaceContainerHigh)
        }
    }

    @Test
    fun colorways_look_different_from_each_other_and_from_mono() {
        val primaries = (seeded + Colorway.MONO).map { schemeFor(it, true).primary }
        assertEquals(primaries.size, primaries.toSet().size)
        for (way in seeded) assertNotEquals(MonoDarkScheme.surface, schemeFor(way, true).surface)
    }
}
