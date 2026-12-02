package app.materialdrive.ui.places

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.Place
import app.materialdrive.core.nav.RouteFailure
import app.materialdrive.core.places.NearbyPlace
import app.materialdrive.core.places.PlaceCategory
import app.materialdrive.core.places.openState
import app.materialdrive.core.places.placeSubtitle
import app.materialdrive.core.settings.MapApp
import app.materialdrive.core.settings.UiStyle
import app.materialdrive.core.units.UnitSystem
import app.materialdrive.ui.components.DriveButton
import app.materialdrive.ui.components.knobFocus
import app.materialdrive.ui.components.rememberJiggler
import app.materialdrive.ui.home.HomeActions
import app.materialdrive.ui.home.HomeUiState
import app.materialdrive.ui.home.filtered
import app.materialdrive.ui.home.resultLines
import app.materialdrive.ui.theme.LocalUiStyle
import app.materialdrive.ui.theme.MaterialDriveTheme
import app.materialdrive.ui.theme.Space
import java.time.LocalDateTime

private val ModernCorner = 14.dp
internal val RowHeight = 48.dp

fun driveButtonLabel(selected: Place?): String = selected?.let { "Drive · ${resultLines(it.name).first}" } ?: "Drive"

fun openInLabel(app: MapApp): String = if (app == MapApp.ANY) "Open in a map app" else "Open in ${app.label}"

