package app.materialdrive.core.handoff

import android.content.Intent
import android.net.Uri
import app.materialdrive.core.nav.Place
import app.materialdrive.core.settings.MapApp
import java.net.URLEncoder

/** `geo:` URI that every map app understands: a pin at the place, labelled with its name. */
fun geoUriString(place: Place): String {
    val lat = place.at.lat
    val lon = place.at.lon
    val label = URLEncoder.encode(place.name, "UTF-8")
        .replace("+", "%20")
        .replace("(", "%28")
        .replace(")", "%29")
    return "geo:$lat,$lon?q=$lat,$lon($label)"
}

/** Intent that opens [place] in [app], or lets Android pick when [app] is ANY. */
fun handoffIntent(place: Place, app: MapApp): Intent =
    Intent(Intent.ACTION_VIEW, Uri.parse(geoUriString(place))).apply {
        app.packageName?.let { setPackage(it) }
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
