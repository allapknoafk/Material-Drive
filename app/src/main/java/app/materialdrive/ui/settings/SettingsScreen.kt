package app.materialdrive.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import android.os.Build
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.materialdrive.core.icon.AppIcon
import app.materialdrive.core.settings.Colorway
import app.materialdrive.core.settings.DriveView
import app.materialdrive.ui.drive.convertSpeedAlert
import app.materialdrive.ui.drive.speedAlertChoices
import app.materialdrive.core.units.speedLabel
import app.materialdrive.ui.theme.systemAccentHue
import app.materialdrive.core.settings.MapApp
import app.materialdrive.core.settings.Servers
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import app.materialdrive.core.settings.Settings
import app.materialdrive.core.units.UnitSystem
import app.materialdrive.ui.components.DriveButton
import app.materialdrive.ui.components.DriveButtonStyle
import app.materialdrive.ui.theme.MaterialDriveTheme
import app.materialdrive.ui.components.LocalHaptics
import app.materialdrive.ui.components.BouncySwitch
import app.materialdrive.ui.components.knobFocus
import app.materialdrive.ui.components.CHOICE_JIGGLE
import app.materialdrive.ui.components.rememberJiggler
import app.materialdrive.ui.theme.swatchFor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    // The key field keeps its own text so trimming on save never fights the cursor while typing.
    var keyText by remember { mutableStateOf(settings.orsKey) }

    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DriveButton(
                    onClick = onBack, icon = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back",
                    style = DriveButtonStyle.Tonal, height = 48.dp, width = 48.dp,
                )
                Text("Settings", style = MaterialTheme.typography.headlineMedium)
            }

            Section("Directions") {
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
                ToggleRow("Voice prompts", settings.voice) { v -> onChange { it.copy(voice = v) } }
            }

            Section("Colors") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Colorway.entries
                        .filter { it != Colorway.WALLPAPER || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S }
                        .forEach { way ->
                            val jiggler = rememberJiggler()
                            FilterChip(
                                selected = settings.colorway == way,
                                onClick = { onChange { it.copy(colorway = way) } },
                                interactionSource = jiggler.source,
                                modifier = jiggler.modifier.knobFocus(10.dp),
                                label = { Text(way.label) },
                                leadingIcon = {
                                    Box(Modifier.size(18.dp).clip(CircleShape).background(swatchFor(way, settings.dark, systemAccentHue(LocalContext.current))))
                                },
                            )
                        }
                }
                ToggleRow("Dark mode", settings.dark) { v -> onChange { it.copy(dark = v) } }
                ToggleRow("AMOLED black", settings.amoled, enabled = settings.dark) { v -> onChange { it.copy(amoled = v) } }
            }

            Section("App icon") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppIcon.entries.forEach { icon ->
                        val jiggler = rememberJiggler()
                        FilterChip(
                            selected = appIcon == icon,
                            onClick = { onAppIcon(icon) },
                            interactionSource = jiggler.source,
                            modifier = jiggler.modifier.knobFocus(10.dp),
                            label = { Text(icon.label) },
                            leadingIcon = { Box(Modifier.size(18.dp).clip(CircleShape).background(Color(icon.swatch))) },
                        )
                    }
                }
                Text(
                    "Your home screen may take a few seconds to show the new icon.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Section("Feel") {
                ToggleRow("Haptics (buzz on taps and ripples)", settings.haptics) { v -> onChange { it.copy(haptics = v) } }
            }

            Section("Units") {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    val options = listOf(UnitSystem.MILES to "Miles · mph", UnitSystem.KM to "Kilometers · km/h")
                    options.forEachIndexed { index, (units, label) ->
                        val jiggler = rememberJiggler(CHOICE_JIGGLE)
                        SegmentedButton(
                            selected = settings.units == units,
                            onClick = { onChange { it.copy(units = units, speedAlert = convertSpeedAlert(it.speedAlert, it.units, units)) } },
                            interactionSource = jiggler.source,
                            modifier = jiggler.modifier.knobFocus(24.dp),
                            shape = SegmentedButtonDefaults.itemShape(index, options.size),
                        ) { Text(label) }
                    }
                }
            }

            Section("Speed alert") {
                Text(
                    "The speed ring turns to the warning color and the screen gives a small shake when you go over.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (listOf(0) + speedAlertChoices(settings.units)).forEach { limit ->
                        val jiggler = rememberJiggler()
                        FilterChip(
                            selected = settings.speedAlert == limit,
                            onClick = { onChange { it.copy(speedAlert = limit) } },
                            interactionSource = jiggler.source,
                            modifier = jiggler.modifier.knobFocus(10.dp),
                            label = { Text(if (limit == 0) "Off" else "$limit ${speedLabel(settings.units)}") },
                        )
                    }
                }
            }

            Section("Drive screen") {
                Text(
                    "What fills the left side of Drive mode. Tapping the speed ring always opens full-screen progress and stats.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DriveView.entries.forEach { view ->
                        val jiggler = rememberJiggler()
                        FilterChip(
                            selected = settings.driveView == view,
                            onClick = { onChange { it.copy(driveView = view) } },
                            interactionSource = jiggler.source,
                            modifier = jiggler.modifier.knobFocus(10.dp),
                            label = { Text(view.label) },
                        )
                    }
                }
            }

            Section("Open destinations in") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MapApp.entries.forEach { app ->
                        val jiggler = rememberJiggler()
                        FilterChip(
                            selected = settings.mapApp == app,
                            onClick = { onChange { it.copy(mapApp = app) } },
                            interactionSource = jiggler.source,
                            modifier = jiggler.modifier.knobFocus(10.dp),
                            label = { Text(app.label) },
                        )
                    }
                }
            }

            Section("Demo drive") {
                Text(
                    "Replays a scripted drive on Highway 1 in Big Sur, with a speeding burst, a GPS dropout and a turn, " +
                        "so you can try the app indoors with no GPS or key. Start it with Material Drive on the Home screen. " +
                        "Turn it off for real driving.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ToggleRow("Demo drive", settings.demo) { v -> onChange { it.copy(demo = v) } }
            }

            Section("Servers") {
                Text(
                    "Leave these blank to use the built-in servers: openrouteservice for directions, " +
                        "OpenStreetMap's Nominatim for search and OpenFreeMap for the map. " +
                        "To use your own, enter its full https:// address.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ServerField("Directions server (openrouteservice)", settings.routingServer, Servers.ROUTING) { v ->
                    onChange { it.copy(routingServer = v) }
                }
                ServerField("Search server (Nominatim)", settings.searchServer, Servers.SEARCH) { v ->
                    onChange { it.copy(searchServer = v) }
                }
                ServerField("Map style (light)", settings.mapStyleLight, Servers.MAP_STYLE_LIGHT) { v ->
                    onChange { it.copy(mapStyleLight = v) }
                }
                ServerField("Map style (dark)", settings.mapStyleDark, Servers.MAP_STYLE_DARK, blankHint = "Blank uses the light style if you set one.") { v ->
                    onChange { it.copy(mapStyleDark = v) }
                }
            }

            Section("Music") {
                if (hasMusicAccess) {
                    Text("Music controls are on.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(
                        "Allow notification access once so Material Drive can control the music app that is playing.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DriveButton(onClick = onGrantMusicAccess, label = "Grant access", style = DriveButtonStyle.Tonal)
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        content()
    }
}

/** A server address field. Keeps its own text so trimming on save never fights the cursor. */
@Composable
private fun ServerField(label: String, value: String, default: String, blankHint: String? = null, onSave: (String) -> Unit) {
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

@Composable
private fun ToggleRow(label: String, checked: Boolean, enabled: Boolean = true, onChecked: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Spacer(Modifier.padding(4.dp))
        BouncySwitch(
            checked = checked,
            onCheckedChange = onChecked,
            enabled = enabled,
            modifier = Modifier.knobFocus(20.dp),
        )
    }
}

@Preview(showBackground = true, widthDp = 411, heightDp = 800)
@Composable
private fun SettingsPreview() {
    MaterialDriveTheme(dark = true) {
        SettingsScreen(Settings(), onChange = {}, hasMusicAccess = false, onGrantMusicAccess = {}, onBack = {})
    }
}
