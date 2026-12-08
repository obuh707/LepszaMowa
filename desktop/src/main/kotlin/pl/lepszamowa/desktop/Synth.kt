package pl.lepszamowa.desktop

import java.io.ByteArrayInputStream
import java.util.Random
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip
import kotlin.math.PI
import kotlin.math.sin

/** Dźwięki generowane w programie: szum tła (w pętli), tony wzorca mowy śpiewanej, stuknięcie metronomu. */
object Synth {
    private const val SR = 22050
    private val FMT = AudioFormat(SR.toFloat(), 16, 1, true, false)
    @Volatile private var clip: Clip? = null

    private fun clipOf(data: ShortArray): Clip {
        val bytes = ByteArray(data.size * 2)
        for (i in data.indices) { bytes[2 * i] = (data[i].toInt() and 0xff).toByte(); bytes[2 * i + 1] = (data[i].toInt() shr 8).toByte() }
        val c = AudioSystem.getClip()
        c.open(AudioInputStream(ByteArrayInputStream(bytes), FMT, data.size.toLong()))
        return c
    }

    fun stop() { clip?.let { runCatching { it.stop(); it.close() } }; clip = null }

    /** Szum tła w pętli: „cafe” – gwar, „street” – ulica, „tv” – szum. Ten sam przepis co w telefonie. */
    fun playNoise(type: String, level: Double) {
        stop()
        val n = SR * 8
        val rnd = Random(7)
        val out = DoubleArray(n)
        when (type) {
            "street" -> {
                var b = 0.0
                for (i in 0 until n) { b = (b + rnd.nextGaussian() * 0.02) * 0.999; out[i] = b * (0.6 + 0.4 * sin(2 * PI * i / (SR * 4.0))) }
            }
            "tv" -> {
                var b0 = 0.0; var b1 = 0.0; var b2 = 0.0
                for (i in 0 until n) {
                    val w = rnd.nextGaussian()
                    b0 = 0.99765 * b0 + w * 0.0990460; b1 = 0.96300 * b1 + w * 0.2965164; b2 = 0.57000 * b2 + w * 1.0526913
                    out[i] = b0 + b1 + b2 + w * 0.1848
                }
            }
            else -> repeat(6) { v ->
                var lp = 0.0; var hp = 0.0; var prev = 0.0
                val rate = 3.0 + rnd.nextDouble() * 3.0
                val phase0 = rnd.nextDouble() * 2 * PI
                var gate = 1.0
                for (i in 0 until n) {
                    if (i % (SR / 2) == 0) gate = if (rnd.nextDouble() < 0.25) 0.15 else 1.0
                    val w = rnd.nextGaussian()
                    lp += 0.25 * (w - lp)
                    hp = 0.97 * (hp + lp - prev); prev = lp
                    val env = 0.5 + 0.5 * sin(2 * PI * rate * i / SR + phase0)
                    out[i] += hp * env * env * gate * (0.7 + 0.1 * v)
                }
            }
        }
        var rms = 0.0
        for (x in out) rms += x * x
        rms = kotlin.math.sqrt(rms / n).coerceAtLeast(1e-9)
        val fade = SR / 10
        val data = ShortArray(n) { i ->
            var x = out[i] / rms * level * 32767 * 0.35
            if (i < fade) x = x * i / fade + out[n - fade + i] / rms * level * 32767 * 0.35 * (fade - i) / fade
            x.coerceIn(-32767.0, 32767.0).toInt().toShort()
        }
        runCatching { clipOf(data).also { it.loop(Clip.LOOP_CONTINUOUSLY); clip = it } }
    }

    /** Ciąg tonów (Hz, ms) brzmiących jak nucenie. */
    fun playTones(seq: List<Pair<Double, Int>>, gapMs: Int = 120) {
        stop()
        val total = seq.sumOf { (it.second + gapMs) * SR / 1000 }
        val data = ShortArray(total)
        var pos = 0
        for ((hz, ms) in seq) {
            val len = ms * SR / 1000
            val att = SR / 50
            for (i in 0 until len) {
                val t = i.toDouble() / SR
                val env = minOf(1.0, i.toDouble() / att, (len - i).toDouble() / att)
                val v = sin(2 * PI * hz * t) + 0.5 * sin(4 * PI * hz * t) + 0.25 * sin(6 * PI * hz * t)
                data[pos + i] = (v / 1.75 * env * 9000).toInt().toShort()
            }
            pos += len + gapMs * SR / 1000
        }
        runCatching { clipOf(data).also { it.start(); clip = it } }
    }

    /** Krótkie stuknięcie (metronom). */
    fun click(strong: Boolean) {
        val len = SR / 25
        val hz = if (strong) 1400.0 else 1000.0
        val data = ShortArray(len) { i -> (sin(2 * PI * hz * i / SR) * (1 - i.toDouble() / len) * (if (strong) 14000 else 9000)).toInt().toShort() }
        runCatching { val c = clipOf(data); c.addLineListener { e -> if (e.type == javax.sound.sampled.LineEvent.Type.STOP) c.close() }; c.start() }
    }
}
