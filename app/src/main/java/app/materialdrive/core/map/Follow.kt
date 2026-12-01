package app.materialdrive.core.map

import app.materialdrive.core.nav.LatLon

const val AUTO_FOLLOW_MS = 15_000L

fun shouldFollow(lastGestureMs: Long?, nowMs: Long, autoResume: Boolean): Boolean =
    lastGestureMs == null || (autoResume && nowMs - lastGestureMs >= AUTO_FOLLOW_MS)

fun fitPoints(position: LatLon?, pins: List<LatLon>): List<LatLon>? =
    if (pins.isEmpty()) null else listOfNotNull(position) + pins

fun homeFit(position: LatLon?, nearby: List<LatLon>, pick: LatLon?): List<LatLon>? =
    fitPoints(position, nearby) ?: pick?.let { listOf(it) }
