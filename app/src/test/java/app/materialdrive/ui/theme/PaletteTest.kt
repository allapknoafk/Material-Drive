package app.materialdrive.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import app.materialdrive.core.settings.Colorway
import app.materialdrive.core.settings.ContrastLevel
import com.materialkolor.hct.Hct
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reference values for the color maths. */
class PaletteTest {

    private val golden = listOf(
        "ocean|standard|false|" +
            "primary=94A9EE,onPrimary=001A55,primaryContainer=005CFA,onPrimaryContainer=E7EAFF," +
            "secondaryContainer=1B3C8F,tertiary=CAB571,surface=141314,surfaceContainerHigh=282828," +
            "onSurface=E9E7EF,outline=9395A5,danger=FE7488,onDanger=480013,warningContainer=63370B," +
            "onWarningContainer=FFE3CE",
        "ocean|high|true|" +
            "primary=B4C3F3,onPrimary=000000,primaryContainer=003082,onPrimaryContainer=FFFFFF," +
            "secondaryContainer=163176,tertiary=CAB571,surface=000000,surfaceContainerHigh=1B1C1F," +
            "onSurface=E9E7EF,outline=9395A5,danger=FEAFBA,onDanger=000000,warningContainer=522D09," +
            "onWarningContainer=FFFFFF",
        "sunset|medium|true|" +
            "primary=B98B74,onPrimary=000000,primaryContainer=8E3700,onPrimaryContainer=FFF0EA," +
            "secondaryContainer=742C00,tertiary=6A8895,surface=000000,surfaceContainerHigh=201B19," +
            "onSurface=F6E5DE,outline=AC9084,danger=FD7A50,onDanger=2D0900,warningContainer=63370B," +
            "onWarningContainer=FFE3CE",
        "rose|standard|false|" +
            "primary=B9577A,onPrimary=18000C,primaryContainer=772245,onPrimaryContainer=FFE1E7," +
            "secondaryContainer=772245,tertiary=486D65,surface=151313,surfaceContainerHigh=292727," +
            "onSurface=F5E4E7,outline=A98F96,danger=FE7484,onDanger=480011,warningContainer=63370B," +
            "onWarningContainer=FFE3CE",
        "forest|high|false|" +
            "primary=9AD0AF,onPrimary=000000,primaryContainer=003F26,onPrimaryContainer=FFFFFF," +
            "secondaryContainer=003F24,tertiary=9B5857,surface=131313,surfaceContainerHigh=282827," +
            "onSurface=E4EAE3,outline=8B9A8D,danger=FDB38E,onDanger=000000,warningContainer=453400," +
            "onWarningContainer=FFFFFF",
        "wall|standard|true|" +
            "primary=B3A0EB,onPrimary=250068,primaryContainer=773DFF,onPrimaryContainer=EFE7FF," +
            "secondaryContainer=49318A,tertiary=3AA06C,surface=000000,surfaceContainerHigh=1D1B1F," +
            "onSurface=ECE6EE,outline=9993A4,danger=FE7488,onDanger=480013,warningContainer=63370B," +
            "onWarningContainer=FFE3CE",
    )

    private val wallpaperHue = 297.9

    private fun role(p: DrivePalette, name: String): Color = when (name) {
        "primary" -> p.scheme.primary
        "onPrimary" -> p.scheme.onPrimary
        "primaryContainer" -> p.scheme.primaryContainer
        "onPrimaryContainer" -> p.scheme.onPrimaryContainer
        "secondaryContainer" -> p.scheme.secondaryContainer
        "tertiary" -> p.scheme.tertiary
        "surface" -> p.scheme.surface
        "surfaceContainerHigh" -> p.scheme.surfaceContainerHigh
        "onSurface" -> p.scheme.onSurface
        "outline" -> p.scheme.outline
        "danger" -> p.semantic.danger
        "onDanger" -> p.semantic.onDanger
        "warningContainer" -> p.semantic.warningContainer
        "onWarningContainer" -> p.semantic.onWarningContainer
        else -> error(name)
    }

    private fun wayOf(key: String) = when (key) {
        "ocean" -> Colorway.OCEAN
        "forest" -> Colorway.FOREST
        "sunset" -> Colorway.SUNSET
        "rose" -> Colorway.ROSE
        else -> Colorway.WALLPAPER
    }

