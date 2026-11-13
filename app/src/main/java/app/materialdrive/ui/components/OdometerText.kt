package app.materialdrive.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import app.materialdrive.core.units.odometerDigits
import app.materialdrive.ui.theme.DriveMotion

/**
 * A number whose digits tick like an odometer: only the digits that change roll, up when they grow
 * and down when they shrink, settling with a small spring. With [animated] off, digits swap instantly.
 * A null [value] (no speed from the GPS) shows a dash.
 */
@Composable
fun OdometerText(
    value: Int?,
    animated: Boolean,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.displayLarge,
    color: Color = Color.Unspecified,
) {
    if (value == null) {
        Text("–", style = style, color = color, modifier = modifier)
        return
    }
    val digits = odometerDigits(value)
    Row(modifier) {
        digits.forEachIndexed { index, digit ->
            // Keyed by place counted from the right, so the ones digit keeps its animation state
            // when the number gains a digit (99 -> 100).
            key(digits.size - index) { Digit(digit, animated, style, color) }
        }
    }
}

@Composable
private fun Digit(digit: Int, animated: Boolean, style: TextStyle, color: Color) {
    if (!animated) {
        Text(digit.toString(), style = style, color = color)
        return
    }
    AnimatedContent(
        targetState = digit,
        transitionSpec = {
            val up = targetState > initialState
            (slideInVertically(DriveMotion.spatial<IntOffset>()) { h -> if (up) h else -h } +
                fadeIn(DriveMotion.effects())) togetherWith
                (slideOutVertically(DriveMotion.spatial<IntOffset>()) { h -> if (up) -h else h } +
                    fadeOut(DriveMotion.effects())) using SizeTransform(clip = true)
        },
        label = "odometer-digit",
    ) { d ->
        Text(d.toString(), style = style, color = color)
    }
}
