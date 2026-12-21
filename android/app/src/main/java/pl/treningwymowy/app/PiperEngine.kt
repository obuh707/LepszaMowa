package pl.treningwymowy.app

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig

/**
 * Model Piper w pamięci – wspólny dla silnika syntezy ([PiperTtsService]) i dla próby głosu w oknie
 * „Głos lektora”. Błędy trafiają do dziennika lektora ([PiperVoices.log]).
 */
object PiperEngine {
    private var tts: OfflineTts? = null
    private var loadedId: String? = null

    /** Model dla [v] (albo wybranego / pierwszego pobranego głosu); wyjątek, gdy nie da się go wczytać. */
    @Synchronized
    fun get(ctx: Context, v: PiperVoices.Voice? = null): OfflineTts {
        val voice = v ?: PiperVoices.selected(ctx) ?: PiperVoices.ALL.firstOrNull { PiperVoices.installed(ctx, it) }
            ?: throw IllegalStateException("Brak pobranego głosu Piper.")
        if (loadedId == voice.id) tts?.let { return it }
        tts?.release(); tts = null; loadedId = null
        val t0 = System.currentTimeMillis()
        val p = PiperVoices.paths(ctx, voice)
        val cfg = OfflineTtsConfig(
            model = OfflineTtsModelConfig(
                vits = OfflineTtsVitsModelConfig(model = p.model, tokens = p.tokens, dataDir = p.dataDir),
                numThreads = maxOf(1, minOf(4, Runtime.getRuntime().availableProcessors() - 2)),
                debug = false,
                provider = "cpu"
            ),
            maxNumSentences = 1
        )
        val t = try { OfflineTts(assetManager = null, config = cfg) } catch (e: Throwable) {
            PiperVoices.log(ctx, "Nie wczytano głosu ${voice.id}: ${PiperVoices.describe(e)}"); throw e
        }
        PiperVoices.log(ctx, "Wczytano głos ${voice.id} (${System.currentTimeMillis() - t0} ms, ${t.sampleRate()} Hz)")
        tts = t; loadedId = voice.id
        return t
    }

    @Synchronized
    fun release() { tts?.release(); tts = null; loadedId = null }

    /**
     * Próba głosu [v] bez silnika syntezy Androida: synteza tutaj i odtworzenie przez AudioTrack.
     * Zwraca opis wyniku (wywoływać w tle).
     */
    fun test(ctx: Context, v: PiperVoices.Voice): String {
        return try {
            val t0 = System.currentTimeMillis()
            val engine = get(ctx, v)
            val audio = engine.generate(PiperVoices.SAMPLE, 0, 1f)
            val ms = System.currentTimeMillis() - t0
            val pcm = PiperVoices.toPcm16(audio.samples)
            PiperVoices.log(ctx, "Próba głosu ${v.id}: ${audio.samples.size} próbek w $ms ms")
            if (pcm.isEmpty()) return "Synteza nie dała dźwięku (0 próbek)."
            val track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(audio.sampleRate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(pcm.size)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(pcm.size * 1000L / 2 / audio.sampleRate + 300)
            runCatching { track.stop(); track.release() }
            "Głos działa: synteza ${"%.1f".format(ms / 1000.0)} s."
        } catch (e: Throwable) {
            PiperVoices.log(ctx, "Próba głosu ${v.id} nieudana: ${PiperVoices.describe(e)}")
            "Błąd: ${PiperVoices.describe(e)}"
        }
    }
}
