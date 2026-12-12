package pl.treningwymowy.app

import android.content.Context
import pl.treningwymowy.app.SentenceMatcher.WordStatus
import pl.treningwymowy.app.VoiceContent.Exercise
import kotlin.math.abs
import kotlin.math.roundToInt

/** Neutralne „kolory” wyników – telefon i komputer zamieniają je na swoje barwy. */
enum class Tone { TEXT, SECONDARY, GOOD, WARN, BAD, ACCENT }

/** Fragment kolorowanego tekstu (np. słowo w ocenionym zdaniu). */
class Seg(val text: String, val tone: Tone, val bold: Boolean = false, val underline: Boolean = false)

/** Wynik ćwiczenia głosu: nagłówek, karty miar, kolorowany tekst, wykres i wartości do historii. */
class VResult(val ex: Exercise) {
    class Card(val label: String, val value: String, val comment: String, val tone: Tone)
    var headline = ""
    var headlineTone = Tone.GOOD
    val cards = ArrayList<Card>()
    var colored: List<Seg>? = null
    var chart: List<Double>? = null
    var chartTitle = tr("Głośność w kolejnych odcinkach nagrania:", "Loudness across the recording:")
    var chartUnit = "dB"
    var values: Map<String, Double?> = emptyMap()
    var detail = ""
    fun card(label: String, value: String, comment: String, tone: Tone) { cards.add(Card(label, value, comment, tone)) }
}

/**
 * Ocena ćwiczeń głosu – wspólna dla aplikacji na telefon i na komputer.
 * Nie zależy od Androida (Context służy tylko do odczytu historii wyników).
 */
object VoiceExerciseAnalyzer {

    /** Miary mowy zapisywane w historii (klucze wspólne dla wszystkich ćwiczeń z mową). */
    fun speechValues(m: SpeechMetrics.Result): Map<String, Double?> = mapOf(
        "duration" to m.durationSec, "words" to m.wordCount.toDouble(), "rate" to m.speechRate,
        "articulation" to m.articulationRate, "pausesPerMin" to m.pausesPerMinute,
        "longPauses" to m.longPauseCount.toDouble(), "loudness" to m.loudnessDb, "fade" to m.fadeDb,
        "phraseDrop" to m.phraseEndDropDb, "pitchRange" to m.pitchRangeSt,
        "clarity" to m.clarityPct?.toDouble(), "fillers" to m.fillerCount.toDouble()
    )

    class Ctx(
        val ex: Exercise, val reading: Pair<String, String>, val intonation: VoiceContent.IntonationItem,
        val ddk: String, val zone: Double
    ) {
        var logo: Pair<String, Int> = "" to 0
        var emotions: List<String> = emptyList()
        var emoTakes: List<ShortArray> = emptyList()
        var emoSentence = ""
        var noiseDb: Double? = null
        var liveDb: List<Double> = emptyList()
        var walkTakes: List<Pair<ByteArray, ShortArray>> = emptyList()   // (nagranie do rozpoznawania, surowy dźwięk)
        var walkMotion: List<Double> = emptyList()
        var melodic: List<Pair<String, Boolean>> = emptyList()
        var pacingSentence = ""
        var pacingTaps: List<Long> = emptyList()
        var noiseType = ""
        var noiseLevel = 0.0
        var meaning: VoiceContent.MeaningPair = VoiceContent.MEANING_PAIRS.first()
    }

