package app.materialdrive.ui.drive

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.materialdrive.core.map.MapSurface
import app.materialdrive.core.units.UnitSystem
import app.materialdrive.core.units.formatElapsed
import app.materialdrive.core.units.formatLifetime
import app.materialdrive.core.units.formatTripDistance
import app.materialdrive.core.units.shortDistance
import app.materialdrive.ui.components.DriveButton
import app.materialdrive.ui.components.DriveButtonStyle
import app.materialdrive.ui.components.MapButtonLane
import app.materialdrive.ui.components.MapButtonPill
import app.materialdrive.ui.components.RecenterButton
import app.materialdrive.ui.components.SpeedGauge
import app.materialdrive.ui.components.knobFocus
import app.materialdrive.ui.theme.Space
import kotlin.math.ceil

private val MapCorner = 24.dp
private val OpenButtonSize = 40.dp
private val TurnCardMaxWidth = 480.dp
private const val MUSIC_WEIGHT = 0.5f

private enum class MapRole { FULL, PREVIEW, MUSIC }

@Composable
internal fun FullMap(frame: DriveFrame) {
    MapPane(frame, MapRole.FULL, RectangleShape, WindowInsets.safeDrawing, Modifier.fillMaxSize())
}

@Composable
internal fun StatsView(frame: DriveFrame) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(frame.gap)) {
        TopRow(frame, destination = true)
        frame.guidance?.let { TurnBanner(it, frame.units, frame.compact, Modifier.fillMaxWidth()) }
        DriveNotice(frame, frame.compact)
        ProgressPanel(frame.ui, frame.units, frame.animated, full = true, modifier = Modifier.weight(1f))
    }
}

@Composable
internal fun SplitView(frame: DriveFrame) {
    val music = frame.ui.panel == DrivePanel.MUSIC
    val lead = if (music) MUSIC_WEIGHT else frame.mapWeight
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(frame.gap)) {
        val leadModifier = Modifier.weight(lead).fillMaxHeight()
        if (frame.mapLead) {
            val corner = if (music) MapCorner else frame.paneCorner
            val role = if (music) MapRole.MUSIC else MapRole.PREVIEW
            val shape = RoundedCornerShape(topEnd = corner, bottomEnd = corner)
            val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)
            MapPane(frame, role, shape, insets, leadModifier)
        } else {
            // Nothing to float on, so the top row and banner stack above the pane.
            Column(leadModifier, verticalArrangement = Arrangement.spacedBy(frame.gap)) {
                TopRow(frame)
                frame.guidance?.let {
                    TurnBanner(it, frame.units, frame.compact, Modifier.fillMaxWidth(), destinationLine(frame.ui))
                }
                DriveNotice(frame, frame.compact)
                ProgressPane(frame, Modifier.weight(1f).fillMaxWidth())
            }
        }
        val side = if (frame.mapLead) {
            val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)
            Modifier.windowInsetsPadding(insets)
                .padding(top = frame.margin, end = frame.margin, bottom = frame.margin)
        } else {
            Modifier
        }
        Column(
            Modifier.weight(1f - lead).fillMaxHeight().then(side),
            verticalArrangement = Arrangement.spacedBy(frame.gap),
        ) {
            if (frame.showCard) {
                ProgressCard(
                    ui = frame.ui,
                    units = frame.units,
                    animated = frame.animated,
                    compact = frame.compact,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (music) {
                MusicPane(
                    media = frame.ui.media,
                    sizes = frame.sizes,
                    compact = frame.compact,
                    tall = false,
                    animated = frame.animated,
                    actions = frame.actions,
                    modifier = Modifier.weight(1f),
                )
            } else {
                SpeedColumn(frame)
            }
        }
    }
}

