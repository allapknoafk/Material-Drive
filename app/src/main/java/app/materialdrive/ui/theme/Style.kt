package app.materialdrive.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import app.materialdrive.core.settings.ThemeMode
import app.materialdrive.core.settings.UiStyle

val LocalUiStyle = staticCompositionLocalOf { UiStyle.EXPRESSIVE }

val LocalThemeMode = staticCompositionLocalOf { ThemeMode.DARK }
