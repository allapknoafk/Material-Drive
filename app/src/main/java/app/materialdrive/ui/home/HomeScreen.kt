package app.materialdrive.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PinDrop
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.materialdrive.core.map.HOME_ZOOM
import app.materialdrive.core.map.MapSurface
import app.materialdrive.core.map.shouldFollow
import app.materialdrive.ui.components.RecenterButton
import app.materialdrive.core.nav.Place
import app.materialdrive.core.nav.RouteFailure
import app.materialdrive.core.settings.MapApp
import app.materialdrive.core.settings.Settings
import app.materialdrive.core.units.UnitSystem
import app.materialdrive.core.units.formatElapsed
import app.materialdrive.core.units.formatLifetime
import app.materialdrive.core.units.formatTripDistance
import app.materialdrive.core.units.speedLabel
import app.materialdrive.ui.components.DriveButton
import app.materialdrive.ui.components.DriveButtonStyle
import app.materialdrive.ui.components.LocalHaptics
import app.materialdrive.ui.components.BouncySwitch
import app.materialdrive.ui.components.knobFocus
import app.materialdrive.ui.components.rememberJiggler
import app.materialdrive.ui.drive.ControlSizes
import app.materialdrive.ui.drive.DriveActions
import app.materialdrive.ui.drive.MediaControls
import app.materialdrive.ui.drive.NowPlayingCard
import app.materialdrive.ui.theme.MaterialDriveTheme
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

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
) {
    companion object {
        val None = HomeActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, DriveActions.None)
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
    var lastGesture by rememberSaveable { mutableStateOf<Long?>(null) }
    val map = MapControl(
        following = shouldFollow(lastGesture, System.currentTimeMillis(), autoResume = false),
        onUserPan = { lastGesture = System.currentTimeMillis() },
        onRecenter = { lastGesture = null },
    )
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            if (landscape) HomeLandscape(state, settings, actions, map) else HomePortrait(state, settings, actions, map)
        }
    }
}

private class MapControl(val following: Boolean, val onUserPan: () -> Unit, val onRecenter: () -> Unit)

@Composable
private fun HomeMap(state: HomeUiState, map: MapControl, modifier: Modifier) {
    Box(modifier) {
        MapSurface(state.position, null, null, Modifier.fillMaxSize(), zoom = HOME_ZOOM, following = map.following, onUserPan = map.onUserPan)
        if (!map.following) RecenterButton(map.onRecenter, Modifier.align(Alignment.BottomEnd).padding(8.dp))
    }
}

@Composable
private fun HomePortrait(state: HomeUiState, settings: Settings, actions: HomeActions, map: MapControl) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val heroHeight = (maxHeight * 0.17f).coerceIn(130.dp, 240.dp)
        val mapHeight = (maxHeight * 0.38f).coerceIn(240.dp, 560.dp)
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Header(state, settings, actions)
                HeroCard(Modifier.fillMaxWidth().height(heroHeight))
                DestinationRow(state, settings, actions)
                Results(state, actions)
                HomeMap(state, map, Modifier.fillMaxWidth().height(mapHeight).clip(RoundedCornerShape(20.dp)))
            }
            DriveInStyle(state, settings, actions)
            Switches(settings, actions)
        }
    }
}

@Composable
private fun HomeLandscape(state: HomeUiState, settings: Settings, actions: HomeActions, map: MapControl) {
    val compact = LocalConfiguration.current.screenHeightDp < 520
    Column(Modifier.fillMaxSize().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Header(state, settings, actions)
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(25.dp)) {
            BoxWithConstraints(Modifier.weight(0.40f).fillMaxSize()) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight),
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    if (!compact) HeroCard(Modifier.fillMaxWidth().height(180.dp))
                    DestinationRow(state, settings, actions)
                    Results(state, actions)
                    DriveInStyle(state, settings, actions)
                    Switches(settings, actions, top = 0.dp)
                }
            }
            Column(Modifier.weight(0.60f).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HomeMap(state, map, Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(24.dp)))
                if (!compact) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("Speed", "${state.speed ?: "–"} ${speedLabel(settings.units)}", Modifier.weight(1f))
                    StatCard(
                        "Trip",
                        state.lastTrip?.let { "${formatTripDistance(it.distanceM, settings.units)} · ${formatElapsed(it.elapsedMs)}" } ?: "–",
                        Modifier.weight(1f),
                    )
                    StatCard("Miles", formatLifetime(state.lifetimeMeters, settings.units), Modifier.weight(1f))
                }
                if (!compact) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    NowPlayingCard(state.media, onOpen = {}, modifier = Modifier.weight(1f))
                    MediaControls(state.media, ControlSizes.Small, actions.media)
                }
            }
        }
    }
}

