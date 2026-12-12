package pl.treningwymowy.app

import kotlin.math.log10

import kotlin.math.ln
import kotlin.math.sqrt

/** Analizy ćwiczeń głosowych (bez tekstu wzorcowego) – na surowym nagraniu 16 kHz. */
object VoiceAnalysis {

    private const val FRAME_SEC = 0.01

    fun semitones(hz: Double, ref: Double = 100.0) = 12 * ln(hz / ref) / ln(2.0)

    private fun percentile(sorted: List<Double>, p: Double): Double =
        sorted[(sorted.size * p).toInt().coerceIn(0, sorted.size - 1)]

    private fun sd(v: List<Double>): Double {
        if (v.size < 2) return 0.0
        val m = v.average()
        return sqrt(v.sumOf { (it - m) * (it - m) } / v.size)
    }

    /** Ramki „głosu”: nie cichsze niż 25 dB od najgłośniejszej i wyraźnie ponad szum. */
    private fun activeFrames(energy: DoubleArray): List<Int> {
        if (energy.isEmpty()) return emptyList()
        val max = energy.max()
        // tło = najcichsze 2% ramek (nagranie bywa prawie w całości dźwiękiem – wtedy 10. percentyl to już głos)
        val floor = energy.sorted()[energy.size / 50]
        var thr = maxOf(max - 25.0, floor + 10.0)
        // brak wyraźnie cichszych fragmentów: za „dźwięk” uznaj wszystko do 12 dB poniżej maksimum
        if (thr > max - 6.0) thr = max - 12.0
        return energy.indices.filter { energy[it] >= thr }
    }

    // ------------------------------------------------ długie „aaaa”

    data class Vowel(
        val durationSec: Double,
        val meanDb: Double,
        val loudnessSdDb: Double,     // im mniej, tym równiejsza głośność
        val dropDb: Double,           // ostatnia sekunda vs pierwsza sekunda
        val pitchHz: Double?,
        val pitchSdSt: Double?        // drżenie / niestabilność tonu (półtony)
    )

    /** @param maxGapFrames najdłuższa dopuszczalna przerwa/osłabnięcie wewnątrz dźwięku (ramki po 10 ms). */
    fun sustainedVowel(raw: ShortArray, maxGapFrames: Int = 15): Vowel? {
        val en = ProsodyAnalyzer.energyTrack(raw)
        val act = activeFrames(en)
        if (act.size < 30) return null
        // najdłuższy ciągły odcinek głosu (dopuszczamy krótkie przerwy do 150 ms)
        var bestStart = act[0]; var bestEnd = act[0]
        var curStart = act[0]; var prev = act[0]
        for (f in act.drop(1)) {
            if (f - prev > maxGapFrames) curStart = f
            if (f - curStart > bestEnd - bestStart) { bestStart = curStart; bestEnd = f }
            prev = f
        }
        val seg = (bestStart..bestEnd).map { en[it] }
        val dur = (bestEnd - bestStart + 1) * FRAME_SEC
        val oneSec = minOf(100, seg.size / 3).coerceAtLeast(1)
        val drop = seg.take(oneSec).average() - seg.takeLast(oneSec).average()
        val f0 = ProsodyAnalyzer.pitchTrack(raw)
        val voiced = (bestStart..bestEnd).mapNotNull { f0.getOrNull(it)?.takeIf { v -> v > 0 } }
        // pomijamy początek i koniec (wejście i wybrzmienie)
        val core = if (voiced.size > 20) voiced.subList(voiced.size / 10, voiced.size * 9 / 10) else voiced
        return Vowel(
            durationSec = dur,
            meanDb = seg.average(),
            loudnessSdDb = sd(seg.subList(seg.size / 10, maxOf(seg.size / 10 + 1, seg.size * 9 / 10))),
            dropDb = drop,
            pitchHz = if (core.size >= 10) core.sorted()[core.size / 2] else null,
            pitchSdSt = if (core.size >= 10) sd(core.map { semitones(it) }) else null
        )
    }

