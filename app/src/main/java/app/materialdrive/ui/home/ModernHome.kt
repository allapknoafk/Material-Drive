package app.materialdrive.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PinDrop
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.materialdrive.core.map.HOME_ZOOM
import app.materialdrive.core.map.MapSurface
import app.materialdrive.core.media.MediaState
import app.materialdrive.core.media.mapPlayback
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.Place
import app.materialdrive.core.places.NearbyPlace
import app.materialdrive.core.settings.Settings
import app.materialdrive.core.settings.UiStyle
import app.materialdrive.core.trip.TripSnapshot
import app.materialdrive.core.units.UnitSystem
import app.materialdrive.ui.components.DriveButton
import app.materialdrive.ui.components.DriveButtonStyle
import app.materialdrive.ui.components.MapPillItemSize
import app.materialdrive.ui.components.ModernSheet
import app.materialdrive.ui.components.ReadoutShape
import app.materialdrive.ui.components.ReadoutTone
import app.materialdrive.ui.components.RoundIconButton
import app.materialdrive.ui.components.SpeedReadout
import app.materialdrive.ui.components.knobFocus
import app.materialdrive.ui.drive.DriveActions
import app.materialdrive.ui.drive.MusicEmpty
import app.materialdrive.ui.drive.TopScrim
import app.materialdrive.ui.drive.musicEmpty
import app.materialdrive.ui.places.CategoryChips
import app.materialdrive.ui.places.HomeDriveButton
import app.materialdrive.ui.places.NearbyList
import app.materialdrive.ui.places.OpenInButton
import app.materialdrive.ui.places.PlaceDetails
import app.materialdrive.ui.places.PlaceRow
import app.materialdrive.ui.places.SearchField
import app.materialdrive.ui.places.failureMessage
import app.materialdrive.ui.theme.MaterialDriveTheme
import app.materialdrive.ui.theme.Space
import app.materialdrive.ui.theme.screenMargin

private val SheetWidth = 360.dp
private val RowHeight = 48.dp
private val RowCorner = 14.dp

@Composable
fun ModernHome(state: HomeUiState, settings: Settings, actions: HomeActions, modifier: Modifier = Modifier) {
    val config = LocalConfiguration.current
    val landscape = config.screenWidthDp > config.screenHeightDp
    val large = config.smallestScreenWidthDp >= 600
    val margin = when {
        !landscape -> screenMargin(config.smallestScreenWidthDp)
        large -> Space.xl
        else -> Space.l
    }
    val map = rememberMapControl(state)
    val filtered = remember(state.nearby, state.filter) { state.filtered }
    val pins = homePins(state, filtered)

    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var typing by remember { mutableStateOf(false) }
    val expanded = searchOpen || state.category != null || state.place != null
    val openSearch = {
        if (state.category != null) actions.onCloseNearby()
        typing = true
        searchOpen = true
    }
    val collapse = {
        typing = false
        searchOpen = false
    }
    val close = {
        if (state.place != null) actions.onClearPlace()
        if (state.category != null) actions.onCloseNearby()
        collapse()
    }
    val step = backStep(state, searchOpen)
    val back = { step?.let { runBackStep(it, actions, collapse) } ?: Unit }
    BackHandler(enabled = step != null && !expanded, onBack = back)

    val density = LocalDensity.current
    var sheetHeight by remember { mutableStateOf(0.dp) }
    val safe = WindowInsets.safeDrawing
    val besideSheet = if (landscape) SheetWidth + margin else 0.dp
    val sides = safe.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    val attribution = if (landscape) {
        sides.add(WindowInsets(left = margin + besideSheet))
    } else {
        sides.add(WindowInsets(bottom = sheetHeight + margin))
    }
    // Fitted points stay clear of the top row and of the card below or beside the map.
    val insets = safe.asPaddingValues()
    val fitTop = insets.calculateTopPadding() + margin + MapPillItemSize
    val fitBottom = if (landscape) 0.dp else insets.calculateBottomPadding() + margin + sheetHeight

    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize()) {
            MapSurface(
                state.position, null, null, Modifier.fillMaxSize(), zoom = HOME_ZOOM,
                following = map.following, onUserPan = map.onUserPan,
                pins = pins, selectedPin = homeSelectedPin(state),
                onPin = { id -> filtered.firstOrNull { it.id == id }?.let(actions.onSelectNearby) },
                fit = map.fit, fitTopInset = fitTop, fitStartInset = besideSheet, fitBottomInset = fitBottom,
                attributionInsets = attribution,
            )
            TopScrim(Modifier.align(Alignment.TopCenter))
            Box(Modifier.fillMaxSize().windowInsetsPadding(safe).padding(margin)) {
                val speed = @Composable {
                    SpeedReadout(state.speed, settings.units, ReadoutTone.NORMAL, ReadoutShape.PILL)
                }
                val gear = @Composable { RoundIconButton(Icons.Rounded.Settings, "Settings", actions.onOpenSettings) }
                val sheet = @Composable { sheetModifier: Modifier ->
                    ModernSheet(
                        expanded = expanded,
                        onCollapse = back,
                        collapsed = { Collapsed(state, settings, actions, openSearch) },
                        full = {
                            Full(state, settings, actions, filtered, typing, close) { picked ->
                                actions.onSelect(picked)
                                collapse()
                            }
                        },
                        modifier = sheetModifier,
                    )
                }
                if (landscape) {
                    Box(Modifier.align(Alignment.TopEnd)) { gear() }
                    Column(
                        Modifier.align(Alignment.TopStart).width(SheetWidth),
                        verticalArrangement = Arrangement.spacedBy(Space.s),
                    ) {
                        speed()
                        sheet(Modifier.fillMaxWidth())
                    }
                    if (!map.following) Recenter(map.onRecenter, Modifier.align(Alignment.BottomEnd))
                } else {
                    Row(
                        Modifier.align(Alignment.TopStart).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        speed()
                        Spacer(Modifier.weight(1f))
                        gear()
                    }
                    Column(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(Space.s),
                    ) {
                        if (!map.following && !expanded) Recenter(map.onRecenter)
                        val measure = Modifier.onSizeChanged {
                            if (!expanded) sheetHeight = with(density) { it.height.toDp() }
                        }
                        sheet(Modifier.fillMaxWidth().then(measure))
                    }
                }
            }
        }
    }
}

