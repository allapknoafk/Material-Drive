package app.materialdrive.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PinDrop
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.materialdrive.core.map.HOME_ZOOM
import app.materialdrive.core.map.MapSurface
import app.materialdrive.core.map.homeFit
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.Place
import app.materialdrive.core.places.NearbyPlace
import app.materialdrive.core.places.PlaceCategory
import app.materialdrive.core.settings.MapApp
import app.materialdrive.core.settings.Settings
import app.materialdrive.core.units.UnitSystem
import app.materialdrive.core.units.formatElapsed
import app.materialdrive.core.units.formatLifetime
import app.materialdrive.core.units.formatTripDistance
import app.materialdrive.core.units.speedLabel
import app.materialdrive.ui.components.BouncySwitch
import app.materialdrive.ui.components.DriveButton
import app.materialdrive.ui.components.DriveButtonStyle
import app.materialdrive.ui.components.RecenterButton
import app.materialdrive.ui.components.knobFocus
import app.materialdrive.ui.drive.ControlSizes
import app.materialdrive.ui.drive.DriveActions
import app.materialdrive.ui.drive.MediaControls
import app.materialdrive.ui.drive.NowPlayingCard
import app.materialdrive.ui.drive.TopScrim
import app.materialdrive.ui.places.CategoryChips
import app.materialdrive.ui.places.HomeDriveButton
import app.materialdrive.ui.places.NearbyList
import app.materialdrive.ui.places.OpenInButton
import app.materialdrive.ui.places.PlaceDetails
import app.materialdrive.ui.places.SearchField
import app.materialdrive.ui.places.failureMessage
import app.materialdrive.ui.theme.MaterialDriveTheme
import app.materialdrive.ui.theme.Space
import app.materialdrive.ui.theme.screenMargin

class HomeActions(
    val onQueryChange: (String) -> Unit,
    val onSearch: () -> Unit,
    val onSelect: (Place) -> Unit,
    val onMaterialDrive: () -> Unit,
    val onDriveInStyle: () -> Unit,
    val onOpenInMapApp: (Place) -> Unit,
    val onOpenSettings: () -> Unit,
    val onMapApp: (MapApp) -> Unit,
    val onDark: (Boolean) -> Unit,
    val onAnimated: (Boolean) -> Unit,
    val media: DriveActions,
    val onOpenCategory: (PlaceCategory) -> Unit = {},
    val onCloseNearby: () -> Unit = {},
    val onFilterChange: (String) -> Unit = {},
    val onSelectNearby: (NearbyPlace) -> Unit = {},
    val onClearPlace: () -> Unit = {},
    val onLoadReviews: () -> Unit = {},
    val onCall: (String) -> Unit = {},
    val onWebsite: (String) -> Unit = {},
    val onWebSearch: (NearbyPlace) -> Unit = {},
) {
    companion object {
        val None = HomeActions(
            onQueryChange = {},
            onSearch = {},
            onSelect = {},
            onMaterialDrive = {},
            onDriveInStyle = {},
            onOpenInMapApp = {},
            onOpenSettings = {},
            onMapApp = {},
            onDark = {},
            onAnimated = {},
            media = DriveActions.None,
        )
    }
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    settings: Settings,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    val landscape = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp
    val map = rememberMapControl(state)
    val filtered = remember(state.nearby, state.filter) { state.filtered }
    val back = backStep(state, sheetOpen = false)
    BackHandler(enabled = back != null) { back?.let { runBackStep(it, actions) } }
    val view = HomeView(state, settings, actions, map, filtered)
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Box(Modifier.fillMaxSize()) {
            if (landscape) HomeLandscape(view) else HomePortrait(view)
        }
    }
}

internal class MapControl(
    val following: Boolean,
    val onUserPan: () -> Unit,
    val onRecenter: () -> Unit,
    val fit: List<LatLon>?,
)

@Composable
internal fun rememberMapControl(state: HomeUiState): MapControl {
    var paused by rememberSaveable { mutableStateOf(false) }
    val pick = state.selected?.takeIf { state.place == null }?.at
    // Only a new list or pick fits; filtering or a new fix keeps the camera where it is.
    val fit = remember(state.nearby, pick) { homeFit(state.position, state.nearby.map { it.at }, pick) }
    var hadFit by remember { mutableStateOf(false) }
    LaunchedEffect(fit) {
        // A fit pauses following so the next fix doesn't pull the camera back; closing the list resumes it.
        if (fit != null) paused = true else if (hadFit) paused = false
        hadFit = fit != null
    }
    return MapControl(
        following = !paused,
        onUserPan = { paused = true },
        onRecenter = { paused = false },
        fit = fit,
    )
}

