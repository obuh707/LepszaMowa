package pl.treningwymowy.app

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Nagrywa jedną wypowiedź z mikrofonu (PCM 16 bit, mono, 16 kHz) i sam wykrywa
 * jej początek i koniec na podstawie głośności (prosty detektor mowy, dopasowujący
 * się do szumu tła). Wynik: wycięty i znormalizowany fragment z mową.
 */
class VoiceRecorder(
    private val listener: Listener,
    /** Ile ciszy po mowie kończy nagranie (dla zdań dłużej – przerwy między słowami). */
    private val endSilenceMs: Int = 800,
    private val maxMs: Int = 8000,
    private val noSpeechTimeoutMs: Int = 6000,
    /** Opcjonalnie: każda ramka 20 ms (kopia próbek) i jej głośność w dB – wołane w wątku nagrywania. */
    private val frameListener: ((ShortArray, Double) -> Unit)? = null,
    /**
     * Nieprzetworzony mikrofon (bez tłumienia szumów telefonu). Potrzebny przy wydechach „ffff”:
     * systemowe tłumienie traktuje równy szum oddechu jak szum tła i wycisza go po ok. sekundzie.
     */
    private val unprocessed: Boolean = false
) {

    interface Listener {
        fun onLevel(level: Float)          // 0..1, do wskaźnika głośności
        fun onSpeechStart()
        fun onFinished(result: Result)
    }

    class Result(
        val pcm: ByteArray,               // wycięta, znormalizowana mowa (pusta, gdy nie wykryto)
        val speechDetected: Boolean,
        val peak: Int,                    // szczyt surowego sygnału 0..32767
        val gain: Double = 1.0,           // wzmocnienie użyte przy normalizacji (surowy = pcm / gain)
        val error: Throwable? = null,     // błąd nagrywania (wtedy speechDetected = false)
        val speechStartSec: Double = -1.0 // po ilu sekundach od startu nagrywania zaczęła się mowa (-1 = brak)
    )

    companion object {
        const val RATE = 16000
        private const val FRAME = 320                 // 20 ms
        private const val FRAME_MS = 20
        private const val START_FRAMES = 3            // 60 ms głosu = początek mowy
        private const val PAD_FRAMES = 15             // 300 ms zapasu przed i po
        private const val MIN_THRESHOLD = 120.0
        private const val NOISE_FACTOR = 3.0
    }

    @Volatile private var running = false
    @Volatile private var cancelled = false
    private val main = Handler(Looper.getMainLooper())

    @SuppressLint("MissingPermission") // sprawdzane w MainActivity
    private fun openRecord(source: Int): AudioRecord? {
        val min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (min <= 0) return null
        return try {
            val r = AudioRecord(source, RATE, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, maxOf(min, RATE))
            if (r.state == AudioRecord.STATE_INITIALIZED) r else { r.release(); null }
        } catch (e: Exception) { null }
    }

    fun start(): Boolean {
        val rec = (if (unprocessed) openRecord(MediaRecorder.AudioSource.UNPROCESSED) else null)
            ?: openRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION)
            ?: openRecord(MediaRecorder.AudioSource.MIC) ?: return false
        running = true
        cancelled = false
        try { rec.startRecording() } catch (e: Exception) { rec.release(); return false }
        Thread({
            try {
                loop(rec)
            } catch (t: Throwable) {
                runCatching { rec.release() }
                if (!cancelled) main.post { if (!cancelled) listener.onFinished(Result(ByteArray(0), false, 0, 1.0, t)) }
            }
        }, "VoiceRecorder").start()
        return true
    }

    /** Kończy nagrywanie i przekazuje to, co nagrano (np. przycisk „Skończyłem”). */
    fun stop() {
        running = false
    }

    fun cancel() {
        cancelled = true
        running = false
    }

    private fun loop(rec: AudioRecord) {
        // bufor startowy na maks. 10 s – rośnie w miarę potrzeby
        // (RATE * maxMs przekraczało zakres Int dla nagrań > 134 s)
        var samples = ShortArray(RATE / 1000 * minOf(maxMs, 10_000) + FRAME)
        var total = 0
        val frame = ShortArray(FRAME)
        var idx = 0
        var noise = 0.0
        var noiseAcc = 0.0
        var consecutive = 0
        var started = false
        var startFrame = 0
        var lastSpeech = 0
        var silence = 0
        var peak = 0

        try {
            while (running) {
                // wczytaj pełną ramkę
                var got = 0
                while (got < FRAME && running) {
                    val n = rec.read(frame, got, FRAME - got)
                    if (n < 0) { running = false; break }
                    got += n
                }
                if (got < FRAME) break
                if (total + FRAME > samples.size) samples = samples.copyOf(samples.size * 2)
                System.arraycopy(frame, 0, samples, total, FRAME)
                total += FRAME

                var sum = 0.0
                for (s in frame) {
                    val v = s.toInt()
                    sum += (v * v).toDouble()
                    val a = abs(v)
                    if (a > peak) peak = a
                }
                val rms = sqrt(sum / FRAME)
                frameListener?.invoke(frame.copyOf(), 20 * kotlin.math.log10(rms / 32768.0 + 1e-9))
                val level = (rms / 3000.0).coerceIn(0.0, 1.0).toFloat()
                main.post { if (!cancelled) listener.onLevel(level) }

                // pierwsze 160 ms – ocena szumu tła
                if (idx < 8) {
                    noiseAcc += rms
                    if (idx == 7) noise = (noiseAcc / 8).coerceIn(30.0, 400.0)
                    idx++
                    continue
                }
                val threshold = maxOf(noise * NOISE_FACTOR, MIN_THRESHOLD)
                val speech = rms > threshold

                if (!started) {
                    if (speech) {
                        consecutive++
                        if (consecutive >= START_FRAMES) {
                            started = true
                            startFrame = idx - START_FRAMES + 1
                            lastSpeech = idx
                            main.post { if (!cancelled) listener.onSpeechStart() }
                        }
                    } else {
                        consecutive = 0
                        noise = 0.95 * noise + 0.05 * rms
                    }
                    if (idx * FRAME_MS >= noSpeechTimeoutMs) running = false
                } else {
                    if (speech) { lastSpeech = idx; silence = 0 } else silence++
                    if (silence * FRAME_MS >= endSilenceMs) running = false
                }
                if (idx * FRAME_MS >= maxMs) running = false
                idx++
            }
        } finally {
            try { rec.stop() } catch (_: Exception) {}
            rec.release()
        }
        if (cancelled) return

        val result = if (!started) {
            Result(ByteArray(0), false, peak)
        } else {
            val from = maxOf(0, startFrame - PAD_FRAMES) * FRAME
            val to = minOf(total, (lastSpeech + 1 + PAD_FRAMES) * FRAME)
            val (pcm, gain) = normalize(samples, from, to)
            Result(pcm, true, peak, gain, speechStartSec = startFrame * FRAME_MS / 1000.0)
        }
        main.post { if (!cancelled) listener.onFinished(result) }
    }

    /** Wzmacnia nagranie tak, by szczyt był ok. 80% skali (maks. 8×), zwraca bajty little-endian. */
    private fun normalize(s: ShortArray, from: Int, to: Int): Pair<ByteArray, Double> {
        var p = 1
        for (i in from until to) p = maxOf(p, abs(s[i].toInt()))
        val gain = minOf(8.0, 26000.0 / p)
        val out = ByteArray((to - from) * 2)
        var o = 0
        for (i in from until to) {
            val v = (s[i] * gain).toInt().coerceIn(-32768, 32767)
            out[o++] = (v and 0xFF).toByte()
            out[o++] = ((v shr 8) and 0xFF).toByte()
        }
        return out to gain
    }
}
