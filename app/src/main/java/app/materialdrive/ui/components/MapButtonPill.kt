package app.materialdrive.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.North
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.materialdrive.core.settings.UiStyle
import app.materialdrive.ui.theme.LocalUiStyle
import app.materialdrive.ui.theme.Space

val MapPillItemSize = 48.dp

// A notice can reach down to the map buttons, so it leaves them this lane on the right.
val MapButtonLane = MapPillItemSize + Space.s

@Composable
fun MapButtonPill(
    headingUp: Boolean,
    onToggleHeading: () -> Unit,
    tilted: Boolean,
    onToggleTilt: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    following: Boolean,
    onRecenter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val modern = LocalUiStyle.current == UiStyle.MODERN
    val scheme = MaterialTheme.colorScheme
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.End) {
        if (!following) RecenterButton(onRecenter)
        Surface(
            shape = RoundedCornerShape(if (modern) 14.dp else 20.dp),
            color = if (modern) scheme.surfaceContainer else scheme.secondaryContainer,
            contentColor = if (modern) scheme.onSurface else scheme.onSecondaryContainer,
            shadowElevation = if (modern) 4.dp else 0.dp,
        ) {
            Column(Modifier.width(MapPillItemSize)) {
                PillItem(
                    icon = if (headingUp) Icons.Rounded.Navigation else Icons.Rounded.North,
                    description = if (headingUp) {
                        "Map follows your direction. Tap for north up"
                    } else {
                        "North up. Tap to follow your direction"
                    },
                    active = headingUp, onClick = onToggleHeading,
                )
                PillDivider()
                PillItem(
                    icon = Icons.Rounded.ViewInAr,
                    description = if (tilted) "Tilted 3D view is on. Tap for flat" else "Flat view. Tap for tilted 3D",
                    active = tilted, onClick = onToggleTilt,
                )
                PillDivider()
                PillItem(icon = Icons.Rounded.Add, description = "Zoom in", active = false, onClick = onZoomIn)
                PillDivider()
                PillItem(icon = Icons.Rounded.Remove, description = "Zoom out", active = false, onClick = onZoomOut)
            }
        }
    }
}

@Composable
fun RecenterButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    DriveButton(
        onClick = onClick, icon = Icons.Rounded.MyLocation, contentDescription = "Recenter",
        style = DriveButtonStyle.Tonal, height = MapPillItemSize, width = MapPillItemSize, modifier = modifier,
    )
}

@Composable
private fun PillDivider() = HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

@Composable
private fun PillItem(icon: ImageVector, description: String, active: Boolean, onClick: () -> Unit) {
    val jiggler = rememberJiggler()
    val haptics = LocalHaptics.current
    LaunchedEffect(jiggler.source) {
        jiggler.source.interactions.collect { if (it is PressInteraction.Press) haptics.tick() }
    }
    Box(
        Modifier
            .size(MapPillItemSize)
            .then(jiggler.modifier)
            .clip(CircleShape)
            .knobFocus(MapPillItemSize / 2)
            .clickable(
                interactionSource = jiggler.source,
                indication = ripple(),
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon, contentDescription = description,
            tint = if (active) MaterialTheme.colorScheme.primary else LocalContentColor.current,
        )
    }
}
