package app.materialdrive.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import app.materialdrive.core.settings.UiStyle
import app.materialdrive.ui.theme.DriveMotion
import app.materialdrive.ui.theme.LocalUiStyle
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private const val TWO_PI_BAR = (2 * PI).toFloat()
private const val BAR_DRIFT_TURNS_PER_S = 0.45f

@Composable
fun WavyProgressBar(
    progress: Float,
    animated: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    if (LocalUiStyle.current == UiStyle.MODERN) {
        FlatProgressBar(progress, color, modifier)
        return
    }
    val shown by animateFloatAsState(progress, if (animated) DriveMotion.slowSpatial() else snap(), label = "bar")
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animated) {
        if (!animated) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            phase = (phase + TWO_PI_BAR * BAR_DRIFT_TURNS_PER_S * (now - last) / 1_000_000_000f) % TWO_PI_BAR
            last = now
        }
    }
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val core = MaterialTheme.colorScheme.surface
    Canvas(modifier) {
        val stroke = 5.dp.toPx()
        val amplitude = (size.height / 2f - stroke).coerceAtLeast(1f)
        val midY = size.height / 2f
        val left = stroke
        val right = size.width - stroke
        val span = (right - left).coerceAtLeast(1f)
        val waveLength = 22.dp.toPx()
        fun yAt(x: Float) = midY + amplitude * sin(TWO_PI_BAR * (x - left) / waveLength - phase)
        fun pathTo(toX: Float): Path {
            val path = Path()
            val steps = max(2, ((toX - left) / 2f).roundToInt())
            for (i in 0..steps) {
                val x = left + (toX - left) * i / steps
                if (i == 0) path.moveTo(x, yAt(x)) else path.lineTo(x, yAt(x))
            }
            return path
        }
        val style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(pathTo(right), track, style = style)
        val tipX = left + span * shown
        if (shown > 0.005f) drawPath(pathTo(tipX), color, style = style)
        drawCircle(color, radius = stroke * 1.2f, center = Offset(tipX, yAt(tipX)))
        drawCircle(core, radius = stroke * 0.45f, center = Offset(tipX, yAt(tipX)))
    }
}

@Composable
private fun FlatProgressBar(progress: Float, color: Color, modifier: Modifier) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Canvas(modifier) {
        val thickness = 4.dp.toPx()
        val top = (size.height - thickness) / 2f
        val radius = CornerRadius(thickness / 2f)
        drawRoundRect(track, topLeft = Offset(0f, top), size = Size(size.width, thickness), cornerRadius = radius)
        val fill = size.width * progress.coerceIn(0f, 1f)
        if (fill > 0f) {
            drawRoundRect(
                color,
                topLeft = Offset(0f, top),
                size = Size(fill.coerceAtLeast(thickness), thickness),
                cornerRadius = radius,
            )
        }
    }
}
