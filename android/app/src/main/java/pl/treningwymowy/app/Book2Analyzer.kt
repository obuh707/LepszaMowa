package pl.treningwymowy.app

import pl.treningwymowy.app.SentenceMatcher.WordStatus
import pl.treningwymowy.app.VoiceContent.Exercise
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.roundToInt

/** Ocena ćwiczeń z [Book2Voice] – wspólna dla telefonu i komputera. */
object Book2Analyzer {

    private const val FRAME = 0.01
    private const val RATE = 16000

    private fun st(hz: Double, ref: Double) = 12 * ln(hz / ref) / ln(2.0)
    private fun med(l: List<Double>) = l.sorted()[l.size / 2]

    fun analyze(b: Book2Snap, pcm: ByteArray, raw: ShortArray, o: VResult): VResult? {
        when (b.ex) {
            Exercise.SCORE -> score(b, raw, o) ?: return null
            Exercise.EMO_LEVELS -> emoLevels(b, raw, o) ?: return null
            Exercise.SMILE -> smile(b, raw, o) ?: return null
            Exercise.STRESS_RULES -> stressRules(b, raw, o) ?: return null
            Exercise.PITFALLS -> pitfalls(b, pcm, o)
            Exercise.ZOO -> zoo(b, raw, o) ?: return null
            else -> return null
        }
        return o
    }

    // ------------------------------------------------------------------ pomiary wspólne

    /** Głośność mowy (dB): średnia z głośnych ramek. */
    fun loudness(raw: ShortArray): Double? {
        val en = ProsodyAnalyzer.energyTrack(raw)
        if (en.isEmpty()) return null
        val max = en.max()
        return en.filter { it > max - 25 }.takeIf { it.size >= 10 }?.average()
    }

    /** Rozpiętość tonu (10.–90. percentyl) w półtonach i mediana tonu (Hz). */
    fun pitchStats(raw: ShortArray): Pair<Double?, Double?> {
        val hz = ProsodyAnalyzer.pitchTrack(raw).filter { it > 0 }.sorted()
        if (hz.size < 10) return null to hz.takeIf { it.size >= 3 }?.let { it[it.size / 2] }
        return st(hz[hz.size * 9 / 10], hz[hz.size / 10]) to hz[hz.size / 2]
    }

    /** Tempo: sylaby (szczyty głośności) na sekundę mówienia (bez przerw). */
    fun syllableRate(raw: ShortArray): Double? {
        val pk = BookAnalyzer.peaks(raw, 4.0)?.first ?: return null
        val speech = VoiceAnalysis.parts(raw, 0, minGap = 15)?.sumOf { it.durationSec } ?: return null
        return if (speech > 0.5 && pk.size >= 3) pk.size / speech else null
    }

    /**
     * Jasność barwy (dB): stosunek energii sygnału zróżnicowanego (wysokie częstotliwości) do energii sygnału
     * w ramkach dźwięcznych. Uśmiech podnosi formanty – barwa robi się jaśniejsza, a ta wartość rośnie.
     */
    fun brightness(raw: ShortArray): Double? {
        val f0 = ProsodyAnalyzer.pitchTrack(raw)
        val en = ProsodyAnalyzer.energyTrack(raw)
        if (en.isEmpty()) return null
        val max = en.max()
        val vals = ArrayList<Double>()
        val win = 320
        for (f in f0.indices) {
            if (f0[f] <= 0 || f >= en.size || en[f] < max - 20) continue
            val off = f * 160
            if (off + win >= raw.size) break
            var e = 0.0; var d = 0.0
            for (i in off + 1 until off + win) {
                val v = raw[i].toDouble(); val dv = v - raw[i - 1]
                e += v * v; d += dv * dv
            }
            if (e > 0) vals += 10 * log10(d / e + 1e-12)
        }
        return vals.takeIf { it.size >= 15 }?.let { med(it) }
    }

    // ------------------------------------------------------------------ partytura tekstu