    // ------------------------------------------------ glissando

    data class Glide(val minHz: Double, val maxHz: Double, val rangeSt: Double)

    fun glide(raw: ShortArray): Glide? {
        val f0 = ProsodyAnalyzer.pitchTrack(raw).filter { it > 0 }.sorted()
        if (f0.size < 20) return null
        val lo = percentile(f0, 0.03)
        val hi = percentile(f0, 0.97)
        return Glide(lo, hi, semitones(hi, lo))
    }

    // ------------------------------------------------ pytanie / stwierdzenie

    enum class Contour { RISING, FALLING, UNCLEAR }

    data class Intonation(val finalChangeSt: Double, val contour: Contour)

    /** Porównuje ton końcówki wypowiedzi (ostatnie 20% dźwięcznych ramek) z jej środkiem. */
    fun intonation(raw: ShortArray): Intonation? {
        val f0 = ProsodyAnalyzer.pitchTrack(raw).filter { it > 0 }
        if (f0.size < 25) return null
        val st = f0.map { semitones(it) }
        val n = st.size
        val body = st.subList(n / 5, n * 7 / 10).sorted()
        val tail = st.subList(n * 8 / 10, n).sorted()
        // końcówka: dla pytania liczy się najwyższy punkt, dla stwierdzenia – najniższy
        val bodyMed = body[body.size / 2]
        val tailHigh = percentile(tail, 0.8)
        val tailLow = percentile(tail, 0.2)
        val rise = tailHigh - bodyMed
        val fall = bodyMed - tailLow
        val change = if (rise >= fall) rise else -fall
        val contour = when {
            change >= 1.5 -> Contour.RISING
            change <= -1.0 -> Contour.FALLING
            else -> Contour.UNCLEAR
        }
        return Intonation(change, contour)
    }

    // ------------------------------------------------ pa-ta-ka

    data class Ddk(
        val syllables: Int,
        val durationSec: Double,
        val rate: Double,             // sylaby na sekundę
        val regularityCv: Double,     // zmienność odstępów (%) – im mniej, tym równiej
        val dropDb: Double            // spadek głośności: początek vs koniec
    )

    /** Liczy sylaby jako szczyty obwiedni głośności rozdzielone spadkiem ≥ 6 dB. */
    /** Szczyty energii (jądra sylab) w wygładzonej obwiedni; zwraca (indeksy ramek, obwiednia dB). */
    fun energyPeaks(raw: ShortArray): Pair<List<Int>, DoubleArray>? {
        val en0 = ProsodyAnalyzer.energyTrack(raw)
        if (en0.size < 20) return null
        // wygładzenie 30 ms
        val en = DoubleArray(en0.size) { i ->
            val a = maxOf(0, i - 1); val b = minOf(en0.size - 1, i + 1)
            (a..b).map { en0[it] }.average()
        }
        val max = en.max()
        val floor = maxOf(max - 30.0, en.sorted()[en.size / 10] + 8.0)
        val peaks = ArrayList<Int>()
        var i = 1
        var lastValley = Double.MAX_VALUE
        var cand = -1
        while (i < en.size - 1) {
            val v = en[i]
            if (cand < 0) {
                lastValley = minOf(lastValley, v)
                if (v >= floor && v >= en[i - 1] && v >= en[i + 1] && v - lastValley >= 6.0) cand = i
            } else {
                if (v > en[cand]) cand = i
                if (en[cand] - v >= 6.0) {
                    if (peaks.isEmpty() || cand - peaks.last() >= 7) peaks.add(cand)
                    lastValley = v
                    cand = -1
                }
            }
            i++
        }
        if (cand >= 0 && (peaks.isEmpty() || cand - peaks.last() >= 7)) peaks.add(cand)
        return peaks to en
    }