private class HomeView(
    val state: HomeUiState,
    val settings: Settings,
    val actions: HomeActions,
    val map: MapControl,
    val filtered: List<NearbyPlace>,
)

private val PillHeight = 56.dp
private val ChipHeight = 32.dp
private val GearSize = 48.dp
private val MapCorner = 24.dp

private val HomeUiState.browsing: Boolean get() = place != null || category != null || results.isNotEmpty()

private val HomeUiState.idle: Boolean get() = !browsing && selected == null && !searching && error == null

// Tapping the open category again goes back to its list, then closes it.
internal fun onChip(state: HomeUiState, actions: HomeActions, c: PlaceCategory) {
    when {
        c != state.category -> {
            if (state.place != null) actions.onClearPlace()
            actions.onOpenCategory(c)
        }
        state.place != null -> actions.onClearPlace()
        else -> actions.onCloseNearby()
    }
}

internal fun runBackStep(step: BackStep, actions: HomeActions, collapse: () -> Unit = {}) {
    when (step) {
        BackStep.CLEAR_PLACE -> actions.onClearPlace()
        BackStep.CLOSE_LIST -> {
            actions.onCloseNearby()
            collapse()
        }
        BackStep.COLLAPSE -> collapse()
        BackStep.CLEAR_PICK -> actions.onQueryChange("")
    }
}

@Composable
private fun MapCard(view: HomeView, shape: Shape, insets: WindowInsets, modifier: Modifier) {
    val state = view.state
    val actions = view.actions
    val map = view.map
    val pins = homePins(state, view.filtered)
    val margin = screenMargin(LocalConfiguration.current.smallestScreenWidthDp)
    // Fitted pins stay clear of the pill and chips floating over the top.
    val covered = insets.asPaddingValues().calculateTopPadding() + margin + PillHeight + Space.s + ChipHeight
    Box(modifier.clip(shape)) {
        MapSurface(
            state.position, null, null, Modifier.fillMaxSize(), zoom = HOME_ZOOM,
            following = map.following, onUserPan = map.onUserPan,
            pins = pins, selectedPin = homeSelectedPin(state),
            onPin = { id -> view.filtered.firstOrNull { it.id == id }?.let(actions.onSelectNearby) },
            fit = map.fit, fitTopInset = covered, attributionInsets = insets,
        )
        TopScrim(Modifier.align(Alignment.TopCenter))
        Box(Modifier.fillMaxSize().windowInsetsPadding(insets).padding(margin)) {
            Column(
                Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Space.s),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                ) {
                    SearchField(
                        value = state.query,
                        onValueChange = actions.onQueryChange,
                        placeholder = "Where to?",
                        onSubmit = {
                            if (state.category != null) actions.onCloseNearby()
                            actions.onSearch()
                        },
                        height = PillHeight,
                        shadow = 3.dp,
                        modifier = Modifier.weight(1f),
                    )
                    DriveButton(
                        onClick = actions.onOpenSettings,
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        style = DriveButtonStyle.Tonal,
                        height = GearSize,
                        width = GearSize,
                    )
                }
                CategoryChips(state.category, { onChip(state, actions, it) }, Modifier.fillMaxWidth(), floating = true)
            }
            if (!map.following) RecenterButton(map.onRecenter, Modifier.align(Alignment.BottomEnd))
        }
    }
}

@Composable
private fun HomePortrait(view: HomeView) {
    val state = view.state
    val settings = view.settings
    val actions = view.actions
    val margin = screenMargin(LocalConfiguration.current.smallestScreenWidthDp)
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        MapCard(
            view, RoundedCornerShape(bottomStart = MapCorner, bottomEnd = MapCorner),
            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            Modifier.weight(0.6f).fillMaxWidth(),
        )
        val lower = Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(start = margin, end = margin, bottom = margin)
        Column(if (state.browsing) lower.weight(0.4f) else lower, verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Browse(view, if (state.browsing) Modifier.weight(1f).fillMaxWidth() else Modifier)
            PlaceArea(state, settings, actions)
            Switches(settings, actions)
        }
    }
}

