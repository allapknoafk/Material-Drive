package app.materialdrive.ui.drive

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import app.materialdrive.core.media.MediaState
import app.materialdrive.core.nav.GuidanceState
import app.materialdrive.core.nav.Maneuver
import app.materialdrive.core.settings.ThemeMode
import app.materialdrive.core.units.UnitSystem
import app.materialdrive.core.units.formatElapsed
import app.materialdrive.core.units.formatLifetime
import app.materialdrive.core.units.formatTripDistance
import app.materialdrive.core.units.shortDistance
import app.materialdrive.ui.components.CardCorner
import app.materialdrive.ui.components.CardShadow
import app.materialdrive.ui.components.DriveButton
import app.materialdrive.ui.components.DriveButtonStyle
import app.materialdrive.ui.components.LocalHaptics
import app.materialdrive.ui.components.MapPillItemSize
import app.materialdrive.ui.components.ModernCard
import app.materialdrive.ui.components.ReadoutShape
import app.materialdrive.ui.components.SpeedReadout
import app.materialdrive.ui.components.glassAlpha
import app.materialdrive.ui.components.glassHairline
import app.materialdrive.ui.components.knobFocus
import app.materialdrive.ui.components.readoutTone
import app.materialdrive.ui.home.MusicRow
import app.materialdrive.ui.theme.LocalSemantic
import app.materialdrive.ui.theme.LocalThemeMode
import app.materialdrive.ui.theme.ModernFilledContainer
import app.materialdrive.ui.theme.ModernFilledContent
import app.materialdrive.ui.theme.Space
import java.time.LocalTime

private const val FADE_MS = 150
private val TurnIconSize = 48.dp
private val ThenIconSize = 20.dp
private val TapCorner = 14.dp
private val ArtSize = 96.dp
private val ArtCorner = 12.dp
private val BarHeight = 4.dp
private val CardControls = ControlSizes(side = 64.dp, play = 96.dp, height = 56.dp, spacing = Space.m)

data class TurnColors(val container: Color, val content: Color)

fun turnCardColors(scheme: ColorScheme, mode: ThemeMode, imminent: Boolean): TurnColors =
    if (imminent) {
        TurnColors(ModernFilledContainer, ModernFilledContent)
    } else {
        TurnColors(scheme.surfaceContainer.copy(alpha = glassAlpha(mode)), scheme.onSurface)
    }

internal class DriveType(
    val distance: TextStyle,
    val street: TextStyle,
    val line: TextStyle,
    val times: TextStyle,
    val label: TextStyle,
    val value: TextStyle,
    val button: TextStyle,
)

@Composable
internal fun driveType(large: Boolean): DriveType {
    val t = MaterialTheme.typography
    return if (large) {
        DriveType(
            distance = t.headlineLarge,
            street = t.headlineSmall,
            line = t.bodyLarge,
            times = t.headlineSmall,
            label = t.labelLarge,
            value = t.titleLarge,
            button = t.titleMedium,
        )
    } else {
        DriveType(
            distance = t.headlineMedium,
            street = t.titleLarge,
            line = t.bodyMedium,
            times = t.titleLarge,
            label = t.labelMedium,
            value = t.titleMedium,
            button = t.labelLarge,
        )
    }
}

@Composable
internal fun TurnCard(state: GuidanceState, units: UnitSystem, type: DriveType, modifier: Modifier = Modifier) {
    val next = state.next ?: return
    val mode = LocalThemeMode.current
    val imminent = isTurnImminent(state.distanceToNextM)
    val target = turnCardColors(MaterialTheme.colorScheme, mode, imminent)
    val container by animateColorAsState(target.container, tween(FADE_MS), label = "turn-container")
    val content by animateColorAsState(target.content, tween(FADE_MS), label = "turn-content")
    val hairline = glassHairline(mode)
    Surface(
        modifier,
        shape = RoundedCornerShape(CardCorner),
        color = container,
        contentColor = content,
        shadowElevation = CardShadow,
    ) {
        Row(
            Modifier
                .drawWithContent {
                    drawContent()
                    if (!imminent) drawRect(hairline, size = Size(size.width, 1.dp.toPx()))
                }
                .padding(horizontal = Space.l, vertical = Space.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            Icon(maneuverIcon(next.type), contentDescription = null, modifier = Modifier.size(TurnIconSize))
            Column(Modifier.weight(1f)) {
                Text(shortDistance(state.distanceToNextM, units), style = type.distance, maxLines = 1)
                Text(placeName(next), style = type.street, maxLines = 1, overflow = TextOverflow.Ellipsis)
                state.then?.let { ThenRow(it, state.thenDistanceM, units, type) }
            }
        }
    }
}

private fun placeName(step: Maneuver): String = step.street?.takeIf { it.isNotBlank() } ?: step.instruction

@Composable
private fun ThenRow(then: Maneuver, distanceM: Double, units: UnitSystem, type: DriveType) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
        Text("Then", style = type.line, maxLines = 1)
        Icon(maneuverIcon(then.type), contentDescription = null, modifier = Modifier.size(ThenIconSize))
        Text(
            "${placeName(then)} · ${shortDistance(distanceM, units)}",
            style = type.line, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun NoticeCard(message: DriveMessage, onRetry: () -> Unit, type: DriveType, modifier: Modifier = Modifier) {
    ModernCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            Icon(Icons.Rounded.Warning, contentDescription = null, tint = LocalSemantic.current.warning)
            Text(noticeText(message), style = type.line, modifier = Modifier.weight(1f))
            if (message.isRetryable()) {
                DriveButton(onClick = onRetry, label = "Retry", style = DriveButtonStyle.Tonal, height = 40.dp)
            }
        }
    }
}

