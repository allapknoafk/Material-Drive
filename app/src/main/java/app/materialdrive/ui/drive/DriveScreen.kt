package app.materialdrive.ui.drive

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import app.materialdrive.ui.components.jitter
import androidx.compose.foundation.background
import app.materialdrive.core.settings.DriveView
import app.materialdrive.ui.theme.LocalSemantic
import app.materialdrive.ui.components.LocalAnimated
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.LocalContentColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.RoundaboutRight
import androidx.compose.material.icons.rounded.Straight
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.TurnSharpLeft
import androidx.compose.material.icons.rounded.TurnSharpRight
import androidx.compose.material.icons.rounded.TurnSlightLeft
import androidx.compose.material.icons.rounded.TurnSlightRight
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.materialdrive.core.map.MapSurface
import app.materialdrive.core.nav.GuidanceState
import app.materialdrive.core.nav.ManeuverType
import app.materialdrive.core.units.UnitSystem
import app.materialdrive.core.units.formatElapsed
import app.materialdrive.core.units.formatLifetime
import app.materialdrive.core.units.formatTripDistance
import app.materialdrive.core.units.shortDistance
import app.materialdrive.core.units.speedLabel
import app.materialdrive.ui.components.DriveButton
import app.materialdrive.ui.components.DriveButtonStyle
import app.materialdrive.ui.components.SpeedGauge
import app.materialdrive.ui.components.knobFocus
import app.materialdrive.ui.theme.DriveMotion
import app.materialdrive.ui.theme.MaterialDriveTheme
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.ceil
import kotlinx.coroutines.delay

/** Screens shorter than this (a phone in landscape) get tighter spacing and one-row layouts. */
private const val COMPACT_HEIGHT_DP = 520

/** Everything the Drive screen can ask for; the screen itself holds no logic. */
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
) {
    companion object {
        val None = DriveActions({}, {}, {}, {}, {}, {}, {}, {})
    }
}

/** Drive mode: Compact, Music and Map layouts. Always landscape. */
@Composable
fun DriveScreen(
    ui: DriveUiState,
    units: UnitSystem,
    animated: Boolean,
    actions: DriveActions,
    modifier: Modifier = Modifier,
    driveView: DriveView = DriveView.MAP,
) {
    LockLandscape()
    val compact = LocalConfiguration.current.screenHeightDp < COMPACT_HEIGHT_DP
    val sizes = if (compact) ControlSizes.Small else ControlSizes.Large
    val gap = if (compact) 7.dp else 12.dp
    val mapDrop = rememberDropIn(animated)
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
      // The map drops in from the top (below); switching to the Map layout ripples.
      // The screen arrives with the ripple (see AppRoot); switching between Compact, Music and Map ripples too.
      // A warning that starts shakes the whole screen a little, solid and quick (the Drive screen's own ripple).
      RippleBox(
        key = ui.alert, animated = animated, modifier = Modifier.fillMaxSize(), skipFirst = true,
        plays = { from, to -> shouldDisrupt(from, to) }, solid = { _, _ -> true }, maxDp = 8f, durationMs = 700, warn = true,
      ) {
      RippleBox(key = ui.panel, animated = animated, modifier = Modifier.fillMaxSize(), skipFirst = true, plays = { from, to -> from == null || shouldRipplePanel(from, to) }) {
        Column(
            Modifier.fillMaxSize().jitter(shakesContinuously(ui.alert) && animated).padding(if (compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            TopBar(ui, units, actions, compact)
            if (ui.panel == DrivePanel.MAP) {
                // Full-screen map: the turn banner and notices float over the map so it keeps all the height.
                Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(24.dp))) {
                    MapSurface(ui.position, ui.bearingDeg, ui.route, Modifier.fillMaxSize(), zoom = ui.zoom, headingUp = ui.headingUp, tilted = ui.tilted)
                    Column(Modifier.align(Alignment.TopCenter).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ui.guidance?.takeIf { it.next != null }?.let { TurnBanner(it, units, compact = true, Modifier.fillMaxWidth()) }
                        ui.notice?.takeUnless { it.isGpsStatus() }?.let { Notice(it, actions.onRetryRoute, compact = true) }
                    }
                    ProgressChip(ui, units, Modifier.align(Alignment.BottomStart).padding(12.dp))
                    ZoomButtons(actions.onZoomIn, actions.onZoomOut, ui.headingUp, actions.onToggleHeading, ui.tilted, actions.onToggleTilt, Modifier.align(Alignment.BottomEnd).padding(12.dp))
                }
            } else {
                ui.guidance?.takeIf { it.next != null }?.let { g ->
                    // The directions take the left side (above the map) and the progress card the right side
                    // (above the speed ring), lining up with the two panes underneath.
                    val card = showProgressCard(ui.panel, driveView, tripProgress(ui.trip.distanceM, g.remainingM) != null)
                    if (card) {
                        // On Music the split is 50/50 with the same gap as the player below, so the progress card
                        // sits right above the player and their edges line up.
                        val music = ui.panel == DrivePanel.MUSIC
                        val left = if (music) 0.5f else if (compact) 0.60f else 0.58f
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(paneGap(compact, music))) {
                            TurnBanner(g, units, compact, Modifier.weight(left).fillMaxHeight())
                            ProgressCard(ui, units, animated, compact, Modifier.weight(1f - left).fillMaxHeight())
                        }
                    } else {
                        TurnBanner(g, units, compact, Modifier.fillMaxWidth())
                    }
                }
                ui.notice?.takeUnless { it.isGpsStatus() }?.let { Notice(it, actions.onRetryRoute, compact) }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (ui.panel) {
                        DrivePanel.COMPACT -> CompactPanel(ui, units, animated, sizes, compact, actions, mapDrop, driveView)
                        DrivePanel.MUSIC -> MusicPanel(ui, sizes, compact, animated, actions)
                        DrivePanel.STATS -> ProgressPanel(ui, units, animated, full = true)
                        DrivePanel.MAP -> Unit
                    }
                }
            }
        }
      }
      }
    }
}

