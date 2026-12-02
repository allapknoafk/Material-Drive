package app.materialdrive.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.animation.core.spring
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.materialdrive.core.settings.Colorway
import app.materialdrive.core.settings.UiStyle
import app.materialdrive.core.settings.themeOf
import com.materialkolor.hct.Hct

fun systemAccentHue(context: Context): Double? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Hct.fromInt(context.getColor(android.R.color.system_accent1_500)).hue
    } else {
        null
    }

@Composable
fun MaterialDriveTheme(
    dark: Boolean,
    colorway: Colorway = Colorway.MONO,
    amoled: Boolean = false,
    style: UiStyle = UiStyle.EXPRESSIVE,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val systemHue = if (colorway == Colorway.WALLPAPER) systemAccentHue(context) else null
    val modern = style == UiStyle.MODERN
    val palette = remember(dark, colorway, amoled, systemHue, modern) {
        if (modern) {
            modernPalette(themeOf(dark, amoled))
        } else {
            paletteFor(colorway, dark = dark, amoled = amoled, contrast = contrastFor(colorway), systemHue = systemHue)
        }
    }
    CompositionLocalProvider(
        LocalSemantic provides palette.semantic,
        LocalUiStyle provides style,
        LocalThemeMode provides themeOf(dark, amoled),
    ) {
        MaterialTheme(
            colorScheme = palette.scheme,
            typography = if (modern) ModernTypography else DriveTypography,
            content = content,
        )
    }
}

// Values follow the Material 3 Expressive motion tokens.
object DriveMotion {
    fun <T> spatial() = spring<T>(dampingRatio = 0.8f, stiffness = 380f)
    fun <T> fastSpatial() = spring<T>(dampingRatio = 0.6f, stiffness = 800f)
    fun <T> slowSpatial() = spring<T>(dampingRatio = 0.8f, stiffness = 200f)
    fun <T> jiggle() = spring<T>(dampingRatio = 0.2f, stiffness = 420f)
    fun <T> effects() = spring<T>(dampingRatio = 1f, stiffness = 1600f)
    fun <T> fastEffects() = spring<T>(dampingRatio = 1f, stiffness = 3800f)
}
