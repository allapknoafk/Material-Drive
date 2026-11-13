package app.materialdrive.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import app.materialdrive.core.settings.Colorway
import app.materialdrive.core.settings.ContrastLevel
import com.materialkolor.PaletteStyle
import com.materialkolor.blend.Blend
import com.materialkolor.dynamicColorScheme
import com.materialkolor.hct.Hct
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * One colourway's look. Hue is the base colour; the rest are Hct numbers:
 * accent (aC chroma, aT tone), deep containers (cC, cT), background tint (sC), and the second accent
 * (tShift degrees from the hue, tC, tT).
 */
data class Recipe(
    val hue: Double,
    val aC: Double, val aT: Double,
    val cC: Double, val cT: Double,
    val sC: Double,
    val tShift: Double, val tC: Double, val tT: Double,
)

/** How much of each card's tinted colour stays on pure black (0 = the card is black too, 1 = full tint). */
data class AmoledCards(val tintChroma: Double, val low: Double, val card: Double, val high: Double, val highest: Double, val bright: Double)

/** The warning colours, shared by every colourway. */
data class Semantic(
    val danger: Color, val onDanger: Color, val dangerContainer: Color, val onDangerContainer: Color,
    val warning: Color, val onWarning: Color, val warningContainer: Color, val onWarningContainer: Color,
    /** A soft, light yellow for calm status messages (the GPS pill), the same in every colourway. */
    val calm: Color, val onCalm: Color,
)

/** A colour scheme plus the warning colours that go with it. */
data class DrivePalette(val scheme: ColorScheme, val semantic: Semantic)

/** Hand-tuned numbers (dark tinted and AMOLED modes). */
internal object DriveDesign {
    const val DANGER_HUE = 27.0 // a true red; warnings stay amber at 75
    const val WARNING_HUE = 75.0
    const val HARMONIZE = true
    /** A yellower hue than the warning amber, for the calm GPS pill. */
    const val CALM_HUE = 95.0
    val amoled = AmoledCards(tintChroma = 5.0, low = 0.0, card = 0.09, high = 0.7, highest = 0.62, bright = 0.62)

    val ocean = Recipe(273.0, 41.0, 70.0, 130.0, 45.0, 1.0, -178.0, 29.0, 74.0)
    val forest = Recipe(159.5, 41.0, 70.0, 130.0, 45.0, 1.0, -140.0, 33.0, 45.0)
    val sunset = Recipe(43.5, 35.0, 45.0, 85.0, 35.0, 1.0, -180.0, 20.0, 55.0)
    val rose = Recipe(0.0, 50.0, 50.0, 50.0, 28.0, 1.0, -177.0, 21.0, 43.0)
    /** Wallpaper uses these numbers with the hue taken from the phone. */
    val wallpaper = Recipe(297.9, 41.0, 70.0, 130.0, 45.0, 1.0, -138.0, 48.0, 59.0)

    fun recipeFor(way: Colorway, systemHue: Double?): Recipe? = when (way) {
        Colorway.OCEAN -> ocean
        Colorway.FOREST -> forest
        Colorway.SUNSET -> sunset
        Colorway.ROSE -> rose
        Colorway.WALLPAPER -> systemHue?.let { wallpaper.copy(hue = it) }
        Colorway.MONO -> null
    }
}

/**
 * The coloured themes are always High contrast (the level they were tuned under). Mono keeps its soft base scheme.
 */
fun contrastFor(colorway: Colorway): ContrastLevel =
    if (colorway == Colorway.MONO) ContrastLevel.STANDARD else ContrastLevel.HIGH

val LocalSemantic = staticCompositionLocalOf { paletteFor(Colorway.MONO, dark = true).semantic }

/** WCAG contrast ratio between two colours. */
fun contrastRatio(a: Color, b: Color): Double {
    val x = luminance(a)
    val y = luminance(b)
    return (maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05)
}

private fun channels(c: Color): IntArray {
    val n = c.toArgb()
    return intArrayOf((n shr 16) and 255, (n shr 8) and 255, n and 255)
}