@Composable
private fun TopBar(ui: DriveUiState, units: UnitSystem, actions: DriveActions, compact: Boolean) {
    val buttonHeight = if (compact) 33.dp else 48.dp
    // On a short screen the full-screen map drops the (long) destination line to stay out of the way.
    val showDestination = !(compact && ui.panel == DrivePanel.MAP)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            rememberClockText(),
            style = if (compact) MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp) else MaterialTheme.typography.titleLarge,
        )
        if (ui.demo) {
            Text("DEMO", style = MaterialTheme.typography.labelLarge, color = LocalSemantic.current.warning)
        }
        ui.notice?.takeIf { it.isGpsStatus() }?.let { GpsPill(lost = it == DriveMessage.GPS_LOST) }
        if (showDestination) {
            Text(
                destinationLine(ui),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
        when (ui.panel) {
            DrivePanel.COMPACT -> Unit
            DrivePanel.MUSIC, DrivePanel.STATS -> DriveButton(
                onClick = { actions.onPanel(DrivePanel.COMPACT) }, icon = Icons.Rounded.CloseFullscreen,
                contentDescription = "Compact view", style = DriveButtonStyle.Tonal, height = buttonHeight, width = 80.dp,
            )
            DrivePanel.MAP -> {
                Text(
                    "${ui.speed ?: "–"} ${speedLabel(units)}",
                    style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    color = speedAlertColor(ui.alert) ?: Color.Unspecified,
                )
                DriveButton(
                    onClick = { actions.onPanel(DrivePanel.COMPACT) }, label = "Compact",
                    icon = Icons.Rounded.CloseFullscreen, style = DriveButtonStyle.Outlined, height = buttonHeight,
                )
            }
        }
        DriveButton(
            onClick = actions.onEnd, label = "End drive", icon = Icons.Rounded.Close,
            style = DriveButtonStyle.Tonal, height = buttonHeight,
        )
    }
}

private fun destinationLine(ui: DriveUiState): String {
    val name = ui.destination?.name ?: return ""
    val minutes = ui.guidance?.let { ceil(it.remainingS / 60.0).toInt() }
    return if (minutes != null) "To: $name · $minutes min" else "To: $name"
}

