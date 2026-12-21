package pl.treningwymowy.app

import android.content.Context
import pl.treningwymowy.app.SentenceMatcher.WordStatus
import pl.treningwymowy.app.VoiceContent.Exercise
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Ocena ćwiczeń z [BookVoice] – wspólna dla telefonu i komputera. */
object BookAnalyzer {

    private const val FRAME = 0.01          // ramka obwiedni i tonu: 10 ms
    private const val RATE = 16000

    private fun st(hz: Double, ref: Double) = 12 * ln(hz / ref) / ln(2.0)
    private fun med(l: List<Double>) = l.sorted()[l.size / 2]
    private fun sd(l: List<Double>): Double {
        if (l.size < 2) return 0.0
        val m = l.average()
        return sqrt(l.map { (it - m) * (it - m) }.average())
    }

    /** Obwiednia głośności wygładzona (średnia z [w] ramek po obu stronach). */
    private fun smooth(en: DoubleArray, w: Int): DoubleArray = DoubleArray(en.size) { i ->
        var s = 0.0; var n = 0
        for (k in maxOf(0, i - w)..minOf(en.size - 1, i + w)) { s += en[k]; n++ }
        s / n
    }

    /**
     * Szczyty obwiedni (jądra sylab) z dolinami co najmniej [valleyDb] – wersja [VoiceAnalysis.energyPeaks]
     * z regulowaną głębokością doliny (rozziew samogłoskowy daje płytszą dolinę niż spółgłoska).
     */
    fun peaks(raw: ShortArray, valleyDb: Double = 6.0): Pair<List<Int>, DoubleArray>? {
        val en0 = ProsodyAnalyzer.energyTrack(raw)
        if (en0.size < 10) return null
        val en = smooth(en0, 1)
        val max = en.max()
        val floor = maxOf(max - 30.0, en.sorted()[en.size / 10] + 8.0)
        val out = ArrayList<Int>()
        var valley = Double.MAX_VALUE
        var cand = -1
        for (i in 1 until en.size - 1) {
            val v = en[i]
            if (cand < 0) {
                valley = minOf(valley, v)
                if (v >= floor && v >= en[i - 1] && v >= en[i + 1] && v - valley >= valleyDb) cand = i
            } else {
                if (v > en[cand]) cand = i
                if (en[cand] - v >= valleyDb) {
                    if (out.isEmpty() || cand - out.last() >= 7) out += cand
                    valley = v; cand = -1
                }
            }
        }
        if (cand >= 0 && (out.isEmpty() || cand - out.last() >= 7)) out += cand
        return out to en
    }

    private fun slice(raw: ShortArray, fromSec: Double, toSec: Double): ShortArray {
        val a = (fromSec * RATE).toInt().coerceIn(0, raw.size)
        val b = (toSec * RATE).toInt().coerceIn(a, raw.size)
        return raw.copyOfRange(a, b)
    }

    /** Odsetek dźwięcznych ramek (ton > 0) wśród głośnych – szept ma ich bardzo mało. */
    private fun voicedShare(raw: ShortArray): Double? {
        val en = ProsodyAnalyzer.energyTrack(raw)
        val f0 = ProsodyAnalyzer.pitchTrack(raw)
        if (en.isEmpty()) return null
        val max = en.max()
        val act = en.indices.filter { en[it] > max - 25 && it < f0.size }
        if (act.size < 20) return null
        return act.count { f0[it] > 0 }.toDouble() / act.size
    }

    fun analyze(app: Context, c: VoiceExerciseAnalyzer.Ctx, pcm: ByteArray, raw: ShortArray, o: VResult): VResult? {
        val b = c.book ?: return null
        when (c.ex) {
            Exercise.SEGMENTS -> segments(b, raw, o) ?: return null
            Exercise.BURSTS -> bursts(app, b, raw, o) ?: return null
            Exercise.SWELL -> swell(b, raw, o) ?: return null
            Exercise.SPIRAL -> spiral(b, raw, o) ?: return null
            Exercise.WORD_STRESS -> stress(b, raw, o) ?: return null
            Exercise.VOWEL_TALK -> vowelTalk(b, raw, o) ?: return null
            Exercise.VOWEL_PAIRS -> pairs(b, pcm, o)
            Exercise.HIATUS -> hiatus(b, raw, o) ?: return null
            Exercise.SYL_GRID -> grid(b, raw, o) ?: return null
            Exercise.VOWEL_SWAP -> swap(b, raw, o) ?: return null
            Exercise.NASALS -> nasals(b, pcm, raw, o)
            else -> return b.b2?.let { Book2Analyzer.analyze(it, pcm, raw, o) }
        }
        return o
    }

    // ------------------------------------------------------------------ syk z przerwami