@Composable
internal fun UprightView(frame: DriveFrame) {
    val music = frame.ui.panel == DrivePanel.MUSIC
    val lead = if (music) MUSIC_WEIGHT else UPRIGHT_MAP_WEIGHT
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(frame.gap)) {
        val leadModifier = Modifier.weight(lead).fillMaxWidth()
        if (frame.mapLead) {
            val role = if (music) MapRole.MUSIC else MapRole.PREVIEW
            val shape = RoundedCornerShape(bottomStart = MapCorner, bottomEnd = MapCorner)
            val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            MapPane(frame, role, shape, insets, leadModifier)
        } else {
            Column(leadModifier, verticalArrangement = Arrangement.spacedBy(frame.gap)) {
                TopRow(frame)
                frame.guidance?.let {
                    TurnBanner(it, frame.units, compact = true, Modifier.fillMaxWidth(), destinationLine(frame.ui))
                }
                DriveNotice(frame, compact = true)
                ProgressPane(frame, Modifier.weight(1f).fillMaxWidth())
            }
        }
        val below = if (frame.mapLead) {
            val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            Modifier.windowInsetsPadding(insets)
                .padding(start = frame.margin, end = frame.margin, bottom = frame.margin)
        } else {
            Modifier
        }
        if (music) {
            MusicPane(
                media = frame.ui.media,
                sizes = frame.sizes,
                compact = true,
                tall = true,
                animated = frame.animated,
                actions = frame.actions,
                modifier = Modifier.weight(1f - lead).then(below),
            )
        } else {
            Column(
                Modifier.weight(1f - lead).fillMaxWidth().then(below),
                verticalArrangement = Arrangement.spacedBy(frame.gap),
            ) {
                Row(
                    Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(frame.gap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SpeedRing(frame, Modifier.weight(1f).fillMaxHeight(), max = 200.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.m)) {
                        TripStats(frame, Alignment.Start)
                    }
                }
                NowPlayingStrip(frame.ui.media, frame.actions, onOpen = { frame.actions.onPanel(DrivePanel.MUSIC) })
            }
        }
    }
}

@Composable
private fun DriveMap(frame: DriveFrame, insets: WindowInsets, modifier: Modifier) {
    val ui = frame.ui
    MapSurface(
        ui.position, ui.bearingDeg, ui.route, modifier, zoom = ui.zoom, headingUp = ui.headingUp,
        tilted = ui.tilted, following = ui.following, onUserPan = frame.actions.onUserPan, attributionInsets = insets,
    )
}

@Composable
private fun MapPill(frame: DriveFrame, modifier: Modifier = Modifier) {
    val ui = frame.ui
    val actions = frame.actions
    MapButtonPill(
        headingUp = ui.headingUp,
        onToggleHeading = actions.onToggleHeading,
        tilted = ui.tilted,
        onToggleTilt = actions.onToggleTilt,
        onZoomIn = actions.onZoomIn,
        onZoomOut = actions.onZoomOut,
        following = ui.following,
        onRecenter = actions.onRecenter,
        modifier = modifier,
    )
}

// A landscape map is too short to stack the round buttons over the pill, so they sit beside it.
@Composable
private fun MapControls(frame: DriveFrame, music: Boolean, modifier: Modifier) {
    val pill: @Composable () -> Unit = {
        if (!music) MapPill(frame) else if (!frame.ui.following) RecenterButton(frame.actions.onRecenter)
    }
    if (frame.upright) {
        Column(
            modifier,
            verticalArrangement = Arrangement.spacedBy(Space.s),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DriveMapButtons(frame)
            pill()
        }
    } else {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.Bottom) {
            DriveMapButtons(frame)
            pill()
        }
    }
}

@Composable
private fun FloatingHeader(frame: DriveFrame, compact: Boolean, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        frame.guidance?.let {
            TurnBanner(it, frame.units, compact, Modifier.widthIn(max = TurnCardMaxWidth).fillMaxWidth(), slim = true)
        }
        StatusChip(frame.ui, frame.compact)
        DriveNotice(frame, frame.compact, Modifier.padding(end = MapButtonLane).widthIn(max = TurnCardMaxWidth))
    }
}

// The music and full maps stay live; the compact one is a preview that opens full screen on tap.
@Composable
private fun MapPane(frame: DriveFrame, role: MapRole, shape: Shape, insets: WindowInsets, modifier: Modifier) {
    val preview = role == MapRole.PREVIEW
    Box((if (preview) modifier.dropIn(frame.mapDrop) else modifier).clip(shape)) {
        DriveMap(frame, insets, Modifier.fillMaxSize())
        if (preview) {
            Box(
                Modifier.fillMaxSize()
                    .semantics { contentDescription = "Open map full screen" }
                    .focusProperties { canFocus = false }
                    .clickable { frame.actions.onPanel(DrivePanel.MAP) },
            )
        }
        TopScrim(Modifier.align(Alignment.TopCenter))
        Box(Modifier.fillMaxSize().windowInsetsPadding(insets).padding(frame.margin)) {
            // Composed first so the knob reaches Search and End before the rest of the screen.
            MapControls(frame, role == MapRole.MUSIC, Modifier.align(Alignment.BottomEnd))
            FloatingHeader(frame, compact = frame.compact || role == MapRole.FULL, Modifier.align(Alignment.TopStart))
            Column(
                Modifier.align(Alignment.BottomStart).padding(bottom = Space.s),
                verticalArrangement = Arrangement.spacedBy(Space.s),
            ) {
                if (role == MapRole.FULL) SpeedChip(frame)
                if (role == MapRole.FULL || (preview && frame.upright && frame.showCard)) {
                    ProgressChip(frame.ui, frame.units)
                }
            }
        }
    }
}