    /** Ocena nagrania. [pcm] – nagranie do rozpoznawania mowy (16 kHz, 16 bit), [raw] – surowy dźwięk do pomiarów. */
    fun analyze(app: Context, c: Ctx, pcm: ByteArray, raw: ShortArray): VResult? {
        val o = VResult(c.ex)
        when (c.ex) {
            Exercise.VOWEL -> {
                val v = VoiceAnalysis.sustainedVowel(raw) ?: return null
                o.headline = tr("Czas: %.1f s", "Time: %.1f s").format(v.durationSec)
                o.headlineTone = if (v.durationSec >= 15) Tone.GOOD else if (v.durationSec >= 8) Tone.WARN else Tone.BAD
                o.card(tr("Głośność", "Loudness"), "${v.meanDb.roundToInt()} dB",
                    if (v.meanDb < -38) tr("Cicho – spróbuj mocniej, z brzucha.", "Quiet – try stronger, from your belly.") else tr("Dobra moc głosu.", "Good voice strength."),
                    if (v.meanDb < -38) Tone.WARN else Tone.GOOD)
                o.card(tr("Równość głośności", "Loudness steadiness"), "± %.1f dB".format(v.loudnessSdDb),
                    if (v.loudnessSdDb > 4) tr("Głośność się wahała – staraj się prowadzić głos równo.", "Loudness varied – try to keep your voice steady.") else tr("Równy, stabilny głos.", "Steady, stable voice."),
                    if (v.loudnessSdDb > 4) Tone.WARN else Tone.GOOD)
                o.card(tr("Słabnięcie", "Fading"), "%.1f dB".format(v.dropDb),
                    if (v.dropDb > 6) tr("Pod koniec głos wyraźnie słabnie – utrzymuj moc do końca oddechu.", "Your voice clearly fades at the end – keep the strength to the end of the breath.") else tr("Głos utrzymany do końca.", "Voice held to the end."),
                    if (v.dropDb > 6) Tone.WARN else Tone.GOOD)
                v.pitchSdSt?.let {
                    o.card(tr("Stabilność tonu", "Pitch stability"), tr("± %.2f półtonu", "± %.2f semitones").format(it),
                        if (it > 0.6) tr("Ton drżał lub się zmieniał – próbuj trzymać jedną wysokość.", "The pitch wavered or changed – try to hold one pitch.") else tr("Stabilny ton (${v.pitchHz?.roundToInt()} Hz).", "Stable pitch (${v.pitchHz?.roundToInt()} Hz)."),
                        if (it > 0.6) Tone.WARN else Tone.GOOD)
                }
                val trem = runCatching { VoiceAnalysis.tremor(raw) }.getOrNull()
                trem?.let { t ->
                    o.card(tr("Drżenie głosu", "Voice tremor"), tremorLabel(t.level),
                        tr("Ton: ±%.1f%%, głośność: ±%.0f%%. Dokładniejszy pomiar: ćwiczenie „Drżenie głosu”.", "Pitch: ±%.1f%%, loudness: ±%.0f%%. For a more accurate measurement: the “Voice tremor” exercise.").format(t.f0ModPct, t.ampModPct),
                        if (t.level == 0) Tone.GOOD else Tone.WARN)
                }
                o.values = mapOf("duration" to v.durationSec, "loudness" to v.meanDb, "loudnessSd" to v.loudnessSdDb,
                    "drop" to v.dropDb, "pitchSd" to v.pitchSdSt, "tremorF0" to trem?.f0ModPct, "tremorAmp" to trem?.ampModPct)
                o.detail = "%.1f s".format(v.durationSec)
            }
            Exercise.GLIDE -> {
                val g = VoiceAnalysis.glide(raw) ?: return null
                o.headline = tr("Rozpiętość: %.1f półtonu", "Range: %.1f semitones").format(g.rangeSt)
                o.headlineTone = if (g.rangeSt >= 12) Tone.GOOD else if (g.rangeSt >= 7) Tone.WARN else Tone.BAD
                o.card(tr("Od – do", "From – to"), "${g.minHz.roundToInt()} – ${g.maxHz.roundToInt()} Hz",
                    when {
                        g.rangeSt >= 12 -> tr("Ponad oktawa – świetnie!", "More than an octave – great!")
                        g.rangeSt >= 7 -> tr("Dobrze. Spróbuj sięgnąć jeszcze wyżej (np. jak pisk) i niżej.", "Good. Try reaching even higher (like a squeak) and lower.")
                        else -> tr("Mała rozpiętość – przesadzaj: zacznij bardzo nisko, skończ bardzo wysoko.", "Small range – exaggerate: start very low, finish very high.")
                    }, if (g.rangeSt >= 7) Tone.GOOD else Tone.WARN)
                o.values = mapOf("range" to g.rangeSt)
                o.detail = "${g.minHz.roundToInt()}–${g.maxHz.roundToInt()} Hz"
            }
            Exercise.SINGSONG -> {
                val p = VoiceAnalysis.parts(raw, 3) ?: return null
                val before = p[0].rangeSt; val sing = p[1].rangeSt; val after = p[2].rangeSt
                if (before == null || after == null) return null
                val gain = after - before
                o.headline = if (gain >= 1.0) tr("Po śpiewaniu melodia żywsza o %.1f półtonu", "After singing, the melody is livelier by %.1f semitones").format(gain)
                    else tr("Zwykłe liczenie brzmiało podobnie jak przed śpiewaniem", "Normal counting sounded similar to before singing")
                o.headlineTone = if (gain >= 1.0) Tone.GOOD else Tone.WARN
                o.card(tr("Przed", "Before"), tr("%.1f półtonu", "%.1f semitones").format(before), tr("Rozpiętość melodii zwykłego liczenia na początku.", "Melody range of normal counting at the start."), Tone.TEXT)
                o.card(tr("Śpiewnie", "Sing-song"), sing?.let { tr("%.1f półtonu", "%.1f semitones").format(it) } ?: "—",
                    if ((sing ?: 0.0) >= 8) tr("Szeroko – po całej skali, tak trzymaj.", "Wide – all over the scale, keep it up.") else tr("Spróbuj śmielej: wysoko jak ptak, nisko jak niedźwiedź.", "Be bolder: high like a bird, low like a bear."),
                    if ((sing ?: 0.0) >= 8) Tone.GOOD else Tone.WARN)
                o.card(tr("Po", "After"), tr("%.1f półtonu", "%.1f semitones").format(after),
                    if (gain >= 1.0) tr("Śpiewanie „rozruszało” melodię – mowa brzmi ciekawiej.", "Singing “loosened up” your melody – your speech sounds more interesting.") else tr("Przy kolejnej próbie pozwól, by trochę śpiewności zostało w zwykłym liczeniu.", "Next time, let a bit of the sing-song stay in your normal counting."),
                    if (gain >= 1.0) Tone.GOOD else Tone.WARN)
                o.values = mapOf("before" to before, "sing" to sing, "after" to after, "gain" to gain)
                o.detail = tr("%.1f → %.1f półt.", "%.1f → %.1f st").format(before, after)
            }
            Exercise.MEANING -> {
                val p = VoiceAnalysis.parts(raw, 2) ?: return null
                val m = c.meaning
                val (a, b) = p
                val (diff, unit, ok) = when (m.dim) {
                    VoiceContent.Dim.PITCH -> {
                        val ha = a.medianHz; val hb = b.medianHz
                        if (ha == null || hb == null) return null
                        val st = 12 * kotlin.math.ln(ha / hb) / kotlin.math.ln(2.0)
                        Triple(st, tr("półtonu", "semitones"), st >= 2.0)
                    }
                    VoiceContent.Dim.LOUD -> (a.db - b.db).let { Triple(it, "dB", it >= 5.0) }
                    VoiceContent.Dim.LONG -> (if (b.durationSec > 0) a.durationSec / b.durationSec else 0.0).let { Triple(it, "×", it >= 1.4) }
                }
                o.headline = if (ok) tr("✅ Głos oddał znaczenie: „${m.first}” ${m.dim.label} niż „${m.second}”", "✅ Your voice showed the meaning: “${m.first}” ${m.dim.label} than “${m.second}”")
                    else tr("„${m.first}” powinno zabrzmieć wyraźnie ${m.dim.label} niż „${m.second}”", "“${m.first}” should sound clearly ${m.dim.label} than “${m.second}”")
                o.headlineTone = if (ok) Tone.GOOD else Tone.WARN
                o.card(tr("Różnica", "Difference"), if (m.dim == VoiceContent.Dim.LONG) "%.1f×".format(diff) else "%+.1f %s".format(diff, unit),
                    when (m.dim) {
                        VoiceContent.Dim.PITCH -> tr("Cel: co najmniej 2 półtony wyżej.", "Target: at least 2 semitones higher.")
                        VoiceContent.Dim.LOUD -> tr("Cel: co najmniej 5 dB głośniej.", "Target: at least 5 dB louder.")
                        VoiceContent.Dim.LONG -> tr("Cel: pierwsze słowo co najmniej 1,4 raza dłuższe.", "Target: the first word at least 1.4 times longer.")
                    }, if (ok) Tone.GOOD else Tone.WARN)
                o.card(tr("Podpowiedź", "Tip"), "", m.tip, Tone.TEXT)
                o.values = mapOf("match" to if (ok) 100.0 else 0.0)
                o.detail = "${m.first} / ${m.second}"
            }
            Exercise.INTONATION -> {
                val i = VoiceAnalysis.intonation(raw) ?: return null
                val want = if (c.intonation.question) VoiceAnalysis.Contour.RISING else VoiceAnalysis.Contour.FALLING
                val ok = i.contour == want
                o.headline = when {
                    ok && c.intonation.question -> tr("✅ Brzmiało jak pytanie", "✅ It sounded like a question")
                    ok -> tr("✅ Brzmiało jak stwierdzenie", "✅ It sounded like a statement")
                    i.contour == VoiceAnalysis.Contour.UNCLEAR -> tr("Końcówka była płaska – wyraźniej ${if (c.intonation.question) "podnieś" else "obniż"} ton", "The ending was flat – ${if (c.intonation.question) "raise" else "lower"} your pitch more clearly")
                    c.intonation.question -> tr("To zabrzmiało jak stwierdzenie – na końcu podnieś ton", "That sounded like a statement – raise your pitch at the end")
                    else -> tr("To zabrzmiało jak pytanie – na końcu obniż ton", "That sounded like a question – lower your pitch at the end")
                }
                o.headlineTone = if (ok) Tone.GOOD else Tone.WARN
                o.card(tr("Zmiana tonu na końcu", "Pitch change at the end"), tr("%+.1f półtonu", "%+.1f semitones").format(i.finalChangeSt),
                    tr("Pytanie: wyraźnie w górę (powyżej +1,5). Stwierdzenie: w dół (poniżej −1).", "Question: clearly up (above +1.5). Statement: down (below −1)."),
                    if (ok) Tone.GOOD else Tone.WARN)
                o.values = mapOf("correct" to if (ok) 100.0 else 0.0, "change" to i.finalChangeSt)
                o.detail = c.intonation.text
            }
            Exercise.DDK -> {
                val d = VoiceAnalysis.ddk(raw) ?: return null
                o.headline = tr("%.1f sylaby na sekundę", "%.1f syllables per second").format(d.rate)
                o.headlineTone = if (d.rate >= 5) Tone.GOOD else if (d.rate >= 3.5) Tone.WARN else Tone.BAD
                o.card(tr("Sylaby", "Syllables"), tr("${d.syllables} w %.1f s", "${d.syllables} in %.1f s").format(d.durationSec),
                    if (d.rate >= 5) tr("Szybko i sprawnie.", "Fast and fluent.") else tr("Spróbuj trochę szybciej – ale wyraźnie.", "Try a bit faster – but clearly."),
                    if (d.rate >= 5) Tone.GOOD else Tone.WARN)
                o.card(tr("Nierówność rytmu", "Rhythm unevenness"), "${d.regularityCv.roundToInt()}%",
                    if (d.regularityCv > 20) tr("Rytm był nierówny – lepiej wolniej, ale równo.", "The rhythm was uneven – better slower but even.") else tr("Równy rytm.", "Even rhythm."),
                    if (d.regularityCv > 20) Tone.WARN else Tone.GOOD)
                o.card(tr("Słabnięcie", "Fading"), "%.1f dB".format(d.dropDb),
                    if (d.dropDb > 6) tr("Pod koniec sylaby cichły – utrzymuj głośność.", "The syllables got quieter at the end – keep the loudness.") else tr("Głośność utrzymana.", "Loudness held."),
                    if (d.dropDb > 6) Tone.WARN else Tone.GOOD)
                o.values = mapOf("rate" to d.rate, "regularity" to d.regularityCv, "drop" to d.dropDb)
                o.detail = c.ddk
            }
            Exercise.ZONE -> {
                val z = VoiceAnalysis.zone(raw, c.zone) ?: return null
                o.headline = tr("W zielonej strefie: ${z.inZonePct}% czasu", "In the green zone: ${z.inZonePct}% of the time")
                o.headlineTone = if (z.inZonePct >= 70) Tone.GOOD else if (z.inZonePct >= 40) Tone.WARN else Tone.BAD
                o.card(tr("Za cicho", "Too quiet"), "${z.belowPct}%", if (z.belowPct > 25) tr("Często za cicho – mów mocniej.", "Often too quiet – speak more strongly.") else "OK",
                    if (z.belowPct > 25) Tone.WARN else Tone.GOOD)
                o.card(tr("Za głośno", "Too loud"), "${z.abovePct}%", if (z.abovePct > 25) tr("Często powyżej strefy.", "Often above the zone.") else "OK",
                    if (z.abovePct > 25) Tone.WARN else Tone.GOOD)
                o.card(tr("Średnia głośność", "Average loudness"), tr("${z.meanDb.roundToInt()} dB (strefa ${c.zone.roundToInt()} ± 6)", "${z.meanDb.roundToInt()} dB (zone ${c.zone.roundToInt()} ± 6)"),
                    z.fadeDb?.let { if (it > 4) tr("Pod koniec głos słabł o ${it.roundToInt()} dB.", "Your voice faded by ${it.roundToInt()} dB at the end.") else tr("Głośność równa do końca.", "Loudness steady to the end.") } ?: "",
                    if ((z.fadeDb ?: 0.0) > 4) Tone.WARN else Tone.GOOD)
                o.chart = VoiceAnalysis.loudnessSegments(raw, 5.0)
                o.values = mapOf("inZone" to z.inZonePct.toDouble(), "below" to z.belowPct.toDouble(), "loudness" to z.meanDb)
                o.detail = c.reading.first
            }
            Exercise.COUNT -> {
                val hyp = VoskEngine.recognizeFree(pcm)
                val nums = VoiceAnalysis.numbers(hyp.words)
                val upTo = VoiceAnalysis.countedUpTo(nums)
                val m = SpeechMetrics.compute(raw, words(hyp))
                o.headline = tr("Doliczono do $upTo", "Counted to $upTo")
                o.headlineTone = if (upTo >= 15) Tone.GOOD else if (upTo >= 8) Tone.WARN else Tone.BAD
                o.card(tr("Rozpoznane", "Recognised"), nums.joinToString(", ").ifEmpty { "—" },
                    if (nums.size > upTo) tr("Część liczb była niewyraźna lub pominięta.", "Some numbers were unclear or missed.") else tr("Wszystkie liczby po kolei.", "All numbers in order."),
                    if (nums.size > upTo) Tone.WARN else Tone.GOOD)
                m.fadeDb?.let {
                    o.card(tr("Słabnięcie głosu", "Voice fading"), "%.1f dB".format(it),
                        if (it > 5) tr("Ostatnie liczby były dużo ciszej – lepiej zakończyć wcześniej, ale głośno.", "The last numbers were much quieter – better to stop earlier but loudly.") else tr("Głos równy do końca.", "Voice steady to the end."),
                        if (it > 5) Tone.WARN else Tone.GOOD)
                }
                o.values = mapOf("count" to upTo.toDouble(), "fade" to m.fadeDb, "loudness" to m.loudnessDb)
                o.detail = tr("do $upTo", "to $upTo")
            }
            Exercise.LONG_READ -> {
                val hyp = VoskEngine.recognizeFree(pcm)
                val ev = SentenceMatcher.evaluate(c.reading.second, hyp.words, hyp.wordConfidences)
                val m = SpeechMetrics.compute(raw, words(hyp))
                val acc = (ev.score * 100).roundToInt()
                o.headline = tr("Poprawnie przeczytane słowa: $acc%", "Words read correctly: $acc%")
                o.headlineTone = if (acc >= 85) Tone.GOOD else if (acc >= 65) Tone.WARN else Tone.BAD
                o.colored = coloredText(ev.words)
                speechCards(o, m)
                o.chart = VoiceAnalysis.loudnessSegments(raw, 10.0)
                o.values = mapOf("accuracy" to acc.toDouble()) + speechValues(m)
                o.detail = c.reading.first
            }
            Exercise.LOGOTOMY -> {
                val d = VoiceAnalysis.ddk(raw) ?: return null
                val (text, expected) = c.logo
                val diff = abs(d.syllables - expected)
                val match = 100.0 * minOf(d.syllables, expected) / maxOf(d.syllables, expected)
                o.headline = if (diff <= 1) tr("✅ Sylab: ${d.syllables} z $expected", "✅ Syllables: ${d.syllables} of $expected") else tr("Sylab: ${d.syllables} z $expected", "Syllables: ${d.syllables} of $expected")
                o.headlineTone = if (diff <= 1) Tone.GOOD else Tone.WARN
                o.card(tr("Liczba sylab", "Number of syllables"), "${d.syllables} / $expected",
                    when {
                        diff <= 1 -> tr("Każda sylaba wyraźnie oddzielona.", "Each syllable clearly separated.")
                        d.syllables < expected -> tr("Część sylab się zlała – zrób między nimi małe odstępy i wyraźniej otwieraj usta.", "Some syllables ran together – leave small gaps between them and open your mouth more.")
                        else -> tr("Wyszło więcej sylab niż trzeba – mów płynniej, bez dodatkowych przydechów.", "There were more syllables than needed – speak more smoothly, without extra breaths.")
                    }, if (diff <= 1) Tone.GOOD else Tone.WARN)
                o.card(tr("Równość rytmu", "Rhythm steadiness"), tr("${d.regularityCv.roundToInt()}% zmienności", "${d.regularityCv.roundToInt()}% variation"),
                    if (d.regularityCv > 25) tr("Rytm był nierówny – spróbuj jak metronom: ta, ta, ta.", "The rhythm was uneven – try like a metronome: ta, ta, ta.") else tr("Równy, spokojny rytm.", "Even, calm rhythm."),
                    if (d.regularityCv > 25) Tone.WARN else Tone.GOOD)
                o.card(tr("Głośność do końca", "Loudness to the end"), tr("%.1f dB spadku", "%.1f dB drop").format(d.dropDb),
                    if (d.dropDb > 6) tr("Ostatnie sylaby cichły – ostatnia ma być tak samo wyraźna jak pierwsza.", "The last syllables got quieter – the last one should be as clear as the first.") else tr("Wszystkie sylaby równie mocne.", "All syllables equally strong."),
                    if (d.dropDb > 6) Tone.WARN else Tone.GOOD)
                o.values = mapOf("match" to match, "regularity" to d.regularityCv, "drop" to d.dropDb)
                o.detail = text.replace("  ", " ")
            }
            Exercise.EMOTION -> {
                if (c.emoTakes.size < 2) return null
                data class Take(val label: String, val pitchHz: Double?, val rangeSt: Double?, val loudDb: Double?, val sec: Double)
                val takes = c.emoTakes.mapIndexed { i, t ->
                    val f0 = ProsodyAnalyzer.pitchTrack(t).filter { it > 0 }.sorted()
                    val med = if (f0.size >= 10) f0[f0.size / 2] else null
                    val range = if (f0.size >= 20) VoiceAnalysis.semitones(f0[(f0.size * 0.9).toInt().coerceAtMost(f0.size - 1)], f0[f0.size / 10]) else null
                    Take(c.emotions.getOrElse(i) { "?" }, med, range, VoiceAnalysis.zone(t, -26.0)?.meanDb, t.size / 16000.0)
                }
                val meds = takes.mapNotNull { it.pitchHz }.map { VoiceAnalysis.semitones(it) }
                val louds = takes.mapNotNull { it.loudDb }
                val pitchSpread = if (meds.size >= 2) meds.max() - meds.min() else 0.0
                val loudSpread = if (louds.size >= 2) louds.max() - louds.min() else 0.0
                val distinct = pitchSpread >= 2.5 || loudSpread >= 4.0
                o.headline = if (distinct) tr("✅ Wersje wyraźnie różne", "✅ The versions were clearly different") else tr("Wersje brzmiały dość podobnie", "The versions sounded quite similar")
                o.headlineTone = if (distinct) Tone.GOOD else Tone.WARN
                o.card(tr("Różnice między wersjami", "Differences between versions"), tr("ton %.1f półt. · głośność %.0f dB", "pitch %.1f st · loudness %.0f dB").format(pitchSpread, loudSpread),
                    if (distinct) tr("Słychać różne emocje – melodia i siła głosu się zmieniały.", "You can hear different emotions – melody and voice strength changed.")
                    else tr("Spróbuj przesadzić: radość i zdziwienie wyżej i żywiej, smutek niżej i ciszej, złość mocniej.", "Try exaggerating: joy and surprise higher and livelier, sadness lower and quieter, anger stronger."),
                    if (distinct) Tone.GOOD else Tone.WARN)
                for (t in takes) {
                    o.card(t.label.replaceFirstChar { it.uppercase() },
                        listOfNotNull(t.pitchHz?.let { "${it.roundToInt()} Hz" }, t.rangeSt?.let { tr("melodia %.1f półt.", "melody %.1f st").format(it) },
                            t.loudDb?.let { "${it.roundToInt()} dB" }, "%.1f s".format(t.sec)).joinToString(" · "),
                        when (t.label) {
                            "smutek", "sadness" -> tr("Smutek zwykle: niżej, ciszej, wolniej.", "Sadness is usually: lower, quieter, slower.")
                            "radość", "joy" -> tr("Radość zwykle: wyżej, żywa melodia.", "Joy is usually: higher, a lively melody.")
                            "zdziwienie", "surprise" -> tr("Zdziwienie: ton idzie mocno w górę.", "Surprise: the pitch goes up strongly.")
                            "złość", "anger" -> tr("Złość: mocniej i twardziej, krócej.", "Anger: stronger and harder, shorter.")
                            "spokój", "calm" -> tr("Spokój: równo, umiarkowanie, bez skoków.", "Calm: even, moderate, no jumps.")
                            "duma", "pride" -> tr("Duma: pewnie, głośniej, ze wzniesieniem.", "Pride: confident, louder, rising.")
                            else -> tr("Obawa: ciszej, niepewnie, z wahaniem.", "Worry: quieter, unsure, hesitant.")
                        }, Tone.TEXT)
                }
                o.values = mapOf("pitchSpread" to pitchSpread, "loudSpread" to loudSpread,
                    "range" to takes.mapNotNull { it.rangeSt }.takeIf { it.isNotEmpty() }?.average())
                o.detail = "${c.emoSentence} (${c.emotions.joinToString(", ")})"
            }
            Exercise.EXHALE -> {
                // wydech może chwilowo słabnąć – dopuszczamy przerwy do 0,5 s
                val v = VoiceAnalysis.sustainedVowel(raw, maxGapFrames = 50) ?: return null
                o.headline = tr("Wydech: %.1f s", "Exhale: %.1f s").format(v.durationSec)
                o.headlineTone = if (v.durationSec >= 15) Tone.GOOD else if (v.durationSec >= 8) Tone.WARN else Tone.BAD
                o.card(tr("Równość wydechu", "Exhale steadiness"), "± %.1f dB".format(v.loudnessSdDb),
                    if (v.loudnessSdDb > 4) tr("Strumień powietrza się wahał – wydychaj spokojniej i równiej.", "The airflow varied – breathe out more calmly and evenly.") else tr("Równy, spokojny strumień powietrza.", "Steady, calm airflow."),
                    if (v.loudnessSdDb > 4) Tone.WARN else Tone.GOOD)
                o.card(tr("Słabnięcie", "Fading"), "%.1f dB".format(v.dropDb),
                    if (v.dropDb > 8) tr("Pod koniec wydech mocno słabł – zostaw sobie małą rezerwę powietrza.", "The exhale weakened a lot at the end – keep a little air in reserve.") else tr("Wydech utrzymany do końca.", "Exhale held to the end."),
                    if (v.dropDb > 8) Tone.WARN else Tone.GOOD)
                o.values = mapOf("duration" to v.durationSec, "loudnessSd" to v.loudnessSdDb, "drop" to v.dropDb)
                o.detail = "%.1f s".format(v.durationSec)
            }
            Exercise.PUFFS -> {
                val d = VoiceAnalysis.ddk(raw) ?: return null
                o.headline = tr("Krótkich wydechów: ${d.syllables}", "Short puffs: ${d.syllables}")
                o.headlineTone = if (d.syllables >= 15) Tone.GOOD else Tone.WARN
                o.card(tr("Tempo", "Pace"), tr("%.1f na sekundę", "%.1f per second").format(d.rate),
                    tr("Zmieniaj długość wydechów – raz krótko, raz dłużej. Brzuch powinien pracować przy każdym „f”.", "Vary the length of the puffs – sometimes short, sometimes longer. Your belly should work with every “f”."),
                    Tone.GOOD)
                o.values = mapOf("puffs" to d.syllables.toDouble(), "rate" to d.rate)
                o.detail = tr("${d.syllables} wydechów", "${d.syllables} puffs")
            }
            Exercise.BREATH_WORDS -> {
                val list = RelaxContent.BREATH_WORDS
                val text = list.joinToString(", ")
                val grammar = (list + ExerciseLists.DEFAULT_WORDS).map { WordMatcher.normalize(it) }.distinct()
                val hyp = VoskEngine.recognize(pcm, grammar)
                val ev = SentenceMatcher.evaluate(text, hyp.words, hyp.wordConfidences) { VoskEngine.inVocabulary(it) }
                val reached = VoiceAnalysis.wordsReached(ev.words)
                val prevBest = SpontaneousHistory.load(app).filter { it.task == "BREATH_WORDS" }
                    .mapNotNull { it.value("count") }.maxOrNull()
                val starts = hyp.starts.filterNotNull()
                val ends = hyp.ends.filterNotNull()
                val dur = if (starts.isNotEmpty() && ends.isNotEmpty()) ends.last() - starts.first() else 0.0
                o.headline = if (reached > 0) tr("Na jednym oddechu: $reached ${slowa(reached)}", "On one breath: $reached ${slowa(reached)}") else tr("Nie rozpoznałem słów z listy", "I did not recognise words from the list")
                o.headlineTone = if (reached > 0) Tone.GOOD else Tone.BAD
                if (reached > 0) {
                    o.card(tr("Doszedłeś do słowa", "You reached the word"), tr("„${list[reached - 1]}”", "“${list[reached - 1]}”"),
                        when {
                            prevBest == null -> tr("To Twój pierwszy wynik. Następnym razem spróbuj dojść choć o jedno słowo dalej – do „${list.getOrElse(reached) { list.last() }}”.", "This is your first result. Next time try to get at least one word further – to “${list.getOrElse(reached) { list.last() }}”.")
                            reached > prevBest -> tr("🎉 Nowy rekord! Poprzednio: ${prevBest.toInt()}.", "🎉 New record! Previously: ${prevBest.toInt()}.")
                            else -> tr("Rekord: ${prevBest.toInt()}. Spróbuj dojść do „${list.getOrElse(prevBest.toInt()) { list.last() }}”.", "Record: ${prevBest.toInt()}. Try to reach “${list.getOrElse(prevBest.toInt()) { list.last() }}”.")
                        }, Tone.GOOD)
                    o.card(tr("Czas wydechu", "Exhale time"), "%.1f s".format(dur),
                        tr("Czytaj spokojnie i oszczędnie – nie wypuszczaj powietrza między słowami.", "Read calmly and economically – don’t let air out between words."), Tone.GOOD)
                    val unclear = ev.words.take(reached).count {
                        it.status == SentenceMatcher.WordStatus.UNCLEAR || it.status == SentenceMatcher.WordStatus.WRONG
                    }
                    if (unclear > 0) o.card(tr("Niewyraźne słowa", "Unclear words"), "$unclear",
                        tr("Pod koniec oddechu słowa często stają się niewyraźne – lepiej skończyć wcześniej, ale wyraźnie.", "At the end of a breath words often become unclear – better to stop earlier but clearly."),
                        Tone.WARN)
                    o.colored = breathWordsSegs(reached, ev.words)
                }
                o.values = mapOf("count" to reached.toDouble(), "duration" to dur)
                o.detail = if (reached > 0) tr("do „${list[reached - 1]}”", "to “${list[reached - 1]}”") else ""
            }
            Exercise.TREMOR -> {
                val t = VoiceAnalysis.tremor(raw) ?: return null
                o.headline = tremorLabel(t.level)
                o.headlineTone = when (t.level) { 0 -> Tone.GOOD; 1 -> Tone.WARN; else -> Tone.BAD }
                o.card(tr("Drżenie tonu", "Pitch tremor"), "±%.2f%%".format(t.f0ModPct) + (t.f0FreqHz?.let { " (%.1f Hz)".format(it) } ?: ""),
                    when {
                        t.f0ModPct >= 1.2 && t.f0Prominence >= 3 -> tr("Wysokość głosu wyraźnie faluje w regularnym rytmie.", "Your pitch clearly wavers in a regular rhythm.")
                        t.f0ModPct >= 0.7 && t.f0Prominence >= 2.5 -> tr("Lekkie, regularne falowanie wysokości.", "Slight, regular pitch wavering.")
                        else -> tr("Wysokość stabilna.", "Stable pitch.")
                    }, if (t.f0ModPct >= 0.7 && t.f0Prominence >= 2.5) Tone.WARN else Tone.GOOD)
                o.card(tr("Drżenie głośności", "Loudness tremor"), "±%.1f%%".format(t.ampModPct) + (t.ampFreqHz?.let { " (%.1f Hz)".format(it) } ?: ""),
                    when {
                        t.ampModPct >= 10 && t.ampProminence >= 3 -> tr("Głośność wyraźnie faluje w regularnym rytmie.", "Loudness clearly wavers in a regular rhythm.")
                        t.ampModPct >= 6 && t.ampProminence >= 2.5 -> tr("Lekkie, regularne falowanie głośności.", "Slight, regular loudness wavering.")
                        else -> tr("Głośność stabilna.", "Stable loudness.")
                    }, if (t.ampModPct >= 6 && t.ampProminence >= 2.5) Tone.WARN else Tone.GOOD)
                if (t.level > 0) t.freqHz?.let { f ->
                    o.card(tr("Rytm drżenia", "Tremor rate"), tr("%.1f razy na sekundę", "%.1f times per second").format(f),
                        tr("Tyle razy na sekundę głos „faluje”. Warto obserwować, czy to się zmienia w kolejnych pomiarach.", "This is how many times per second your voice “wavers”. Worth watching whether it changes across measurements."), Tone.TEXT)
                }
                t.jitterPct?.let { j ->
                    o.card(tr("Jitter (nieregularność drgań)", "Jitter (vibration irregularity)"), "%.2f%%".format(j),
                        if (j > 1.5) tr("Drgania fałdów głosowych są nieregularne – głos może brzmieć szorstko.", "Vocal fold vibrations are irregular – the voice may sound rough.") else tr("Drgania regularne.", "Regular vibrations."),
                        if (j > 1.5) Tone.WARN else Tone.GOOD)
                }
                t.shimmerPct?.let { sh ->
                    o.card(tr("Shimmer (zmienność siły drgań)", "Shimmer (vibration strength variation)"), "%.1f%%".format(sh),
                        if (sh > 6) tr("Siła kolejnych drgań mocno się zmienia – głos może brzmieć chrapliwie.", "The strength of successive vibrations varies a lot – the voice may sound hoarse.") else tr("Siła drgań równa.", "Even vibration strength."),
                        if (sh > 6) Tone.WARN else Tone.GOOD)
                }
                o.card(tr("Pomiar", "Measurement"), tr("%.1f s stabilnego „aaa”, ton %d Hz", "%.1f s of steady “aaa”, pitch %d Hz").format(t.durationSec, t.meanHz.roundToInt()),
                    tr("Wynik orientacyjny (mikrofon telefonu) – nie jest diagnozą. Najlepiej mierzyć zawsze w tych samych warunkach i porównywać wykresy w „Postępach”.", "An approximate result (phone microphone) – not a diagnosis. It is best to always measure in the same conditions and compare the charts in “Progress”."),
                    Tone.SECONDARY)
                o.chart = t.contour
                o.chartTitle = tr("Wysokość głosu w czasie (falowanie = drżenie):", "Voice pitch over time (wavering = tremor):")
                o.chartUnit = "Hz"
                o.values = mapOf("tremorF0" to t.f0ModPct, "tremorAmp" to t.ampModPct, "tremorHz" to t.freqHz,
                    "jitter" to t.jitterPct, "shimmer" to t.shimmerPct, "pitch" to t.meanHz, "level" to t.level.toDouble())
                o.detail = tremorLabel(t.level)
            }
            Exercise.FATIGUE -> {
                val f = VoiceAnalysis.fatigue(raw) ?: return null
                val hyp = VoskEngine.recognizeFree(pcm)
                val upTo = VoiceAnalysis.countedUpTo(VoiceAnalysis.numbers(hyp.words))
                val drop = f.startDb - f.endDb
                val pitchCh = if (f.startHz != null && f.endHz != null) VoiceAnalysis.semitones(f.endHz, f.startHz) else null
                val prev = SpontaneousHistory.load(app).filter { it.task == "FATIGUE" }.lastOrNull()?.value("drop")
                o.headline = if (drop > 6) tr("Głos słabnie o %.0f dB", "Your voice fades by %.0f dB").format(drop) else tr("Głos równy do końca", "Voice steady to the end")
                o.headlineTone = if (drop > 6) Tone.WARN else Tone.GOOD
                o.card(tr("Głośność: początek → koniec", "Loudness: start → end"), "${f.startDb.roundToInt()} → ${f.endDb.roundToInt()} dB",
                    when {
                        drop > 6 -> tr("Wyraźny spadek pod koniec – głos się męczy. Rób przerwy i bierz oddech częściej.", "A clear drop at the end – your voice is getting tired. Take breaks and breathe more often.")
                        drop > 3 -> tr("Lekki spadek głośności pod koniec.", "A slight loudness drop at the end.")
                        else -> tr("Głośność utrzymana do końca.", "Loudness held to the end.")
                    }, if (drop > 3) Tone.WARN else Tone.GOOD)
                pitchCh?.let {
                    o.card(tr("Wysokość głosu: początek → koniec", "Voice pitch: start → end"), tr("%+.1f półtonu", "%+.1f semitones").format(it),
                        if (abs(it) > 2) tr("Wysokość głosu wyraźnie się zmieniła pod koniec.", "Your voice pitch clearly changed at the end.") else tr("Wysokość stabilna.", "Stable pitch."),
                        if (abs(it) > 2) Tone.WARN else Tone.GOOD)
                }
                o.card(tr("Doliczono do", "Counted to"), if (upTo > 0) "$upTo" else "—",
                    if (upTo in 1..44) tr("Część liczb była niewyraźna lub nie dokończono do 50.", "Some numbers were unclear or you did not reach 50.") else "", Tone.TEXT)
                prev?.let { p -> o.card(tr("Poprzedni test", "Previous test"), tr("spadek %.0f dB", "drop %.0f dB").format(p),
                    tr("Zrób test rano i wieczorem – zobaczysz, czy głos męczy się w ciągu dnia.", "Do the test in the morning and evening – you’ll see whether your voice tires during the day."), Tone.SECONDARY) }
                o.chart = f.segments
                o.values = mapOf("drop" to drop, "pitchChange" to pitchCh, "count" to upTo.toDouble(), "loudness" to f.startDb)
                o.detail = tr("spadek %.0f dB", "drop %.0f dB").format(drop)
            }
            Exercise.NOISE -> {
                val n = c.noiseDb ?: return null
                val speech = c.liveDb.drop(100).filter { it > n + 4 }
                if (speech.size < 50) return null
                val corrected = speech.map { 10 * kotlin.math.log10(Math.pow(10.0, it / 10) - Math.pow(10.0, n / 10)) }
                val mean = corrected.average()
                val inZone = 100.0 * corrected.count { abs(it - c.zone) <= 6 } / corrected.size
                val below = 100.0 * corrected.count { it < c.zone - 6 } / corrected.size
                val snr = mean - n
                val quiet = SpontaneousHistory.load(app).filter { it.task == "ZONE" }.lastOrNull()?.value("loudness")
                o.headline = tr("W zielonej strefie: ${inZone.roundToInt()}% czasu", "In the green zone: ${inZone.roundToInt()}% of the time")
                o.headlineTone = if (inZone >= 70) Tone.GOOD else if (inZone >= 40) Tone.WARN else Tone.BAD
                o.card(tr("Przewaga głosu nad szumem", "Voice above noise"), "%+.0f dB".format(snr),
                    when {
                        snr >= 10 -> tr("Głos wyraźnie ponad gwarem – łatwo Cię zrozumieć.", "Your voice is clearly above the noise – easy to understand.")
                        snr >= 5 -> tr("Słychać Cię, ale w głośniejszym miejscu będzie trudniej.", "You can be heard, but in a louder place it will be harder.")
                        else -> tr("Głos ginie w szumie – mów mocniej, z oddechu, bez krzyku.", "Your voice gets lost in the noise – speak more strongly, from the breath, without shouting.")
                    }, if (snr >= 10) Tone.GOOD else Tone.WARN)
                o.card(tr("Twój głos (bez szumu)", "Your voice (without noise)"), tr("${mean.roundToInt()} dB (strefa ${c.zone.roundToInt()} ± 6)", "${mean.roundToInt()} dB (zone ${c.zone.roundToInt()} ± 6)"),
                    if (below > 25) tr("Często poniżej strefy (${below.roundToInt()}% czasu).", "Often below the zone (${below.roundToInt()}% of the time).") else tr("Dobrze trzymana głośność.", "Loudness well maintained."),
                    if (below > 25) Tone.WARN else Tone.GOOD)
                quiet?.let { q ->
                    val d = mean - q
                    o.card(tr("W porównaniu z ciszą", "Compared with silence"), "%+.0f dB".format(d),
                        if (d >= 2) tr("W hałasie mówisz głośniej niż w ciszy – tak właśnie powinno być.", "In noise you speak louder than in silence – that is exactly how it should be.") else tr("W hałasie mówisz tak samo jak w ciszy (lub ciszej) – spróbuj świadomie dodać głosu.", "In noise you speak the same as in silence (or quieter) – try to consciously add voice."),
                        if (d >= 2) Tone.GOOD else Tone.WARN)
                }
                val lvIdx = VoiceContent.NOISE_LEVELS.indexOfFirst { abs(it.second - c.noiseLevel) < 0.005 }
                val lvName = VoiceContent.NOISE_LEVELS.getOrNull(lvIdx)?.first ?: ""
                o.card(tr("Szum tła", "Background noise"), "${n.roundToInt()} dB – poziom $lvName (${VoiceContent.NOISES.firstOrNull { it.key == c.noiseType }?.label ?: ""})",
                    when {
                        snr >= 12 && inZone >= 70 && lvIdx in 0 until VoiceContent.NOISE_LEVELS.size - 1 ->
                            tr("Świetnie Ci idzie – następnym razem spróbuj poziomu „${VoiceContent.NOISE_LEVELS[lvIdx + 1].first}”.", "You are doing great – next time try level “${VoiceContent.NOISE_LEVELS[lvIdx + 1].first}”.")
                        snr < 5 && lvIdx > 0 ->
                            tr("Na tym poziomie jest trudno – wróć do poziomu „${VoiceContent.NOISE_LEVELS[lvIdx - 1].first}” i podnoś stopniowo.", "This level is hard – go back to level “${VoiceContent.NOISE_LEVELS[lvIdx - 1].first}” and raise it gradually.")
                        snr < 5 -> tr("Jeśli nadal trudno, ścisz telefon przyciskiem głośności – liczy się różnica między Tobą a szumem.", "If it is still hard, turn the phone volume down – what counts is the difference between you and the noise.")
                        else -> tr("Zostań na tym poziomie, aż będzie łatwo.", "Stay at this level until it gets easy.")
                    }, Tone.SECONDARY)
                o.values = mapOf("inZone" to inZone, "loudness" to mean, "snr" to snr, "noise" to n)
                o.detail = c.reading.first
            }
            Exercise.WALK -> {
                if (c.walkTakes.size < 2) return null
                val ms = c.walkTakes.map { (tPcm, tRaw) ->
                    val hyp = VoskEngine.recognizeFree(tPcm)
                    SpeechMetrics.compute(tRaw, words(hyp))
                }
                val (sit, walk) = ms[0] to ms[1]
                val loudD = if (sit.loudnessDb != null && walk.loudnessDb != null) walk.loudnessDb - sit.loudnessDb else null
                val rateD = if (sit.speechRate > 0) 100 * (walk.speechRate - sit.speechRate) / sit.speechRate else null
                val moving = c.walkMotion.getOrNull(1) ?: 0.0
                o.headline = when {
                    loudD == null -> tr("Porównanie: siedząc i idąc", "Comparison: sitting and walking")
                    loudD <= -3 -> tr("W ruchu głos cichnie o ${(-loudD).roundToInt()} dB", "When moving, your voice gets quieter by ${(-loudD).roundToInt()} dB")
                    else -> tr("W ruchu głos się utrzymał", "Your voice held up while moving")
                }
                o.headlineTone = if (loudD != null && loudD <= -3) Tone.WARN else Tone.GOOD
                if (moving < 0.5) o.card(tr("Ruch", "Movement"), tr("nie wykryto chodu", "no walking detected"),
                    tr("Telefon prawie się nie poruszał w 2. próbie – czy na pewno szedłeś? Wynik może nie pokazywać różnicy.", "The phone hardly moved in the 2nd try – were you really walking? The result may not show the difference."), Tone.WARN)
                loudD?.let { o.card(tr("Głośność", "Loudness"), "${sit.loudnessDb!!.roundToInt()} → ${walk.loudnessDb!!.roundToInt()} dB",
                    if (it <= -3) tr("Gdy uwagę zajmuje chodzenie, głos słabnie. Ćwicz: idź i mów „za dwóch”.", "When walking takes your attention, your voice weakens. Practise: walk and speak “for two”.") else tr("Głośność bez zmian – świetnie.", "Loudness unchanged – great."),
                    if (it <= -3) Tone.WARN else Tone.GOOD) }
                rateD?.let { o.card(tr("Tempo mowy", "Speech pace"), "%.1f → %.1f syl/s".format(sit.speechRate, walk.speechRate),
                    when {
                        it > 15 -> tr("W ruchu mówisz szybciej – zwolnij, rób pauzy.", "When moving you speak faster – slow down, make pauses.")
                        it < -15 -> tr("W ruchu mówisz wolniej i z większymi przerwami – to normalne, gdy uwaga się dzieli.", "When moving you speak more slowly with longer pauses – that is normal when attention is divided.")
                        else -> tr("Tempo podobne.", "Similar pace.")
                    }, if (abs(it) > 15) Tone.WARN else Tone.GOOD) }
                o.card(tr("Przerwy na minutę", "Pauses per minute"), "%.0f → %.0f".format(sit.pausesPerMinute, walk.pausesPerMinute), "", Tone.TEXT)
                if (sit.clarityPct != null && walk.clarityPct != null) o.card(tr("Wyraźne słowa", "Clear words"), "${sit.clarityPct}% → ${walk.clarityPct}%",
                    if (walk.clarityPct < sit.clarityPct - 10) tr("W ruchu mowa jest mniej wyraźna.", "Speech is less clear when moving.") else "", 
                    if (walk.clarityPct < sit.clarityPct - 10) Tone.WARN else Tone.GOOD)
                o.card(tr("Słowa", "Words"), "${sit.wordCount} → ${walk.wordCount}", tr("Liczba słów w 30 sekund.", "Number of words in 30 seconds."), Tone.SECONDARY)
                o.values = mapOf("loudDiff" to loudD, "rateDiff" to rateD, "loudWalk" to walk.loudnessDb,
                    "clarityWalk" to walk.clarityPct?.toDouble(), "motion" to moving)
                o.detail = ""
            }
            Exercise.MELODIC -> {
                val pat = c.melodic
                val pitches = VoiceAnalysis.syllablePitches(raw, pat.size) ?: return null
                if (pitches.size < pat.size / 2) return null
                val st = pitches.map { it?.let { hz -> VoiceAnalysis.semitones(hz) } }
                val hi = pat.indices.filter { pat[it].second && it < st.size && st[it] != null }.map { st[it]!! }
                val lo = pat.indices.filter { !pat[it].second && it < st.size && st[it] != null }.map { st[it]!! }
                if (hi.isEmpty() || lo.isEmpty()) return null
                val diff = hi.average() - lo.average()
                val mid = (hi.average() + lo.average()) / 2
                val marks = pat.indices.map { i ->
                    val v = st.getOrNull(i)
                    when {
                        v == null -> null
                        diff < 1.0 -> !pat[i].second
                        else -> (v > mid) == pat[i].second
                    }
                }
                val ok = marks.count { it == true }
                val pct = 100.0 * ok / pat.size
                o.headline = tr("Melodia zgodna w ${pct.roundToInt()}%", "Melody matched ${pct.roundToInt()}%")
                o.headlineTone = if (pct >= 80) Tone.GOOD else if (pct >= 50) Tone.WARN else Tone.BAD
                o.card(tr("Różnica dźwięków", "Note difference"), tr("%+.1f półtonu", "%+.1f semitones").format(diff),
                    when {
                        diff >= 2.5 -> tr("Wyraźne dwa dźwięki – tak trzymać.", "Two clear notes – keep it up.")
                        diff >= 1.0 -> tr("Różnica jest, ale mała – wyższe sylaby śpiewaj jeszcze wyżej.", "There is a difference, but small – sing the higher syllables even higher.")
                        else -> tr("Prawie jeden dźwięk – przesadź: sylaby ze strzałką wyraźnie wyżej, jak w piosence.", "Almost one note – exaggerate: syllables with the arrow clearly higher, like in a song.")
                    }, if (diff >= 2.5) Tone.GOOD else Tone.WARN)
                if (pitches.size != pat.size) o.card(tr("Sylaby", "Syllables"), tr("${pitches.size} z ${pat.size}", "${pitches.size} of ${pat.size}"),
                    tr("Nie wszystkie sylaby były osobno – pomaga wolniejsze tempo i wyraźne otwieranie ust.", "Not all syllables were separate – a slower pace and opening your mouth clearly help."), Tone.WARN)
                o.colored = pat.mapIndexed { i, (syl, high) ->
                    val m = marks.getOrNull(i)
                    Seg((if (high) "↑" else "") + syl + "  ", when (m) { true -> Tone.GOOD; false -> Tone.WARN; null -> Tone.SECONDARY }, bold = high)
                }
                o.values = mapOf("match" to pct, "step" to diff)
                o.detail = pat.joinToString("") { it.first }
            }
            Exercise.PACING -> {
                val hyp = VoskEngine.recognizeFree(pcm)
                val ev = SentenceMatcher.evaluate(c.pacingSentence, hyp.words, hyp.wordConfidences)
                val m = SpeechMetrics.compute(raw, words(hyp))
                val acc = (ev.score * 100).roundToInt()
                val taps = c.pacingTaps
                val n = SentenceMatcher.tokens(c.pacingSentence).size
                val iv = taps.zipWithNext { a, b -> (b - a) / 1000.0 }
                val cv = if (iv.size >= 2) 100 * kotlin.math.sqrt(iv.sumOf { (it - iv.average()) * (it - iv.average()) } / iv.size) / iv.average() else null
                val perMin = if (iv.isNotEmpty()) 60 / iv.average() else null
                o.headline = tr("Wyraźne słowa: $acc%", "Clear words: $acc%")
                o.headlineTone = if (acc >= 85) Tone.GOOD else if (acc >= 65) Tone.WARN else Tone.BAD
                o.card(tr("Dotknięcia", "Taps"), tr("${taps.size} z $n", "${taps.size} of $n"),
                    if (taps.size == n) tr("Każde słowo miało swoje pole.", "Each word had its own box.") else tr("Liczba dotknięć różni się od liczby słów – jedno słowo, jedno pole.", "The number of taps differs from the number of words – one word, one box."),
                    if (taps.size == n) Tone.GOOD else Tone.WARN)
                cv?.let { o.card(tr("Równość tempa", "Pace steadiness"), "${it.roundToInt()}% zmienności",
                    if (it > 35) tr("Odstępy między słowami bardzo różne – spróbuj jak metronom.", "Gaps between words vary a lot – try like a metronome.") else tr("Równe, spokojne tempo.", "Even, calm pace."),
                    if (it > 35) Tone.WARN else Tone.GOOD) }
                perMin?.let { o.card(tr("Tempo", "Pace"), tr("${it.roundToInt()} słów/min (%.1f syl/s)", "${it.roundToInt()} words/min (%.1f syl/s)").format(m.speechRate),
                    if (m.speechRate > 4.5) tr("Wciąż dość szybko – tablica ma pomóc zwolnić.", "Still quite fast – the board is meant to help you slow down.") else tr("Spokojne tempo – dobrze dla wyrazistości.", "Calm pace – good for clarity."),
                    if (m.speechRate > 4.5) Tone.WARN else Tone.GOOD) }
                o.colored = coloredText(ev.words)
                o.values = mapOf("accuracy" to acc.toDouble(), "tapCv" to cv, "rate" to m.speechRate)
                o.detail = c.pacingSentence
            }
            else -> return null
        }
        return o
    }

