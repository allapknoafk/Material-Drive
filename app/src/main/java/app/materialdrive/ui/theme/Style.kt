package app.materialdrive.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import app.materialdrive.core.settings.ThemeMode
import app.materialdrive.core.settings.UiStyle

val LocalUiStyle = staticCompositionLocalOf { UiStyle.EXPRESSIVE }

val LocalThemeMode = staticCompositionLocalOf { ThemeMode.DARK }

fun expressiveMotion(style: UiStyle, animated: Boolean): Boolean = style == UiStyle.EXPRESSIVE && animated

// Expressive waits for the press animation to play before the screen changes.
fun navDelayMs(style: UiStyle): Long = if (style == UiStyle.EXPRESSIVE) 200L else 0L
