package app.materialdrive.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.materialdrive.core.settings.UiStyle
import app.materialdrive.ui.drive.RippleBox
import app.materialdrive.ui.theme.LocalUiStyle

@Composable
fun <K> ScreenTransition(
    key: K,
    animated: Boolean,
    modifier: Modifier = Modifier,
    plays: (K?, K) -> Boolean = { _, _ -> true },
    solid: (K?, K) -> Boolean = { _, _ -> false },
    content: @Composable (K) -> Unit,
) {
    if (LocalUiStyle.current == UiStyle.MODERN) {
        Crossfade(targetState = key, modifier = modifier, animationSpec = tween(180), label = "screen") { content(it) }
        return
    }
    RippleBox(key = key, animated = animated, modifier = modifier, plays = plays, solid = solid) { content(key) }
}
