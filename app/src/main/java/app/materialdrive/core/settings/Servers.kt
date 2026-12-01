package app.materialdrive.core.settings

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object Servers {
    const val ROUTING = "https://api.openrouteservice.org"
    const val SEARCH = "https://nominatim.openstreetmap.org"
    const val PLACES = "https://overpass-api.de/api/interpreter"
    const val REVIEWS = "https://api.mangrove.reviews"

    const val MAP_STYLE_LIGHT = "https://tiles.openfreemap.org/styles/liberty"
    const val MAP_STYLE_DARK = "https://tiles.openfreemap.org/styles/dark"

    fun isValid(text: String): Boolean = text.isBlank() || clean(text) != null

    fun customRouting(s: Settings): Boolean = clean(s.routingServer) != null

    fun routing(s: Settings): String = clean(s.routingServer) ?: ROUTING
    fun search(s: Settings): String = clean(s.searchServer) ?: SEARCH
    fun places(s: Settings): String = clean(s.placesServer) ?: PLACES
    fun reviews(s: Settings): String = clean(s.reviewsServer) ?: REVIEWS
    fun mapStyleLight(s: Settings): String = customMapStyleLight(s) ?: MAP_STYLE_LIGHT

    fun mapStyleDark(s: Settings): String = customMapStyleDark(s) ?: MAP_STYLE_DARK

    fun customMapStyleLight(s: Settings): String? = clean(s.mapStyleLight)

    fun customMapStyleDark(s: Settings): String? = clean(s.mapStyleDark) ?: clean(s.mapStyleLight)

    private fun clean(text: String): String? {
        val t = text.trim().trimEnd('/')
        val url = t.toHttpUrlOrNull() ?: return null
        return if (url.scheme == "https") t else null
    }
}
