package app.materialdrive.ui.home

import app.materialdrive.core.map.MapPin
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.Place
import app.materialdrive.core.places.NearbyPlace
import app.materialdrive.core.places.PlaceCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeUiStateTest {
    private val cafe = NearbyPlace(
        id = "node/1", name = "Café Rouge", at = LatLon(36.6, -121.9), category = PlaceCategory.CAFE,
        cuisine = null, openingHours = null, phone = null, website = null, address = null,
        wheelchair = null, vegetarian = null, takeaway = null, outdoorSeating = null, distanceM = 420.0,
    )
    private val picked = Place("Monterey, Monterey County, California", LatLon(36.60, -121.89))

    @Test
    fun a_search_pick_gets_its_own_selected_pin() {
        val state = HomeUiState(selected = picked)
        assertEquals(listOf(MapPin(PICK_PIN, picked.at)), homePins(state, emptyList()))
        assertEquals(PICK_PIN, homeSelectedPin(state))
    }

    @Test
    fun an_open_list_shows_its_places_and_the_chosen_one_is_selected() {
        val state = HomeUiState(
            category = PlaceCategory.CAFE,
            nearby = listOf(cafe),
            place = cafe,
            selected = Place(cafe.name, cafe.at),
        )
        assertEquals(listOf(MapPin(cafe.id, cafe.at)), homePins(state, listOf(cafe)))
        assertEquals(cafe.id, homeSelectedPin(state))
    }

    @Test
    fun no_pins_and_no_selection_when_idle() {
        assertEquals(emptyList<MapPin>(), homePins(HomeUiState(), emptyList()))
        assertNull(homeSelectedPin(HomeUiState()))
    }

    @Test
    fun back_steps_out_one_level_at_a_time() {
        val list = HomeUiState(category = PlaceCategory.CAFE, nearby = listOf(cafe))
        assertEquals(
            BackStep.CLEAR_PLACE,
            backStep(list.copy(place = cafe, selected = Place(cafe.name, cafe.at)), sheetOpen = false),
        )
        assertEquals(BackStep.CLOSE_LIST, backStep(list.copy(selected = picked), sheetOpen = false))
        assertEquals(BackStep.COLLAPSE, backStep(HomeUiState(selected = picked), sheetOpen = true))
        assertEquals(BackStep.CLEAR_PICK, backStep(HomeUiState(selected = picked), sheetOpen = false))
        assertNull(backStep(HomeUiState(), sheetOpen = false))
    }
}
