package app.materialdrive.core.map

import app.materialdrive.core.settings.Servers
import app.materialdrive.core.settings.Settings
import app.materialdrive.core.settings.UiStyle
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MapStylesTest {
    @Test fun expressiveDefaultsUseLibertyAndDark() {
        assertEquals(MapStyles(Servers.MAP_STYLE_LIGHT, Servers.MAP_STYLE_DARK), mapStylesFor(Settings()))
    }

    @Test fun modernUsesItsOwnLightStyle() {
        assertEquals(MODERN_MAP_STYLE_LIGHT, mapStylesFor(Settings(style = UiStyle.MODERN)).light)
        assertEquals(Servers.MAP_STYLE_DARK, mapStylesFor(Settings(style = UiStyle.MODERN)).dark)
    }

    @Test fun modernLightIsTintedPositron() {
        assertEquals("https://tiles.openfreemap.org/styles/positron", MODERN_MAP_STYLE_LIGHT)
        val tints = styleTints(MODERN_MAP_STYLE_LIGHT)
        assertEquals(setOf("park", "landcover_wood", "water", "waterway"), tints.keys)
        assertTrue(tints.values.all { it.matches(Regex("#[0-9a-f]{6}")) })
    }

    @Test fun otherStylesKeepTheirOwnColors() {
        assertEquals(emptyMap<String, String>(), styleTints(Servers.MAP_STYLE_LIGHT))
        assertEquals(emptyMap<String, String>(), styleTints(Servers.MAP_STYLE_DARK))
    }

    @Test fun customStyleWinsInBothLooks() {
        val url = "https://t.example.org/s.json"
        val custom = Settings(style = UiStyle.MODERN, mapStyleLight = url)
        assertEquals(MapStyles(url, url), mapStylesFor(custom))
        assertEquals(MapStyles(url, url), mapStylesFor(custom.copy(style = UiStyle.EXPRESSIVE)))
    }

    @Test fun blackBackgroundOnlyForModernAmoled() {
        assertTrue(mapStylesFor(Settings(style = UiStyle.MODERN, dark = true, amoled = true)).blackBackground)
        assertFalse(mapStylesFor(Settings(style = UiStyle.EXPRESSIVE, dark = true, amoled = true)).blackBackground)
        assertFalse(mapStylesFor(Settings(style = UiStyle.MODERN, dark = false, amoled = true)).blackBackground)
    }

    private fun scaled(json: String) = scaleTextSize(JsonParser.parseString(json), 1.2f)

    @Test fun zoomCurveStopsAreScaled() {
        assertEquals(
            JsonParser.parseString("""["interpolate",["linear"],["zoom"],0,12.0,8,16.8]"""),
            scaled("""["interpolate",["linear"],["zoom"],0,10,8,14]"""),
        )
    }

    @Test fun stepValuesAreScaled() {
        assertEquals(
            JsonParser.parseString("""["step",["zoom"],12.0,5,24.0]"""),
            scaled("""["step",["zoom"],10,5,20]"""),
        )
    }

    @Test fun otherExpressionsAreWrapped() {
        assertEquals(
            JsonParser.parseString("""["*",1.2,["get","size"]]"""),
            scaled("""["get","size"]"""),
        )
    }
}
