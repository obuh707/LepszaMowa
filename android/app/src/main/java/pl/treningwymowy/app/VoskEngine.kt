package pl.treningwymowy.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import org.vosk.LibVosk
import org.vosk.LogLevel
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.zip.ZipInputStream

/**
 * Rozpoznawanie mowy offline (Vosk, polski model vosk-model-small-pl-0.22, ok. 50 MB;
 * wersja angielska: vosk-model-small-en-us-0.15, ok. 40 MB).
 * Model pobierany jest jednorazowo do pamięci aplikacji.
 * Rozpoznawanie jest ograniczone do słów z listy (+ "[unk]" = coś spoza listy),
 * więc system wybiera, które słowo z listy najlepiej pasuje i jak bardzo jest pewny.
 */
object VoskEngine {

    val MODEL_URL: String = byLang(
        "https://alphacephei.com/vosk/models/vosk-model-small-pl-0.22.zip",
        "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip")
    private val DIR: String = byLang("vosk-pl", "vosk-en")
    private const val MARKER = ".installed"
    private val PL get() = Lang.locale
    private const val SAMPLE_RATE = 16000f   // nagrania 16 kHz (telefon i komputer)

    @Volatile private var model: Model? = null
    @Volatile private var vocabulary: Set<String>? = null

    private fun modelDir(ctx: Context) = File(ctx.filesDir, DIR)

    fun isInstalled(ctx: Context) = File(modelDir(ctx), MARKER).exists()
    val isLoaded get() = model != null

    /** Pobiera i rozpakowuje model (wywoływać w tle). onProgress: 0..100 lub -1 gdy rozmiar nieznany. */
    @Throws(IOException::class)
    fun download(ctx: Context, onProgress: (Int) -> Unit) {
        val tmp = File(ctx.filesDir, "$DIR-tmp")
        tmp.deleteRecursively()
        tmp.mkdirs()

        var url = URL(MODEL_URL)
        var conn: HttpURLConnection
        var redirects = 0
        while (true) {
            conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 15000
            conn.readTimeout = 30000
            conn.instanceFollowRedirects = true
            val code = conn.responseCode
            if (code in 300..399 && redirects < 5) {
                url = URL(url, conn.getHeaderField("Location"))
                conn.disconnect()
                redirects++
                continue
            }
            if (code != 200) throw IOException("HTTP $code")
            break
        }
        val length = conn.contentLengthLong
        var read = 0L
        var lastPct = -2

        val counting = object : java.io.FilterInputStream(conn.inputStream) {
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                val n = super.read(b, off, len)
                if (n > 0) {
                    read += n
                    val pct = if (length > 0) (read * 100 / length).toInt() else -1
                    if (pct != lastPct) { lastPct = pct; onProgress(pct) }
                }
                return n
            }
        }

        ZipInputStream(counting.buffered()).use { zip ->
            val root = tmp.canonicalPath
            while (true) {
                val entry = zip.nextEntry ?: break
                // pomijamy katalog główny z archiwum (vosk-model-small-pl-0.22/...)
                val rel = entry.name.substringAfter('/', "")
                if (rel.isEmpty()) continue
                val out = File(tmp, rel)
                if (!out.canonicalPath.startsWith(root)) continue  // ochrona przed ../
                if (entry.isDirectory) {
                    out.mkdirs()
                } else {
                    out.parentFile?.mkdirs()
                    FileOutputStream(out).use { zip.copyTo(it) }
                }
            }
        }
        conn.disconnect()