    fun ddk(raw: ShortArray): Ddk? {
        val (peaks, en) = energyPeaks(raw) ?: return null
        if (peaks.size < 3) return null
        val intervals = peaks.zipWithNext { a, b -> (b - a) * FRAME_SEC }
        val dur = (peaks.last() - peaks.first()) * FRAME_SEC
        val mean = intervals.average()
        val third = maxOf(1, peaks.size / 3)
        val drop = peaks.take(third).map { en[it] }.average() - peaks.takeLast(third).map { en[it] }.average()
        return Ddk(peaks.size, dur, (peaks.size - 1) / dur, 100 * sd(intervals) / mean, drop)
    }

    // ------------------------------------------------ strefa głośności

    data class Zone(val inZonePct: Int, val belowPct: Int, val abovePct: Int, val meanDb: Double, val fadeDb: Double?)

    fun zone(raw: ShortArray, targetDb: Double, tolerance: Double = 6.0): Zone? {
        val en = ProsodyAnalyzer.energyTrack(raw)
        val act = activeFrames(en).map { en[it] }
        if (act.size < 50) return null
        val below = act.count { it < targetDb - tolerance }
        val above = act.count { it > targetDb + tolerance }
        val n = act.size
        val third = n / 3
        return Zone(100 * (n - below - above) / n, 100 * below / n, 100 * above / n, act.average(),
            if (third >= 30) act.take(third).average() - act.takeLast(third).average() else null)
    }

    /** Głośność w kolejnych odcinkach (np. co 10 s) – do wykresu przy dłuższym czytaniu. */
    fun loudnessSegments(raw: ShortArray, segmentSec: Double = 10.0): List<Double> {
        val en = ProsodyAnalyzer.energyTrack(raw)
        val act = activeFrames(en).toSet()
        val per = (segmentSec / FRAME_SEC).toInt()
        return (en.indices step per).mapNotNull { s ->
            val v = (s until minOf(en.size, s + per)).filter { it in act }.map { en[it] }
            if (v.size >= per / 5) v.average() else null
        }
    }

    // ------------------------------------------------ liczenie na jednym oddechu

    private val UNITS = byLang(listOf("jeden", "dwa", "trzy", "cztery", "pięć", "sześć", "siedem", "osiem", "dziewięć"),
        listOf("one", "two", "three", "four", "five", "six", "seven", "eight", "nine"))
    private val TEENS = byLang(listOf("dziesięć", "jedenaście", "dwanaście", "trzynaście", "czternaście", "piętnaście",
        "szesnaście", "siedemnaście", "osiemnaście", "dziewiętnaście"),
        listOf("ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen"))
    private val TENS = byLang(listOf("dwadzieścia", "trzydzieści", "czterdzieści", "pięćdziesiąt", "sześćdziesiąt",
        "siedemdziesiąt", "osiemdziesiąt", "dziewięćdziesiąt"),
        listOf("twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"))
    private val HUNDRED = byLang("sto", "hundred")

    /** Zamienia rozpoznane słowa na liczby („dwadzieścia jeden” = 21). */
    fun numbers(words: List<String>): List<Int> {
        val out = ArrayList<Int>()
        val w = words.map { WordMatcher.normalize(it) }
        var i = 0
        while (i < w.size) {
            val t = w[i]
            val digits = t.toIntOrNull()
            when {
                digits != null -> out.add(digits)
                t in TENS -> {
                    var v = (TENS.indexOf(t) + 2) * 10
                    if (i + 1 < w.size && w[i + 1] in UNITS) { v += UNITS.indexOf(w[i + 1]) + 1; i++ }
                    out.add(v)
                }
                t in TEENS -> out.add(TEENS.indexOf(t) + 10)
                t in UNITS -> out.add(UNITS.indexOf(t) + 1)
                t == HUNDRED -> { if (out.lastOrNull() == 1 && i > 0 && w[i - 1] == UNITS[0]) out.removeAt(out.size - 1); out.add(100) }
            }
            i++
        }
        return out
    }

