package app.materialdrive.ui.drive

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.materialdrive.core.map.MapSurface
import app.materialdrive.core.media.mapPlayback
import app.materialdrive.core.nav.Announcement
import app.materialdrive.core.nav.GuidanceState
import app.materialdrive.core.nav.Maneuver
import app.materialdrive.core.nav.ManeuverType
import app.materialdrive.core.settings.MarkerStyle
import app.materialdrive.core.settings.UiStyle
import app.materialdrive.core.trip.TripSnapshot
import app.materialdrive.core.units.UnitSystem
import app.materialdrive.ui.components.LocalHaptics
import app.materialdrive.ui.components.MapButtonLane
import app.materialdrive.ui.components.MapButtonPill
import app.materialdrive.ui.components.RoundIconButton
import app.materialdrive.ui.theme.MaterialDriveTheme
import app.materialdrive.ui.theme.Space
import app.materialdrive.ui.theme.screenMargin
import java.time.LocalTime
import kotlinx.coroutines.delay

private val CardWidth = 420.dp
private val MusicCardMaxWidth = 400.dp
private const val PANEL_MS = 180

@Composable
fun ModernDrive(
    ui: DriveUiState,
    units: UnitSystem,
    actions: DriveActions,
    marker: MarkerStyle,
    modifier: Modifier = Modifier,
) {
    val config = LocalConfiguration.current
    val layout = driveLayout(config.screenWidthDp, config.screenHeightDp)
    val upright = layout == DriveLayout.UPRIGHT
    val large = layout == DriveLayout.LARGE_LANDSCAPE
    val margin = when (layout) {
        DriveLayout.UPRIGHT -> screenMargin(config.smallestScreenWidthDp)
        DriveLayout.LANDSCAPE -> Space.l
        DriveLayout.LARGE_LANDSCAPE -> Space.xl
    }
    val type = driveType(large)
    val now = rememberNow()
    val music = ui.panel == DrivePanel.MUSIC
    BackHandler(enabled = music || ui.panel == DrivePanel.STATS) { actions.onPanel(DrivePanel.COMPACT) }
    WarnOnAlert(ui.alert)

    val density = LocalDensity.current
    var cardHeight by remember { mutableStateOf(0.dp) }
    var musicHeight by remember { mutableStateOf(0.dp) }
    val measure = { set: (Dp) -> Unit -> Modifier.onSizeChanged { set(with(density) { it.height.toDp() }) } }
    val safe = WindowInsets.safeDrawing
    val sides = safe.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    val speedSize = if (large) 88.dp else 72.dp
    // The map credit sits beside the speed circle, clear of the cards.
    val stack = cardHeight + (if (music) musicHeight + Space.s else 0.dp)
    val attribution = if (upright) {
        sides.add(WindowInsets(left = margin + speedSize, bottom = stack + margin))
    } else {
        sides.add(WindowInsets(left = margin + CardWidth + Space.s + speedSize))
    }
    // The followed car centres in the map left clear of the cards.
    val insets = safe.asPaddingValues()
    val leftInset = insets.calculateLeftPadding(LocalLayoutDirection.current)
    val followStart = if (upright) 0.dp else leftInset + margin + CardWidth + margin
    val followBottom = if (upright) insets.calculateBottomPadding() + margin + stack else 0.dp

    val arrival = @Composable { cardModifier: Modifier ->
        ArrivalCard(
            ui,
            units,
            now,
            type,
            actions,
            cardModifier.animateContentSize(tween(PANEL_MS)).then(measure { cardHeight = it }),
        )
    }
    val musicCard = @Composable { cardModifier: Modifier ->
        AnimatedVisibility(
            music,
            enter = fadeIn(tween(PANEL_MS)),
            exit = fadeOut(tween(PANEL_MS)),
            modifier = cardModifier,
        ) {
            MusicCard(
                ui.media,
                actions,
                type,
                onClose = { actions.onPanel(DrivePanel.COMPACT) },
                Modifier.then(measure { musicHeight = it }),
            )
        }
    }
    val gps = ui.notice?.takeIf { it.isGpsStatus() }
    val notice = ui.notice?.takeUnless { it.isGpsStatus() }
    val guidance = ui.guidance?.takeIf { it.next != null }

    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize()) {
            MapSurface(
                ui.position, ui.bearingDeg, ui.route, Modifier.fillMaxSize(), zoom = ui.zoom, headingUp = ui.headingUp,
                tilted = ui.tilted, following = ui.following, onUserPan = actions.onUserPan, marker = marker,
                followStartInset = followStart, followBottomInset = followBottom, attributionInsets = attribution,
            )
            TopScrim(Modifier.align(Alignment.TopCenter))
            Box(Modifier.fillMaxSize().windowInsetsPadding(safe).padding(margin)) {
                // The bottom card is composed first so End is the knob's first stop.
                if (upright) {
                    BottomUp(Modifier.fillMaxSize(), Space.s) {
                        arrival(Modifier.fillMaxWidth())
                        musicCard(Modifier.fillMaxWidth())
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Space.s),
                            ) {
                                SpeedBadge(ui, units, large)
                                if (gps != null) GpsPill(lost = gps == DriveMessage.GPS_LOST)
                            }
                            Spacer(Modifier.weight(1f))
                            MapControls(ui, actions)
                        }
                    }
                    Column(
                        Modifier.align(Alignment.TopStart).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(Space.s),
                    ) {
                        guidance?.let { TurnCard(it, units, type, Modifier.fillMaxWidth()) }
                        val noticeModifier = Modifier.padding(end = MapButtonLane).fillMaxWidth()
                        notice?.let { NoticeCard(it, actions.onRetryRoute, type, noticeModifier) }
                    }
                } else {
                    Row(
                        Modifier.align(Alignment.BottomStart),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(Space.s),
                    ) {
                        arrival(Modifier.width(CardWidth))
                        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                            if (gps != null) GpsPill(lost = gps == DriveMessage.GPS_LOST)
                            SpeedBadge(ui, units, large)
                        }
                    }
                    musicCard(
                        Modifier.align(Alignment.TopEnd).padding(start = CardWidth + Space.l, end = MapButtonLane)
                            .widthIn(max = MusicCardMaxWidth).fillMaxWidth(),
                    )
                    MapControls(ui, actions, Modifier.align(Alignment.BottomEnd))
                    Column(
                        Modifier.align(Alignment.TopStart).width(CardWidth),
                        verticalArrangement = Arrangement.spacedBy(Space.s),
                    ) {
                        guidance?.let { TurnCard(it, units, type, Modifier.fillMaxWidth()) }
                        notice?.let { NoticeCard(it, actions.onRetryRoute, type, Modifier.fillMaxWidth()) }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapControls(ui: DriveUiState, actions: DriveActions, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Space.s)) {
        RoundIconButton(Icons.Rounded.Search, "Search", actions.onSearch)
        MapButtonPill(
            headingUp = ui.headingUp,
            onToggleHeading = actions.onToggleHeading,
            tilted = ui.tilted,
            onToggleTilt = actions.onToggleTilt,
            onZoomIn = actions.onZoomIn,
            onZoomOut = actions.onZoomOut,
            following = ui.following,
            onRecenter = actions.onRecenter,
        )
    }
}

