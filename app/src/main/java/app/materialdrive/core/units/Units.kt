package app.materialdrive.core.units

import java.util.Locale
import kotlin.math.roundToInt

enum class UnitSystem { MILES, KM }

const val METERS_PER_MILE = 1609.344
const val MPS_TO_MPH = 2.2369362920544
const val MPS_TO_KMH = 3.6

fun metersToDistance(meters: Double, units: UnitSystem): Double = when (units) {
    UnitSystem.MILES -> meters / METERS_PER_MILE
    UnitSystem.KM -> meters / 1000.0
}

/** Rounded speed in the unit system, or null when the GPS gave no speed. Never negative. */
fun mpsToSpeed(mps: Float?, units: UnitSystem): Int? {
    if (mps == null) return null
    val factor = if (units == UnitSystem.MILES) MPS_TO_MPH else MPS_TO_KMH
    return (mps.coerceAtLeast(0f) * factor).roundToInt()
}

fun speedLabel(units: UnitSystem): String = if (units == UnitSystem.MILES) "mph" else "km/h"

/** Decimal digits, most significant first. Negative values show as 0. */
fun odometerDigits(value: Int): List<Int> =
    value.coerceAtLeast(0).toString().map { it - '0' }

private const val FEET_PER_METER = 3.28084

/** Compact distance for banners: meters or feet when close, otherwise one decimal of km or miles. */
fun shortDistance(meters: Double, units: UnitSystem): String = when (units) {
    UnitSystem.KM ->
        if (meters >= 1000.0) String.format(Locale.US, "%.1f km", meters / 1000.0)
        else "${(meters / 10.0).roundToInt() * 10} m"
    UnitSystem.MILES -> {
        val miles = meters / METERS_PER_MILE
        if (miles >= 0.1) String.format(Locale.US, "%.1f mi", miles)
        else "${((meters * FEET_PER_METER) / 50.0).roundToInt() * 50} ft"
    }
}

/** m:ss under an hour, h:mm:ss after. Negative counts as zero. */
fun formatElapsed(ms: Long): String {
    val total = (ms.coerceAtLeast(0) / 1000)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s) else String.format(Locale.US, "%d:%02d", m, s)
}

fun formatTripDistance(meters: Double, units: UnitSystem): String =
    String.format(Locale.US, "%.1f %s", metersToDistance(meters, units), distanceUnit(units))

fun formatLifetime(meters: Double, units: UnitSystem): String =
    String.format(Locale.US, "%,.0f %s", metersToDistance(meters, units), distanceUnit(units))

private fun distanceUnit(units: UnitSystem) = if (units == UnitSystem.MILES) "mi" else "km"
