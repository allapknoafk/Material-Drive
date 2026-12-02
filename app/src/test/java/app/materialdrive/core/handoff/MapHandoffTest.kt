package app.materialdrive.core.handoff

import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.Place
import app.materialdrive.core.settings.MapApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MapHandoffTest {

    @Test
    fun geoUri_has_lat_lon_and_label() {
        val uri = geoUriString(Place("Main Street", LatLon(39.7817, -89.6501)))
        assertEquals("geo:39.7817,-89.6501?q=39.7817,-89.6501(Main%20Street)", uri)
    }

    @Test
    fun geoUri_encodes_unicode_and_parentheses_in_the_label() {
        val uri = geoUriString(Place("Café (Main)", LatLon(1.0, 2.0)))
        assertEquals("geo:1.0,2.0?q=1.0,2.0(Caf%C3%A9%20%28Main%29)", uri)
    }

    @Test
    fun map_apps_list_their_package_ids_in_order() {
        assertEquals(listOf("app.organicmaps"), MapApp.ORGANIC_MAPS.packages)
        assertEquals(listOf("app.comaps.fdroid", "app.comaps.google", "app.comaps"), MapApp.COMAPS.packages)
        assertEquals(listOf("net.osmand.plus", "net.osmand"), MapApp.OSMAND.packages)
        assertEquals(listOf("com.google.android.apps.maps"), MapApp.GOOGLE_MAPS.packages)
        assertEquals(emptyList<String>(), MapApp.ANY.packages)
        assertEquals(listOf("ORGANIC_MAPS", "COMAPS", "OSMAND", "GOOGLE_MAPS", "ANY"), MapApp.entries.map { it.name })
    }

    @Test
    fun installedPackage_returns_the_first_installed_id_in_order() {
        assertEquals(
            "app.comaps.google",
            installedPackage(MapApp.COMAPS) { it == "app.comaps.google" || it == "app.comaps" },
        )
        assertEquals("net.osmand", installedPackage(MapApp.OSMAND) { it == "net.osmand" })
    }

    @Test
    fun installedPackage_is_null_when_nothing_is_installed_or_for_ANY() {
        assertNull(installedPackage(MapApp.OSMAND) { false })
        assertNull(installedPackage(MapApp.ANY) { true })
    }
}
