package app.materialdrive.core.map

const val DEFAULT_ZOOM = 17.0
const val HOME_ZOOM = 15.0
const val MIN_ZOOM = 11.0
const val MAX_ZOOM = 20.0

fun adjustZoom(current: Double, delta: Double): Double = (current + delta).coerceIn(MIN_ZOOM, MAX_ZOOM)
