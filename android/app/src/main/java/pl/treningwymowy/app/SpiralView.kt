package pl.treningwymowy.app

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat

/** „Ślimak”: spirala do rysowania palcem w czasie długiej samogłoski. Postęp liczy [SpiralTracker]. */
class SpiralView(context: Context, private val tracker: SpiralTracker) : View(context) {

    private val dens = resources.displayMetrics.density
    private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 14 * dens; strokeCap = Paint.Cap.ROUND
        color = Color.argb(60, 128, 128, 128)
    }
    private val done = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 10 * dens; strokeCap = Paint.Cap.ROUND
        color = ContextCompat.getColor(context, R.color.accent)
    }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun side() = minOf(width, height - paddingTop - paddingBottom).toFloat()
    private fun ox() = (width - side()) / 2
    private fun oy() = paddingTop + (height - paddingTop - paddingBottom - side()) / 2

    override fun onDraw(canvas: Canvas) {
        val pts = tracker.points
        val s = side(); val x0 = ox(); val y0 = oy()
        fun path(to: Int) = Path().apply {
            pts.take(to + 1).forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x0 + x.toFloat() * s, y0 + y.toFloat() * s) else lineTo(x0 + x.toFloat() * s, y0 + y.toFloat() * s) }
        }
        canvas.drawPath(path(pts.size - 1), track)
        if (tracker.index > 0) canvas.drawPath(path(tracker.index), done)
        val (sx, sy) = pts.first()
        dot.color = ContextCompat.getColor(context, R.color.good)
        canvas.drawCircle(x0 + sx.toFloat() * s, y0 + sy.toFloat() * s, 11 * dens, dot)
        val (cx, cy) = pts[tracker.index]
        dot.color = ContextCompat.getColor(context, R.color.accent)
        canvas.drawCircle(x0 + cx.toFloat() * s, y0 + cy.toFloat() * s, 9 * dens, dot)
        val (ex, ey) = pts.last()
        dot.color = ContextCompat.getColor(context, R.color.warn)
        canvas.drawCircle(x0 + ex.toFloat() * s, y0 + ey.toFloat() * s, 6 * dens, dot)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (!tracker.active) return false
        parent?.requestDisallowInterceptTouchEvent(true)
        val s = side()
        if (s <= 0) return true
        if (tracker.feed(((e.x - ox()) / s).toDouble(), ((e.y - oy()) / s).toDouble())) invalidate()
        return true
    }
}
