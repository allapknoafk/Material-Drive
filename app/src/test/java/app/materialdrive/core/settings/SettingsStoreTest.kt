package app.materialdrive.core.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import app.materialdrive.core.units.UnitSystem
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun store(scope: CoroutineScope, name: String) = DataStoreSettingsStore(
        PreferenceDataStoreFactory.create(scope = scope, produceFile = { File(tmp.root, name) }),
    )

    @Test
    fun defaults_are_miles_voice_on_dark_animated_empty_key() = runTest {
        val scope = CoroutineScope(Job())
        val s = store(scope, "defaults.preferences_pb").settings.first()
        assertEquals("", s.orsKey)
        assertEquals(UnitSystem.MILES, s.units)
        assertTrue(s.voice)
        assertEquals(MapApp.ANY, s.mapApp)
        assertTrue(s.dark)
        assertTrue(s.animated)
        assertEquals(Colorway.MONO, s.colorway)
        assertFalse(s.amoled)
        assertTrue(s.haptics)
        assertFalse("the demo drive is off by default", s.demo)
        assertEquals("the map is the default drive screen", DriveView.MAP, s.driveView)
        assertEquals(UiStyle.EXPRESSIVE, s.style)
        assertEquals(MarkerStyle.COOKIE, s.marker)
        assertEquals("", s.placesServer)
        assertEquals("", s.reviewsServer)
        scope.coroutineContext[Job]!!.cancel()
    }

    @Test
    fun the_demo_switch_is_saved() = runTest {
        val scopeA = CoroutineScope(Job())
        store(scopeA, "demo.preferences_pb").update { it.copy(demo = true) }
        scopeA.coroutineContext[Job]!!.cancelAndJoin() // wait until the file is released before opening it again

        val scopeB = CoroutineScope(Job())
        assertTrue(store(scopeB, "demo.preferences_pb").settings.first().demo)
        scopeB.coroutineContext[Job]!!.cancel()
    }

    @Test
    fun the_drive_screen_choice_is_saved() = runTest {
        val scopeA = CoroutineScope(Job())
        store(scopeA, "view.preferences_pb").update { it.copy(driveView = DriveView.PROGRESS) }
        scopeA.coroutineContext[Job]!!.cancelAndJoin()

        val scopeB = CoroutineScope(Job())
        assertEquals(DriveView.PROGRESS, store(scopeB, "view.preferences_pb").settings.first().driveView)
        scopeB.coroutineContext[Job]!!.cancel()
    }

    @Test
    fun update_persists_across_instances() = runTest {
        val scopeA = CoroutineScope(Job())
        store(scopeA, "persist.preferences_pb").update {
            it.copy(
                orsKey = "abc123",
                units = UnitSystem.KM,
                voice = false,
                mapApp = MapApp.ORGANIC_MAPS,
                dark = false,
                animated = false,
                colorway = Colorway.SUNSET,
                amoled = true,
                haptics = false,
            )
        }
        scopeA.coroutineContext[Job]!!.cancel()

        val scopeB = CoroutineScope(Job())
        val s = store(scopeB, "persist.preferences_pb").settings.first()
        assertEquals("abc123", s.orsKey)
        assertEquals(UnitSystem.KM, s.units)
        assertFalse(s.voice)
        assertEquals(MapApp.ORGANIC_MAPS, s.mapApp)
        assertFalse(s.dark)
        assertFalse(s.animated)
        assertEquals(Colorway.SUNSET, s.colorway)
        assertTrue(s.amoled)
        assertFalse(s.haptics)
        scopeB.coroutineContext[Job]!!.cancel()
    }

    @Test
    fun the_key_is_trimmed_when_saved() = runTest {
        val scope = CoroutineScope(Job())
        val store = store(scope, "trim.preferences_pb")
        store.update { it.copy(orsKey = "  key-with-spaces \n") }
        assertEquals("key-with-spaces", store.settings.first().orsKey)
        scope.coroutineContext[Job]!!.cancel()
    }

    @Test
    fun server_addresses_are_saved_trimmed() = runTest {
        val scopeA = CoroutineScope(Job())
        store(scopeA, "servers.preferences_pb").update {
            it.copy(
                routingServer = " https://ors.example.org ",
                searchServer = "https://geo.example.org\n",
                mapStyleLight = "https://t.example.org/s.json",
                mapStyleDark = "",
            )
        }
        scopeA.coroutineContext[Job]!!.cancelAndJoin()

        val scopeB = CoroutineScope(Job())
        val s = store(scopeB, "servers.preferences_pb").settings.first()
        assertEquals("https://ors.example.org", s.routingServer)
        assertEquals("https://geo.example.org", s.searchServer)
        assertEquals("https://t.example.org/s.json", s.mapStyleLight)
        assertEquals("", s.mapStyleDark)
        scopeB.coroutineContext[Job]!!.cancel()
    }

    @Test
    fun style_marker_and_places_servers_are_saved() = runTest {
        val scopeA = CoroutineScope(Job())
        store(scopeA, "style.preferences_pb").update {
            it.copy(
                style = UiStyle.MODERN,
                marker = MarkerStyle.ARROW,
                placesServer = " https://op.example.org/api/interpreter ",
                reviewsServer = "https://rv.example.org\n",
            )
        }
        scopeA.coroutineContext[Job]!!.cancelAndJoin()

        val scopeB = CoroutineScope(Job())
        val s = store(scopeB, "style.preferences_pb").settings.first()
        assertEquals(UiStyle.MODERN, s.style)
        assertEquals(MarkerStyle.ARROW, s.marker)
        assertEquals("https://op.example.org/api/interpreter", s.placesServer)
        assertEquals("https://rv.example.org", s.reviewsServer)
        scopeB.coroutineContext[Job]!!.cancel()
    }

    @Test
    fun unknown_stored_style_and_marker_fall_back() = runTest {
        val scopeA = CoroutineScope(Job())
        val raw = PreferenceDataStoreFactory.create(
            scope = scopeA,
            produceFile = { File(tmp.root, "bad.preferences_pb") },
        )
        raw.edit {
            it[stringPreferencesKey("ui_style")] = "RETRO"
            it[stringPreferencesKey("marker")] = "BOAT"
        }
        scopeA.coroutineContext[Job]!!.cancelAndJoin()

        val scopeB = CoroutineScope(Job())
        val s = store(scopeB, "bad.preferences_pb").settings.first()
        assertEquals(UiStyle.EXPRESSIVE, s.style)
        assertEquals(MarkerStyle.COOKIE, s.marker)
        scopeB.coroutineContext[Job]!!.cancel()
    }
}
