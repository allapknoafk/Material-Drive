package app.materialdrive.ui.drive

import androidx.compose.ui.graphics.Color
import app.materialdrive.core.settings.ThemeMode
import app.materialdrive.ui.components.glassAlpha
import app.materialdrive.ui.theme.ModernFilledContainer
import app.materialdrive.ui.theme.contrastRatio
import app.materialdrive.ui.theme.modernPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModernDriveCardsTest {
    @Test
    fun turn_card_is_glass_with_main_text_away_from_the_turn() {
        for (mode in ThemeMode.entries) {
            val scheme = modernPalette(mode).scheme
            val colors = turnCardColors(scheme, mode, imminent = false)
            assertEquals("$mode", scheme.surfaceContainer.copy(alpha = glassAlpha(mode)), colors.container)
            assertEquals("$mode", scheme.onSurface, colors.content)
        }
    }

    @Test
    fun near_the_turn_it_is_white_on_the_deep_accent_in_every_theme() {
        for (mode in ThemeMode.entries) {
            val colors = turnCardColors(modernPalette(mode).scheme, mode, imminent = true)
            assertEquals("$mode", ModernFilledContainer, colors.container)
            assertEquals("$mode", Color.White, colors.content)
            assertTrue("$mode", contrastRatio(colors.content, colors.container) >= 4.5)
        }
    }
}
