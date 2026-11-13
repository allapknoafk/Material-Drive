package app.materialdrive.ui.drive

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import app.materialdrive.ui.theme.LocalSemantic

/** The colour a speed alert paints the speed in: amber for speeding, red above 75 mph. Null when there is none. */
@Composable
fun speedAlertColor(alert: DriveAlert): Color? = when (alert) {
    DriveAlert.OVER_SPEED -> LocalSemantic.current.warning
    DriveAlert.DANGER_SPEED -> LocalSemantic.current.danger
    else -> null
}
