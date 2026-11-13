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
    fun specific_apps_have_a_package_and_ANY_has_none() {
        assertEquals("app.organicmaps", MapApp.ORGANIC_MAPS.packageName)
        assertEquals("com.google.android.apps.maps", MapApp.GOOGLE_MAPS.packageName)
        assertNull(MapApp.ANY.packageName)
    }
}
