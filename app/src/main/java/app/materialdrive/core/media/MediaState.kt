package app.materialdrive.core.media

import android.graphics.Bitmap

data class MediaState(
    val title: String?,
    val artist: String?,
    val art: Bitmap?,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val hasAccess: Boolean,
)

/**
 * Builds the UI state from raw session values. Without notification access nothing about the music
 * is shown. Blank text becomes null, an unknown length becomes 0, and position stays within 0..length.
 */
fun mapPlayback(
    title: String?,
    artist: String?,
    playing: Boolean,
    positionMs: Long,
    durationMs: Long,
    hasAccess: Boolean,
    art: Bitmap? = null,
): MediaState {
    if (!hasAccess) return MediaState(null, null, null, false, 0, 0, hasAccess = false)
    val duration = durationMs.coerceAtLeast(0)
    val position = positionMs.coerceAtLeast(0).let { if (duration > 0) it.coerceAtMost(duration) else it }
    return MediaState(
        title = title?.takeIf { it.isNotBlank() },
        artist = artist?.takeIf { it.isNotBlank() },
        art = art,
        isPlaying = playing,
        positionMs = position,
        durationMs = duration,
        hasAccess = true,
    )
}
