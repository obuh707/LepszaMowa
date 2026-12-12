package pl.treningwymowy.app

import kotlin.math.ln

/**
 * Miary mowy swobodnej liczone z nagrania i z rozpoznanych słów (z czasami).
 * Nie wymagają tekstu wzorcowego.
 */
object SpeechMetrics {

    data class Word(val text: String, val start: Double, val end: Double, val conf: Float?)

    data class Result(
        val durationSec: Double,          // od pierwszego do ostatniego słowa
        val wordCount: Int,
        val uniqueWords: Int,
        val syllables: Int,
        val speechRate: Double,           // sylaby/s łącznie z przerwami
        val articulationRate: Double,     // sylaby/s bez przerw
        val pauseCount: Int,              // przerwy ≥ PAUSE_MIN
        val pausesPerMinute: Double,
        val meanPauseSec: Double,
        val longPauseCount: Int,          // przerwy ≥ LONG_PAUSE
        val loudnessDb: Double?,          // średni poziom mowy (dB względem pełnej skali)
        val fadeDb: Double?,              // o ile ciszej na końcu wypowiedzi niż na początku
        val phraseEndDropDb: Double?,     // średni spadek głośności na końcu fraz
        val pitchRangeSt: Double?,        // rozpiętość tonu (10.–90. percentyl) w półtonach
        val meanPitchHz: Double?,
        val clarityPct: Int?,             // % słów rozpoznanych z pewnością ≥ CLEAR_CONF
        val fillerCount: Int,
        val lowConfidenceWords: Set<Int>, // indeksy słów rozpoznanych niepewnie
        val verbalFillers: Map<String, Int> = emptyMap()   // „protezy językowe”: jakby, po prostu…
    )

    const val PAUSE_MIN = 0.30
    const val LONG_PAUSE = 2.0
    const val CLEAR_CONF = 0.70f
    private const val RATE = 16000
    private const val FRAME_SEC = 0.01

    val FILLERS: Set<String> = byLang(setOf("y", "yy", "yyy", "yyyy", "e", "ee", "eee", "eeee", "m", "mm", "mmm",
        "hmm", "em", "eh", "ehm", "yhm"),
        setOf("um", "umm", "uh", "uhh", "uhm", "er", "erm", "eh", "ah", "hmm", "hm", "mm", "mmm", "huh"))

    fun isFiller(w: String) = WordMatcher.normalize(w) in FILLERS

    /** Słowa i zwroty-wypełniacze („protezy językowe”) – najpierw dłuższe zwroty. */
    val VERBAL_FILLERS: List<String> = byLang(listOf("tak jakby", "jak gdyby", "że tak powiem", "tak naprawdę", "po prostu",
        "w sumie", "w ogóle", "no więc", "jakby", "generalnie", "kurczę", "wiesz", "znaczy"),
        listOf("you know what i mean", "you know", "i mean", "sort of", "kind of", "to be honest", "at the end of the day",
            "basically", "actually", "literally", "honestly", "whatever", "like"))

    fun countVerbalFillers(words: List<String>): Map<String, Int> {
        val t = words.map { WordMatcher.normalize(it) }.filter { it.isNotEmpty() }
        val out = LinkedHashMap<String, Int>()
        val used = BooleanArray(t.size)
        for (phrase in VERBAL_FILLERS) {
            val p = phrase.split(" ")
            var i = 0
            while (i + p.size <= t.size) {
                if ((0 until p.size).all { !used[i + it] && t[i + it] == p[it] }) {
                    out[phrase] = (out[phrase] ?: 0) + 1
                    for (k in p.indices) used[i + k] = true
                    i += p.size
                } else i++
            }
        }
        return out
    }