@Composable
private fun ProgressPane(frame: DriveFrame, modifier: Modifier) {
    Box(
        modifier.dropIn(frame.mapDrop).clip(RoundedCornerShape(frame.paneCorner))
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        ProgressPanel(frame.ui, frame.units, frame.animated, full = false, modifier = Modifier.padding(Space.m))
        Box(
            Modifier.fillMaxSize()
                .semantics { contentDescription = "Open stats full screen" }
                .focusProperties { canFocus = false }
                .clickable { frame.actions.onPanel(DrivePanel.STATS) },
        )
        OpenFullButton("Open stats full screen", Modifier.align(Alignment.TopEnd).padding(Space.s)) {
            frame.actions.onPanel(DrivePanel.STATS)
        }
    }
}

@Composable
private fun OpenFullButton(description: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    DriveButton(
        onClick = onClick, icon = Icons.Rounded.Fullscreen, contentDescription = description,
        style = DriveButtonStyle.Tonal, height = OpenButtonSize, width = OpenButtonSize, modifier = modifier,
    )
}

@Composable
private fun ColumnScope.SpeedColumn(frame: DriveFrame) {
    SpeedRing(frame, Modifier.weight(1f).fillMaxWidth(), max = if (frame.compact) 318.dp else 320.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        TripStats(frame, Alignment.CenterHorizontally)
    }
    val openMusic = { frame.actions.onPanel(DrivePanel.MUSIC) }
    if (frame.compact) {
        NowPlayingStrip(frame.ui.media, frame.actions, onOpen = openMusic)
    } else {
        NowPlayingCard(frame.ui.media, onOpen = openMusic)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            MediaControls(frame.ui.media, frame.sizes, frame.actions)
        }
    }
}

@Composable
private fun TripStats(frame: DriveFrame, alignment: Alignment.Horizontal) {
    val ui = frame.ui
    Stat(
        "Trip",
        "${formatTripDistance(ui.trip.distanceM, frame.units)} · ${formatElapsed(ui.trip.elapsedMs)}",
        frame.compact,
        alignment = alignment,
    )
    Stat("Miles", formatLifetime(ui.lifetimeMeters, frame.units), frame.compact, alignment = alignment)
}

@Composable
private fun SpeedRing(frame: DriveFrame, modifier: Modifier, max: Dp) {
    val ui = frame.ui
    val corner = frame.paneCorner
    BoxWithConstraints(
        modifier.clip(RoundedCornerShape(corner))
            .clickable(onClickLabel = "Open stats") { frame.actions.onPanel(DrivePanel.STATS) }.knobFocus(corner),
        contentAlignment = Alignment.Center,
    ) {
        SpeedGauge(
            speed = if (ui.gpsLost) null else ui.speed, units = frame.units, animated = frame.animated,
            ringSize = minOf(maxWidth, maxHeight).coerceAtMost(max),
            warnColor = speedAlertColor(ui.alert),
            danger = ui.alert == DriveAlert.DANGER_SPEED,
        )
    }
}

@Composable
private fun ProgressChip(ui: DriveUiState, units: UnitSystem, modifier: Modifier = Modifier) {
    val g = ui.guidance ?: return
    val p = tripProgress(ui.trip.distanceM, g.remainingM) ?: return
    Surface(
        modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            "${percentOf(p)}% · ${shortDistance(g.remainingM, units)} · ${ceil(g.remainingS / 60.0).toInt()} min",
            Modifier.padding(horizontal = Space.m, vertical = Space.s),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        )
    }
}

@Composable
private fun Stat(
    label: String,
    value: String,
    compact: Boolean,
    modifier: Modifier = Modifier,
    alignment: Alignment.Horizontal = Alignment.CenterHorizontally,
) {
    Column(modifier, horizontalAlignment = alignment) {
        Text(
            label,
            style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            style = (if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
                .copy(fontWeight = FontWeight.Bold),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}
