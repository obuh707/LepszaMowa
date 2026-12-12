package pl.treningwymowy.app

import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Analiza akcentu zdaniowego (emfazy) w nagraniu.
 *
 * Słowo, na które pada akcent, zwykle wyróżnia się względem pozostałych:
 *  - wyższym tonem (częstotliwość podstawowa F0),
 *  - większą głośnością,
 *  - dłuższym czasem trwania (na sylabę).
 * Dla każdego słowa liczymy te trzy cechy w jego przedziale czasowym (z rozpoznawania mowy),
 * zamieniamy na odchylenia standaryzowane (z-score) względem całego zdania i ważymy.
 * Ton jest dodatkowo korygowany o naturalne opadanie intonacji w zdaniu (deklinację),
 * a długość ostatniego słowa – o naturalne wydłużenie na końcu frazy.
 */
object ProsodyAnalyzer {

    private const val HOP = 160          // 10 ms przy 16 kHz
    private const val WIN = 640          // 40 ms
    private const val F0_MIN = 70.0
    private const val F0_MAX = 400.0
    private const val VOICED_CORR = 0.55

    const val W_PITCH = 1.0
    const val W_ENERGY = 0.8
    const val W_DURATION = 0.6
    /** Minimalna przewaga (w jednostkach z-score) celu nad kolejnym słowem, by uznać akcent za wyraźny. */
    const val CLEAR_MARGIN = 0.35

    /** Przedział czasowy słowa w nagraniu (sekundy) i jego numer w zdaniu. */
    data class Span(val wordIndex: Int, val text: String, val start: Double, val end: Double)

    data class WordProsody(
        val wordIndex: Int,
        val text: String,
        val pitchSemitones: Double?,   // F0 w półtonach względem 100 Hz (null = bezdźwięczne)
        val energyDb: Double,
        val durationPerSyllable: Double,
        val prominence: Double
    )

    enum class StressVerdict { CORRECT, WEAK, WRONG }

    data class Result(
        val words: List<WordProsody>,
        val strongest: WordProsody,
        val target: WordProsody?,
        val verdict: StressVerdict
    )

    fun bytesToShorts(pcm: ByteArray): ShortArray =
        ShortArray(pcm.size / 2) { i ->
            ((pcm[2 * i + 1].toInt() shl 8) or (pcm[2 * i].toInt() and 0xFF)).toShort()
        }

    /** Liczba sylab ≈ liczba samogłosek (w polskim prawie zawsze tak jest). */
    fun syllables(word: String): Int =
        if (Lang.EN) VoiceAnalysis.syllabify(word.filter { it.isLetter() || it == '\'' }.ifEmpty { "a" }).size
        else word.lowercase().count { it in "aąeęioóuy" }.coerceAtLeast(1)

    /** Ton podstawowy co 10 ms (Hz, 0 = brak dźwięczności) – autokorelacja znormalizowana. */
    fun pitchTrack(x: ShortArray, rate: Int = 16000, frameStep: Int = 1): DoubleArray {
        val frames = maxOf(0, (x.size - WIN) / HOP + 1)
        val out = DoubleArray(frames)
        val minLag = (rate / F0_MAX).toInt()
        val maxLag = (rate / F0_MIN).toInt()
        val energies = energyTrack(x)
        // ignoruj ramki o 30 dB cichsze od najgłośniejszej oraz bliskie szumowi tła – przy głośniejszym tle
        // (mikrofon komputera, wentylator) szum dawał fałszywy, bardzo wysoki ton. Tło = 5. percentyl energii,
        // ale tylko gdy w nagraniu jest prawdziwa cisza (≥ 20 dB poniżej maksimum) – przy długim „aaaa”
        // najcichsze ramki to nadal głos i nie wolno ich wycinać (test drżenia).
        val maxE = energies.maxOrNull() ?: 0.0
        val sorted = energies.sorted()
        val floor = sorted.getOrNull(sorted.size / 20) ?: -120.0
        val loud = if (maxE - floor >= 20.0) maxOf(maxE - 30.0, floor + 6.0) else maxE - 30.0
        val buf = DoubleArray(WIN + maxLag)
        for (f in 0 until frames) {
            if (f % frameStep != 0 || energies[f] < loud) continue
            val off = f * HOP
            val n = minOf(buf.size, x.size - off)
            for (i in 0 until n) buf[i] = x[off + i].toDouble()
            for (i in n until buf.size) buf[i] = 0.0
            var e0 = 0.0
            for (i in 0 until WIN) e0 += buf[i] * buf[i]
            if (e0 <= 0) continue
            var bestLag = 0
            var best = 0.0
            for (lag in minLag..maxLag) {
                var num = 0.0
                var e1 = 0.0
                for (i in 0 until WIN) {
                    val b = buf[i + lag]
                    num += buf[i] * b
                    e1 += b * b
                }
                if (e1 <= 0) continue
                val r = num / sqrt(e0 * e1)
                if (r > best) { best = r; bestLag = lag }
            }
            if (best >= VOICED_CORR && bestLag > 0) {
                // preferuj najkrótszy okres o prawie tak samo dobrej korelacji (unikanie błędów oktawy)
                var lag = bestLag
                var k = 2
                while (bestLag / k >= minLag) {
                    val l = bestLag / k
                    var num = 0.0; var e1 = 0.0
                    for (i in 0 until WIN) { val b = buf[i + l]; num += buf[i] * b; e1 += b * b }
                    if (e1 > 0 && num / sqrt(e0 * e1) > 0.9 * best) lag = l
                    k++
                }
                out[f] = rate.toDouble() / lag
            }
        }
        return median5(out)
    }