    /** Najdłuższy ciąg kolejnych liczb (1, 2, 3, …) – to wynik liczenia. */
    fun countedUpTo(nums: List<Int>): Int {
        var best = 0
        var expect = 1
        var cur = 0
        for (n in nums) {
            if (n == expect) { cur++; expect++ } else if (n == 1) { cur = 1; expect = 2 }
            best = maxOf(best, cur)
        }
        return best
    }

    // ------------------------------------------------ słowa na jednym oddechu

    /**
     * Do którego słowa listy doszedł czytający: numer ostatniego słowa wzorca dopasowanego
     * do czegoś w nagraniu (pominięte słowa na końcu się nie liczą). 0 = żadnego.
     */
    fun wordsReached(checks: List<SentenceMatcher.WordCheck>): Int {
        val last = checks.indexOfLast {
            it.status != SentenceMatcher.WordStatus.MISSING && it.hypIndex != null
        }
        return last + 1
    }

    // ------------------------------------------------ sylaby (do mówienia w rytm)

    private const val VOWELS = "aąeęioóuyAĄEĘIOÓUY"

    /**
     * Przybliżony podział polskiego słowa na sylaby: każda sylaba ma jedną samogłoskę,
     * spółgłoski między samogłoskami – pierwsza do poprzedniej sylaby, gdy jest ich ≥ 2.
     * „i” przed samogłoską traktujemy jako zmiękczenie (nie osobną sylabę).
     */
    fun syllabify(word: String): List<String> {
        if (Lang.EN) return syllabifyEn(word)
        val nuclei = ArrayList<Int>()
        for (k in word.indices) {
            val c = word[k]
            if (c in VOWELS) {
                val softI = (c == 'i' || c == 'I') && k + 1 < word.length && word[k + 1] in VOWELS
                if (!softI) nuclei.add(k)
            }
        }
        if (nuclei.size <= 1) return listOf(word)
        val cuts = ArrayList<Int>()
        for (j in 0 until nuclei.size - 1) {
            val a = nuclei[j]
            val b = nuclei[j + 1]
            // spółgłoski (i miękkie „i”) między samogłoskami
            var firstCons = a + 1
            while (firstCons < b && word[firstCons] in VOWELS) firstCons++
            // miękkie „i” (np. „pio”, „wię”) należy do następnej sylaby razem ze spółgłoską przed nim
            val softBefore = b - 1 >= firstCons && (word[b - 1] == 'i' || word[b - 1] == 'I')
            val consCount = b - firstCons - (if (softBefore) 1 else 0)
            val cut = when {
                consCount <= 1 -> firstCons
                else -> firstCons + 1
            }
            // nie rozdzielaj dwuznaków: cz, sz, rz, ch, dz, dź, dż
            var c = cut
            if (c in 1 until word.length) {
                val pair = word.substring(c - 1, c + 1).lowercase()
                if (pair in setOf("cz", "sz", "rz", "ch", "dz", "dź", "dż") && c - 1 > a) c -= 1
            }
            cuts.add(c.coerceIn(a + 1, b))
        }
        val out = ArrayList<String>()
        var s = 0
        for (c in cuts) { out.add(word.substring(s, c)); s = c }
        out.add(word.substring(s))
        return out.filter { it.isNotEmpty() }
    }

    private fun enVowel(w: String, k: Int): Boolean {
        val c = w[k].lowercaseChar()
        if (c in "aeiou") return true
        return c == 'y' && k > 0 && w[k - 1].lowercaseChar() !in "aeiou"
    }