    private fun score(b: Book2Snap, raw: ShortArray, o: VResult): Unit? {
        val words = Book2Content.scoreWords(b.scoreText)
        if (words.isEmpty()) return null
        val parts = VoiceAnalysis.parts(raw, 0, minGap = 13) ?: return null
        val pk = BookAnalyzer.peaks(raw, 4.0)?.first ?: return null
        val syl = words.map { BookContent.syllableCount(it).coerceAtLeast(1) }
        val cum = syl.runningFold(0) { a, x -> a + x }.drop(1)          // sylaby do końca słowa i (włącznie)
        val total = cum.last().toDouble()
        val scale = if (pk.isNotEmpty()) total / pk.size else 1.0
        // przerwy: między kolejnymi częściami nagrania
        val pauses = (0 until parts.size - 1).map { k ->
            val t = parts[k].startSec + parts[k].durationSec
            val gap = parts[k + 1].startSec - t
            val before = pk.count { it * FRAME < t + gap / 2 } * scale
            val word = cum.indices.minByOrNull { abs(cum[it] - before) } ?: 0
            Triple(word, gap, abs(cum[word] - before))
        }.filter { it.first < words.size - 1 }
        val marks = b.scoreMarks
        val hit = HashSet<Int>()
        val extra = ArrayList<Int>()
        for ((w, _, dist) in pauses) {
            val near = marks.filter { m -> abs(cum[m] - cum[w]) <= maxOf(2.0, 0.08 * total) && m !in hit }.minByOrNull { abs(it - w) }
            if (near != null && dist <= maxOf(3.0, 0.1 * total)) hit += near else extra += w
        }
        val missed = marks.filter { it !in hit }.sorted()
        val denom = (marks.size + extra.size).coerceAtLeast(1)
        val pct = 100.0 * hit.size / denom
        o.headline = when {
            marks.isEmpty() && extra.isEmpty() -> "Bez pauz – zgodnie z planem"
            missed.isEmpty() && extra.isEmpty() -> "✅ Pauzy dokładnie według partytury"
            else -> "Pauzy według planu: ${hit.size} z ${marks.size}"
        }
        o.headlineTone = if (pct >= 80) Tone.GOOD else if (pct >= 50) Tone.WARN else Tone.BAD
        fun w(i: Int) = "„${words[i].trimEnd('.', ',', ';', ':', '!', '?', '–')}”"
        if (missed.isNotEmpty()) o.card("Bez pauzy", missed.size.toString(), "Nie słyszę zatrzymania po: " + missed.joinToString(", ") { w(it) } +
            ". Zatrzymaj się na chwilę – słuchacz potrzebuje kropki.", Tone.WARN)
        if (extra.isNotEmpty()) o.card("Pauzy spoza planu", extra.size.toString(), "Dodatkowe zatrzymanie mniej więcej po: " +
            extra.distinct().joinToString(", ") { w(it) } + ". Jeśli brakowało powietrza – zaznacz tam oddech w partyturze.", Tone.WARN)
        if (missed.isEmpty() && extra.isEmpty() && marks.isNotEmpty())
            o.card("Plan wykonany", "✅", "Pauzy tam, gdzie kreski. Tak przygotowuje się wystąpienie: najpierw plan oddechów, potem mówienie.", Tone.GOOD)
        val gaps = pauses.map { it.second }
        if (gaps.isNotEmpty()) o.card("Długość pauz", "%.1f s".format(gaps.average()),
            if (gaps.average() < 0.35) "Pauzy bardzo krótkie – pozwól sobie na pełną sekundę przy kropce." else "Pauzy czytelne.",
            if (gaps.average() < 0.35) Tone.WARN else Tone.GOOD)
        o.card("Wskazówka", "", "Pauza przed ważnym słowem i po nim przyciąga uwagę. Oddech bierz w pauzach – wtedy nikt go nie słyszy.", Tone.TEXT)
        o.values = mapOf("hit" to pct, "extra" to extra.size.toDouble())
        o.detail = "${hit.size}/${marks.size} pauz, dodatkowe ${extra.size}"
        return Unit
    }

