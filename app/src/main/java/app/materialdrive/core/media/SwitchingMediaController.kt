package app.materialdrive.core.media

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Shows and controls the Demo drive's pretend player while [isDemo] is true, and the real music app otherwise. */
class SwitchingMediaController(
    private val real: MediaController,
    private val demo: MediaController,
    private val isDemo: StateFlow<Boolean>,
    scope: CoroutineScope,
) : MediaController {
    override val state: StateFlow<MediaState> =
        combine(real.state, demo.state, isDemo) { r, d, demoOn -> if (demoOn) d else r }
            .stateIn(scope, SharingStarted.Eagerly, if (isDemo.value) demo.state.value else real.state.value)

    private fun target() = if (isDemo.value) demo else real

    override fun play() = target().play()
    override fun pause() = target().pause()
    override fun next() = target().next()
    override fun previous() = target().previous()
}
