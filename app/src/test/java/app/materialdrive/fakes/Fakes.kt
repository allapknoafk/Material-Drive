package app.materialdrive.fakes

import app.materialdrive.core.media.MediaController
import app.materialdrive.core.media.MediaState
import app.materialdrive.core.media.mapPlayback
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.RouteResult
import app.materialdrive.core.nav.RoutingClient
import app.materialdrive.core.nav.Voice
import app.materialdrive.core.settings.Settings
import app.materialdrive.core.settings.SettingsStore
import app.materialdrive.core.trip.TripSnapshot
import app.materialdrive.core.trip.TripStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakeRoutingClient(var result: RouteResult) : RoutingClient {
    val requests = mutableListOf<Pair<LatLon, LatLon>>()
    val calls get() = requests.size
    override suspend fun route(from: LatLon, to: LatLon): RouteResult {
        requests += from to to
        return result
    }
}

class FakeVoice : Voice {
    val spoken = mutableListOf<String>()
    override fun speak(text: String) { spoken += text }
    override fun shutdown() = Unit
}

class FakeMedia : MediaController {
    override val state: MutableStateFlow<MediaState> =
        MutableStateFlow(mapPlayback(null, null, false, 0, 0, hasAccess = true))
    val commands = mutableListOf<String>()
    override fun play() { commands += "play" }
    override fun pause() { commands += "pause" }
    override fun next() { commands += "next" }
    override fun previous() { commands += "previous" }
}

class FakeTripStore : TripStore {
    val lifetime = MutableStateFlow(0.0)
    override val lifetimeMeters: Flow<Double> = lifetime
    val last = MutableStateFlow<TripSnapshot?>(null)
    override val lastTrip: Flow<TripSnapshot?> = last
    override suspend fun addMeters(meters: Double) { if (meters > 0) lifetime.value += meters }
    override suspend fun saveLastTrip(trip: TripSnapshot) { last.value = trip }
    private val pos = MutableStateFlow<LatLon?>(null)
    var lastPos: LatLon?
        get() = pos.value
        set(value) { pos.value = value }
    var positionSaves = 0
        private set
    override val lastPosition: Flow<LatLon?> = pos
    override suspend fun saveLastPosition(at: LatLon) { pos.value = at; positionSaves++ }
}

class FakeSettingsStore(initial: Settings = Settings()) : SettingsStore {
    val flow = MutableStateFlow(initial)
    override val settings: StateFlow<Settings> = flow
    override suspend fun update(transform: (Settings) -> Settings) { flow.value = transform(flow.value) }
}
