package app.materialdrive.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.materialdrive.core.settings.UiStyle
import app.materialdrive.ui.theme.LocalUiStyle
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun Modifier.jitter(active: Boolean, amplitude: Dp = 1.5.dp): Modifier {
    if (!active || LocalUiStyle.current == UiStyle.MODERN) return this
    val transition = rememberInfiniteTransition(label = "jitter")
    val phase by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Restart),
        label = "jitter-phase",
    )
    val px = with(LocalDensity.current) { amplitude.toPx() }
    val tau = (2 * PI).toFloat()
    return graphicsLayer {
        translationX = px * sin(tau * 9f * phase)
        translationY = px * 0.7f * sin(tau * 7f * phase + 1f)
    }
}
