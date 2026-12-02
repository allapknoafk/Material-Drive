package app.materialdrive.core.places

import java.net.URLEncoder

// A colon followed by a digit is a port, not a scheme ("example.org:8080").
private val SCHEME = Regex("^([a-zA-Z][a-zA-Z0-9+.-]*):(?!\\d)")

fun websiteUri(raw: String?): String? {
    val url = raw?.trim().orEmpty()
    if (url.isEmpty()) return null
    val scheme = SCHEME.find(url)?.groupValues?.get(1)?.lowercase() ?: return "https://$url"
    return if (scheme == "http" || scheme == "https") url else null
}

fun dialUri(phone: String): String = "tel:" + phone.filterNot { it.isWhitespace() }

fun webSearchUrl(place: NearbyPlace): String {
    val query = listOfNotNull(place.name, place.address?.takeIf { it.isNotBlank() }, "reviews").joinToString(" ")
    return "https://duckduckgo.com/?q=" + URLEncoder.encode(query, "UTF-8")
}
