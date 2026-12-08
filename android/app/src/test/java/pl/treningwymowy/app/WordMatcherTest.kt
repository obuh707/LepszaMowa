package pl.treningwymowy.app

import org.junit.Assert.assertEquals
import org.junit.Test
import pl.treningwymowy.app.WordMatcher.Verdict

class WordMatcherTest {

    private fun v(target: String, vararg hyp: String, conf: FloatArray? = null) =
        WordMatcher.evaluate(target, hyp.toList(), conf).verdict

    @Test fun exactMatchIsCorrect() = assertEquals(Verdict.CORRECT, v("noga", "noga"))
    @Test fun caseAndPunctuationIgnored() = assertEquals(Verdict.CORRECT, v("Agatka", "agatka."))
    @Test fun repeatedWordIsCorrect() = assertEquals(Verdict.CORRECT, v("buty", "buty buty"))
    @Test fun lowConfidenceIsUnclear() =
        assertEquals(Verdict.UNCLEAR, v("noga", "noga", conf = floatArrayOf(0.2f)))
    @Test fun unknownConfidenceIsCorrect() =
        assertEquals(Verdict.CORRECT, v("noga", "noga", conf = floatArrayOf(0f)))
    @Test fun minimalPairIsUnclear() = assertEquals(Verdict.UNCLEAR, v("naga", "noga"))
    @Test fun onlyInAlternativesIsUnclear() = assertEquals(Verdict.UNCLEAR, v("okup", "kup", "okup"))
    @Test fun differentWordIsWrong() = assertEquals(Verdict.WRONG, v("apteka", "telewizor"))
    @Test fun nothingHeard() = assertEquals(Verdict.NOTHING_HEARD, v("oko"))
    @Test fun polishLettersMatter() = assertEquals(Verdict.UNCLEAR, v("but", "bót"))
}