private fun rgb(r: Int, g: Int, b: Int) = Color((0xFF shl 24) or (r shl 16) or (g shl 8) or b)

private fun lin(v: Int): Double {
    val x = v / 255.0
    return if (x <= 0.04045) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)
}

private fun luminance(c: Color): Double {
    val (r, g, b) = channels(c).toList()
    return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
}

private fun mix(a: Color, b: Color, t: Double): Color {
    val p = channels(a)
    val q = channels(b)
    return rgb((p[0] + (q[0] - p[0]) * t).roundToInt(), (p[1] + (q[1] - p[1]) * t).roundToInt(), (p[2] + (q[2] - p[2]) * t).roundToInt())
}

private fun wrap(h: Double) = ((h % 360) + 360) % 360

private fun hct(h: Double, c: Double, t: Double) = Color(Hct.from(wrap(h), c, t).toInt())

/** Smallest t in 0..1 for which [ok] holds, assuming it is monotone. */
private fun firstT(ok: (Double) -> Boolean): Double {
    var lo = 0.0
    var hi = 1.0
    repeat(18) {
        val m = (lo + hi) / 2
        if (ok(m)) hi = m else lo = m
    }
    return hi
}

/** Move the text colour (and, if allowed, its background) apart until the pair reaches [target]. */
private fun push(fg: Color, bg: Color, target: Double, moveBg: Boolean): Pair<Color, Color> {
    if (contrastRatio(fg, bg) >= target) return fg to bg
    val end = if (luminance(fg) >= luminance(bg)) Color.White else Color.Black
    if (contrastRatio(end, bg) >= target) {
        val t = firstT { contrastRatio(mix(fg, end, it), bg) >= target }
        return mix(fg, end, t) to bg
    }
    if (!moveBg) return end to bg
    val bgEnd = if (end == Color.White) Color.Black else Color.White
    val t = firstT { contrastRatio(end, mix(bg, bgEnd, it)) >= target }
    return end to mix(bg, bgEnd, t)
}

private class Target(val text: Double, val line: Double)

/** Standard only guarantees the accessible minimum for text; the other levels push harder. */
private fun ContrastLevel.target(): Target? = when (this) {
    ContrastLevel.STANDARD -> Target(4.5, 0.0)
    ContrastLevel.MEDIUM -> Target(7.0, 3.0)
    ContrastLevel.HIGH -> Target(12.0, 4.5)
}

/** Text role, its background role, and whether the background may move. */
private val PAIRS = listOf(
    Triple("onPrimary", "primary", true), Triple("onPrimaryContainer", "primaryContainer", true),
    Triple("onSecondaryContainer", "secondaryContainer", true), Triple("onTertiaryContainer", "tertiaryContainer", true),
    Triple("onDanger", "danger", true), Triple("onDangerContainer", "dangerContainer", true),
    Triple("onWarning", "warning", true), Triple("onWarningContainer", "warningContainer", true),
    Triple("onCalm", "calm", true),
    Triple("onSurface", "surface", false), Triple("onSurfaceVariant", "surface", false),
)