    // ------------------------------------------------------------------ stopniowanie emocji

    private fun emoLevels(b: Book2Snap, raw: ShortArray, o: VResult): Unit? {
        val loud = loudness(raw) ?: return null
        val (range, _) = pitchStats(raw)
        val rate = syllableRate(raw)
        val role = b.emoRole
        val level = Book2Content.LEVELS[b.emoStage]
        o.values = mapOf("stage" to b.emoStage.toDouble(), "loud" to loud, "range" to range, "rate" to rate)
        val fmt = { l: Double?, r: Double?, t: Double? ->
            listOfNotNull(l?.let { "%.0f dB".format(it) }, r?.let { "%.1f półt.".format(it) }, t?.let { "%.1f syl/s".format(it) }).joinToString(" · ")
        }
        if (b.emoStage == 0) {
            o.headline = "Odczyt neutralny zapisany"
            o.headlineTone = Tone.GOOD
            o.card("Twój punkt odniesienia", fmt(loud, range, rate), "Teraz rola „${role.label}” – lekko. Przejdź dalej i nagraj kolejny poziom.", Tone.TEXT)
            o.detail = "${role.label}: neutralnie"
            return Unit
        }
        val all = b.emoMeasures + Triple(loud, range, rate)
        val prev = all[all.size - 2]
        val base = all.first()
        // zmiana w oczekiwanym kierunku względem poprzedniego poziomu
        fun step(dir: Int, a: Double?, c: Double?, tol: Double): Boolean? =
            if (dir == 0 || a == null || c == null) null else if (dir > 0) c - a >= tol else a - c >= tol
        val checks = listOf(
            Triple("Głośność", step(role.loud, prev.first, loud, 1.0), "dB"),
            Triple("Melodia", step(role.range, prev.second, range, 0.5), "półt."),
            Triple("Tempo", step(role.rate, prev.third, rate, 0.2), "syl/s")
        ).filter { it.second != null }
        val ok = checks.count { it.second == true }
        o.headline = "${role.icon} ${role.label} – $level: " + if (checks.isNotEmpty() && ok == checks.size) "✅ mocniej niż poprzednio" else "zmiana: $ok z ${checks.size}"
        o.headlineTone = if (checks.isEmpty() || ok == checks.size) Tone.GOOD else if (ok > 0) Tone.WARN else Tone.BAD
        o.card("Teraz", fmt(loud, range, rate), "Neutralnie było: " + fmt(base.first, base.second, base.third) + ".", Tone.TEXT)
        for ((name, good, _) in checks) {
            val dir = when (name) { "Głośność" -> role.loud; "Melodia" -> role.range; else -> role.rate }
            o.card(name, if (good == true) "✅" else "➖", if (good == true) (if (dir > 0) "Wyraźnie więcej niż na poprzednim poziomie." else "Wyraźnie mniej niż na poprzednim poziomie.")
                else (if (dir > 0) "Prawie bez zmiany – dodaj więcej." else "Prawie bez zmiany – jeszcze bardziej w dół."), if (good == true) Tone.GOOD else Tone.WARN)
        }
        if (b.emoStage >= 3) {
            // podsumowanie wszystkich poziomów
            var good = 0; var n = 0
            for (k in 1 until all.size) {
                listOf(Triple(role.loud, all[k - 1].first to all[k].first, 1.0), Triple(role.range, all[k - 1].second to all[k].second, 0.5),
                    Triple(role.rate, all[k - 1].third to all[k].third, 0.2)).forEach { (d, pair, tol) ->
                    step(d, pair.first, pair.second, tol)?.let { n++; if (it) good++ }
                }
            }
            val pct = if (n > 0) 100.0 * good / n else null
            o.card("Cała skala", pct?.let { "${it.roundToInt()}%" } ?: "—",
                "Kolejne poziomy: " + all.mapIndexed { i, m -> "${i}: " + fmt(m.first, m.second, m.third) }.joinToString("; ") +
                    ". Dobra skala emocji to płynne przejście od lekkiego do skrajnego – jak gałka głośności.", if ((pct ?: 0.0) >= 70) Tone.GOOD else Tone.WARN)
            o.values = o.values + mapOf("levels" to pct)
            o.detail = "${role.label}: skala ${pct?.roundToInt() ?: 0}%"
        } else {
            o.card("Dalej", "", "Kolejne nagranie – poziom „${Book2Content.LEVELS[b.emoStage + 1]}”.", Tone.TEXT)
            o.detail = "${role.label}: $level"
        }
        return Unit
    }

