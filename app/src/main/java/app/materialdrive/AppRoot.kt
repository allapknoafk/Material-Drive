package app.materialdrive

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import app.materialdrive.core.icon.IconSwitcher
import app.materialdrive.ui.components.Haptics
import app.materialdrive.ui.components.LocalAnimated
import app.materialdrive.ui.components.LocalHaptics
import app.materialdrive.ui.drive.RippleBox
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.input.InputMode
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.materialdrive.core.demo.DemoDrive
import app.materialdrive.core.handoff.handoffIntent
import app.materialdrive.core.media.openNotificationAccessSettings
import app.materialdrive.core.nav.Place
import app.materialdrive.core.map.LocalMapStyles
import app.materialdrive.core.map.MapStyles
import app.materialdrive.core.settings.Servers
import app.materialdrive.core.settings.Settings
import app.materialdrive.ui.drive.DriveActions
import app.materialdrive.ui.drive.DriveScreen
import app.materialdrive.ui.drive.DriveViewModel
import app.materialdrive.ui.home.HomeActions
import app.materialdrive.ui.home.HomeScreen
import app.materialdrive.ui.home.HomeViewModel
import app.materialdrive.ui.settings.SettingsScreen
import app.materialdrive.ui.theme.MaterialDriveTheme
import kotlinx.coroutines.launch

enum class Screen { HOME, DRIVE, SETTINGS }

/** Every screen change ripples except to and from Settings. */
fun shouldRippleScreen(from: Screen?, to: Screen): Boolean =
    from != Screen.SETTINGS && to != Screen.SETTINGS

/** Starting a drive ripples without the see-through fade, so the map dropping in stays solid. */
fun shouldStaySolid(from: Screen?, to: Screen): Boolean = to == Screen.DRIVE

/** Time for a button's press and first bounce to show before the screen it opens replaces it. */
private const val NAV_AFTER_PRESS_MS = 200L

