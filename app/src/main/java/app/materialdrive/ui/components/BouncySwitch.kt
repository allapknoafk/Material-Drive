package app.materialdrive.ui.components

import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.materialdrive.core.settings.UiStyle
import app.materialdrive.ui.theme.LocalUiStyle

@Composable
fun BouncySwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptics = LocalHaptics.current
    if (LocalUiStyle.current == UiStyle.MODERN) {
        Switch(
            checked = checked,
            onCheckedChange = { haptics.tick(); onCheckedChange(it) },
            enabled = enabled,
            modifier = modifier,
        )
        return
    }
    val jiggler = rememberJiggler()
    Switch(
        checked = checked,
        onCheckedChange = { haptics.tick(); onCheckedChange(it) },
        enabled = enabled,
        interactionSource = jiggler.source,
        modifier = jiggler.modifier.then(modifier),
    )
}
