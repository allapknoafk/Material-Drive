package app.materialdrive.core.map

/** A close street-level view that follows the car. */
const val DEFAULT_ZOOM = 17.0
const val MIN_ZOOM = 11.0
const val MAX_ZOOM = 20.0

/** Zoom after a step of [delta] levels, kept within [MIN_ZOOM]..[MAX_ZOOM]. */
fun adjustZoom(current: Double, delta: Double): Double = (current + delta).coerceIn(MIN_ZOOM, MAX_ZOOM)
