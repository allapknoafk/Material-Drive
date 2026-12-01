package app.materialdrive.core.location

import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.trip.LocationFix
import kotlinx.coroutines.flow.Flow

class SwitchingLocationSource(
    private val real: LocationSource,
    private val demo: LocationSource,
    private val isDemo: () -> Boolean,
) : LocationSource {
    override fun fixes(): Flow<LocationFix> = if (isDemo()) demo.fixes() else real.fixes()

    override fun lastKnown(): LatLon? = if (isDemo()) demo.lastKnown() else real.lastKnown()
}
