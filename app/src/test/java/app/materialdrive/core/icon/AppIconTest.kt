package app.materialdrive.core.icon

import app.materialdrive.core.settings.Colorway
import org.junit.Assert.assertEquals
import org.junit.Test

class AppIconTest {
    @Test
    fun lavender_is_the_default() {
        assertEquals(AppIcon.LAVENDER, AppIcon.DEFAULT)
    }

    @Test
    fun lavender_first_then_one_icon_per_colorway_except_wallpaper() {
        val expected = listOf("Lavender") + Colorway.entries.filter { it != Colorway.WALLPAPER }.map { it.label }
        assertEquals(expected, AppIcon.entries.map { it.label })
    }

    @Test
    fun alias_names_are_unique_and_live_in_the_app_package() {
        val names = AppIcon.entries.map { it.aliasName }
        assertEquals(names.size, names.toSet().size)
        names.forEach { assertEquals(true, it.startsWith("app.materialdrive.")) }
    }

    @Test
    fun untouched_aliases_mean_the_manifest_default_is_active() {
        assertEquals(AppIcon.LAVENDER, AppIcon.active { null })
    }

    @Test
    fun an_explicitly_enabled_alias_wins() {
        assertEquals(
            AppIcon.ROSE,
            AppIcon.active { if (it == AppIcon.ROSE) true else if (it == AppIcon.LAVENDER) false else null },
        )
    }

    @Test
    fun default_disabled_with_nothing_else_enabled_falls_back_to_default() {
        assertEquals(AppIcon.LAVENDER, AppIcon.active { false })
    }
}
