package app.materialdrive.ui.components

import app.materialdrive.core.settings.UiStyle
import app.materialdrive.ui.drive.DriveAlert

fun expressiveMotion(style: UiStyle, animated: Boolean): Boolean = style == UiStyle.EXPRESSIVE && animated

// Expressive waits for the press animation to play before the screen changes.
fun navDelayMs(style: UiStyle): Long = if (style == UiStyle.EXPRESSIVE) 200L else 0L

enum class ReadoutTone { NORMAL, WARNING, DANGER }

fun readoutTone(alert: DriveAlert): ReadoutTone = when (alert) {
    DriveAlert.OVER_SPEED -> ReadoutTone.WARNING
    DriveAlert.DANGER_SPEED -> ReadoutTone.DANGER
    DriveAlert.NONE, DriveAlert.GPS_LOST -> ReadoutTone.NORMAL
}
