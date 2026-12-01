package app.materialdrive.core.map

// Below about 3.4 mph the GPS bearing is noise.
const val MIN_HEADING_SPEED_MPS = 1.5f

const val HEADING_SMOOTHING = 0.6f

fun shortestDelta(from: Float, to: Float): Float {
    var d = (to - from) % 360f
    if (d > 180f) d -= 360f
    if (d < -180f) d += 360f
    return d
}

fun nextHeading(previous: Float?, speedMps: Float?, bearingDeg: Float?): Float? {
    if (bearingDeg == null || speedMps == null || speedMps < MIN_HEADING_SPEED_MPS) return previous
    val prev = previous ?: return normalize(bearingDeg)
    return normalize(prev + HEADING_SMOOTHING * shortestDelta(prev, bearingDeg))
}

private fun normalize(deg: Float): Float {
    val r = deg % 360f
    return if (r < 0f) r + 360f else r
}
