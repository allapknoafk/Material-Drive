package app.materialdrive.ui.drive

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.RoundaboutRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Straight
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.TurnSharpLeft
import androidx.compose.material.icons.rounded.TurnSharpRight
import androidx.compose.material.icons.rounded.TurnSlightLeft
import androidx.compose.material.icons.rounded.TurnSlightRight
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.materialdrive.core.media.mapPlayback
import app.materialdrive.core.nav.GuidanceState
import app.materialdrive.core.nav.ManeuverType
import app.materialdrive.core.settings.DriveView
import app.materialdrive.core.units.UnitSystem
import app.materialdrive.core.units.shortDistance
import app.materialdrive.core.units.speedLabel
import app.materialdrive.ui.components.DriveButton
import app.materialdrive.ui.components.DriveButtonStyle
import app.materialdrive.ui.components.LocalAnimated
import app.materialdrive.ui.components.jitter
import app.materialdrive.ui.theme.DriveMotion
import app.materialdrive.ui.theme.LocalSemantic
import app.materialdrive.ui.theme.LocalUiStyle
import app.materialdrive.ui.theme.MaterialDriveTheme
import app.materialdrive.ui.theme.Space
import app.materialdrive.ui.theme.expressiveMotion
import app.materialdrive.ui.theme.screenMargin
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.ceil
import kotlinx.coroutines.delay

class DriveActions(
    val onPanel: (DrivePanel) -> Unit,
    val onEnd: () -> Unit,
    val onPlay: () -> Unit,
    val onPause: () -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
    val onGrantMusicAccess: () -> Unit,
    val onRetryRoute: () -> Unit,
    val onZoomIn: () -> Unit = {},
    val onZoomOut: () -> Unit = {},
    val onToggleHeading: () -> Unit = {},
    val onToggleTilt: () -> Unit = {},
    val onUserPan: () -> Unit = {},
    val onRecenter: () -> Unit = {},
    val onSearch: () -> Unit = {},
) {
    companion object {
        val None = DriveActions(
            onPanel = {},
            onEnd = {},
            onPlay = {},
            onPause = {},
            onNext = {},
            onPrevious = {},
            onGrantMusicAccess = {},
            onRetryRoute = {},
        )
    }
}

internal class DriveFrame(
    val ui: DriveUiState,
    val units: UnitSystem,
    val animated: Boolean,
    val actions: DriveActions,
    val driveView: DriveView,
    val layout: DriveLayout,
    val margin: Dp,
    val mapDrop: () -> Float,
) {
    val upright get() = layout == DriveLayout.UPRIGHT
    val compact get() = layout != DriveLayout.LARGE_LANDSCAPE
    val sizes get() = if (compact) ControlSizes.Small else ControlSizes.Large
    val gap get() = if (compact) Space.s else Space.m
    val mapWeight get() = if (layout == DriveLayout.LARGE_LANDSCAPE) MAP_WEIGHT_LARGE else MAP_WEIGHT_PHONE
    val paneCorner get() = if (layout == DriveLayout.LANDSCAPE) 16.dp else 24.dp
    val buttonHeight get() = when {
        upright -> 40.dp
        compact -> 33.dp
        else -> 48.dp
    }
    val mapLead get() = ui.panel == DrivePanel.MUSIC || driveView == DriveView.MAP
    val guidance get() = ui.guidance?.takeIf { it.next != null }
    val showCard: Boolean
        get() {
            val current = guidance ?: return false
            val hasProgress = tripProgress(ui.trip.distanceM, current.remainingM) != null
            return showProgressCard(ui.panel, driveView, hasProgress)
        }
}

