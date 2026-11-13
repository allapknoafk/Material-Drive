package app.materialdrive.core.icon

/**
 * Launcher icon colours: Lavender (the default), then one per colourway
 * (Wallpaper is covered by Android 13+ themed icons).
 * Each is an <activity-alias> in the manifest; exactly one is enabled at a time.
 * [swatch] matches @color/ic_bg_* in res/values/ic_launcher_colors.xml.
 */
enum class AppIcon(val label: String, val aliasName: String, val swatch: Long) {
    LAVENDER("Lavender", "app.materialdrive.IconLavender", 0xFF8F6BEA),
    MONO("Mono", "app.materialdrive.IconMono", 0xFF3B3C42),
    OCEAN("Ocean", "app.materialdrive.IconOcean", 0xFF4C7FE6),
    FOREST("Forest", "app.materialdrive.IconForest", 0xFF2F9C6A),
    SUNSET("Sunset", "app.materialdrive.IconSunset", 0xFFEE7B45),
    ROSE("Rose", "app.materialdrive.IconRose", 0xFFE05C93);

    companion object {
        /** The alias the manifest enables out of the box. */
        val DEFAULT = LAVENDER

        /**
         * Which icon the launcher shows, given each alias's explicit state
         * (true = enabled, false = disabled, null = left at its manifest default).
         */
        fun active(explicit: (AppIcon) -> Boolean?): AppIcon =
            entries.firstOrNull { explicit(it) ?: (it == DEFAULT) } ?: DEFAULT
    }
}