    // ------------------------------------------------------------------ uśmiech w głosie

    private fun smile(b: Book2Snap, raw: ShortArray, o: VResult): Unit? {
        val bright = brightness(raw)
        val (_, f0) = pitchStats(raw)
        if (bright == null && f0 == null) return null
        o.values = mapOf("stage" to b.smileStage.toDouble(), "bright" to bright, "f0" to f0)
        if (b.smileStage == 0) {
            o.headline = "Nagranie bez uśmiechu zapisane"
            o.headlineTone = Tone.GOOD
            o.card("Dalej", "", "Kolejne nagranie: to samo zdanie ze szczerym uśmiechem.", Tone.TEXT)
            o.detail = "bez uśmiechu"
            return Unit
        }
        val first = b.smileFirst
        val dB = if (bright != null && first?.first != null) bright - first.first!! else null
        val dSt = if (f0 != null && first?.second != null) st(f0, first.second!!) else null
        val heard = (dB ?: 0.0) >= 1.0 || (dSt ?: 0.0) >= 0.8
        o.headline = if (heard) "✅ Uśmiech słychać w głosie" else "Uśmiechu prawie nie słychać"
        o.headlineTone = if (heard) Tone.GOOD else Tone.WARN
        dB?.let { o.card("Jasność barwy", "%+.1f dB".format(it), if (it >= 1.0) "Głos jaśniejszy – uśmiech zmienił kształt ust i rezonans." else
            "Barwa prawie bez zmiany. Uśmiechnij się szerzej – kąciki ust w górę, także oczami.", if (it >= 1.0) Tone.GOOD else Tone.WARN) }
        dSt?.let { o.card("Wysokość głosu", "%+.1f półt.".format(it), if (it >= 0.8) "Z uśmiechem mówisz trochę wyżej i cieplej." else
            "Ton podobny – to nic złego, ważniejsza jest barwa.", Tone.TEXT) }
        o.card("Po co to", "", "Przez telefon i w internecie słuchacz nie widzi twarzy, ale uśmiech słyszy: ociepla głos. Brak uśmiechu – głos chłodnieje.", Tone.TEXT)
        o.values = o.values + mapOf("smileDb" to dB, "hit" to if (heard) 100.0 else 0.0)
        o.detail = "uśmiech: " + (dB?.let { "%+.1f dB".format(it) } ?: "—")
        return Unit
    }

    // ------------------------------------------------------------------ akcent w trudnych wyrazach

