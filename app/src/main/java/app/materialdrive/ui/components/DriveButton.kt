package app.materialdrive.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.materialdrive.core.settings.UiStyle
import app.materialdrive.ui.theme.DriveMotion
import app.materialdrive.ui.theme.LocalUiStyle
import app.materialdrive.ui.theme.MaterialDriveTheme
import app.materialdrive.ui.theme.ModernFilledContainer
import app.materialdrive.ui.theme.ModernFilledContent

enum class DriveButtonStyle { Filled, Tonal, Outlined }

private val PressedCorner = 16.dp
private val ModernCorner = 14.dp

fun filledButtonContainer(scheme: ColorScheme, style: UiStyle): Color =
    if (style == UiStyle.MODERN) ModernFilledContainer else scheme.primary

fun filledButtonContent(scheme: ColorScheme, style: UiStyle): Color =
    if (style == UiStyle.MODERN) ModernFilledContent else scheme.onPrimary

@Composable
fun DriveButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    icon: ImageVector? = null,
    contentDescription: String? = null,
    style: DriveButtonStyle = DriveButtonStyle.Filled,
    height: Dp = 56.dp,
    width: Dp? = null,
    enabled: Boolean = true,
) {
    if (LocalUiStyle.current == UiStyle.MODERN) {
        ModernDriveButton(onClick, modifier, label, icon, contentDescription, style, height, width, enabled)
        return
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by rememberPressedHold(interaction)
    val corner by animateDpAsState(
        targetValue = if (pressed) PressedCorner else height / 2,
        animationSpec = DriveMotion.fastSpatial(),
        label = "corner",
    )
    val haptics = LocalHaptics.current
    LaunchedEffect(interaction) {
        interaction.interactions.collect { event ->
            when (event) {
                is PressInteraction.Press -> haptics.tick()
                is PressInteraction.Release -> haptics.click()
                else -> Unit
            }
        }
    }
    val shape = RoundedCornerShape(corner)
    val sized = modifier
        .then(if (width != null) Modifier.size(width, height) else Modifier.height(height))
        .jiggle(interaction)
        .knobFocus(height / 2)
    val padding = if (label == null) PaddingValues(0.dp) else PaddingValues(horizontal = 24.dp)
    val iconSize = if (height >= 80.dp) 40.dp else 24.dp

    val content: @Composable RowScope.() -> Unit = {
        if (icon != null) Icon(icon, contentDescription = contentDescription ?: label, modifier = Modifier.size(iconSize))
        if (icon != null && label != null) Spacer(Modifier.width(8.dp))
        if (label != null) Text(label, color = LocalContentColor.current, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }

    ButtonFor(style, onClick, sized, enabled, shape, padding, interaction, content)
}

@Composable
private fun ModernDriveButton(
    onClick: () -> Unit,
    modifier: Modifier,
    label: String?,
    icon: ImageVector?,
    contentDescription: String?,
    style: DriveButtonStyle,
    height: Dp,
    width: Dp?,
    enabled: Boolean,
) {
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHaptics.current
    LaunchedEffect(interaction) {
        interaction.interactions.collect { if (it is PressInteraction.Press) haptics.tick() }
    }
    val round = label == null
    val shape = if (round) CircleShape else RoundedCornerShape(ModernCorner)
    val sized = modifier
        .then(if (width != null) Modifier.size(width, height) else Modifier.height(height))
        .knobFocus(if (round) height / 2 else ModernCorner)
    val padding = if (label == null) PaddingValues(0.dp) else PaddingValues(horizontal = 24.dp)
    val iconSize = if (height >= 80.dp) 40.dp else 24.dp
    val content: @Composable RowScope.() -> Unit = {
        if (icon != null) Icon(icon, contentDescription = contentDescription ?: label, modifier = Modifier.size(iconSize))
        if (icon != null && label != null) Spacer(Modifier.width(8.dp))
        if (label != null) Text(label, color = LocalContentColor.current, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    ButtonFor(style, onClick, sized, enabled, shape, padding, interaction, content)
}

@Composable
private fun ButtonFor(
    style: DriveButtonStyle,
    onClick: () -> Unit,
    sized: Modifier,
    enabled: Boolean,
    shape: Shape,
    padding: PaddingValues,
    interaction: MutableInteractionSource,
    content: @Composable RowScope.() -> Unit,
) {
    when (style) {
        DriveButtonStyle.Filled -> {
            val scheme = MaterialTheme.colorScheme
            val look = LocalUiStyle.current
            Button(
                onClick = onClick, modifier = sized, enabled = enabled, shape = shape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = filledButtonContainer(scheme, look),
                    contentColor = filledButtonContent(scheme, look),
                ),
                contentPadding = padding, interactionSource = interaction, content = content,
            )
        }
        DriveButtonStyle.Tonal -> FilledTonalButton(
            onClick = onClick, modifier = sized, enabled = enabled, shape = shape,
            contentPadding = padding, interactionSource = interaction, content = content,
        )
        DriveButtonStyle.Outlined -> OutlinedButton(
            onClick = onClick, modifier = sized, enabled = enabled, shape = shape,
            contentPadding = padding, interactionSource = interaction, content = content,
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DriveButtonPreview() {
    MaterialDriveTheme(dark = true) {
        androidx.compose.foundation.layout.Column(
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
            modifier = Modifier.then(Modifier),
        ) {
            DriveButton(onClick = {}, label = "Material Drive", icon = Icons.Rounded.Fullscreen)
            DriveButton(onClick = {}, label = "drive in style", icon = Icons.Rounded.Add, style = DriveButtonStyle.Tonal)
            DriveButton(onClick = {}, label = "Compact", style = DriveButtonStyle.Outlined, height = 48.dp)
        }
    }
}