    /**
     * English (approximate): one syllable per vowel group, silent final “e” and “-ed” after other than t/d
     * are not syllables; consonants between vowels – one goes to the next syllable, of two or more the first
     * stays with the previous one; digraphs (ch, sh, th, ph, wh, ck, ng, gh) are not split.
     */
    private fun syllabifyEn(word: String): List<String> {
        val n = word.length
        val lower = word.lowercase()
        val groups = ArrayList<IntArray>()
        var k = 0
        while (k < n) {
            if (enVowel(word, k)) { val s = k; while (k < n && enVowel(word, k)) k++; groups.add(intArrayOf(s, k)) } else k++
        }
        if (groups.size > 1) {
            val g = groups.last()
            val loneE = g[0] == n - 1 && lower[n - 1] == 'e' && g[1] - g[0] == 1
            val consLe = loneE && n >= 3 && lower[n - 2] == 'l' && lower[n - 3] !in "aeiouy"
            val silentEd = lower.endsWith("ed") && g[0] == n - 2 && g[1] == n - 1 && n >= 3 && lower[n - 3] !in "td"
            val silentEs = lower.endsWith("es") && g[0] == n - 2 && g[1] == n - 1 && n >= 3 && lower[n - 3] !in "sxzhc"
            if ((loneE && !consLe) || silentEd || silentEs) groups.removeAt(groups.size - 1)
        }
        if (groups.size <= 1) return listOf(word)
        val digraphs = setOf("ch", "sh", "th", "ph", "wh", "ck", "ng", "gh")
        val cuts = ArrayList<Int>()
        for (j in 0 until groups.size - 1) {
            val a = groups[j][1]
            val b = groups[j + 1][0]
            var cut = if (b - a <= 1) a else a + 1
            if (cut in 1 until n && lower.substring(cut - 1, cut + 1) in digraphs) cut = if (b - a <= 2) cut - 1 else cut + 1
            cuts.add(cut.coerceIn(a, b))
        }
        val out = ArrayList<String>()
        var s = 0
        for (c in cuts) { if (c > s) { out.add(word.substring(s, c)); s = c } }
        out.add(word.substring(s))
        return out.filter { it.isNotEmpty() }
    }

    // ------------------------------------------------ drżenie głosu (tremor), jitter, shimmer

    data class Tremor(
        val durationSec: Double,      // analizowany, stabilny fragment „aaa”
        val meanHz: Double,
        val f0FreqHz: Double?,        // częstotliwość drżenia tonu (2,5–12 Hz)
        val f0ModPct: Double,         // amplituda drżenia tonu, % średniego tonu
        val f0Prominence: Double,     // jak bardzo szczyt wystaje ponad tło widma
        val ampFreqHz: Double?,       // częstotliwość drżenia głośności
        val ampModPct: Double,        // amplituda drżenia głośności, %
        val ampProminence: Double,
        val jitterPct: Double?,       // zmienność kolejnych okresów drgań (cykl do cyklu)
        val shimmerPct: Double?,      // zmienność amplitudy kolejnych okresów
        val contour: List<Double>     // ton (Hz) co 50 ms – do wykresu
    ) {
        /** 0 – brak, 1 – lekkie, 2 – wyraźne drżenie. */
        val level: Int get() {
            val f = when { f0ModPct >= 1.2 && f0Prominence >= 3 -> 2; f0ModPct >= 0.7 && f0Prominence >= 2.5 -> 1; else -> 0 }
            val a = when { ampModPct >= 10 && ampProminence >= 3 -> 2; ampModPct >= 6 && ampProminence >= 2.5 -> 1; else -> 0 }
            return maxOf(f, a)
        }
        val freqHz: Double? get() = if (f0ModPct / 1.2 >= ampModPct / 10) f0FreqHz ?: ampFreqHz else ampFreqHz ?: f0FreqHz
    }

    /** Najdłuższy ciągły odcinek głosu (ramki 10 ms), z tolerancją krótkich przerw. */
    private fun longestSegment(en: DoubleArray, maxGapFrames: Int): IntRange? {
        val act = activeFrames(en)
        if (act.size < 30) return null
        var bestStart = act[0]; var bestEnd = act[0]
        var curStart = act[0]; var prev = act[0]
        for (f in act.drop(1)) {
            if (f - prev > maxGapFrames) curStart = f
            if (f - curStart > bestEnd - bestStart) { bestStart = curStart; bestEnd = f }
            prev = f
        }
        return bestStart..bestEnd
    }

