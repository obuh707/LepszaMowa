package pl.treningwymowy.app

import pl.treningwymowy.app.SpontaneousContent.Task
import kotlin.math.roundToInt

/**
 * Ocena mowy spontanicznej i treść ekranu wyników – wspólne dla aplikacji na telefon i na komputer.
 */
object SpontaneousAnalyzer {

    /** Krótka nazwa kroku planu („Problem – co nie działa” → „Problem”). */
    fun shortStep(st: String) = st.substringBefore(" – ").trimEnd('…', ' ').ifEmpty { st }

    class Analysis(
        val task: Task, val question: String, var words3: List<String>,
        val category: String, var story: SpontaneousContent.Story?
    ) {
        var words: List<SpeechMetrics.Word> = emptyList()
        lateinit var metrics: SpeechMetrics.Result
        var score: Double? = null
        var detail = ""
        var keywordHits: List<Pair<String, Boolean>> = emptyList()
        var highlighted: Set<Int> = emptySet()      // indeksy słów do wyróżnienia (słowa kluczowe / z kategorii)
        var categoryWords: List<String> = emptyList()
        var pictureCredit: String? = null
        // nowe zadania
        var header = ""
        var planName = ""
        var steps: List<String> = emptyList()
        var stepSec: List<Double> = emptyList()
        var brevityPrev: List<Int> = emptyList()
        var brevityAll: List<Int> = emptyList()
        var yesStart = false
        var butCount = 0
        var krotkoStart = false
        var things: List<SpontaneousContent.Thing> = emptyList()
        var reactions: List<Long> = emptyList()
        var skipped = 0
        var realNames: List<String> = emptyList()
        var example = ""
        var joke: SpontaneousContent.Joke? = null
        var hot: List<String> = emptyList()
        var good: List<String> = emptyList()
        var loudOverZone: Double? = null
        var boring: List<String> = emptyList()
        var sceneStart = false
        var senseHits: List<Pair<SpontaneousContent.Sense, List<String>>> = emptyList()
        var newWords: List<String> = emptyList()
        var asked = false
        var askedOpen = false
        var firstWord = ""
        // nowe zadania rozmowy
        var introKind = ""
        var introduced = ""          // zwrot przedstawienia się, który padł („nazywam się”…)
        var greeted = ""             // powitanie / zagajenie na początku
        var fillerStart = false      // pierwsze słowo to „yyy”, „eee”…
        var breathDelay: Double? = null
        var paraStart = ""           // „jeśli dobrze rozumiem”…
        var copied = 0.0             // jaka część wypowiedzi rozmówcy została powtórzona dosłownie (0–1)
        var similarHits = 0          // „Co je łączy?” – zwroty podobieństwa
        var orderWords: List<String> = emptyList()
        var thanked = false
        var dismiss: List<String> = emptyList()
        var counter = false
        var effect = false
        var specific: List<String> = emptyList()
        var punchGap: Double? = null
        var punchDb: Double? = null
        var punchFound = false
        var letterWords: List<String> = emptyList()
        var otherWords: List<String> = emptyList()
        var spanScore = 0.0
        var heard = ""
        var spanLog: List<Triple<String, Boolean, String>> = emptyList()
        var series: SpontaneousContent.Series? = null
        var checks: List<SentenceMatcher.WordCheck> = emptyList()
        /** Miejsce na ocenę składni i sensu przez AI (wypełniane, gdy przyjdzie odpowiedź). */
        var llmSlot = false
        /** Czas zapisu w historii – żeby dopisać do tego wpisu wyniki AI. */
        var historyTime: Long? = null
    }

    /** Głośność (dB) fragmentu nagrania 16 kHz / 16 bit, czasy w sekundach. */
    fun rmsDb(pcm: ByteArray, startSec: Double, endSec: Double): Double? {
        val from = (startSec * 16000).toInt().coerceAtLeast(0) * 2
        val to = minOf((endSec * 16000).toInt() * 2, pcm.size - 1)
        if (to - from < 320) return null
        var sum = 0.0
        var n = 0
        var i = from
        while (i + 1 < to) {
            val v = ((pcm[i].toInt() and 0xff) or (pcm[i + 1].toInt() shl 8)).toShort().toDouble()
            sum += v * v; n++; i += 2
        }
        return 20 * kotlin.math.log10(kotlin.math.sqrt(sum / n) / 32768.0 + 1e-9)
    }