@Composable
internal fun SpeedBadge(ui: DriveUiState, units: UnitSystem, large: Boolean, modifier: Modifier = Modifier) {
    val mode = LocalThemeMode.current
    Surface(
        modifier, shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = glassAlpha(mode)),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = CardShadow,
    ) {
        SpeedReadout(
            if (ui.gpsLost) null else ui.speed, units, readoutTone(ui.alert), ReadoutShape.CIRCLE,
            size = if (large) 88.dp else 72.dp,
        )
    }
}

@Composable
internal fun ArrivalCard(
    ui: DriveUiState,
    units: UnitSystem,
    now: LocalTime,
    type: DriveType,
    actions: DriveActions,
    modifier: Modifier = Modifier,
) {
    val guidance = ui.guidance?.takeIf { it.next != null }
    val expanded = guidance != null && ui.panel == DrivePanel.STATS
    ModernCard(modifier) {
        ArrivalLayout(
            end = { EndButton(actions.onEnd, type) },
            music = {
                val target = if (ui.panel == DrivePanel.MUSIC) DrivePanel.COMPACT else DrivePanel.MUSIC
                MusicRow(ui.media, actions, onOpen = { actions.onPanel(target) })
            },
            top = { Summary(ui, guidance, units, now, type, expanded, actions) },
            details = { if (expanded) TripDetails(ui, guidance, units, type) },
        )
    }
}

// End and the music controls are placed first so the knob reaches them before the trip summary.
@Composable
private fun ArrivalLayout(
    end: @Composable () -> Unit,
    music: @Composable () -> Unit,
    top: @Composable () -> Unit,
    details: @Composable () -> Unit,
) {
    Layout(contents = listOf(end, music, top, details)) { (e, m, t, d), constraints ->
        val gap = Space.s.roundToPx()
        val width = constraints.maxWidth
        val loose = Constraints(maxWidth = width)
        val endP = e.firstOrNull()?.measure(loose)
        val endW = endP?.width ?: 0
        val topP = t.firstOrNull()?.measure(Constraints(maxWidth = (width - endW - gap).coerceAtLeast(0)))
        val detailsP = d.firstOrNull()?.measure(loose)
        val musicP = m.firstOrNull()?.measure(loose)
        val head = maxOf(endP?.height ?: 0, topP?.height ?: 0)
        val detailsH = detailsP?.let { it.height + gap } ?: 0
        val musicY = head + detailsH + gap
        layout(width, musicY + (musicP?.height ?: 0)) {
            endP?.placeRelative(width - endW, (head - endP.height) / 2)
            musicP?.placeRelative(0, musicY)
            topP?.placeRelative(0, (head - topP.height) / 2)
            detailsP?.placeRelative(0, head + gap)
        }
    }
}