// Stacks children upward from the bottom edge, placing them in the order they are written.
@Composable
private fun BottomUp(modifier: Modifier, gap: Dp, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val gapPx = gap.roundToPx()
        var room = constraints.maxHeight
        val placeables = measurables.map { m ->
            val placeable = m.measure(Constraints(maxWidth = constraints.maxWidth, maxHeight = room.coerceAtLeast(0)))
            room -= placeable.height + gapPx
            placeable
        }
        layout(constraints.maxWidth, constraints.maxHeight) {
            var y = constraints.maxHeight
            placeables.forEach { p ->
                y -= p.height
                p.placeRelative(0, y)
                if (p.height > 0) y -= gapPx
            }
        }
    }
}

@Composable
private fun WarnOnAlert(alert: DriveAlert) {
    val haptics = LocalHaptics.current
    val last = remember { mutableStateOf<DriveAlert?>(null) }
    LaunchedEffect(alert) {
        val before = last.value
        last.value = alert
        if (before != null && shouldDisrupt(before, alert)) haptics.warn()
    }
}

@Composable
private fun rememberNow(): LocalTime {
    val now by produceState(LocalTime.now()) {
        while (true) {
            delay(15_000)
            value = LocalTime.now()
        }
    }
    return now
}

private val previewGuidance = GuidanceState(
    next = Maneuver(ManeuverType.TURN_RIGHT, "Turn right onto Main Street", "Main Street", 0, 150.0),
    distanceToNextM = 150.0, remainingM = 6_800.0, remainingS = 720.0, offRoute = false, arrived = false,
    announcement = Announcement.NONE,
    then = Maneuver(ManeuverType.TURN_LEFT, "Turn left onto Oak Ave", "Oak Ave", 0, 480.0), thenDistanceM = 480.0,
)

private val previewUi = DriveUiState(
    speed = 42, hasFix = true, guidance = previewGuidance, demo = true,
    trip = TripSnapshot(4_200.0, 540_000, null), lifetimeMeters = 1_937_664.0,
    media = mapPlayback("Harvest Moon", "Neil Young", true, 60_000, 300_000, hasAccess = true),
)

@Preview(widthDp = 411, heightDp = 892, showBackground = true)
@Composable
private fun ModernDriveUprightPreview() {
    MaterialDriveTheme(dark = false, style = UiStyle.MODERN) {
        ModernDrive(previewUi, UnitSystem.MILES, DriveActions.None, MarkerStyle.COOKIE)
    }
}

@Preview(widthDp = 411, heightDp = 892, showBackground = true)
@Composable
private fun ModernDriveUprightMusicPreview() {
    MaterialDriveTheme(dark = true, style = UiStyle.MODERN) {
        val ui = previewUi.copy(
            panel = DrivePanel.MUSIC,
            message = DriveMessage.NO_INTERNET,
            gpsLost = true,
            overSpeed = true,
        )
        ModernDrive(ui, UnitSystem.MILES, DriveActions.None, MarkerStyle.COOKIE)
    }
}

@Preview(widthDp = 892, heightDp = 411, showBackground = true)
@Composable
private fun ModernDriveLandscapePreview() {
    MaterialDriveTheme(dark = true, amoled = true, style = UiStyle.MODERN) {
        val near = previewGuidance.copy(distanceToNextM = 60.0)
        ModernDrive(
            previewUi.copy(guidance = near, panel = DrivePanel.STATS),
            UnitSystem.MILES,
            DriveActions.None,
            MarkerStyle.COOKIE,
        )
    }
}

@Preview(widthDp = 892, heightDp = 411, showBackground = true)
@Composable
private fun ModernDriveJustDrivePreview() {
    MaterialDriveTheme(dark = true, style = UiStyle.MODERN) {
        ModernDrive(
            previewUi.copy(guidance = null, panel = DrivePanel.MUSIC),
            UnitSystem.MILES,
            DriveActions.None,
            MarkerStyle.COOKIE,
        )
    }
}
