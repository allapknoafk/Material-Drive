package app.materialdrive.core.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import app.materialdrive.core.trip.LocationFix
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** GPS fixes from Android's own LocationManager (no Google Play services). Needs location permission. */
class PlatformLocationSource(private val context: Context) : LocationSource {

    @SuppressLint("MissingPermission")
    override fun fixes(): Flow<LocationFix> = callbackFlow {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        // An explicit object, not a lambda: on API < 30 the other callbacks are abstract.
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                trySend(location.toFix())
            }

            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit

            @Deprecated("Required on API < 29")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        }
        try {
            manager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                UPDATE_INTERVAL_MS,
                MIN_DISTANCE_M,
                listener,
                Looper.getMainLooper(),
            )
        } catch (e: SecurityException) {
            close(e)
        } catch (e: IllegalArgumentException) {
            close(e) // no GPS provider on this device
        }
        awaitClose { manager.removeUpdates(listener) }
    }

    private companion object {
        const val UPDATE_INTERVAL_MS = 1000L
        const val MIN_DISTANCE_M = 0f
        const val UNKNOWN_ACCURACY_M = 100f
    }

    private fun Location.toFix() = LocationFix(
        lat = latitude,
        lon = longitude,
        speedMps = if (hasSpeed()) speed else null,
        accuracyM = if (hasAccuracy()) accuracy else UNKNOWN_ACCURACY_M,
        bearingDeg = if (hasBearing()) bearing else null,
        timeMs = time,
    )
}
