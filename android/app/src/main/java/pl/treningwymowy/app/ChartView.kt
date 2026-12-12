package pl.treningwymowy.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import androidx.core.content.ContextCompat

/** Prosty wykres liniowy: kolejne sesje (oś X) i wartość miary (oś Y), z linią średniej kroczącej. */
class ChartView(context: Context) : View(context) {

    private var values: List<Double> = emptyList()
    private var labels: List<String> = emptyList()
    private var unit = ""

    private val density = resources.displayMetrics.density
    private val axis = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_secondary); strokeWidth = 1.5f * density
    }
    private val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x22000000; strokeWidth = 1f * density
    }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.accent); strokeWidth = 3f * density; style = Paint.Style.STROKE
    }
    private val trend = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.good); strokeWidth = 2.5f * density; style = Paint.Style.STROKE
    }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.accent) }
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text); textSize = 13f * density
    }

    fun setData(values: List<Double>, labels: List<String>, unit: String) {
        this.values = values
        this.labels = labels
        this.unit = unit
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val left = 56 * density
        val right = w - 16 * density
        val top = 16 * density
        val bottom = h - 32 * density

        if (values.isEmpty()) {
            canvas.drawText(tr("Brak danych – wykonaj kilka zadań.", "No data yet – do a few tasks."), left, h / 2, txt)
            return
        }
        var min = values.min()
        var max = values.max()
        if (max - min < 1e-6) { min -= 1; max += 1 }
        val pad = (max - min) * 0.1
        min -= pad; max += pad

        fun x(i: Int) = if (values.size == 1) (left + right) / 2 else left + (right - left) * i / (values.size - 1)
        fun y(v: Double) = (bottom - (bottom - top) * (v - min) / (max - min)).toFloat()

        // siatka i opisy osi Y
        for (k in 0..4) {
            val v = min + (max - min) * k / 4
            val yy = y(v)
            canvas.drawLine(left, yy, right, yy, grid)
            canvas.drawText(fmt(v), 4 * density, yy + 4 * density, txt)
        }
        canvas.drawLine(left, top, left, bottom, axis)
        canvas.drawLine(left, bottom, right, bottom, axis)

        // dane
        val path = Path()
        values.forEachIndexed { i, v -> if (i == 0) path.moveTo(x(i), y(v)) else path.lineTo(x(i), y(v)) }
        canvas.drawPath(path, line)
        values.forEachIndexed { i, v -> canvas.drawCircle(x(i), y(v), 4.5f * density, dot) }

        // średnia krocząca z 5 sesji – pokazuje trend
        if (values.size >= 5) {
            val p = Path()
            for (i in values.indices) {
                val win = values.subList(maxOf(0, i - 4), i + 1)
                val yy = y(win.average())
                if (i == 0) p.moveTo(x(i), yy) else p.lineTo(x(i), yy)
            }
            canvas.drawPath(p, trend)
        }

        // daty: pierwsza i ostatnia
        if (labels.isNotEmpty()) {
            canvas.drawText(labels.first(), left, h - 8 * density, txt)
            val last = labels.last()
            canvas.drawText(last, right - txt.measureText(last), h - 8 * density, txt)
        }
    }

    private fun fmt(v: Double) = if (kotlin.math.abs(v) >= 100) "%.0f".format(v) else "%.1f".format(v)
}
