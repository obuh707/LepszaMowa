package pl.treningwymowy.app

import android.content.Context
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Naturalne polskie głosy lektora (Piper, przez silnik sherpa-onnx) – wspólne dla telefonu i komputera.
 *
 * Głos to archiwum ok. 20 MB (model w wersji int8 + dane wymowy espeak-ng), pobierane raz z wydań
 * sherpa-onnx na GitHubie i rozpakowywane do katalogu aplikacji. Synteza działa potem bez internetu.
 */
object PiperVoices {

    class Voice(val id: String, val name: String, val about: String, val sizeMb: Int) {
        val folder get() = "vits-piper-pl_PL-$id-int8"
        val url get() = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/$folder.tar.bz2"
    }

    val ALL = listOf(
        Voice("gosia-medium", "Gosia", "kobiecy", 20),
        Voice("zenski_wg_glos-medium", "Żeński", "kobiecy", 20),
        Voice("justyna_wg_glos-medium", "Justyna", "kobiecy", 20),
        Voice("meski_wg_glos-medium", "Męski", "męski", 20),
        Voice("jarvis_wg_glos-medium", "Jarvis", "męski", 20),
        Voice("darkman-medium", "Darkman", "męski", 20),
        Voice("bass-high", "Bass", "męski, wyższa jakość (wolniejszy)", 34)
    )

    /** Zdanie do próbki głosu. */
    // ------------------------------------------------------------ dziennik lektora (diagnostyka)

    /** Plik z dziennikiem lektora Piper – ostatnie wpisy, do sprawdzania, czemu głos milczy. */
    fun logFile(ctx: Context) = File(ctx.filesDir, "lektor.log")

