package app.materialdrive.core.location

import app.materialdrive.core.trip.LocationFix
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn

/**
 * One GPS request for the whole app. Without this, every screen opens its own request, and switching
 * screens leaves a moment with no listener: Android stops the GPS and the next one has to find satellites
 * again. Here the request stays alive for [stopTimeoutMs] after the last listener leaves.
 * Errors (no permission, no GPS provider) are delivered to each collector, not thrown into [scope].
 */
class SharedLocationSource(
    upstream: LocationSource,
    scope: CoroutineScope,
    stopTimeoutMs: Long = 15_000,
) : LocationSource {

    private val shared: Flow<Result<LocationFix>> = upstream.fixes()
        .map { Result.success(it) }
        .catch { emit(Result.failure(it)) }
        .shareIn(scope, SharingStarted.WhileSubscribed(stopTimeoutMs), replay = 0)

    override fun fixes(): Flow<LocationFix> = shared.map { it.getOrThrow() }
}
