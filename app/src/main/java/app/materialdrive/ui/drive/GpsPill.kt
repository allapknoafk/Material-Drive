package app.materialdrive.ui.drive

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.materialdrive.ui.components.LocalAnimated
import app.materialdrive.ui.theme.LocalSemantic
import app.materialdrive.ui.theme.Space
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private const val TWO_PI_SPIN = (2 * PI).toFloat()

@Composable
fun GpsPill(lost: Boolean, modifier: Modifier = Modifier) {
    val warning = LocalSemantic.current
    val animated = LocalAnimated.current
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = warning.calm,
        contentColor = warning.onCalm,
    ) {
        Row(
            Modifier.padding(horizontal = Space.m, vertical = Space.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            if (lost) {
                Icon(Icons.Rounded.GpsOff, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(
                    "GPS lost",
                    style = MaterialTheme.typography.labelLarge,
                    color = warning.onCalm,
                    maxLines = 1,
                    softWrap = false,
                )
            } else {
                WavySpinner(20.dp, warning.onCalm, animated)
                Text(
                    "looking for GPS",
                    style = MaterialTheme.typography.labelLarge,
                    color = warning.onCalm,
                    maxLines = 1,
                    softWrap = false,
                )
                PulsingDots(warning.onCalm, animated)
            }
        }
    }
}

@Composable
private fun WavySpinner(size: Dp, color: Color, animated: Boolean) {
    val transition = rememberInfiniteTransition(label = "spinner")
    val turn by transition.animateFloat(
        0f,
        360f,
        infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label = "turn",
    )
    val drift by transition.animateFloat(
        0f,
        TWO_PI_SPIN,
        infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "drift",
    )
    Canvas(Modifier.size(size)) {
        val stroke = 2.4.dp.toPx()
        val amp = 1.3.dp.toPx()
        val base = min(this.size.width, this.size.height) / 2f - stroke - amp
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val sweep = 0.72f
        val rotation = if (animated) Math.toRadians(turn.toDouble()).toFloat() else 0f
        val phase = if (animated) drift else 0f
        val path = Path()
        val steps = max(2, (360 * sweep / 4f).roundToInt())
        for (i in 0..steps) {
            val theta = TWO_PI_SPIN * sweep * i / steps
            val r = base + amp * sin(7f * theta - phase)
            val a = theta + rotation - (PI / 2).toFloat()
            val p = Offset(center.x + r * cos(a), center.y + r * sin(a))
            if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        drawPath(path, color, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun PulsingDots(color: Color, animated: Boolean) {
    val transition = rememberInfiniteTransition(label = "dots")
    val t by transition.animateFloat(
        0f,
        1f,
        infiniteRepeatable(tween(2100, easing = LinearEasing), RepeatMode.Restart),
        label = "dots-t",
    )
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { i ->
            val x = ((t - i / 3f) % 1f + 1f) % 1f
            val pulse = if (animated) (1f - x).coerceIn(0f, 1f).let { it * it } else 0.6f
            Canvas(Modifier.size(4.dp)) { drawCircle(color.copy(alpha = 0.25f + 0.75f * pulse)) }
        }
    }
}