@Composable
private fun Recenter(onClick: () -> Unit, modifier: Modifier = Modifier) {
    RoundIconButton(Icons.Rounded.MyLocation, "Recenter", onClick, modifier)
}

@Composable
private fun ColumnScope.Collapsed(state: HomeUiState, settings: Settings, actions: HomeActions, onSearch: () -> Unit) {
    val picked = state.selected
    if (picked == null) {
        RaisedRow(onSearch) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "Where to?",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        PickedRow(picked, onSearch, onClear = { actions.onQueryChange("") })
    }
    // Filled chips keep their labels readable on the see-through card.
    CategoryChips(state.category, { onChip(state, actions, it) }, Modifier.fillMaxWidth(), floating = true)
    HomeDriveButton(picked, actions)
    if (picked != null) {
        OpenInButton(picked, settings.mapApp, actions.onOpenInMapApp, actions.onMapApp, Modifier.fillMaxWidth())
    }
    Text(
        homeStatsLine(state.lastTrip, state.lifetimeMeters, settings.units),
        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
        maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = Space.xs),
    )
    MusicRow(state.media, actions.media)
}

@Composable
private fun RaisedRow(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(RowCorner),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxWidth().heightIn(min = RowHeight).knobFocus(RowCorner),
    ) {
        Row(
            Modifier.padding(horizontal = Space.l, vertical = Space.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) { content() }
    }
}