        if (!File(tmp, "am").exists() && !File(tmp, "conf").exists()) {
            tmp.deleteRecursively()
            throw IOException(tr("Nieprawidłowe archiwum modelu", "Invalid model archive"))
        }
        val dir = modelDir(ctx)
        dir.deleteRecursively()
        if (!tmp.renameTo(dir)) throw IOException(tr("Nie udało się zapisać modelu", "Could not save the model"))
        File(dir, MARKER).writeText("ok")
    }

    /** Ładuje model do pamięci (wywoływać w tle, trwa 1–3 s). */
    @Synchronized
    fun load(ctx: Context) {
        if (model != null) return
        LibVosk.setLogLevel(LogLevel.WARNINGS)
        val dir = modelDir(ctx)
        model = Model(dir.absolutePath)
        vocabulary = File(dir, "graph/words.txt").takeIf { it.exists() }?.let { f ->
            f.useLines { lines -> lines.map { it.substringBefore(' ') }.toHashSet() }
        }
    }

    /** Czy słowo jest w słowniku modelu (jeśli nie – rozpoznajemy je przez Google). */
    fun inVocabulary(word: String): Boolean =
        vocabulary?.contains(word.lowercase(PL)) ?: true

    /** text – cały rozpoznany tekst; words/wordConfidences – kolejne słowa i ich pewność. */
    class Hypothesis(
        val text: String,
        val confidence: Float?,
        val words: List<String>,
        val wordConfidences: List<Float?>,
        val starts: List<Double?> = emptyList(),   // początek słowa w nagraniu (s)
        val ends: List<Double?> = emptyList()      // koniec słowa w nagraniu (s)
    )

    /**
     * Rozpoznaje nagranie (PCM 16 kHz), wybierając spośród [words].
     * Zwraca tekst ("" lub "[unk]" gdy nic z listy nie pasuje) i najniższą pewność słowa (0..1).
     */
    fun recognize(pcm: ByteArray, words: Collection<String>): Hypothesis {
        val m = model ?: throw IllegalStateException(tr("Model nie jest załadowany", "Model is not loaded"))
        val grammar = JSONArray().apply {
            words.map { it.lowercase(PL) }.filter { inVocabulary(it) }.distinct().forEach { put(it) }
            put("[unk]")
        }.toString()
        val rec = Recognizer(m, SAMPLE_RATE, grammar)
        try {
            return decode(rec, pcm)
        } finally {
            rec.close()
        }
    }

    /** Rozpoznawanie bez ograniczenia słownictwa – do mowy spontanicznej. */
    fun recognizeFree(pcm: ByteArray): Hypothesis {
        val m = model ?: throw IllegalStateException(tr("Model nie jest załadowany", "Model is not loaded"))
        val rec = Recognizer(m, SAMPLE_RATE)
        try {
            return decode(rec, pcm)
        } finally {
            rec.close()
        }
    }

    /**
     * Podaje nagranie porcjami; przy dłuższych wypowiedziach Vosk dzieli je na fragmenty
     * (po pauzach) – zbieramy wyniki wszystkich fragmentów.
     */
    /**
     * Zabezpieczenie: gdy tekst z Vosk (UTF-8) został odczytany w kodowaniu systemu (np. cp1250 na Windows),
     * odwraca to („zarzÄ…d” → „zarząd”). Poprawny tekst nie jest poprawnym UTF-8 po takim przekodowaniu – zostaje bez zmian.
     */
    private fun fixUtf8(s: String): String {
        val enc = System.getProperty("native.encoding") ?: return s
        if (s.all { it.code < 128 }) return s
        return runCatching {
            val cs = java.nio.charset.Charset.forName(enc)
            if (cs == Charsets.UTF_8) return s
            val bytes = cs.newEncoder()
                .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                .encode(java.nio.CharBuffer.wrap(s))
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                .decode(bytes).toString()
        }.getOrDefault(s)
    }

    private fun decode(rec: Recognizer, pcm: ByteArray): Hypothesis {
        rec.setWords(true)
        val jsons = ArrayList<String>()
        val chunk = 8000
        var off = 0
        while (off < pcm.size) {
            val n = minOf(chunk, pcm.size - off)
            val part = pcm.copyOfRange(off, off + n)
            if (rec.acceptWaveForm(part, n)) jsons.add(fixUtf8(rec.result))
            off += n
        }
        jsons.add(fixUtf8(rec.finalResult))

        val texts = ArrayList<String>()
        var conf: Float? = null
        val ws = ArrayList<String>()
        val cs = ArrayList<Float?>()
        val st = ArrayList<Double?>()
        val en = ArrayList<Double?>()
        for (j in jsons) {
            val json = JSONObject(j)
            val text = json.optString("text", "").trim()
            if (text.isNotEmpty()) texts.add(text)
            val arr = json.optJSONArray("result")
            if (arr != null && arr.length() > 0) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val c = o.optDouble("conf", Double.NaN)
                    ws.add(o.optString("word", ""))
                    cs.add(if (c.isNaN()) null else c.toFloat())
                    st.add(o.optDouble("start", Double.NaN).takeIf { !it.isNaN() })
                    en.add(o.optDouble("end", Double.NaN).takeIf { !it.isNaN() })
                    if (!c.isNaN()) conf = minOf(conf ?: 1f, c.toFloat())
                }
            } else if (text.isNotEmpty()) {
                text.split(" ").forEach { ws.add(it); cs.add(null); st.add(null); en.add(null) }
            }
        }
        return Hypothesis(texts.joinToString(" "), conf, ws, cs, st, en)
    }
}