    /** Ocena wypowiedzi. [pcm] – nagranie do rozpoznawania mowy, [raw] – surowy dźwięk, [zoneDb] – zielona strefa głośności. */
    fun analyze(a: Analysis, pcm: ByteArray, raw: ShortArray, zoneDb: Double): Analysis {
        val hyp = VoskEngine.recognizeFree(pcm)
        val words = hyp.words.indices.mapNotNull { i ->
            val s = hyp.starts.getOrNull(i) ?: return@mapNotNull null
            val e = hyp.ends.getOrNull(i) ?: return@mapNotNull null
            SpeechMetrics.Word(hyp.words[i], s, e, hyp.wordConfidences.getOrNull(i))
        }
        a.words = words
        a.metrics = SpeechMetrics.compute(raw, words)
        val spoken = words.map { it.text }
        val content = spoken.map { WordMatcher.normalize(it) }.filter { it.isNotEmpty() && !SpeechMetrics.isFiller(it) && !it.contains("unk") }

        fun keywords(list: List<String>) {
            val hits = list.map { k -> k to SpeechMetrics.keywordFound(k, spoken) }
            a.keywordHits = hits.map { it.first to (it.second != null) }
            a.highlighted = hits.mapNotNull { it.second }.toSet()
            a.score = if (list.isEmpty()) null else 100.0 * hits.count { it.second != null } / list.size
            a.detail = hits.joinToString(", ") { (k, i) -> (if (i != null) "✓" else "✗") + k }
        }
        when (a.task) {
            Task.QUESTION -> { a.score = a.metrics.wordCount.toDouble(); a.detail = a.question }
            Task.PICTURE -> {
                a.score = a.metrics.uniqueWords.toDouble()
                a.detail = a.pictureCredit ?: tr("różne słowa", "different words")
            }
            Task.STORY3, Task.WORD_INJECT -> keywords(a.words3)
            Task.STORY_START -> { a.score = a.metrics.wordCount.toDouble(); a.detail = a.header }
            Task.SIMILAR -> {
                val joined = " " + content.joinToString(" ") + " "
                a.similarHits = SpontaneousContent.SIMILAR_MARKERS.sumOf { mk ->
                    Regex("(?<= )" + Regex.escape(WordMatcher.normalize(mk)) + "(?= )").findAll(joined).count() }
                a.score = minOf(100.0, a.similarHits * 20.0)
                a.detail = a.header + tr(" | podobieństwa: ${a.similarHits}", " | similarities: ${a.similarHits}")
            }
            Task.FLOW -> {
                val m = a.metrics
                a.score = (100.0 - 15 * m.longPauseCount - 3 * m.fillerCount).coerceIn(0.0, 100.0)
                a.detail = tr("%.0f s, przerwy ≥2 s: %d, wtrącenia: %d", "%.0f s, pauses ≥2 s: %d, fillers: %d").format(m.durationSec, m.longPauseCount, m.fillerCount)
            }
            Task.EXPLAIN -> {
                val joined = " " + content.joinToString(" ") + " "
                a.orderWords = SpontaneousContent.ORDER_WORDS.filter { joined.contains(" " + WordMatcher.normalize(it) + " ") }
                val n = a.metrics.wordCount
                a.score = minOf(60.0, a.orderWords.size * 20.0) + (if (n in 25..160) 40.0 else 20.0)
                a.detail = a.header + " | " + a.orderWords.joinToString(", ")
            }
            Task.COMPLIMENT, Task.PRAISE -> {
                val joined = " " + content.joinToString(" ") + " "
                fun has(list: List<String>) = list.filter { joined.contains(" " + WordMatcher.normalize(it.trim()) + " ") }
                a.thanked = has(SpontaneousContent.THANKS).isNotEmpty()
                if (a.task == Task.COMPLIMENT) {
                    a.dismiss = has(SpontaneousContent.DISMISS)
                    a.counter = has(SpontaneousContent.COUNTER).isNotEmpty()
                    val tail = content.takeLast(12)
                    a.asked = tail.any { it in SpontaneousContent.QUESTION_WORDS } || SpontaneousContent.askedYesNo(tail)
                    val more = content.size >= 6 || a.asked
                    a.score = (if (a.thanked) 40.0 else 0.0) + (if (a.dismiss.isEmpty()) 30.0 else 0.0) +
                        (if (more) 20.0 else 0.0) + (if (!a.counter) 10.0 else 0.0)
                } else {
                    a.effect = has(SpontaneousContent.EFFECT_WORDS).isNotEmpty()
                    val src = WordMatcher.normalize(a.header).split(" ").filter { it.length >= 4 && it !in SpeechMetrics.FUNCTION_WORDS }
                    a.specific = src.filter { SpeechMetrics.keywordFound(it, spoken) != null }.distinct()
                    a.score = (if (a.specific.isNotEmpty() || a.metrics.wordCount >= 10) 40.0 else 0.0) +
                        (if (a.effect) 40.0 else 0.0) + (if (a.thanked) 20.0 else 0.0)
                }
                a.detail = a.header
            }
            Task.RETELL -> keywords(a.story?.keywords ?: emptyList())
            Task.CATEGORY -> {
                val seen = LinkedHashMap<String, Int>()
                words.forEachIndexed { i, w ->
                    val n = WordMatcher.normalize(w.text)
                    if (n.length >= 2 && !SpeechMetrics.isFiller(n) && n !in SpeechMetrics.FUNCTION_WORDS &&
                        !w.text.contains("[unk]") && seen.keys.none { SpeechMetrics.keywordFound(it, listOf(n)) != null }) {
                        seen[n] = i
                    }
                }
                a.categoryWords = seen.keys.toList()
                a.highlighted = seen.values.toSet()
                a.score = seen.size.toDouble()
                a.detail = "${a.category}: ${seen.keys.joinToString(", ")}"
            }
            Task.LETTER -> {
                val l = a.header.lowercase()
                val good = LinkedHashMap<String, Int>()
                val other = LinkedHashSet<String>()
                words.forEachIndexed { i, w ->
                    val n = WordMatcher.normalize(w.text)
                    if (n.length < 2 || SpeechMetrics.isFiller(n) || w.text.contains("[unk]")) return@forEachIndexed
                    if (n.startsWith(l)) {
                        if (n !in SpeechMetrics.FUNCTION_WORDS && good.keys.none { SpeechMetrics.keywordFound(it, listOf(n)) != null }) good[n] = i
                    } else if (n !in SpeechMetrics.FUNCTION_WORDS) other += n
                }
                a.letterWords = good.keys.toList()
                a.otherWords = other.toList()
                a.highlighted = good.values.toSet()
                a.score = good.size.toDouble()
                a.detail = "${a.header}: ${good.keys.joinToString(", ")}"
            }
            Task.SPAN -> {
                val ev = SentenceMatcher.evaluate(a.header, hyp.words, hyp.wordConfidences)
                a.spanScore = ev.score.toDouble()
                a.checks = ev.words
                a.heard = content.joinToString(" ")
                a.detail = a.header
            }
            Task.AUTOMATIC -> {
                val sr = a.series!!
                val ev = SentenceMatcher.evaluate(sr.expected, hyp.words, hyp.wordConfidences)
                a.checks = ev.words
                a.score = ev.score * 100.0
                a.detail = sr.prompt
            }
            Task.STRUCTURE, Task.SELL, Task.SPINE, Task.CALM_REPLY, Task.HUMOR, Task.RALLY, Task.I_MESSAGE, Task.MORAL -> {
                a.score = 100.0 * a.stepSec.size / a.steps.size.coerceAtLeast(1)
                if (a.task == Task.RALLY) {
                    val prompt = WordMatcher.normalize(a.header).split(" ")
                    a.newWords = content.filter { w ->
                        w.length >= 3 && w !in SpeechMetrics.FUNCTION_WORDS && w !in SpontaneousContent.QUESTION_WORDS &&
                            SpeechMetrics.keywordFound(w, prompt) == null
                    }.distinct()
                    val tail = content.takeLast(12)
                    a.askedOpen = tail.any { it in SpontaneousContent.QUESTION_WORDS }
                    a.asked = a.askedOpen || SpontaneousContent.askedYesNo(tail)
                    a.score = 0.4 * a.score!! + minOf(30.0, a.newWords.size * 6.0) + (if (a.asked) 15.0 else 0.0) + (if (a.askedOpen) 15.0 else 0.0)
                }
                if (a.task == Task.I_MESSAGE) {
                    val joined = " " + content.joinToString(" ") + " "
                    a.hot = SpontaneousContent.BLAME_PHRASES.filter { joined.contains(" " + WordMatcher.normalize(it) + " ") }
                    a.good = SpontaneousContent.I_GOOD.filter { joined.contains(" " + WordMatcher.normalize(it)) }
                    a.loudOverZone = a.metrics.loudnessDb?.let { it - zoneDb }
                    a.score = 0.5 * a.score!! + (if (a.hot.isEmpty()) 25.0 else 0.0) + (if (a.good.isNotEmpty()) 25.0 else 0.0)
                }
                a.detail = a.header + " | " + a.steps.zip(a.stepSec).joinToString(", ") { (st, sec) ->
                    "${shortStep(st)} ${sec.roundToInt()} s" }
                if (a.task == Task.CALM_REPLY) {
                    val joined = " " + content.joinToString(" ") + " "
                    a.hot = SpontaneousContent.HOT_PHRASES.filter { joined.contains(" " + WordMatcher.normalize(it)) }
                    a.good = SpontaneousContent.CALM_GOOD.filter { joined.contains(" " + WordMatcher.normalize(it)) }
                    a.loudOverZone = a.metrics.loudnessDb?.let { it - zoneDb }
                    a.score = 0.6 * a.score!! + (if (a.hot.isEmpty()) 40.0 else 0.0)
                    if (a.hot.isNotEmpty()) a.detail += tr(" | gorące zwroty: ", " | heated phrases: ") + a.hot.joinToString(", ")
                }
            }
            Task.INTRODUCE -> {
                val joined = " " + content.joinToString(" ") + " "
                a.introduced = SpontaneousContent.INTRO_PHRASES.firstOrNull { joined.contains(" " + WordMatcher.normalize(it) + " ") } ?: ""
                val first = " " + content.take(4).joinToString(" ") + " "
                a.greeted = SpontaneousContent.GREETINGS.firstOrNull { first.contains(" " + WordMatcher.normalize(it) + " ") } ?: ""
                a.fillerStart = words.firstOrNull()?.let { SpeechMetrics.isFiller(it.text) } == true
                a.loudOverZone = a.metrics.loudnessDb?.let { it - zoneDb }
                val loudOk = a.loudOverZone?.let { it >= -4 } != false
                a.score = (if (a.introduced.isNotEmpty()) 40.0 else 0.0) + (if (a.greeted.isNotEmpty()) 20.0 else 0.0) +
                    (if (loudOk) 20.0 else 0.0) + (if (!a.fillerStart) 20.0 else 0.0)
                a.detail = "${a.introKind} | ${a.header}"
            }
            Task.PARAPHRASE -> {
                val joined = " " + content.take(8).joinToString(" ") + " "
                a.paraStart = SpontaneousContent.PARAPHRASE_STARTS.firstOrNull { joined.contains(" " + WordMatcher.normalize(it) + " ") } ?: ""
                val tail = content.takeLast(12)
                a.askedOpen = tail.any { it in SpontaneousContent.QUESTION_WORDS }
                a.asked = a.askedOpen || SpontaneousContent.askedYesNo(tail)
                // dosłowne powtórzenia: ile dłuższych słów rozmówcy padło w odpowiedzi
                val src = WordMatcher.normalize(a.header).split(" ").filter { it.length >= 5 && it !in SpeechMetrics.FUNCTION_WORDS }.distinct()
                a.copied = if (src.isEmpty()) 0.0 else src.count { SpeechMetrics.keywordFound(it, spoken) != null }.toDouble() / src.size
                a.score = (if (a.paraStart.isNotEmpty()) 35.0 else 0.0) + (if (a.asked) 25.0 else 0.0) +
                    (if (a.askedOpen) 15.0 else 0.0) + (if (m8(a)) 25.0 else 0.0)
                a.detail = a.header
            }
            Task.BREATH -> {
                a.fillerStart = words.firstOrNull()?.let { SpeechMetrics.isFiller(it.text) } == true
                // czas ciszy od naciśnięcia przycisku do pierwszego dźwięku (nagranie jest przycinane, więc mierzy go rejestrator)
                if (a.breathDelay == null) a.breathDelay = words.firstOrNull()?.start
                val ok = a.breathDelay?.let { it in SpontaneousContent.BREATH_MIN_S..SpontaneousContent.BREATH_MAX_S } == true
                a.score = (if (ok) 50.0 else 0.0) + (if (!a.fillerStart) 30.0 else 0.0) +
                    (if (a.metrics.fillerCount == 0) 20.0 else 0.0)
                a.detail = a.question + (a.breathDelay?.let { tr(" | wdech %.1f s", " | breath %.1f s").format(it) } ?: "")
            }
            Task.OPENING -> {
                val first6 = content.take(6).joinToString(" ")
                a.boring = SpontaneousContent.BORING_OPENERS.filter { (" $first6 ").contains(" $it") }
                a.sceneStart = content.take(4).any { it in SpontaneousContent.SCENE_STARTERS }
                a.firstWord = content.take(6).joinToString(" ")
                a.score = when { a.boring.isEmpty() && a.sceneStart -> 100.0; a.boring.isEmpty() -> 70.0; else -> 20.0 }
                a.detail = tr("${a.header} | początek: ${a.firstWord}", "${a.header} | opening: ${a.firstWord}")
            }
            Task.SENSES -> {
                val hl = mutableSetOf<Int>()
                a.senseHits = SpontaneousContent.SENSES.map { sense ->
                    val found = mutableListOf<String>()
                    words.forEachIndexed { i, w ->
                        val n = WordMatcher.normalize(w.text)
                        if (sense.stems.any { n.startsWith(it) }) { hl += i; if (n !in found) found += n }
                    }
                    sense to found
                }
                a.highlighted = hl
                val covered = a.senseHits.count { it.second.isNotEmpty() }
                a.score = covered * 20.0
                a.detail = a.header + " | " + a.senseHits.filter { it.second.isNotEmpty() }.joinToString(", ") { it.first.name }
            }
            Task.SMALL_TALK -> {
                val prompt = WordMatcher.normalize(a.header).split(" ")
                a.newWords = content.filter { w ->
                    w.length >= 3 && w !in SpeechMetrics.FUNCTION_WORDS && w !in SpontaneousContent.QUESTION_WORDS &&
                        SpeechMetrics.keywordFound(w, prompt) == null
                }.distinct()
                val tail = content.takeLast(12)
                a.askedOpen = tail.any { it in SpontaneousContent.QUESTION_WORDS }
                a.asked = a.askedOpen || SpontaneousContent.askedYesNo(tail)
                a.score = minOf(40.0, a.newWords.size * 8.0) + (if (a.asked) 30.0 else 0.0) + (if (a.askedOpen) 30.0 else 0.0)
                a.detail = a.header
            }
            Task.OPEN_QUESTION -> {
                val c = content.dropWhile { it in byLang(setOf("a", "i", "no", "to"), setOf("so", "and", "well", "okay", "ok", "now")) }
                a.firstWord = c.firstOrNull() ?: ""
                a.askedOpen = a.firstWord in SpontaneousContent.OPEN_STARTERS
                a.score = when {
                    a.askedOpen && c.size >= 4 -> 100.0
                    a.askedOpen -> 70.0
                    else -> 20.0
                }
                a.detail = a.header + " → " + c.joinToString(" ")
            }
            Task.PUNCHLINE -> {
                val j = a.joke!!
                val first = WordMatcher.normalize(j.punch).split(" ").first()
                val idx = words.indices.lastOrNull { SpeechMetrics.keywordFound(first, listOf(words[it].text)) != null } ?: -1
                if (idx > 0) {
                    a.punchFound = true
                    a.highlighted = (idx until words.size).toSet()
                    a.punchGap = (words[idx].start - words[idx - 1].end).coerceAtLeast(0.0)
                    val pd = rmsDb(pcm, words[idx].start, words.last().end)
                    val sd = rmsDb(pcm, words.first().start, words[idx - 1].end)
                    if (pd != null && sd != null) a.punchDb = pd - sd
                }
                val pauseOk = a.punchGap?.let { it in 0.3..1.6 } == true
                val loudOk = a.punchDb?.let { it >= -3 } == true
                a.score = (if (pauseOk) 50.0 else 0.0) + (if (loudOk) 50.0 else 0.0)
                a.detail = j.punch + (a.punchGap?.let { tr(" | pauza %.2f s", " | pause %.2f s").format(it) } ?: tr(" | puenty nie rozpoznano", " | punchline not recognised"))
            }
            Task.BREVITY -> {
                a.brevityAll = a.brevityPrev + a.metrics.wordCount
                val targets = SpontaneousContent.BREVITY_TARGETS
                // trafność: średnie odchylenie od celu w procentach
                val dev = a.brevityAll.zip(targets).map { (n, t) -> kotlin.math.abs(n - t) * 100.0 / t }.average()
                a.score = (100 - dev).coerceAtLeast(0.0)
                a.detail = a.header + " | " + a.brevityAll.zip(targets).joinToString(", ") { (n, t) -> "$t→$n" }
            }
            Task.YES_AND -> {
                val content = spoken.map { WordMatcher.normalize(it) }.filter { !SpeechMetrics.isFiller(it) && it.isNotEmpty() }
                a.yesStart = if (Lang.EN) content.getOrNull(0) in setOf("yes", "yeah", "yep") && content.getOrNull(1) in setOf("and", "plus", "also")
                    else content.getOrNull(0) == "tak" && content.getOrNull(1) in setOf("i", "a", "oraz", "jeszcze", "do")
                a.butCount = content.count { it == byLang("ale", "but") }
                a.score = (if (a.yesStart) 50.0 else 0.0) + (if (a.butCount == 0) 50.0 else 0.0)
                a.detail = a.header
            }
            Task.SUMMARY -> {
                keywords(a.story?.keywords ?: emptyList())
                val content = spoken.map { WordMatcher.normalize(it) }.filter { !SpeechMetrics.isFiller(it) && it.isNotEmpty() }
                a.krotkoStart = if (Lang.EN) content.take(4).joinToString(" ").let { s ->
                        listOf("in short", "in a nutshell", "basically", "long story short", "to sum up", "in brief").any { s.startsWith(it) } }
                    else content.getOrNull(0)?.startsWith("krót") == true || content.getOrNull(0) == "w" &&
                    content.getOrNull(1)?.startsWith("skrócie") == true
                a.detail = tr("${a.header} | ${a.metrics.wordCount} słów | ", "${a.header} | ${a.metrics.wordCount} words | ") + a.detail
            }
            Task.WRONG_NAME -> {
                a.realNames = a.things.map { it.name }.distinct().filter { SpeechMetrics.keywordFound(it, spoken) != null }
                a.score = a.reactions.size.toDouble()
                val mean = if (a.reactions.isEmpty()) null else a.reactions.average() / 1000.0
                a.detail = tr("nazwane ${a.reactions.size}, zawahania ${a.skipped}", "named ${a.reactions.size}, hesitations ${a.skipped}") + (mean?.let { tr(", reakcja %.1f s", ", reaction %.1f s").format(it) } ?: "")
            }
        }
        return a
    }

