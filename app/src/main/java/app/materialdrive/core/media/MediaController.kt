package app.materialdrive.core.media

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController as PlatformController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

interface MediaController {
    val state: StateFlow<MediaState>
    fun play()
    fun pause()
    fun next()
    fun previous()
}

fun hasNotificationAccess(context: Context): Boolean =
    NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

fun openNotificationAccessSettings(context: Context) {
    val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

enum class MediaCommand { PLAY, PAUSE, NEXT, PREVIOUS }

// Some players (Qobuz) ignore transport controls but always obey media keys.
fun mediaKeyCode(command: MediaCommand): Int = when (command) {
    MediaCommand.PLAY -> KeyEvent.KEYCODE_MEDIA_PLAY
    MediaCommand.PAUSE -> KeyEvent.KEYCODE_MEDIA_PAUSE
    MediaCommand.NEXT -> KeyEvent.KEYCODE_MEDIA_NEXT
    MediaCommand.PREVIOUS -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
}

class SessionMediaController(context: Context) : MediaController {
    private val appContext = context.applicationContext
    private val manager = appContext.getSystemService(MediaSessionManager::class.java)
    private val audio = appContext.getSystemService(AudioManager::class.java)
    private val component = ComponentName(appContext, MediaListenerService::class.java)

    private val _state = MutableStateFlow(mapPlayback(null, null, false, 0, 0, hasAccess = false))
    override val state: StateFlow<MediaState> = _state.asStateFlow()

    private var scope: CoroutineScope? = null
    private var active: PlatformController? = null

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { sessions ->
        attach(sessions?.firstOrNull())
    }

    private val callback = object : PlatformController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onSessionDestroyed() = attach(null)
    }

    fun start() {
        stop()
        if (!hasNotificationAccess(appContext)) {
            _state.value = mapPlayback(null, null, false, 0, 0, hasAccess = false)
            return
        }
        val newScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope = newScope
        try {
            manager.addOnActiveSessionsChangedListener(sessionsListener, component)
            attach(manager.getActiveSessions(component).firstOrNull())
        } catch (e: SecurityException) {
            _state.value = mapPlayback(null, null, false, 0, 0, hasAccess = false)
            return
        }
        newScope.launch {
            while (true) {
                delay(1000)
                if (_state.value.isPlaying) publish()
            }
        }
    }

    fun stop() {
        scope?.cancel()
        scope = null
        runCatching { manager.removeOnActiveSessionsChangedListener(sessionsListener) }
        active?.unregisterCallback(callback)
        active = null
    }

    private fun attach(controller: PlatformController?) {
        active?.unregisterCallback(callback)
        active = controller
        controller?.registerCallback(callback)
        publish()
    }

    private fun publish() {
        val c = active
        if (c == null) {
            _state.value = mapPlayback(null, null, false, 0, 0, hasAccess = true)
            return
        }
        val meta = c.metadata
        val ps = c.playbackState
        val playing = ps?.state == PlaybackState.STATE_PLAYING
        var position = ps?.position ?: 0L
        if (position < 0) position = 0
        if (playing && ps != null) {
            position += ((SystemClock.elapsedRealtime() - ps.lastPositionUpdateTime) * ps.playbackSpeed).toLong()
        }
        _state.value = mapPlayback(
            title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE),
            artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST),
            playing = playing,
            positionMs = position,
            durationMs = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
            hasAccess = true,
            art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON),
        )
    }

    override fun play() = send(MediaCommand.PLAY)
    override fun pause() = send(MediaCommand.PAUSE)
    override fun next() = send(MediaCommand.NEXT)
    override fun previous() = send(MediaCommand.PREVIOUS)

    private fun send(command: MediaCommand) {
        val code = mediaKeyCode(command)
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }
}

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