    /** Usuwa wolne zmiany (średnia krocząca ~0,5 s) – zostają drgania szybsze niż ok. 2 Hz. */
    private fun detrend(x: DoubleArray, win: Int = 50): DoubleArray {
        val h = win / 2
        val pre = DoubleArray(x.size + 1)
        for (i in x.indices) pre[i + 1] = pre[i] + x[i]
        return DoubleArray(x.size) { i ->
            val a = maxOf(0, i - h); val b = minOf(x.size, i + h + 1)
            x[i] - (pre[b] - pre[a]) / (b - a)
        }
    }

    /** Widmo modulacji 2,5–12 Hz (ramki 100/s): (częstotliwość szczytu, amplituda sinusa, wyrazistość szczytu). */
    private fun modulation(x: DoubleArray): Triple<Double, Double, Double> {
        val n = x.size
        // okno Hanninga, poprawka amplitudy ×2
        val w = DoubleArray(n) { 0.5 - 0.5 * kotlin.math.cos(2 * Math.PI * it / (n - 1)) }
        val freqs = generateSequence(2.5) { it + 0.1 }.takeWhile { it <= 12.0001 }.toList()
        val amps = freqs.map { f ->
            var re = 0.0; var im = 0.0
            for (i in 0 until n) {
                val ph = 2 * Math.PI * f * i / 100.0
                re += x[i] * w[i] * kotlin.math.cos(ph); im -= x[i] * w[i] * kotlin.math.sin(ph)
            }
            4 * sqrt(re * re + im * im) / n
        }
        val k = amps.indices.maxByOrNull { amps[it] } ?: 0
        val med = amps.sorted()[amps.size / 2].coerceAtLeast(1e-9)
        return Triple(freqs[k], amps[k], amps[k] / med)
    }

    fun tremor(raw: ShortArray): Tremor? {
        val en = ProsodyAnalyzer.energyTrack(raw)
        val seg = longestSegment(en, 15) ?: return null
        val trim = maxOf(30, (seg.last - seg.first) / 10)
        val a = seg.first + trim
        val b = seg.last - trim
        if (b - a < 200) return null                       // potrzeba min. 2 s stabilnego dźwięku
        val f0all = ProsodyAnalyzer.pitchTrack(raw)
        if (b >= f0all.size) return null
        val f0 = DoubleArray(b - a + 1) { f0all[a + it] }
        val voiced = f0.count { it > 0 }
        if (voiced < f0.size * 0.7) return null
        // mediana 5 (skoki oktawowe) i uzupełnienie dziur
        val med = f0.sorted().filter { it > 0 }.let { it[it.size / 2] }
        for (i in f0.indices) if (f0[i] > 0 && (f0[i] > med * 1.5 || f0[i] < med / 1.5)) f0[i] = 0.0
        var last = med
        for (i in f0.indices) if (f0[i] > 0) last = f0[i] else f0[i] = last
        val sm = DoubleArray(f0.size) { i ->
            val w = (maxOf(0, i - 2)..minOf(f0.size - 1, i + 2)).map { f0[it] }.sorted()
            w[w.size / 2]
        }
        val meanHz = sm.average()
        val st = DoubleArray(sm.size) { semitones(sm[it], meanHz) }
        val (ff, fa, fp) = modulation(detrend(st))
        val f0Pct = (Math.pow(2.0, fa / 12) - 1) * 100
        val amp = DoubleArray(b - a + 1) { Math.pow(10.0, en[a + it] / 20) }
        val ampMean = amp.average()
        val (af, aa, ap) = modulation(detrend(DoubleArray(amp.size) { amp[it] / ampMean }))
        val (jit, shim) = perturbation(raw, a, b, f0all) ?: (null to null)
        return Tremor(
            durationSec = (b - a + 1) * FRAME_SEC, meanHz = meanHz,
            f0FreqHz = ff.takeIf { fp >= 2.0 }, f0ModPct = f0Pct, f0Prominence = fp,
            ampFreqHz = af.takeIf { ap >= 2.0 }, ampModPct = aa * 100, ampProminence = ap,
            jitterPct = jit, shimmerPct = shim,
            contour = sm.toList().chunked(5).map { it.average() }
        )
    }