    /** Elementy ekranu wyników – wspólne dla telefonu i komputera. */
    sealed class Item {
        class Line(val text: String, val size: Float, val tone: Tone, val bold: Boolean, val top: Int) : Item()
        class Segs(val segs: List<Seg>, val size: Float, val top: Int) : Item()
        class Card(val label: String, val value: String, val comment: String, val tone: Tone) : Item()
        /** Miejsce na wyniki analizy AI (składnia i sens) – przychodzą później, z internetu. */
        object Slot : Item()
    }

    /** Wyniki wypowiedzi: wynik zadania, „tak Cię zrozumiałem” i karty miar. */
    fun report(a: Analysis): List<Item> {
        val out = ArrayList<Item>()
        val m = a.metrics
        fun text(t: String, size: Float, tone: Tone = Tone.TEXT, bold: Boolean = false, top: Int = 0) { out += Item.Line(t, size, tone, bold, top) }
        fun segs(g: List<Seg>, size: Float, top: Int = 0) { out += Item.Segs(g, size, top) }
        fun card(label: String, value: String, comment: String, tone: Tone) { out += Item.Card(label, value, comment, tone) }

        text("${a.task.icon}  ${a.task.title}", 22f, Tone.ACCENT, bold = true)
        when (a.task) {
            Task.QUESTION -> text(a.question, 17f, Tone.SECONDARY)
            Task.CATEGORY -> text(tr("Kategoria: ${a.category}", "Category: ${a.category}"), 17f, Tone.SECONDARY)
            Task.RETELL -> text(tr("Historyjka: „${a.story?.title}”", "Story: “${a.story?.title}”"), 17f, Tone.SECONDARY)
            Task.STRUCTURE, Task.SELL, Task.SPINE, Task.BREVITY, Task.CALM_REPLY, Task.HUMOR, Task.OPENING, Task.SENSES, Task.I_MESSAGE ->
                text(a.header + if (a.planName.isNotEmpty()) tr("\nPlan: ${a.planName}", "\nPlan: ${a.planName}") else "", 17f, Tone.SECONDARY)
            Task.RALLY -> text(tr("Rozmówca: „${a.header}”", "They say: “${a.header}”"), 17f, Tone.SECONDARY)
            Task.WORD_INJECT -> text(tr("Temat: ${a.header}\nSłowa: ${a.words3.joinToString(", ")}", "Topic: ${a.header}\nWords: ${a.words3.joinToString(", ")}"), 17f, Tone.SECONDARY)
            Task.STORY_START, Task.SIMILAR, Task.EXPLAIN, Task.PRAISE -> text(a.header, 17f, Tone.SECONDARY)
            Task.MORAL -> text(tr("Temat: ${a.header}", "Topic: ${a.header}"), 17f, Tone.SECONDARY)
            Task.COMPLIMENT -> text(tr("Komplement: „${a.header}”", "Compliment: “${a.header}”"), 17f, Tone.SECONDARY)
            Task.PARAPHRASE -> text(tr("Rozmówca: „${a.header}”", "They say: “${a.header}”"), 17f, Tone.SECONDARY)
            Task.INTRODUCE -> text("${a.introKind}: ${a.header}", 17f, Tone.SECONDARY)
            Task.BREATH -> text(a.question, 17f, Tone.SECONDARY)
            Task.YES_AND -> text(tr("Pomysł: „${a.header}”", "Idea: “${a.header}”"), 17f, Tone.SECONDARY)
            Task.SUMMARY -> text(tr("Wypowiedź: „${a.header}”", "What they said: “${a.header}”"), 17f, Tone.SECONDARY)
            Task.SMALL_TALK -> text(tr("Zagajenie: „${a.header}”", "Opener: “${a.header}”"), 17f, Tone.SECONDARY)
            Task.OPEN_QUESTION -> text(tr("Zamiast: „${a.header}”", "Instead of: “${a.header}”"), 17f, Tone.SECONDARY)
            Task.PUNCHLINE -> text(a.header, 17f, Tone.SECONDARY)
            Task.AUTOMATIC -> text(a.header, 17f, Tone.SECONDARY)
            else -> {}
        }

        if (m.wordCount == 0) {
            text(tr("Nie rozpoznałem żadnych słów. Spróbuj mówić wyraźniej i bliżej mikrofonu.", "I did not recognise any words. Try speaking more clearly and closer to the microphone."), 20f, Tone.BAD, top = 12)
            return out
        }

        // --- wynik zadania ---
        when (a.task) {
            Task.STORY3, Task.RETELL, Task.WORD_INJECT -> {
                val found = a.keywordHits.count { it.second }
                val label = if (a.task == Task.RETELL) tr("Kluczowe informacje", "Key information") else tr("Użyte słowa", "Words used")
                text(tr("$label: $found z ${a.keywordHits.size}", "$label: $found of ${a.keywordHits.size}"), 24f,
                    if (found == a.keywordHits.size) Tone.GOOD else if (found * 2 >= a.keywordHits.size) Tone.WARN else Tone.BAD,
                    bold = true, top = 12)
                text(a.keywordHits.joinToString("   ") { (k, ok) -> (if (ok) "✅ " else "❌ ") + k }, 18f)
            }
            Task.LETTER -> {
                text(tr("Słowa na „${a.header}”: ${a.letterWords.size}", "Words starting with “${a.header}”: ${a.letterWords.size}"), 24f, Tone.GOOD, bold = true, top = 12)
                text(a.letterWords.joinToString(", ").ifEmpty { "—" }, 18f)
                if (a.otherWords.isNotEmpty()) text(tr("Inne słowa (nie na „${a.header}”): ${a.otherWords.take(10).joinToString(", ")}", "Other words (not “${a.header}”): ${a.otherWords.take(10).joinToString(", ")}"), 15f, Tone.SECONDARY, top = 4)
                text(tr("Dla porównania: wiele osób wymienia w minutę kilkanaście słów. Ważniejsze od wyniku jest to, żeby z tygodnia na tydzień szło łatwiej – zobaczysz to w „Postępach”.", "For comparison: many people name a dozen or more words in a minute. More important than the score is that it gets easier week by week – you will see this in “Progress”."),
                    14f, Tone.SECONDARY, top = 4)
            }
            Task.SPAN -> {
                text(tr("Najdłuższe powtórzone zdanie: ${a.score?.roundToInt() ?: 0} słów", "Longest sentence repeated: ${a.score?.roundToInt() ?: 0} words"), 24f, Tone.GOOD, bold = true, top = 12)
                a.spanLog.forEach { (sent, ok, heard) ->
                    text((if (ok) "✅ " else "➖ ") + "(${sent.split(" ").size}) $sent", 17f, if (ok) Tone.TEXT else Tone.WARN, top = 4)
                    if (!ok) text(tr("   usłyszałem: „$heard”", "   I heard: “$heard”"), 14f, Tone.SECONDARY)
                }
                text(tr("To ćwiczenie pamięci słuchowej i dokładności. Pomaga powtarzać zdanie w myślach, zanim zaczniesz mówić.", "This exercises auditory memory and accuracy. It helps to repeat the sentence in your head before you start speaking."),
                    14f, Tone.SECONDARY, top = 6)
            }
            Task.AUTOMATIC -> {
                val pct = a.score?.roundToInt() ?: 0
                text(tr("Poprawnie: $pct%", "Correct: $pct%"), 24f, if (pct >= 80) Tone.GOOD else Tone.WARN, bold = true, top = 12)
                segs(a.checks.map { c ->
                    Seg(c.word + "  ", when (c.status) {
                        SentenceMatcher.WordStatus.OK -> Tone.GOOD
                        SentenceMatcher.WordStatus.UNCLEAR -> Tone.WARN
                        else -> Tone.BAD
                    })
                }, 19f, top = 4)
                text(tr("Zielone – wyraźnie, pomarańczowe – niewyraźnie, czerwone – pominięte lub inne słowo.", "Green – clear, orange – unclear, red – missed or a different word."), 14f, Tone.SECONDARY)
            }
            Task.CATEGORY -> {
                text(tr("Wymieniono: ${a.categoryWords.size} różnych słów", "Named: ${a.categoryWords.size} different words"), 24f, Tone.GOOD, bold = true, top = 12)
                text(a.categoryWords.joinToString(", "), 18f)
                text(tr("Aplikacja nie sprawdza, czy słowa pasują do kategorii – liczy różne słowa.", "The app does not check whether the words fit the category – it counts different words."), 14f, Tone.SECONDARY)
            }
            Task.PICTURE -> text(tr("Opis: ${m.wordCount} słów, w tym ${m.uniqueWords} różnych", "Description: ${m.wordCount} words, ${m.uniqueWords} of them different"), 22f, Tone.GOOD, bold = true, top = 12)
            Task.QUESTION -> text(tr("Odpowiedź: ${m.wordCount} słów w ${m.durationSec.roundToInt()} s", "Answer: ${m.wordCount} words in ${m.durationSec.roundToInt()} s"), 22f, Tone.GOOD, bold = true, top = 12)
            Task.STRUCTURE, Task.SELL, Task.SPINE -> stepResults(a, out)
            Task.HUMOR -> {
                stepResults(a, out)
                text(tr("Śmieszy najczęściej to, co prawdziwe i znajome, powiedziane krótko – z najważniejszym słowem na samym końcu zdania.", "What makes people laugh is usually something true and familiar, said briefly – with the key word at the very end of the sentence."),
                    15f, Tone.SECONDARY, top = 4)
            }
            Task.CALM_REPLY -> {
                stepResults(a, out)
                text(if (a.hot.isEmpty()) tr("✅ Żadnego zwrotu, który dolewa oliwy do ognia.", "✅ No phrases that add fuel to the fire.")
                    else tr("➖ Padło: ${a.hot.joinToString(", ") { "„$it”" }}. Takie zwroty zwykle jeszcze bardziej denerwują.", "➖ You said: ${a.hot.joinToString(", ") { "“$it”" }}. Phrases like this usually make people even angrier."),
                    19f, if (a.hot.isEmpty()) Tone.GOOD else Tone.WARN, top = 8)
                if (a.good.isNotEmpty()) text(tr("✅ Dobre zwroty: ${a.good.joinToString(", ") { "„$it”" }}", "✅ Good phrases: ${a.good.joinToString(", ") { "“$it”" }}"), 17f, Tone.GOOD)
                else text(tr("Spróbuj: „Rozumiem, że…”, „Upewnię się, czy dobrze rozumiem…”, „Proponuję…”.", "Try: “I understand that…”, “Let me make sure I understand…”, “I suggest…”."), 16f, Tone.SECONDARY)
                a.loudOverZone?.let { d ->
                    text(if (d > 6) tr("➖ Głos był podniesiony (o ${d.roundToInt()} dB ponad Twoją zieloną strefę). Spokojny, równy ton uspokaja rozmówcę.", "➖ Your voice was raised (${d.roundToInt()} dB above your green zone). A calm, even tone calms the other person.")
                        else tr("✅ Głos spokojny – w Twojej zwykłej głośności.", "✅ Calm voice – at your usual loudness."), 17f, if (d > 6) Tone.WARN else Tone.GOOD)
                }
            }
            Task.STORY_START -> {
                text(tr("Historia: ${m.wordCount} słów w ${m.durationSec.roundToInt()} s", "Story: ${m.wordCount} words in ${m.durationSec.roundToInt()} s"), 22f, Tone.GOOD, bold = true, top = 12)
                text(tr("Dobra historia ma zwrot akcji i zakończenie. Czy słuchacz wie, jak to się skończyło?", "A good story has a twist and an ending. Does the listener know how it ended?"), 15f, Tone.SECONDARY, top = 4)
            }
            Task.MORAL -> {
                stepResults(a, out)
                text(tr("Historia z morałem trafia do słuchacza, gdy wniosek wynika z konkretnej sytuacji – nie z ogólników.", "A story with a moral works when the lesson comes from a specific situation – not from generalities."), 15f, Tone.SECONDARY, top = 4)
            }
            Task.SIMILAR -> {
                text(tr("Podobieństwa: ${a.similarHits}", "Similarities: ${a.similarHits}"), 24f, if (a.similarHits >= 3) Tone.GOOD else Tone.WARN, bold = true, top = 12)
                text(if (a.similarHits >= 3) tr("Świetnie – skojarzenia płyną. Takie „mosty” między tematami przydają się, gdy w rozmowie trzeba szybko coś dopowiedzieć.", "Great – the associations are flowing. These “bridges” between topics help when you need to add something quickly in a conversation.")
                    else tr("Spróbuj zaczynać zdania od „Oba…”, „Tak samo jak…”, „Też…” – łatwiej wtedy znaleźć kolejne podobieństwa.", "Try starting sentences with “Both…”, “Just like…”, “Also…” – it makes it easier to find more similarities."), 17f)
                text(tr("Aplikacja liczy zwroty podobieństwa (oba, też, tak samo, podobnie…), a nie sprawdza ich sensu.", "The app counts similarity phrases (both, also, the same, similar…), it does not check whether they make sense."), 14f, Tone.SECONDARY, top = 4)
            }
            Task.FLOW -> {
                text(tr("Mówiłeś %d s", "You spoke for %d s").format(m.durationSec.roundToInt()), 24f,
                    if (m.durationSec >= SpontaneousContent.FLOW_TARGET_S * 0.8) Tone.GOOD else Tone.WARN, bold = true, top = 12)
                text(if (m.longPauseCount == 0) tr("✅ Bez długich przerw – myśli płynęły.", "✅ No long pauses – your thoughts were flowing.") else tr("➖ Długie przerwy (≥ 2 s): ${m.longPauseCount}. Gdy brakuje słów, powiedz po prostu, co widzisz najbliżej.", "➖ Long pauses (≥ 2 s): ${m.longPauseCount}. When words run out, just say what you see closest to you."),
                    18f, if (m.longPauseCount == 0) Tone.GOOD else Tone.WARN)
                text(if (m.fillerCount <= 2) tr("✅ Mało „yyy” i wtrąceń.", "✅ Few “um”s and fillers.") else tr("➖ Wtrąceń: ${m.fillerCount}. Zamiast „yyy” zrób krótką cichą pauzę.", "➖ Fillers: ${m.fillerCount}. Instead of “um”, make a short silent pause."),
                    18f, if (m.fillerCount <= 2) Tone.GOOD else Tone.WARN)
                text(tr("To ćwiczenie rozgrzewa „połączenie” między myśleniem a mówieniem – nie liczy się treść, tylko płynność.", "This exercise warms up the “connection” between thinking and speaking – content does not matter, only fluency."), 15f, Tone.SECONDARY, top = 4)
            }
            Task.EXPLAIN -> {
                text(if (a.orderWords.size >= 2) tr("✅ Kroki po kolei: ${a.orderWords.joinToString(", ") { "„$it”" }}", "✅ Steps in order: ${a.orderWords.joinToString(", ") { "“$it”" }}")
                    else tr("➖ Mało słów porządkujących. Dodaj „najpierw”, „potem”, „na koniec” – słuchacz łatwiej nadąży.", "➖ Few sequencing words. Add “first”, “then”, “finally” – the listener will follow more easily."),
                    21f, if (a.orderWords.size >= 2) Tone.GOOD else Tone.WARN, bold = true, top = 12)
                text(when {
                    m.wordCount < 25 -> tr("Bardzo krótko – czy ktoś, kto robi to pierwszy raz, wiedziałby, co zrobić?", "Very short – would someone doing this for the first time know what to do?")
                    m.wordCount > 160 -> tr("Dość długo – spróbuj samych najważniejszych kroków.", "Quite long – try just the most important steps.")
                    else -> tr("Dobra długość: ${m.wordCount} słów.", "Good length: ${m.wordCount} words.")
                }, 17f)
                text(tr("Sprawdź też: czy pierwsze zdanie mówi, o co chodzi? Czy nie było trudnych słów, które trzeba by tłumaczyć?", "Also check: does the first sentence say what it is about? Were there any difficult words that would need explaining?"), 15f, Tone.SECONDARY, top = 4)
            }
            Task.COMPLIMENT -> {
                text(if (a.thanked) tr("✅ Podziękowałeś", "✅ You said thank you") else tr("➖ Zacznij od „Dziękuję” – to najprostsza i najlepsza odpowiedź.", "➖ Start with “Thank you” – it is the simplest and best answer."),
                    21f, if (a.thanked) Tone.GOOD else Tone.WARN, bold = true, top = 12)
                text(if (a.dismiss.isEmpty()) tr("✅ Bez zbywania – przyjąłeś miłe słowa.", "✅ No brushing it off – you accepted the kind words.")
                    else tr("➖ Padło: ${a.dismiss.joinToString(", ") { "„$it”" }}. Zbywanie komplementu mówi rozmówcy, że jego zdanie się nie liczy.", "➖ You said: ${a.dismiss.joinToString(", ") { "“$it”" }}. Brushing off a compliment tells the other person their opinion does not count."),
                    18f, if (a.dismiss.isEmpty()) Tone.GOOD else Tone.WARN)
                if (a.counter) text(tr("➖ Odwzajemniony komplement („Ty też…”) często brzmi jak grzecznościowy odruch. Lepiej dopowiedz coś od siebie.", "➖ Returning the compliment (“You too…”) often sounds like a polite reflex. Better to add something of your own."), 17f, Tone.WARN)
                text(if (m.wordCount >= 6 || a.asked) tr("✅ Pociągnąłeś rozmowę dalej.", "✅ You kept the conversation going.") else tr("Dodaj jedno zdanie: skąd to masz, jak to zrobiłeś – rozmowa pójdzie dalej.", "Add one sentence: where you got it, how you did it – the conversation will carry on."),
                    17f, if (m.wordCount >= 6 || a.asked) Tone.GOOD else Tone.TEXT)
            }
            Task.PRAISE -> {
                text(if (a.effect) tr("✅ Powiedziałeś, co to dla Ciebie znaczyło", "✅ You said what it meant to you") else tr("➖ Dodaj efekt: „Dzięki temu…”, „Bardzo mi to pomogło, bo…”.", "➖ Add the effect: “Thanks to that…”, “It really helped me because…”."),
                    21f, if (a.effect) Tone.GOOD else Tone.WARN, bold = true, top = 12)
                text(if (a.specific.isNotEmpty()) tr("✅ Konkretnie – nazwałeś, co ktoś zrobił (${a.specific.take(3).joinToString(", ")}).", "✅ Specific – you named what they did (${a.specific.take(3).joinToString(", ")}).")
                    else tr("➖ Nazwij dokładnie, co ktoś zrobił – konkretna pochwała cieszy bardziej niż „super”.", "➖ Say exactly what they did – specific praise means more than “great”."),
                    18f, if (a.specific.isNotEmpty()) Tone.GOOD else Tone.WARN)
                if (a.thanked) text(tr("✅ Było podziękowanie.", "✅ You said thank you."), 17f, Tone.GOOD)
            }
            Task.RALLY -> {
                stepResults(a, out)
                text(if (a.newWords.size >= 5) tr("✅ Dorzuciłeś coś od siebie", "✅ You added something of your own") else tr("➖ Mało od siebie – opowiedz choć jedno zdanie o swoim doświadczeniu", "➖ Not much of your own – share at least one sentence about your experience"),
                    20f, if (a.newWords.size >= 5) Tone.GOOD else Tone.WARN, bold = true, top = 8)
                text(when {
                    a.askedOpen -> tr("✅ Piłeczka odbita – pytanie zaprasza do dalszej rozmowy.", "✅ Ball returned – your question invites more conversation.")
                    a.asked -> tr("➖ Było pytanie na „tak/nie”. Spróbuj „Jak…”, „Co…”, „Dlaczego…” – wtedy rozmówca opowie więcej.", "➖ That was a yes/no question. Try “How…”, “What…”, “Why…” – then the other person will tell you more.")
                    else -> tr("➖ Na końcu zabrakło pytania – piłeczka została po Twojej stronie.", "➖ No question at the end – the ball stayed on your side.")
                }, 18f, if (a.askedOpen) Tone.GOOD else Tone.WARN)
                text(tr("Dobra rozmowa idzie w obie strony: reakcja, coś od siebie, pytanie. Wtedy nikt nie musi „ciągnąć” jej sam.", "A good conversation goes both ways: a reaction, something of your own, a question. Then nobody has to “carry” it alone."),
                    15f, Tone.SECONDARY, top = 4)
            }
            Task.I_MESSAGE -> {
                stepResults(a, out)
                text(if (a.hot.isEmpty()) tr("✅ Bez oskarżeń – mówiłeś o faktach i o sobie.", "✅ No accusations – you spoke about facts and about yourself.")
                    else tr("➖ Padło: ${a.hot.joinToString(", ") { "„$it”" }}. Takie słowa brzmią jak zarzut – rozmówca zaczyna się bronić zamiast słuchać.", "➖ You said: ${a.hot.joinToString(", ") { "“$it”" }}. Words like these sound like blame – the other person gets defensive instead of listening."),
                    19f, if (a.hot.isEmpty()) Tone.GOOD else Tone.WARN, top = 8)
                if (a.good.isNotEmpty()) text(tr("✅ Dobre zwroty: ${a.good.joinToString(", ") { "„$it”" }}", "✅ Good phrases: ${a.good.joinToString(", ") { "“$it”" }}"), 17f, Tone.GOOD)
                else text(tr("Spróbuj: „Przeszkadza mi, kiedy…”, „Martwi mnie…”, „Czy mógłbyś…?”.", "Try: “It bothers me when…”, “I’m worried that…”, “Could you…?”."), 16f, Tone.SECONDARY)
                a.loudOverZone?.let { d ->
                    text(if (d > 6) tr("➖ Głos był podniesiony (o ${d.roundToInt()} dB ponad Twoją zieloną strefę). Spokojny ton pomaga drugiej stronie usłyszeć prośbę.", "➖ Your voice was raised (${d.roundToInt()} dB above your green zone). A calm tone helps the other person hear your request.")
                        else tr("✅ Głos spokojny – w Twojej zwykłej głośności.", "✅ Calm voice – at your usual loudness."), 17f, if (d > 6) Tone.WARN else Tone.GOOD)
                }
            }
            Task.INTRODUCE -> {
                text(if (a.introduced.isNotEmpty()) tr("✅ Przedstawiłeś się („${a.introduced}…”)", "✅ You introduced yourself (“${a.introduced}…”)") else tr("➖ Nie usłyszałem, jak się nazywasz – dodaj „Nazywam się…” albo „Jestem…”.", "➖ I did not hear your name – add “My name is…” or “I’m…”."),
                    21f, if (a.introduced.isNotEmpty()) Tone.GOOD else Tone.WARN, bold = true, top = 12)
                text(if (a.greeted.isNotEmpty()) tr("✅ Dobre otwarcie: „${a.greeted}…”", "✅ Good opening: “${a.greeted}…”") else tr("➖ Zacznij od powitania albo „Przepraszam, …” – to sygnał, że chcesz porozmawiać.", "➖ Start with a greeting or “Excuse me, …” – it signals that you want to talk."),
                    18f, if (a.greeted.isNotEmpty()) Tone.GOOD else Tone.WARN)
                if (a.fillerStart) text(tr("➖ Pierwsze było „yyy”. Weź wdech i zacznij od razu od słów – brzmi to pewniej.", "➖ You started with “um”. Take a breath and start straight with words – it sounds more confident."), 18f, Tone.WARN)
                a.loudOverZone?.let { d ->
                    text(if (d < -4) tr("➖ Trochę za cicho (o ${(-d).roundToInt()} dB poniżej Twojej zwykłej głośności). Pierwsze słowa mów pewnie – tak, by rozmówca się odwrócił.", "➖ A bit too quiet (${(-d).roundToInt()} dB below your usual loudness). Say the first words confidently – so the other person turns around.")
                        else tr("✅ Głośno i pewnie.", "✅ Loud and confident."), 17f, if (d < -4) Tone.WARN else Tone.GOOD)
                }
                text(tr("Wskazówka: ${a.example}", "Tip: ${a.example}"), 15f, Tone.SECONDARY, top = 4)
            }
            Task.PARAPHRASE -> {
                text(if (a.paraStart.isNotEmpty()) tr("✅ Zacząłeś od sprawdzenia: „${a.paraStart}…”", "✅ You started by checking: “${a.paraStart}…”")
                    else tr("➖ Zacznij od „Jeśli dobrze rozumiem…” albo „Czyli…” – rozmówca słyszy, że słuchasz.", "➖ Start with “If I understand correctly…” or “So…” – the other person hears that you are listening."),
                    21f, if (a.paraStart.isNotEmpty()) Tone.GOOD else Tone.WARN, bold = true, top = 12)
                text(when {
                    a.askedOpen -> tr("✅ Pytanie, które pogłębia temat.", "✅ A question that goes deeper.")
                    a.asked -> tr("➖ Pytanie na „tak/nie”. Spróbuj „Co…”, „Jak…”, „Czego…” – dowiesz się więcej.", "➖ A yes/no question. Try “What…”, “How…”, “Why…” – you will learn more.")
                    else -> tr("➖ Zabrakło pytania na końcu.", "➖ No question at the end.")
                }, 18f, if (a.askedOpen) Tone.GOOD else Tone.WARN)
                text(if (a.copied > 0.6) tr("➖ Dużo słów powtórzonych dosłownie. Spróbuj powiedzieć to samo swoimi słowami – tak sprawdzasz, czy naprawdę zrozumiałeś.", "➖ Many words repeated word for word. Try to say the same thing in your own words – that is how you check you really understood.")
                    else tr("✅ Własnymi słowami.", "✅ In your own words."), 17f, if (a.copied > 0.6) Tone.WARN else Tone.GOOD)
                text(tr("Parafraza to najprostszy sposób, by pokazać, że słuchasz – i by wyłapać nieporozumienie, zanim urośnie.", "Paraphrasing is the simplest way to show you are listening – and to catch a misunderstanding before it grows."),
                    15f, Tone.SECONDARY, top = 4)
            }
            Task.BREATH -> {
                val d = a.breathDelay
                val ok = d != null && d in SpontaneousContent.BREATH_MIN_S..SpontaneousContent.BREATH_MAX_S
                text(if (d == null) tr("Nie rozpoznałem początku odpowiedzi.", "I did not recognise the start of the answer.") else tr("Przerwa na wdech: %.1f s", "Pause for a breath: %.1f s").format(d), 24f,
                    if (ok) Tone.GOOD else Tone.WARN, bold = true, top = 12)
                text(when {
                    d == null -> ""
                    d < SpontaneousContent.BREATH_MIN_S -> tr("Za szybko – odpowiedź ruszyła, zanim zdążyłeś spokojnie nabrać powietrza. Daj sobie sekundę lub dwie.", "Too fast – you started answering before you had time to take a calm breath. Give yourself a second or two.")
                    d > SpontaneousContent.BREATH_MAX_S -> tr("Długa przerwa – wystarczy jeden spokojny wdech, potem mów.", "A long pause – one calm breath is enough, then speak.")
                    else -> tr("W sam raz – spokojny wdech i dopiero potem słowa.", "Just right – a calm breath and only then words.")
                }, 17f)
                text(if (a.fillerStart) tr("➖ Odpowiedź zaczęła się od „yyy”. Wdech zamiast „yyy” – cisza brzmi pewniej niż wypełniacz.", "➖ The answer started with “um”. A breath instead of “um” – silence sounds more confident than a filler.")
                    else tr("✅ Bez „yyy” na początku.", "✅ No “um” at the start."), 18f, if (a.fillerStart) Tone.WARN else Tone.GOOD)
                text(tr("Krótka cisza przed odpowiedzią nie jest błędem – słuchacz odbiera ją jako namysł i spokój.", "A short silence before answering is not a mistake – listeners hear it as thoughtfulness and calm."), 15f, Tone.SECONDARY, top = 4)
            }
            Task.OPENING -> {
                text(if (a.boring.isEmpty()) tr("✅ Bez nudnego wstępu", "✅ No boring introduction") else tr("➖ Wstęp zabrał pierwsze sekundy: ${a.boring.joinToString(", ") { "„$it”" }}", "➖ The introduction took the first seconds: ${a.boring.joinToString(", ") { "“$it”" }}"),
                    21f, if (a.boring.isEmpty()) Tone.GOOD else Tone.WARN, bold = true, top = 12)
                text(if (a.sceneStart) tr("✅ Zacząłeś od sceny – czasu, miejsca albo akcji.", "✅ You started with a scene – a time, a place or an action.")
                    else tr("Spróbuj zacząć od „Kiedy…”, „Było…”, „Pewnego dnia…” – słuchacz od razu jest w środku historii.", "Try starting with “When…”, “It was…”, “One day…” – the listener is right inside the story."), 18f,
                    if (a.sceneStart) Tone.GOOD else Tone.TEXT)
                text(tr("Twój początek: „${a.firstWord}…”", "Your opening: “${a.firstWord}…”"), 16f, Tone.SECONDARY)
            }
            Task.SENSES -> {
                val covered = a.senseHits.count { it.second.isNotEmpty() }
                text(tr("Zmysły w opisie: $covered z 5", "Senses in the description: $covered of 5"), 24f, if (covered >= 3) Tone.GOOD else Tone.WARN, bold = true, top = 12)
                a.senseHits.forEach { (sense, found) ->
                    text(if (found.isEmpty()) "➖ ${sense.icon} ${sense.name}" else "✅ ${sense.icon} ${sense.name}: ${found.take(5).joinToString(", ")}",
                        18f, if (found.isEmpty()) Tone.SECONDARY else Tone.TEXT)
                }
                text(tr("Im więcej zmysłów, tym wyraźniejszy „film” w głowie słuchacza. Najczęściej brakuje zapachu i dotyku.", "The more senses, the clearer the “film” in the listener’s head. Smell and touch are most often missing."), 15f, Tone.SECONDARY, top = 4)
            }
            Task.SMALL_TALK -> {
                text(if (a.newWords.size >= 5) tr("✅ Dorzuciłeś coś od siebie", "✅ You added something of your own") else tr("➖ Mało od siebie – to było trochę jak lustro", "➖ Not much of your own – it was a bit like a mirror"),
                    21f, if (a.newWords.size >= 5) Tone.GOOD else Tone.WARN, bold = true, top = 12)
                text(when {
                    a.askedOpen -> tr("✅ Zakończyłeś pytaniem, które zaprasza do opowieści.", "✅ You ended with a question that invites a story.")
                    a.asked -> tr("➖ Było pytanie na „tak/nie”. Spróbuj „Co…”, „Jak…”, „Dlaczego…”.", "➖ That was a yes/no question. Try “What…”, “How…”, “Why…”.")
                    else -> tr("➖ Na końcu zabrakło pytania – oddaj rozmówcy głos.", "➖ No question at the end – give the other person a turn.")
                }, 18f, if (a.askedOpen) Tone.GOOD else Tone.WARN)
            }
            Task.OPEN_QUESTION -> {
                text(if (a.askedOpen) tr("✅ Pytanie otwarte (zaczyna się od „${a.firstWord}”)", "✅ Open question (starts with “${a.firstWord}”)")
                    else tr("➖ To wciąż pytanie zamknięte", "➖ It is still a closed question") + (if (a.firstWord.isNotEmpty()) tr(" (zaczyna się od „${a.firstWord}”)", " (starts with “${a.firstWord}”)") else ""),
                    21f, if (a.askedOpen) Tone.GOOD else Tone.WARN, bold = true, top = 12)
                text(tr("Przykład: „${a.example}”", "Example: “${a.example}”"), 18f, top = 4)
            }
            Task.PUNCHLINE -> {
                if (!a.punchFound) text(tr("Nie rozpoznałem puenty. Przeczytaj cały żart wyraźnie, do końca.", "I did not recognise the punchline. Read the whole joke clearly, to the end."), 20f, Tone.WARN, top = 12)
                a.punchGap?.let { g ->
                    val ok = g in 0.3..1.6
                    text(tr("Pauza przed puentą: %.1f s", "Pause before the punchline: %.1f s").format(g), 22f, if (ok) Tone.GOOD else Tone.WARN, bold = true, top = 12)
                    text(when {
                        g < 0.3 -> tr("Za krótko – puenta „zlewa się” ze wstępem. Zatrzymaj się na pół sekundy.", "Too short – the punchline “blends” into the setup. Stop for half a second.")
                        g > 1.6 -> tr("Trochę za długo – słuchacz może pomyśleć, że to koniec.", "A bit too long – the listener may think it is over.")
                        else -> tr("W sam raz – słuchacz zdążył zgadywać, co będzie dalej.", "Just right – the listener had time to guess what comes next.")
                    }, 17f)
                }
                a.punchDb?.let { d ->
                    text(if (d >= -3) tr("✅ Puenta wyraźna, nie ciszej niż reszta.", "✅ Clear punchline, not quieter than the rest.") else tr("➖ Puenta o ${(-d).roundToInt()} dB ciszej – najważniejsze słowo powiedz pewnie.", "➖ Punchline ${(-d).roundToInt()} dB quieter – say the key word confidently."),
                        18f, if (d >= -3) Tone.GOOD else Tone.WARN)
                }
            }
            Task.BREVITY -> {
                text(tr("Krócej i krócej", "Shorter and shorter"), 24f, Tone.GOOD, bold = true, top = 12)
                val targets = SpontaneousContent.BREVITY_TARGETS
                a.brevityAll.zip(targets).forEachIndexed { i, (n, t) ->
                    val ok = kotlin.math.abs(n - t) <= maxOf(3, t / 4)
                    text(tr("${if (ok) "✅" else "➖"} Runda ${i + 1}: cel ok. $t słów → $n", "${if (ok) "✅" else "➖"} Round ${i + 1}: target about $t words → $n"), 19f, if (ok) Tone.TEXT else Tone.WARN)
                }
                val last = a.brevityAll.lastOrNull() ?: 0
                text(when {
                    last <= 16 -> tr("Udało się zmieścić sedno w kilkunastu słowach – tak brzmi dobra, krótka odpowiedź.", "You fitted the essence into a dozen or so words – that is what a good, short answer sounds like.")
                    else -> tr("Ostatnia wersja wyszła dłuższa. Zostaw tylko to, bez czego słuchacz by nie zrozumiał.", "The last version came out longer. Keep only what the listener could not understand without.")
                }, 16f, top = 6)
                text(tr("Poniżej – ostatnia, najkrótsza wersja.", "Below – the last, shortest version."), 14f, Tone.SECONDARY)
            }
            Task.YES_AND -> {
                text(if (a.yesStart) tr("✅ Zacząłeś od „Tak, i…”", "✅ You started with “Yes, and…”") else tr("➖ Spróbuj zacząć dokładnie od „Tak, i…”", "➖ Try starting exactly with “Yes, and…”"), 21f,
                    if (a.yesStart) Tone.GOOD else Tone.WARN, bold = true, top = 12)
                text(if (a.butCount == 0) tr("✅ Ani jednego „ale” – pomysł przyjęty i rozwinięty.", "✅ Not a single “but” – the idea was accepted and developed.")
                    else tr("➖ „Ale” padło ${a.butCount} ${if (a.butCount == 1) "raz" else "razy"} – zamiast hamować, spróbuj dodać.", "➖ You said “but” ${a.butCount} ${if (a.butCount == 1) "time" else "times"} – instead of braking, try adding."), 19f,
                    if (a.butCount == 0) Tone.GOOD else Tone.WARN)
                text(tr("„Tak, i…” uczy przyjmować to, co mówi rozmówca, i budować na tym – rozmowa płynie dalej, a nam łatwiej coś dopowiedzieć.", "“Yes, and…” teaches you to accept what the other person says and build on it – the conversation flows and it is easier to add something."),
                    15f, Tone.SECONDARY, top = 4)
            }
            Task.SUMMARY -> {
                val found = a.keywordHits.count { it.second }
                val n = a.metrics.wordCount
                text(tr("Najważniejsze informacje: $found z ${a.keywordHits.size}", "Key information: $found of ${a.keywordHits.size}"), 22f,
                    if (found * 3 >= a.keywordHits.size * 2) Tone.GOOD else Tone.WARN, bold = true, top = 12)
                text(a.keywordHits.joinToString("   ") { (k, ok) -> (if (ok) "✅ " else "❌ ") + k }, 18f)
                text(if (n <= 25) tr("✅ Długość: $n słów – zwięźle.", "✅ Length: $n words – concise.") else tr("➖ Długość: $n słów – spróbuj zmieścić się w jednym zdaniu (do ok. 25 słów).", "➖ Length: $n words – try to fit it into one sentence (up to about 25 words)."),
                    19f, if (n <= 25) Tone.GOOD else Tone.WARN, top = 6)
                if (!a.krotkoStart) text(tr("Wskazówka: zacznij od „Krótko mówiąc…” – to pomaga od razu przejść do sedna.", "Tip: start with “In short…” – it helps you get straight to the point."), 15f, Tone.SECONDARY)
            }
            Task.WRONG_NAME -> {
                text(tr("Nazwane przedmioty: ${a.reactions.size}", "Objects named: ${a.reactions.size}"), 24f, Tone.GOOD, bold = true, top = 12)
                if (a.reactions.isNotEmpty()) {
                    val mean = a.reactions.average() / 1000.0
                    text(tr("Średni czas do pierwszego słowa: %.1f s", "Average time to first word: %.1f s").format(mean), 19f,
                        if (mean <= 1.5) Tone.GOOD else Tone.WARN)
                }
                if (a.skipped > 0) text(tr("Zawahania (ponad 5 s ciszy): ${a.skipped}", "Hesitations (over 5 s of silence): ${a.skipped}"), 19f, Tone.WARN)
                if (a.realNames.isNotEmpty()) text(tr("Wyrwały się prawdziwe nazwy: ${a.realNames.joinToString(", ")} – to normalne, mózg lubi utarte ścieżki 🙂", "Real names slipped out: ${a.realNames.joinToString(", ")} – that is normal, the brain likes familiar paths 🙂"),
                    17f, Tone.SECONDARY, top = 4)
                text(tr("Ta zabawa uczy wyłączać wewnętrznego cenzora. Im mniej oceniasz, tym szybciej mówisz – w zwykłej rozmowie też.", "This game teaches you to switch off your inner censor. The less you judge, the faster you speak – in everyday conversation too."),
                    15f, Tone.SECONDARY, top = 4)
            }
        }

        // --- tak Cię zrozumiałem ---
        text(tr("Tak Cię zrozumiałem:", "This is what I understood:"), 18f, bold = true, top = 16)
        segs(a.words.mapIndexed { i, w ->
            val unsure = i in m.lowConfidenceWords || w.text.contains("[unk]")
            val hl = i in a.highlighted
            Seg(w.text.replace("[unk]", "…") + " ",
                when {
                    SpeechMetrics.isFiller(w.text) -> Tone.SECONDARY
                    unsure -> Tone.WARN
                    hl -> Tone.ACCENT
                    else -> Tone.TEXT
                }, bold = hl, underline = unsure && !SpeechMetrics.isFiller(w.text))
        }, 19f)
        text(tr("Pomarańczowe, podkreślone – słowa rozpoznane niepewnie (prawdopodobnie niewyraźne).", "Orange, underlined – words recognised with low confidence (probably unclear)."), 14f, Tone.SECONDARY)

        if (a.llmSlot) out += Item.Slot

        if (a.task == Task.WRONG_NAME) {
            text(tr("Wyniki zapisano – porównasz je na ekranie „Postępy”.", "Results saved – you can compare them on the “Progress” screen."), 14f, Tone.SECONDARY, top = 12)
            return out
        }

        // --- miary ---
        text(tr("Jak mówiłeś:", "How you spoke:"), 18f, bold = true, top = 16)

        m.clarityPct?.let { c ->
            card(tr("Zrozumiałość", "Intelligibility"), "$c%",
                when {
                    c >= 85 -> tr("Większość słów była wyraźna.", "Most words were clear.")
                    c >= 65 -> tr("Część słów była niewyraźna – zwróć uwagę na podkreślone słowa.", "Some words were unclear – look at the underlined words.")
                    else -> tr("Dużo słów było niewyraźnych. Mów wolniej i mocniej otwieraj usta.", "Many words were unclear. Speak more slowly and open your mouth more.")
                },
                if (c >= 85) Tone.GOOD else if (c >= 65) Tone.WARN else Tone.BAD)
        }

        m.loudnessDb?.let { db ->
            val drop = listOfNotNull(m.fadeDb?.takeIf { it >= 4 }?.let { tr("pod koniec wypowiedzi głos cichnie o ${it.roundToInt()} dB", "your voice fades by ${it.roundToInt()} dB towards the end") },
                m.phraseEndDropDb?.takeIf { it >= 4 }?.let { tr("końcówki zdań są ciszej o ${it.roundToInt()} dB", "sentence endings are ${it.roundToInt()} dB quieter") })
            val levelText = when {
                db < -38 -> tr("Cicho – mów głośniej, jakbyś mówił do kogoś w drugim końcu pokoju.", "Quiet – speak louder, as if talking to someone across the room.")
                db > -18 -> tr("Głośno.", "Loud.")
                else -> tr("Dobra głośność.", "Good loudness.")
            }
            card(tr("Głośność", "Loudness"), "${db.roundToInt()} dB",
                levelText + if (drop.isNotEmpty()) tr(" Uwaga: ", " Note: ") + drop.joinToString("; ") + "." else tr(" Głos równy do końca.", " Voice steady to the end."),
                if (db < -38 || drop.isNotEmpty()) Tone.WARN else Tone.GOOD)
        }

        val rate = m.speechRate
        card(tr("Tempo", "Pace"), tr("%.1f sylaby/s", "%.1f syllables/s").format(rate),
            when {
                rate < 2.5 -> tr("Wolno (w tym przerwy). Bez przerw: %.1f syl/s.", "Slow (including pauses). Without pauses: %.1f syl/s.").format(m.articulationRate)
                rate > 5.0 -> tr("Szybko – spróbuj zwolnić, mowa będzie wyraźniejsza.", "Fast – try slowing down, your speech will be clearer.")
                else -> tr("Dobre tempo. Bez przerw: %.1f syl/s.", "Good pace. Without pauses: %.1f syl/s.").format(m.articulationRate)
            },
            if (rate in 2.5..5.0) Tone.GOOD else Tone.WARN)

        card(tr("Przerwy", "Pauses"), tr("${m.pauseCount} (%.0f na minutę)", "${m.pauseCount} (%.0f per minute)").format(m.pausesPerMinute),
            buildString {
                append(tr("Średnio %.1f s.", "Average %.1f s.").format(m.meanPauseSec))
                if (m.longPauseCount > 0) append(tr(" Długich przerw (≥ 2 s): ${m.longPauseCount}.", " Long pauses (≥ 2 s): ${m.longPauseCount}."))
                if (m.fillerCount > 0) append(tr(" Wtrąceń „yyy/eee”: ${m.fillerCount}.", " “Um/uh” fillers: ${m.fillerCount}."))
            },
            if (m.longPauseCount >= 3 || m.fillerCount >= 5) Tone.WARN else Tone.GOOD)

        if (m.verbalFillers.isNotEmpty()) {
            val total = m.verbalFillers.values.sum()
            card(tr("Protezy językowe", "Filler words"), "$total",
                m.verbalFillers.entries.joinToString(", ") { "“${it.key}” ×${it.value}" } +
                    tr(". Zamiast nich zrób krótką pauzę – brzmi pewniej i daje czas na oddech.", ". Make a short pause instead – it sounds more confident and gives you time to breathe."),
                if (total >= 3) Tone.WARN else Tone.GOOD)
        }

        m.pitchRangeSt?.let { st ->
            card(tr("Melodia", "Melody"), tr("%.1f półtonu", "%.1f semitones").format(st),
                when {
                    st < 3 -> tr("Mowa dość monotonna. Spróbuj mówić bardziej „śpiewnie”, podnosząc głos na ważnych słowach.", "Speech is rather monotone. Try a more “sing-song” voice, raising your pitch on important words.")
                    st < 5 -> tr("Umiarkowana melodia.", "Moderate melody.")
                    else -> tr("Żywa, zróżnicowana melodia.", "Lively, varied melody.")
                },
                if (st < 3) Tone.WARN else Tone.GOOD)
        }

        text(tr("Wyniki zapisano – porównasz je na ekranie „Postępy”.", "Results saved – you can compare them on the “Progress” screen."), 14f, Tone.SECONDARY, top = 12)

        return out
    }