    private fun close(a: Color, b: Color): Boolean {
        val x = a.toArgb()
        val y = b.toArgb()
        return (0..2).all { abs(((x shr (it * 8)) and 255) - ((y shr (it * 8)) and 255)) <= 1 }
    }

    @Test
    fun the_app_reproduces_the_reference_colors() {
        for (line in golden) {
            val (key, level, amoled, roles) = line.split("|")
            val p = paletteFor(
                wayOf(key), dark = true, amoled = amoled == "true",
                contrast = ContrastLevel.valueOf(level.uppercase()),
                systemHue = if (key == "wall") wallpaperHue else null,
            )
            for (pair in roles.split(",")) {
                val (name, hex) = pair.split("=")
                val want = Color(0xFF000000 or hex.toLong(16))
                assertTrue(
                    "$key/$level/$amoled $name want #$hex got #%06X".format(role(p, name).toArgb() and 0xFFFFFF),
                    close(want, role(p, name)),
                )
            }
        }
    }

    @Test
    fun wallpaper_without_a_system_palette_is_mono() {
        assertEquals(MonoDarkScheme, paletteFor(Colorway.WALLPAPER, dark = true).scheme)
    }

    @Test
    fun wallpaper_takes_its_hue_from_the_phone() {
        val a = paletteFor(Colorway.WALLPAPER, dark = true, systemHue = 30.0).scheme.primary
        val b = paletteFor(Colorway.WALLPAPER, dark = true, systemHue = 200.0).scheme.primary
        assertNotEquals(a, b)
    }

    private val textPairs: (DrivePalette) -> List<Triple<String, Color, Color>> = { p ->
        listOf(
            Triple("onPrimary", p.scheme.onPrimary, p.scheme.primary),
            Triple("onPrimaryContainer", p.scheme.onPrimaryContainer, p.scheme.primaryContainer),
            Triple("onSecondaryContainer", p.scheme.onSecondaryContainer, p.scheme.secondaryContainer),
            Triple("onTertiaryContainer", p.scheme.onTertiaryContainer, p.scheme.tertiaryContainer),
            Triple("onSurface", p.scheme.onSurface, p.scheme.surface),
            Triple("onSurfaceVariant", p.scheme.onSurfaceVariant, p.scheme.surface),
            Triple("onDanger", p.semantic.onDanger, p.semantic.danger),
            Triple("onDangerContainer", p.semantic.onDangerContainer, p.semantic.dangerContainer),
            Triple("onWarning", p.semantic.onWarning, p.semantic.warning),
            Triple("onWarningContainer", p.semantic.onWarningContainer, p.semantic.warningContainer),
        )
    }

    @Test
    fun every_contrast_level_meets_its_target_in_every_theme() {
        val targets = mapOf(ContrastLevel.STANDARD to 4.5, ContrastLevel.MEDIUM to 7.0, ContrastLevel.HIGH to 12.0)
        for (way in Colorway.entries) for (dark in listOf(true, false)) for (amoled in listOf(false, true)) {
            val hue = if (way == Colorway.WALLPAPER) 120.0 else null
            for ((level, need) in targets) {
                val p = paletteFor(way, dark, amoled, level, systemHue = hue)
                for ((name, fg, bg) in textPairs(p)) {
                    val r = contrastRatio(fg, bg)
                    assertTrue("$way dark=$dark amoled=$amoled $level $name %.2f < $need".format(r), r >= need - 0.02)
                }
            }
        }
    }

    @Test
    fun higher_contrast_never_makes_a_pair_worse() {
        for (way in Colorway.entries) {
            val std = paletteFor(way, true, false, ContrastLevel.STANDARD, 120.0.takeIf { way == Colorway.WALLPAPER })
            val high = paletteFor(way, true, false, ContrastLevel.HIGH, 120.0.takeIf { way == Colorway.WALLPAPER })
            val a = textPairs(std)
            val b = textPairs(high)
            for (i in a.indices) assertTrue(
                "$way ${a[i].first}",
                contrastRatio(b[i].second, b[i].third) >= contrastRatio(a[i].second, a[i].third) - 0.01,
            )
        }
    }

    @Test
    fun the_route_line_stays_visible_on_the_map_in_every_theme() {
        for (way in Colorway.entries) for (dark in listOf(true, false)) {
            val p = paletteFor(way, dark, false, ContrastLevel.STANDARD, 120.0.takeIf { way == Colorway.WALLPAPER })
            val line = routeLineColor(p.scheme, dark)
            val map = if (dark) Color(0xFF202020) else Color(0xFFEDE9E3)
            assertTrue(
                "$way dark=$dark route line %.2f".format(contrastRatio(line, map)),
                contrastRatio(line, map) >= 2.99,
            )
        }
    }

