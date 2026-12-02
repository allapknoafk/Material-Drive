package app.materialdrive.ui.drive

import app.materialdrive.core.nav.ANNOUNCE_NEAR_M
import app.materialdrive.core.units.UnitSystem
import kotlin.math.roundToInt

enum class DriveAlert { NONE, GPS_LOST, OVER_SPEED, DANGER_SPEED }

const val GPS_QUIET_LIMIT_S = 8

private const val KM_PER_MILE = 1.609344
private const val DANGER_MPH = 75
private const val DANGER_KMH = 120

// Ends [margin] below the limit so the alert does not flicker at the threshold.
fun speedOver(wasOver: Boolean, speed: Int?, limit: Int, margin: Int = 2): Boolean {
    if (limit <= 0 || speed == null) return false
    return if (wasOver) speed > limit - margin else speed > limit
}

fun speedDanger(wasDanger: Boolean, speed: Int?, limit: Int, units: UnitSystem, margin: Int = 2): Boolean {
    if (limit <= 0 || speed == null) return false
    val threshold = maxOf(if (units == UnitSystem.MILES) DANGER_MPH else DANGER_KMH, limit)
    return if (wasDanger) speed > threshold - margin else speed > threshold
}

fun shakesContinuously(alert: DriveAlert): Boolean = alert == DriveAlert.DANGER_SPEED

fun alertFor(gpsLost: Boolean, overSpeed: Boolean, dangerSpeed: Boolean): DriveAlert = when {
    gpsLost -> DriveAlert.GPS_LOST
    dangerSpeed -> DriveAlert.DANGER_SPEED
    overSpeed -> DriveAlert.OVER_SPEED
    else -> DriveAlert.NONE
}

fun shouldDisrupt(from: DriveAlert?, to: DriveAlert): Boolean = to != DriveAlert.NONE && to != from

fun isTurnImminent(distanceM: Double?): Boolean = distanceM != null && distanceM <= ANNOUNCE_NEAR_M

fun speedAlertChoices(units: UnitSystem): List<Int> = when (units) {
    UnitSystem.MILES -> listOf(45, 55, 65, 75, 85)
    UnitSystem.KM -> listOf(70, 90, 105, 120, 135)
}

fun convertSpeedAlert(value: Int, from: UnitSystem, to: UnitSystem): Int {
    if (value <= 0 || from == to) return value
    val factor = if (to == UnitSystem.KM) KM_PER_MILE else 1 / KM_PER_MILE
    return ((value * factor) / 5).roundToInt() * 5
}

fun DriveMessage.isGpsStatus(): Boolean = this == DriveMessage.NO_FIX || this == DriveMessage.GPS_LOST

fun DriveMessage.isRetryable(): Boolean =
    this == DriveMessage.NO_ROUTE || this == DriveMessage.NO_INTERNET || this == DriveMessage.RATE_LIMITED
