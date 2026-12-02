package app.materialdrive.ui.places

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PinDrop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.materialdrive.core.nav.Place
import app.materialdrive.core.settings.MapApp
import app.materialdrive.core.units.UnitSystem
import app.materialdrive.ui.components.DriveButton
import app.materialdrive.ui.components.DriveButtonStyle
import app.materialdrive.ui.components.LocalAnimated
import app.materialdrive.ui.home.HomeActions
import app.materialdrive.ui.home.HomeUiState
import app.materialdrive.ui.home.onChip
import app.materialdrive.ui.theme.MaterialDriveTheme
import app.materialdrive.ui.theme.Space

private val SheetCorner = 28.dp
private val FieldHeight = 48.dp

@Composable
fun DriveSearchSheet(
    open: Boolean,
    state: HomeUiState,
    units: UnitSystem,
    mapApp: MapApp,
    actions: HomeActions,
    onPick: (Place) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = open, onBack = onClose)
    val animated = LocalAnimated.current
    Box(modifier.fillMaxSize()) {
        AnimatedVisibility(
            open,
            enter = if (animated) fadeIn() else EnterTransition.None,
            exit = if (animated) fadeOut() else ExitTransition.None,
        ) {
            Box(
                Modifier.fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.4f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClose,
                    ),
            )
        }
        AnimatedVisibility(
            open,
            enter = if (animated) slideInVertically { it } else EnterTransition.None,
            exit = if (animated) slideOutVertically { it } else ExitTransition.None,
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = SheetCorner, topEnd = SheetCorner),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().fillMaxHeight(0.88f),
            ) {
                SheetContent(state, units, mapApp, actions, onPick, onClose)
            }
        }
    }
}

@Composable
private fun SheetContent(
    state: HomeUiState,
    units: UnitSystem,
    mapApp: MapApp,
    actions: HomeActions,
    onPick: (Place) -> Unit,
    onClose: () -> Unit,
) {
    Column(
        Modifier
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(Space.l),
        verticalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            SearchField(
                value = state.query,
                onValueChange = actions.onQueryChange,
                placeholder = "Where to?",
                onSubmit = {
                    if (state.category != null) actions.onCloseNearby()
                    actions.onSearch()
                },
                height = FieldHeight,
                modifier = Modifier.weight(1f),
            )
            DriveButton(
                onClick = onClose, icon = Icons.Rounded.Close, contentDescription = "Close search",
                style = DriveButtonStyle.Tonal, height = FieldHeight, width = FieldHeight,
            )
        }
        CategoryChips(state.category, { onChip(state, actions, it) }, Modifier.fillMaxWidth())
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Results(state, units, mapApp, actions, onPick)
        }
    }
}

@Composable
private fun Results(
    state: HomeUiState,
    units: UnitSystem,
    mapApp: MapApp,
    actions: HomeActions,
    onPick: (Place) -> Unit,
) {
    val place = state.place
    val error = state.error
    val fill = Modifier.fillMaxSize()
    when {
        place != null -> PlaceDetails(
            place,
            state.reviews,
            units,
            mapApp,
            actions,
            { onPick(Place(place.name, place.at)) },
            fill,
        )
        state.category != null -> NearbyList(state, units, actions.onFilterChange, actions.onSelectNearby, fill)
        state.results.isNotEmpty() -> LazyColumn(fill, verticalArrangement = Arrangement.spacedBy(Space.s)) {
            items(state.results) { result ->
                DriveButton(
                    onClick = { onPick(result) }, label = result.name, icon = Icons.Rounded.PinDrop,
                    style = DriveButtonStyle.Tonal, height = FieldHeight, modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        state.searching -> Hint("Searching…")
        error != null -> Hint(failureMessage(error))
        else -> Hint("Search for a place, or pick a category.")
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Space.xs),
    )
}

@Preview(widthDp = 411, heightDp = 892, showBackground = true)
@Composable
private fun DriveSearchSheetPreview() {
    MaterialDriveTheme(dark = true) {
        DriveSearchSheet(
            open = true,
            state = HomeUiState(),
            units = UnitSystem.MILES,
            mapApp = MapApp.ORGANIC_MAPS,
            actions = HomeActions.None,
            onPick = {},
            onClose = {},
        )
    }
}
