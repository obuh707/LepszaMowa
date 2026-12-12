package pl.treningwymowy.app

import java.util.Locale

/**
 * Porównuje to, co rozpoznał system rozpoznawania mowy, ze słowem wzorcowym.
 *
 * Rozpoznawanie zwraca kilka hipotez (od najbardziej prawdopodobnej) i czasem
 * współczynniki pewności. Ocena:
 *  - CORRECT       – najbardziej prawdopodobna hipoteza to dokładnie słowo wzorcowe
 *                    i pewność (jeśli podana) nie jest niska,
 *  - UNCLEAR       – słowo pojawia się tylko wśród dalszych hipotez, pewność jest niska
 *                    albo rozpoznano coś bardzo podobnego (np. "noga" zamiast "naga"),
 *  - WRONG         – rozpoznano wyraźnie inne słowo,
 *  - NOTHING_HEARD – nic nie rozpoznano.
 * Wszystko poza CORRECT oznacza prośbę o powtórzenie.
 */
object WordMatcher {

    enum class Verdict { CORRECT, UNCLEAR, WRONG, NOTHING_HEARD }

    data class Evaluation(
        val verdict: Verdict,
        val heard: String?,
        val similarity: Float,
        val confidence: Float?
    )

    /** Poniżej tej pewności nawet poprawne rozpoznanie traktujemy jako niewyraźne. */
    const val LOW_CONFIDENCE = 0.40f

    /** Próg pewności dla rozpoznawania offline (Vosk podaje pewność każdego słowa). */
    const val VOSK_LOW_CONFIDENCE = 0.70f

    /** Od tego podobieństwa (0..1) błędne rozpoznanie uznajemy za "niewyraźne", a nie "inne słowo". */
    const val SIMILAR_THRESHOLD = 0.50f

    private val PL get() = Lang.locale

    /** Po angielsku zostawiamy apostrof w środku słowa (don't, it's) – tak zapisuje je model Vosk. */
    fun normalize(text: String): String =
        (if (Lang.EN) text.lowercase(PL).replace('’', '\'').replace(Regex("[^\\p{L}'\\s]"), " ")
            .replace(Regex("(^|\\s)'+|'+(?=\\s|$)"), " ")
        else text.lowercase(PL).replace(Regex("[^\\p{L}\\s]"), " "))
            .trim()
            .replace(Regex("\\s+"), " ")

    /** Czy hipoteza odpowiada słowu: dokładnie albo słowo powtórzone/z krótkim dodatkiem ("noga noga"). */
    fun matches(target: String, hypothesis: String): Boolean {
        val t = normalize(target)
        val h = normalize(hypothesis)
        if (h == t) return true
        val tokens = h.split(" ")
        return tokens.size <= 2 && tokens.all { it == t || it.length <= 1 } && tokens.contains(t)
    }

    fun levenshtein(a: String, b: String): Int {
        val prev = IntArray(b.length + 1) { it }
        val cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(cur[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            }
            System.arraycopy(cur, 0, prev, 0, cur.size)
        }
        return prev[b.length]
    }

    fun similarity(a: String, b: String): Float {
        val x = normalize(a)
        val y = normalize(b)
        if (x.isEmpty() && y.isEmpty()) return 1f
        val max = maxOf(x.length, y.length)
        return 1f - levenshtein(x, y).toFloat() / max
    }

    /**
     * @param candidates hipotezy z SpeechRecognizer.RESULTS_RECOGNITION (pierwsza = najlepsza)
     * @param confidences SpeechRecognizer.CONFIDENCE_SCORES (może być null; wartości <= 0 = brak danych)
     */
    fun evaluate(
        target: String,
        candidates: List<String>?,
        confidences: FloatArray?,
        lowConfidence: Float = LOW_CONFIDENCE
    ): Evaluation {
        val list = candidates.orEmpty().filter { normalize(it).isNotEmpty() }
        if (list.isEmpty()) return Evaluation(Verdict.NOTHING_HEARD, null, 0f, null)

        val top = list[0]
        val topConf = confidences?.getOrNull(0)?.takeIf { it > 0f }
        val sim = similarity(target, top)

        if (matches(target, top)) {
            val verdict = if (topConf != null && topConf < lowConfidence) Verdict.UNCLEAR else Verdict.CORRECT
            return Evaluation(verdict, top, 1f, topConf)
        }

        val inAlternatives = list.drop(1).any { matches(target, it) }
        val verdict = when {
            inAlternatives -> Verdict.UNCLEAR
            sim >= SIMILAR_THRESHOLD -> Verdict.UNCLEAR
            else -> Verdict.WRONG
        }
        return Evaluation(verdict, top, sim, topConf)
    }
}