    private fun segments(b: BookSnap, raw: ShortArray, o: VResult): Unit? {
        val ph = b.segPattern.phases
        val want = ph.filter { it.first }.map { it.second.toDouble() }
        val holds = ph.filter { !it.first }.map { it.second.toDouble() }
        // odcinki dźwięku: dla syku – części oddzielone ciszą ≥ 0,7 s; dla „f” – grupy fuknięć oddzielone ≥ 1,8 s
        class Seg(val start: Double, val dur: Double, val puffs: Int)
        val segs: List<Seg> = if (b.segSound == "f") {
            val (pk, _) = peaks(raw, 6.0) ?: return null
            if (pk.isEmpty()) return null
            val groups = ArrayList<MutableList<Int>>()
            for (p in pk) if (groups.isEmpty() || (p - groups.last().last()) * FRAME >= 1.8) groups += mutableListOf(p) else groups.last() += p
            groups.map { g -> Seg(g.first() * FRAME, (g.last() - g.first()) * FRAME + 0.3, g.size) }
        } else {
            val p = VoiceAnalysis.parts(raw, 0, minGap = 35) ?: return null
            p.map { Seg(it.startSec, it.durationSec, 0) }
        }
        val countOk = segs.size == want.size
        val n = minOf(segs.size, want.size)
        val segOk = (0 until n).map { i ->
            if (b.segSound == "f") abs(segs[i].puffs - want[i].toInt()) <= 1
            else abs(segs[i].dur - want[i]) <= maxOf(1.0, 0.3 * want[i])
        }
        val gaps = (0 until n - 1).map { i -> segs[i + 1].start - (segs[i].start + segs[i].dur) }
        val gapOk = gaps.mapIndexed { i, g -> holds.getOrNull(i)?.let { abs(g - it) <= maxOf(1.0, 0.4 * it) } ?: true }
        val good = segOk.count { it } + gapOk.count { it }
        val all = want.size + holds.size
        val ok = countOk && segOk.all { it } && gapOk.all { it }
        o.headline = if (ok) "✅ Rytm „dźwięk – zatrzymanie – dźwięk” trafiony" else "Trafione odcinki: $good z $all"
        o.headlineTone = if (ok) Tone.GOOD else Tone.WARN
        if (!countOk) o.card("Odcinki dźwięku", "${segs.size} / ${want.size}",
            if (segs.size < want.size) "Słyszę mniej odcinków – czy wystarczyło powietrza? Zacznij od krótszego wzoru (po 3 s)."
            else "Odcinków jest więcej – w zatrzymaniu nie wydawaj dźwięku, tylko trzymaj powietrze.", Tone.WARN)
        for (i in 0 until n) {
            val s = segs[i]
            val label = "${i + 1}. ${if (b.segSound == "f") "fuknięcia" else "„${b.segSound}”"}"
            if (b.segSound == "f") o.card(label, "${s.puffs} / ${want[i].toInt()}",
                if (segOk[i]) "Tyle fuknięć, ile trzeba – brzuch pracował przy każdym." else "Jedno „f” na sekundę – krótko i mocno.",
                if (segOk[i]) Tone.GOOD else Tone.WARN)
            else o.card(label, "%.1f s / %d s".format(s.dur, want[i].toInt()),
                if (segOk[i]) "Długość w punkt." else if (s.dur < want[i]) "Za krótko – wypuszczaj powietrze oszczędniej, cieniutkim strumieniem."
                    else "Za długo – po odliczeniu zatrzymaj syk.", if (segOk[i]) Tone.GOOD else Tone.WARN)
            gaps.getOrNull(i)?.let { g ->
                val t = holds.getOrNull(i) ?: return@let
                o.card("zatrzymanie ${i + 1}", "%.1f s / %d s".format(g, t.toInt()),
                    if (gapOk[i]) "Powietrze zatrzymane – bez nowego wdechu." else if (g < t) "Za krótkie zatrzymanie – poczekaj, aż odliczanie dojdzie do zera."
                        else "Zbyt długa przerwa – czy nie był to nowy wdech?", if (gapOk[i]) Tone.GOOD else Tone.WARN)
            }
        }
        o.values = mapOf("ok" to if (ok) 100.0 else 0.0, "match" to 100.0 * good / all)
        o.detail = "${b.segSound} · ${b.segPattern.label}: $good/$all"
        return Unit
    }

    // ------------------------------------------------------------------ rosnące serie

