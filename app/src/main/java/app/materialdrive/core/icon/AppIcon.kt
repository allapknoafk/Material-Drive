package app.materialdrive.core.icon

enum class AppIcon(val label: String, val aliasName: String, val swatch: Long) {
    LAVENDER("Lavender", "app.materialdrive.IconLavender", 0xFF8F6BEA),
    MONO("Mono", "app.materialdrive.IconMono", 0xFF3B3C42),
    OCEAN("Ocean", "app.materialdrive.IconOcean", 0xFF4C7FE6),
    FOREST("Forest", "app.materialdrive.IconForest", 0xFF2F9C6A),
    SUNSET("Sunset", "app.materialdrive.IconSunset", 0xFFEE7B45),
    ROSE("Rose", "app.materialdrive.IconRose", 0xFFE05C93);

    companion object {
        val DEFAULT = LAVENDER

        fun active(explicit: (AppIcon) -> Boolean?): AppIcon =
            entries.firstOrNull { explicit(it) ?: (it == DEFAULT) } ?: DEFAULT
    }
}
