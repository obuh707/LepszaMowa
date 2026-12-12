package pl.treningwymowy.app

import android.media.AudioFormat
import android.speech.tts.SynthesisCallback
import android.speech.tts.SynthesisRequest
import android.speech.tts.TextToSpeech
import android.speech.tts.TextToSpeechService
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig

/**
 * Silnik syntezy mowy Androida z naturalnymi polskimi głosami Piper (sherpa-onnx, bez internetu).
 *
 * Ekrany aplikacji tworzą TextToSpeech z tym silnikiem ([PiperVoices.enginePackage]), więc nic w nich
 * nie trzeba zmieniać: tempo (setSpeechRate), ton (setPitch) i głośność działają jak w silniku Google –
 * także podkreślenie słowa w ćwiczeniu akcentu. Silnik jest też widoczny w ustawieniach Androida
 * (Zamiana tekstu na mowę), więc można go użyć w innych aplikacjach.
 */
class PiperTtsService : TextToSpeechService() {

    private var tts: OfflineTts? = null
    private var loadedId: String? = null
    @Volatile private var stopped = false

    @Synchronized
    private fun engine(): OfflineTts? {
        val v = PiperVoices.selected(this) ?: PiperVoices.ALL.firstOrNull { PiperVoices.installed(this, it) } ?: return null
        if (loadedId == v.id) tts?.let { return it }
        tts?.release(); tts = null; loadedId = null
        val p = PiperVoices.paths(this, v)
        val cfg = OfflineTtsConfig(
            model = OfflineTtsModelConfig(
                vits = OfflineTtsVitsModelConfig(model = p.model, tokens = p.tokens, dataDir = p.dataDir),
                numThreads = maxOf(1, minOf(4, Runtime.getRuntime().availableProcessors() - 2)),
                debug = false,
                provider = "cpu"
            ),
            maxNumSentences = 1
        )
        val t = OfflineTts(assetManager = null, config = cfg)
        tts = t; loadedId = v.id
        return t
    }

    override fun onIsLanguageAvailable(lang: String?, country: String?, variant: String?): Int {
        val ok = if (Lang.EN) lang.equals("eng", true) || lang.equals("en", true)
                 else lang.equals("pol", true) || lang.equals("pl", true)
        if (!ok) return TextToSpeech.LANG_NOT_SUPPORTED
        if (PiperVoices.ALL.none { PiperVoices.installed(this, it) }) return TextToSpeech.LANG_MISSING_DATA
        return if (country.isNullOrEmpty()) TextToSpeech.LANG_AVAILABLE else TextToSpeech.LANG_COUNTRY_AVAILABLE
    }

    override fun onGetLanguage(): Array<String> = if (Lang.EN) arrayOf("eng", "USA", "") else arrayOf("pol", "POL", "")

    override fun onLoadLanguage(lang: String?, country: String?, variant: String?): Int =
        onIsLanguageAvailable(lang, country, variant)

    override fun onStop() { stopped = true }

    override fun onSynthesizeText(request: SynthesisRequest, callback: SynthesisCallback) {
        stopped = false
        val text = request.charSequenceText?.toString() ?: request.text ?: ""
        val engine = runCatching { engine() }.getOrNull()
        if (engine == null) { callback.error(); return }
        if (text.isBlank()) {
            callback.start(engine.sampleRate(), AudioFormat.ENCODING_PCM_16BIT, 1)
            callback.done(); return
        }
        // 100 = normalnie; wyższy ton bez zmiany tempa: wolniejsza synteza + przepróbkowanie (PiperVoices.resample)
        val rate = (request.speechRate / 100f).coerceIn(0.3f, 3f)
        val pitch = (request.pitch / 100f).coerceIn(0.7f, 1.5f)
        val audio = runCatching { engine.generate(text, 0, rate / pitch) }.getOrNull()
        if (audio == null || stopped) { if (audio == null) callback.error(); return }
        val samples = PiperVoices.resample(audio.samples, pitch)
        val pcm = PiperVoices.toPcm16(samples)
        if (callback.start(audio.sampleRate, AudioFormat.ENCODING_PCM_16BIT, 1) != TextToSpeech.SUCCESS) return
        val max = callback.maxBufferSize
        var off = 0
        while (off < pcm.size && !stopped) {
            val n = minOf(max, pcm.size - off)
            if (callback.audioAvailable(pcm, off, n) != TextToSpeech.SUCCESS) return
            off += n
        }
        callback.done()
    }

    override fun onDestroy() {
        tts?.release(); tts = null
        super.onDestroy()
    }
}