    private fun bursts(app: Context, b: BookSnap, raw: ShortArray, o: VResult): Unit? {
        val (pk, _) = peaks(raw, 6.0) ?: return null
        if (pk.isEmpty()) return null
        val groups = ArrayList<MutableList<Int>>()
        for (p in pk) if (groups.isEmpty() || (p - groups.last().last()) * FRAME >= 0.45) groups += mutableListOf(p) else groups.last() += p
        val sizes = groups.map { it.size }
        var reached = 0
        for ((i, s) in sizes.withIndex()) { if (s == i + 1) reached = i + 1 else break }
        val prev = SpontaneousHistory.load(app).filter { it.task == Exercise.BURSTS.name }.mapNotNull { it.value("groups") }.maxOrNull()
        o.headline = if (reached > 0) "Doszedłeś do serii $reached: ${List(reached) { b.burstSound }.joinToString("")}" else "Serie się pomieszały"
        o.headlineTone = if (reached >= 5) Tone.GOOD else if (reached >= 3) Tone.WARN else Tone.BAD
        o.card("Usłyszane serie", sizes.joinToString(" · "),
            if (reached == sizes.size) "Każda seria o jedną głoskę dłuższa – tak ma być."
            else "Seria ${reached + 1}: usłyszałem ${sizes.getOrNull(reached) ?: 0}, a powinno być ${reached + 1}. W serii szybko, między seriami wyraźna pauza.",
            if (reached == sizes.size) Tone.GOOD else Tone.WARN)
        o.card("Rekord", prev?.let { "${maxOf(it.toInt(), reached)}" } ?: "$reached",
            when {
                prev == null -> "Pierwszy wynik. Następnym razem spróbuj o jedną serię dalej – nadal na jednym wydechu."
                reached > prev -> "🎉 Nowy rekord! Poprzednio: ${prev.toInt()}."
                else -> "Rekord: ${prev.toInt()}. Liczy się też to, że głoski są wyraźne – nie tylko liczba."
            }, Tone.GOOD)
        o.card("Pamiętaj", "", "W pauzach nie dobieraj powietrza. Dłoń na brzuchu – przepona „podskakuje” przy każdej głosce.", Tone.TEXT)
        o.values = mapOf("groups" to reached.toDouble(), "max" to (sizes.maxOrNull() ?: 0).toDouble())
        o.detail = "${b.burstSound}: ${sizes.joinToString("-")}"
        return Unit
    }

    // ------------------------------------------------------------------ crescendo – decrescendo

    private fun swell(b: BookSnap, raw: ShortArray, o: VResult): Unit? {
        val en = ProsodyAnalyzer.energyTrack(raw)
        if (en.size < 80) return null
        val max = en.max()
        val act = en.indices.filter { en[it] > max - 35 }
        if (act.size < 80) return null
        val s = act.first(); val e = act.last()
        val sm = smooth(en, 12)
        val peak = (s..e).maxByOrNull { sm[it] } ?: return null
        val pos = (peak - s).toDouble() / (e - s).coerceAtLeast(1)
        val startDb = (s..minOf(e, s + 30)).map { sm[it] }.average()
        val endDb = (maxOf(s, e - 30)..e).map { sm[it] }.average()
        val rise = sm[peak] - startDb
        val fall = sm[peak] - endDb
        // płynność: kroki co 0,2 s – przed szczytem rośnie, po szczycie maleje
        val steps = (s..e step 20).toList()
        val dirOk = steps.zipWithNext().count { (a, c) -> if (c <= peak) sm[c] - sm[a] >= -1.0 else sm[c] - sm[a] <= 1.0 }
        val smoothPct = if (steps.size < 3) 100.0 else 100.0 * dirOk / (steps.size - 1)
        val f0 = ProsodyAnalyzer.pitchTrack(raw)
        fun pitchNear(f: Int) = (maxOf(0, f - 25)..minOf(f0.size - 1, f + 25)).mapNotNull { f0[it].takeIf { h -> h > 0 } }.takeIf { it.size >= 8 }?.let { med(it) }
        val pStart = pitchNear(s + 25); val pPeak = pitchNear(peak)
        val pitchUp = if (pStart != null && pPeak != null) st(pPeak, pStart) else null
        val dur = (e - s) * FRAME
        val ok = rise >= 8 && fall >= 8 && pos in 0.25..0.75 && smoothPct >= 70
        o.headline = when {
            ok -> "✅ Fala: cicho – głośno – cicho"
            rise < 8 && fall < 8 -> "Głośność prawie się nie zmieniała"
            pos < 0.25 -> "Szczyt za wcześnie – głośniej rób się powoli"
            pos > 0.75 -> "Szczyt za późno – zostaw powietrze na ściszanie"
            else -> "Prawie – wyrównaj narastanie i ściszanie"
        }
        o.headlineTone = if (ok) Tone.GOOD else Tone.WARN
        o.card("Narastanie", "+%.0f dB".format(rise), if (rise >= 8) "Wyraźnie od cichego do mocnego." else "Zacznij ciszej, prawie szeptem, i dojdź do pełnego głosu.",
            if (rise >= 8) Tone.GOOD else Tone.WARN)
        o.card("Ściszanie", "−%.0f dB".format(fall), if (fall >= 8) "Ładnie wyciszone do końca." else "Pod koniec ściszaj aż do bardzo cichego dźwięku – nie urywaj.",
            if (fall >= 8) Tone.GOOD else Tone.WARN)
        o.card("Szczyt", "${(pos * 100).roundToInt()}% wydechu", if (pos in 0.25..0.75) "Najgłośniej w środku – dobrze rozłożone powietrze." else "Najgłośniej ma być mniej więcej w połowie.",
            if (pos in 0.25..0.75) Tone.GOOD else Tone.WARN)
        o.card("Płynność", "${smoothPct.roundToInt()}%", if (smoothPct >= 70) "Głośność zmieniała się płynnie, bez skoków." else "Głośność skakała – zmieniaj ją powoli, jak suwakiem.",
            if (smoothPct >= 70) Tone.GOOD else Tone.WARN)
        pitchUp?.let { u ->
            o.card("Wysokość", "%+.1f półtonu".format(u), if (abs(u) <= 2) "Ton stały – głośniej, ale nie wyżej. Brawo."
                else "Przy głośniejszym dźwięku ton ${if (u > 0) "szedł w górę" else "opadał"}. Trzymaj tę samą wysokość.",
                if (abs(u) <= 2) Tone.GOOD else Tone.WARN)
        }
        o.chart = (s..e step 20).map { sm[it] }; o.chartTitle = "Głośność w czasie (co 0,2 s):"
        o.values = mapOf("ok" to if (ok) 100.0 else 0.0, "rise" to rise, "fall" to fall, "duration" to dur, "smooth" to smoothPct)
        o.detail = "${b.swellSound}: +%.0f/−%.0f dB".format(rise, fall)
        return Unit
    }