@Composable
fun DriveScreen(
    ui: DriveUiState,
    units: UnitSystem,
    animated: Boolean,
    actions: DriveActions,
    modifier: Modifier = Modifier,
    driveView: DriveView = DriveView.MAP,
) {
    val config = LocalConfiguration.current
    val layout = driveLayout(config.screenWidthDp, config.screenHeightDp)
    val frame = DriveFrame(
        ui,
        units,
        animated,
        actions,
        driveView,
        layout,
        screenMargin(config.smallestScreenWidthDp),
        rememberDropIn(animated),
    )
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
      RippleBox(
        key = ui.alert, animated = animated, modifier = Modifier.fillMaxSize(), skipFirst = true,
        plays = { from, to -> shouldDisrupt(from, to) }, solid = { _, _ -> true },
        maxDp = 8f, durationMs = 700, warn = true,
      ) {
      RippleBox(
        key = ui.panel, animated = animated, modifier = Modifier.fillMaxSize(), skipFirst = true,
        plays = { from, to -> from == null || shouldRipplePanel(from, to) },
      ) {
        Box(Modifier.fillMaxSize().jitter(shakesContinuously(ui.alert) && animated)) {
            // Without a map at the top there is nothing to draw under the status bar.
            val safeArea = if (frame.upright) Modifier.windowInsetsPadding(WindowInsets.safeDrawing) else Modifier
            val boxed = safeArea.padding(frame.margin)
            when {
                ui.panel == DrivePanel.MAP -> FullMap(frame)
                ui.panel == DrivePanel.STATS -> Box(boxed) { StatsView(frame) }
                topRowPlacement(ui.panel, layout) == TopRowPlacement.OVER_MAP ->
                    if (frame.mapLead) UprightView(frame) else Box(boxed) { UprightView(frame) }
                else -> if (frame.mapLead) SplitView(frame) else Box(boxed) { SplitView(frame) }
            }
        }
      }
      }
    }
}

@Composable
internal fun Clock(ui: DriveUiState, compact: Boolean, modifier: Modifier = Modifier) {
    val type = MaterialTheme.typography
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Text(
            rememberClockText(),
            style = if (compact) type.titleMedium.copy(fontSize = 17.sp) else type.titleLarge,
            maxLines = 1,
        )
        if (ui.demo) {
            Text("DEMO", style = type.labelLarge, color = LocalSemantic.current.warning)
        }
        ui.notice?.takeIf { it.isGpsStatus() }?.let { GpsPill(lost = it == DriveMessage.GPS_LOST) }
    }
}

@Composable
internal fun StatusChip(ui: DriveUiState, compact: Boolean, modifier: Modifier = Modifier) {
    val type = MaterialTheme.typography
    val gps = ui.notice?.takeIf { it.isGpsStatus() }
    val endPadding = if (gps != null) Space.xs else Space.m
    Surface(
        modifier, shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh, contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            Modifier.padding(start = Space.m, end = endPadding, top = Space.xs, bottom = Space.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            Text(
                rememberClockText(),
                style = if (compact) type.titleSmall else type.titleMedium,
                maxLines = 1,
                softWrap = false,
            )
            if (ui.demo) {
                Text(
                    "DEMO",
                    style = type.labelLarge,
                    color = LocalSemantic.current.warning,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            if (gps != null) GpsPill(lost = gps == DriveMessage.GPS_LOST)
        }
    }
}

@Composable
internal fun SpeedChip(frame: DriveFrame, modifier: Modifier = Modifier) {
    val ui = frame.ui
    Surface(
        modifier, shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh, contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Text(
            "${ui.speed ?: "–"} ${speedLabel(frame.units)}",
            Modifier.padding(horizontal = Space.m, vertical = Space.s),
            style = if (frame.compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
            color = speedAlertColor(ui.alert) ?: Color.Unspecified,
            maxLines = 1, softWrap = false,
        )
    }
}

@Composable
internal fun DriveTopActions(frame: DriveFrame, modifier: Modifier = Modifier) {
    val actions = frame.actions
    val height = frame.buttonHeight
    val iconOnly = frame.upright
    val iconWidth = if (frame.compact) 48.dp else 64.dp
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m, Alignment.End),
    ) {
        if (frame.ui.panel == DrivePanel.STATS) {
            DriveButton(
                onClick = { actions.onPanel(DrivePanel.COMPACT) }, icon = Icons.Rounded.CloseFullscreen,
                contentDescription = "Compact view", style = DriveButtonStyle.Tonal, height = height,
                width = if (iconOnly) iconWidth else 80.dp,
            )
        }
        DriveButton(
            onClick = actions.onSearch, icon = Icons.Rounded.Search, contentDescription = "Search",
            style = DriveButtonStyle.Tonal, height = height, width = iconWidth,
        )
        if (iconOnly) {
            DriveButton(
                onClick = actions.onEnd, icon = Icons.Rounded.Close, contentDescription = "End drive",
                style = DriveButtonStyle.Tonal, height = height, width = iconWidth,
            )
        } else {
            DriveButton(
                onClick = actions.onEnd, label = "End drive", icon = Icons.Rounded.Close,
                style = DriveButtonStyle.Tonal, height = height,
            )
        }
    }
}

@Composable
internal fun TopRow(frame: DriveFrame, modifier: Modifier = Modifier, destination: Boolean = false) {
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        if (destination) {
            Clock(frame.ui, frame.compact)
            Text(
                destinationLine(frame.ui),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        } else {
            Clock(frame.ui, frame.compact, Modifier.weight(1f))
        }
        DriveTopActions(frame)
    }
}

@Composable
internal fun TopScrim(modifier: Modifier = Modifier) {
    val surface = MaterialTheme.colorScheme.surface
    val bar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        modifier.fillMaxWidth().height(bar + Space.xl)
            .background(Brush.verticalGradient(listOf(surface.copy(alpha = 0.6f), surface.copy(alpha = 0f)))),
    )
}

