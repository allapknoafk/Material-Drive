package app.materialdrive.ui.drive

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.materialdrive.ui.components.LocalHaptics
import kotlin.math.pow

const val RIPPLE_MAX_DP = 39f

const val REVEAL_MS = 1300

fun waveAmplitude(progress: Float, maxPx: Float): Float {
    val rest = 1f - progress.coerceIn(0f, 1f)
    return maxPx * rest.pow(1.5f)
}

fun waveAlpha(progress: Float): Float = (progress * 1.6f).coerceIn(0f, 1f)

fun wavePhase(progress: Float): Float = progress * 16f

private const val WAVE_AGSL = """
uniform shader content;
uniform float2 size;
uniform float amp;
uniform float phase;
half4 main(float2 p) {
    float dx = sin(p.y / size.y * 14.0 + phase) * amp;
    float dy = sin(p.x / size.x * 9.0 + phase * 1.3) * amp * 0.45;
    return content.eval(float2(p.x + dx, p.y + dy));
}
"""

// The ripple needs Android 13+ (AGSL). Older versions just fade in.
@Composable
fun Modifier.waveReveal(
    solid: () -> Boolean = { false },
    maxDp: Float = RIPPLE_MAX_DP,
    progress: () -> Float,
): Modifier {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return waveRevealAgsl(solid, maxDp, progress)
    return graphicsLayer {
        val p = progress()
        alpha = if (solid()) 1f else waveAlpha(p)
        val s = 0.94f + 0.06f * p.coerceIn(0f, 1f)
        scaleX = s
        scaleY = s
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun Modifier.waveRevealAgsl(solid: () -> Boolean, maxDp: Float, progress: () -> Float): Modifier {
    val shader = remember { RuntimeShader(WAVE_AGSL) }
    val maxPx = with(LocalDensity.current) { maxDp.dp.toPx() }
    return graphicsLayer {
        val p = progress()
        alpha = if (solid()) 1f else waveAlpha(p)
        val lift = 0.04f * (maxDp / RIPPLE_MAX_DP)
        val s = 1f - lift + lift * p.coerceIn(0f, 1f)
        scaleX = s
        scaleY = s
        val amp = waveAmplitude(p, maxPx)
        renderEffect = if (amp > 0.5f) {
            shader.setFloatUniform("size", size.width, size.height)
            shader.setFloatUniform("amp", amp)
            shader.setFloatUniform("phase", wavePhase(p))
            RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
        } else {
            null
        }
    }
}

fun shouldRipplePanel(from: DrivePanel, to: DrivePanel): Boolean = from != to && to == DrivePanel.MAP

@Composable
fun <K> RippleBox(
    key: K,
    animated: Boolean,
    modifier: Modifier = Modifier,
    skipFirst: Boolean = false,
    plays: (from: K?, to: K) -> Boolean = { _, _ -> true },
    solid: (from: K?, to: K) -> Boolean = { _, _ -> false },
    maxDp: Float = RIPPLE_MAX_DP,
    durationMs: Int = REVEAL_MS,
    warn: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val haptics = LocalHaptics.current
    val reveal = remember { Animatable(if (animated && !skipFirst) 0f else 1f) }
    val previous = remember { arrayOf<Any?>(null) }
    val staySolid = remember { mutableStateOf(false) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(key) {
        val isFirst = first
        first = false
        @Suppress("UNCHECKED_CAST")
        val from = previous[0] as K?
        previous[0] = key
        staySolid.value = solid(from, key)
        if (!animated || (isFirst && skipFirst) || !plays(from, key)) {
            reveal.snapTo(1f)
            return@LaunchedEffect
        }
        if (!isFirst) { if (warn) haptics.warn() else haptics.ripple() }
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(durationMillis = durationMs, easing = LinearEasing))
    }
    Box(modifier.waveReveal(solid = { staySolid.value }, maxDp = maxDp) { reveal.value }, content = content)
}
