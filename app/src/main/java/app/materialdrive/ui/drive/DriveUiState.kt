package app.materialdrive.ui.drive

import app.materialdrive.core.map.DEFAULT_ZOOM
import app.materialdrive.core.media.MediaState
import app.materialdrive.core.media.mapPlayback
import app.materialdrive.core.nav.GuidanceState
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.Place
import app.materialdrive.core.nav.Route
import app.materialdrive.core.trip.TripSnapshot

enum class DrivePanel { COMPACT, MUSIC, MAP, STATS }

enum class DriveMessage {
    GPS_LOST, NO_FIX, NO_KEY, BAD_KEY, RATE_LIMITED, NO_ROUTE, NO_INTERNET, NO_LOCATION_PERMISSION, NO_GPS,
}

data class DriveUiState(
    val panel: DrivePanel = DrivePanel.COMPACT,
    val speed: Int? = null,
    val trip: TripSnapshot = TripSnapshot(0.0, 0, null),
    val lifetimeMeters: Double = 0.0,
    val position: LatLon? = null,
    val bearingDeg: Float? = null,
    val destination: Place? = null,
    val route: Route? = null,
    val guidance: GuidanceState? = null,
    val media: MediaState = mapPlayback(null, null, false, 0, 0, hasAccess = false),
    val message: DriveMessage? = null,
    val hasFix: Boolean = false,
    val zoom: Double = DEFAULT_ZOOM,
    val headingUp: Boolean = true,
    val tilted: Boolean = false,
    val following: Boolean = true,
    val overSpeed: Boolean = false,
    val gpsLost: Boolean = false,
    val dangerSpeed: Boolean = false,
    val demo: Boolean = false,
) {
    val alert: DriveAlert get() = alertFor(gpsLost, overSpeed, dangerSpeed)

    val notice: DriveMessage? get() = message ?: if (gpsLost) DriveMessage.GPS_LOST else null
}
