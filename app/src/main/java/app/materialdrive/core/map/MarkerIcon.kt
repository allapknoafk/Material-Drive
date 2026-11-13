package app.materialdrive.core.map

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.core.graphics.ColorUtils
import kotlin.math.cos
import kotlin.math.sin

/**
 * The map marker, in Material 3 Expressive style: a scalloped "cookie" badge with a navigation arrow inside, and
 * nothing around it. It is drawn pointing up (north); the map rotates it to the direction of travel.
 */
internal fun markerBitmap(body: Int, arrow: Int): Bitmap {
    val size = 200
    val c = size / 2f
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    paint.style = Paint.Style.FILL

    // Cookie: a circle whose radius ripples nine times
    val cookie = Path()
    val steps = 180
    for (i in 0..steps) {
        val theta = (2 * Math.PI * i / steps).toFloat()
        val r = 56f + 5f * cos(9f * theta)
        val x = c + r * sin(theta)
        val y = c - r * cos(theta)
        if (i == 0) cookie.moveTo(x, y) else cookie.lineTo(x, y)
    }
    cookie.close()
    paint.color = body
    canvas.drawPath(cookie, paint)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 5f
    paint.color = ColorUtils.setAlphaComponent(arrow, 200)
    canvas.drawPath(cookie, paint)

    // Navigation arrow, rounded
    val head = Path().apply {
        moveTo(c, c - 30f)
        lineTo(c + 24f, c + 24f)
        lineTo(c, c + 11f)
        lineTo(c - 24f, c + 24f)
        close()
    }
    paint.style = Paint.Style.FILL_AND_STROKE
    paint.strokeWidth = 8f
    paint.strokeJoin = Paint.Join.ROUND
    paint.color = arrow
    canvas.drawPath(head, paint)
    return bitmap
}
