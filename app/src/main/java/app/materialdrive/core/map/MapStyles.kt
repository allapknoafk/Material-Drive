package app.materialdrive.core.map

import androidx.compose.runtime.staticCompositionLocalOf
import app.materialdrive.core.settings.Servers
import app.materialdrive.core.settings.Settings
import app.materialdrive.core.settings.ThemeMode
import app.materialdrive.core.settings.UiStyle
import app.materialdrive.core.settings.themeOf
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonPrimitive

data class MapStyles(
    val light: String = Servers.MAP_STYLE_LIGHT,
    val dark: String = Servers.MAP_STYLE_DARK,
    val blackBackground: Boolean = false,
)

val LocalMapStyles = staticCompositionLocalOf { MapStyles() }

const val MODERN_MAP_STYLE_LIGHT = "https://tiles.openfreemap.org/styles/positron"

// Positron is all greys; a little green and blue makes it read as a place.
private val POSITRON_TINTS = mapOf(
    "park" to "#dcebd6",
    "landcover_wood" to "#d2e4cc",
    "water" to "#bcd6ea",
    "waterway" to "#a8c8e2",
)

fun styleTints(styleUrl: String): Map<String, String> =
    if (styleUrl == MODERN_MAP_STYLE_LIGHT) POSITRON_TINTS else emptyMap()

const val LABEL_SCALE = 1.2f

fun mapStylesFor(s: Settings): MapStyles {
    val modern = s.style == UiStyle.MODERN
    val light = Servers.customMapStyleLight(s) ?: if (modern) MODERN_MAP_STYLE_LIGHT else Servers.MAP_STYLE_LIGHT
    val dark = Servers.mapStyleDark(s)
    return MapStyles(light, dark, blackBackground = modern && themeOf(s.dark, s.amoled) == ThemeMode.AMOLED)
}

// Zoom curves can't sit inside a product expression, so their stops are scaled instead.
internal fun scaleTextSize(size: JsonElement, scale: Float): JsonElement {
    val array = size as? JsonArray
    val head = array?.firstOrNull()?.takeIf { it.isJsonPrimitive }?.asString
    val zoomCurve = array != null && when (head) {
        "interpolate" -> array.size() > 3 && array[2].isZoom()
        "step" -> array.size() > 2 && array[1].isZoom()
        else -> false
    }
    if (!zoomCurve) return product(size, scale)
    val out = JsonArray()
    array!!.forEachIndexed { i, e ->
        val isValue = (head == "step" && i == 2) || (i >= 4 && i % 2 == 0)
        out.add(if (isValue) scaleValue(e, scale) else e)
    }
    return out
}

private fun JsonElement.isZoom(): Boolean =
    this is JsonArray && size() == 1 && get(0).let { it.isJsonPrimitive && it.asString == "zoom" }

private fun scaleValue(value: JsonElement, scale: Float): JsonElement =
    if (value.isJsonPrimitive && value.asJsonPrimitive.isNumber) {
        JsonPrimitive(Math.round(value.asDouble * scale.exact * 1000) / 1000.0)
    } else {
        product(value, scale)
    }

private fun product(value: JsonElement, scale: Float): JsonElement = JsonArray().apply {
    add("*")
    add(scale.exact)
    add(value)
}

// 1.15f as 1.15 rather than 1.149999976158142.
private val Float.exact: Double get() = toString().toDouble()
