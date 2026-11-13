package app.materialdrive.core.location

import app.materialdrive.core.trip.LocationFix
import kotlinx.coroutines.flow.Flow

/** Uses the Demo drive when [isDemo] says so, and the real GPS otherwise. Decided each time a drive starts. */
class SwitchingLocationSource(
    private val real: LocationSource,
    private val demo: LocationSource,
    private val isDemo: () -> Boolean,
) : LocationSource {
    override fun fixes(): Flow<LocationFix> = if (isDemo()) demo.fixes() else real.fixes()
}
