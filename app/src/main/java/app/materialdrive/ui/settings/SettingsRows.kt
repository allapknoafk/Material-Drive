package app.materialdrive.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.materialdrive.core.settings.UiStyle
import app.materialdrive.ui.components.BouncySwitch
import app.materialdrive.ui.components.CHOICE_JIGGLE
import app.materialdrive.ui.components.knobFocus
import app.materialdrive.ui.components.rememberJiggler
import app.materialdrive.ui.theme.LocalUiStyle
import app.materialdrive.ui.theme.Space

fun <T> gridRows(items: List<T>, columns: Int): List<List<T>> = items.chunked(columns)

private val LocalRowTops = compositionLocalOf<SnapshotStateMap<Any, Float>?> { null }

@Composable
fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    if (LocalUiStyle.current == UiStyle.MODERN) {
        val tops = remember { mutableStateMapOf<Any, Float>() }
        val divider = MaterialTheme.colorScheme.outlineVariant
        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Text(
                title,
                Modifier.padding(horizontal = Space.m),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(
                    Modifier.fillMaxWidth().drawBehind {
                        val width = 1.dp.toPx()
                        tops.values.sorted().drop(1).forEach { y ->
                            drawLine(divider, Offset(0f, y), Offset(size.width, y), width)
                        }
                    },
                ) {
                    CompositionLocalProvider(LocalRowTops provides tops) { content() }
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
fun SettingsRow(compact: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val tops = LocalRowTops.current
    if (tops == null) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s), content = content)
        return
    }
    val key = remember { Any() }
    DisposableEffect(key) { onDispose { tops.remove(key) } }
    Column(
        Modifier
            .fillMaxWidth()
            .onPlaced { tops[key] = it.positionInParent().y }
            .heightIn(min = 48.dp)
            .padding(horizontal = Space.m, vertical = if (compact) 0.dp else Space.s),
        verticalArrangement = Arrangement.spacedBy(Space.s, if (compact) Alignment.CenterVertically else Alignment.Top),
        content = content,
    )
}

@Composable
fun ToggleSetting(label: String, checked: Boolean, enabled: Boolean = true, onChecked: (Boolean) -> Unit) {
    SettingsRow(compact = true) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f))
            Spacer(Modifier.padding(Space.xs))
            BouncySwitch(
                checked = checked,
                onCheckedChange = onChecked,
                enabled = enabled,
                modifier = Modifier.knobFocus(20.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun <T> ChoiceRow(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    leading: (@Composable (T) -> Unit)? = null,
    chips: Boolean = false,
    onSelect: (T) -> Unit,
) {
    if (options.size <= 3 && !chips) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, option ->
                val jiggler = rememberJiggler(CHOICE_JIGGLE)
                SegmentedButton(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    interactionSource = jiggler.source,
                    modifier = jiggler.modifier.knobFocus(24.dp),
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                    icon = if (leading == null) {
                        { SegmentedButtonDefaults.Icon(option == selected) }
                    } else {
                        {}
                    },
                ) {
                    if (leading == null) {
                        Text(label(option))
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space.s),
                        ) {
                            leading(option)
                            Text(label(option))
                        }
                    }
                }
            }
        }
    } else {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            options.forEach { option ->
                val jiggler = rememberJiggler()
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    interactionSource = jiggler.source,
                    modifier = jiggler.modifier.knobFocus(10.dp),
                    label = { Text(label(option)) },
                    leadingIcon = leading?.let { l -> { l(option) } },
                )
            }
        }
    }
}

@Composable
fun <T> ChoiceGrid(
    options: List<T>,
    columns: Int,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        gridRows(options, columns).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                rowItems.forEach { option ->
                    val jiggler = rememberJiggler()
                    FilterChip(
                        selected = option == selected,
                        onClick = { onSelect(option) },
                        interactionSource = jiggler.source,
                        modifier = jiggler.modifier.weight(1f).knobFocus(10.dp),
                        label = { Text(label(option), Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
                    )
                }
                repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
