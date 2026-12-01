package app.materialdrive.core.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import app.materialdrive.core.units.UnitSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class MapApp(val label: String, val packages: List<String>) {
    ORGANIC_MAPS("Organic Maps", listOf("app.organicmaps")),
    COMAPS("CoMaps", listOf("app.comaps.fdroid", "app.comaps.google", "app.comaps")),
    OSMAND("OsmAnd", listOf("net.osmand.plus", "net.osmand")),
    GOOGLE_MAPS("Google Maps", listOf("com.google.android.apps.maps")),
    ANY("Any map app", emptyList()),
}

enum class Colorway(val label: String) {
    MONO("Mono"),
    OCEAN("Ocean"),
    FOREST("Forest"),
    SUNSET("Sunset"),
    ROSE("Rose"),
    WALLPAPER("Wallpaper"),
}

enum class DriveView(val label: String) {
    MAP("Map"),
    PROGRESS("Progress"),
}

enum class ContrastLevel(val label: String) {
    STANDARD("Standard"),
    MEDIUM("Medium"),
    HIGH("High"),
}

enum class UiStyle(val label: String) {
    EXPRESSIVE("Expressive"),
    MODERN("Modern"),
}

enum class MarkerStyle(val label: String) {
    COOKIE("Cookie"),
    CAR("Car"),
    ARROW("Arrow"),
}

data class Settings(
    val orsKey: String = "",
    val units: UnitSystem = UnitSystem.MILES,
    val voice: Boolean = true,
    val mapApp: MapApp = MapApp.ANY,
    val dark: Boolean = true,
    val animated: Boolean = true,
    val colorway: Colorway = Colorway.MONO,
    val amoled: Boolean = false,
    val haptics: Boolean = true,
    val speedAlert: Int = 0,
    val demo: Boolean = false,
    val driveView: DriveView = DriveView.MAP,
    val routingServer: String = "",
    val searchServer: String = "",
    val mapStyleLight: String = "",
    val mapStyleDark: String = "",
    val style: UiStyle = UiStyle.EXPRESSIVE,
    val marker: MarkerStyle = MarkerStyle.COOKIE,
    val placesServer: String = "",
    val reviewsServer: String = "",
)

interface SettingsStore {
    val settings: Flow<Settings>
    suspend fun update(transform: (Settings) -> Settings)
}

class DataStoreSettingsStore(private val dataStore: DataStore<Preferences>) : SettingsStore {
    private val keyOrs = stringPreferencesKey("ors_key")
    private val keyUnits = stringPreferencesKey("units")
    private val keyVoice = booleanPreferencesKey("voice")
    private val keyMapApp = stringPreferencesKey("map_app")
    private val keyDark = booleanPreferencesKey("dark")
    private val keyAnimated = booleanPreferencesKey("animated")
    private val keyColorway = stringPreferencesKey("colorway")
    private val keyAmoled = booleanPreferencesKey("amoled")
    private val keyHaptics = booleanPreferencesKey("haptics")
    private val keySpeedAlert = intPreferencesKey("speed_alert")
    private val keyDemo = booleanPreferencesKey("demo")
    private val keyDriveView = stringPreferencesKey("drive_view")
    private val keyRoutingServer = stringPreferencesKey("routing_server")
    private val keySearchServer = stringPreferencesKey("search_server")
    private val keyMapStyleLight = stringPreferencesKey("map_style_light")
    private val keyMapStyleDark = stringPreferencesKey("map_style_dark")
    private val keyStyle = stringPreferencesKey("ui_style")
    private val keyMarker = stringPreferencesKey("marker")
    private val keyPlacesServer = stringPreferencesKey("places_server")
    private val keyReviewsServer = stringPreferencesKey("reviews_server")

    override val settings: Flow<Settings> = dataStore.data.map { p ->
        val d = Settings()
        Settings(
            orsKey = p[keyOrs] ?: d.orsKey,
            units = p[keyUnits]?.let { runCatching { UnitSystem.valueOf(it) }.getOrNull() } ?: d.units,
            voice = p[keyVoice] ?: d.voice,
            mapApp = p[keyMapApp]?.let { runCatching { MapApp.valueOf(it) }.getOrNull() } ?: d.mapApp,
            dark = p[keyDark] ?: d.dark,
            animated = p[keyAnimated] ?: d.animated,
            colorway = p[keyColorway]?.let { runCatching { Colorway.valueOf(it) }.getOrNull() } ?: d.colorway,
            amoled = p[keyAmoled] ?: d.amoled,
            haptics = p[keyHaptics] ?: d.haptics,
            speedAlert = p[keySpeedAlert] ?: d.speedAlert,
            demo = p[keyDemo] ?: d.demo,
            driveView = p[keyDriveView]?.let { runCatching { DriveView.valueOf(it) }.getOrNull() } ?: d.driveView,
            routingServer = p[keyRoutingServer] ?: d.routingServer,
            searchServer = p[keySearchServer] ?: d.searchServer,
            mapStyleLight = p[keyMapStyleLight] ?: d.mapStyleLight,
            mapStyleDark = p[keyMapStyleDark] ?: d.mapStyleDark,
            style = p[keyStyle]?.let { runCatching { UiStyle.valueOf(it) }.getOrNull() } ?: d.style,
            marker = p[keyMarker]?.let { runCatching { MarkerStyle.valueOf(it) }.getOrNull() } ?: d.marker,
            placesServer = p[keyPlacesServer] ?: d.placesServer,
            reviewsServer = p[keyReviewsServer] ?: d.reviewsServer,
        )
    }

    override suspend fun update(transform: (Settings) -> Settings) {
        val next = transform(settings.first()).let {
            it.copy(
                orsKey = it.orsKey.trim(),
                routingServer = it.routingServer.trim(),
                searchServer = it.searchServer.trim(),
                mapStyleLight = it.mapStyleLight.trim(),
                mapStyleDark = it.mapStyleDark.trim(),
                placesServer = it.placesServer.trim(),
                reviewsServer = it.reviewsServer.trim(),
            )
        }
        dataStore.edit { p ->
            p[keyOrs] = next.orsKey
            p[keyUnits] = next.units.name
            p[keyVoice] = next.voice
            p[keyMapApp] = next.mapApp.name
            p[keyDark] = next.dark
            p[keyAnimated] = next.animated
            p[keyColorway] = next.colorway.name
            p[keyAmoled] = next.amoled
            p[keyHaptics] = next.haptics
            p[keySpeedAlert] = next.speedAlert
            p[keyDemo] = next.demo
            p[keyDriveView] = next.driveView.name
            p[keyRoutingServer] = next.routingServer
            p[keySearchServer] = next.searchServer
            p[keyMapStyleLight] = next.mapStyleLight
            p[keyMapStyleDark] = next.mapStyleDark
            p[keyStyle] = next.style.name
            p[keyMarker] = next.marker.name
            p[keyPlacesServer] = next.placesServer
            p[keyReviewsServer] = next.reviewsServer
        }
    }
}
