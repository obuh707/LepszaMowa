package pl.treningwymowy.app

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.Random
import kotlin.math.PI
import kotlin.math.sin

/** Dźwięki generowane w aplikacji: szum tła (w pętli) i proste tony do wzoru mowy śpiewanej. */
object SoundSynth {

    private const val SR = 22050

    private fun track(data: ShortArray, loop: Boolean): AudioTrack {
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SR)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(data.size * 2)
            .build()
        t.write(data, 0, data.size)
        if (loop) t.setLoopPoints(0, data.size, -1)
        return t
    }

    /** Szum tła: „cafe” – gwar podobny do rozmów, „street” – niski pomruk ulicy, „tv” – szum. */
    fun noise(type: String, level: Double): AudioTrack {
        val n = SR * 8
        val rnd = Random(7)
        val out = DoubleArray(n)
        when (type) {
            "street" -> {
                // szum brązowy + powolne narastanie/opadanie (przejeżdżające auta)
                var b = 0.0
                for (i in 0 until n) {
                    b = (b + rnd.nextGaussian() * 0.02) * 0.999
                    val swell = 0.6 + 0.4 * sin(2 * PI * i / (SR * 4.0))
                    out[i] = b * swell
                }
            }
            "tv" -> {
                // szum różowy (filtr Paula Kelleta, wersja uproszczona)
                var b0 = 0.0; var b1 = 0.0; var b2 = 0.0
                for (i in 0 until n) {
                    val w = rnd.nextGaussian()
                    b0 = 0.99765 * b0 + w * 0.0990460
                    b1 = 0.96300 * b1 + w * 0.2965164
                    b2 = 0.57000 * b2 + w * 1.0526913
                    out[i] = b0 + b1 + b2 + w * 0.1848
                }
            }
            else -> {
                // „gwar”: kilka głosów – szum w paśmie mowy, modulowany w rytmie sylab (3–6 Hz), z losowymi pauzami
                repeat(6) { v ->
                    var lp = 0.0; var hp = 0.0; var prev = 0.0
                    val rate = 3.0 + rnd.nextDouble() * 3.0
                    val phase0 = rnd.nextDouble() * 2 * PI
                    var gate = 1.0
                    for (i in 0 until n) {
                        if (i % (SR / 2) == 0) gate = if (rnd.nextDouble() < 0.25) 0.15 else 1.0
                        val w = rnd.nextGaussian()
                        lp += 0.25 * (w - lp)                 // dolnoprzepustowy ~1,5 kHz
                        hp = 0.97 * (hp + lp - prev); prev = lp   // górnoprzepustowy ~150 Hz
                        val env = 0.5 + 0.5 * sin(2 * PI * rate * i / SR + phase0)
                        out[i] += hp * env * env * gate * (0.7 + 0.1 * v)
                    }
                }
            }
        }
        // normalizacja do zadanego poziomu (RMS) + łagodne przejście na złączeniu pętli
        var rms = 0.0
        for (x in out) rms += x * x
        rms = kotlin.math.sqrt(rms / n).coerceAtLeast(1e-9)
        val fade = SR / 10
        val data = ShortArray(n) { i ->
            var x = out[i] / rms * level * 32767 * 0.35
            if (i < fade) x = x * i / fade + out[n - fade + i] / rms * level * 32767 * 0.35 * (fade - i) / fade
            x.coerceIn(-32767.0, 32767.0).toInt().toShort()
        }
        return track(data, loop = true)
    }

    /** Ciąg tonów (Hz, ms) z krótkimi przerwami – brzmienie zbliżone do nucenia (kilka harmonicznych). */
    fun tones(seq: List<Pair<Double, Int>>, gapMs: Int = 120): AudioTrack {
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
        return track(data, loop = false)
    }
}