    @Synchronized
    fun log(ctx: Context, msg: String) {
        runCatching {
            val f = logFile(ctx)
            val time = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.ROOT).format(java.util.Date())
            val lines = (if (f.exists()) f.readLines() else emptyList()).takeLast(300) + "$time  $msg"
            f.writeText(lines.joinToString("\n") + "\n")
        }
    }

    /** Ostatnie wpisy dziennika (do pokazania w okienku). */
    fun logTail(ctx: Context, n: Int = 12): String =
        runCatching { logFile(ctx).takeIf { it.exists() }?.readLines()?.takeLast(n)?.joinToString("\n") }.getOrNull().orEmpty()

    /** Opis błędu do dziennika: klasa, komunikat i przyczyna. */
    fun describe(e: Throwable): String = buildString {
        append(e.javaClass.simpleName); e.message?.let { append(": ").append(it) }
        e.cause?.let { c -> append(" ← ").append(c.javaClass.simpleName); c.message?.let { append(": ").append(it) } }
    }

    const val SAMPLE = "Dzień dobry! Tak brzmi mój głos. Przeczytaj ze mną kilka słów."

    private const val PREFS = "piper"

    fun byId(id: String?) = ALL.firstOrNull { it.id == id }

    /** Wybrany głos Piper (id) – pusty = lektor systemowy. */
    fun selectedId(ctx: Context): String =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("voice", "") ?: ""

    fun select(ctx: Context, id: String) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("voice", id).apply()
    }

    /** Wybrany i pobrany głos albo null (wtedy lektor systemowy). */
    fun selected(ctx: Context): Voice? = byId(selectedId(ctx))?.takeIf { installed(ctx, it) }

    fun root(ctx: Context) = File(ctx.filesDir, "piper")
    fun dir(ctx: Context, v: Voice) = File(root(ctx), v.folder)

    fun installed(ctx: Context, v: Voice) = File(dir(ctx, v), ".ok").exists()

    class Paths(val model: String, val tokens: String, val dataDir: String)

    fun paths(ctx: Context, v: Voice): Paths {
        val d = dir(ctx, v)
        val model = d.listFiles()?.firstOrNull { it.name.endsWith(".onnx") }
            ?: throw IOException("Brak pliku modelu głosu ${v.name}.")
        return Paths(model.absolutePath, File(d, "tokens.txt").absolutePath, File(d, "espeak-ng-data").absolutePath)
    }

    fun delete(ctx: Context, v: Voice) {
        dir(ctx, v).deleteRecursively()
        if (selectedId(ctx) == v.id) select(ctx, "")
    }

    /**
     * Pobiera i rozpakowuje głos (w tle!). [progress] dostaje pobrane i całkowite bajty (całość może być -1).
     * Przerwane / nieudane pobieranie nie zostawia połowicznego głosu.
     */
    @Throws(IOException::class)
    fun download(ctx: Context, v: Voice, progress: (Long, Long) -> Unit, cancelled: () -> Boolean) {
        val root = root(ctx).apply { mkdirs() }
        val tmp = File(root, "${v.folder}.part")
        tmp.deleteRecursively()
        try {
            var url = URL(v.url)
            var c: HttpURLConnection
            var hops = 0
            while (true) {   // GitHub przekierowuje do serwera z plikami
                c = url.openConnection() as HttpURLConnection
                c.connectTimeout = 20_000; c.readTimeout = 60_000
                c.instanceFollowRedirects = false
                val code = c.responseCode
                if (code in 300..399 && hops++ < 5) { url = URL(url, c.getHeaderField("Location")); c.disconnect(); continue }
                if (code !in 200..299) throw IOException("Serwer odpowiedział kodem $code.")
                break
            }
            val total = c.contentLengthLong
            var done = 0L
            var lastReport = 0L
            val counting = object : FilterInputStream(c.inputStream) {
                override fun read(b: ByteArray, off: Int, len: Int): Int {
                    if (cancelled()) throw IOException("Przerwano pobieranie.")
                    val n = super.read(b, off, len)
                    if (n > 0) { done += n; if (done - lastReport > 256 * 1024) { lastReport = done; progress(done, total) } }
                    return n
                }
            }
            TarArchiveInputStream(BZip2CompressorInputStream(BufferedInputStream(counting, 1 shl 16))).use { tar ->
                val base = tmp.canonicalFile
                while (true) {
                    val e = tar.nextEntry ?: break
                    // archiwum ma jeden katalog główny – pomijamy go
                    val rel = e.name.substringAfter('/', "")
                    if (rel.isEmpty()) continue
                    val out = File(base, rel).canonicalFile
                    if (!out.path.startsWith(base.path + File.separator)) throw IOException("Nieprawidłowa ścieżka w archiwum.")
                    if (e.isDirectory) { out.mkdirs(); continue }
                    out.parentFile?.mkdirs()
                    out.outputStream().use { copy(tar, it) }
                }
            }
            c.disconnect()
            progress(total.coerceAtLeast(done), total)
            if (tmp.listFiles()?.none { it.name.endsWith(".onnx") } != false) throw IOException("Archiwum nie zawiera modelu głosu.")
            File(tmp, ".ok").writeText(v.id)
            val dest = dir(ctx, v)
            dest.deleteRecursively()
            if (!tmp.renameTo(dest)) throw IOException("Nie udało się zapisać głosu.")
        } catch (e: Exception) {
            tmp.deleteRecursively()
            throw if (e is IOException) e else IOException(e.message ?: e.javaClass.simpleName, e)
        }
    }

    private fun copy(i: InputStream, o: java.io.OutputStream) {
        val buf = ByteArray(1 shl 16)
        while (true) { val n = i.read(buf); if (n <= 0) break; o.write(buf, 0, n) }
    }

    // ------------------------------------------------------------ obróbka dźwięku (wspólna)

    /**
     * Wyższy ton bez zmiany tempa: generujemy wolniej o [pitch], potem „przyspieszamy” przez
     * przepróbkowanie – ton rośnie o [pitch], a długość wraca do zamierzonej. Prosto i bez artefaktów
     * przy małych zmianach (do ok. ±30%).
     */
    fun resample(x: FloatArray, factor: Float): FloatArray {
        if (factor == 1f || x.isEmpty()) return x
        val n = (x.size / factor).toInt().coerceAtLeast(1)
        return FloatArray(n) { i ->
            val p = i * factor
            val k = p.toInt()
            val f = p - k
            val a = x[minOf(k, x.size - 1)]; val b = x[minOf(k + 1, x.size - 1)]
            a + (b - a) * f
        }
    }

    fun toPcm16(x: FloatArray, gain: Float = 1f): ByteArray {
        val out = ByteArray(x.size * 2)
        for (i in x.indices) {
            val v = (x[i] * gain * 32767f).toInt().coerceIn(-32768, 32767)
            out[2 * i] = (v and 0xff).toByte(); out[2 * i + 1] = (v shr 8).toByte()
        }
        return out
    }
}
