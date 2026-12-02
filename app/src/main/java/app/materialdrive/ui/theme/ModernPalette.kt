package app.materialdrive.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import app.materialdrive.core.settings.ThemeMode

private class ModernColors(
    val background: Long, val card: Long, val raised: Long,
    val text: Long, val secondary: Long, val divider: Long,
    val accent: Long, val onAccent: Long,
)

private val LIGHT = ModernColors(
    0xFFF2F2F5,
    0xFFFFFFFF,
    0xFFF7F7FA,
    0xFF1B1B1F,
    0xFF6B6B73,
    0xFFE3E3E8,
    0xFF0B6EF0,
    0xFFFFFFFF,
)
private val DARK = ModernColors(
    0xFF1E1F22,
    0xFF2A2B2F,
    0xFF34353A,
    0xFFF2F2F5,
    0xFFA2A2AB,
    0xFF3A3B40,
    0xFF4C9BFF,
    0xFF071A33,
)
private val AMOLED = ModernColors(
    0xFF000000,
    0xFF121214,
    0xFF1C1C1F,
    0xFFF2F2F5,
    0xFF9A9AA3,
    0xFF26262A,
    0xFF4C9BFF,
    0xFF071A33,
)

private const val CONTAINER_MIX = 0.15

// Filled buttons keep the light theme's deep accent and white text in every theme.
val ModernFilledContainer = Color(LIGHT.accent)
val ModernFilledContent = Color(LIGHT.onAccent)

fun modernPalette(mode: ThemeMode): DrivePalette {
    val c = when (mode) {
        ThemeMode.LIGHT -> LIGHT
        ThemeMode.DARK -> DARK
        ThemeMode.AMOLED -> AMOLED
    }
    val dark = mode != ThemeMode.LIGHT
    val background = Color(c.background)
    val card = Color(c.card)
    val raised = Color(c.raised)
    val text = Color(c.text)
    val secondary = Color(c.secondary)
    val divider = Color(c.divider)
    val accent = Color(c.accent)
    val onAccent = Color(c.onAccent)
    val accentContainer = mix(card, accent, CONTAINER_MIX)
    val semantic = semanticFor(accent, dark)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val scheme: ColorScheme = base.copy(
        primary = accent, onPrimary = onAccent,
        primaryContainer = accentContainer, onPrimaryContainer = text,
        inversePrimary = accent, surfaceTint = Color.Transparent,
        secondary = accent, onSecondary = onAccent,
        secondaryContainer = accentContainer, onSecondaryContainer = text,
        tertiary = accent, onTertiary = onAccent,
        tertiaryContainer = accentContainer, onTertiaryContainer = text,
        background = background, onBackground = text,
        surface = background, onSurface = text,
        surfaceVariant = raised, onSurfaceVariant = secondary,
        surfaceDim = background, surfaceBright = raised,
        surfaceContainerLowest = background, surfaceContainerLow = card, surfaceContainer = card,
        surfaceContainerHigh = raised, surfaceContainerHighest = raised,
        inverseSurface = text, inverseOnSurface = background,
        outline = secondary, outlineVariant = divider,
        error = semantic.danger, onError = semantic.onDanger,
        errorContainer = semantic.dangerContainer, onErrorContainer = semantic.onDangerContainer,
    )
    return DrivePalette(scheme, semantic)
}