    // ------------------------------------------------------------------ ślimak

    private fun spiral(b: BookSnap, raw: ShortArray, o: VResult): Unit? {
        val v = VoiceAnalysis.sustainedVowel(raw) ?: return null
        val pct = (b.spiralProgress * 100).roundToInt()
        val done = b.spiralProgress >= 0.97
        o.headline = when {
            done -> "✅ Ślimak narysowany do końca na jednym wydechu (%.1f s)".format(v.durationSec)
            pct == 0 -> "Głos: %.1f s – ślimak nie był rysowany".format(v.durationSec)
            else -> "Ślimak: $pct% – głos skończył się wcześniej (%.1f s)".format(v.durationSec)
        }
        o.headlineTone = if (done) Tone.GOOD else Tone.WARN
        o.card("Rysunek", "$pct%", when {
            done -> "Do samego środka – powietrza wystarczyło."
            pct == 0 -> "Prowadź palcem (na komputerze – przytrzymaj przycisk myszy) po szarej spirali od zielonej kropki."
            else -> "Rysuj wolniej albo oszczędzaj powietrze – dźwięk cichszy i równy."
        }, if (done) Tone.GOOD else Tone.WARN)
        b.spiralDrawSec?.let { o.card("Czas rysowania", "%.1f s".format(it), "Im wolniej rysujesz, tym dłuższy wydech ćwiczysz.", Tone.TEXT) }
        v.pitchSdSt?.let { sdv ->
            o.card("Wysokość", "± %.1f półtonu".format(sdv), if (sdv <= 0.8) "Ta sama wysokość przez cały rysunek." else "Ton „pływał” – trzymaj jedną wysokość, zmieniaj tylko rękę.",
                if (sdv <= 0.8) Tone.GOOD else Tone.WARN)
        }
        o.card("Równość głośności", "± %.1f dB".format(v.loudnessSdDb), if (v.loudnessSdDb <= 4) "Równy, spokojny dźwięk." else "Głośność się wahała – prowadź dźwięk równo.",
            if (v.loudnessSdDb <= 4) Tone.GOOD else Tone.WARN)
        o.values = mapOf("duration" to v.durationSec, "progress" to pct.toDouble(), "pitchSd" to v.pitchSdSt)
        o.detail = "${b.spiralVowel}: %.1f s, $pct%%".format(v.durationSec)
        return Unit
    }

    // ------------------------------------------------------------------ akcent w wyrazie

