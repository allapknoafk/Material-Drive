package app.materialdrive.core.location

import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.trip.LocationFix
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn

// One GPS request for the whole app, kept alive briefly between screens so the fix is not lost.
class SharedLocationSource(
    private val upstream: LocationSource,
    scope: CoroutineScope,
    stopTimeoutMs: Long = 15_000,
) : LocationSource {

    private val shared: Flow<Result<LocationFix>> = upstream.fixes()
        .map { Result.success(it) }
        .catch { emit(Result.failure(it)) }
        .shareIn(scope, SharingStarted.WhileSubscribed(stopTimeoutMs), replay = 0)

    override fun fixes(): Flow<LocationFix> = shared.map { it.getOrThrow() }

    override fun lastKnown(): LatLon? = upstream.lastKnown()
}
