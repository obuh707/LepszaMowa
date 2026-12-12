package pl.lepszamowa.desktop

import pl.treningwymowy.app.ProsodyAnalyzer
import java.io.ByteArrayInputStream
import java.io.File
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip
import javax.sound.sampled.DataLine
import javax.sound.sampled.TargetDataLine
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

/** Nagranie: surowy dźwięk do analiz i wersja wzmocniona do rozpoznawania mowy. */
class Recording(val raw: ShortArray, val pcmForVosk: ByteArray, val speechDetected: Boolean, val peak: Int, val error: Throwable? = null,
                /** Po ilu sekundach od startu nagrywania zaczęła się mowa (-1 = brak). */
                val speechStartSec: Double = -1.0)

/**
 * Nagrywanie z mikrofonu (16 kHz, mono, 16 bit) z wykrywaniem mowy:
 * kończy się po [endSilenceMs] ciszy po mowie, po [maxMs] albo gdy przez [noSpeechMs] nic nie powiedziano.
 * [onFrame] dostaje poziom (dB) co 20 ms i – gdy [withPitch] – wysokość głosu (Hz, 0 = brak).
 */
class Recorder(
    private val endSilenceMs: Int,
    private val maxMs: Int,
    private val noSpeechMs: Int = 10_000,
    private val withPitch: Boolean = false,
    private val onFrame: (db: Double, hz: Double) -> Unit = { _, _ -> },
    private val onSpeechStart: () -> Unit = {},
    private val onDone: (Recording) -> Unit
) {
    companion object {
        const val RATE = 16000
        val FORMAT = AudioFormat(RATE.toFloat(), 16, 1, true, false)
        private const val FRAME = 320   // 20 ms
    }

    @Volatile private var stopRequested = false
    @Volatile private var cancelled = false
    private var thread: Thread? = null

    fun start(): Boolean {
        val line: TargetDataLine = try {
            val l = AudioSystem.getLine(DataLine.Info(TargetDataLine::class.java, FORMAT)) as TargetDataLine
            l.open(FORMAT, FRAME * 2 * 8)
            l
        } catch (t: Throwable) {
            onDone(Recording(ShortArray(0), ByteArray(0), false, 0, t))
            return false
        }
        thread = Thread({ loop(line) }, "nagrywanie").apply { isDaemon = true; start() }
        return true
    }

    fun stop() { stopRequested = true }
    fun cancel() { cancelled = true; stopRequested = true }

    private fun loop(line: TargetDataLine) {
        val all = ShortArrayBuilder(RATE * 10)
        val buf = ByteArray(FRAME * 2)
        val ring = ShortArray(640)
        var frames = 0
        var noise = -60.0
        var noiseAcc = 0.0
        var run = 0
        var speechStartFrame = -1
        var lastSpeechFrame = -1
        var error: Throwable? = null
        try {
            line.start()
            while (!stopRequested) {
                var off = 0
                while (off < buf.size) {
                    val n = line.read(buf, off, buf.size - off)
                    if (n <= 0) break
                    off += n
                }
                val frame = ShortArray(FRAME) { i -> ((buf[2 * i].toInt() and 0xff) or (buf[2 * i + 1].toInt() shl 8)).toShort() }
                all.add(frame)
                var sum = 0.0
                for (s in frame) sum += s.toDouble() * s
                val db = 20 * log10(sqrt(sum / FRAME) / 32768.0 + 1e-9)
                frames++
                // tło: średnia z pierwszych 10 ramek, potem powolne dopasowanie w ciszy
                if (frames <= 10) { noiseAcc += db; if (frames == 10) noise = (noiseAcc / 10).coerceIn(-85.0, -40.0) }
                else {
                    val speech = db > noise + 10 && db > -60
                    if (speech) {
                        run++
                        lastSpeechFrame = frames
                        if (speechStartFrame < 0 && run >= 3) { speechStartFrame = frames - 3; onSpeechStart() }
                    } else {
                        run = 0
                        if (db < noise + 5) noise = (noise * 0.98 + db * 0.02).coerceIn(-85.0, -40.0)
                    }
                }
                var hz = -1.0
                if (withPitch) {
                    System.arraycopy(ring, FRAME, ring, 0, ring.size - FRAME)
                    System.arraycopy(frame, 0, ring, ring.size - FRAME, FRAME)
                    // ton tylko z ramek wyraźnie głośniejszych od tła (szum z mikrofonu komputera dawał linię „u góry”);
                    // wynik na samej granicy zakresu (≥ 390 Hz) to zwykle szum, nie głos
                    if (frames % 2 == 0) hz = if (frames > 10 && db > -55 && db > noise + 8)
                        ProsodyAnalyzer.pitchOfWindow(ring).let { if (it >= 390.0) 0.0 else it } else 0.0
                }
                if (!cancelled) onFrame(db, hz)
                val ms = frames * 20
                if (ms >= maxMs) break
                if (speechStartFrame < 0 && ms >= noSpeechMs) break
                if (speechStartFrame >= 0 && (frames - lastSpeechFrame) * 20 >= endSilenceMs) break
            }
        } catch (t: Throwable) {
            error = t
        } finally {
            runCatching { line.stop(); line.close() }
        }
        if (cancelled) return
        // od 0,3 s przed początkiem mowy
        val samples = all.toArray()
        val from = if (speechStartFrame > 0) max(0, (speechStartFrame - 15) * FRAME) else 0
        val raw = samples.copyOfRange(from, samples.size)
        var peak = 0
        for (s in raw) peak = max(peak, kotlin.math.abs(s.toInt()))
        // rozpoznawanie działa lepiej na głośniejszym nagraniu – wzmocnienie (maks. ×20)
        val gain = if (peak > 0) (0.5 * 32767 / peak).coerceIn(1.0, 20.0) else 1.0
        val pcm = ByteArray(raw.size * 2)
        for (i in raw.indices) {
            val v = (raw[i] * gain).toInt().coerceIn(-32768, 32767)
            pcm[2 * i] = (v and 0xff).toByte(); pcm[2 * i + 1] = (v shr 8).toByte()
        }
        onDone(Recording(raw, pcm, speechStartFrame >= 0, peak, error,
            if (speechStartFrame >= 0) speechStartFrame * 0.02 else -1.0))
    }

    private class ShortArrayBuilder(cap: Int) {
        private var a = ShortArray(cap)
        private var n = 0
        fun add(f: ShortArray) {
            if (n + f.size > a.size) a = a.copyOf(max(a.size * 2, n + f.size))
            System.arraycopy(f, 0, a, n, f.size); n += f.size
        }
        fun toArray() = a.copyOf(n)
    }
}

