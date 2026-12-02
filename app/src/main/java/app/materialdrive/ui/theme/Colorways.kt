package app.materialdrive.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import app.materialdrive.core.settings.Colorway
import app.materialdrive.core.settings.ContrastLevel

fun schemeFor(
    colorway: Colorway,
    dark: Boolean,
    amoled: Boolean = false,
    contrast: ContrastLevel = ContrastLevel.STANDARD,
    systemHue: Double? = null,
): ColorScheme = paletteFor(colorway, dark = dark, amoled = amoled, contrast = contrast, systemHue = systemHue).scheme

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

fun swatchFor(colorway: Colorway, dark: Boolean, systemHue: Double? = null): Color = when {
    colorway == Colorway.WALLPAPER && systemHue == null -> Color(0xFF8E8E93)
    else -> schemeFor(colorway, dark, contrast = contrastFor(colorway), systemHue = systemHue).primary
}