    /**
     * Ton jednego okna (np. 40 ms) – do podglądu na żywo. Zwraca Hz albo 0, gdy brak dźwięczności.
     */
    fun pitchOfWindow(w: ShortArray, rate: Int = 16000): Double {
        val n = w.size
        val minLag = (rate / F0_MAX).toInt()
        val maxLag = minOf((rate / F0_MIN).toInt(), n / 2)
        val len = n - maxLag
        if (len <= 0) return 0.0
        var best = 0.0
        var bestLag = 0
        var e0 = 0.0
        for (i in 0 until len) e0 += w[i].toDouble() * w[i]
        if (e0 <= 0) return 0.0
        for (lag in minLag..maxLag) {
            var num = 0.0; var e1 = 0.0
            for (i in 0 until len) { val b = w[i + lag].toDouble(); num += w[i] * b; e1 += b * b }
            if (e1 <= 0) continue
            val r = num / sqrt(e0 * e1)
            if (r > best) { best = r; bestLag = lag }
        }
        if (best < VOICED_CORR || bestLag == 0) return 0.0
        var lag = bestLag
        var k = 2
        while (bestLag / k >= minLag) {
            val l = bestLag / k
            var num = 0.0; var e1 = 0.0
            for (i in 0 until len) { val b = w[i + l].toDouble(); num += w[i] * b; e1 += b * b }
            if (e1 > 0 && num / sqrt(e0 * e1) > 0.9 * best) lag = l
            k++
        }
        return rate.toDouble() / lag
    }

    private fun median5(a: DoubleArray): DoubleArray = DoubleArray(a.size) { i ->
        if (a[i] == 0.0) 0.0 else {
            val w = (maxOf(0, i - 2)..minOf(a.size - 1, i + 2)).map { a[it] }.filter { it > 0 }.sorted()
            w[w.size / 2]
        }
    }

    /** Głośność co 10 ms (dB względem pełnej skali). */
    fun energyTrack(x: ShortArray): DoubleArray {
        val frames = maxOf(0, (x.size - WIN) / HOP + 1)
        return DoubleArray(frames) { f ->
            var s = 0.0
            val off = f * HOP
            for (i in 0 until WIN) { val v = x[off + i].toDouble(); s += v * v }
            10 * log10(s / WIN / (32768.0 * 32768.0) + 1e-10)
        }
    }

    private fun zScores(v: List<Double?>): List<Double> {
        val present = v.filterNotNull()
        if (present.size < 2) return v.map { 0.0 }
        val mean = present.average()
        val sd = sqrt(present.sumOf { (it - mean) * (it - mean) } / present.size).coerceAtLeast(1e-6)
        return v.map { if (it == null) 0.0 else (it - mean) / sd }
    }

    /** Usuwa liniowy trend (naturalne opadanie tonu w zdaniu). */
    private fun detrend(v: List<Double?>): List<Double?> {
        val pts = v.withIndex().filter { it.value != null }
        if (pts.size < 3) return v
        val mx = pts.map { it.index.toDouble() }.average()
        val my = pts.map { it.value!! }.average()
        var num = 0.0; var den = 0.0
        for (p in pts) { num += (p.index - mx) * (p.value!! - my); den += (p.index - mx) * (p.index - mx) }
        val slope = if (den > 0) num / den else 0.0
        // korygujemy tylko opadanie (slope < 0), nie wymyślamy wznoszenia
        val s = minOf(slope, 0.0)
        return v.mapIndexed { i, y -> y?.let { it - s * (i - mx) } }
    }