object Sound {
    fun wavBytes(raw: ShortArray): ByteArray {
        val data = ByteArray(raw.size * 2)
        for (i in raw.indices) { data[2 * i] = (raw[i].toInt() and 0xff).toByte(); data[2 * i + 1] = (raw[i].toInt() shr 8).toByte() }
        val out = java.io.ByteArrayOutputStream()
        AudioSystem.write(AudioInputStream(ByteArrayInputStream(data), Recorder.FORMAT, raw.size.toLong()),
            javax.sound.sampled.AudioFileFormat.Type.WAVE, out)
        return out.toByteArray()
    }

    @Volatile private var clip: Clip? = null

    /** Odtwarza nagranie (z ewentualnym zatrzymaniem poprzedniego). */
    fun play(raw: ShortArray) {
        stop()
        runCatching {
            val c = AudioSystem.getClip()
            c.open(AudioSystem.getAudioInputStream(ByteArrayInputStream(wavBytes(raw))))
            c.start()
            clip = c
        }
    }

    fun stop() { clip?.let { runCatching { it.stop(); it.close() } }; clip = null }

    fun saveWav(raw: ShortArray, f: File) { f.parentFile?.mkdirs(); f.writeBytes(wavBytes(raw)) }

    /** Krótki sygnał (np. koniec czasu). */
    fun beep() { runCatching { java.awt.Toolkit.getDefaultToolkit().beep() } }
}
