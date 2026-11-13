package app.materialdrive.ui.drive

import androidx.compose.ui.graphics.Color
import app.materialdrive.core.settings.DriveView
import kotlin.math.roundToInt

/**
 * How much of the trip is done, 0 to 1: distance already driven over (driven + still to go). Measuring the
 * whole trip, not just the current route, keeps the figure steady through a reroute: a wrong turn only dips it a
 * little instead of starting it again from zero. Null when there is no route (nothing left to measure).
 */
fun tripProgress(drivenM: Double, remainingM: Double?): Float? {
    if (remainingM == null) return null
    val driven = drivenM.coerceAtLeast(0.0)
    val remaining = remainingM.coerceAtLeast(0.0)
    val total = driven + remaining
    if (total <= 0.0) return null
    return (driven / total).toFloat().coerceIn(0f, 1f)
}

fun percentOf(progress: Float): Int = (progress * 100f).roundToInt().coerceIn(0, 100)

private val MILESTONES = listOf(25, 50, 75, 100)

/** The furthest quarter (25, 50, 75 or 100) passed when going from [before] to [after], or null if none. */
fun milestoneCrossed(before: Float, after: Float): Int? {
    if (after <= before) return null
    return MILESTONES.lastOrNull { before < it / 100f && after >= it / 100f }
}

/** The progress colour shifts from [from] at the start of the route to [to] at the end. */
fun progressColor(progress: Float, from: Color, to: Color): Color {
    val t = progress.coerceIn(0f, 1f)
    return Color(
        red = from.red + (to.red - from.red) * t,
        green = from.green + (to.green - from.green) * t,
        blue = from.blue + (to.blue - from.blue) * t,
    )
}

/**
 * Whether the progress card sits next to the turn banner. Not in the stats mode (the percentage is already huge
 * there), not in the full-screen map (it has its own pill), and not when the left side already is the progress view.
 */
fun showProgressCard(panel: DrivePanel, driveView: DriveView, hasProgress: Boolean): Boolean =
    hasProgress && when (panel) {
        DrivePanel.COMPACT -> driveView != DriveView.PROGRESS
        DrivePanel.MUSIC -> true
        DrivePanel.MAP, DrivePanel.STATS -> false
    }
