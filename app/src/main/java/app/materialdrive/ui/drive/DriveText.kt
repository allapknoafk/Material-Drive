package app.materialdrive.ui.drive

import app.materialdrive.core.trip.TripSnapshot
import app.materialdrive.core.units.UnitSystem
import app.materialdrive.core.units.formatElapsed
import app.materialdrive.core.units.formatLifetime
import app.materialdrive.core.units.formatTripDistance
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToLong

private val ClockFormat = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

fun arrivalClock(now: LocalTime, remainingS: Double): String =
    ClockFormat.format(now.plusSeconds(remainingS.coerceAtLeast(0.0).roundToLong()))

fun minutesLeft(remainingS: Double): Int =
    if (remainingS <= 0.0) 0 else ceil(remainingS / 60.0).toInt().coerceAtLeast(1)

fun tripLine(trip: TripSnapshot, lifetimeM: Double, units: UnitSystem): String {
    val total = formatLifetime(lifetimeM, units)
    return "${formatTripDistance(trip.distanceM, units)} · ${formatElapsed(trip.elapsedMs)} · $total total"
}