    private fun stressRules(b: Book2Snap, raw: ShortArray, o: VResult): Unit? {
        val items = b.stressWords
        if (items.isEmpty()) return null
        val parts = VoiceAnalysis.parts(raw, items.size, minGap = 15) ?: return null
        val f0All = ProsodyAnalyzer.pitchTrack(raw)
        val enAll = ProsodyAnalyzer.energyTrack(raw)
        var hits = 0
        for ((i, w) in items.withIndex()) {
            val p = parts[i]
            val off = (p.startSec / FRAME).toInt()
            val a = ((p.startSec - 0.05) * RATE).toInt().coerceIn(0, raw.size)
            val z = ((p.startSec + p.durationSec + 0.05) * RATE).toInt().coerceIn(a, raw.size)
            val n = w.syllables.size
            // sylaby w szybkiej mowie zlewają się – coraz płytsza dolina, aż znajdziemy wszystkie
            val seg = raw.copyOfRange(a, z)
            val pk = listOf(3.0, 2.0, 1.2).asSequence().map { v ->
                BookAnalyzer.peaks(seg, v)?.first?.map { it + off - 5 }?.filter { it in enAll.indices } ?: emptyList()
            }.firstOrNull { it.size >= n } ?: emptyList()
            if (pk.size < n) {
                o.card(w.shown(), "➖", "Nie słyszę wszystkich ${n} sylab – mów wyraźnie, sylaby trochę oddzielnie.", Tone.WARN)
                continue
            }
            val sy = pk.sortedByDescending { enAll[it] }.take(n).sorted()
            fun db(f: Int) = (maxOf(0, f - 3)..minOf(enAll.size - 1, f + 3)).maxOf { enAll[it] }
            fun hz(f: Int) = (maxOf(0, f - 6)..minOf(f0All.size - 1, f + 6)).mapNotNull { f0All[it].takeIf { h -> h > 0 } }.takeIf { it.size >= 3 }?.let { med(it) }
            val ref = sy.mapNotNull { hz(it) }.takeIf { it.isNotEmpty() }?.let { med(it) }
            val prom = sy.map { f -> db(f) + 0.7 * (if (ref != null) hz(f)?.let { st(it, ref) } ?: 0.0 else 0.0) }
            val heard = prom.indices.maxByOrNull { prom[it] } ?: 0
            val sorted = prom.sortedDescending()
            val clear = sorted.size < 2 || sorted[0] - sorted[1] >= 1.0
            val ok = heard == w.stressed && clear
            if (ok) hits++
            o.card(w.shown(), if (ok) "✅" else "➖", when {
                ok -> "Akcent na właściwej sylabie. Zasada: ${w.rule}."
                heard == w.stressed -> "Sylaby prawie równe – podbij mocniej „${w.syllables[w.stressed].uppercase()}”."
                else -> "Najmocniej zabrzmiało „${w.syllables[heard]}”, a akcent pada na „${w.syllables[w.stressed].uppercase()}” – ${w.rule}."
            }, if (ok) Tone.GOOD else Tone.WARN)
        }
        o.headline = if (hits == items.size) "✅ Akcent wszędzie na właściwej sylabie" else "Akcent trafiony: $hits z ${items.size}"
        o.headlineTone = if (hits == items.size) Tone.GOOD else Tone.WARN
        b.stressQuiz?.let { q -> o.card("Zgadywanie", "${q.roundToInt()}%", if (q >= 70) "Znasz zasady akcentu." else "Wyjątki: -yka, -ika, -liśmy, -libyśmy – akcent dalej od końca.",
            if (q >= 70) Tone.GOOD else Tone.WARN) }
        o.values = mapOf("hit" to 100.0 * hits / items.size, "quiz" to b.stressQuiz)
        o.detail = items.joinToString(" ") { it.shown() } + " → $hits/${items.size}"
        return Unit
    }

    // ------------------------------------------------------------------ pułapki wymowy

