package app.materialdrive.core.map

import app.materialdrive.core.nav.LatLon

const val DEFAULT_ZOOM = 17.0
const val HOME_ZOOM = 15.0
const val MIN_ZOOM = 11.0
const val MAX_ZOOM = 20.0

fun adjustZoom(current: Double, delta: Double): Double = (current + delta).coerceIn(MIN_ZOOM, MAX_ZOOM)

const val AUTO_FOLLOW_MS = 15_000L

fun shouldFollow(lastGestureMs: Long?, nowMs: Long): Boolean =
    lastGestureMs == null || nowMs - lastGestureMs >= AUTO_FOLLOW_MS

fun fitPoints(position: LatLon?, pins: List<LatLon>): List<LatLon>? =
    if (pins.isEmpty()) null else listOfNotNull(position) + pins

fun homeFit(position: LatLon?, nearby: List<LatLon>, pick: LatLon?): List<LatLon>? =
    fitPoints(position, nearby) ?: pick?.let { listOf(it) }
