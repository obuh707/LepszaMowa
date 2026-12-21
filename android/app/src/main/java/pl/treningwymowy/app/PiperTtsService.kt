package pl.treningwymowy.app

import android.media.AudioFormat
import android.speech.tts.SynthesisCallback
import android.speech.tts.SynthesisRequest
import android.speech.tts.TextToSpeech
import android.speech.tts.TextToSpeechService
import android.speech.tts.Voice
import java.util.Locale

/**
 * Silnik syntezy mowy Androida z naturalnymi polskimi głosami Piper (sherpa-onnx, bez internetu).
 *
 * Ekrany aplikacji tworzą TextToSpeech z tym silnikiem ([PiperVoices.enginePackage]), więc nic w nich
 * nie trzeba zmieniać: tempo (setSpeechRate), ton (setPitch) i głośność działają jak w silniku Google –
 * także podkreślenie słowa w ćwiczeniu akcentu. Silnik jest też widoczny w ustawieniach Androida
 * (Zamiana tekstu na mowę), więc można go użyć w innych aplikacjach.
 */
class PiperTtsService : TextToSpeechService() {

    companion object { const val VOICE = "pl-PL-piper" }

    @Volatile private var stopped = false

    override fun onIsLanguageAvailable(lang: String?, country: String?, variant: String?): Int {
        val pl = lang.equals("pol", true) || lang.equals("pl", true)
        if (!pl) return TextToSpeech.LANG_NOT_SUPPORTED
        if (PiperVoices.ALL.none { PiperVoices.installed(this, it) }) return TextToSpeech.LANG_MISSING_DATA
        return if (country.isNullOrEmpty()) TextToSpeech.LANG_AVAILABLE else TextToSpeech.LANG_COUNTRY_AVAILABLE
    }

    override fun onGetLanguage(): Array<String> = arrayOf("pol", "POL", "")

    override fun onLoadLanguage(lang: String?, country: String?, variant: String?): Int =
        onIsLanguageAvailable(lang, country, variant)

    // Głos podajemy wprost: domyślna wersja tych metod szuka języków w Locale.getAvailableLocales(), a na części
    // telefonów nie ma tam pl_PL – wtedy setLanguage() w aplikacji zwraca „język nieobsługiwany” i lektor milczy.
    override fun onGetVoices(): List<Voice> =
        if (PiperVoices.ALL.none { PiperVoices.installed(this, it) }) emptyList()
        else listOf(Voice(VOICE, Locale("pl", "PL"), Voice.QUALITY_VERY_HIGH, Voice.LATENCY_NORMAL, false, emptySet()))

    override fun onGetDefaultVoiceNameFor(lang: String?, country: String?, variant: String?): String? =
        if (onIsLanguageAvailable(lang, country, variant) >= TextToSpeech.LANG_AVAILABLE) VOICE else null

    override fun onIsValidVoiceName(voiceName: String?): Int = if (voiceName == VOICE) TextToSpeech.SUCCESS else TextToSpeech.ERROR

    override fun onLoadVoice(voiceName: String?): Int {
        val ok = voiceName == VOICE && PiperVoices.ALL.any { PiperVoices.installed(this, it) }
        if (!ok) PiperVoices.log(this, "Silnik: nie można wczytać głosu „$voiceName”")
        return if (ok) TextToSpeech.SUCCESS else TextToSpeech.ERROR
    }

    override fun onStop() { stopped = true }

    override fun onSynthesizeText(request: SynthesisRequest, callback: SynthesisCallback) {
        stopped = false
        val text = request.charSequenceText?.toString() ?: request.text ?: ""
        val engine = runCatching { PiperEngine.get(this) }.getOrNull()
        if (engine == null) { PiperVoices.log(this, "Silnik: brak modelu – błąd syntezy"); callback.error(); return }
        if (text.isBlank()) {
            callback.start(engine.sampleRate(), AudioFormat.ENCODING_PCM_16BIT, 1)
            callback.done(); return
        }
        // 100 = normalnie; wyższy ton bez zmiany tempa: wolniejsza synteza + przepróbkowanie (PiperVoices.resample)
        val rate = (request.speechRate / 100f).coerceIn(0.3f, 3f)
        val pitch = (request.pitch / 100f).coerceIn(0.7f, 1.5f)
        val audio = runCatching { engine.generate(text, 0, rate / pitch) }
            .onFailure { PiperVoices.log(this, "Silnik: synteza nieudana: ${PiperVoices.describe(it)}") }.getOrNull()
        if (audio == null || stopped) { if (audio == null) callback.error(); return }
        val samples = PiperVoices.resample(audio.samples, pitch)
        val pcm = PiperVoices.toPcm16(samples)
        if (callback.start(audio.sampleRate, AudioFormat.ENCODING_PCM_16BIT, 1) != TextToSpeech.SUCCESS) {
            PiperVoices.log(this, "Silnik: Android odrzucił start odtwarzania (${audio.sampleRate} Hz)"); return
        }
        val max = callback.maxBufferSize
        var off = 0
        while (off < pcm.size && !stopped) {
            val n = minOf(max, pcm.size - off)
            if (callback.audioAvailable(pcm, off, n) != TextToSpeech.SUCCESS) return
            off += n
        }
        callback.done()
    }

    override fun onCreate() {
        super.onCreate()
        PiperVoices.log(this, "Silnik Piper uruchomiony (wybrany głos: ${PiperVoices.selectedId(this).ifEmpty { "—" }})")
    }
}