    @Test
    fun a_route_line_that_was_already_visible_is_left_alone() {
        val p = paletteFor(Colorway.OCEAN, true)
        assertEquals(p.scheme.tertiary, routeLineColor(p.scheme, true))
    }

    @Test
    fun amoled_backgrounds_are_pure_black_and_cards_step_up() {
        for (way in Colorway.entries) {
            val s = paletteFor(
                way,
                true,
                true,
                ContrastLevel.STANDARD,
                120.0.takeIf { way == Colorway.WALLPAPER },
            ).scheme
            assertEquals("$way", Color.Black, s.surface)
            assertTrue("$way cards lift", s.surfaceContainerHigh.toArgb() != Color.Black.toArgb())
        }
    }

    @Test
    fun harmonizing_moves_the_warning_toward_the_accent() {
        val blue = paletteFor(Colorway.OCEAN, true).semantic.danger
        val green = paletteFor(Colorway.FOREST, true).semantic.danger
        assertNotEquals(blue, green)
    }

    @Test
    fun amoled_card_levels_step_up_in_brightness_in_every_colorway() {
        for (way in Colorway.entries) {
            val s = paletteFor(
                way,
                true,
                true,
                ContrastLevel.STANDARD,
                120.0.takeIf { way == Colorway.WALLPAPER },
            ).scheme
            val levels = listOf(
                s.surfaceContainerLow,
                s.surfaceContainer,
                s.surfaceContainerHigh,
                s.surfaceContainerHighest,
                s.surfaceBright,
            )
                .map { lum(it) }
            for (i in 1 until levels.size) {
                assertTrue(
                    "$way level $i %.4f should be above %.4f".format(levels[i], levels[i - 1]),
                    levels[i] > levels[i - 1] * 1.1 || levels[i - 1] == 0.0 && levels[i] > 0.0,
                )
            }
        }
    }

    private fun lum(c: Color): Double {
        fun lin(v: Int): Double {
            val x = v / 255.0
            return if (x <= 0.04045) x / 12.92 else Math.pow((x + 0.055) / 1.055, 2.4)
        }
        val n = c.toArgb()
        return 0.2126 * lin((n shr 16) and 255) + 0.7152 * lin((n shr 8) and 255) + 0.0722 * lin(n and 255)
    }

    @Test
    fun colored_themes_always_use_high_contrast_and_mono_stays_soft() {
        for (way in Colorway.entries) {
            val expected = if (way == Colorway.MONO) ContrastLevel.STANDARD else ContrastLevel.HIGH
            assertEquals(way.name, expected, contrastFor(way))
        }
    }

    @Test
    fun the_settings_swatch_is_the_accent_the_theme_really_shows() {
        for (way in Colorway.entries) {
            val hue = 120.0.takeIf { way == Colorway.WALLPAPER }
            assertEquals(
                way.name,
                paletteFor(way, true, contrast = contrastFor(way), systemHue = hue).scheme.primary,
                swatchFor(way, true, hue),
            )
        }
    }

    @Test
    fun mono_is_still_the_exact_spec_scheme_in_the_app_theme() {
        assertEquals(MonoDarkScheme, paletteFor(Colorway.MONO, true, contrast = contrastFor(Colorway.MONO)).scheme)
    }

    @Test
    fun the_gps_pill_is_a_light_calm_yellow_in_every_theme() {
        for (way in Colorway.entries) for (dark in listOf(true, false)) {
            val p = paletteFor(
                way,
                dark,
                contrast = contrastFor(way),
                systemHue = 120.0.takeIf { way == Colorway.WALLPAPER },
            )
            val c = Hct.fromInt(p.semantic.calm.toArgb())
            assertTrue("$way dark=$dark tone ${c.tone}", c.tone >= 80.0)
            assertTrue("$way dark=$dark hue ${c.hue}", c.hue in 80.0..112.0)
            assertTrue("$way dark=$dark chroma ${c.chroma}", c.chroma <= 60.0)
            assertTrue("$way dark=$dark text", contrastRatio(p.semantic.onCalm, p.semantic.calm) >= 7.0)
        }
    }
}
