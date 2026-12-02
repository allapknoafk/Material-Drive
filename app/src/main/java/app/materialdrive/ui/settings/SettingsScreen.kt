package app.materialdrive.ui.settings

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.materialdrive.core.icon.AppIcon
import app.materialdrive.core.map.markerBitmap
import app.materialdrive.core.settings.Colorway
import app.materialdrive.core.settings.DriveView
import app.materialdrive.core.settings.MapApp
import app.materialdrive.core.settings.MarkerStyle
import app.materialdrive.core.settings.Servers
import app.materialdrive.core.settings.Settings
import app.materialdrive.core.settings.ThemeMode
import app.materialdrive.core.settings.UiStyle
import app.materialdrive.core.settings.themeOf
import app.materialdrive.core.settings.withTheme
import app.materialdrive.core.units.UnitSystem
import app.materialdrive.core.units.speedLabel
import app.materialdrive.ui.components.DriveButton
import app.materialdrive.ui.components.DriveButtonStyle
import app.materialdrive.ui.drive.convertSpeedAlert
import app.materialdrive.ui.drive.speedAlertChoices
import app.materialdrive.ui.theme.LocalUiStyle
import app.materialdrive.ui.theme.MaterialDriveTheme
import app.materialdrive.ui.theme.Space
import app.materialdrive.ui.theme.screenMargin
import app.materialdrive.ui.theme.swatchFor
import app.materialdrive.ui.theme.systemAccentHue

