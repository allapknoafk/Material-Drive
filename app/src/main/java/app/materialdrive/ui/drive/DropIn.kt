package app.materialdrive.ui.drive

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.materialdrive.core.settings.UiStyle
import app.materialdrive.ui.theme.LocalUiStyle

fun dropOffset(progress: Float, fallPx: Float, bouncePx: Float): Float =
    if (progress <= 1f) -(1f - progress) * fallPx else (progress - 1f) * bouncePx

private val FALL_EXTRA = 140.dp
private val BOUNCE = 150.dp

private val Settled: () -> Float = { 1f }

@Composable
fun rememberDropIn(animated: Boolean): () -> Float {
    if (LocalUiStyle.current == UiStyle.MODERN) return Settled
    val progress = remember { Animatable(if (animated) 0f else 1f) }
    LaunchedEffect(animated) {
        if (animated) progress.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 140f)) else progress.snapTo(1f)
    }
    return { progress.value }
}

fun Modifier.dropIn(progress: () -> Float, extra: Dp = FALL_EXTRA, bounce: Dp = BOUNCE): Modifier =
    zIndex(-1f).graphicsLayer {
        translationY = dropOffset(progress(), size.height + extra.toPx(), bounce.toPx())
    }
