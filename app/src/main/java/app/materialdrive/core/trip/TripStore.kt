package app.materialdrive.core.trip

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

interface TripStore {
    val lifetimeMeters: Flow<Double>
    val lastTrip: Flow<TripSnapshot?>
    suspend fun addMeters(meters: Double)
    suspend fun saveLastTrip(trip: TripSnapshot)
}

class DataStoreTripStore(private val dataStore: DataStore<Preferences>) : TripStore {
    private val lifetimeKey = doublePreferencesKey("lifetime_m")
    private val lastDistanceKey = doublePreferencesKey("last_trip_distance_m")
    private val lastElapsedKey = longPreferencesKey("last_trip_elapsed_ms")

    override val lifetimeMeters: Flow<Double> = dataStore.data.map { it[lifetimeKey] ?: 0.0 }

    override val lastTrip: Flow<TripSnapshot?> = dataStore.data.map { prefs ->
        val distance = prefs[lastDistanceKey] ?: return@map null
        TripSnapshot(distance, prefs[lastElapsedKey] ?: 0L, null)
    }

    override suspend fun addMeters(meters: Double) {
        if (meters <= 0.0) return
        dataStore.edit { it[lifetimeKey] = (it[lifetimeKey] ?: 0.0) + meters }
    }

    override suspend fun saveLastTrip(trip: TripSnapshot) {
        dataStore.edit {
            it[lastDistanceKey] = trip.distanceM
            it[lastElapsedKey] = trip.elapsedMs
        }
    }
}

/** Handle for a running autosave. [flush] credits and saves immediately (call it from End drive). */
class Autosave internal constructor(
    private val job: Job,
    private val flushNow: suspend () -> Unit,
) {
    fun cancel() = job.cancel()
    suspend fun flush() = flushNow()
}

/**
 * Every [everyMs] credits the meters driven since the last save to the lifetime total and saves the
 * current trip, so a killed app loses at most one interval.
 */
fun CoroutineScope.autosave(
    store: TripStore,
    snapshot: () -> TripSnapshot,
    everyMs: Long = 30_000,
): Autosave {
    var credited = 0.0
    val flushNow: suspend () -> Unit = {
        val s = snapshot()
        val delta = s.distanceM - credited
        if (delta > 0.0) {
            store.addMeters(delta)
            credited += delta
        }
        store.saveLastTrip(s)
    }
    val job = launch {
        while (true) {
            delay(everyMs)
            flushNow()
        }
    }
    return Autosave(job, flushNow)
}