    fun tremorLabel(level: Int) = when (level) {
        0 -> tr("Nie widać drżenia głosu", "No voice tremor seen")
        1 -> tr("Lekkie drżenie głosu", "Slight voice tremor")
        else -> tr("Wyraźne drżenie głosu", "Clear voice tremor")
    }

    fun slowa(n: Int) = when {
        Lang.EN -> if (n == 1) "word" else "words"
        n == 1 -> "słowo"
        n % 10 in 2..4 && n % 100 !in 12..14 -> "słowa"
        else -> "słów"
    }

    /** Lista słów „na jednym oddechu”: przeczytane na zielono (niewyraźne na pomarańczowo), reszta szara. */
    fun breathWordsSegs(reached: Int, checks: List<SentenceMatcher.WordCheck>? = null): List<Seg> =
        RelaxContent.BREATH_WORDS.mapIndexed { i, w ->
            val st = checks?.getOrNull(i)?.status
            val tone = when {
                reached < 0 -> Tone.TEXT
                i >= reached -> Tone.SECONDARY
                st == SentenceMatcher.WordStatus.UNCLEAR || st == SentenceMatcher.WordStatus.WRONG ||
                    st == SentenceMatcher.WordStatus.MISSING -> Tone.WARN
                else -> Tone.GOOD
            }
            Seg(if (i < RelaxContent.BREATH_WORDS.size - 1) "$w, " else w, tone, bold = i == reached - 1)
        }

