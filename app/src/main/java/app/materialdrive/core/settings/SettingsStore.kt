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

/** Map apps the destination can be handed to. Package ids checked against F-Droid and Google Play listings. */
enum class MapApp(val label: String, val packageName: String?) {
    ORGANIC_MAPS("Organic Maps", "app.organicmaps"),
    GOOGLE_MAPS("Google Maps", "com.google.android.apps.maps"),
    ANY("Any map app", null),
}

/** Color themes. MONO is the hand-tuned default; WALLPAPER follows the system palette on Android 12+. */
enum class Colorway(val label: String) {
    MONO("Mono"),
    OCEAN("Ocean"),
    FOREST("Forest"),
    SUNSET("Sunset"),
    ROSE("Rose"),
    WALLPAPER("Wallpaper"),
}

/** What fills the left side of Drive mode. Tapping the speed ring always opens the full-screen stats. */
enum class DriveView(val label: String) {
    MAP("Map"),
    PROGRESS("Progress"),
}

/** How strongly text and controls stand out from their background. The app uses High for the colored themes and Standard for Mono. */
enum class ContrastLevel(val label: String) {
    STANDARD("Standard"),
    MEDIUM("Medium"),
    HIGH("High"),
}

data class Settings(
    val orsKey: String = "",
    val units: UnitSystem = UnitSystem.MILES,
    val voice: Boolean = true,
    val mapApp: MapApp = MapApp.ANY,
    val dark: Boolean = true,
    val animated: Boolean = true,
    val colorway: Colorway = Colorway.MONO,
    /** Pure-black backgrounds in dark mode (saves power on AMOLED/OLED screens). */
    val amoled: Boolean = false,
    /** Short buzzes on presses and with the screen ripple. */
    val haptics: Boolean = true,
    /** Speed at which the ring warns, in the chosen units; 0 is off. */
    val speedAlert: Int = 0,
    /** Replay a scripted drive on Highway 1 instead of using the real GPS and routing. For trying the app indoors. */
    val demo: Boolean = false,
    /** Map (default) or a progress view on the left of the compact Drive layout. */
    val driveView: DriveView = DriveView.MAP,
    /** Custom server addresses; blank uses the built-in server (see [Servers]). */
    val routingServer: String = "",
    val searchServer: String = "",
    val mapStyleLight: String = "",
    val mapStyleDark: String = "",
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
        }
    }
}
