package app.materialdrive.core.places

import app.materialdrive.core.units.UnitSystem
import app.materialdrive.core.units.shortDistance
import java.text.Normalizer

fun cuisineLabel(raw: String?): String? =
    raw?.split(';')
        ?.map { it.trim().replace('_', ' ') }
        ?.filter { it.isNotEmpty() }
        ?.map { it.replaceFirstChar { c -> c.uppercase() } }
        ?.takeIf { it.isNotEmpty() }
        ?.joinToString(", ")

fun firstPhone(raw: String?): String? =
    raw?.split(';')?.map { it.trim() }?.firstOrNull { it.isNotEmpty() }

fun matchesFilter(place: NearbyPlace, query: String): Boolean {
    val q = fold(query.trim())
    if (q.isEmpty()) return true
    return fold(place.name).contains(q) || fold(place.cuisine.orEmpty().replace('_', ' ')).contains(q)
}

fun placeSubtitle(place: NearbyPlace, state: OpenState, units: UnitSystem): String =
    listOfNotNull(
        cuisineLabel(place.cuisine),
        shortDistance(place.distanceM, units),
        when (state) {
            OpenState.OPEN -> "Open"
            OpenState.CLOSED -> "Closed"
            OpenState.UNKNOWN -> null
        },
    ).joinToString(" · ")

private val COMBINING_MARKS = Regex("\\p{M}+")

private fun fold(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD).replace(COMBINING_MARKS, "").lowercase()
