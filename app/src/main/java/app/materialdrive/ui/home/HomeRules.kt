package app.materialdrive.ui.home

import app.materialdrive.core.map.MapPin
import app.materialdrive.core.places.NearbyPlace

const val PICK_PIN = "pick"

private val HomeUiState.pick get() = selected?.takeIf { place == null }

fun homePins(state: HomeUiState, filtered: List<NearbyPlace>): List<MapPin> {
    val list = if (state.category != null) filtered else emptyList()
    val pins = list.map { MapPin(it.id, it.at) }
    state.place?.let { p -> return if (list.any { it.id == p.id }) pins else pins + MapPin(p.id, p.at) }
    return state.pick?.let { pins + MapPin(PICK_PIN, it.at) } ?: pins
}

fun homeSelectedPin(state: HomeUiState): String? = state.place?.id ?: state.pick?.let { PICK_PIN }

enum class BackStep { CLEAR_PLACE, CLOSE_LIST, COLLAPSE, CLEAR_PICK }

fun backStep(state: HomeUiState, sheetOpen: Boolean): BackStep? = when {
    state.place != null -> BackStep.CLEAR_PLACE
    state.category != null -> BackStep.CLOSE_LIST
    sheetOpen -> BackStep.COLLAPSE
    state.selected != null -> BackStep.CLEAR_PICK
    else -> null
}
