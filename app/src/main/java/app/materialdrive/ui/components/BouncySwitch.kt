package app.materialdrive.ui.components

import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * A Material switch that squeezes while held and bounces up and down as it springs back
 * (the same jiggle as the buttons, a little softer), with a haptic tick.
 */
@Composable
fun BouncySwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptics = LocalHaptics.current
    val jiggler = rememberJiggler()
    Switch(
        checked = checked,
        onCheckedChange = { haptics.tick(); onCheckedChange(it) },
        enabled = enabled,
        interactionSource = jiggler.source,
        modifier = jiggler.modifier.then(modifier),
    )
}
