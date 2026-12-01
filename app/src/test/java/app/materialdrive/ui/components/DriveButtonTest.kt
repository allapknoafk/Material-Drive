package app.materialdrive.ui.components

import androidx.compose.ui.graphics.Color
import app.materialdrive.core.settings.Colorway
import app.materialdrive.core.settings.ThemeMode
import app.materialdrive.core.settings.UiStyle
import app.materialdrive.ui.theme.DrivePalette
import app.materialdrive.ui.theme.contrastRatio
import app.materialdrive.ui.theme.modernPalette
import app.materialdrive.ui.theme.paletteFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveButtonTest {
    private fun check(name: String, palette: DrivePalette, style: UiStyle) {
        val s = palette.scheme
        val ratio = contrastRatio(filledButtonContent(s, style), filledButtonContainer(s, style))
        assertTrue("$name: $ratio", ratio >= 4.5)
    }

    @Test
    fun modern_filled_button_is_white_on_the_deep_accent_in_every_theme() {
        val light = modernPalette(ThemeMode.LIGHT).scheme.primary
        for (mode in ThemeMode.entries) {
            val s = modernPalette(mode).scheme
            assertEquals("$mode container", light, filledButtonContainer(s, UiStyle.MODERN))
            assertEquals("$mode content", Color.White, filledButtonContent(s, UiStyle.MODERN))
            check("modern $mode", modernPalette(mode), UiStyle.MODERN)
        }
    }

    @Test
    fun filled_button_reads_in_every_expressive_colorway() {
        for (c in Colorway.entries) {
            check("$c light", paletteFor(c, dark = false), UiStyle.EXPRESSIVE)
            check("$c dark", paletteFor(c, dark = true), UiStyle.EXPRESSIVE)
            check("$c amoled", paletteFor(c, dark = true, amoled = true), UiStyle.EXPRESSIVE)
        }
    }
}
