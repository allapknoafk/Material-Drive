package app.materialdrive.core.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.trip.LocationFix
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class PlatformLocationSource(private val context: Context) : LocationSource {

    @SuppressLint("MissingPermission")
    override fun fixes(): Flow<LocationFix> = callbackFlow {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        // Not a lambda: the other callbacks are abstract below API 30.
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

    @SuppressLint("MissingPermission")
    override fun lastKnown(): LatLon? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        // Per provider: a missing GPS provider or a denied permission must not hide the other results.
        val newest = newestFix(
            listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
                .map { manager.lastFix(it) },
        )
        return newest?.let { LatLon(it.lat, it.lon) }
    }

    @SuppressLint("MissingPermission")
    private fun LocationManager.lastFix(provider: String): LocationFix? = try {
        getLastKnownLocation(provider)?.toFix()
    } catch (e: SecurityException) {
        null
    } catch (e: IllegalArgumentException) {
        null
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

fun newestFix(fixes: List<LocationFix?>): LocationFix? = fixes.filterNotNull().maxByOrNull { it.timeMs }
