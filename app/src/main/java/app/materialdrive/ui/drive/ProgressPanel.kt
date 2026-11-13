package app.materialdrive.ui.drive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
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
import java.text.DateFormat
import java.util.Date
import kotlin.math.ceil

/**
 * How far along the drive is: a wavy ring that fills with progress, the percentage in the middle, and the trip
 * numbers on the right. With [full] set (the full-screen mode) it also shows speed and lifetime miles.
 * Without a route it shows the trip so far instead of a percentage.
 */
@Composable
fun ProgressPanel(ui: DriveUiState, units: UnitSystem, animated: Boolean, full: Boolean, modifier: Modifier = Modifier) {
    val guidance = ui.guidance
    val progress = tripProgress(ui.trip.distanceM, guidance?.remainingM)
    val colour = progressColor(progress ?: 0f, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.primary)

    val pulse = rememberMilestonePulse(progress)

    BoxWithConstraints(modifier.fillMaxSize()) {
        // Full screen on a wide display: a clock in a cookie shape sits on the right.
        val clockSize = if (full && maxWidth >= 600.dp) 150.dp else 0.dp
        val usable = if (clockSize > 0.dp) maxWidth - clockSize - 16.dp else maxWidth
        val ring = minOf(maxHeight, usable * 0.5f).coerceAtMost(if (full) 360.dp else 300.dp)
        val numberSize = with(LocalDensity.current) { (ring * 0.3f).toSp() }
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                ProgressRing(progress ?: 0f, animated, ring, pulse = pulse, color = colour) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (progress != null) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                OdometerText(percentOf(progress), animated, style = MaterialTheme.typography.displayLarge.copy(fontSize = numberSize))
                                Text("%", style = MaterialTheme.typography.headlineMedium, color = colour)
                            }
                            Text("of the way", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Text(
                                formatTripDistance(ui.trip.distanceM, units),
                                style = MaterialTheme.typography.displayLarge.copy(fontSize = numberSize * 0.6f, fontWeight = FontWeight.Bold),
                            )
                            Text("free drive", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.SpaceEvenly) {
                if (guidance != null) {
                    val minutes = ceil(guidance.remainingS / 60.0).toInt()
                    ProgressStat("Remaining", "${shortDistance(guidance.remainingM, units)} · $minutes min", full)
                    val eta = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(System.currentTimeMillis() + (guidance.remainingS * 1000).toLong()))
                    ProgressStat("Arriving at", eta, full)
                }
                ProgressStat("Drive stats","${formatTripDistance(ui.trip.distanceM, units)} · ${formatElapsed(ui.trip.elapsedMs)}", full)
                if (full) {
                    ProgressStat(
                        "Speed", if (ui.gpsLost) "–" else "${ui.speed ?: "–"} ${speedLabel(units)}", true,
                        color = speedAlertColor(ui.alert) ?: Color.Unspecified,
                    )
                    ProgressStat("Drive", formatLifetime(ui.lifetimeMeters, units), true)
                }
            }
            if (clockSize > 0.dp) ClockCookie(rememberClockText(), Modifier.size(clockSize))
        }
    }
}

@Composable
private fun ProgressStat(label: String, value: String, large: Boolean, color: Color = Color.Unspecified) {
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = (if (large) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge).copy(fontWeight = FontWeight.Bold),
            color = color,
        )
    }
}

/**
 * Counts up each time a quarter of the way (25, 50, 75, 100 percent) is first reached, with a click, so a view can
 * give a small bounce. Each quarter counts once, even if a detour dips the figure and it climbs back over.
 */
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
