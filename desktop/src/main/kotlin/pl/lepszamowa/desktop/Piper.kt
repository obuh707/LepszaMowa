package pl.lepszamowa.desktop

import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import pl.treningwymowy.app.PiperVoices
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.SourceDataLine

/**
 * Lektor Piper na komputerze: synteza przez sherpa-onnx (bez internetu) i odtwarzanie przez Javę.
 * Model jest ładowany raz (ok. 1 s) i trzymany w pamięci do zmiany głosu.
 */
object Piper {
    private var tts: OfflineTts? = null
    private var loadedId: String? = null
    @Volatile private var line: SourceDataLine? = null
    @Volatile private var generation = 0

    @Synchronized
    private fun engine(v: PiperVoices.Voice): OfflineTts {
        if (loadedId == v.id) tts?.let { return it }
        tts?.release(); tts = null; loadedId = null
        val p = PiperVoices.paths(App, v)
        val vits = OfflineTtsVitsModelConfig.builder().setModel(p.model).setTokens(p.tokens).setDataDir(p.dataDir).build()
        val model = OfflineTtsModelConfig.builder().setVits(vits)
            .setNumThreads(maxOf(1, minOf(4, Runtime.getRuntime().availableProcessors() - 1))).setDebug(false).build()
        val t0 = System.currentTimeMillis()
        val t = try { OfflineTts(OfflineTtsConfig.builder().setModel(model).setMaxNumSentences(2).build()) } catch (e: Throwable) {
            PiperVoices.log(App, "Nie wczytano głosu ${v.id}: ${PiperVoices.describe(e)}"); throw e
        }
        PiperVoices.log(App, "Wczytano głos ${v.id} (${System.currentTimeMillis() - t0} ms)")
        tts = t; loadedId = v.id
        return t
    }

    /** Dźwięk zdania: (próbki, częstotliwość). [speed] > 1 – szybciej, [pitch] > 1 – wyżej (tempo bez zmian). */
    fun synth(v: PiperVoices.Voice, text: String, speed: Float = 1f, pitch: Float = 1f): Pair<FloatArray, Int> {
        val a = engine(v).generate(text, 0, speed / pitch)
        return PiperVoices.resample(a.samples, pitch) to a.sampleRate
    }

    /**
     * Mówi [parts] po kolei (tekst, tempo, ton, głośność) z krótką pauzą między nimi – tak lektor
     * podkreśla słowo w ćwiczeniu akcentu. Blokuje do końca (wywoływać w tle); [stop] przerywa.
     */
    fun speakParts(v: PiperVoices.Voice, parts: List<Part>): Boolean {
        val my = ++generation
        var rate = 22050
        val pcm = java.io.ByteArrayOutputStream()
        for ((i, p) in parts.withIndex()) {
            if (p.text.isBlank()) continue
            val (s, r) = synth(v, p.text, p.speed, p.pitch)
            if (my != generation) return false
            rate = r
            if (i > 0) pcm.write(ByteArray(r * 2 * 120 / 1000))   // 120 ms ciszy
            pcm.write(PiperVoices.toPcm16(s, p.gain))
        }
        if (pcm.size() == 0) PiperVoices.log(App, "Piper: synteza nie dała dźwięku")
        val ok = play(pcm.toByteArray(), rate, my)
        if (!logged) { logged = true; PiperVoices.log(App, "Piper: pierwsze odtworzenie ${pcm.size() / 2} próbek, $rate Hz" + if (ok) "" else " (przerwane)") }
        return ok
    }
    @Volatile private var logged = false

    class Part(val text: String, val speed: Float = 1f, val pitch: Float = 1f, val gain: Float = 1f)

    private fun play(bytes: ByteArray, rate: Int, my: Int): Boolean {
        val fmt = AudioFormat(rate.toFloat(), 16, 1, true, false)
        val l = try { AudioSystem.getSourceDataLine(fmt) } catch (e: Throwable) {
            PiperVoices.log(App, "Piper: brak wyjścia dźwięku Java ($rate Hz): ${PiperVoices.describe(e)}"); throw e
        }
        l.open(fmt, rate)          // ok. 0,5 s bufora
        line = l
        try {
            l.start()
            var off = 0
            while (off < bytes.size && my == generation) {
                val n = minOf(4096, bytes.size - off)
                off += l.write(bytes, off, n)
            }
            if (my == generation) l.drain()
        } finally {
            runCatching { l.stop(); l.close() }
            if (line === l) line = null
        }
        return my == generation
    }

    fun stop() {
        generation++
        line?.let { runCatching { it.stop(); it.flush() } }
    }
}
