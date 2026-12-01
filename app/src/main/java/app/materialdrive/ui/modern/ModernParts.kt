package app.materialdrive.ui.modern

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import app.materialdrive.core.settings.ThemeMode
import app.materialdrive.ui.components.LocalHaptics
import app.materialdrive.ui.components.MapPillItemSize
import app.materialdrive.ui.components.knobFocus
import app.materialdrive.ui.theme.LocalThemeMode
import app.materialdrive.ui.theme.Space

internal val CardCorner = 16.dp
internal val CardShadow = 4.dp
private const val SHEET_MS = 180

fun glassAlpha(mode: ThemeMode): Float = if (mode == ThemeMode.AMOLED) 0.90f else 0.92f

internal fun glassHairline(mode: ThemeMode): Color = Color.White.copy(alpha = if (mode == ThemeMode.LIGHT) 0.60f else 0.18f)

@Composable
fun ModernCard(modifier: Modifier = Modifier, glass: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    val mode = LocalThemeMode.current
    val alpha by animateFloatAsState(if (glass) glassAlpha(mode) else 1f, tween(SHEET_MS), label = "glass")
    val hairline = glassHairline(mode)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(CardCorner),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = alpha),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = CardShadow,
    ) {
        Column(
            Modifier
                .drawWithContent {
                    drawContent()
                    if (glass) drawRect(hairline, size = Size(size.width, 1.dp.toPx()))
                }
                .padding(Space.m),
            content = content,
        )
    }
}

@Composable
fun ModernSheet(
    expanded: Boolean,
    onCollapse: () -> Unit,
    collapsed: @Composable ColumnScope.() -> Unit,
    full: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = expanded, onBack = onCollapse)
    ModernCard(modifier, glass = !expanded) {
        AnimatedContent(
            targetState = expanded,
            transitionSpec = {
                fadeIn(tween(SHEET_MS)) togetherWith fadeOut(tween(SHEET_MS)) using SizeTransform { _, _ -> tween(SHEET_MS) }
            },
            label = "sheet",
        ) { open ->
            val spacing = Arrangement.spacedBy(Space.s)
            if (open) {
                Column(Modifier.fillMaxSize(), verticalArrangement = spacing, content = full)
            } else {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = spacing, content = collapsed)
            }
        }
    }
}

@Composable
fun RoundIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHaptics.current
    LaunchedEffect(interaction) {
        interaction.interactions.collect { if (it is PressInteraction.Press) haptics.tick() }
    }
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = CardShadow,
        interactionSource = interaction,
        modifier = modifier.size(MapPillItemSize).knobFocus(MapPillItemSize / 2),
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = contentDescription) }
    }
}