    /** Jitter i shimmer (lokalne, %) z kolejnych okresów drgań w ramkach a..b. */
    private fun perturbation(raw: ShortArray, a: Int, b: Int, f0: DoubleArray): Pair<Double, Double>? {
        val from = a * 160 + 320
        val to = minOf(raw.size - 1, b * 160 + 320)
        if (to - from < 3200) return null
        fun f0At(sample: Int): Double {
            val fr = ((sample - 320) / 160).coerceIn(0, f0.size - 1)
            return f0[fr]
        }
        // wygładzenie ~1/4 okresu – zostaje fala podstawowa, znikają drobne szczyty formantów
        val t0 = 16000 / (f0At(from).takeIf { it > 0 } ?: 150.0)
        val k = (t0 / 4).toInt().coerceIn(2, 40)
        val x = DoubleArray(to - from)
        var acc = 0.0
        for (i in x.indices) {
            acc += raw[from + i]
            if (i >= k) acc -= raw[from + i - k]
            x[i] = acc / minOf(i + 1, k)
        }
        val periods = ArrayList<Double>()
        val amps = ArrayList<Double>()
        var p = (0 until minOf(x.size, t0.toInt() + 1)).maxByOrNull { x[it] } ?: return null
        while (true) {
            val hz = f0At(from + p).takeIf { it > 0 } ?: break
            val t = 16000 / hz
            val lo = p + (0.8 * t).toInt()
            val hi = minOf(x.size - 1, p + (1.2 * t).toInt())
            if (lo >= hi) break
            var q = lo
            for (i in lo..hi) if (x[i] > x[q]) q = i
            periods.add((q - p).toDouble())
            var m = 0.0
            for (i in p until q) m = maxOf(m, abs(raw[from + i].toDouble()))
            amps.add(m)
            p = q
        }
        if (periods.size < 30) return null
        val medT = periods.sorted()[periods.size / 2]
        val pairs = periods.indices.drop(1).filter {
            periods[it] in medT * 0.7..medT * 1.3 && periods[it - 1] in medT * 0.7..medT * 1.3
        }
        if (pairs.size < 20) return null
        val jitter = pairs.map { abs(periods[it] - periods[it - 1]) }.average() / medT * 100
        val meanA = amps.average().coerceAtLeast(1.0)
        val shimmer = pairs.map { abs(amps[it] - amps[it - 1]) }.average() / meanA * 100
        return jitter to shimmer
    }

    private fun abs(v: Double) = kotlin.math.abs(v)

    // ------------------------------------------------ zmęczenie głosu

    data class Fatigue(val durationSec: Double, val startDb: Double, val endDb: Double,
                       val startHz: Double?, val endHz: Double?, val segments: List<Double>)

    /** Porównuje pierwszą i ostatnią piątą część czasu mówienia (głośność i ton). */
    fun fatigue(raw: ShortArray): Fatigue? {
        val en = ProsodyAnalyzer.energyTrack(raw)
        val act = activeFrames(en)
        if (act.size < 100) return null
        val fifth = act.size / 5
        val first = act.take(fifth)
        val lastF = act.takeLast(fifth)
        val f0 = ProsodyAnalyzer.pitchTrack(raw, frameStep = 2)
        fun pitch(fr: List<Int>): Double? {
            val v = fr.mapNotNull { f0.getOrNull(it)?.takeIf { h -> h > 0 } }.sorted()
            return if (v.size >= 10) v[v.size / 2] else null
        }
        return Fatigue(
            durationSec = (act.last() - act.first()) * FRAME_SEC,
            startDb = first.map { en[it] }.average(), endDb = lastF.map { en[it] }.average(),
            startHz = pitch(first), endHz = pitch(lastF),
            segments = loudnessSegments(raw, 5.0)
        )
    }