@Composable
private fun TurnBanner(state: GuidanceState, units: UnitSystem, compact: Boolean, modifier: Modifier = Modifier) {
    val next = state.next ?: return
    // Close to the turn the banner takes the bright accent and gives one small bounce.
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
    val pop = remember { Animatable(1f) }
    LaunchedEffect(imminent) {
        if (imminent && animated) {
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
            // One line: icon, instruction, distance.
            Row(
                Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(maneuverIcon(next.type), contentDescription = null, modifier = Modifier.size(40.dp))
                Column(Modifier.weight(1f)) {
                    Text(next.instruction, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    ThenLine(state, units)
                }
                Text(shortDistance(state.distanceToNextM, units), style = MaterialTheme.typography.headlineSmall)
            }
        } else {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Icon(maneuverIcon(next.type), contentDescription = null, modifier = Modifier.size(48.dp))
                Column(Modifier.weight(1f)) {
                    Text(next.instruction, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    ThenLine(state, units)
                    Text(shortDistance(state.distanceToNextM, units), style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

/** One step ahead: what comes after the current turn, e.g. "Then turn right onto Oak Avenue · 0.3 mi after". */
@Composable
private fun ThenLine(state: GuidanceState, units: UnitSystem) {
    val then = state.then ?: return
    Text(
        "Then ${then.instruction.replaceFirstChar { it.lowercase() }} · ${shortDistance(state.thenDistanceM, units)} after",
        style = MaterialTheme.typography.bodyMedium,
        color = LocalContentColor.current.copy(alpha = 0.85f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private fun maneuverIcon(type: ManeuverType): ImageVector = when (type) {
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
private fun Notice(message: DriveMessage, onRetry: () -> Unit, compact: Boolean) {
    val retryable = message in setOf(DriveMessage.NO_ROUTE, DriveMessage.NO_INTERNET, DriveMessage.RATE_LIMITED)
    val warning = LocalSemantic.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = warning.warningContainer,
        contentColor = warning.onWarningContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 8.dp, top = if (compact) 4.dp else 6.dp, bottom = if (compact) 4.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                noticeText(message),
                style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            if (retryable) {
                DriveButton(onClick = onRetry, label = "Retry", style = DriveButtonStyle.Outlined, height = if (compact) 36.dp else 40.dp)
            }
        }
    }
}

private fun noticeText(message: DriveMessage) = when (message) {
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
private fun CompactPanel(
    ui: DriveUiState,
    units: UnitSystem,
    animated: Boolean,
    sizes: ControlSizes,
    compact: Boolean,
    actions: DriveActions,
    mapDrop: () -> Float,
    driveView: DriveView,
) {
    // Same split as the directions / progress card row above, so the panes line up with them.
    val mapWeight = if (compact) 0.60f else 0.58f
    val paneShape = RoundedCornerShape(if (compact) 16.dp else 24.dp)
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(paneGap(compact, music = false))) {
        if (driveView == DriveView.PROGRESS) {
            // Progress instead of the map: nothing to load or draw, and the route's second accent colour on a calm surface.
            Box(Modifier.weight(mapWeight).fillMaxSize().dropIn(mapDrop).clip(paneShape).background(MaterialTheme.colorScheme.surfaceContainer)) {
                ProgressPanel(ui, units, animated, full = false, modifier = Modifier.padding(12.dp))
                Box(
                    Modifier.fillMaxSize()
                        .semantics { contentDescription = "Open stats full screen" }
                        .focusProperties { canFocus = false }
                        .clickable { actions.onPanel(DrivePanel.STATS) },
                )
                DriveButton(
                    onClick = { actions.onPanel(DrivePanel.STATS) }, icon = Icons.Rounded.Fullscreen,
                    contentDescription = "Open stats full screen", style = DriveButtonStyle.Tonal,
                    height = 40.dp, width = 40.dp, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                )
            }
        } else {
        Box(Modifier.weight(mapWeight).fillMaxSize().dropIn(mapDrop).clip(paneShape)) {
            MapSurface(ui.position, ui.bearingDeg, ui.route, Modifier.fillMaxSize(), zoom = ui.zoom, headingUp = ui.headingUp, tilted = ui.tilted)
            // Touch: tapping the map opens it full screen instead of panning. The knob skips this big layer
            // (it would cover the buttons) and uses the expand button below.
            Box(
                Modifier.fillMaxSize()
                    .semantics { contentDescription = "Open map full screen" }
                    .focusProperties { canFocus = false }
                    .clickable { actions.onPanel(DrivePanel.MAP) },
            )
            DriveButton(
                onClick = { actions.onPanel(DrivePanel.MAP) }, icon = Icons.Rounded.Fullscreen,
                contentDescription = "Open map full screen", style = DriveButtonStyle.Tonal,
                height = 40.dp, width = 40.dp, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            )
            ZoomButtons(actions.onZoomIn, actions.onZoomOut, ui.headingUp, actions.onToggleHeading, ui.tilted, actions.onToggleTilt, Modifier.align(Alignment.BottomEnd).padding(8.dp))
        }
        }
        Column(Modifier.weight(1f - mapWeight).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)) {
            // Tapping the speed ring opens full-screen progress and stats.
            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth().clip(paneShape)
                    .clickable(onClickLabel = "Open stats") { actions.onPanel(DrivePanel.STATS) }.knobFocus(if (compact) 16.dp else 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                val ring = minOf(maxWidth, maxHeight).coerceAtMost(if (compact) 318.dp else 320.dp)
                SpeedGauge(
                    speed = if (ui.gpsLost) null else ui.speed, units = units, animated = animated, ringSize = ring,
                    warnColor = speedAlertColor(ui.alert),
                    danger = ui.alert == DriveAlert.DANGER_SPEED,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Stat("Trip", "${formatTripDistance(ui.trip.distanceM, units)} · ${formatElapsed(ui.trip.elapsedMs)}", compact)
                Stat("Miles", formatLifetime(ui.lifetimeMeters, units), compact)
            }
            if (compact) {
                NowPlayingStrip(ui.media, actions, onOpen = { actions.onPanel(DrivePanel.MUSIC) })
            } else {
                NowPlayingCard(ui.media, onOpen = { actions.onPanel(DrivePanel.MUSIC) })
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    MediaControls(ui.media, sizes, actions)
                }
            }
        }
    }
}

/**
 * The gap between the two sides of a row (directions / progress card, map / ring, map / player). The Music layout
 * uses a slightly wider one so the progress card and the player below it share exactly the same edges.
 */
internal fun paneGap(compact: Boolean, music: Boolean) = when {
    music && compact -> 15.dp
    compact -> 12.dp
    else -> 16.dp
}

/** Over the full-screen map: how far along the drive is, in a small pill. Nothing without a route. */
@Composable
private fun ProgressChip(ui: DriveUiState, units: UnitSystem, modifier: Modifier = Modifier) {
    val g = ui.guidance ?: return
    val p = tripProgress(ui.trip.distanceM, g.remainingM) ?: return
    Surface(
        modifier, shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            "${percentOf(p)}% · ${shortDistance(g.remainingM, units)} · ${ceil(g.remainingS / 60.0).toInt()} min",
            Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        )
    }
}

/** Plain text, no card: a small label above a bold value. */
@Composable
private fun Stat(label: String, value: String, compact: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            label,
            style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            style = (if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
                .copy(fontWeight = FontWeight.Bold),
        )
    }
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

/** Drive mode is landscape only; restore the previous orientation when it closes. */
@Composable
private fun LockLandscape() {
    val context = LocalContext.current
    DisposableEffect(context) {
        val activity = context.findActivity()
        val previous = activity?.requestedOrientation
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            activity?.requestedOrientation = previous ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Preview(widthDp = 960, heightDp = 540, showBackground = true)
@Composable
private fun DriveCompactPreview() {
    MaterialDriveTheme(dark = true) {
        DriveScreen(DriveUiState(speed = 35, hasFix = true), UnitSystem.MILES, animated = true, actions = DriveActions.None)
    }
}

@Preview(widthDp = 800, heightDp = 360, showBackground = true)
@Composable
private fun DrivePhoneCompactPreview() {
    MaterialDriveTheme(dark = true) {
        DriveScreen(DriveUiState(speed = 35, hasFix = true), UnitSystem.MILES, animated = true, actions = DriveActions.None)
    }
}

@Preview(widthDp = 800, heightDp = 360, showBackground = true)
@Composable
private fun DrivePhoneMusicPreview() {
    MaterialDriveTheme(dark = true) {
        DriveScreen(DriveUiState(panel = DrivePanel.MUSIC, hasFix = true), UnitSystem.MILES, animated = true, actions = DriveActions.None)
    }
}

@Preview(widthDp = 800, heightDp = 360, showBackground = true)
@Composable
private fun DrivePhoneMapPreview() {
    MaterialDriveTheme(dark = true) {
        DriveScreen(DriveUiState(panel = DrivePanel.MAP, speed = 35, hasFix = true), UnitSystem.MILES, animated = true, actions = DriveActions.None)
    }
}