@Composable
private fun PickedRow(place: Place, onOpen: () -> Unit, onClear: () -> Unit) {
    val (name, address) = resultLines(place.name)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        RaisedRow(onOpen, Modifier.weight(1f)) {
            Icon(Icons.Rounded.PinDrop, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (address.isNotEmpty()) {
                    Text(
                        address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        SmallRound(Icons.Rounded.Close, "Clear destination", onClear)
    }
}

@Composable
internal fun MusicRow(media: MediaState, actions: DriveActions, onOpen: (() -> Unit)? = null) {
    val empty = musicEmpty(media)
    Row(
        Modifier.fillMaxWidth().heightIn(min = RowHeight).padding(start = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Icon(Icons.Rounded.MusicNote, contentDescription = null)
        val text = when (empty) {
            MusicEmpty.NONE -> listOfNotNull(media.title, media.artist).joinToString(" — ")
            MusicEmpty.PLAY_SOMETHING -> "Play something"
            MusicEmpty.GRANT_ACCESS -> "Show what's playing"
        }
        val open = if (onOpen == null) {
            Modifier
        } else {
            Modifier.clip(RoundedCornerShape(RowCorner))
                .knobFocus(RowCorner)
                .clickable(onClick = onOpen)
                .padding(vertical = Space.m)
        }
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).then(open),
        )
        when (empty) {
            MusicEmpty.GRANT_ACCESS -> DriveButton(
                onClick = actions.onGrantMusicAccess,
                label = "Grant access",
                style = DriveButtonStyle.Tonal,
                height = RowHeight,
            )
            MusicEmpty.PLAY_SOMETHING -> SmallRound(Icons.Rounded.PlayArrow, "Play", actions.onPlay)
            MusicEmpty.NONE -> {
                SmallRound(
                    if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    if (media.isPlaying) "Pause" else "Play",
                    if (media.isPlaying) actions.onPause else actions.onPlay,
                )
                SmallRound(Icons.Rounded.SkipNext, "Next", actions.onNext)
            }
        }
    }
}

@Composable
private fun SmallRound(icon: ImageVector, description: String, onClick: () -> Unit) {
    DriveButton(
        onClick = onClick, icon = icon, contentDescription = description,
        style = DriveButtonStyle.Tonal, height = MapPillItemSize, width = MapPillItemSize,
    )
}

@Composable
private fun ColumnScope.Full(
    state: HomeUiState,
    settings: Settings,
    actions: HomeActions,
    filtered: List<NearbyPlace>,
    typing: Boolean,
    onClose: () -> Unit,
    onPick: (Place) -> Unit,
) {
    val category = state.category
    val place = state.place
    val error = state.error
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        SmallRound(Icons.Rounded.Close, "Close", onClose)
        if (category == null) {
            SearchField(
                value = state.query,
                onValueChange = actions.onQueryChange,
                placeholder = "Where to?",
                onSubmit = actions.onSearch,
                startEditing = typing,
                modifier = Modifier.weight(1f),
            )
        } else {
            Text(category.label, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        }
    }
    CategoryChips(category, { onChip(state, actions, it) }, Modifier.fillMaxWidth())
    val body = Modifier.weight(1f).fillMaxWidth()
    when {
        place != null -> PlaceDetails(
            place,
            state.reviews,
            settings.units,
            settings.mapApp,
            actions,
            actions.onDriveInStyle,
            body,
        )
        category != null -> NearbyList(
            state,
            settings.units,
            actions.onFilterChange,
            actions.onSelectNearby,
            body,
            filtered,
        )
        state.results.isNotEmpty() -> Results(state.results, onPick, body)
        state.searching -> Status("Searching…")
        error != null -> Status(failureMessage(error))
    }
}

@Composable
private fun Results(results: List<Place>, onPick: (Place) -> Unit, modifier: Modifier) {
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(Space.s)) {
        items(results) { result ->
            val (name, address) = resultLines(result.name)
            PlaceRow(name = name, subtitle = address, selected = false, onClick = { onPick(result) })
        }
    }
}

@Composable
private fun Status(text: String) {
    Text(
        text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Space.xs),
    )
}

private val previewState = HomeUiState(
    speed = 34,
    lastTrip = TripSnapshot(19_956.0, 1_440_000, null),
    lifetimeMeters = 1_937_664.0,
    media = mapPlayback("Harvest Moon", "Neil Young", true, 0, 0, hasAccess = true),
)

@Preview(widthDp = 411, heightDp = 892, showBackground = true)
@Composable
private fun ModernHomeLightPreview() {
    MaterialDriveTheme(dark = false, style = UiStyle.MODERN) {
        ModernHome(previewState, Settings(units = UnitSystem.MILES, style = UiStyle.MODERN), HomeActions.None)
    }
}

@Preview(widthDp = 411, heightDp = 892, showBackground = true)
@Composable
private fun ModernHomePickedPreview() {
    val picked = Place("Big Sur Bakery, Highway 1, Big Sur, California", LatLon(36.27, -121.8))
    MaterialDriveTheme(dark = true, style = UiStyle.MODERN) {
        ModernHome(
            previewState.copy(selected = picked, query = picked.name),
            Settings(style = UiStyle.MODERN),
            HomeActions.None,
        )
    }
}

@Preview(widthDp = 892, heightDp = 411, showBackground = true)
@Composable
private fun ModernHomeLandscapePreview() {
    MaterialDriveTheme(dark = true, amoled = true, style = UiStyle.MODERN) {
        ModernHome(HomeUiState(), Settings(style = UiStyle.MODERN), HomeActions.None)
    }
}