    fun words(h: VoskEngine.Hypothesis): List<SpeechMetrics.Word> = h.words.indices.mapNotNull { i ->
        val s = h.starts.getOrNull(i) ?: return@mapNotNull null
        val e = h.ends.getOrNull(i) ?: return@mapNotNull null
        SpeechMetrics.Word(h.words[i], s, e, h.wordConfidences.getOrNull(i))
    }

    fun speechCards(o: VResult, m: SpeechMetrics.Result) {
        m.clarityPct?.let {
            o.card(tr("Zrozumiałość", "Intelligibility"), "$it%", if (it >= 85) tr("Wyraźnie.", "Clear.") else tr("Część słów niewyraźna.", "Some words unclear."),
                if (it >= 85) Tone.GOOD else Tone.WARN)
        }
        m.loudnessDb?.let { db ->
            val fade = m.fadeDb?.takeIf { it >= 4 }
            o.card(tr("Głośność", "Loudness"), "${db.roundToInt()} dB",
                (if (db < -38) tr("Cicho. ", "Quiet. ") else tr("Dobra głośność. ", "Good loudness. ")) + (fade?.let { tr("Pod koniec ciszej o ${it.roundToInt()} dB.", "Quieter by ${it.roundToInt()} dB at the end.") } ?: tr("Równo do końca.", "Steady to the end.")),
                if (db < -38 || fade != null) Tone.WARN else Tone.GOOD)
        }
        o.card(tr("Tempo", "Pace"), "%.1f syl/s".format(m.speechRate),
            if (m.speechRate > 5) tr("Szybko – zwolnij.", "Fast – slow down.") else if (m.speechRate < 2.5) tr("Wolno.", "Slow.") else tr("Dobre tempo.", "Good pace."),
            if (m.speechRate in 2.5..5.0) Tone.GOOD else Tone.WARN)
        if (m.verbalFillers.isNotEmpty()) {
            val total = m.verbalFillers.values.sum()
            o.card(tr("Protezy językowe", "Filler words"), "$total",
                m.verbalFillers.entries.joinToString(", ") { "“${it.key}” ×${it.value}" } + tr(". Spróbuj zastąpić je pauzą.", ". Try replacing them with a pause."),
                if (total >= 3) Tone.WARN else Tone.GOOD)
        }
        m.pitchRangeSt?.let {
            o.card(tr("Melodia", "Melody"), tr("%.1f półtonu", "%.1f semitones").format(it), if (it < 3) tr("Monotonnie – więcej melodii.", "Monotone – more melody.") else tr("Żywa melodia.", "Lively melody."),
                if (it < 3) Tone.WARN else Tone.GOOD)
        }
    }

    /** Tekst wzorcowy pokolorowany według oceny każdego słowa. */
    fun coloredText(checks: List<SentenceMatcher.WordCheck>): List<Seg> = checks.mapIndexed { k, c ->
        val tone = when (c.status) {
            WordStatus.OK -> Tone.GOOD
            WordStatus.UNCLEAR -> Tone.WARN
            WordStatus.WRONG, WordStatus.MISSING -> Tone.BAD
            WordStatus.SKIPPED -> Tone.SECONDARY
        }
        Seg(if (k < checks.size - 1) c.word + " " else c.word, tone, underline = c.status != WordStatus.OK)
    }

}
