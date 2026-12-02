package app.materialdrive.ui.drive

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.materialdrive.core.units.UnitSystem
import app.materialdrive.core.units.shortDistance
import app.materialdrive.ui.components.OdometerText
import app.materialdrive.ui.components.WavyProgressBar
import app.materialdrive.ui.theme.DriveMotion
import app.materialdrive.ui.theme.Space
import kotlin.math.ceil

@Composable
fun ProgressCard(
    ui: DriveUiState,
    units: UnitSystem,
    animated: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val g = ui.guidance ?: return
    val progress = tripProgress(ui.trip.distanceM, g.remainingM) ?: return
    val color = progressColor(progress, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.primary)

    val pulse = rememberMilestonePulse(progress)
    val pop = remember { Animatable(1f) }
    LaunchedEffect(pulse) {
        if (pulse > 0 && animated) {
            pop.snapTo(1.04f)
            pop.animateTo(1f, DriveMotion.jiggle())
        }
    }

    Surface(
        modifier = modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value },
        shape = RoundedCornerShape(if (compact) 16.dp else 20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            Modifier.padding(horizontal = Space.m, vertical = if (compact) Space.s else Space.m),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                OdometerText(
                    value = percentOf(progress),
                    animated = animated,
                    style = with(MaterialTheme.typography) { if (compact) headlineMedium else displaySmall },
                    color = color,
                )
                Text(
                    "%",
                    style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    color = color,
                    modifier = Modifier.padding(start = 2.dp, bottom = if (compact) 3.dp else 5.dp),
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "${shortDistance(g.remainingM, units)} · ${ceil(g.remainingS / 60.0).toInt()} min",
                    style = (if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium)
                        .copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = if (compact) 3.dp else 5.dp),
                )
            }
            WavyProgressBar(progress, animated, color, Modifier.fillMaxWidth().height(if (compact) 12.dp else 16.dp))
        }
    }
}
