package app.materialdrive.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object Space {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

fun screenMargin(smallestWidthDp: Int): Dp = if (smallestWidthDp < 600) Space.l else Space.xl
