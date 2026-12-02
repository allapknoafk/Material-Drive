package app.materialdrive.ui.drive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.materialdrive.core.location.LocationSource
import app.materialdrive.core.map.adjustZoom
import app.materialdrive.core.map.nextHeading
import app.materialdrive.core.map.shouldFollow
import app.materialdrive.core.media.MediaController
import app.materialdrive.core.nav.ARRIVED_TEXT
import app.materialdrive.core.nav.GuidanceEngine
import app.materialdrive.core.nav.GuidanceState
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.Place
import app.materialdrive.core.nav.RerouteGate
import app.materialdrive.core.nav.RouteFailure
import app.materialdrive.core.nav.RouteResult
import app.materialdrive.core.nav.RoutingClient
import app.materialdrive.core.nav.Voice
import app.materialdrive.core.nav.promptText
import app.materialdrive.core.settings.Settings
import app.materialdrive.core.settings.SettingsStore
import app.materialdrive.core.trip.Autosave
import app.materialdrive.core.trip.LocationFix
import app.materialdrive.core.trip.TripSnapshot
import app.materialdrive.core.trip.TripStore
import app.materialdrive.core.trip.TripTracker
import app.materialdrive.core.trip.autosave
import app.materialdrive.core.units.mpsToSpeed
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DriveViewModel(
    private val location: LocationSource,
    private val tracker: TripTracker,
    private val tripStore: TripStore,
    private val routing: RoutingClient,
    private val voice: Voice,
    private val media: MediaController,
    private val settings: SettingsStore,
    private val gate: RerouteGate,
    private val autosaveEveryMs: Long = 30_000,
    private val now: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val _ui = MutableStateFlow(DriveUiState())
    val ui: StateFlow<DriveUiState> = _ui.asStateFlow()

    private var current = Settings()
    private var driveJob: Job? = null
    private var routeJob: Job? = null
    private var autosaver: Autosave? = null
    private var engine: GuidanceEngine? = null
    private var destination: Place? = null
    private var lifetimeAtStart = 0.0
    private var lastFix: LocationFix? = null
    private var lastSnapshot = TripSnapshot(0.0, 0, null)
    private var routeRequested = false
    private var arrivedSpoken = false
    private var quietJob: Job? = null
    private var quietSeconds = 0
    private var lastGesture: Long? = null
    private var lastSavedAtMs: Long? = null
    private var demoDrive = false

    init {
        viewModelScope.launch { settings.settings.collect { current = it } }
        viewModelScope.launch { media.state.collect { m -> _ui.update { it.copy(media = m) } } }
    }

    val isRunning: Boolean get() = driveJob?.isActive == true

    fun start(destination: Place?) {
        if (driveJob?.isActive == true) return
        this.destination = destination
        engine = null
        arrivedSpoken = false
        routeRequested = false
        lastFix = null
        lastSavedAtMs = null
        lastSnapshot = TripSnapshot(0.0, 0, null)
        tracker.reset()
        _ui.update { DriveUiState(destination = destination, message = DriveMessage.NO_FIX, media = it.media) }
        quietSeconds = 0
        lastGesture = null
        quietJob?.cancel()
        quietJob = viewModelScope.launch {
            while (true) {
                delay(1_000)
                quietSeconds++
                if (quietSeconds >= GPS_QUIET_LIMIT_S && _ui.value.hasFix && !_ui.value.gpsLost) {
                    _ui.update { it.copy(gpsLost = true) }
                }
                if (!_ui.value.following && shouldFollow(lastGesture, now())) {
                    lastGesture = null
                    _ui.update { it.copy(following = true) }
                }
            }
        }
        driveJob = viewModelScope.launch {
            current = settings.settings.first().also { s ->
                demoDrive = s.demo
                _ui.update { it.copy(demo = s.demo) }
            }
            lifetimeAtStart = tripStore.lifetimeMeters.first()
            _ui.update { it.copy(lifetimeMeters = lifetimeAtStart) }
            autosaver = autosave(tripStore, { lastSnapshot }, autosaveEveryMs)
            try {
                location.fixes().collect { onFix(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                _ui.update { it.copy(message = DriveMessage.NO_LOCATION_PERMISSION) }
            } catch (e: Exception) {
                _ui.update { it.copy(message = DriveMessage.NO_GPS) }
            }
        }
    }

    fun endDrive() {
        val job = driveJob ?: return
        driveJob = null
        quietJob?.cancel()
        routeJob?.cancel()
        job.cancel()
        viewModelScope.launch {
            lastFix?.takeUnless { demoDrive }?.let { tripStore.saveLastPosition(LatLon(it.lat, it.lon)) }
            autosaver?.flush()
            autosaver?.cancel()
            autosaver = null
            tracker.reset()
            engine = null
            destination = null
            lastFix = null
            _ui.update { DriveUiState(media = it.media) }
        }
    }

    fun setPanel(panel: DrivePanel) = _ui.update { it.copy(panel = panel) }

    fun zoomIn() = resumeFollowing { it.copy(zoom = adjustZoom(it.zoom, +1.0)) }
    fun zoomOut() = resumeFollowing { it.copy(zoom = adjustZoom(it.zoom, -1.0)) }
    fun toggleHeadingUp() = resumeFollowing { it.copy(headingUp = !it.headingUp) }
    fun toggleTilt() = resumeFollowing { it.copy(tilted = !it.tilted) }

    // The camera only moves while following, so a map button has to resume it to take effect.
    private fun resumeFollowing(change: (DriveUiState) -> DriveUiState) {
        lastGesture = null
        _ui.update { change(it).copy(following = true) }
    }

    fun onUserPan() {
        lastGesture = now()
        _ui.update { it.copy(following = false) }
    }

    fun recenter() {
        lastGesture = null
        _ui.update { it.copy(following = true) }
    }

    fun changeDestination(place: Place) {
        destination = place
        engine = null
        arrivedSpoken = false
        routeJob?.cancel()
        _ui.update { it.copy(destination = place, route = null, guidance = null, message = if (it.message in ROUTE_MESSAGES) null else it.message) }
        val fix = lastFix
        if (fix != null) {
            routeRequested = true
            requestRoute(LatLon(fix.lat, fix.lon), place)
        } else {
            routeRequested = false
        }
    }

    fun retryRoute() {
        val dest = destination ?: return
        val from = _ui.value.position ?: return
        requestRoute(from, dest)
    }

    fun play() = media.play()
    fun pause() = media.pause()
    fun next() = media.next()
    fun previous() = media.previous()

    override fun onCleared() {
        voice.shutdown()
    }

    private fun onFix(fix: LocationFix) {
        lastFix = fix
        val snapshot = tracker.onFix(fix)
        lastSnapshot = snapshot
        val position = LatLon(fix.lat, fix.lon)
        val guidance = engine?.onFix(fix)?.also { handleGuidance(it, position) }
        quietSeconds = 0
        val savedAt = lastSavedAtMs
        // The scripted demo route must not replace the real last position.
        if (!demoDrive && (savedAt == null || fix.timeMs - savedAt >= POSITION_SAVE_EVERY_MS)) {
            lastSavedAtMs = fix.timeMs
            viewModelScope.launch { tripStore.saveLastPosition(position) }
        }
        val speed = mpsToSpeed(fix.speedMps, current.units)
        _ui.update {
            it.copy(
                speed = speed,
                overSpeed = speedOver(it.overSpeed, speed, current.speedAlert),
                dangerSpeed = speedDanger(it.dangerSpeed, speed, current.speedAlert, current.units),
                gpsLost = false,
                trip = snapshot,
                lifetimeMeters = lifetimeAtStart + snapshot.distanceM,
                position = position,
                bearingDeg = nextHeading(it.bearingDeg, fix.speedMps, fix.bearingDeg),
                hasFix = true,
                guidance = guidance ?: it.guidance,
                message = if (it.message == DriveMessage.NO_FIX) null else it.message,
            )
        }
        val dest = destination
        if (dest != null && !routeRequested) {
            routeRequested = true
            requestRoute(position, dest)
        }
    }

    private fun handleGuidance(state: GuidanceState, position: LatLon) {
        if (current.voice) {
            promptText(state, current.units)?.let { voice.speak(it) }
            if (state.arrived && !arrivedSpoken) {
                arrivedSpoken = true
                voice.speak(ARRIVED_TEXT)
            }
        }
        val dest = destination
        if (state.offRoute && dest != null && routeJob?.isActive != true && gate.tryAcquire()) {
            requestRoute(position, dest)
        }
    }

    private fun requestRoute(from: LatLon, to: Place) {
        routeJob?.cancel()
        routeJob = viewModelScope.launch {
            when (val result = routing.route(from, to.at)) {
                is RouteResult.Ok -> {
                    val newEngine = GuidanceEngine(result.route)
                    engine = newEngine
                    // The route can arrive when a turn is already close. Run guidance now so it is still announced.
                    val guidance = lastFix?.let { newEngine.onFix(it) }
                    if (guidance != null) handleGuidance(guidance, from)
                    _ui.update {
                        it.copy(
                            route = result.route,
                            guidance = guidance ?: it.guidance,
                            message = if (it.message in ROUTE_MESSAGES) null else it.message,
                        )
                    }
                }
                is RouteResult.Failure -> _ui.update { it.copy(message = result.reason.toMessage()) }
            }
        }
    }

    private fun RouteFailure.toMessage() = when (this) {
        RouteFailure.NO_KEY -> DriveMessage.NO_KEY
        RouteFailure.BAD_KEY -> DriveMessage.BAD_KEY
        RouteFailure.RATE_LIMITED -> DriveMessage.RATE_LIMITED
        RouteFailure.NETWORK -> DriveMessage.NO_INTERNET
        RouteFailure.NO_ROUTE, RouteFailure.OTHER -> DriveMessage.NO_ROUTE
    }

    private companion object {
        const val POSITION_SAVE_EVERY_MS = 30_000L
        val ROUTE_MESSAGES = setOf(
            DriveMessage.NO_KEY, DriveMessage.BAD_KEY, DriveMessage.RATE_LIMITED,
            DriveMessage.NO_ROUTE, DriveMessage.NO_INTERNET,
        )
    }
}
