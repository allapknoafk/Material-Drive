package app.materialdrive.core.trip

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import app.materialdrive.core.nav.LatLon
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TripStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun open(scope: CoroutineScope, file: File): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })

    @Test
    fun lifetime_accumulates_across_instances() = runTest {
        val file = File(tmp.root, "trip.preferences_pb")

        val scopeA = CoroutineScope(Job())
        val a = DataStoreTripStore(open(scopeA, file))
        a.addMeters(1000.0)
        a.addMeters(500.0)
        scopeA.coroutineContext[Job]!!.cancelAndJoin() // wait until the file is released before opening it again

        val scopeB = CoroutineScope(Job())
        val b = DataStoreTripStore(open(scopeB, file))
        assertEquals(1500.0, b.lifetimeMeters.first(), 1e-6)
        scopeB.coroutineContext[Job]!!.cancel()
    }

    @Test
    fun lifetime_starts_at_zero() = runTest {
        val scope = CoroutineScope(Job())
        val store = DataStoreTripStore(open(scope, File(tmp.root, "empty.preferences_pb")))
        assertEquals(0.0, store.lifetimeMeters.first(), 0.0)
        assertNull(store.lastTrip.first())
        scope.coroutineContext[Job]!!.cancel()
    }

    @Test
    fun saveLastTrip_roundtrips() = runTest {
        val scope = CoroutineScope(Job())
        val store = DataStoreTripStore(open(scope, File(tmp.root, "last.preferences_pb")))
        store.saveLastTrip(TripSnapshot(distanceM = 1234.5, elapsedMs = 90_000, speedMps = 12f))
        val back = store.lastTrip.first()
        assertEquals(1234.5, back!!.distanceM, 1e-6)
        assertEquals(90_000L, back.elapsedMs)
        scope.coroutineContext[Job]!!.cancel()
    }

    @Test
    fun last_position_round_trips() = runTest {
        val file = File(tmp.root, "pos.preferences_pb")
        val scopeA = CoroutineScope(Job())
        val a = DataStoreTripStore(open(scopeA, file))
        assertNull(a.lastPosition.first())
        a.saveLastPosition(LatLon(36.6, -121.9))
        scopeA.coroutineContext[Job]!!.cancelAndJoin()

        val scopeB = CoroutineScope(Job())
        val b = DataStoreTripStore(open(scopeB, file))
        assertEquals(LatLon(36.6, -121.9), b.lastPosition.first())
        scopeB.coroutineContext[Job]!!.cancel()
    }

    private class RecordingStore : TripStore {
        val added = mutableListOf<Double>()
        val saved = mutableListOf<TripSnapshot>()
        override val lifetimeMeters = kotlinx.coroutines.flow.flowOf(0.0)
        override val lastTrip = kotlinx.coroutines.flow.flowOf<TripSnapshot?>(null)
        override suspend fun addMeters(meters: Double) { added += meters }
        override suspend fun saveLastTrip(trip: TripSnapshot) { saved += trip }
        override val lastPosition = kotlinx.coroutines.flow.flowOf<LatLon?>(null)
        override suspend fun saveLastPosition(at: LatLon) = Unit
    }

    @Test
    fun autosave_saves_on_interval_and_credits_only_new_meters() = runTest {
        val store = RecordingStore()
        var meters = 0.0
        val job = backgroundScope.autosave(
            store = store,
            snapshot = { TripSnapshot(meters, 0, null) },
            everyMs = 30_000,
        )
        meters = 400.0
        advanceTimeBy(30_001)
        meters = 1000.0
        advanceTimeBy(30_000)
        assertEquals(2, store.saved.size)
        assertEquals(listOf(400.0, 600.0), store.added)
        job.cancel()
    }
}
