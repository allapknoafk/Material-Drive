package app.materialdrive.core.demo

import app.materialdrive.core.media.MediaController
import app.materialdrive.core.media.MediaState
import app.materialdrive.core.media.mapPlayback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DemoMedia(scope: CoroutineScope) : MediaController {
    private class Track(val title: String, val artist: String, val durationMs: Long)

    private val tracks = listOf(
        Track("Coastal Run", "The Demo Band", 214_000),
        Track("Golden Hour Drive", "Mile Marker", 187_000),
        Track("Pacific Haze", "Fog Line", 241_000),
    )
    private var index = 0

    private val _state = MutableStateFlow(snapshot(positionMs = 42_000, playing = true))
    override val state: StateFlow<MediaState> = _state.asStateFlow()

    init {
        scope.launch {
            while (true) {
                delay(1_000)
                tick()
            }
        }
    }

    private fun snapshot(positionMs: Long, playing: Boolean): MediaState {
        val t = tracks[index]
        return mapPlayback(t.title, t.artist, playing, positionMs, t.durationMs, hasAccess = true)
    }

    private fun tick() {
        val s = _state.value
        if (!s.isPlaying) return
        val next = s.positionMs + 1_000
        if (next >= s.durationMs) {
            index = (index + 1) % tracks.size
            _state.value = snapshot(0, playing = true)
        } else {
            _state.value = s.copy(positionMs = next)
        }
    }

    override fun play() { _state.value = _state.value.copy(isPlaying = true) }

    override fun pause() { _state.value = _state.value.copy(isPlaying = false) }

    override fun next() {
        index = (index + 1) % tracks.size
        _state.value = snapshot(0, _state.value.isPlaying)
    }

    override fun previous() {
        if (_state.value.positionMs > 3_000) {
            _state.value = snapshot(0, _state.value.isPlaying)
        } else {
            index = (index - 1 + tracks.size) % tracks.size
            _state.value = snapshot(0, _state.value.isPlaying)
        }
    }

    companion object {
        const val TRACK_COUNT = 3
    }
}
