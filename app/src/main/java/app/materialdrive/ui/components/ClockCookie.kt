package app.materialdrive.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** A scalloped "cookie": a circle whose edge ripples [lobes] times, like the map marker and the Material 3 Expressive cookie shape. */
class CookieShape(private val lobes: Int = 9, private val depth: Float = 0.06f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val base = min(size.width, size.height) / 2f * (1f - depth)
        val steps = 240
        val path = Path()
        for (i in 0..steps) {
            val theta = (2 * PI * i / steps).toFloat()
            val r = base * (1f + depth * cos(lobes * theta))
            val x = cx + r * sin(theta)
            val y = cy - r * cos(theta)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/** The time in a cookie-shaped badge: "7:42" big, the AM / PM mark small under it. [time] is the "h:mm a" text. */
@Composable
fun ClockCookie(time: String, modifier: Modifier = Modifier) {
    val hourMinute = time.substringBefore(' ')
    val mark = time.substringAfter(' ', missingDelimiterValue = "")
    Surface(
        modifier = modifier,
        shape = CookieShape(),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
            Text(hourMinute, style = MaterialTheme.typography.displaySmall.copy(fontSize = 38.sp, fontWeight = FontWeight.Bold), maxLines = 1)
            if (mark.isNotEmpty()) Text(mark, style = MaterialTheme.typography.titleMedium)
        }
    }
}