    private fun stress(b: BookSnap, raw: ShortArray, o: VResult): Unit? {
        val items = b.stressItems
        if (items.isEmpty()) return null
        val parts = VoiceAnalysis.parts(raw, items.size, minGap = 15) ?: return null
        val f0All = ProsodyAnalyzer.pitchTrack(raw)
        val enAll = smooth(ProsodyAnalyzer.energyTrack(raw), 1)
        var hits = 0
        val lines = ArrayList<Triple<String, String, Tone>>()
        for ((i, it) in items.withIndex()) {
            val p = parts[i]
            val off = (p.startSec / FRAME).toInt()
            val seg = slice(raw, p.startSec - 0.05, p.startSec + p.durationSec + 0.05)
            val pk = peaks(seg, 4.0)?.first?.map { it + off - 5 }?.filter { it in enAll.indices } ?: emptyList()
            if (pk.size < 2) { lines += Triple(it.shown, "nie słyszę dwóch sylab", Tone.WARN); continue }
            val two = pk.sortedByDescending { enAll[it] }.take(2).sorted()
            fun db(f: Int) = (maxOf(0, f - 3)..minOf(enAll.size - 1, f + 3)).maxOf { enAll[it] }
            fun hz(f: Int) = (maxOf(0, f - 6)..minOf(f0All.size - 1, f + 6)).mapNotNull { f0All[it].takeIf { h -> h > 0 } }.takeIf { it.size >= 3 }?.let { med(it) }
            val dDb = db(two[1]) - db(two[0])
            val h1 = hz(two[0]); val h2 = hz(two[1])
            val dSt = if (h1 != null && h2 != null) st(h2, h1) else 0.0
            val score = dDb + 0.7 * dSt
            val heard = when { score >= 1.5 -> 1; score <= -1.5 -> 0; else -> -1 }
            val ok = heard == it.stressed
            if (ok) hits++
            val desc = "%+.0f dB, %+.1f półt. na 2. sylabie".format(dDb, dSt)
            lines += Triple(it.shown, when (heard) {
                -1 -> "obie sylaby podobnie ($desc)"
                0 -> "akcent na 1. sylabie ($desc)"
                else -> "akcent na 2. sylabie ($desc)"
            }, if (ok) Tone.GOOD else Tone.WARN)
        }
        o.headline = if (hits == items.size) "✅ Akcent we wszystkich wyrazach tam, gdzie trzeba" else "Akcent trafiony: $hits z ${items.size}"
        o.headlineTone = if (hits == items.size) Tone.GOOD else Tone.WARN
        lines.forEach { (w, d, t) -> o.card(w, if (t == Tone.GOOD) "✅" else "➖", d.replaceFirstChar { it.uppercase() } + ".", t) }
        o.card("Jak akcentować", "", "Sylaba akcentowana: mocniej i odrobinę wyżej. Nie przeciągaj całego słowa – tylko „podbij” jedną sylabę.", Tone.TEXT)
        o.values = mapOf("hit" to 100.0 * hits / items.size)
        o.detail = items.joinToString(" ") { it.shown } + " → $hits/${items.size}"
        return Unit
    }

    // ------------------------------------------------------------------ samogłoski zamiast zdania

    private fun vowelTalk(b: BookSnap, raw: ShortArray, o: VResult): Unit? {
        val groups = BookContent.vowelGroups(b.talkSentence)
        val want = groups.sumOf { it.length }
        if (want == 0) return null
        val (pk, _) = peaks(raw, 3.0) ?: return null
        val got = pk.size
        val match = 100.0 * minOf(got, want) / maxOf(got, want)
        val f0 = ProsodyAnalyzer.pitchTrack(raw).filter { it > 0 }.sorted()
        val range = if (f0.size >= 20) st(f0[(f0.size * 9) / 10], f0[f0.size / 10]) else null
        val question = b.talkSentence.trimEnd().endsWith("?")
        val inton = VoiceAnalysis.intonation(raw)
        val countOk = match >= 70
        val melodyOk = (range ?: 0.0) >= 4.0
        val endOk = if (question) (inton?.finalChangeSt ?: 0.0) >= 1.5 else true
        o.headline = when {
            countOk && melodyOk && endOk -> "✅ Samogłoski z melodią zdania"
            !countOk -> "Usłyszałem $got samogłosek, w zdaniu jest $want"
            !endOk -> "Pytanie – a na końcu ton nie poszedł w górę"
            else -> "Samogłoski są – dodaj więcej melodii"
        }
        o.headlineTone = if (countOk && melodyOk && endOk) Tone.GOOD else Tone.WARN
        o.card("Samogłoski", "$got / $want", if (countOk) "Każda samogłoska osobnym dźwiękiem." else if (got < want)
            "Część samogłosek się zlała – szczególnie dwie obok siebie (np. „ao”). Oddziel je lekko." else "Za dużo dźwięków – mów tylko samogłoski, bez dodatkowych przydechów.",
            if (countOk) Tone.GOOD else Tone.WARN)
        range?.let { o.card("Melodia", "%.1f półtonu".format(it), if (melodyOk) "Słychać melodię zdania – ktoś mógłby zgadnąć jego sens." else "Mów bardziej „po swojemu”: wyżej na ważnych słowach, niżej na końcu zdania.",
            if (melodyOk) Tone.GOOD else Tone.WARN) }
        if (question) inton?.let { o.card("Koniec pytania", "%+.1f półtonu".format(it.finalChangeSt), if (endOk) "Ton w górę – brzmi jak pytanie." else "W pytaniu ostatnia samogłoska idzie w górę.",
            if (endOk) Tone.GOOD else Tone.WARN) }
        o.values = mapOf("match" to match, "range" to range)
        o.detail = b.talkSentence
        return Unit
    }

