package app.materialdrive.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.materialdrive.ui.theme.DriveMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private const val TWO_PI_RING = (2 * PI).toFloat()
private const val DRIFT_TURNS_PER_S = 0.35f

/**
 * A wavy ring that fills as the drive progresses (the same wave as the speed ring), with a marker riding the
 * wave at the end of the filled part. [pulse] changes give it a small bounce, used at each quarter of the route.
 */
@Composable
fun ProgressRing(
    progress: Float,
    animated: Boolean,
    ringSize: Dp,
    modifier: Modifier = Modifier,
    pulse: Int = 0,
    color: Color = MaterialTheme.colorScheme.tertiary,
    content: @Composable BoxScope.() -> Unit,
) {
    val shown by animateFloatAsState(progress, if (animated) DriveMotion.slowSpatial() else snap(), label = "progress")
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animated) {
        if (!animated) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            phase = (phase + TWO_PI_RING * DRIFT_TURNS_PER_S * (now - last) / 1_000_000_000f) % TWO_PI_RING
            last = now
        }
    }
    val pop = remember { Animatable(1f) }
    LaunchedEffect(pulse) {
        if (pulse > 0 && animated) {
            pop.snapTo(1.07f)
            pop.animateTo(1f, DriveMotion.jiggle())
        }
    }
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val markerCore = MaterialTheme.colorScheme.surface
    Box(
        modifier.size(ringSize).graphicsLayer { scaleX = pop.value; scaleY = pop.value },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val stroke = 9.dp.toPx()
            val maxWave = 6.dp.toPx()
            val wave = maxWave * 0.8f
            val base = min(size.width, size.height) / 2f - stroke / 2f - maxWave
            val waves = max(6, (TWO_PI_RING * base / 24.dp.toPx()).roundToInt())
            val center = Offset(size.width / 2f, size.height / 2f)

            fun radiusAt(theta: Float) = base + wave * sin(waves * theta - phase)
            fun pathFor(fraction: Float): Path {
                val path = Path()
                val steps = max(2, (360 * fraction / 2f).roundToInt())
                for (i in 0..steps) {
                    val theta = TWO_PI_RING * fraction * i / steps
                    val a = theta - PI.toFloat() / 2f // start at 12 o'clock
                    val r = radiusAt(theta)
                    val p = Offset(center.x + r * cos(a), center.y + r * sin(a))
                    if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                }
                return path
            }

            val style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(pathFor(1f), track, style = style)
            if (shown > 0.005f) drawPath(pathFor(shown), color, style = style)
            val theta = TWO_PI_RING * shown
            val a = theta - PI.toFloat() / 2f
            val r = radiusAt(theta)
            val tip = Offset(center.x + r * cos(a), center.y + r * sin(a))
            drawCircle(color, radius = stroke * 1.05f, center = tip)
            drawCircle(markerCore, radius = stroke * 0.4f, center = tip)
        }
        content()
    }
}
