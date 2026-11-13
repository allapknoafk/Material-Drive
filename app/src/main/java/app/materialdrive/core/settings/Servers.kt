package app.materialdrive.core.settings

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Server addresses. A blank setting uses the built-in public server. A custom address must be a full
 * https:// URL (Android blocks plain http by default); anything else falls back to the built-in one.
 */
object Servers {
    const val ROUTING = "https://api.openrouteservice.org"
    const val SEARCH = "https://nominatim.openstreetmap.org"

    /** OpenFreeMap vector styles (no key). Dark is used when the app theme is dark. */
    const val MAP_STYLE_LIGHT = "https://tiles.openfreemap.org/styles/liberty"
    const val MAP_STYLE_DARK = "https://tiles.openfreemap.org/styles/dark"

    /** True for a blank entry or a usable https URL. */
    fun isValid(text: String): Boolean = text.isBlank() || clean(text) != null

    /** True when the user has set a usable custom routing server. */
    fun customRouting(s: Settings): Boolean = clean(s.routingServer) != null

    fun routing(s: Settings): String = clean(s.routingServer) ?: ROUTING
    fun search(s: Settings): String = clean(s.searchServer) ?: SEARCH
    fun mapStyleLight(s: Settings): String = clean(s.mapStyleLight) ?: MAP_STYLE_LIGHT

    /** A custom light style with no custom dark style is used for both themes. */
    fun mapStyleDark(s: Settings): String =
        clean(s.mapStyleDark) ?: clean(s.mapStyleLight) ?: MAP_STYLE_DARK

    private fun clean(text: String): String? {
        val t = text.trim().trimEnd('/')
        val url = t.toHttpUrlOrNull() ?: return null
        return if (url.scheme == "https") t else null
    }
}
