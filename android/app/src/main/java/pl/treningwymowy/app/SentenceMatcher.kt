package pl.treningwymowy.app

/**
 * Ocena przeczytanego zdania słowo po słowie.
 * Rozpoznany tekst jest dopasowywany do zdania wzorcowego (wyrównanie jak w odległości
 * edycyjnej, ale na całych słowach). Każde słowo wzorca dostaje status:
 * OK, UNCLEAR (rozpoznane, ale z niską pewnością), WRONG (w jego miejscu usłyszano inne słowo),
 * MISSING (pominięte) albo SKIPPED (słowa nie da się sprawdzić – brak w słowniku rozpoznawania).
 */
object SentenceMatcher {

    enum class WordStatus { OK, UNCLEAR, WRONG, MISSING, SKIPPED }

    data class WordCheck(
        val word: String,
        val status: WordStatus,
        val heard: String?,
        /** Numer słowa w liście rozpoznanych słów, z którym dopasowano to słowo (null = brak). */
        val hypIndex: Int? = null
    )

    data class Evaluation(
        val verdict: WordMatcher.Verdict,
        val words: List<WordCheck>,
        val heardText: String,
        val score: Float
    )

    /** Pewność słowa poniżej tego progu = słowo niewyraźne. */
    const val WORD_LOW_CONFIDENCE = 0.60f
    /** Odsetek poprawnych słów potrzebny do zaliczenia zdania. */
    const val PASS_SCORE = 0.85f
    /** Poniżej tego odsetka rozpoznano „inne zdanie”, powyżej – „niewyraźnie”. */
    const val UNCLEAR_SCORE = 0.40f

    fun tokens(text: String): List<String> =
        text.split(Regex("\\s+")).filter { WordMatcher.normalize(it).isNotEmpty() }

    /**
     * @param hypothesis rozpoznane słowa (w kolejności)
     * @param confidences pewność każdego rozpoznanego słowa (null = brak danych)
     * @param checkable czy dane słowo wzorca da się sprawdzić
     */
    fun evaluate(
        target: String,
        hypothesis: List<String>,
        confidences: List<Float?>? = null,
        checkable: (String) -> Boolean = { true }
    ): Evaluation {
        val display = tokens(target)
        val t = display.map { WordMatcher.normalize(it) }
        val kept = hypothesis.indices.filter { i ->
            hypothesis[i].contains("[unk]") || WordMatcher.normalize(hypothesis[i]).isNotEmpty()
        }
        val h = kept.map { i -> if (hypothesis[i].contains("[unk]")) "?" else WordMatcher.normalize(hypothesis[i]) }
        val conf: List<Float?> = if (confidences != null && confidences.size == hypothesis.size)
            kept.map { confidences[it] } else List(h.size) { null }

        val heardText = h.joinToString(" ").replace("?", "…")
        if (h.all { it == "?" }) {
            val v = if (h.isEmpty()) WordMatcher.Verdict.NOTHING_HEARD else WordMatcher.Verdict.UNCLEAR
            return Evaluation(v, display.mapIndexed { i, w ->
                WordCheck(w, if (checkable(t[i])) WordStatus.MISSING else WordStatus.SKIPPED, null)
            }, heardText, 0f)
        }

        // --- wyrównanie słów (programowanie dynamiczne) ---
        val n = t.size
        val m = h.size
        fun subCost(a: String, b: String): Double = when {
            a == b -> 0.0
            WordMatcher.similarity(a, b) >= 0.5f -> 0.6   // podobne słowa wolimy dopasować
            else -> 1.0
        }
        val d = Array(n + 1) { DoubleArray(m + 1) }
        for (i in 0..n) d[i][0] = i.toDouble()
        for (j in 0..m) d[0][j] = j.toDouble()
        for (i in 1..n) for (j in 1..m) {
            d[i][j] = minOf(
                d[i - 1][j - 1] + subCost(t[i - 1], h[j - 1]),
                d[i - 1][j] + 1.0,   // słowo wzorca pominięte
                d[i][j - 1] + 1.0    // dodatkowe słowo w nagraniu
            )
        }
        val status = arrayOfNulls<WordCheck>(n)
        var i = n
        var j = m
        while (i > 0) {
            if (j > 0 && d[i][j] == d[i - 1][j - 1] + subCost(t[i - 1], h[j - 1])) {
                val same = t[i - 1] == h[j - 1]
                val c = conf[j - 1]
                val st = when {
                    same && c != null && c < WORD_LOW_CONFIDENCE -> WordStatus.UNCLEAR
                    same -> WordStatus.OK
                    else -> WordStatus.WRONG
                }
                status[i - 1] = WordCheck(display[i - 1], st, h[j - 1].takeIf { !same }, kept[j - 1])
                i--; j--
            } else if (j > 0 && d[i][j] == d[i][j - 1] + 1.0) {
                j--
            } else {
                status[i - 1] = WordCheck(display[i - 1], WordStatus.MISSING, null)
                i--
            }
        }
        val checks = status.mapIndexed { k, c ->
            if (!checkable(t[k])) WordCheck(display[k], WordStatus.SKIPPED, c?.heard, c?.hypIndex) else c!!
        }
        val counted = checks.filter { it.status != WordStatus.SKIPPED }
        val score = if (counted.isEmpty()) 1f
            else counted.count { it.status == WordStatus.OK }.toFloat() / counted.size
        val verdict = when {
            score >= PASS_SCORE -> WordMatcher.Verdict.CORRECT
            score >= UNCLEAR_SCORE -> WordMatcher.Verdict.UNCLEAR
            else -> WordMatcher.Verdict.WRONG
        }
        return Evaluation(verdict, checks, heardText, score)
    }
}