@Composable
private fun Header(state: HomeUiState, settings: Settings, actions: HomeActions) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Drive", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            DriveButton(
                onClick = actions.onOpenSettings, icon = Icons.Rounded.Settings, contentDescription = "Settings",
                style = DriveButtonStyle.Tonal, height = 40.dp, width = 40.dp,
            )
            DriveButton(
                onClick = actions.onMaterialDrive, label = "Material Drive", icon = Icons.Rounded.Fullscreen, height = 40.dp,
            )
        }
        val moving = (state.speed ?: 0) > 0
        Text(
            "${rememberClockText()}, ${if (moving) "Driving" else "Parked"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HeroCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Box(Modifier.fillMaxSize().padding(13.dp)) {
            Icon(
                Icons.Rounded.DirectionsCar, contentDescription = null,
                modifier = Modifier.size(85.dp).align(Alignment.Center),
                tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.35f),
            )
            Text("Where to?", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.align(Alignment.BottomStart))
        }
    }
}

@Composable
private fun DestinationRow(state: HomeUiState, settings: Settings, actions: HomeActions) {
    var editing by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(editing) {
        // A button until selected, so a knob passing over it does not pop up the keyboard.
        if (editing) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }
    val support: @Composable () -> Unit = {
        when {
            state.searching -> Text("Searching…")
            state.error == RouteFailure.NO_ROUTE -> Text("No places found")
            state.error == RouteFailure.RATE_LIMITED -> Text("Search is busy, try again in a moment")
            state.error == RouteFailure.NETWORK -> Text("No internet")
            state.error != null -> Text("Search failed")
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (editing) {
            var hadFocus by remember { mutableStateOf(false) }
            OutlinedTextField(
                value = state.query,
                onValueChange = actions.onQueryChange,
                label = { Text("Destination") },
                leadingIcon = { Icon(Icons.Rounded.PinDrop, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    actions.onSearch()
                    keyboard?.hide()
                    editing = false
                }),
                supportingText = support,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .onFocusChanged { f ->
                        if (f.isFocused) hadFocus = true else if (hadFocus) editing = false
                    },
            )
        } else {
            val jiggler = rememberJiggler()
            Surface(
                onClick = { editing = true },
                interactionSource = jiggler.source,
                shape = RoundedCornerShape(16.dp),
                color = androidx.compose.ui.graphics.Color.Transparent,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = jiggler.modifier.weight(1f).height(56.dp).knobFocus(16.dp),
            ) {
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.PinDrop, contentDescription = null)
                    Text(
                        state.query.ifEmpty { "Destination" },
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (state.query.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }
        MapAppPicker(settings.mapApp, actions.onMapApp)
    }
}

@Composable
private fun MapAppPicker(selected: MapApp, onSelect: (MapApp) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        DriveButton(
            onClick = { open = true }, label = selected.label, icon = Icons.Rounded.Map,
            style = DriveButtonStyle.Outlined, height = 56.dp,
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            MapApp.entries.forEach { app ->
                DropdownMenuItem(text = { Text(app.label) }, onClick = { open = false; onSelect(app) })
            }
        }
    }
}

@Composable
private fun Results(state: HomeUiState, actions: HomeActions) {
    if (state.results.isEmpty()) return
    Column(Modifier.fillMaxWidth()) {
        state.results.forEach { place ->
            DriveButton(
                onClick = { actions.onSelect(place) }, label = place.name, icon = Icons.Rounded.PinDrop,
                style = DriveButtonStyle.Tonal, height = 48.dp, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun DriveInStyle(state: HomeUiState, settings: Settings, actions: HomeActions) {
    val place = state.selected
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DriveButton(
            onClick = actions.onDriveInStyle, label = "drive in style", icon = Icons.Rounded.Add,
            enabled = place != null, modifier = Modifier.fillMaxWidth(),
        )
        if (place == null) {
            Text(
                "Search and pick a destination first, or use Material Drive to just drive.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            DriveButton(
                onClick = { actions.onOpenInMapApp(place) }, label = "Open in ${settings.mapApp.label}",
                icon = Icons.Rounded.OpenInNew, style = DriveButtonStyle.Outlined, height = 48.dp, modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Switches(settings: Settings, actions: HomeActions, top: androidx.compose.ui.unit.Dp = 8.dp) {
    Row(Modifier.fillMaxWidth().padding(top = top), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        SwitchItem("Dark mode", settings.dark, actions.onDark)
        SwitchItem("Animated mode", settings.animated, actions.onAnimated)
    }
}

@Composable
private fun SwitchItem(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        BouncySwitch(checked = checked, onCheckedChange = onChecked, modifier = Modifier.knobFocus(20.dp))
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Column(Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun rememberClockText(): String {
    val text by produceState(initialValue = nowText()) {
        while (true) {
            value = nowText()
            delay(15_000)
        }
    }
    return text
}

private fun nowText(): String = DateTimeFormatter.ofPattern("h:mm a").format(LocalTime.now())

@Preview(widthDp = 411, heightDp = 892, showBackground = true)
@Composable
private fun HomePortraitPreview() {
    MaterialDriveTheme(dark = true) { HomeScreen(HomeUiState(), Settings(), HomeActions.None) }
}

@Preview(widthDp = 960, heightDp = 540, showBackground = true)
@Composable
private fun HomeLandscapePreview() {
    MaterialDriveTheme(dark = true) { HomeScreen(HomeUiState(speed = 0), Settings(units = UnitSystem.MILES), HomeActions.None) }
}
