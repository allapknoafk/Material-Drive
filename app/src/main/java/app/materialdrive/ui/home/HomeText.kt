package app.materialdrive.ui.home

import app.materialdrive.core.trip.TripSnapshot
import app.materialdrive.core.units.UnitSystem
import app.materialdrive.core.units.formatElapsed
import app.materialdrive.core.units.formatLifetime
import app.materialdrive.core.units.formatTripDistance

fun homeStatsLine(lastTrip: TripSnapshot?, lifetimeM: Double, units: UnitSystem): String {
    val total = "${formatLifetime(lifetimeM, units)} total"
    lastTrip ?: return total
    return "Last trip ${formatTripDistance(lastTrip.distanceM, units)} · ${formatElapsed(lastTrip.elapsedMs)} · $total"
}

// Search results arrive as one comma-separated name; the first part reads as the name, the rest as the address.
fun resultLines(name: String): Pair<String, String> {
    val cut = name.indexOf(',')
    if (cut < 0) return name.trim() to ""
    return name.substring(0, cut).trim() to name.substring(cut + 1).trim()
}
