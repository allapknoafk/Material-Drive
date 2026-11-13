package app.materialdrive.ui.drive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.North
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.materialdrive.ui.components.DriveButton
import app.materialdrive.ui.components.DriveButtonStyle

/** Map buttons: heading-up / north-up, tilted 3D view, then zoom in and out. */
@Composable
fun ZoomButtons(
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    headingUp: Boolean,
    onToggleHeading: () -> Unit,
    tilted: Boolean,
    onToggleTilt: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DriveButton(
            onClick = onToggleHeading,
            icon = if (headingUp) Icons.Rounded.Navigation else Icons.Rounded.North,
            contentDescription = if (headingUp) "Map follows your direction. Tap for north up" else "North up. Tap to follow your direction",
            style = if (headingUp) DriveButtonStyle.Filled else DriveButtonStyle.Tonal, height = 40.dp, width = 40.dp,
        )
        DriveButton(
            onClick = onToggleTilt, icon = Icons.Rounded.ViewInAr,
            contentDescription = if (tilted) "Tilted 3D view is on. Tap for flat" else "Flat view. Tap for tilted 3D",
            style = if (tilted) DriveButtonStyle.Filled else DriveButtonStyle.Tonal, height = 40.dp, width = 40.dp,
        )
        DriveButton(
            onClick = onZoomIn, icon = Icons.Rounded.Add, contentDescription = "Zoom in",
            style = DriveButtonStyle.Tonal, height = 40.dp, width = 40.dp,
        )
        DriveButton(
            onClick = onZoomOut, icon = Icons.Rounded.Remove, contentDescription = "Zoom out",
            style = DriveButtonStyle.Tonal, height = 40.dp, width = 40.dp,
        )
    }
}
