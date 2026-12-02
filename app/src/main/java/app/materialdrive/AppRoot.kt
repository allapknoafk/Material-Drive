package app.materialdrive

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.materialdrive.core.demo.DemoDrive
import app.materialdrive.core.handoff.handoffIntent
import app.materialdrive.core.icon.IconSwitcher
import app.materialdrive.core.map.LocalMapStyles
import app.materialdrive.core.map.LocalMarkerStyle
import app.materialdrive.core.map.mapStylesFor
import app.materialdrive.core.media.openNotificationAccessSettings
import app.materialdrive.core.nav.Place
import app.materialdrive.core.places.dialUri
import app.materialdrive.core.places.webSearchUrl
import app.materialdrive.core.places.websiteUri
import app.materialdrive.core.settings.Settings
import app.materialdrive.core.settings.UiStyle
import app.materialdrive.ui.components.Haptics
import app.materialdrive.ui.components.LocalAnimated
import app.materialdrive.ui.components.LocalHaptics
import app.materialdrive.ui.components.ScreenTransition
import app.materialdrive.ui.drive.DriveActions
import app.materialdrive.ui.drive.DriveScreen
import app.materialdrive.ui.drive.DriveViewModel
import app.materialdrive.ui.drive.ModernDrive
import app.materialdrive.ui.home.HomeActions
import app.materialdrive.ui.home.HomeScreen
import app.materialdrive.ui.home.HomeUiState
import app.materialdrive.ui.home.HomeViewModel
import app.materialdrive.ui.home.ModernHome
import app.materialdrive.ui.places.DriveSearchSheet
import app.materialdrive.ui.settings.SettingsScreen
import app.materialdrive.ui.theme.MaterialDriveTheme
import app.materialdrive.ui.theme.navDelayMs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Screen { HOME, DRIVE, SETTINGS }

fun shouldRippleScreen(from: Screen?, to: Screen): Boolean =
    from != Screen.SETTINGS && to != Screen.SETTINGS

fun shouldStaySolid(from: Screen?, to: Screen): Boolean = to == Screen.DRIVE

private fun hasLocation(context: Context) =
    ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED

private fun isInstalled(context: Context, pkg: String): Boolean = try {
    context.packageManager.getPackageInfo(pkg, 0)
    true
} catch (e: PackageManager.NameNotFoundException) {
    false
}