internal fun destinationLine(ui: DriveUiState): String {
    val name = ui.destination?.name ?: return ""
    val minutes = ui.guidance?.let { ceil(it.remainingS / 60.0).toInt() }
    return if (minutes != null) "To: $name · $minutes min" else "To: $name"
}

@Composable
internal fun TurnBanner(
    state: GuidanceState,
    units: UnitSystem,
    compact: Boolean,
    modifier: Modifier = Modifier,
    destination: String = "",
    slim: Boolean = false,
) {
    val next = state.next ?: return
    val imminent = isTurnImminent(state.distanceToNextM)
    val container by animateColorAsState(
        if (imminent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
        animationSpec = DriveMotion.effects(), label = "banner-container",
    )
    val content by animateColorAsState(
        if (imminent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
        animationSpec = DriveMotion.effects(), label = "banner-content",
    )
    val animated = LocalAnimated.current
    val uiStyle = LocalUiStyle.current
    val pop = remember { Animatable(1f) }
    LaunchedEffect(imminent) {
        if (imminent && expressiveMotion(uiStyle, animated)) {
            pop.snapTo(0.95f)
            pop.animateTo(1f, DriveMotion.jiggle())
        }
    }
    Surface(
        shape = RoundedCornerShape(if (compact) 16.dp else 20.dp),
        color = container,
        contentColor = content,
        modifier = modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value },
    ) {
        if (compact) {
            Row(
                Modifier.padding(horizontal = Space.m, vertical = Space.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.m),
            ) {
                Icon(maneuverIcon(next.type), contentDescription = null, modifier = Modifier.size(40.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        next.instruction,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    ThenLine(state, units, destination, slim)
                }
                Text(shortDistance(state.distanceToNextM, units), style = MaterialTheme.typography.headlineSmall)
            }
        } else {
            Row(
                Modifier.padding(horizontal = Space.l, vertical = if (slim) Space.s else Space.m),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.l),
            ) {
                Icon(maneuverIcon(next.type), contentDescription = null, modifier = Modifier.size(48.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        next.instruction,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    ThenLine(state, units, destination, slim)
                    if (!slim) {
                        Text(shortDistance(state.distanceToNextM, units), style = MaterialTheme.typography.titleLarge)
                    }
                }
                if (slim) {
                    Text(shortDistance(state.distanceToNextM, units), style = MaterialTheme.typography.headlineSmall)
                }
            }
        }
    }
}

// With no next step to announce, the line carries the destination instead.
@Composable
private fun ThenLine(state: GuidanceState, units: UnitSystem, destination: String, slim: Boolean) {
    val then = state.then
    val text = when {
        then != null -> {
            val instruction = then.instruction.replaceFirstChar { it.lowercase() }
            "Then $instruction · ${shortDistance(state.thenDistanceM, units)} after"
        }
        destination.isNotEmpty() -> destination
        else -> return
    }
    Text(
        text,
        style = if (slim) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
        color = LocalContentColor.current.copy(alpha = 0.85f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

internal fun maneuverIcon(type: ManeuverType): ImageVector = when (type) {
    ManeuverType.TURN_LEFT -> Icons.Rounded.TurnLeft
    ManeuverType.TURN_RIGHT -> Icons.Rounded.TurnRight
    ManeuverType.SLIGHT_LEFT -> Icons.Rounded.TurnSlightLeft
    ManeuverType.SLIGHT_RIGHT -> Icons.Rounded.TurnSlightRight
    ManeuverType.SHARP_LEFT -> Icons.Rounded.TurnSharpLeft
    ManeuverType.SHARP_RIGHT -> Icons.Rounded.TurnSharpRight
    ManeuverType.STRAIGHT -> Icons.Rounded.Straight
    ManeuverType.ROUNDABOUT -> Icons.Rounded.RoundaboutRight
    ManeuverType.U_TURN -> Icons.Rounded.UTurnLeft
    ManeuverType.ARRIVE -> Icons.Rounded.Flag
    ManeuverType.DEPART, ManeuverType.OTHER -> Icons.Rounded.ArrowUpward
}

@Composable
internal fun DriveNotice(frame: DriveFrame, compact: Boolean, modifier: Modifier = Modifier) {
    val message = frame.ui.notice?.takeUnless { it.isGpsStatus() } ?: return
    val retryable = message.isRetryable()
    val warning = LocalSemantic.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = warning.warningContainer,
        contentColor = warning.onWarningContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(start = Space.l, end = Space.s, top = Space.xs, bottom = Space.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                noticeText(message),
                style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            if (retryable) {
                DriveButton(
                    onClick = frame.actions.onRetryRoute,
                    label = "Retry",
                    style = DriveButtonStyle.Outlined,
                    height = if (compact) 36.dp else 40.dp,
                )
            }
        }
    }
}

internal fun noticeText(message: DriveMessage) = when (message) {
    DriveMessage.GPS_LOST -> "GPS signal lost. Showing your last position."
    DriveMessage.NO_FIX -> "Looking for GPS…"
    DriveMessage.NO_KEY -> "Add your openrouteservice key in Settings to get directions."
    DriveMessage.BAD_KEY -> "openrouteservice rejected that key. Check it in Settings."
    DriveMessage.RATE_LIMITED -> "Directions limit reached for now."
    DriveMessage.NO_ROUTE -> "No route found."
    DriveMessage.NO_INTERNET -> "No internet. Directions and the map need a connection."
    DriveMessage.NO_LOCATION_PERMISSION -> "Location permission is needed to drive."
    DriveMessage.NO_GPS -> "This device has no GPS, so speed and directions are unavailable."
}

@Composable
internal fun rememberClockText(): String {
    val text by produceState(initialValue = nowText()) {
        while (true) {
            value = nowText()
            delay(15_000)
        }
    }
    return text
}

private fun nowText(): String = DateTimeFormatter.ofPattern("h:mm a").format(LocalTime.now())

@Preview(widthDp = 960, heightDp = 540, showBackground = true)
@Composable
private fun DriveCompactPreview() {
    MaterialDriveTheme(dark = true) {
        DriveScreen(
            DriveUiState(speed = 35, hasFix = true),
            UnitSystem.MILES,
            animated = true,
            actions = DriveActions.None,
        )
    }
}

@Preview(widthDp = 800, heightDp = 360, showBackground = true)
@Composable
private fun DrivePhoneCompactPreview() {
    MaterialDriveTheme(dark = true) {
        DriveScreen(
            DriveUiState(speed = 35, hasFix = true),
            UnitSystem.MILES,
            animated = true,
            actions = DriveActions.None,
        )
    }
}

@Preview(widthDp = 800, heightDp = 360, showBackground = true)
@Composable
private fun DrivePhoneMusicPreview() {
    MaterialDriveTheme(dark = true) {
        DriveScreen(
            DriveUiState(panel = DrivePanel.MUSIC, hasFix = true),
            UnitSystem.MILES,
            animated = true,
            actions = DriveActions.None,
        )
    }
}

@Preview(widthDp = 800, heightDp = 360, showBackground = true)
@Composable
private fun DrivePhoneMapPreview() {
    MaterialDriveTheme(dark = true) {
        DriveScreen(
            DriveUiState(panel = DrivePanel.MAP, speed = 35, hasFix = true),
            UnitSystem.MILES,
            animated = true,
            actions = DriveActions.None,
        )
    }
}

@Preview(widthDp = 411, heightDp = 892, showBackground = true)
@Composable
private fun DriveUprightPreview() {
    MaterialDriveTheme(dark = true) {
        DriveScreen(
            DriveUiState(speed = 35, hasFix = true),
            UnitSystem.MILES,
            animated = true,
            actions = DriveActions.None,
        )
    }
}

@Preview(widthDp = 411, heightDp = 892, showBackground = true)
@Composable
private fun DriveUprightMusicPreview() {
    MaterialDriveTheme(dark = true) {
        val media = mapPlayback("Song", "Artist", true, 30_000, 180_000, hasAccess = true)
        val ui = DriveUiState(panel = DrivePanel.MUSIC, media = media, message = DriveMessage.NO_FIX, demo = true)
        DriveScreen(ui, UnitSystem.MILES, animated = true, actions = DriveActions.None)
    }
}

@Preview(widthDp = 411, heightDp = 892, showBackground = true)
@Composable
private fun DriveUprightMapPreview() {
    MaterialDriveTheme(dark = true) {
        DriveScreen(
            DriveUiState(panel = DrivePanel.MAP, speed = 35, hasFix = true),
            UnitSystem.MILES,
            animated = true,
            actions = DriveActions.None,
        )
    }
}