    // ------------------------------------------------------------------ pary samogłoskowe

    private fun pairs(b: BookSnap, pcm: ByteArray, o: VResult) {
        val words = b.pairs.flatMap { listOf(it.first, it.second) }
        val hyp = VoskEngine.recognize(pcm, words.map { WordMatcher.normalize(it) })
        val heard = hyp.words.map { WordMatcher.normalize(it) }.filter { it.isNotEmpty() && !it.contains("unk") }
        var pos = 0
        var ok = 0
        var swaps = 0
        b.pairTargets.forEachIndexed { i, t ->
            val p = b.pairs[i]
            val other = if (t == p.first) p.second else p.first
            val tn = WordMatcher.normalize(t); val on = WordMatcher.normalize(other)
            val k = (pos until heard.size).firstOrNull { heard[it] == tn || heard[it] == on }
            val res = when {
                k == null -> "nie rozpoznałem" to Tone.WARN
                heard[k] == tn -> { ok++; pos = k + 1; "✅ wyraźnie" to Tone.GOOD }
                else -> { swaps++; pos = k + 1; "➖ zabrzmiało jak „$other”" to Tone.BAD }
            }
            o.card("„$t”", res.first, if (res.second == Tone.GOOD) "Samogłoska „${vowelOf(t, other)}” była czytelna."
                else "Różnica jest w samogłosce: „${vowelOf(t, other)}” w „$t”, a nie „${vowelOf(other, t)}”. Przesadnie otwórz albo zaokrąglij usta.",
                res.second)
        }
        val n = b.pairTargets.size.coerceAtLeast(1)
        o.headline = if (ok == n) "✅ Wszystkie słowa rozpoznane właściwie" else "Rozpoznane właściwie: $ok z $n"
        o.headlineTone = if (ok == n) Tone.GOOD else if (swaps > 0) Tone.WARN else Tone.WARN
        if (swaps > 0) o.card("Pomylone z parą", "$swaps", "Właśnie tak słuchacz może Cię źle zrozumieć. Ćwicz te pary przed lustrem – usta pokazują samogłoskę.", Tone.WARN)
        o.values = mapOf("hit" to 100.0 * ok / n, "swaps" to swaps.toDouble())
        o.detail = b.pairTargets.joinToString(" ") + " → $ok/$n"
    }

    /** Samogłoska, którą [a] różni się od [b] (pierwsza różna litera-samogłoska). */
    private fun vowelOf(a: String, b: String): String {
        val va = a.lowercase().filter { it in "aąeęioóuy" }
        val vb = b.lowercase().filter { it in "aąeęioóuy" }
        for (i in va.indices) if (i >= vb.length || va[i] != vb[i]) return va[i].let { if (it == 'ó') "u" else it.toString() }
        return va.lastOrNull()?.toString() ?: "?"
    }

    // ------------------------------------------------------------------ rozziew

    private fun hiatus(b: BookSnap, raw: ShortArray, o: VResult): Unit? {
        val items = b.hiatus
        if (items.isEmpty()) return null
        val want = items.map { BookContent.syllableCount(it) }
        val parts = VoiceAnalysis.parts(raw, items.size, minGap = 20)
        var ok = 0
        if (parts != null) {
            for ((i, w) in items.withIndex()) {
                val p = parts[i]
                val n = peaks(slice(raw, p.startSec - 0.03, p.startSec + p.durationSec + 0.05), 3.0)?.first?.size ?: 0
                val good = n >= want[i] && n <= want[i] + 1
                if (good) ok++
                o.card(BookContent.markHiatus(w), "$n / ${want[i]} syl.", when {
                    good -> "Obie samogłoski słychać osobno."
                    n < want[i] -> "Samogłoski się zlały – przy kropce zrób maleńkie odcięcie, jakby nowy wyraz."
                    else -> "Więcej sylab niż trzeba – nie rozdzielaj spółgłosek, tylko samogłoski."
                }, if (good) Tone.GOOD else Tone.WARN)
            }
        } else {
            // bez wyraźnych przerw – porównaj łączną liczbę sylab
            val n = peaks(raw, 3.0)?.first?.size ?: return null
            val total = want.sum()
            ok = if (n >= total) items.size else 0
            o.card("Sylaby razem", "$n / $total", "Czytaj wyrazy z wyraźną przerwą – wtedy ocenię każdy osobno.", Tone.WARN)
        }
        o.headline = if (ok == items.size) "✅ Dwie samogłoski – dwa dźwięki, w każdym wyrazie" else "Wyraźny rozziew: $ok z ${items.size}"
        o.headlineTone = if (ok == items.size) Tone.GOOD else Tone.WARN
        o.card("Uwaga", "", "Liczę sylaby po głośności – to ocena orientacyjna. Odsłuchaj nagranie: czy słychać obie samogłoski?", Tone.SECONDARY)
        o.values = mapOf("ok" to 100.0 * ok / items.size)
        o.detail = items.joinToString(", ") + " → $ok/${items.size}"
        return Unit
    }