private fun startIfHandled(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // Nothing on the phone opens this link, so the tap does nothing.
    }
}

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
            delay(navDelayMs(settings.style))
            before()
            screen = to
        }
    }

    fun startDrive(place: Place?) = withLocation {
        driveVm.start(place)
        go(Screen.DRIVE)
    }

    fun leaveDrive() = go(Screen.HOME) { driveVm.endDrive() }

    fun open(action: String, uri: String) {
        startIfHandled(context, Intent(action, Uri.parse(uri)))
    }

    fun updateSettings(transform: (Settings) -> Settings) {
        scope.launch { container.settings.update(transform) }
    }

    fun homeActions(state: HomeUiState) = HomeActions(
        onQueryChange = homeVm::onQueryChange,
        onSearch = homeVm::search,
        onSelect = homeVm::select,
        onMaterialDrive = { startDrive(if (settings.demo) DemoDrive.destination else null) },
        onDriveInStyle = { state.selected?.let { startDrive(it) } },
        onOpenInMapApp = { place ->
            val installed = { pkg: String -> isInstalled(context, pkg) }
            startIfHandled(context, handoffIntent(place, settings.mapApp, installed))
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
        onOpenCategory = homeVm::openCategory,
        onCloseNearby = homeVm::closeNearby,
        onFilterChange = homeVm::onFilterChange,
        onSelectNearby = homeVm::selectNearby,
        onClearPlace = homeVm::clearPlace,
        onLoadReviews = homeVm::loadReviews,
        onCall = { phone -> open(Intent.ACTION_DIAL, dialUri(phone)) },
        onWebsite = { raw -> websiteUri(raw)?.let { open(Intent.ACTION_VIEW, it) } },
        onWebSearch = { place -> open(Intent.ACTION_VIEW, webSearchUrl(place)) },
    )

    BackHandler(enabled = screen != Screen.HOME) {
        if (screen == Screen.DRIVE) leaveDrive() else screen = Screen.HOME
    }

    LaunchedEffect(screen) {
        if (screen == Screen.DRIVE && !driveVm.isRunning) screen = Screen.HOME
    }
    LaunchedEffect(screen, locationGranted) {
        if (screen == Screen.HOME && locationGranted) homeVm.startPreview() else homeVm.stopPreview()
    }

    val focusManager = LocalFocusManager.current
    val inputModeManager = LocalInputModeManager.current
    val driveUi by driveVm.ui.collectAsStateWithLifecycle()
    val drivePanel by remember { derivedStateOf { driveUi.panel } }
    // After a screen change the focused control is gone, so the knob would stop working.
    LaunchedEffect(screen, drivePanel) {
        delay(250) // let the new screen lay out first
        if (inputModeManager.inputMode == InputMode.Keyboard) focusManager.moveFocus(FocusDirection.Next)
    }

    val haptics = remember { Haptics(context) }
    haptics.enabled = settings.haptics

    val view = LocalView.current
    // The status bar sits on a scrim in the app's theme, which can differ from the system's.
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !settings.dark
    }
    MaterialDriveTheme(
        dark = settings.dark,
        colorway = settings.colorway,
        amoled = settings.amoled,
        style = settings.style,
    ) {
        CompositionLocalProvider(
            LocalHaptics provides haptics,
            LocalAnimated provides settings.animated,
            LocalMapStyles provides mapStylesFor(settings),
            LocalMarkerStyle provides settings.marker,
        ) {
        ScreenTransition(
            key = screen,
            animated = settings.animated,
            modifier = Modifier.fillMaxSize(),
            plays = ::shouldRippleScreen,
            solid = ::shouldStaySolid,
        ) { shown ->
        when (shown) {
            Screen.HOME -> {
                val state by homeVm.ui.collectAsStateWithLifecycle()
                if (settings.style == UiStyle.MODERN) {
                    ModernHome(state = state, settings = settings, actions = homeActions(state))
                } else {
                    HomeScreen(state = state, settings = settings, actions = homeActions(state))
                }
            }
            Screen.DRIVE -> {
                val ui by driveVm.ui.collectAsStateWithLifecycle()
                var searching by rememberSaveable { mutableStateOf(false) }
                val driveActions = DriveActions(
                    onPanel = driveVm::setPanel,
                    onEnd = ::leaveDrive,
                    onPlay = driveVm::play,
                    onPause = driveVm::pause,
                    onNext = driveVm::next,
                    onPrevious = driveVm::previous,
                    onGrantMusicAccess = { openNotificationAccessSettings(context) },
                    onRetryRoute = driveVm::retryRoute,
                    onZoomIn = driveVm::zoomIn,
                    onZoomOut = driveVm::zoomOut,
                    onToggleHeading = driveVm::toggleHeadingUp,
                    onToggleTilt = driveVm::toggleTilt,
                    onUserPan = driveVm::onUserPan,
                    onRecenter = driveVm::recenter,
                    onSearch = {
                        ui.position?.let(homeVm::setPosition)
                        searching = true
                    },
                )
                Box(Modifier.fillMaxSize()) {
                    if (settings.style == UiStyle.MODERN) {
                        ModernDrive(ui = ui, units = settings.units, actions = driveActions, marker = settings.marker)
                    } else {
                        DriveScreen(
                            ui = ui,
                            units = settings.units,
                            animated = settings.animated,
                            driveView = settings.driveView,
                            actions = driveActions,
                        )
                    }
                    val home by homeVm.ui.collectAsStateWithLifecycle()
                    DriveSearchSheet(
                        open = searching,
                        state = home,
                        units = settings.units,
                        mapApp = settings.mapApp,
                        actions = homeActions(home),
                        onPick = { place ->
                            driveVm.changeDestination(place)
                            searching = false
                        },
                        onClose = { searching = false },
                    )
                }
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
