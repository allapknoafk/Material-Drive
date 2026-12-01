package app.materialdrive.core.handoff

import android.content.Intent
import android.net.Uri
import app.materialdrive.core.nav.Place
import app.materialdrive.core.settings.MapApp
import java.net.URLEncoder

fun geoUriString(place: Place): String {
    val lat = place.at.lat
    val lon = place.at.lon
    val label = URLEncoder.encode(place.name, "UTF-8")
        .replace("+", "%20")
        .replace("(", "%28")
        .replace(")", "%29")
    return "geo:$lat,$lon?q=$lat,$lon($label)"
}

fun installedPackage(app: MapApp, isInstalled: (String) -> Boolean): String? =
    app.packages.firstOrNull(isInstalled)

fun handoffIntent(place: Place, app: MapApp, isInstalled: (String) -> Boolean): Intent =
    Intent(Intent.ACTION_VIEW, Uri.parse(geoUriString(place))).apply {
        installedPackage(app, isInstalled)?.let { setPackage(it) }
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
