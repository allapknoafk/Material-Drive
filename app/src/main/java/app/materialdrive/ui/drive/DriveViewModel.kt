package app.materialdrive.ui.drive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.materialdrive.core.location.LocationSource
import app.materialdrive.core.map.adjustZoom
import app.materialdrive.core.map.nextHeading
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Holds everything about a drive: location in, trip and guidance state out. The UI only observes [ui]
 * and calls the functions below; it never talks to the services.
 */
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

    init {
        viewModelScope.launch { settings.settings.collect { current = it } }
        viewModelScope.launch { media.state.collect { m -> _ui.update { it.copy(media = m) } } }
    }

    /** True while a drive is in progress (false again after the process was killed and restored). */
    val isRunning: Boolean get() = driveJob?.isActive == true

    /** Begin a drive. With no [destination] it just shows speed, trip and miles. */
    fun start(destination: Place?) {
        if (driveJob?.isActive == true) return
        this.destination = destination
        engine = null
        arrivedSpoken = false
        routeRequested = false
        lastFix = null
        lastSnapshot = TripSnapshot(0.0, 0, null)
        tracker.reset()
        _ui.update { DriveUiState(destination = destination, message = DriveMessage.NO_FIX, media = it.media) }
        quietSeconds = 0
        quietJob?.cancel()
        quietJob = viewModelScope.launch {
            while (true) {
                delay(1_000)
                quietSeconds++
                if (quietSeconds >= GPS_QUIET_LIMIT_S && _ui.value.hasFix && !_ui.value.gpsLost) {
                    _ui.update { it.copy(gpsLost = true) }
                }
            }
        }
        driveJob = viewModelScope.launch {
            // Read the saved settings now, so the first fixes already use the right units, speed alert and demo mode.
            current = settings.settings.first().also { s -> _ui.update { it.copy(demo = s.demo) } }
            lifetimeAtStart = tripStore.lifetimeMeters.first()
            autosaver = autosave(tripStore, { lastSnapshot }, autosaveEveryMs)
            try {
                location.fixes().collect { onFix(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                _ui.update { it.copy(message = DriveMessage.NO_LOCATION_PERMISSION) }
            } catch (e: Exception) {
                // e.g. a device (many car boxes) with no GPS provider
                _ui.update { it.copy(message = DriveMessage.NO_GPS) }
            }
        }
    }

    /** Stop the drive, credit the miles and save the trip. */
    fun endDrive() {
        val job = driveJob ?: return
        driveJob = null
        quietJob?.cancel()
        routeJob?.cancel()
        job.cancel()
        viewModelScope.launch {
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

    fun zoomIn() = _ui.update { it.copy(zoom = adjustZoom(it.zoom, +1.0)) }
    fun zoomOut() = _ui.update { it.copy(zoom = adjustZoom(it.zoom, -1.0)) }
    fun toggleHeadingUp() = _ui.update { it.copy(headingUp = !it.headingUp) }
    fun toggleTilt() = _ui.update { it.copy(tilted = !it.tilted) }

    /** Ask for the route again after a failure. */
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
                    val guidance = lastFix?.let { newEngine.onFix(it) }
                    // The route can arrive after the car is already close to a turn: don't swallow that announcement.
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
        val ROUTE_MESSAGES = setOf(
            DriveMessage.NO_KEY, DriveMessage.BAD_KEY, DriveMessage.RATE_LIMITED,
            DriveMessage.NO_ROUTE, DriveMessage.NO_INTERNET,
        )
    }
}