@Composable
private fun Summary(
    ui: DriveUiState,
    guidance: GuidanceState?,
    units: UnitSystem,
    now: LocalTime,
    type: DriveType,
    expanded: Boolean,
    actions: DriveActions,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        val tap = if (guidance == null) {
            Modifier
        } else {
            Modifier.clip(RoundedCornerShape(TapCorner)).knobFocus(TapCorner)
                .clickable(onClickLabel = if (expanded) "Hide trip details" else "Show trip details") {
                    actions.onPanel(if (expanded) DrivePanel.COMPACT else DrivePanel.STATS)
                }
        }
        Column(Modifier.weight(1f).then(tap).padding(horizontal = Space.xs)) {
            if (guidance != null) {
                Text(arrivalClock(now, guidance.remainingS), style = type.times, maxLines = 1)
                Text(
                    "${minutesLeft(guidance.remainingS)} min · ${shortDistance(guidance.remainingM, units)}",
                    style = type.value, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    tripLine(ui.trip, ui.lifetimeMeters, units),
                    style = type.value,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (ui.demo) DemoTag()
    }
}

@Composable
private fun DemoTag() {
    val text = MaterialTheme.colorScheme.onSurface
    Surface(shape = CircleShape, color = Color.Transparent, contentColor = text, border = BorderStroke(1.dp, text)) {
        Text(
            "DEMO",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = Space.s, vertical = 2.dp),
        )
    }
}

@Composable
private fun EndButton(onEnd: () -> Unit, type: DriveType) {
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHaptics.current
    LaunchedEffect(interaction) {
        interaction.interactions.collect { if (it is PressInteraction.Press) haptics.tick() }
    }
    TextButton(
        onClick = onEnd,
        shape = RoundedCornerShape(TapCorner),
        colors = ButtonDefaults.textButtonColors(contentColor = LocalSemantic.current.danger),
        interactionSource = interaction,
        modifier = Modifier.heightIn(min = MapPillItemSize).knobFocus(TapCorner),
    ) {
        Text("End", style = type.button, color = LocalContentColor.current, maxLines = 1)
    }
}

@Composable
private fun TripDetails(ui: DriveUiState, guidance: GuidanceState, units: UnitSystem, type: DriveType) {
    val progress = tripProgress(ui.trip.distanceM, guidance.remainingM)
    Row(Modifier.fillMaxWidth().padding(horizontal = Space.xs), horizontalArrangement = Arrangement.SpaceBetween) {
        Detail("Progress", progress?.let { "${percentOf(it)}%" } ?: "–", type)
        Detail("Trip", "${formatTripDistance(ui.trip.distanceM, units)} · ${formatElapsed(ui.trip.elapsedMs)}", type)
        Detail("Total", formatLifetime(ui.lifetimeMeters, units), type)
    }
}

@Composable
private fun Detail(label: String, value: String, type: DriveType) {
    Column {
        Text(label, style = type.label, maxLines = 1)
        Text(value, style = type.value, maxLines = 1)
    }
}

@Composable
internal fun MusicCard(
    media: MediaState,
    actions: DriveActions,
    type: DriveType,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val empty = musicEmpty(media)
    ModernCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                if (empty == MusicEmpty.NONE) Art(media)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    val (title, subtitle) = when (empty) {
                        MusicEmpty.NONE -> (media.title ?: "") to (media.artist ?: "")
                        MusicEmpty.PLAY_SOMETHING -> "Play something" to "Nothing is playing"
                        MusicEmpty.GRANT_ACCESS -> "Music needs access" to "To show what's playing"
                    }
                    Text(title, style = type.street, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (subtitle.isNotEmpty()) {
                        Text(subtitle, style = type.line, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (empty == MusicEmpty.NONE) Progress(media)
                }
                DriveButton(
                    onClick = onClose, icon = Icons.Rounded.Close, contentDescription = "Close music",
                    style = DriveButtonStyle.Tonal, height = MapPillItemSize, width = MapPillItemSize,
                )
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                when (empty) {
                    MusicEmpty.NONE -> MediaControls(media, CardControls, actions)
                    MusicEmpty.PLAY_SOMETHING -> DriveButton(
                        onClick = actions.onPlay, icon = Icons.Rounded.PlayArrow, contentDescription = "Play",
                        height = CardControls.height, width = CardControls.play,
                    )
                    MusicEmpty.GRANT_ACCESS -> DriveButton(
                        onClick = actions.onGrantMusicAccess, label = "Grant access", style = DriveButtonStyle.Tonal,
                        height = MapPillItemSize,
                    )
                }
            }
        }
    }
}

@Composable
private fun Art(media: MediaState) {
    Box(
        Modifier.size(ArtSize)
            .clip(RoundedCornerShape(ArtCorner))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        val art = media.art
        if (art != null) {
            Image(
                art.asImageBitmap(),
                contentDescription = "Album art",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(40.dp))
        }
    }
}

@Composable
private fun Progress(media: MediaState) {
    val fraction = if (media.durationMs > 0) (media.positionMs.toFloat() / media.durationMs).coerceIn(0f, 1f) else 0f
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
    Column(verticalArrangement = Arrangement.spacedBy(Space.xs), modifier = Modifier.padding(top = Space.xs)) {
        Box(Modifier.fillMaxWidth().height(BarHeight).clip(RoundedCornerShape(BarHeight / 2)).background(track)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(MaterialTheme.colorScheme.primary))
        }
        if (media.durationMs > 0) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatElapsed(media.positionMs), style = MaterialTheme.typography.labelMedium)
                Text(formatElapsed(media.durationMs), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
