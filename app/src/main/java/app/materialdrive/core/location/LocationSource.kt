package app.materialdrive.core.location

import app.materialdrive.core.trip.LocationFix
import kotlinx.coroutines.flow.Flow

interface LocationSource {
    /** Cold flow of GPS fixes; collecting starts updates, cancelling stops them. */
    fun fixes(): Flow<LocationFix>
}