@Composable
fun SettingsScreen(
    settings: Settings,
    onChange: ((Settings) -> Settings) -> Unit,
    hasMusicAccess: Boolean,
    onGrantMusicAccess: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    appIcon: AppIcon = AppIcon.DEFAULT,
    onAppIcon: (AppIcon) -> Unit = {},
) {
    var keyText by remember { mutableStateOf(settings.orsKey) }
    val expressive = LocalUiStyle.current == UiStyle.EXPRESSIVE
    val margin = screenMargin(LocalConfiguration.current.smallestScreenWidthDp)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val helpStyle = MaterialTheme.typography.bodyMedium

    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(margin),
            verticalArrangement = Arrangement.spacedBy(Space.xl),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                DriveButton(
                    onClick = onBack, icon = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back",
                    style = DriveButtonStyle.Tonal, height = 48.dp, width = 48.dp,
                )
                Text("Settings", style = MaterialTheme.typography.headlineMedium)
            }

            SettingsSection("Look") {
                SettingsRow {
                    ChoiceRow(UiStyle.entries, settings.style, { it.label }) { v -> onChange { it.copy(style = v) } }
                }
                SettingsRow {
                    ChoiceRow(ThemeMode.entries, themeOf(settings.dark, settings.amoled), { it.label }) { v ->
                        onChange { it.withTheme(v) }
                    }
                }
                if (expressive) {
                    SettingsRow {
                        val context = LocalContext.current
                        val hasWallpaperColors = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                        ChoiceRow(
                            options = Colorway.entries.filter { it != Colorway.WALLPAPER || hasWallpaperColors },
                            selected = settings.colorway,
                            label = { it.label },
                            onSelect = { v -> onChange { it.copy(colorway = v) } },
                            leading = { way ->
                                val swatch = swatchFor(way, settings.dark, systemAccentHue(context))
                                Box(Modifier.size(18.dp).clip(CircleShape).background(swatch))
                            },
                            chips = true,
                        )
                    }
                }
            }

            SettingsSection("Location marker") {
                val body = MaterialTheme.colorScheme.primary.toArgb()
                val detail = MaterialTheme.colorScheme.onPrimary.toArgb()
                SettingsRow {
                    ChoiceRow(
                        options = MarkerStyle.entries,
                        selected = settings.marker,
                        label = { it.label },
                        onSelect = { v -> onChange { it.copy(marker = v) } },
                        leading = { style ->
                            val preview = remember(
                                style,
                                body,
                                detail,
                            ) { markerBitmap(style, body, detail).asImageBitmap() }
                            Image(preview, contentDescription = null, modifier = Modifier.size(32.dp))
                        },
                    )
                }
            }

            SettingsSection("Directions") {
                SettingsRow {
                    OutlinedTextField(
                        value = keyText,
                        onValueChange = { keyText = it; onChange { s -> s.copy(orsKey = it) } },
                        label = { Text("openrouteservice key") },
                        supportingText = {
                            Text(
                                if (Servers.customRouting(settings)) "Leave blank if your own server has no key."
                                else "Free key from openrouteservice.org. Directions need it.",
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                ToggleSetting("Voice prompts", settings.voice) { v -> onChange { it.copy(voice = v) } }
            }

            SettingsSection("Units") {
                SettingsRow {
                    ChoiceRow(
                        options = listOf(UnitSystem.MILES, UnitSystem.KM),
                        selected = settings.units,
                        label = { if (it == UnitSystem.MILES) "Miles · mph" else "Kilometers · km/h" },
                        onSelect = { units ->
                            onChange {
                                it.copy(units = units, speedAlert = convertSpeedAlert(it.speedAlert, it.units, units))
                            }
                        },
                    )
                }
            }

            SettingsSection("Speed alert") {
                SettingsRow {
                    Text(
                        if (expressive) {
                            "The speed ring turns to the warning color " +
                                "and the screen gives a small shake when you go over."
                        } else {
                            "The speed turns to the warning color when you go over."
                        },
                        style = helpStyle, color = muted,
                    )
                    ChoiceGrid(
                        options = listOf(0) + speedAlertChoices(settings.units),
                        columns = 3,
                        selected = settings.speedAlert,
                        label = { if (it == 0) "Off" else "$it ${speedLabel(settings.units)}" },
                        onSelect = { v -> onChange { it.copy(speedAlert = v) } },
                    )
                }
            }

            if (expressive) {
                SettingsSection("Drive screen") {
                    SettingsRow {
                        Text(
                            "What fills the left side of Drive mode. " +
                                "Tapping the speed ring always opens full-screen progress and stats.",
                            style = helpStyle, color = muted,
                        )
                        ChoiceRow(
                            DriveView.entries,
                            settings.driveView,
                            { it.label },
                            chips = true,
                        ) { v -> onChange { it.copy(driveView = v) } }
                    }
                }
            }

            SettingsSection("Open destinations in") {
                SettingsRow {
                    ChoiceRow(MapApp.entries, settings.mapApp, { it.label }) { v -> onChange { it.copy(mapApp = v) } }
                }
            }

            SettingsSection("App icon") {
                SettingsRow {
                    ChoiceRow(
                        options = AppIcon.entries,
                        selected = appIcon,
                        label = { it.label },
                        onSelect = onAppIcon,
                        leading = { icon ->
                            Box(Modifier.size(18.dp).clip(CircleShape).background(Color(icon.swatch)))
                        },
                        chips = true,
                    )
                    Text(
                        "Your home screen may take a few seconds to show the new icon.",
                        color = muted,
                        style = helpStyle,
                    )
                }
            }

            SettingsSection("Feel") {
                ToggleSetting(
                    "Haptics (buzz on taps and ripples)",
                    settings.haptics,
                ) { v -> onChange { it.copy(haptics = v) } }
                if (expressive) {
                    ToggleSetting("Animated mode", settings.animated) { v -> onChange { it.copy(animated = v) } }
                }
            }

            SettingsSection("Demo drive") {
                SettingsRow {
                    Text(
                        "Replays a scripted drive on Highway 1 in Big Sur, " +
                            "with a speeding burst, a GPS dropout and a turn, " +
                            "so you can try the app indoors with no GPS or key. " +
                            "Start it with Drive on the Home screen. Turn it off for real driving.",
                        style = helpStyle, color = muted,
                    )
                }
                ToggleSetting("Demo drive", settings.demo) { v -> onChange { it.copy(demo = v) } }
            }

            SettingsSection("Servers") {
                SettingsRow {
                    Text(
                        "Leave these blank to use the built-in servers: openrouteservice for directions, " +
                            "OpenStreetMap's Nominatim for search, Overpass for nearby places, Mangrove for reviews " +
                            "and OpenFreeMap for the map. To use your own, enter its full https:// address.",
                        style = helpStyle, color = muted,
                    )
                }
                SettingsRow {
                    ServerField("Directions server (openrouteservice)", settings.routingServer, Servers.ROUTING) { v ->
                        onChange { it.copy(routingServer = v) }
                    }
                }
                SettingsRow {
                    ServerField("Search server (Nominatim)", settings.searchServer, Servers.SEARCH) { v ->
                        onChange { it.copy(searchServer = v) }
                    }
                }
                SettingsRow {
                    ServerField("Places server (Overpass)", settings.placesServer, Servers.PLACES) { v ->
                        onChange { it.copy(placesServer = v) }
                    }
                }
                SettingsRow {
                    ServerField("Reviews server (Mangrove)", settings.reviewsServer, Servers.REVIEWS) { v ->
                        onChange { it.copy(reviewsServer = v) }
                    }
                }
                SettingsRow {
                    ServerField("Map style (light)", settings.mapStyleLight, Servers.MAP_STYLE_LIGHT) { v ->
                        onChange { it.copy(mapStyleLight = v) }
                    }
                }
                SettingsRow {
                    ServerField(
                        "Map style (dark)",
                        settings.mapStyleDark,
                        Servers.MAP_STYLE_DARK,
                        blankHint = "Blank uses the light style if you set one.",
                    ) { v ->
                        onChange { it.copy(mapStyleDark = v) }
                    }
                }
            }

            SettingsSection("Music") {
                SettingsRow {
                    if (hasMusicAccess) {
                        Text("Music controls are on.", style = helpStyle, color = muted)
                    } else {
                        Text(
                            "Allow notification access once so Material Drive " +
                                "can control the music app that is playing.",
                            style = helpStyle, color = muted,
                        )
                        DriveButton(
                            onClick = onGrantMusicAccess,
                            label = "Grant access",
                            style = DriveButtonStyle.Tonal,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ServerField(
    label: String,
    value: String,
    default: String,
    blankHint: String? = null,
    onSave: (String) -> Unit,
) {
    var text by remember { mutableStateOf(value) }
    val valid = Servers.isValid(text)
    OutlinedTextField(
        value = text,
        onValueChange = { text = it; onSave(it) },
        label = { Text(label) },
        placeholder = { Text(default) },
        supportingText = {
            Text(
                when {
                    !valid -> "Needs a full https:// address. The built-in server is used until then."
                    text.isBlank() && blankHint != null -> blankHint
                    text.isBlank() -> "Using the built-in server."
                    else -> "Using your server."
                },
            )
        },
        isError = !valid,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Preview(showBackground = true, widthDp = 411, heightDp = 800)
@Composable
private fun SettingsPreview() {
    MaterialDriveTheme(dark = true) {
        SettingsScreen(Settings(), onChange = {}, hasMusicAccess = false, onGrantMusicAccess = {}, onBack = {})
    }
}
