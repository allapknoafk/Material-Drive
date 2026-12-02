package app.materialdrive.ui.drive

import androidx.compose.ui.graphics.Color
import app.materialdrive.core.settings.DriveView
import kotlin.math.roundToInt

// Measured over the whole trip, so a reroute dips the figure instead of resetting it.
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

fun milestoneCrossed(before: Float, after: Float): Int? {
    if (after <= before) return null
    return MILESTONES.lastOrNull { before < it / 100f && after >= it / 100f }
}

fun progressColor(progress: Float, from: Color, to: Color): Color {
    val t = progress.coerceIn(0f, 1f)
    return Color(
        red = from.red + (to.red - from.red) * t,
        green = from.green + (to.green - from.green) * t,
        blue = from.blue + (to.blue - from.blue) * t,
    )
}

fun showProgressCard(panel: DrivePanel, driveView: DriveView, hasProgress: Boolean): Boolean =
    hasProgress && when (panel) {
        DrivePanel.COMPACT -> driveView != DriveView.PROGRESS
        DrivePanel.MUSIC -> true
        DrivePanel.MAP, DrivePanel.STATS -> false
    }
