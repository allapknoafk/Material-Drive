package app.materialdrive.core.settings

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("AMOLED"),
}

fun themeOf(dark: Boolean, amoled: Boolean): ThemeMode = when {
    !dark -> ThemeMode.LIGHT
    amoled -> ThemeMode.AMOLED
    else -> ThemeMode.DARK
}

fun Settings.withTheme(mode: ThemeMode): Settings = copy(
    dark = mode != ThemeMode.LIGHT,
    amoled = mode == ThemeMode.AMOLED,
)