    private fun pitfalls(b: Book2Snap, pcm: ByteArray, o: VResult) {
        val words = b.pitfalls.map { it.word }
        val text = words.joinToString(" ")
        val grammar = (words + b.pitfalls.mapNotNull { it.confusion } + ExerciseLists.DEFAULT_WORDS)
            .flatMap { SentenceMatcher.tokens(it) }.map { WordMatcher.normalize(it) }.filter { it.isNotEmpty() }.distinct()
        val hyp = VoskEngine.recognize(pcm, grammar)
        val heard = hyp.words.map { WordMatcher.normalize(it) }
        val ev = SentenceMatcher.evaluate(text, hyp.words, hyp.wordConfidences) { VoskEngine.inVocabulary(it) }
        val good = ev.words.count { it.status == WordStatus.OK }
        val n = ev.words.size.coerceAtLeast(1)
        o.headline = if (good == n) "✅ Wszystkie słowa wyraźne" else "Wyraźne słowa: $good z $n"
        o.headlineTone = if (good == n) Tone.GOOD else Tone.WARN
        b.pitfallQuiz?.let { q -> o.card("Wybór poprawnej wersji", "${q.roundToInt()}%", if (q >= 80) "Znasz pułapki wymowy." else "Przejrzyj zasady przy słowach poniżej.",
            if (q >= 80) Tone.GOOD else Tone.WARN) }
        for (p in b.pitfalls) {
            val confused = p.confusion?.let { WordMatcher.normalize(it) in heard } == true
            o.card("„${p.word}”", if (confused) "jak „${p.confusion}”" else "nie: „${p.wrong}”",
                (if (confused) "Zabrzmiało jak „${p.confusion}”! " else "") + p.rule.replaceFirstChar { it.uppercase() } + ".",
                if (confused) Tone.BAD else Tone.TEXT)
        }
        o.colored = VoiceExerciseAnalyzer.coloredText(ev.words)
        o.values = mapOf("accuracy" to 100.0 * good / n, "quiz" to b.pitfallQuiz)
        o.detail = text
    }

    // ------------------------------------------------------------------ zoo głosowe

    private fun zoo(b: Book2Snap, raw: ShortArray, o: VResult): Unit? {
        val z = b.zoo
        val parts = VoiceAnalysis.parts(raw, 2, minGap = 12)
        if (parts == null || parts.size < 2) {
            o.headline = "Nie słyszę dwóch odgłosów"
            o.headlineTone = Tone.WARN
            o.card("Jak", "", "Najpierw ${z.a} („${z.aSound}”), przerwa ok. 1 s, potem ${z.b} („${z.bSound}”).", Tone.TEXT)
            o.values = mapOf("hit" to 0.0)
            o.detail = "${z.a} / ${z.b}: brak dwóch części"
            return Unit
        }
        val (pa, pb) = parts[0] to parts[1]
        val (ok, value, comment) = when (z.dim) {
            Book2Content.ZooDim.PITCH -> {
                val d = if (pa.medianHz != null && pb.medianHz != null) st(pa.medianHz, pb.medianHz) else null
                Triple(d != null && d >= 3.0, d?.let { "%+.1f półt.".format(it) } ?: "—",
                    if (d == null) "Nie słyszę tonu – odgłosy wydawaj głosem, nie szeptem." else if (d >= 3.0) "Wyraźna różnica wysokości – świetnie!"
                    else "Za mała różnica – ${z.a} wyżej (jak pisk), ${z.b} niżej (z klatki piersiowej).")
            }
            Book2Content.ZooDim.LOUD -> {
                val d = pa.db - pb.db
                Triple(d >= 5.0, "%+.0f dB".format(d), if (d >= 5.0) "Wyraźnie głośno – cicho." else "Większy kontrast: ${z.a} pełnym głosem, ${z.b} prawie szeptem.")
            }
            Book2Content.ZooDim.LENGTH -> {
                val r = if (pb.durationSec > 0.05) pa.durationSec / pb.durationSec else null
                Triple(r != null && r >= 1.8, "%.1f s / %.1f s".format(pa.durationSec, pb.durationSec),
                    if (r != null && r >= 1.8) "Długo – krótko, jak trzeba." else "${z.a} dłużej (na całym wydechu), ${z.b} krótko i sprężyście.")
            }
        }
        o.headline = if (ok) "✅ ${z.a} i ${z.b} – kontrast słychać" else "Kontrast za mały"
        o.headlineTone = if (ok) Tone.GOOD else Tone.WARN
        o.card(z.dim.label, value, comment, if (ok) Tone.GOOD else Tone.WARN)
        o.card("Po co to", "", "Zabawa w odgłosy rozluźnia i poszerza skalę głosu: wysoko – nisko, głośno – cicho. Potem łatwiej o żywą melodię w mowie.", Tone.TEXT)
        o.values = mapOf("hit" to if (ok) 100.0 else 0.0)
        o.detail = "${z.a} / ${z.b}: $value"
        return Unit
    }
}