@Composable
private fun HomeLandscape(view: HomeView) {
    val state = view.state
    val settings = view.settings
    val actions = view.actions
    val config = LocalConfiguration.current
    val margin = screenMargin(config.smallestScreenWidthDp)
    val compact = config.screenHeightDp < 520
    val sideInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)
    val lastTrip = state.lastTrip?.let {
        "${formatTripDistance(it.distanceM, settings.units)} · ${formatElapsed(it.elapsedMs)}"
    }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(Space.l)) {
        Column(
            Modifier.weight(0.40f).fillMaxHeight()
                .windowInsetsPadding(sideInsets)
                .padding(start = margin, top = margin, bottom = margin),
            verticalArrangement = if (state.browsing) Arrangement.spacedBy(Space.s) else Arrangement.SpaceBetween,
        ) {
            if (!compact) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                    StatCard("Speed", "${state.speed ?: "–"} ${speedLabel(settings.units)}", Modifier.weight(1f))
                    StatCard("Trip", lastTrip ?: "–", Modifier.weight(1f))
                    StatCard("Miles", formatLifetime(state.lifetimeMeters, settings.units), Modifier.weight(1f))
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Space.m),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NowPlayingCard(state.media, onOpen = {}, modifier = Modifier.weight(1f))
                    MediaControls(state.media, ControlSizes.Small, actions.media)
                }
            }
            Browse(view, if (state.browsing) Modifier.weight(1f).fillMaxWidth() else Modifier)
            PlaceArea(state, settings, actions)
            Switches(settings, actions)
        }
        MapCard(
            view, RoundedCornerShape(topStart = MapCorner, bottomStart = MapCorner),
            WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End),
            Modifier.weight(0.60f).fillMaxHeight(),
        )
    }
}

@Composable
private fun Browse(view: HomeView, modifier: Modifier) {
    val state = view.state
    val settings = view.settings
    val actions = view.actions
    val place = state.place
    val error = state.error
    when {
        place != null -> PlaceDetails(
            place,
            state.reviews,
            settings.units,
            settings.mapApp,
            actions,
            actions.onDriveInStyle,
            modifier,
        )
        state.category != null -> NearbyList(
            state,
            settings.units,
            actions.onFilterChange,
            actions.onSelectNearby,
            modifier,
            view.filtered,
        )
        state.results.isNotEmpty() -> Results(state.results, actions.onSelect, modifier)
        state.searching -> Hint("Searching…")
        error != null -> Hint(failureMessage(error))
    }
}

@Composable
private fun Results(results: List<Place>, onSelect: (Place) -> Unit, modifier: Modifier) {
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(Space.s)) {
        items(results) { place ->
            DriveButton(
                onClick = { onSelect(place) }, label = place.name, icon = Icons.Rounded.PinDrop,
                style = DriveButtonStyle.Tonal, height = 48.dp, modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

// A nearby place carries its own Drive button inside its details.
@Composable
private fun PlaceArea(state: HomeUiState, settings: Settings, actions: HomeActions) {
    if (state.place != null) return
    val place = state.selected
    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        HomeDriveButton(place, actions)
        if (place != null) {
            OpenInButton(place, settings.mapApp, actions.onOpenInMapApp, actions.onMapApp, Modifier.fillMaxWidth())
        }
        if (state.idle) Hint("Search and pick a destination, or tap Drive to just drive.")
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Switches(settings: Settings, actions: HomeActions) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SwitchItem("Dark mode", settings.dark, actions.onDark)
        SwitchItem("Animated mode", settings.animated, actions.onAnimated)
    }
}

@Composable
private fun SwitchItem(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        BouncySwitch(checked = checked, onCheckedChange = onChecked, modifier = Modifier.knobFocus(20.dp))
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(Space.l)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Preview(widthDp = 411, heightDp = 892, showBackground = true)
@Composable
private fun HomePortraitPreview() {
    MaterialDriveTheme(dark = true) { HomeScreen(HomeUiState(), Settings(), HomeActions.None) }
}

@Preview(widthDp = 960, heightDp = 540, showBackground = true)
@Composable
private fun HomeLandscapePreview() {
    MaterialDriveTheme(dark = true) {
        HomeScreen(HomeUiState(speed = 0), Settings(units = UnitSystem.MILES), HomeActions.None)
    }
}

@Preview(widthDp = 411, heightDp = 892, showBackground = true)
@Composable
private fun HomeSearchResultsPreview() {
    val picked = Place("Big Sur Bakery", LatLon(36.27, -121.8))
    MaterialDriveTheme(dark = false) {
        HomeScreen(
            HomeUiState(query = "bakery", results = listOf(picked, picked.copy(name = "Bakery Lane, Carmel"))),
            Settings(),
            HomeActions.None,
        )
    }
}
