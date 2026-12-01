package app.materialdrive.fakes

import app.materialdrive.core.location.LocationSource
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.trip.LocationFix
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.flow

/** Test double: push fixes with [emit]. */
class FakeLocationSource(
    var lastKnown: LatLon? = null,
    var lastKnownThrows: Boolean = false,
) : LocationSource {
    private val flow = MutableSharedFlow<LocationFix>(extraBufferCapacity = 64)
    override fun fixes(): Flow<LocationFix> = flow.asSharedFlow()
    suspend fun emit(fix: LocationFix) = flow.emit(fix)
    override fun lastKnown(): LatLon? = if (lastKnownThrows) throw SecurityException("no permission") else lastKnown
}

/** A location source that fails as soon as it is collected, like a device with no GPS provider. */
class ThrowingLocationSource(private val error: Exception) : LocationSource {
    override fun fixes(): Flow<LocationFix> = flow { throw error }
}