    // ------------------------------------------------------------------ siatka sylab

    private fun grid(b: BookSnap, raw: ShortArray, o: VResult): Unit? {
        val d = VoiceAnalysis.ddk(raw) ?: return null
        val want = b.gridExpected
        val diff = abs(d.syllables - want)
        val match = 100.0 * minOf(d.syllables, want) / maxOf(d.syllables, want).coerceAtLeast(1)
        val countOk = diff <= maxOf(1, want / 10)
        val tempoOk = d.rate in b.gridTempo.min * 1.5..b.gridTempo.max * 1.5
        val voiced = voicedShare(raw)
        val whisperOk = !b.gridWhisper || (voiced ?: 0.0) <= 0.35
        o.headline = if (countOk && tempoOk && whisperOk) "✅ Sylab: ${d.syllables} z $want – równo i wyraźnie" else "Sylab: ${d.syllables} z $want"
        o.headlineTone = if (countOk && tempoOk && whisperOk) Tone.GOOD else Tone.WARN
        o.card("Liczba sylab", "${d.syllables} / $want", when {
            countOk -> "Każda sylaba osobno."
            d.syllables < want -> "Część sylab się zlała – wyraźniej otwieraj usta, rób małe odstępy."
            else -> "Więcej sylab niż w rzędzie – bez dodatkowych przydechów."
        }, if (countOk) Tone.GOOD else Tone.WARN)
        o.card("Tempo", "%.1f syl/s".format(d.rate), if (tempoOk) "Zgodnie z wybranym: ${b.gridTempo.label}." else
            if (d.rate < b.gridTempo.min * 1.5) "Wolniej niż „${b.gridTempo.label}” – przyspiesz, nie tracąc wyrazistości." else "Szybciej niż „${b.gridTempo.label}” – zwolnij, każda sylaba ma być pełna.",
            if (tempoOk) Tone.GOOD else Tone.WARN)
        o.card("Równość rytmu", "${d.regularityCv.roundToInt()}% zmienności", if (d.regularityCv <= 25) "Równo jak metronom." else "Rytm nierówny – stawiaj sylaby jak kroki.",
            if (d.regularityCv <= 25) Tone.GOOD else Tone.WARN)
        if (b.gridWhisper) o.card("Szept", voiced?.let { "${(it * 100).roundToInt()}% głosu" } ?: "—",
            if (whisperOk) "Prawdziwy szept – sama praca warg i języka." else "Słychać głos – w szepcie struny głosowe odpoczywają. Mów samym powietrzem.",
            if (whisperOk) Tone.GOOD else Tone.WARN)
        o.values = mapOf("match" to match, "rate" to d.rate, "regularity" to d.regularityCv)
        o.detail = "${b.gridCons} · ${b.gridName}${if (b.gridWhisper) " · szept" else ""}"
        return Unit
    }

    // ------------------------------------------------------------------ zamiana samogłosek

    private fun swap(b: BookSnap, raw: ShortArray, o: VResult): Unit? {
        val want = if (b.swapCipher) BookContent.syllableCount(b.swapSentence) + b.swapSentence.split(Regex("\\s+")).count { it.isNotBlank() }
            else BookContent.swapSyllables(b.swapSentence)
        val (pk, _) = peaks(raw, 4.0) ?: return null
        val got = pk.size
        val match = 100.0 * minOf(got, want) / maxOf(got, want).coerceAtLeast(1)
        val ok = match >= 75
        val dur = if (pk.size >= 2) (pk.last() - pk.first()) * FRAME else 0.0
        o.headline = if (ok) "✅ Rytm zdania zachowany ($got z $want sylab)" else "Usłyszałem $got sylab, powinno być ok. $want"
        o.headlineTone = if (ok) Tone.GOOD else Tone.WARN
        o.card("Sylaby", "$got / $want", if (ok) "Każda zamieniona samogłoska wyraźnie." else if (got < want)
            "Część sylab się zlała – zwolnij i otwieraj usta na każdej samogłosce." else "Więcej dźwięków niż trzeba – czytaj płynnie, bez przerywania słów.",
            if (ok) Tone.GOOD else Tone.WARN)
        if (dur > 0 && pk.size >= 3) o.card("Tempo", "%.1f syl/s".format((pk.size - 1) / dur), "Spokojnie – to ćwiczenie dokładności, nie szybkości.", Tone.TEXT)
        o.card("Sprawdź sam", "", "Aplikacja liczy sylaby, ale nie rozpoznaje samogłoski. Odsłuchaj nagranie: czy wszędzie było „${b.swapVowel}”?", Tone.SECONDARY)
        o.values = mapOf("match" to match)
        o.detail = (if (b.swapCipher) "szyfr ${b.swapVowel}-: " else "${b.swapVowel}: ") + b.swapSentence
        return Unit
    }

