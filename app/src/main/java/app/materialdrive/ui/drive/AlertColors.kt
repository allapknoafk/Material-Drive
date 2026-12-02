package app.materialdrive.ui.drive

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import app.materialdrive.ui.theme.LocalSemantic

@Composable
fun speedAlertColor(alert: DriveAlert): Color? = when (alert) {
    DriveAlert.OVER_SPEED -> LocalSemantic.current.warning
    DriveAlert.DANGER_SPEED -> LocalSemantic.current.danger
    else -> null
}
