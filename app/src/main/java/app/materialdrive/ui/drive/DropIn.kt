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

/**
 * Vertical offset for a drop-in at spring [progress]: [fallPx] above its place at 0, in place at 1. The spring
 * overshoots past 1; that overshoot is shrunk to [bouncePx] per whole unit so the bounce is a dip of a few
 * dp rather than a fraction of the whole fall.
 */
fun dropOffset(progress: Float, fallPx: Float, bouncePx: Float): Float =
    if (progress <= 1f) -(1f - progress) * fallPx else (progress - 1f) * bouncePx

/** How far above its place the map starts: clear of the top bar and the screen edge. */
private val FALL_EXTRA = 140.dp
private val BOUNCE = 150.dp

/** Spring progress 0 -> 1 (with overshoot) played once when Drive mode opens; already 1 when [animated] is off. */
@Composable
fun rememberDropIn(animated: Boolean): () -> Float {
    val progress = remember { Animatable(if (animated) 0f else 1f) }
    LaunchedEffect(animated) {
        if (animated) progress.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 140f)) else progress.snapTo(1f)
    }
    return { progress.value }
}

/** The map pops down from the top of the screen, bounces a little, and settles; drawn behind the top bar. */
fun Modifier.dropIn(progress: () -> Float, extra: Dp = FALL_EXTRA, bounce: Dp = BOUNCE): Modifier =
    zIndex(-1f).graphicsLayer {
        translationY = dropOffset(progress(), size.height + extra.toPx(), bounce.toPx())
    }
