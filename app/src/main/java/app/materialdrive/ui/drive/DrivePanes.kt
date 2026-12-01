package app.materialdrive.ui.drive

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.materialdrive.core.map.MapSurface
import app.materialdrive.core.settings.DriveView
import app.materialdrive.core.units.UnitSystem
import app.materialdrive.core.units.formatElapsed
import app.materialdrive.core.units.formatLifetime
import app.materialdrive.core.units.formatTripDistance
import app.materialdrive.core.units.shortDistance
import app.materialdrive.ui.components.DriveButton
import app.materialdrive.ui.components.DriveButtonStyle
import app.materialdrive.ui.components.MapButtonPill
import app.materialdrive.ui.components.RecenterButton
import app.materialdrive.ui.components.SpeedGauge
import app.materialdrive.ui.components.knobFocus
import app.materialdrive.ui.theme.Space
import kotlin.math.ceil

private val MapCorner = 24.dp
private val OpenButtonSize = 40.dp
private const val MUSIC_WEIGHT = 0.5f

@Composable
internal fun FullMap(frame: DriveFrame) {
    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(MapCorner))) {
        DriveMap(frame, Modifier.fillMaxSize())
        TopScrim(Modifier.align(Alignment.TopCenter))
        FloatingHeader(frame, bannerCompact = true, Modifier.align(Alignment.TopCenter)) { TopRow(frame, slim = true) }
        ProgressChip(frame.ui, frame.units, Modifier.align(Alignment.BottomStart).padding(Space.m))
        MapPill(frame, Modifier.align(Alignment.BottomEnd).padding(Space.s))
    }
}

@Composable
internal fun StatsView(frame: DriveFrame) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(frame.gap)) {
        TopRow(frame, slim = false, destination = true)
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
        if (!music && frame.driveView == DriveView.PROGRESS) {
            // Nothing to float on, so the clock and banner stack above the pane.
            Column(Modifier.weight(lead).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(frame.gap)) {
                Clock(frame.ui, slim = false, frame.compact)
                frame.guidance?.let { TurnBanner(it, frame.units, frame.compact, Modifier.fillMaxWidth(), destinationLine(frame.ui)) }
                DriveNotice(frame, frame.compact)
                ProgressPane(frame, Modifier.weight(1f).fillMaxWidth())
            }
        } else {
            MapPane(frame, music, Modifier.weight(lead).fillMaxHeight(), bannerCompact = frame.compact) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Clock(frame.ui, slim = true, frame.compact, Modifier.weight(1f))
                    if (!music) OpenFullButton("Open map full screen") { frame.actions.onPanel(DrivePanel.MAP) }
                }
            }
        }
        Column(Modifier.weight(1f - lead).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(frame.gap)) {
            DriveTopActions(frame, Modifier.fillMaxWidth())
            if (frame.showCard) ProgressCard(frame.ui, frame.units, frame.animated, frame.compact, Modifier.fillMaxWidth())
            if (music) {
                MusicPane(frame.ui.media, frame.sizes, frame.compact, tall = false, frame.animated, frame.actions, Modifier.weight(1f))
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
        if (!music && frame.driveView == DriveView.PROGRESS) {
            Column(leadModifier, verticalArrangement = Arrangement.spacedBy(frame.gap)) {
                TopRow(frame, slim = false)
                frame.guidance?.let { TurnBanner(it, frame.units, compact = true, Modifier.fillMaxWidth(), destinationLine(frame.ui)) }
                DriveNotice(frame, compact = true)
                ProgressPane(frame, Modifier.weight(1f).fillMaxWidth())
            }
        } else {
            val openFull: @Composable () -> Unit = { OpenFullButton("Open map full screen") { frame.actions.onPanel(DrivePanel.MAP) } }
            MapPane(frame, music, leadModifier, bannerCompact = true, chip = frame.showCard, under = if (music) null else openFull) {
                TopRow(frame, slim = true)
            }
        }
        if (music) {
            MusicPane(frame.ui.media, frame.sizes, compact = true, tall = true, frame.animated, frame.actions, Modifier.weight(1f - lead))
        } else {
            Column(Modifier.weight(1f - lead).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(frame.gap)) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(frame.gap), verticalAlignment = Alignment.CenterVertically) {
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
private fun DriveMap(frame: DriveFrame, modifier: Modifier) {
    val ui = frame.ui
    MapSurface(
        ui.position, ui.bearingDeg, ui.route, modifier, zoom = ui.zoom, headingUp = ui.headingUp,
        tilted = ui.tilted, following = ui.following, onUserPan = frame.actions.onUserPan,
    )
}

@Composable
private fun MapPill(frame: DriveFrame, modifier: Modifier) {
    val ui = frame.ui
    val actions = frame.actions
    MapButtonPill(
        ui.headingUp, actions.onToggleHeading, ui.tilted, actions.onToggleTilt, actions.onZoomIn, actions.onZoomOut,
        ui.following, actions.onRecenter, modifier,
    )
}

@Composable
private fun FloatingHeader(
    frame: DriveFrame,
    bannerCompact: Boolean,
    modifier: Modifier = Modifier,
    under: (@Composable () -> Unit)? = null,
    top: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth().padding(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        top()
        frame.guidance?.let { TurnBanner(it, frame.units, bannerCompact, Modifier.fillMaxWidth(), destinationLine(frame.ui)) }
        DriveNotice(frame, bannerCompact)
        under?.let { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopEnd) { it() } }
    }
}

// The music map stays live; the compact one is a preview that opens full screen on tap.
@Composable
private fun MapPane(
    frame: DriveFrame,
    music: Boolean,
    modifier: Modifier,
    bannerCompact: Boolean,
    chip: Boolean = false,
    under: (@Composable () -> Unit)? = null,
    top: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(if (music) MapCorner else frame.paneCorner)
    Box((if (music) modifier else modifier.dropIn(frame.mapDrop)).clip(shape)) {
        DriveMap(frame, Modifier.fillMaxSize())
        if (!music) {
            Box(
                Modifier.fillMaxSize()
                    .semantics { contentDescription = "Open map full screen" }
                    .focusProperties { canFocus = false }
                    .clickable { frame.actions.onPanel(DrivePanel.MAP) },
            )
        }
        TopScrim(Modifier.align(Alignment.TopCenter))
        FloatingHeader(frame, bannerCompact, Modifier.align(Alignment.TopCenter), under, top)
        if (chip) ProgressChip(frame.ui, frame.units, Modifier.align(Alignment.BottomStart).padding(Space.m))
        if (music) {
            if (!frame.ui.following) RecenterButton(frame.actions.onRecenter, Modifier.align(Alignment.BottomEnd).padding(Space.s))
        } else {
            MapPill(frame, Modifier.align(Alignment.BottomEnd).padding(Space.s))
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
    Stat("Trip", "${formatTripDistance(ui.trip.distanceM, frame.units)} · ${formatElapsed(ui.trip.elapsedMs)}", frame.compact, alignment = alignment)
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
        modifier, shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            "${percentOf(p)}% · ${shortDistance(g.remainingM, units)} · ${ceil(g.remainingS / 60.0).toInt()} min",
            Modifier.padding(horizontal = Space.m, vertical = Space.s),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        )
    }
}

@Composable
private fun Stat(label: String, value: String, compact: Boolean, modifier: Modifier = Modifier, alignment: Alignment.Horizontal = Alignment.CenterHorizontally) {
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
