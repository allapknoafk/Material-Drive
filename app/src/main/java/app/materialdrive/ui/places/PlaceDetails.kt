package app.materialdrive.ui.places

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.materialdrive.core.nav.Place
import app.materialdrive.core.nav.RouteFailure
import app.materialdrive.core.places.NearbyPlace
import app.materialdrive.core.places.OpenState
import app.materialdrive.core.places.Review
import app.materialdrive.core.places.ReviewSummary
import app.materialdrive.core.places.firstPhone
import app.materialdrive.core.places.openState
import app.materialdrive.core.places.placeSubtitle
import app.materialdrive.core.places.websiteUri
import app.materialdrive.core.settings.MapApp
import app.materialdrive.core.units.UnitSystem
import app.materialdrive.ui.components.DriveButton
import app.materialdrive.ui.components.DriveButtonStyle
import app.materialdrive.ui.home.HomeActions
import app.materialdrive.ui.home.ReviewsState
import app.materialdrive.ui.theme.MaterialDriveTheme
import app.materialdrive.ui.theme.Space
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun OpenInButton(
    place: Place,
    mapApp: MapApp,
    onOpen: (Place) -> Unit,
    onMapApp: (MapApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DriveButton(
            onClick = { onOpen(place) }, label = openInLabel(mapApp), icon = Icons.AutoMirrored.Rounded.OpenInNew,
            style = DriveButtonStyle.Outlined, height = RowHeight, modifier = Modifier.weight(1f),
        )
        Box {
            DriveButton(
                onClick = { open = true }, icon = Icons.Rounded.ArrowDropDown, contentDescription = "Choose map app",
                style = DriveButtonStyle.Outlined, height = RowHeight, width = RowHeight,
            )
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                MapApp.entries.forEach { app ->
                    DropdownMenuItem(text = { Text(app.label) }, onClick = { open = false; onMapApp(app) })
                }
            }
        }
    }
}

@Composable
fun PlaceDetails(
    place: NearbyPlace,
    reviews: ReviewsState,
    units: UnitSystem,
    mapApp: MapApp,
    actions: HomeActions,
    onGo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val destination = Place(place.name, place.at)
    val open = remember(place) { openState(place.openingHours, LocalDateTime.now()) }
    val phone = firstPhone(place.phone)
    val website = place.website?.takeIf { websiteUri(it) != null }
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        Column {
            Text(place.name, style = MaterialTheme.typography.titleLarge)
            Text(
                placeSubtitle(place, open, units),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            if (open == OpenState.UNKNOWN && !place.openingHours.isNullOrBlank()) {
                Text(place.openingHours, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            place.address?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }
        HomeDriveButton(destination, onGo)
        OpenInButton(destination, mapApp, actions.onOpenInMapApp, actions.onMapApp, Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            if (phone != null) SmallAction("Call", { actions.onCall(phone) }, Modifier.weight(1f))
            if (website != null) SmallAction("Website", { actions.onWebsite(website) }, Modifier.weight(1f))
            SmallAction("Reviews", actions.onLoadReviews, Modifier.weight(1f))
        }
        ReviewsBlock(reviews) { actions.onWebSearch(place) }
    }
}

@Composable
private fun SmallAction(label: String, onClick: () -> Unit, modifier: Modifier) {
    DriveButton(
        onClick = onClick,
        label = label,
        style = DriveButtonStyle.Tonal,
        height = RowHeight,
        modifier = modifier,
    )
}

private val reviewDate = DateTimeFormatter.ofPattern("MMM d, yyyy")

@Composable
private fun ReviewsBlock(reviews: ReviewsState, onWebSearch: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    when (reviews) {
        ReviewsState.Idle -> Unit
        ReviewsState.Loading -> Status("Loading reviews…")
        is ReviewsState.Failed -> Status(
            when (reviews.reason) {
                RouteFailure.NETWORK -> "No internet"
                RouteFailure.RATE_LIMITED -> "Reviews are busy, try again in a moment"
                else -> "Couldn't load reviews"
            },
        )
        is ReviewsState.Loaded -> {
            val summary = reviews.summary
            if (summary.count == 0) {
                Status("No reviews yet")
                DriveButton(
                    onClick = onWebSearch, label = "Search the web for reviews", icon = Icons.Rounded.Search,
                    style = DriveButtonStyle.Outlined, height = RowHeight, modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Text(reviewsHeadline(summary), style = MaterialTheme.typography.titleMedium)
                summary.reviews.forEach { review ->
                    Column(Modifier.padding(horizontal = Space.xs)) {
                        val meta = listOfNotNull(
                            review.stars?.let { "★".repeat(it) + "☆".repeat(5 - it) },
                            review.date?.let { reviewDate.format(it.atZone(ZoneId.systemDefault())) },
                        ).joinToString(" · ")
                        if (meta.isNotEmpty()) {
                            Text(meta, style = MaterialTheme.typography.labelLarge, color = colors.primary)
                        }
                        val text = review.text?.takeIf { it.isNotBlank() }
                        if (text != null) Text(text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

// The server returns at most 20, so 20 means "at least".
internal fun reviewsHeadline(summary: ReviewSummary): String {
    val count = when (summary.count) {
        1 -> "1 review"
        20 -> "20+ reviews"
        else -> "${summary.count} reviews"
    }
    return summary.average?.let { "★ ${"%.1f".format(it)} · $count" } ?: count
}

@Preview(widthDp = 411, showBackground = true)
@Composable
private fun PlaceDetailsPreview() {
    MaterialDriveTheme(dark = false) {
        val summary = ReviewSummary(4.5, 2, listOf(Review(5, "Great coffee.", null), Review(4, "Busy at noon.", null)))
        PlaceDetails(
            previewPlace, ReviewsState.Loaded(summary), UnitSystem.MILES, MapApp.ORGANIC_MAPS, HomeActions.None, {},
            Modifier.padding(Space.m),
        )
    }
}
