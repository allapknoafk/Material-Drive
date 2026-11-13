package app.materialdrive.ui.drive

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.materialdrive.core.map.MapSurface
import app.materialdrive.core.media.MediaState
import app.materialdrive.core.units.formatElapsed
import app.materialdrive.ui.components.DriveButton
import app.materialdrive.ui.components.DriveButtonStyle
import app.materialdrive.ui.components.WavyProgressBar
import app.materialdrive.ui.components.knobFocus
import app.materialdrive.ui.components.rememberJiggler

/** Sizes of the previous / play / next buttons (play is wider). Smaller on short screens. */
data class ControlSizes(val side: Dp, val play: Dp, val height: Dp, val spacing: Dp = 12.dp) {
    companion object {
        val Large = ControlSizes(side = 88.dp, play = 112.dp, height = 88.dp)
        val Small = ControlSizes(side = 58.dp, play = 106.dp, height = 45.dp, spacing = 16.dp)
        /** For the one-row "now playing" strip on short screens. */
        val Tiny = ControlSizes(side = 35.dp, play = 45.dp, height = 35.dp, spacing = 4.dp)
    }
}

@Composable
fun MediaControls(
    media: MediaState,
    sizes: ControlSizes,
    actions: DriveActions,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(sizes.spacing), verticalAlignment = Alignment.CenterVertically) {
        DriveButton(
            onClick = actions.onPrevious, icon = Icons.Rounded.SkipPrevious, contentDescription = "Previous",
            style = DriveButtonStyle.Tonal, height = sizes.height, width = sizes.side, enabled = media.hasAccess,
        )
        DriveButton(
            onClick = if (media.isPlaying) actions.onPause else actions.onPlay,
            icon = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (media.isPlaying) "Pause" else "Play",
            style = DriveButtonStyle.Filled, height = sizes.height, width = sizes.play, enabled = media.hasAccess,
        )
        DriveButton(
            onClick = actions.onNext, icon = Icons.Rounded.SkipNext, contentDescription = "Next",
            style = DriveButtonStyle.Tonal, height = sizes.height, width = sizes.side, enabled = media.hasAccess,
        )
    }
}

/** Compact-mode music card: tap to open the full player. */
@Composable
fun NowPlayingCard(media: MediaState, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val jiggler = rememberJiggler()
    Card(
        onClick = onOpen,
        interactionSource = jiggler.source,
        modifier = jiggler.modifier.then(modifier).fillMaxWidth().knobFocus(20.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(28.dp))
            TrackText(media, Modifier.weight(1f))
        }
    }
}

/** One row for short screens: the track on the left, the three buttons on the right. Tap the track to open the player. */
@Composable
fun NowPlayingStrip(media: MediaState, actions: DriveActions, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val jiggler = rememberJiggler()
    Card(
        onClick = onOpen,
        interactionSource = jiggler.source,
        modifier = jiggler.modifier.then(modifier).fillMaxWidth().knobFocus(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Row(
            Modifier.padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(22.dp))
            TrackText(media, Modifier.weight(1f), small = true)
            MediaControls(media, ControlSizes.Tiny, actions)
        }
    }
}

@Composable
private fun TrackText(media: MediaState, modifier: Modifier = Modifier, small: Boolean = false) {
    Column(modifier) {
        Text(
            media.title ?: "Now playing",
            style = if (small) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Text(
            subtitle(media),
            style = if (small) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun subtitle(media: MediaState) = when {
    !media.hasAccess -> "Grant access in Settings"
    media.title == null -> "Connect a music app"
    else -> media.artist ?: ""
}

/**
 * Half map, half player; the speed, trip and miles area is hidden while this is open.
 * On [compact] (short) screens the album art becomes a small thumbnail beside the title so the
 * title, progress and controls all fit without squashing.
 */
@Composable
fun MusicPanel(
    state: DriveUiState,
    sizes: ControlSizes,
    compact: Boolean,
    animated: Boolean,
    actions: DriveActions,
    modifier: Modifier = Modifier,
) {
    val media = state.media
    // Half and half, with the same gap as the directions / progress card row above (see DriveScreen).
    Row(modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(paneGap(compact, music = true))) {
        MapSurface(
            position = state.position, bearingDeg = state.bearingDeg, route = state.route, zoom = state.zoom,
            headingUp = state.headingUp, tilted = state.tilted,
            modifier = Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(24.dp)),
        )
        Column(
            Modifier.weight(1f).fillMaxSize(),
            verticalArrangement = if (compact) Arrangement.SpaceBetween else Arrangement.spacedBy(12.dp),
        ) {
            if (compact) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Art(media, Modifier.size(160.dp))
                    Column(Modifier.weight(1f)) { Titles(media, compact = true) }
                }
            } else {
                Titles(media, compact = false)
            }
            Progress(media, animated, compact)
            if (!compact) Art(media, Modifier.weight(1f).fillMaxWidth())
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (media.hasAccess) {
                    MediaControls(media, sizes, actions)
                } else {
                    DriveButton(onClick = actions.onGrantMusicAccess, label = "Grant music access", style = DriveButtonStyle.Tonal)
                }
            }
        }
    }
}

@Composable
private fun Titles(media: MediaState, compact: Boolean) {
    Text(
        media.title ?: "Nothing playing",
        style = if (compact) MaterialTheme.typography.headlineMedium.copy(fontSize = 21.sp) else MaterialTheme.typography.headlineMedium,
        maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
    Text(
        if (media.title == null) subtitle(media) else media.artist ?: "",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun Progress(media: MediaState, animated: Boolean, compact: Boolean) {
    Column {
        // The same squiggly line as the drive progress card, in the second accent.
        WavyProgressBar(
            progress = if (media.durationMs > 0) (media.positionMs.toFloat() / media.durationMs).coerceIn(0f, 1f) else 0f,
            animated = animated,
            color = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.fillMaxWidth().height(if (compact) 16.dp else 20.dp),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatElapsed(media.positionMs), style = MaterialTheme.typography.labelMedium)
            Text(formatElapsed(media.durationMs), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun Art(media: MediaState, modifier: Modifier) {
    Card(
        modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val art = media.art
            if (art != null) {
                Image(
                    bitmap = art.asImageBitmap(), contentDescription = "Album art",
                    contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    Icons.Rounded.MusicNote, contentDescription = null,
                    modifier = Modifier.fillMaxSize(0.45f),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
