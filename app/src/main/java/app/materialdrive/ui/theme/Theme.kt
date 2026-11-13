package app.materialdrive.ui.theme

import androidx.compose.animation.core.spring
import android.os.Build
import androidx.compose.material3.MaterialTheme
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.materialdrive.core.settings.Colorway
import com.materialkolor.hct.Hct

/** The phone's own accent hue (from its wallpaper), or null before Android 12. */
fun systemAccentHue(context: Context): Double? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Hct.fromInt(context.getColor(android.R.color.system_accent1_500)).hue
    } else {
        null
    }

/**
 * The chosen colorway (Mono by default) with emphasized typography, plus the warning colours that go with it
 * (read them with [LocalSemantic]). Wallpaper takes its hue from the phone on Android 12+.
 */
@Composable
fun MaterialDriveTheme(
    dark: Boolean,
    colorway: Colorway = Colorway.MONO,
    amoled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val systemHue = if (colorway == Colorway.WALLPAPER) systemAccentHue(context) else null
    val palette = remember(dark, colorway, amoled, systemHue) { paletteFor(colorway, dark, amoled, contrastFor(colorway), systemHue) }
    CompositionLocalProvider(LocalSemantic provides palette.semantic) {
        MaterialTheme(
            colorScheme = palette.scheme,
            typography = DriveTypography,
            content = content,
        )
    }
}

/**
 * Material 3 Expressive motion springs. Spatial springs (position, size, shape) overshoot a little;
 * effects springs (fades, colour) never do. Values follow the Expressive tokens in Compose's MotionScheme.
 */
object DriveMotion {
    fun <T> spatial() = spring<T>(dampingRatio = 0.8f, stiffness = 380f)
    fun <T> fastSpatial() = spring<T>(dampingRatio = 0.6f, stiffness = 800f)
    fun <T> slowSpatial() = spring<T>(dampingRatio = 0.8f, stiffness = 200f)
    /** A bouncy spring-back that wobbles a few times before it settles: the button jiggle. */
    fun <T> jiggle() = spring<T>(dampingRatio = 0.2f, stiffness = 420f)
    fun <T> effects() = spring<T>(dampingRatio = 1f, stiffness = 1600f)
    fun <T> fastEffects() = spring<T>(dampingRatio = 1f, stiffness = 3800f)
}
