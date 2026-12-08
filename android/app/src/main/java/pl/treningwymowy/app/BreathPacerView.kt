package pl.treningwymowy.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import androidx.core.content.ContextCompat
import kotlin.math.min

/**
 * Koło oddechu: rośnie przy wdechu, stoi przy zatrzymaniu, maleje przy wydechu.
 * W środku napis fazy i liczba sekund do końca fazy.
 */
class BreathPacerView(context: Context) : View(context) {

    enum class Phase { IDLE, INHALE, HOLD, EXHALE, REST }

    private var phase = Phase.IDLE
    private var progress = 0f          // 0..1 w obrębie fazy
    private var label = ""
    private var secondsLeft = 0
    private var countdownOnly = false  // krok bez rytmu oddechu – tylko odliczanie

    private val d = resources.displayMetrics.density
    private fun c(r: Int) = ContextCompat.getColor(context, r)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f * d; color = 0x33000000 }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val big = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c(R.color.white); textSize = 40f * d; textAlign = Paint.Align.CENTER; isFakeBoldText = true }
    private val small = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c(R.color.text); textSize = 20f * d; textAlign = Paint.Align.CENTER }

    fun show(phase: Phase, progress: Float, label: String, secondsLeft: Int) {
        this.phase = phase; this.progress = progress.coerceIn(0f, 1f)
        this.label = label; this.secondsLeft = secondsLeft; countdownOnly = false
        invalidate()
    }

    fun showCountdown(secondsLeft: Int, progress: Float) {
        phase = Phase.IDLE; this.progress = progress; label = ""; this.secondsLeft = secondsLeft; countdownOnly = true
        invalidate()
    }

    fun clear() { phase = Phase.IDLE; label = ""; secondsLeft = 0; countdownOnly = false; invalidate() }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val labelSpace = 34 * d
        val cy = (height - labelSpace) / 2f
        val maxR = min(width / 2f, (height - labelSpace) / 2f) - 6 * d
        val minR = maxR * 0.35f
        canvas.drawCircle(cx, cy, maxR, ring)

        if (countdownOnly) {
            // krok z odliczaniem: łuk postępu jako wypełnione koło średniej wielkości
            fill.color = c(R.color.text_secondary)
            fill.alpha = 70
            canvas.drawCircle(cx, cy, minR + (maxR - minR) * 0.5f, fill)
            if (secondsLeft > 0) canvas.drawText("$secondsLeft", cx, cy + 14 * d, big)
            return
        }
        if (phase == Phase.IDLE) return

        // płynne przejście (ease in-out)
        val t = progress
        val ease = (t * t * (3 - 2 * t))
        val r = when (phase) {
            Phase.INHALE -> minR + (maxR - minR) * ease
            Phase.HOLD -> maxR
            Phase.EXHALE -> maxR - (maxR - minR) * ease
            Phase.REST, Phase.IDLE -> minR
        }
        fill.color = c(when (phase) {
            Phase.INHALE -> R.color.accent
            Phase.HOLD -> R.color.warn
            Phase.EXHALE -> R.color.good
            else -> R.color.text_secondary
        })
        fill.alpha = 220
        canvas.drawCircle(cx, cy, r, fill)
        if (secondsLeft > 0) canvas.drawText("$secondsLeft", cx, cy + 14 * d, big)
        canvas.drawText(label, cx, height - 8 * d, small)
    }
}