    // ------------------------------------------------------------------ nosówki

    private fun nasals(b: BookSnap, pcm: ByteArray, raw: ShortArray, o: VResult) {
        val text = b.nasalWords.joinToString(" ")
        val grammar = (b.nasalWords + ExerciseLists.DEFAULT_WORDS).map { WordMatcher.normalize(it) }.distinct()
        val hyp = VoskEngine.recognize(pcm, grammar)
        val ev = SentenceMatcher.evaluate(text, hyp.words, hyp.wordConfidences) { VoskEngine.inVocabulary(it) }
        val good = ev.words.count { it.status == WordStatus.OK }
        val acc = 100.0 * good / b.nasalWords.size.coerceAtLeast(1)
        o.headline = if (good == b.nasalWords.size) "✅ Wszystkie słowa wyraźne" else "Wyraźne słowa: $good z ${b.nasalWords.size}"
        o.headlineTone = if (good == b.nasalWords.size) Tone.GOOD else Tone.WARN
        b.nasalQuiz?.let { q -> o.card("Zgadywanie", "${q.roundToInt()}%", if (q >= 80) "Znasz zasady wymowy ą i ę." else "Zajrzyj do podpowiedzi przy słowach – zasada zależy od głoski po nosówce.",
            if (q >= 80) Tone.GOOD else Tone.WARN) }
        b.nasalWords.forEachIndexed { i, w ->
            val n = BookContent.nasalAt(w, BookContent.firstNasal(w))
            val st = ev.words.getOrNull(i)?.status
            o.card("„$w”", BookContent.nasalHint(w), n.rule.replaceFirstChar { it.uppercase() } + ".", if (st == WordStatus.OK) Tone.GOOD else Tone.WARN)
        }
        o.colored = VoiceExerciseAnalyzer.coloredText(ev.words)
        o.values = mapOf("accuracy" to acc, "quiz" to b.nasalQuiz)
        o.detail = text
    }
}

/**
 * Trzy cele dobrego mówcy (za podręcznikiem emisji głosu): być słyszanym, zrozumianym i słuchanym.
 * Liczone z wyników ćwiczeń z ostatnich 7 dni – orientacyjnie, 0–100%.
 */
object SpeakerGoals {

    class Goal(val icon: String, val name: String, val pct: Int?, val tip: String)

    private const val DAY = 24L * 3600 * 1000

    fun compute(all: List<SpontaneousHistory.Entry>, now: Long = System.currentTimeMillis()): List<Goal> {
        val week = all.filter { it.time in (now - 7 * DAY)..(now + 1) }
        fun avg(keys: List<String>) = week.flatMap { e -> keys.mapNotNull { e.value(it) } }.takeIf { it.isNotEmpty() }?.average()
        // słyszany: czas w zielonej strefie, a gdy go brak – średnia głośność (−42 dB → 0%, −26 dB → 100%)
        val heard = avg(listOf("inZone")) ?: avg(listOf("loudness"))?.let { ((it + 42) / 16 * 100) }
        // zrozumiany: wyraźność słów (rozpoznawanie mowy)
        val understood = avg(listOf("clarity", "accuracy", "firstTry", "readAcc"))
        // słuchany: melodia (rozpiętość tonu: 1 półton → 0%, 6 półtonów → 100%)
        val listened = avg(listOf("pitchRange"))?.let { (it - 1) / 5 * 100 }
        fun p(v: Double?) = v?.coerceIn(0.0, 100.0)?.roundToInt()
        return listOf(
            Goal("🔊", "Słychać mnie", p(heard), "długi wydech, głos z oparciem – ćwiczenia oddechu i zielona strefa"),
            Goal("🗣", "Rozumieją mnie", p(understood), "wyrazistość – sylaby, pary samogłoskowe, łamańce"),
            Goal("🎵", "Chce się mnie słuchać", p(listened), "melodia i akcent – bez monotonii, krótkie zdania")
        )
    }

    fun bar(pct: Int) = "▰".repeat((pct + 5) / 10) + "▱".repeat(10 - (pct + 5) / 10)

    /** Linie do ekranu głównego i raportu (pomija cele bez danych). */
    fun lines(all: List<SpontaneousHistory.Entry>): List<String> =
        compute(all).filter { it.pct != null }.map { "${it.icon} ${it.name}: ${bar(it.pct!!)} ${it.pct}%" }
}
