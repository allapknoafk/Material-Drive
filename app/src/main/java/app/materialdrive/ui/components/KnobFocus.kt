package app.materialdrive.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.materialdrive.core.settings.UiStyle
import app.materialdrive.ui.theme.LocalUiStyle
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private const val TWO_PI = (2 * PI).toFloat()

@Composable
fun Modifier.knobFocus(corner: Dp): Modifier {
    if (LocalUiStyle.current == UiStyle.MODERN) return outlineFocus(corner)
    var focused by remember { mutableStateOf(false) }
    val keyboardInput = LocalInputModeManager.current.inputMode == InputMode.Keyboard
    val show = focused && keyboardInput
    val color = MaterialTheme.colorScheme.onSurface
    val phase = if (show) {
        rememberInfiniteTransition(label = "focus-wave").animateFloat(
            initialValue = 0f,
            targetValue = TWO_PI,
            animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
            label = "focus-wave-phase",
        )
    } else {
        null
    }
    return this
        .onFocusChanged { focused = it.isFocused || it.hasFocus }
        .then(
            if (show) {
                Modifier.drawWithContent {
                    drawContent()
                    drawWavyRing(color, corner.toPx(), phase?.value ?: 0f)
                }
            } else {
                Modifier
            },
        )
}

@Composable
private fun Modifier.outlineFocus(corner: Dp): Modifier {
    var focused by remember { mutableStateOf(false) }
    val keyboardInput = LocalInputModeManager.current.inputMode == InputMode.Keyboard
    val show = focused && keyboardInput
    val color = MaterialTheme.colorScheme.primary
    return this
        .onFocusChanged { focused = it.isFocused || it.hasFocus }
        .then(
            if (show) {
                Modifier.drawWithContent {
                    drawContent()
                    drawOutline(color, corner.toPx())
                }
            } else {
                Modifier
            },
        )
}

private fun DrawScope.drawOutline(color: Color, cornerPx: Float) {
    val stroke = 3.dp.toPx()
    val out = 2.dp.toPx() + stroke / 2f
    val w = size.width + 2 * out
    val h = size.height + 2 * out
    val radius = min(cornerPx + out, min(w, h) / 2f)
    drawRoundRect(
        color = color,
        topLeft = Offset(-out, -out),
        size = Size(w, h),
        cornerRadius = CornerRadius(radius),
        style = Stroke(width = stroke),
    )
}

private fun DrawScope.drawWavyRing(color: Color, cornerPx: Float, phase: Float) {
    val amplitude = 2.dp.toPx()
    val stroke = 3.dp.toPx()
    val wavelength = 14.dp.toPx()
    val inset = amplitude + stroke / 2f
    val w = size.width - 2 * inset
    val h = size.height - 2 * inset
    if (w <= 0f || h <= 0f) return
    val radius = min(cornerPx, min(w, h) / 2f)

    val base = Path().apply {
        addRoundRect(RoundRect(inset, inset, inset + w, inset + h, CornerRadius(radius)))
    }
    val measure = PathMeasure().apply { setPath(base, true) }
    val length = measure.length
    if (length <= 0f) return
    // A whole number of waves so the outline closes without a seam.
    val waves = (length / wavelength).roundToInt().coerceAtLeast(3)
    val steps = (length / 3f).roundToInt().coerceAtLeast(16)

    val wavy = Path()
    for (i in 0..steps) {
        val d = length * i / steps
        val p = measure.getPosition(d)
        val t = measure.getTangent(d)
        val offset = amplitude * sin(TWO_PI * waves * i / steps + phase)
        val x = p.x - t.y * offset
        val y = p.y + t.x * offset
        if (i == 0) wavy.moveTo(x, y) else wavy.lineTo(x, y)
    }
    wavy.close()
    drawPath(wavy, color, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
}
