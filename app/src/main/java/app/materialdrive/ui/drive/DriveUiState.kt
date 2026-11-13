package app.materialdrive.ui.drive

import app.materialdrive.core.map.DEFAULT_ZOOM
import app.materialdrive.core.media.MediaState
import app.materialdrive.core.media.mapPlayback
import app.materialdrive.core.nav.GuidanceState
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.Place
import app.materialdrive.core.nav.Route
import app.materialdrive.core.trip.TripSnapshot

/** Which Drive mode layout is showing: the compact one, full-screen music, full-screen map, or full-screen progress and stats. */
enum class DrivePanel { COMPACT, MUSIC, MAP, STATS }

/** A calm one-line notice about something that is not working. */
enum class DriveMessage { GPS_LOST, NO_FIX, NO_KEY, BAD_KEY, RATE_LIMITED, NO_ROUTE, NO_INTERNET, NO_LOCATION_PERMISSION, NO_GPS }

data class DriveUiState(
    val panel: DrivePanel = DrivePanel.COMPACT,
    /** In the selected units; null while the GPS has no speed. */
    val speed: Int? = null,
    val trip: TripSnapshot = TripSnapshot(0.0, 0, null),
    /** Lifetime meters when the drive started plus this drive's meters. */
    val lifetimeMeters: Double = 0.0,
    val position: LatLon? = null,
    /** Smoothed direction of travel in degrees, or null until the car has moved. */
    val bearingDeg: Float? = null,
    val destination: Place? = null,
    val route: Route? = null,
    val guidance: GuidanceState? = null,
    val media: MediaState = mapPlayback(null, null, false, 0, 0, hasAccess = false),
    val message: DriveMessage? = null,
    val hasFix: Boolean = false,
    /** Map zoom level, shared by all three Drive layouts. */
    val zoom: Double = DEFAULT_ZOOM,
    /** True: the map turns to face the direction of travel. False: north is up. */
    val headingUp: Boolean = true,
    /** Optional tilted view with 3D buildings. */
    val tilted: Boolean = false,
    /** Faster than the speed alert set in Settings. */
    val overSpeed: Boolean = false,
    /** No GPS fix for a while after having had one. */
    val gpsLost: Boolean = false,
    /** Above 75 mph (120 km/h) with the speed alert on. */
    val dangerSpeed: Boolean = false,
    /** This drive is the scripted Demo drive, not the real GPS. Shown on screen so it is never mistaken for a real one. */
    val demo: Boolean = false,
) {
    val alert: DriveAlert get() = alertFor(gpsLost, overSpeed, dangerSpeed)

    /** The notice to show: a problem the drive reported, or else that the GPS has gone quiet. */
    val notice: DriveMessage? get() = message ?: if (gpsLost) DriveMessage.GPS_LOST else null
}
