package app.materialdrive.core.location

import app.materialdrive.core.trip.LocationFix
import kotlinx.coroutines.flow.Flow

interface LocationSource {
    fun fixes(): Flow<LocationFix>
}
