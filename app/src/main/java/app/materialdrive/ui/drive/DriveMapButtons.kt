package app.materialdrive.ui.drive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import app.materialdrive.ui.components.DriveButton
import app.materialdrive.ui.components.DriveButtonStyle
import app.materialdrive.ui.components.MapPillItemSize
import app.materialdrive.ui.theme.Space

enum class MapButton { SEARCH, END, COMPACT, EXPAND }

fun driveMapButtons(panel: DrivePanel): List<MapButton> = when (panel) {
    DrivePanel.MAP, DrivePanel.MUSIC -> listOf(MapButton.SEARCH, MapButton.END, MapButton.COMPACT)
    DrivePanel.COMPACT -> listOf(MapButton.SEARCH, MapButton.END, MapButton.EXPAND)
    DrivePanel.STATS -> emptyList()
}

@Composable
internal fun DriveMapButtons(frame: DriveFrame, modifier: Modifier = Modifier) {
    val actions = frame.actions
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Space.s)) {
        driveMapButtons(frame.ui.panel).forEach { button ->
            when (button) {
                MapButton.SEARCH -> RoundButton(Icons.Rounded.Search, "Search", actions.onSearch)
                MapButton.END -> RoundButton(Icons.Rounded.Close, "End drive", actions.onEnd)
                MapButton.COMPACT -> RoundButton(
                    Icons.Rounded.CloseFullscreen,
                    "Compact view",
                ) { actions.onPanel(DrivePanel.COMPACT) }
                MapButton.EXPAND -> RoundButton(
                    Icons.Rounded.Fullscreen,
                    "Open map full screen",
                ) { actions.onPanel(DrivePanel.MAP) }
            }
        }
    }
}

@Composable
private fun RoundButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    DriveButton(
        onClick = onClick, icon = icon, contentDescription = description,
        style = DriveButtonStyle.Tonal, height = MapPillItemSize, width = MapPillItemSize,
    )
}
