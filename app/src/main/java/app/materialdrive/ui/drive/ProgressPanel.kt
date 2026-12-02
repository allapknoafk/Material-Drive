package app.materialdrive.ui.drive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.materialdrive.core.units.UnitSystem
import app.materialdrive.core.units.formatElapsed
import app.materialdrive.core.units.formatLifetime
import app.materialdrive.core.units.formatTripDistance
import app.materialdrive.core.units.shortDistance
import app.materialdrive.core.units.speedLabel
import app.materialdrive.ui.components.ClockCookie
import app.materialdrive.ui.components.LocalHaptics
import app.materialdrive.ui.components.OdometerText
import app.materialdrive.ui.components.ProgressRing
import app.materialdrive.ui.theme.Space
import java.text.DateFormat
import java.util.Date
import kotlin.math.ceil

@Composable
fun ProgressPanel(
    ui: DriveUiState,
    units: UnitSystem,
    animated: Boolean,
    full: Boolean,
    modifier: Modifier = Modifier,
) {
    val guidance = ui.guidance
    val progress = tripProgress(ui.trip.distanceM, guidance?.remainingM)
    val color = progressColor(progress ?: 0f, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.primary)

    val pulse = rememberMilestonePulse(progress)

    val stats = buildList {
        if (guidance != null) {
            val minutes = ceil(guidance.remainingS / 60.0).toInt()
            add(StatItem("Remaining", "${shortDistance(guidance.remainingM, units)} · $minutes min"))
            val arrival = Date(System.currentTimeMillis() + (guidance.remainingS * 1000).toLong())
            val eta = DateFormat.getTimeInstance(DateFormat.SHORT).format(arrival)
            add(StatItem("Arriving at", eta))
        }
        val trip = "${formatTripDistance(ui.trip.distanceM, units)} · ${formatElapsed(ui.trip.elapsedMs)}"
        add(StatItem("Drive stats", trip))
        if (full) {
            val speed = if (ui.gpsLost) "–" else "${ui.speed ?: "–"} ${speedLabel(units)}"
            add(StatItem("Speed", speed, speedAlertColor(ui.alert) ?: Color.Unspecified))
            add(StatItem("Drive", formatLifetime(ui.lifetimeMeters, units)))
        }
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        // Upright panes are too narrow for the ring beside the figures, so they go under it.
        val stacked = maxHeight > maxWidth
        val clockSize = if (full && !stacked && maxWidth >= 600.dp) 150.dp else 0.dp
        val usable = if (clockSize > 0.dp) maxWidth - clockSize - Space.l else maxWidth
        val maxRing = if (full) 360.dp else 300.dp
        val sideRing = minOf(maxHeight, usable * 0.5f).coerceAtMost(maxRing)
        val density = LocalDensity.current
        val ringView = @Composable { ring: Dp ->
            val numberSize = with(density) { (ring * 0.3f).toSp() }
            ProgressRing(progress ?: 0f, animated, ring, pulse = pulse, color = color) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (progress != null) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            OdometerText(
                                percentOf(progress),
                                animated,
                                style = MaterialTheme.typography.displayLarge.copy(fontSize = numberSize),
                            )
                            Text("%", style = MaterialTheme.typography.headlineMedium, color = color)
                        }
                        Text(
                            "of the way",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            formatTripDistance(ui.trip.distanceM, units),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = numberSize * 0.6f,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Text(
                            "free drive",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        if (stacked) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Space.l)) {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    ringView(minOf(maxWidth, maxHeight).coerceAtMost(maxRing))
                }
                stats.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.l)) {
                        pair.forEach { ProgressStat(it, full, Modifier.weight(1f)) }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            Row(
                Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(Space.l),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { ringView(sideRing) }
                Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.SpaceEvenly) {
                    stats.forEach { ProgressStat(it, full) }
                }
                if (clockSize > 0.dp) ClockCookie(rememberClockText(), Modifier.size(clockSize))
            }
        }
    }
}

private class StatItem(val label: String, val value: String, val color: Color = Color.Unspecified)

@Composable
private fun ProgressStat(item: StatItem, large: Boolean, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            item.label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val valueStyle = with(MaterialTheme.typography) { if (large) headlineSmall else titleLarge }
        Text(
            item.value,
            style = valueStyle.copy(fontWeight = FontWeight.Bold),
            color = item.color,
        )
    }
}

@Composable
internal fun rememberMilestonePulse(progress: Float?): Int {
    val haptics = LocalHaptics.current
    var pulse by remember { mutableIntStateOf(0) }
    var last by remember { mutableFloatStateOf(progress ?: 0f) }
    var reached by remember { mutableIntStateOf(0) }
    LaunchedEffect(progress) {
        val now = progress ?: 0f
        val m = milestoneCrossed(last, now)
        if (m != null && m > reached) {
            reached = m
            pulse++
            haptics.click()
        }
        last = now
    }
    return pulse
}
