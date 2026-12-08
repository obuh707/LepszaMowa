package pl.lepszamowa.desktop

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

    val available: Boolean get() = isWindows && polishVoice != null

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
        stop()
        val voice = polishVoice
        if (!isWindows || voice == null) { onDone(); return }
        Thread {
            val b64 = Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))
            val script = "Add-Type -AssemblyName System.Speech; " +
                "\$s = New-Object System.Speech.Synthesis.SpeechSynthesizer; " +
                "\$s.SelectVoice('${voice.replace("'", "''")}'); \$s.Rate = $rate; " +
                "\$t = [Text.Encoding]::UTF8.GetString([Convert]::FromBase64String('$b64')); \$s.Speak(\$t)"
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
        val p = process ?: return
        process = null
        runCatching { p.descendants().forEach { it.destroy() }; p.destroy() }
    }
}