    /** Czas mówienia o każdym kroku planu i krótkie wskazówki. */
    private fun stepResults(a: Analysis, out: ArrayList<Item>) {
        fun text(t: String, size: Float, tone: Tone, bold: Boolean, top: Int) { out += Item.Line(t, size, tone, bold, top) }
        val reached = a.stepSec.size
        val all = a.steps.size
        text(if (reached == all) tr("Wszystkie kroki planu: $all z $all", "All plan steps: $all of $all") else tr("Kroki planu: $reached z $all", "Plan steps: $reached of $all"), 24f,
            if (reached == all) Tone.GOOD else Tone.WARN, true, 12)
        val total = a.stepSec.sum().coerceAtLeast(0.1)
        a.steps.forEachIndexed { i, st ->
            val sec = a.stepSec.getOrNull(i)
            val line = if (sec == null) tr("❌ ${shortStep(st)} – pominięty", "❌ ${shortStep(st)} – skipped")
                else "✅ ${shortStep(st)} – ${sec.roundToInt()} s"
            text(line, 19f, if (sec == null) Tone.BAD else Tone.TEXT, false, 0)
        }
        val tips = mutableListOf<String>()
        if (reached < all) tips += tr("Nie wszystkie kroki zostały zaznaczone. Plan pomaga nie zgubić wątku – przejdź go do końca, nawet jednym zdaniem na krok.", "Not all steps were marked. The plan helps you keep the thread – go through to the end, even with one sentence per step.")
        a.steps.zip(a.stepSec).filter { it.second < 3 }.forEach { tips += tr("„${shortStep(it.first)}” trwało bardzo krótko – dodaj jedno konkretne zdanie albo przykład.", "“${shortStep(it.first)}” was very short – add one concrete sentence or an example.") }
        if (reached >= 3) a.steps.zip(a.stepSec).maxByOrNull { it.second }?.takeIf { it.second / total > 0.55 }?.let {
            tips += tr("Najwięcej czasu zajęło „${shortStep(it.first)}”. Pilnuj proporcji – słuchacz czeka też na resztę.", "“${shortStep(it.first)}” took the most time. Keep the proportions – the listener is waiting for the rest too.")
        }
        if (tips.isEmpty()) tips += tr("Dobre proporcje – wypowiedź miała wyraźny początek, środek i koniec.", "Good proportions – your answer had a clear beginning, middle and end.")
        text(tips.joinToString("\n\n"), 16f, Tone.TEXT, false, 6)
    }

    /** Odpowiedź ma co najmniej 8 słów (parafraza + pytanie to zwykle więcej niż jedno krótkie zdanie). */
    private fun m8(a: Analysis) = a.metrics.wordCount >= 8
}
