package pl.lepszamowa.desktop

import pl.treningwymowy.app.PiperVoices
import java.util.Base64
import java.util.concurrent.TimeUnit

/**
 * Lektor: na Windows przez wbudowaną syntezę mowy (System.Speech) z polskim głosem, np. „Microsoft Paulina”.
 * Każda wypowiedź uruchamia krótki skrypt PowerShell; tekst przekazujemy w Base64 (bez kłopotów z polskimi znakami).
 */
object Tts {
    private val isWindows = System.getProperty("os.name").lowercase().contains("win")
    @Volatile private var process: Process? = null
    @Volatile var polishVoice: String? = null
        private set
    @Volatile var checked = false
        private set

    val available: Boolean get() = (isWindows && polishVoice != null) || piperVoice() != null

    /** Wybrany i pobrany naturalny głos Piper (wtedy ma pierwszeństwo przed głosem Windows). */
    fun piperVoice() = PiperVoices.selected(App)

    /** Nazwa lektora do pokazania w programie. */
    fun voiceName(): String = piperVoice()?.let { "${it.name} (Piper)" } ?: polishVoice?.removePrefix("Microsoft ")?.let { "$it (Windows)" } ?: "brak"

    /** Sprawdza w tle, czy jest polski głos (wywołać raz na starcie). */
    fun detect(onResult: (String?) -> Unit) {
        if (!isWindows) { checked = true; onResult(null); return }
        Thread {
            val name = runCatching {
                val p = ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-Command",
                    "Add-Type -AssemblyName System.Speech; " +
                        "(New-Object System.Speech.Synthesis.SpeechSynthesizer).GetInstalledVoices() | " +
                        "Where-Object { \$_.VoiceInfo.Culture.Name -eq 'pl-PL' } | " +
                        "ForEach-Object { \$_.VoiceInfo.Name } | Select-Object -First 1")
                    .redirectErrorStream(true).start()
                val out = p.inputStream.bufferedReader().readText().trim()
                p.waitFor(20, TimeUnit.SECONDS)
                out.lines().lastOrNull { it.isNotBlank() }?.trim()?.takeIf { it.isNotEmpty() && !it.contains("Exception") }
            }.getOrNull()
            polishVoice = name
            checked = true
            onResult(name)
        }.apply { isDaemon = true }.start()
    }

    /** Czyta tekst; [rate] od -10 (wolno) do 10 (szybko). [onDone] wołane po zakończeniu (w wątku tła). */
    fun speak(text: String, rate: Int = -1, onDone: () -> Unit = {}) {
        val pv = piperVoice()
        if (pv != null) runPiper(listOf(Piper.Part(text, speed(rate))), onDone) { run(text, null, rate, onDone) }
        else run(text, null, rate, onDone)
    }

    /** Tempo Pipera odpowiadające szybkości głosu Windows (-10…10). */
    private fun speed(rate: Int) = (1f + rate * 0.08f).coerceIn(0.5f, 1.6f)

    /** Piper w tle; gdy się nie uda (np. uszkodzony głos) – [fallback] (głos Windows). */
    private fun runPiper(parts: List<Piper.Part>, onDone: () -> Unit, fallback: () -> Unit) {
        stop()
        val pv = piperVoice() ?: return fallback()
        Thread {
            val r = runCatching { Piper.speakParts(pv, parts) }
            r.onSuccess { finished -> if (finished) onDone() }
                .onFailure { e ->
                    PiperVoices.log(App, "Piper (${pv.id}) nie zadziałał: ${PiperVoices.describe(e)}" +
                        if (polishVoice != null && isWindows) " – czyta głos Windows" else "")
                    if (polishVoice != null && isWindows) fallback() else onDone()
                }
        }.apply { isDaemon = true }.start()
    }

    /**
     * Czyta zdanie z naciskiem na słowo [target]: wyżej, wolniej i głośniej (SSML), reszta ciszej.
     * Gdy głos nie obsłuży SSML – czyta zwykle.
     */
    fun speakStressed(tokens: List<String>, target: Int, rate: Int = -1, onDone: () -> Unit = {}) {
        if (piperVoice() != null) {
            // Piper nie zna SSML – słowo akcentowane osobno: wolniej, wyżej i głośniej, reszta trochę ciszej
            val sp = speed(rate)
            val parts = listOf(
                Piper.Part(tokens.take(target).joinToString(" "), sp, 1f, 0.8f),
                Piper.Part(tokens.getOrElse(target) { "" }, sp * 0.72f, 1.22f, 1.45f),
                Piper.Part(tokens.drop(target + 1).joinToString(" "), sp, 1f, 0.8f)
            )
            runPiper(parts, onDone) { speakStressedWindows(tokens, target, rate, onDone) }
            return
        }
        speakStressedWindows(tokens, target, rate, onDone)
    }

    private fun speakStressedWindows(tokens: List<String>, target: Int, rate: Int, onDone: () -> Unit) {
        fun x(t: String) = t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val before = tokens.take(target).joinToString(" ")
        val after = tokens.drop(target + 1).joinToString(" ")
        val ssml = buildString {
            append("<speak version=\"1.0\" xmlns=\"http://www.w3.org/2001/10/synthesis\" xml:lang=\"pl-PL\">")
            if (before.isNotBlank()) append("<prosody volume=\"medium\">${x(before)}</prosody> ")
            append("<prosody pitch=\"high\" rate=\"slow\" volume=\"x-loud\"><emphasis level=\"strong\">${x(tokens.getOrElse(target) { "" })}</emphasis></prosody>")
            if (after.isNotBlank()) append(" <prosody volume=\"medium\">${x(after)}</prosody>")
            append("</speak>")
        }
        run(tokens.joinToString(" "), ssml, rate, onDone)
    }

    private fun run(text: String, ssml: String?, rate: Int, onDone: () -> Unit) {
        stop()
        val voice = polishVoice
        if (!isWindows || voice == null) { onDone(); return }
        Thread {
            fun b64(t: String) = Base64.getEncoder().encodeToString(t.toByteArray(Charsets.UTF_8))
            val say = if (ssml == null) "\$s.Speak(\$t)" else
                "\$x = [Text.Encoding]::UTF8.GetString([Convert]::FromBase64String('${b64(ssml)}')); " +
                    "try { \$s.SpeakSsml(\$x) } catch { \$s.Speak(\$t) }"
            val script = "Add-Type -AssemblyName System.Speech; " +
                "\$s = New-Object System.Speech.Synthesis.SpeechSynthesizer; " +
                "\$s.SelectVoice('${voice.replace("'", "''")}'); \$s.Rate = $rate; " +
                "\$t = [Text.Encoding]::UTF8.GetString([Convert]::FromBase64String('${b64(text)}')); $say"
            runCatching {
                val p = ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-Command", script)
                    .redirectErrorStream(true).start()
                process = p
                p.inputStream.readAllBytes()
                p.waitFor(120, TimeUnit.SECONDS)
            }
            val wasStopped = process == null
            process = null
            if (!wasStopped) onDone()
        }.apply { isDaemon = true }.start()
    }

    fun stop() {
        Piper.stop()
        val p = process ?: return
        process = null
        runCatching { p.descendants().forEach { it.destroy() }; p.destroy() }
    }
}
