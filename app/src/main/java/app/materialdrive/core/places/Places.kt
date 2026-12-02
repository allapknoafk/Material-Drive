package app.materialdrive.core.places

import app.materialdrive.core.nav.LatLon
import java.math.BigDecimal
import java.math.RoundingMode

enum class PlaceCategory(val label: String, val tag: String) {
    RESTAURANT("Restaurants", "restaurant"),
    CAFE("Cafés", "cafe"),
    FAST_FOOD("Fast food", "fast_food"),
    FUEL("Gas", "fuel"),
    PARKING("Parking", "parking"),
}

data class NearbyPlace(
    val id: String,
    val name: String,
    val at: LatLon,
    val category: PlaceCategory,
    val cuisine: String?,
    val openingHours: String?,
    val phone: String?,
    val website: String?,
    val address: String?,
    val wheelchair: String?,
    val vegetarian: String?,
    val takeaway: String?,
    val outdoorSeating: String?,
    val distanceM: Double,
)

// Double.toString writes tiny values as 5.0E-4, which neither API accepts.
internal fun plainCoord(value: Double): String =
    BigDecimal(value).setScale(7, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
