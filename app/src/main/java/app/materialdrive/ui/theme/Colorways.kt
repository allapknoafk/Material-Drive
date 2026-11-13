package app.materialdrive.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import app.materialdrive.core.settings.Colorway
import app.materialdrive.core.settings.ContrastLevel

/** The colour scheme for a colourway; see [paletteFor] for how each one is built. */
fun schemeFor(
    colorway: Colorway,
    dark: Boolean,
    amoled: Boolean = false,
    contrast: ContrastLevel = ContrastLevel.STANDARD,
    systemHue: Double? = null,
): ColorScheme = paletteFor(colorway, dark, amoled, contrast, systemHue).scheme

/**
 * Pure-black backgrounds for the Mono theme on AMOLED/OLED screens (black pixels are switched off). Cards keep their
 * relative order but are pulled darker so they still stand out against the black. The coloured themes use their
 * own AMOLED card numbers instead.
 */
fun ColorScheme.toAmoled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = lerp(surfaceContainerLow, Color.Black, 0.5f),
    surfaceContainer = lerp(surfaceContainer, Color.Black, 0.4f),
    surfaceContainerHigh = lerp(surfaceContainerHigh, Color.Black, 0.3f),
    surfaceContainerHighest = lerp(surfaceContainerHighest, Color.Black, 0.2f),
    surfaceBright = lerp(surfaceBright, Color.Black, 0.2f),
)

/** The colour shown in the Settings swatch for a colourway. */
fun swatchFor(colorway: Colorway, dark: Boolean, systemHue: Double? = null): Color = when {
    colorway == Colorway.WALLPAPER && systemHue == null -> Color(0xFF8E8E93)
    else -> schemeFor(colorway, dark, contrast = contrastFor(colorway), systemHue = systemHue).primary
}