    // ------------------------------------------------ mowa śpiewana (dwa dźwięki)

    /**
     * Ton kolejnych sylab: wybiera `expected` najsilniejszych jąder sylab (w kolejności czasu)
     * i zwraca medianę tonu wokół każdego (Hz lub null, gdy bezdźwięczne).
     */
    fun syllablePitches(raw: ShortArray, expected: Int): List<Double?>? {
        val (peaks, en) = energyPeaks(raw) ?: return null
        if (peaks.isEmpty()) return null
        val chosen = if (peaks.size > expected) peaks.sortedByDescending { en[it] }.take(expected).sorted() else peaks
        val f0 = ProsodyAnalyzer.pitchTrack(raw)
        return chosen.map { p ->
            val v = (p - 6..p + 6).mapNotNull { f0.getOrNull(it)?.takeIf { h -> h > 0 } }.sorted()
            if (v.size >= 3) v[v.size / 2] else null
        }
    }

    // ------------------------------------------------ części nagrania (rundy oddzielone przerwami)

    /** Część nagrania: początek i długość (s), głośność (dB), mediana tonu (Hz) i rozpiętość melodii (półtony). */
    class Part(val startSec: Double, val durationSec: Double, val db: Double, val medianHz: Double?, val rangeSt: Double?)

    /**
     * Dzieli nagranie na [n] części w miejscach [n]-1 najdłuższych przerw (co najmniej 0,3 s ciszy).
     * Null – za mało przerw (np. ktoś mówił bez zatrzymania).
     */
    fun parts(raw: ShortArray, n: Int): List<Part>? {
        val frame = 320                                  // 20 ms
        val frames = raw.size / frame
        if (frames < 20) return null
        val en = DoubleArray(frames) { f ->
            var sum = 0.0
            for (i in f * frame until (f + 1) * frame) { val v = raw[i].toDouble(); sum += v * v }
            10 * log10(sum / frame / (32768.0 * 32768.0) + 1e-12)
        }
        val maxE = en.maxOrNull() ?: return null
        val floor = en.sorted()[frames / 20]
        val thr = maxOf(maxE - 30.0, floor + 6.0)
        val voiced = BooleanArray(frames) { en[it] > thr }
        val first = voiced.indexOfFirst { it }; val last = voiced.indexOfLast { it }
        if (first < 0 || last - first < 20) return null
        // przerwy wewnątrz nagrania
        val gaps = ArrayList<IntRange>()
        var f = first
        while (f <= last) {
            if (!voiced[f]) { val s0 = f; while (f <= last && !voiced[f]) f++; if (f - s0 >= 15) gaps += s0 until f } else f++
        }
        if (gaps.size < n - 1) return null
        val cuts = gaps.sortedByDescending { it.last - it.first }.take(n - 1).sortedBy { it.first }
        val bounds = ArrayList<IntRange>()
        var st = first
        for (g in cuts) { bounds += st until g.first; st = g.last + 1 }
        bounds += st..last
        return bounds.map { r ->
            val seg = raw.copyOfRange(r.first * frame, minOf(raw.size, (r.last + 1) * frame))
            val db = r.filter { voiced[it] }.map { en[it] }.ifEmpty { r.map { en[it] } }.average()
            val hz = ProsodyAnalyzer.pitchTrack(seg).filter { it > 0 }.sorted()
            val med = if (hz.size >= 5) hz[hz.size / 2] else null
            val range = if (hz.size >= 10) 12 * ln(hz[hz.size * 9 / 10] / hz[hz.size / 10]) / ln(2.0) else null
            // długość: od pierwszej do ostatniej dźwięcznej ramki tej części
            val vf = r.filter { voiced[it] }
            val dur = if (vf.isEmpty()) 0.0 else (vf.last() - vf.first() + 1) * 0.02
            Part(r.first * 0.02, dur, db, med, range)
        }
    }
}