    fun compute(rawPcm: ShortArray, words: List<Word>, pitchFrameStep: Int = 2): Result {
        val content = words.filter { !it.text.contains("[unk]") && WordMatcher.normalize(it.text).isNotEmpty() }
        val real = content.filter { !isFiller(it.text) }
        val fillers = content.size - real.size

        val start = content.firstOrNull()?.start ?: 0.0
        val end = content.lastOrNull()?.end ?: 0.0
        val duration = (end - start).coerceAtLeast(0.0)
        val syllables = real.sumOf { ProsodyAnalyzer.syllables(it.text) }

        // przerwy między kolejnymi słowami
        val gaps = content.zipWithNext { a, b -> b.start - a.end }.filter { it >= PAUSE_MIN }
        val pauseTotal = gaps.sum()
        val speaking = (duration - pauseTotal).coerceAtLeast(0.01)

        // głośność
        val energy = ProsodyAnalyzer.energyTrack(rawPcm)
        fun wordDb(w: Word): Double? {
            val a = (w.start / FRAME_SEC).toInt().coerceIn(0, energy.size)
            val b = (w.end / FRAME_SEC).toInt().coerceIn(a, energy.size)
            if (b <= a) return null
            val e = (a until b).map { energy[it] }.sortedDescending()
            return e.take(maxOf(1, e.size * 7 / 10)).average()
        }
        val wordLevels = real.map { wordDb(it) }
        val levels = wordLevels.filterNotNull()
        val loudness = if (levels.isEmpty()) null else levels.average()
        val fade = if (levels.size >= 6) {
            val third = levels.size / 3
            levels.take(third).average() - levels.takeLast(third).average()
        } else null

        // frazy = ciągi słów rozdzielone przerwami; spadek = początek frazy − koniec frazy
        val phraseDrops = ArrayList<Double>()
        var phrase = ArrayList<Double>()
        for (k in real.indices) {
            val lvl = wordLevels[k]
            if (k > 0 && real[k].start - real[k - 1].end >= PAUSE_MIN) {
                if (phrase.size >= 3) phraseDrops.add(phrase.take(2).average() - phrase.takeLast(1).average())
                phrase = ArrayList()
            }
            if (lvl != null) phrase.add(lvl)
        }
        if (phrase.size >= 3) phraseDrops.add(phrase.take(2).average() - phrase.takeLast(1).average())

        // ton – tylko ramki w obrębie słów
        // długie nagrania (> 1 min): ton co 40 ms zamiast co 20 ms – szybciej, wynik praktycznie ten sam
        val step = if (rawPcm.size > RATE * 60) maxOf(pitchFrameStep, 4) else pitchFrameStep
        val f0 = ProsodyAnalyzer.pitchTrack(rawPcm, RATE, step)
        val voiced = ArrayList<Double>()
        for (w in real) {
            val a = (w.start / FRAME_SEC).toInt().coerceIn(0, f0.size)
            val b = (w.end / FRAME_SEC).toInt().coerceIn(a, f0.size)
            for (i in a until b) if (f0[i] > 0) voiced.add(f0[i])
        }
        voiced.sort()
        val pitchRange = if (voiced.size >= 30) {
            val p10 = voiced[(voiced.size * 0.1).toInt()]
            val p90 = voiced[(voiced.size * 0.9).toInt().coerceAtMost(voiced.size - 1)]
            12 * ln(p90 / p10) / ln(2.0)
        } else null
        val meanPitch = if (voiced.size >= 30) voiced[voiced.size / 2] else null

        // zrozumiałość
        val withConf = real.filter { it.conf != null }
        val clarity = if (withConf.isEmpty()) null
            else 100 * withConf.count { it.conf!! >= CLEAR_CONF } / withConf.size
        val low = words.indices.filter { i ->
            val c = words[i].conf
            c != null && c < CLEAR_CONF && !isFiller(words[i].text)
        }.toSet()

        val minutes = (duration / 60.0).coerceAtLeast(1.0 / 60)
        return Result(
            durationSec = duration,
            wordCount = real.size,
            uniqueWords = real.map { WordMatcher.normalize(it.text) }.distinct().size,
            syllables = syllables,
            speechRate = if (duration > 0) syllables / duration else 0.0,
            articulationRate = syllables / speaking,
            pauseCount = gaps.size,
            pausesPerMinute = gaps.size / minutes,
            meanPauseSec = if (gaps.isEmpty()) 0.0 else gaps.average(),
            longPauseCount = gaps.count { it >= LONG_PAUSE },
            loudnessDb = loudness,
            fadeDb = fade,
            phraseEndDropDb = if (phraseDrops.isEmpty()) null else phraseDrops.average(),
            pitchRangeSt = pitchRange,
            meanPitchHz = meanPitch,
            clarityPct = clarity,
            fillerCount = fillers,
            lowConfidenceWords = low,
            verbalFillers = countVerbalFillers(words.map { it.text })
        )
    }

    /** Przywraca surowy poziom nagrania (VoiceRecorder normalizuje głośność). */
    fun rawFromNormalized(pcm: ByteArray, gain: Double): ShortArray {
        val s = ProsodyAnalyzer.bytesToShorts(pcm)
        if (gain == 1.0) return s
        return ShortArray(s.size) { (s[it] / gain).toInt().toShort() }
    }

    // ------------------------------------------------- słowa kluczowe

    /**
     * Czy słowo kluczowe padło w wypowiedzi – z uwzględnieniem odmiany
     * (apteka/aptece/apteki, buty/butów, Agatka/Agatce): wspólny początek słowa
     * co najmniej długości słowa minus 2 litery (min. 3, maks. 5).
     */
    fun keywordFound(keyword: String, spoken: List<String>): Int? {
        val k = WordMatcher.normalize(keyword)
        // długie słowa: wystarczy wspólny początek 5 liter (sierpień/sierpnia, przełożono/przełożyli)
        val need = minOf(k.length, maxOf(3, minOf(k.length - 2, 5)))
        for ((i, w) in spoken.withIndex()) {
            val n = WordMatcher.normalize(w)
            if (n == k) return i
            val maxExtra = if (k.length <= 4) 2 else 4   // krótkie słowa: tylko krótkie końcówki
            if (n.length >= 3 && commonPrefix(n, k) >= need && n.length <= k.length + maxExtra) return i
        }
        return null
    }

    private fun commonPrefix(a: String, b: String): Int {
        var i = 0
        while (i < a.length && i < b.length && a[i] == b[i]) i++
        return i
    }

    /** Krótkie słowa pomijane przy liczeniu słów z kategorii. */
    val FUNCTION_WORDS: Set<String> = byLang(setOf("i", "a", "o", "w", "z", "na", "to", "jest", "są", "jeszcze", "też",
        "potem", "no", "tak", "nie", "co", "i", "albo", "lub", "ten", "ta", "te", "mam", "się",
        "już", "może", "chyba", "tam", "że", "jak", "czy", "do", "od", "po", "przez"),
        setOf("a", "an", "the", "and", "or", "but", "so", "of", "in", "on", "at", "to", "for", "with", "from", "by",
            "is", "are", "was", "were", "be", "been", "am", "it", "it's", "this", "that", "these", "those", "there",
            "then", "also", "too", "yes", "no", "not", "what", "i", "i'm", "me", "my", "you", "he", "she", "we",
            "they", "have", "has", "had", "do", "does", "did", "maybe", "well", "just", "very", "like", "okay", "oh"))
}
