package pl.treningwymowy.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat

/** Tablica tempa: rząd pól (po jednym na słowo). Każde dotknięcie zapala kolejne pole. */
class PacingBoardView(ctx: Context) : View(ctx) {

    var count = 5
        set(v) { field = v; tapped = 0; invalidate() }
    var tapped = 0
        private set
    var enabledTaps = false
    var onTap: ((Int) -> Unit)? = null

    private val dens = resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f * dens }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = 16 * dens }

    fun reset() { tapped = 0; invalidate() }

    private fun col(r: Int) = ContextCompat.getColor(context, r)

    override fun onDraw(c: Canvas) {
        if (count <= 0) return
        val perRow = minOf(count, 6)
        val rows = (count + perRow - 1) / perRow
        val gap = 8 * dens
        val w = (width - gap * (perRow + 1)) / perRow
        val h = (height - gap * (rows + 1)) / rows
        for (i in 0 until count) {
            val r = i / perRow; val k = i % perRow
            val left = gap + k * (w + gap); val top = gap + r * (h + gap)
            val rect = RectF(left, top, left + w, top + h)
            fill.color = when {
                i < tapped -> col(R.color.accent)
                i == tapped && enabledTaps -> col(R.color.accent_light)
                else -> col(R.color.surface)
            }
            c.drawRoundRect(rect, 10 * dens, 10 * dens, fill)
            stroke.color = col(if (i == tapped && enabledTaps) R.color.accent else R.color.card_border)
            c.drawRoundRect(rect, 10 * dens, 10 * dens, stroke)
            label.color = col(if (i < tapped) R.color.white else R.color.text_secondary)
            c.drawText("${i + 1}", rect.centerX(), rect.centerY() + label.textSize / 3, label)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_DOWN && enabledTaps && tapped < count) {
            tapped++
            invalidate()
            performClick()
            onTap?.invoke(tapped)
            return true
        }
        return true
    }

    override fun performClick(): Boolean { super.performClick(); return true }
}