@Composable
fun HomeDriveButton(place: Place?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    DriveButton(
        onClick = onClick,
        label = driveButtonLabel(place),
        icon = Icons.Rounded.Navigation,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun HomeDriveButton(selected: Place?, actions: HomeActions, modifier: Modifier = Modifier) {
    HomeDriveButton(selected, if (selected != null) actions.onDriveInStyle else actions.onMaterialDrive, modifier)
}

fun failureMessage(reason: RouteFailure): String = when (reason) {
    RouteFailure.NO_ROUTE -> "No places found"
    RouteFailure.RATE_LIMITED -> "Search is busy, try again in a moment"
    RouteFailure.NETWORK -> "No internet"
    else -> "Search failed"
}

private val modern: Boolean @Composable get() = LocalUiStyle.current == UiStyle.MODERN

@Composable
private fun cornerFor(height: Dp): Dp = if (modern) ModernCorner else height / 2

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSubmit: () -> Unit = {},
    height: Dp = RowHeight,
    shadow: Dp = 0.dp,
    startEditing: Boolean = false,
) {
    var editing by remember { mutableStateOf(startEditing) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(editing) {
        // A button until selected, so a knob passing over it does not pop up the keyboard.
        if (editing) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }
    val corner = cornerFor(height)
    val jiggler = rememberJiggler()
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = { editing = true },
        enabled = !editing,
        interactionSource = jiggler.source,
        shape = RoundedCornerShape(corner),
        color = colors.surfaceContainerHigh,
        shadowElevation = shadow,
        modifier = modifier.then(jiggler.modifier).height(height).knobFocus(corner),
    ) {
        Row(
            Modifier.padding(horizontal = Space.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.onSurfaceVariant)
            if (editing) {
                var hadFocus by remember { mutableStateOf(false) }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        onSubmit()
                        keyboard?.hide()
                        editing = false
                    }),
                    decorationBox = { field ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (value.isEmpty()) {
                                Text(
                                    placeholder,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                            field()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .onFocusChanged { f -> if (f.isFocused) hadFocus = true else if (hadFocus) editing = false },
                )
            } else {
                Text(
                    value.ifEmpty { placeholder },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (value.isEmpty()) colors.onSurfaceVariant else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun CategoryChips(
    selected: PlaceCategory?,
    onOpen: (PlaceCategory) -> Unit,
    modifier: Modifier = Modifier,
    floating: Boolean = false,
) {
    val shape = RoundedCornerShape(if (modern) 8.dp else 16.dp)
    // Over a map an outline alone gets lost, so floating chips get a filled background.
    val colors = if (floating) {
        FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    } else {
        FilterChipDefaults.filterChipColors()
    }
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        PlaceCategory.entries.forEach { c ->
            val jiggler = rememberJiggler()
            FilterChip(
                selected = c == selected,
                onClick = { onOpen(c) },
                label = { Text(c.label) },
                shape = shape,
                colors = colors,
                border = if (floating) null else FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = c == selected,
                ),
                interactionSource = jiggler.source,
                modifier = jiggler.modifier.knobFocus(if (modern) 8.dp else 16.dp),
            )
        }
    }
}

@Composable
fun NearbyList(
    state: HomeUiState,
    units: UnitSystem,
    onFilter: (String) -> Unit,
    onSelect: (NearbyPlace) -> Unit,
    modifier: Modifier = Modifier,
    rows: List<NearbyPlace> = state.filtered,
) {
    val label = state.category?.label?.lowercase() ?: "places"
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Space.s)) {
        when {
            state.nearbyNeedsLocation -> Status("Waiting for your location")
            state.nearbyLoading -> Status("Finding $label nearby…")
            state.nearbyError != null -> Status(failureMessage(state.nearbyError))
            state.nearby.isEmpty() -> Status("Nothing found nearby")
            else -> {
                SearchField(state.filter, onFilter, "Search $label", Modifier.fillMaxWidth())
                if (rows.isEmpty()) {
                    Status("No matches")
                } else {
                    val now = remember(rows) { LocalDateTime.now() }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                        items(rows, key = { it.id }) { place ->
                            PlaceRow(
                                name = place.name,
                                subtitle = placeSubtitle(place, openState(place.openingHours, now), units),
                                selected = place.id == state.place?.id,
                                onClick = { onSelect(place) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PlaceRow(name: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    val corner = if (modern) ModernCorner else 20.dp
    val jiggler = rememberJiggler()
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        interactionSource = jiggler.source,
        shape = RoundedCornerShape(corner),
        color = if (selected) colors.secondaryContainer else colors.surfaceContainerHigh,
        // Explicit: in Modern the raised colour is surfaceVariant, which would pick the dim secondary text.
        contentColor = if (selected) colors.onSecondaryContainer else colors.onSurface,
        modifier = Modifier.fillMaxWidth().then(jiggler.modifier).knobFocus(corner),
    ) {
        Column(Modifier.padding(horizontal = Space.l, vertical = Space.s)) {
            Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotEmpty()) {
                Text(
                    subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun Status(text: String) {
    Text(
        text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Space.xs),
    )
}

internal val previewPlace = NearbyPlace(
    id = "node/1", name = "Café Rouge", at = LatLon(36.6, -121.9), category = PlaceCategory.CAFE,
    cuisine = "coffee_shop", openingHours = "Mo-Su 07:00-18:00", phone = "+1 831 555 0100",
    website = "caferouge.example", address = "12 Alvarado Street, Monterey",
    wheelchair = null, vegetarian = null, takeaway = null, outdoorSeating = null,
    distanceM = 420.0,
)

@Preview(widthDp = 411, showBackground = true)
@Composable
private fun NearbyListPreview() {
    MaterialDriveTheme(dark = true) {
        val state = HomeUiState(
            category = PlaceCategory.CAFE,
            nearby = listOf(
                previewPlace,
                previewPlace.copy(id = "node/2", name = "Bagel Bakery", cuisine = "bagel", distanceM = 900.0),
            ),
            place = previewPlace,
        )
        Column(Modifier.padding(Space.m), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            CategoryChips(state.category, {})
            NearbyList(state, UnitSystem.MILES, onFilter = {}, onSelect = {})
        }
    }
}

@Preview(widthDp = 411, showBackground = true)
@Composable
private fun SearchFieldPreview() {
    MaterialDriveTheme(dark = true) {
        Box(Modifier.padding(Space.m)) { SearchField("", {}, "Where to?", Modifier.fillMaxWidth(), height = 56.dp) }
    }
}
