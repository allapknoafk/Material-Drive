package app.materialdrive.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.materialdrive.core.units.UnitSystem
import app.materialdrive.core.units.speedLabel
import app.materialdrive.ui.theme.DriveMotion
import app.materialdrive.ui.theme.LocalSemantic
import app.materialdrive.ui.theme.MaterialDriveTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val WaveLength = 24.dp
private val RingStroke = 9.dp
private val MaxWaveHeight = 6.dp
private const val TWO_PI = (2 * PI).toFloat()

/** Speed number inside a wavy ring. The ring fills with speed and its wave travels faster with speed. */
@Composable
fun SpeedGauge(
    speed: Int?,
    units: UnitSystem,
    animated: Boolean,
    modifier: Modifier = Modifier,
    ringSize: Dp = 260.dp,
    /** Paints the ring and number in this colour (amber for speeding, red above 75 mph) instead of the accent. */
    warnColor: Color? = null,
    /** The red tier: adds a pulsing glow around the ring. */
    danger: Boolean = false,
) {
    val params = ringParams(speedMphFor(speed, units))
    val numberSize = with(LocalDensity.current) { (ringSize * 0.34f).toSp() }
    Box(modifier.size(ringSize), contentAlignment = Alignment.Center) {
        WavyRing(params, animated, warnColor, danger, Modifier.size(ringSize))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            OdometerText(
                value = speed,
                animated = animated,
                style = MaterialTheme.typography.displayLarge.copy(fontSize = numberSize),
                color = warnColor ?: Color.Unspecified,
            )
            Text(
                text = speedLabel(units),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WavyRing(
    params: RingParams,
    animated: Boolean,
    warnColor: Color?,
    danger: Boolean,
    modifier: Modifier,
) {
    val spec = if (animated) DriveMotion.spatial<Float>() else snap()
    val progress by animateFloatAsState(params.progress, spec, label = "ring-progress")
    val amplitude by animateFloatAsState(params.amplitude, spec, label = "ring-amplitude")

    // The wave's phase advances by (waveSpeed / wavelength) turns per second, accumulated frame by
    // frame so changing speed changes the pace smoothly instead of jumping.
    val waveSpeed by rememberUpdatedState(params.waveSpeedDpPerS)
    val wavelengthDp = WaveLength.value
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animated) {
        if (!animated) return@LaunchedEffect
        var last = androidx.compose.runtime.withFrameNanos { it }
        while (true) {
            val now = androidx.compose.runtime.withFrameNanos { it }
            val dt = (now - last) / 1_000_000_000f
            last = now
            phase = (phase + TWO_PI * waveSpeed / wavelengthDp * dt) % TWO_PI
        }
    }

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val color by animateColorAsState(warnColor ?: MaterialTheme.colorScheme.primary, label = "ring-colour")
    // Above 75 mph: a red glow behind the ring that pulses.
    val glow by rememberInfiniteTransition(label = "glow").animateFloat(
        initialValue = 0.15f, targetValue = 0.55f,
        animationSpec = infiniteRepeatable(tween(450), RepeatMode.Reverse), label = "glow-alpha",
    )
    Canvas(modifier) {
        val stroke = RingStroke.toPx()
        val maxWave = MaxWaveHeight.toPx()
        val base = min(size.width, size.height) / 2f - stroke / 2f - maxWave
        val waves = max(6, (TWO_PI * base / WaveLength.toPx()).roundToInt())
        val center = Offset(size.width / 2f, size.height / 2f)
        val wave = amplitude * maxWave

        fun ringPath(sweepFraction: Float): Path {
            val path = Path()
            val steps = max(2, (360 * sweepFraction / 2f).roundToInt())
            for (i in 0..steps) {
                val theta = TWO_PI * sweepFraction * i / steps
                val r = base + wave * sin(waves * theta - phase)
                val a = theta - PI.toFloat() / 2f // start at 12 o'clock
                val p = Offset(center.x + r * cos(a), center.y + r * sin(a))
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            return path
        }

        val style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        if (danger && warnColor != null) {
            drawPath(ringPath(1f), warnColor.copy(alpha = glow), style = Stroke(width = stroke * 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        drawPath(ringPath(1f), trackColor, style = style)
        if (progress > 0.005f) drawPath(ringPath(progress), color, style = style)

    }
}

@Preview(showBackground = true, widthDp = 320, heightDp = 320)
@Composable
private fun SpeedGaugePreviewStopped() {
    MaterialDriveTheme(dark = true) { Row { SpeedGauge(0, UnitSystem.MILES, animated = true) } }
}

@Preview(showBackground = true, widthDp = 320, heightDp = 320)
@Composable
private fun SpeedGaugePreview35() {
    MaterialDriveTheme(dark = true) { Row { SpeedGauge(35, UnitSystem.MILES, animated = true) } }
}

@Preview(showBackground = true, widthDp = 320, heightDp = 320)
@Composable
private fun SpeedGaugePreview80() {
    MaterialDriveTheme(dark = true) { Row { SpeedGauge(80, UnitSystem.MILES, animated = true) } }
}
