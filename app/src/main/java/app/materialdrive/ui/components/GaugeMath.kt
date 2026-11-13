package app.materialdrive.ui.components

import app.materialdrive.core.units.UnitSystem

/** Full-scale speed for the ring. */
const val RING_FULL_SCALE_MPH = 120f

private const val MPH_PER_KMH = 0.621371f
private const val WAVE_SPEED_AT_REST_DP_PER_S = 12f
private const val WAVE_SPEED_GAIN_DP_PER_S = 70f
// Even parked, the ring is a visible squiggle; it gets wavier and faster with speed.
private const val AMPLITUDE_AT_REST = 0.45f
private const val AMPLITUDE_GAIN = 0.55f

data class RingParams(
    /** 0..1 fill of the ring. */
    val progress: Float,
    /** How fast the wave travels around the ring. */
    val waveSpeedDpPerS: Float,
    /** 0..1 wave height. */
    val amplitude: Float,
)

/** Ring look for a speed. Unknown or negative speed is treated as 0: a gentle, slowly drifting squiggle. */
fun ringParams(speedMph: Float?, fullScaleMph: Float = RING_FULL_SCALE_MPH): RingParams {
    val speed = (speedMph ?: 0f).coerceAtLeast(0f)
    val progress = (speed / fullScaleMph).coerceIn(0f, 1f)
    return RingParams(
        progress = progress,
        waveSpeedDpPerS = WAVE_SPEED_AT_REST_DP_PER_S + WAVE_SPEED_GAIN_DP_PER_S * progress,
        amplitude = AMPLITUDE_AT_REST + AMPLITUDE_GAIN * progress,
    )
}

/** The ring scale is in mph, so a km/h reading is converted first. */
fun speedMphFor(speed: Int?, units: UnitSystem): Float? = when {
    speed == null -> null
    units == UnitSystem.MILES -> speed.toFloat()
    else -> speed * MPH_PER_KMH
}
