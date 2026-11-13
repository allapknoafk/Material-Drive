package app.materialdrive.ui.drive

import app.materialdrive.core.nav.ANNOUNCE_NEAR_M
import app.materialdrive.core.units.UnitSystem
import kotlin.math.roundToInt

/**
 * What the Drive screen is warning about right now. GPS_LOST outranks the speed tiers because the speed is stale;
 * DANGER_SPEED (above 75 mph or 120 km/h) outranks plain speeding.
 */
enum class DriveAlert { NONE, GPS_LOST, OVER_SPEED, DANGER_SPEED }

/** Seconds without a GPS fix before the signal counts as lost. */
const val GPS_QUIET_LIMIT_S = 8

private const val KM_PER_MILE = 1.609344
private const val DANGER_MPH = 75
private const val DANGER_KMH = 120

/** Speeding starts above [limit] and ends once back [margin] below it, so it does not flicker at the limit. */
fun speedOver(wasOver: Boolean, speed: Int?, limit: Int, margin: Int = 2): Boolean {
    if (limit <= 0 || speed == null) return false
    return if (wasOver) speed > limit - margin else speed > limit
}

/**
 * The danger tier: above 75 mph (120 km/h), or above the chosen limit if that is higher. Only while the speed alert
 * is on. Ends a couple of units below, so it does not flicker.
 */
fun speedDanger(wasDanger: Boolean, speed: Int?, limit: Int, units: UnitSystem, margin: Int = 2): Boolean {
    if (limit <= 0 || speed == null) return false
    val threshold = maxOf(if (units == UnitSystem.MILES) DANGER_MPH else DANGER_KMH, limit)
    return if (wasDanger) speed > threshold - margin else speed > threshold
}

/** Only the danger tier keeps the screen jiggling while it lasts. */
fun shakesContinuously(alert: DriveAlert): Boolean = alert == DriveAlert.DANGER_SPEED

fun alertFor(gpsLost: Boolean, overSpeed: Boolean, dangerSpeed: Boolean): DriveAlert = when {
    gpsLost -> DriveAlert.GPS_LOST
    dangerSpeed -> DriveAlert.DANGER_SPEED
    overSpeed -> DriveAlert.OVER_SPEED
    else -> DriveAlert.NONE
}

/** The screen shakes slightly when a warning starts or changes, not while it carries on or ends. */
fun shouldDisrupt(from: DriveAlert?, to: DriveAlert): Boolean = to != DriveAlert.NONE && to != from

/** The next turn is close enough that the banner should call attention to itself. */
fun isTurnImminent(distanceM: Double?): Boolean = distanceM != null && distanceM <= ANNOUNCE_NEAR_M

/** The speed limits offered in Settings, in the chosen units. */
fun speedAlertChoices(units: UnitSystem): List<Int> = when (units) {
    UnitSystem.MILES -> listOf(45, 55, 65, 75, 85)
    UnitSystem.KM -> listOf(70, 90, 105, 120, 135)
}

/** A limit carried across a change of units, to the nearest five. 0 (off) stays off. */
fun convertSpeedAlert(value: Int, from: UnitSystem, to: UnitSystem): Int {
    if (value <= 0 || from == to) return value
    val factor = if (to == UnitSystem.KM) KM_PER_MILE else 1 / KM_PER_MILE
    return ((value * factor) / 5).roundToInt() * 5
}

/** The two GPS messages get a small pill in the top bar; every other notice stays a full-width banner. */
fun DriveMessage.isGpsStatus(): Boolean = this == DriveMessage.NO_FIX || this == DriveMessage.GPS_LOST
