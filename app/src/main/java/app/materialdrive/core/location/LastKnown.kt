package app.materialdrive.core.location

import app.materialdrive.core.trip.LocationFix

fun newestFix(fixes: List<LocationFix?>): LocationFix? = fixes.filterNotNull().maxByOrNull { it.timeMs }
