package app.materialdrive.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.materialdrive.core.units.UnitSystem
import app.materialdrive.core.units.speedLabel
import app.materialdrive.ui.drive.DriveAlert
import app.materialdrive.ui.theme.LocalSemantic

enum class ReadoutShape { CIRCLE, PILL }

@Composable
fun SpeedReadout(
    speed: Int?,
    units: UnitSystem,
    tone: ReadoutTone,
    shape: ReadoutShape,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
) {
    val semantic = LocalSemantic.current
    val target = when (tone) {
        ReadoutTone.NORMAL -> MaterialTheme.colorScheme.onSurface
        ReadoutTone.WARNING -> semantic.warning
        ReadoutTone.DANGER -> semantic.danger
    }
    val color by animateColorAsState(target, tween(150), label = "readout-tone")
    val number = speed?.toString() ?: "–"
    when (shape) {
        ReadoutShape.CIRCLE -> {
            val ring = if (tone == ReadoutTone.DANGER) 6.dp else 3.dp
            val density = LocalDensity.current
            val numberSize = with(density) { (size * 0.36f).toSp() }
            val unitSize = with(density) { (size * 0.14f).toSp() }
            Box(modifier.size(size).border(ring, color, CircleShape), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        number,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = numberSize, lineHeight = numberSize, fontFeatureSettings = "tnum",
                        ),
                        color = color,
                    )
                    Text(
                        speedLabel(units),
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = unitSize, lineHeight = unitSize),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        ReadoutShape.PILL -> Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = modifier,
        ) {
            Text(
                "$number ${speedLabel(units)}",
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = color,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
    }
}

enum class ReadoutTone { NORMAL, WARNING, DANGER }

fun readoutTone(alert: DriveAlert): ReadoutTone = when (alert) {
    DriveAlert.OVER_SPEED -> ReadoutTone.WARNING
    DriveAlert.DANGER_SPEED -> ReadoutTone.DANGER
    DriveAlert.NONE, DriveAlert.GPS_LOST -> ReadoutTone.NORMAL
}
