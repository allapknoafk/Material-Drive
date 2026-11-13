package app.materialdrive.core.map

/** Below this speed the GPS bearing is noise, so the map keeps its last heading (about 3.4 mph). */
const val MIN_HEADING_SPEED_MPS = 1.5f

/** Share of the new bearing taken at each fix, so the map turns smoothly instead of twitching. */
const val HEADING_SMOOTHING = 0.6f

/** Signed angle in -180..180 to turn from [from] to [to] by the short way round. */
fun shortestDelta(from: Float, to: Float): Float {
    var d = (to - from) % 360f
    if (d > 180f) d -= 360f
    if (d < -180f) d += 360f
    return d
}

/**
 * The direction the map should face after a fix. Only a moving car with a reported bearing changes it;
 * otherwise the previous heading (or null if there was none) is kept.
 */
fun nextHeading(previous: Float?, speedMps: Float?, bearingDeg: Float?): Float? {
    if (bearingDeg == null || speedMps == null || speedMps < MIN_HEADING_SPEED_MPS) return previous
    val prev = previous ?: return normalize(bearingDeg)
    return normalize(prev + HEADING_SMOOTHING * shortestDelta(prev, bearingDeg))
}

private fun normalize(deg: Float): Float {
    val r = deg % 360f
    return if (r < 0f) r + 360f else r
}