private fun applyContrast(scheme: ColorScheme, sem: Semantic, level: ContrastLevel): Pair<ColorScheme, Semantic> {
    val t = level.target() ?: return scheme to sem
    val m = mutableMapOf(
        "primary" to scheme.primary, "onPrimary" to scheme.onPrimary,
        "primaryContainer" to scheme.primaryContainer, "onPrimaryContainer" to scheme.onPrimaryContainer,
        "secondaryContainer" to scheme.secondaryContainer, "onSecondaryContainer" to scheme.onSecondaryContainer,
        "tertiaryContainer" to scheme.tertiaryContainer, "onTertiaryContainer" to scheme.onTertiaryContainer,
        "surface" to scheme.surface, "onSurface" to scheme.onSurface, "onSurfaceVariant" to scheme.onSurfaceVariant,
        "outline" to scheme.outline, "outlineVariant" to scheme.outlineVariant,
        "danger" to sem.danger, "onDanger" to sem.onDanger, "dangerContainer" to sem.dangerContainer, "onDangerContainer" to sem.onDangerContainer,
        "warning" to sem.warning, "onWarning" to sem.onWarning, "warningContainer" to sem.warningContainer, "onWarningContainer" to sem.onWarningContainer,
        "calm" to sem.calm, "onCalm" to sem.onCalm,
    )
    for ((f, b, moveBg) in PAIRS) {
        val (nf, nb) = push(m.getValue(f), m.getValue(b), t.text, moveBg)
        m[f] = nf
        m[b] = nb
    }
    m["outline"] = push(m.getValue("outline"), m.getValue("surface"), t.line, false).first
    m["outlineVariant"] = push(m.getValue("outlineVariant"), m.getValue("surface"), t.line * 0.7, false).first
    val s = scheme.copy(
        primary = m.getValue("primary"), onPrimary = m.getValue("onPrimary"),
        primaryContainer = m.getValue("primaryContainer"), onPrimaryContainer = m.getValue("onPrimaryContainer"),
        secondaryContainer = m.getValue("secondaryContainer"), onSecondaryContainer = m.getValue("onSecondaryContainer"),
        tertiaryContainer = m.getValue("tertiaryContainer"), onTertiaryContainer = m.getValue("onTertiaryContainer"),
        onSurface = m.getValue("onSurface"), onSurfaceVariant = m.getValue("onSurfaceVariant"),
        outline = m.getValue("outline"), outlineVariant = m.getValue("outlineVariant"),
    )
    val c = Semantic(
        m.getValue("danger"), m.getValue("onDanger"), m.getValue("dangerContainer"), m.getValue("onDangerContainer"),
        m.getValue("warning"), m.getValue("onWarning"), m.getValue("warningContainer"), m.getValue("onWarningContainer"),
        m.getValue("calm"), m.getValue("onCalm"),
    )
    return s to c
}

/** Warning colours nudged up to 15 degrees toward the accent so they sit with the theme but still read as warnings. */
private fun semanticFor(primary: Color, dark: Boolean): Semantic {
    fun hz(c: Color) = if (DriveDesign.HARMONIZE) Color(Blend.harmonize(c.toArgb(), primary.toArgb())) else c
    val d = DriveDesign.DANGER_HUE
    val w = DriveDesign.WARNING_HUE
    return if (dark) {
        Semantic(
            hz(hct(d, 110.0, 66.0)), hz(hct(d, 80.0, 12.0)), hz(hct(d, 90.0, 30.0)), hz(hct(d, 40.0, 92.0)),
            hz(hct(w, 100.0, 78.0)), hz(hct(w, 80.0, 12.0)), hz(hct(w, 80.0, 28.0)), hz(hct(w, 40.0, 92.0)),
            hct(DriveDesign.CALM_HUE, 34.0, 91.0), hct(DriveDesign.CALM_HUE, 40.0, 13.0), // light and soft, not harmonized: it stays yellow
        )
    } else {
        Semantic(
            hz(hct(d, 110.0, 40.0)), hz(hct(d, 10.0, 100.0)), hz(hct(d, 60.0, 90.0)), hz(hct(d, 80.0, 10.0)),
            hz(hct(w, 100.0, 42.0)), hz(hct(w, 10.0, 100.0)), hz(hct(w, 60.0, 88.0)), hz(hct(w, 90.0, 12.0)),
            hct(DriveDesign.CALM_HUE, 55.0, 86.0), hct(DriveDesign.CALM_HUE, 45.0, 22.0),
        )
    }
}

private fun baseSeed(hue: Double) = hct(hue, 60.0, 50.0)