private fun hasLocation(context: Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

/** Navigation, the location permission flow, and wiring of view models to screens. */
@Composable
fun AppRoot(container: AppContainer, homeVm: HomeViewModel, driveVm: DriveViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = Settings())
    val iconSwitcher = remember(context) { IconSwitcher(context.applicationContext) }
    var appIcon by remember { mutableStateOf(iconSwitcher.current()) }
    val media by container.media.state.collectAsStateWithLifecycle()

    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    var locationGranted by remember { mutableStateOf(hasLocation(context)) }
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }

    // Whatever the answer, carry on: Drive mode explains a missing permission itself.
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        locationGranted = granted
        pending?.invoke()
        pending = null
    }

    fun withLocation(action: () -> Unit) {
        if (hasLocation(context)) {
            locationGranted = true
            action()
        } else {
            pending = action
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    fun go(to: Screen, before: () -> Unit = {}) {
        scope.launch {
            delay(NAV_AFTER_PRESS_MS)
            before()
            screen = to
        }
    }

    fun startDrive(place: Place?) = withLocation {
        driveVm.start(place)
        go(Screen.DRIVE)
    }

    fun leaveDrive() = go(Screen.HOME) { driveVm.endDrive() }

    fun updateSettings(transform: (Settings) -> Settings) {
        scope.launch { container.settings.update(transform) }
    }

    BackHandler(enabled = screen != Screen.HOME) {
        if (screen == Screen.DRIVE) leaveDrive() else screen = Screen.HOME
    }

    // A Drive screen restored after the process died has no drive behind it.
    LaunchedEffect(screen) {
        if (screen == Screen.DRIVE && !driveVm.isRunning) screen = Screen.HOME
    }
    LaunchedEffect(screen, locationGranted) {
        if (screen == Screen.HOME && locationGranted) homeVm.startPreview() else homeVm.stopPreview()
    }

    // With a knob or keyboard in use, whenever the screen or the Drive layout changes the control that was
    // highlighted is gone and Android sends no more arrow keys to anyone. Put the highlight on the first
    // control again so the knob keeps working. (Touch use is left alone: nothing is highlighted.)
    val focusManager = LocalFocusManager.current
    val inputModeManager = LocalInputModeManager.current
    val driveUi by driveVm.ui.collectAsStateWithLifecycle()
    val drivePanel by remember { derivedStateOf { driveUi.panel } }
    LaunchedEffect(screen, drivePanel) {
        delay(250) // let the new screen lay out first
        if (inputModeManager.inputMode == InputMode.Keyboard) focusManager.moveFocus(FocusDirection.Next)
    }

    val haptics = remember { Haptics(context) }
    haptics.enabled = settings.haptics

    MaterialDriveTheme(dark = settings.dark, colorway = settings.colorway, amoled = settings.amoled) {
        CompositionLocalProvider(
            LocalHaptics provides haptics,
            LocalAnimated provides settings.animated,
            LocalMapStyles provides MapStyles(Servers.mapStyleLight(settings), Servers.mapStyleDark(settings)),
        ) {
        RippleBox(key = screen, animated = settings.animated, modifier = Modifier.fillMaxSize(), plays = ::shouldRippleScreen, solid = ::shouldStaySolid) {
        when (screen) {
            Screen.HOME -> {
                val state by homeVm.ui.collectAsStateWithLifecycle()
                HomeScreen(
                    state = state,
                    settings = settings,
                    actions = HomeActions(
                        onQueryChange = homeVm::onQueryChange,
                        onSearch = homeVm::search,
                        onSelect = homeVm::select,
                        onMaterialDrive = { startDrive(if (settings.demo) DemoDrive.destination else null) },
                        onDriveInStyle = { state.selected?.let { startDrive(it) } },
                        onOpenInMapApp = { place ->
                            runCatching { context.startActivity(handoffIntent(place, settings.mapApp)) }
                        },
                        onOpenSettings = { go(Screen.SETTINGS) },
                        onMapApp = { app -> updateSettings { it.copy(mapApp = app) } },
                        onDark = { v -> updateSettings { it.copy(dark = v) } },
                        onAnimated = { v -> updateSettings { it.copy(animated = v) } },
                        media = DriveActions(
                            onPanel = {}, onEnd = {},
                            onPlay = homeVm::play, onPause = homeVm::pause, onNext = homeVm::next, onPrevious = homeVm::previous,
                            onGrantMusicAccess = { openNotificationAccessSettings(context) }, onRetryRoute = {},
                        ),
                    ),
                )
            }
            Screen.DRIVE -> {
                val ui by driveVm.ui.collectAsStateWithLifecycle()
                DriveScreen(
                    ui = ui,
                    units = settings.units,
                    animated = settings.animated,
                    driveView = settings.driveView,
                    actions = DriveActions(
                        onPanel = driveVm::setPanel,
                        onEnd = ::leaveDrive,
                        onPlay = driveVm::play, onPause = driveVm::pause, onNext = driveVm::next, onPrevious = driveVm::previous,
                        onGrantMusicAccess = { openNotificationAccessSettings(context) },
                        onRetryRoute = driveVm::retryRoute,
                        onZoomIn = driveVm::zoomIn,
                        onZoomOut = driveVm::zoomOut,
                        onToggleHeading = driveVm::toggleHeadingUp,
                        onToggleTilt = driveVm::toggleTilt,
                    ),
                )
            }
            Screen.SETTINGS -> SettingsScreen(
                settings = settings,
                onChange = ::updateSettings,
                hasMusicAccess = media.hasAccess,
                onGrantMusicAccess = { openNotificationAccessSettings(context) },
                onBack = { go(Screen.HOME) },
                appIcon = appIcon,
                onAppIcon = { icon -> iconSwitcher.set(icon); appIcon = icon },
            )
        }
        }
        }
    }
}
