package app.materialdrive.core.map

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.graphics.ColorUtils
import app.materialdrive.core.settings.MarkerStyle
import kotlin.math.cos
import kotlin.math.sin

val LocalMarkerStyle = staticCompositionLocalOf { MarkerStyle.COOKIE }

private const val SIZE = 200

internal fun markerBitmap(style: MarkerStyle, body: Int, detail: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    when (style) {
        MarkerStyle.COOKIE -> drawCookie(canvas, paint, body, detail)
        MarkerStyle.CAR -> drawCar(canvas, paint, body, detail)
        MarkerStyle.ARROW -> drawArrow(canvas, paint, body, detail)
    }
    return bitmap
}

private fun drawCookie(canvas: Canvas, paint: Paint, body: Int, arrow: Int) {
    val c = SIZE / 2f
    paint.style = Paint.Style.FILL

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
}

private fun drawCar(canvas: Canvas, paint: Paint, body: Int, detail: Int) {
    val c = SIZE / 2f
    val shell = RectF(c - 36f, c - 66f, c + 36f, c + 66f)
    paint.style = Paint.Style.FILL
    paint.color = body
    canvas.drawRoundRect(shell, 30f, 30f, paint)

    val windshield = Path().apply {
        moveTo(c - 24f, c - 22f)
        quadTo(c, c - 34f, c + 24f, c - 22f)
        lineTo(c + 20f, c - 4f)
        lineTo(c - 20f, c - 4f)
        close()
    }
    paint.color = detail
    canvas.drawPath(windshield, paint)

    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 4f
    canvas.drawRoundRect(shell, 30f, 30f, paint)
}

private fun drawArrow(canvas: Canvas, paint: Paint, body: Int, detail: Int) {
    val c = SIZE / 2f
    paint.style = Paint.Style.FILL
    paint.color = ColorUtils.setAlphaComponent(body, 51)
    canvas.drawCircle(c, c, 84f, paint)

    val chevron = Path().apply {
        moveTo(c, c - 54f)
        lineTo(c + 42f, c + 46f)
        lineTo(c, c + 24f)
        lineTo(c - 42f, c + 46f)
        close()
    }
    paint.color = body
    canvas.drawPath(chevron, paint)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 6f
    paint.strokeJoin = Paint.Join.ROUND
    paint.color = detail
    canvas.drawPath(chevron, paint)
}