private fun darkScheme(r: Recipe, amoled: Boolean): ColorScheme {
    val h = r.hue
    fun t(c: Double, tone: Double, shift: Double = 0.0) = hct(h + shift, c, tone)
    val accent = t(r.aC, r.aT)
    val sc = r.sC
    var surfaceLowest = t(sc, 4.0)
    var surface = t(sc, 6.0)
    var dim = t(sc, 5.0)
    var low = t(sc, 9.0)
    var container = t(sc, 12.0)
    var high = t(sc, 16.0)
    var highest = t(sc, 21.0)
    var bright = t(sc, 24.0)
    if (amoled) {
        val a = DriveDesign.amoled
        fun card(tone: Double, keep: Double) = mix(Color.Black, hct(h, a.tintChroma, tone), keep)
        surfaceLowest = Color.Black; surface = Color.Black; dim = Color.Black
        low = card(9.0, a.low); container = card(12.0, a.card); high = card(16.0, a.high)
        highest = card(21.0, a.highest); bright = card(24.0, a.bright)
    }
    return dynamicColorScheme(seedColor = baseSeed(h), isDark = true, style = PaletteStyle.Vibrant).copy(
        primary = accent, onPrimary = t(80.0, 12.0),
        primaryContainer = t(r.cC, r.cT), onPrimaryContainer = t(40.0, 92.0),
        inversePrimary = t(100.0, 40.0), surfaceTint = accent,
        secondary = t(45.0, 78.0), onSecondary = t(50.0, 15.0),
        secondaryContainer = t(50.0, 28.0), onSecondaryContainer = t(30.0, 90.0),
        tertiary = t(r.tC, r.tT, r.tShift), onTertiary = t(60.0, 14.0, r.tShift),
        tertiaryContainer = t(70.0, 30.0, r.tShift), onTertiaryContainer = t(30.0, 90.0, r.tShift),
        background = surface, surface = surface, surfaceDim = dim, surfaceBright = bright,
        surfaceContainerLowest = surfaceLowest, surfaceContainerLow = low, surfaceContainer = container,
        surfaceContainerHigh = high, surfaceContainerHighest = highest, surfaceVariant = highest,
        onBackground = t(6.0, 92.0), onSurface = t(6.0, 92.0), onSurfaceVariant = t(16.0, 80.0),
        outline = t(12.0, 62.0), outlineVariant = t(18.0, 32.0),
    )
}

/**
 * The colours for a colourway. Mono is the fixed base scheme. The coloured ones are built from the hand-tuned
 * recipes in dark mode and from the Material vibrant palette in light mode. [contrast] pushes text and its
 * background apart (see [ContrastLevel]). [systemHue] is the phone's own accent hue for Wallpaper; without it
 * Wallpaper falls back to Mono.
 */
fun paletteFor(
    colorway: Colorway,
    dark: Boolean,
    amoled: Boolean = false,
    contrast: ContrastLevel = ContrastLevel.STANDARD,
    systemHue: Double? = null,
): DrivePalette {
    val recipe = DriveDesign.recipeFor(colorway, systemHue)
    val scheme = when {
        recipe != null && dark -> darkScheme(recipe, amoled)
        recipe != null -> dynamicColorScheme(seedColor = baseSeed(recipe.hue), isDark = false, style = PaletteStyle.Vibrant)
        dark -> MonoDarkScheme.let { if (amoled) it.toAmoled() else it }
        else -> MonoLightScheme
    }
    val (s, c) = applyContrast(scheme, semanticFor(scheme.primary, dark), contrast)
    // Mono at Standard is the fixed base scheme, so only its warning colours get the floor.
    val keepSpec = recipe == null && contrast == ContrastLevel.STANDARD
    return DrivePalette(if (keepSpec) scheme else s, c)
}

private val MAP_DARK = Color(0xFF202020)
private val MAP_LIGHT = Color(0xFFEDE9E3)

/** The route line: the theme's second accent, lifted only as far as needed to stay visible on the map (3:1). */
fun routeLineColor(scheme: ColorScheme, dark: Boolean): Color =
    push(scheme.tertiary, if (dark) MAP_DARK else MAP_LIGHT, 3.0, false).first
