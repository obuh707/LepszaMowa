package pl.treningwymowy.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import androidx.core.content.ContextCompat
import kotlin.math.ln

/**
 * Podgląd głosu na żywo:
 *  - u góry pasek głośności (−60…0 dB) z opcjonalną zieloną strefą docelową,
 *  - poniżej (opcjonalnie) przewijana linia tonu z ostatnich kilku sekund.
 */
class LiveMeterView(context: Context) : View(context) {

    var showPitch = false
        set(v) { field = v; invalidate() }
    private var levelDb = -90.0
    private var smoothDb = -90.0
    private var zoneTarget: Double? = null
    private var zoneTol = 6.0
    private val pitch = ArrayDeque<Double>()        // Hz, 0 = brak głosu
    private val maxPoints = 150                       // ~6 s przy 40 ms

    private val d = resources.displayMetrics.density
    private fun c(r: Int) = ContextCompat.getColor(context, r)
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x14000000 }
    private val zone = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x5532A852 }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 4f * d; color = c(R.color.accent)
        strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22000000; strokeWidth = 1f * d }
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c(R.color.text_secondary); textSize = 12f * d }

    fun setZone(target: Double?, tolerance: Double = 6.0) { zoneTarget = target; zoneTol = tolerance; invalidate() }

    fun setLevel(db: Double) {
        levelDb = db
        smoothDb = if (db > smoothDb) db else 0.7 * smoothDb + 0.3 * db   // szybki wzrost, wolny spadek
        invalidate()
    }

    fun addPitch(hz: Double) {
        pitch.addLast(hz)
        while (pitch.size > maxPoints) pitch.removeFirst()
        invalidate()
    }

    fun reset() {
        levelDb = -90.0; smoothDb = -90.0; pitch.clear(); invalidate()
    }

    private fun xOfDb(db: Double, l: Float, r: Float) = l + (r - l) * ((db + 60.0) / 60.0).coerceIn(0.0, 1.0).toFloat()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val l = 8 * d
        val r = w - 8 * d
        val barTop = 4 * d
        val barBottom = barTop + 36 * d

        // --- głośność ---
        canvas.drawRoundRect(l, barTop, r, barBottom, 8 * d, 8 * d, bg)
        zoneTarget?.let { t ->
            canvas.drawRect(xOfDb(t - zoneTol, l, r), barTop, xOfDb(t + zoneTol, l, r), barBottom, zone)
        }
        val inZone = zoneTarget?.let { smoothDb in (it - zoneTol)..(it + zoneTol) }
        fill.color = when {
            inZone == true -> c(R.color.good)
            zoneTarget != null && smoothDb < zoneTarget!! - zoneTol -> c(R.color.warn)
            zoneTarget != null -> c(R.color.bad)
            else -> c(R.color.accent)
        }
        canvas.drawRoundRect(l, barTop + 6 * d, xOfDb(smoothDb, l, r), barBottom - 6 * d, 6 * d, 6 * d, fill)
        canvas.drawText(tr("ciszej", "quieter"), l, barBottom + 14 * d, txt)
        val louder = tr("głośniej", "louder")
        canvas.drawText(louder, r - txt.measureText(louder), barBottom + 14 * d, txt)

        if (!showPitch) return
        // --- ton: 70–450 Hz w skali logarytmicznej ---
        val top = barBottom + 24 * d
        val bottom = h - 4 * d
        if (bottom - top < 40 * d) return
        val lo = ln(70.0); val hi = ln(450.0)
        fun y(hz: Double) = (bottom - (bottom - top) * ((ln(hz) - lo) / (hi - lo)).coerceIn(0.0, 1.0)).toFloat()
        for (hz in listOf(100.0, 200.0, 300.0)) {
            val yy = y(hz)
            canvas.drawLine(l, yy, r, yy, grid)
            canvas.drawText("${hz.toInt()} Hz", l, yy - 2 * d, txt)
        }
        val path = Path()
        var started = false
        val step = (r - l) / maxPoints
        pitch.forEachIndexed { i, hz ->
            val x = l + step * (maxPoints - pitch.size + i)
            if (hz <= 0) { started = false; return@forEachIndexed }
            if (!started) { path.moveTo(x, y(hz)); started = true } else path.lineTo(x, y(hz))
        }
        canvas.drawPath(path, line)
    }
}