    /**
     * @param pcm nagranie (16 kHz), @param spans przedziały słów w kolejności zdania,
     * @param targetIndex numer słowa, które miało być zaakcentowane.
     * Zwraca null, gdy za mało słów do porównania.
     */
    fun analyze(pcm: ShortArray, spans: List<Span>, targetIndex: Int, rate: Int = 16000): Result? {
        if (spans.size < 2) return null
        val f0 = pitchTrack(pcm, rate)
        val en = energyTrack(pcm)
        val fps = rate.toDouble() / HOP

        val pitch = ArrayList<Double?>()
        val energy = ArrayList<Double?>()
        val dur = ArrayList<Double?>()
        for ((k, s) in spans.withIndex()) {
            val a = (s.start * fps).toInt().coerceIn(0, en.size)
            val b = (s.end * fps).toInt().coerceIn(a, en.size)
            val voiced = (a until b).map { f0.getOrElse(it) { 0.0 } }.filter { it > 0 }.sorted()
            pitch.add(if (voiced.size >= 3) 12 * ln(voiced[(voiced.size * 0.8).toInt().coerceAtMost(voiced.size - 1)] / 100.0) / ln(2.0) else null)
            val e = (a until b).map { en[it] }.sortedDescending()
            energy.add(if (e.isEmpty()) null else e.take(maxOf(1, e.size / 2)).average())
            var d = (s.end - s.start).coerceAtLeast(0.01) / syllables(s.text)
            if (k == spans.size - 1) d *= 0.8   // naturalne wydłużenie końca zdania
            dur.add(d)
        }
        val zp = zScores(detrend(pitch))
        val ze = zScores(energy)
        val zd = zScores(dur)
        val words = spans.mapIndexed { k, s ->
            WordProsody(s.wordIndex, s.text, pitch[k], energy[k] ?: -99.0, dur[k] ?: 0.0,
                W_PITCH * zp[k] + W_ENERGY * ze[k] + W_DURATION * zd[k])
        }
        val sorted = words.sortedByDescending { it.prominence }
        val strongest = sorted.first()
        val target = words.firstOrNull { it.wordIndex == targetIndex }
        val verdict = when {
            target == null -> StressVerdict.WRONG
            strongest === target -> {
                val second = sorted.getOrNull(1)
                if (second == null || target.prominence - second.prominence >= CLEAR_MARGIN)
                    StressVerdict.CORRECT else StressVerdict.WEAK
            }
            strongest.prominence - target.prominence < CLEAR_MARGIN -> StressVerdict.WEAK
            else -> StressVerdict.WRONG
        }
        return Result(words, strongest, target, verdict)
    }

    /** Pomocniczo: najmniejsza i największa wyrazistość – do skalowania czcionki. */
    fun range(r: Result): Pair<Double, Double> =
        r.words.minOf { it.prominence } to r.words.maxOf { it.prominence }

    /** Wynik ćwiczenia akcentu w zdaniu: werdykt jak przy wymowie, komunikat i pomiary (gdy były). */
    class SentenceStress(val verdict: WordMatcher.Verdict, val reason: String?, val result: Result?, val strongestWord: String?)

    /**
     * Ocena akcentu w przeczytanym zdaniu (wspólna dla komputera; telefon ma odpowiednik w MainActivity):
     * najpierw wymowa, potem czy słowo [target] zabrzmiało najmocniej.
     */
    fun evaluateSentence(
        ev: SentenceMatcher.Evaluation, starts: List<Double?>, ends: List<Double?>, pcm: ByteArray, target: Int
    ): SentenceStress {
        val targetWord = ev.words.getOrNull(target)?.word?.trim { !it.isLetterOrDigit() } ?: ""
        if (ev.verdict == WordMatcher.Verdict.NOTHING_HEARD || ev.verdict == WordMatcher.Verdict.WRONG)
            return SentenceStress(ev.verdict, null, null, null)
        val spans = ev.words.mapIndexedNotNull { k, c ->
            val h = c.hypIndex ?: return@mapIndexedNotNull null
            if (c.status == SentenceMatcher.WordStatus.MISSING) return@mapIndexedNotNull null
            val st = starts.getOrNull(h) ?: return@mapIndexedNotNull null
            val en = ends.getOrNull(h) ?: return@mapIndexedNotNull null
            Span(k, WordMatcher.normalize(c.word), st, en)
        }
        if (spans.none { it.wordIndex == target })
            return SentenceStress(WordMatcher.Verdict.UNCLEAR, tr("Nie rozpoznałem słowa „$targetWord”, więc nie mogę ocenić akcentu.", "I did not recognise the word “$targetWord”, so I cannot check the stress."), null, null)
        val r = analyze(bytesToShorts(pcm), spans, target)
            ?: return SentenceStress(WordMatcher.Verdict.UNCLEAR, tr("Za mało rozpoznanych słów, by ocenić akcent.", "Too few words recognised to check the stress."), null, null)
        val strongest = ev.words.getOrNull(r.strongest.wordIndex)?.word?.trim { !it.isLetterOrDigit() } ?: ""
        return when (r.verdict) {
            StressVerdict.CORRECT -> SentenceStress(WordMatcher.Verdict.CORRECT, tr("Akcent na „$targetWord” – dobrze!", "Stress on “$targetWord” – well done!"), r, strongest)
            StressVerdict.WEAK -> SentenceStress(WordMatcher.Verdict.UNCLEAR,
                tr("Akcent za słaby. Mocniej podkreśl „$targetWord” – wyżej, głośniej i trochę dłużej.", "Stress too weak. Emphasise “$targetWord” more – higher, louder and a little longer."), r, strongest)
            StressVerdict.WRONG -> SentenceStress(WordMatcher.Verdict.WRONG,
                tr("Akcent padł na „$strongest”, a powinien na „$targetWord”.", "The stress fell on “$strongest”, but it should be on “$targetWord”."), r, strongest)
        }
    }
}
