package pl.treningwymowy.app

import android.content.SharedPreferences
import pl.treningwymowy.app.VoiceContent.Exercise

/**
 * Ćwiczenia głosu i artykulacji dodane w wersji 2.4 (na wzór ćwiczeń z podręczników emisji głosu, materiał własny):
 * syk z przerwami, rosnące serie, crescendo, ślimak, akcent w wyrazie, samogłoski zamiast zdania, pary samogłoskowe,
 * rozziew, siatka sylab, zamiana samogłosek i nosówki.
 *
 * Treść, stan, opcje i polecenia są tu – wspólne dla telefonu i komputera. Ekrany tylko je wyświetlają
 * (przyciski-opcje, polecenie, podpowiedź) i nagrywają; ocena jest w [BookAnalyzer].
 */

/** To, czego ćwiczenia potrzebują od ekranu. */
interface BookUi {
    fun speak(text: String)
    /** Przebuduj ekran ćwiczenia (opcje i polecenie). */
    fun refresh()
    fun status(text: String, tone: Tone)
    /** Zapis wyniku do historii (np. ćwiczenie „ze słuchu”, bez nagrania). */
    fun save(task: String, values: Map<String, Double?>, detail: String)
}

/** Przycisk-opcja nad poleceniem. [action] == null – tylko napis. */
class BookOpt(val label: String, val selected: Boolean = false, val action: (() -> Unit)? = null)

/** Podgląd w trakcie nagrania: duży napis, komunikat (albo null – bez zmian) i czy zakończyć nagranie. */
class BookLive(val big: String, val status: String? = null, val stop: Boolean = false)

object BookContent {

    // ------------------------------------------------------------- syk z przerwami

    /** Wzór: kolejne odcinki (true – dźwięk, false – zatrzymanie powietrza) i ich długość w sekundach. */
    class SegPattern(val key: String, val label: String, val phases: List<Pair<Boolean, Int>>) {
        val totalSec get() = phases.sumOf { it.second }
    }

    val SEG_PATTERNS = listOf(
        SegPattern("3", "po 3 s", listOf(true to 3, false to 3, true to 3)),
        SegPattern("5", "po 5 s", listOf(true to 5, false to 5, true to 5)),
        SegPattern("7", "po 7 s", listOf(true to 7, false to 7, true to 7)),
        SegPattern("357", "3 – 5 – 7", listOf(true to 3, false to 3, true to 5, false to 3, true to 7))
    )
    /** „s” i „sz” – ciągły syk; „f” – fuknięcia (jedno na sekundę). */
    val SEG_SOUNDS = listOf("s", "sz", "f")

    // ------------------------------------------------------------- rosnące serie

    val BURST_SOUNDS = listOf("p", "b", "t", "d", "k", "g", "c", "ć", "cz", "ha", "ho", "hi")

    // ------------------------------------------------------------- crescendo

    val SWELL_SOUNDS = listOf("a", "o", "u", "e", "mmm")

    // ------------------------------------------------------------- akcent w wyrazie

    /** Spółgłoski, które wyraźnie dzielą wyraz na dwie sylaby (zwarcie – łatwo zmierzyć obie). */
    val STRESS_CONSONANTS = listOf("p", "b", "t", "d", "k", "g", "f", "s")
    val STRESS_VOWELS = listOf("a", "e", "y", "o", "u")

    enum class StressMode(val label: String) { FIRST("Apa – na 1. sylabie"), SECOND("apA – na 2. sylabie"), MIXED("na zmianę") }

    /** Wyraz typu „apa” i która sylaba ma akcent (0 – pierwsza, 1 – druga). */
    class StressItem(val vowel: String, val cons: String, val stressed: Int) {
        val word get() = vowel + cons + vowel
        /** Zapis z akcentem: „A·pa” albo „a·PA”. */
        val shown get() = if (stressed == 0) "${vowel.uppercase()}·$cons$vowel" else "$vowel·${(cons + vowel).uppercase()}"
    }

    // ------------------------------------------------------------- pary samogłoskowe

    /** Pary słów różniących się samogłoską – lista własna, popularne słowa. */
    private val BASE_VOWEL_PAIRS = listOf(
        "las" to "lis", "rak" to "rok", "dom" to "dym", "kot" to "kit", "sok" to "syk", "bok" to "byk", "rok" to "ryk",
        "kasa" to "kosa", "kara" to "kura", "lody" to "lady", "para" to "pora", "kat" to "kot", "las" to "los",
        "noga" to "naga", "mała" to "miła", "pałka" to "piłka", "świat" to "świt", "dach" to "duch", "pasta" to "pusta",
        "kalka" to "kulka", "brak" to "bruk", "dach" to "dech", "baza" to "beza", "krzak" to "krzyk", "strach" to "strych",
        "rak" to "ryk", "smok" to "smyk", "kruk" to "krok", "róg" to "rok", "kłus" to "kłos", "but" to "byt",
        "rum" to "rym", "sen" to "syn", "bić" to "być", "półka" to "pałka", "bal" to "ból", "rana" to "rano"
    )

    val VOWEL_PAIRS: List<Pair<String, String>> get() = BASE_VOWEL_PAIRS + Materials.vowelPairs()

    // ------------------------------------------------------------- rozziew

    /** Wyrazy i połączenia z dwiema samogłoskami obok siebie – lista własna. */
    private val BASE_HIATUS = listOf(
        "teatr", "kakao", "poeta", "poemat", "oaza", "aorta", "chaos", "muzeum", "liceum", "idea", "ocean", "statua",
        "koala", "boa", "neon", "zoologia", "Romeo", "Leon", "Mateusz", "Tadeusz", "nauka", "boisko", "przeoczyć",
        "zaorać", "nieuk", "naoliwić", "poobiedni", "zauważyć", "maestro", "aerobik",
        "mała Ania", "stare okno", "duże oczy", "moja ulica", "dobra okazja", "nowa umowa", "kolorowe owoce",
        "małe ucho", "ładna ulica", "stara opona", "nowe okulary", "wesoła Ola", "ta ekipa", "zielone oczy"
    )

    val HIATUS: List<String> get() = BASE_HIATUS + Materials.hiatus()

    // ------------------------------------------------------------- siatka sylab

    val GRID_CONSONANTS = listOf("p", "b", "t", "d", "k", "g", "f", "w", "s", "z", "sz", "ż", "c", "dz", "cz", "ć", "ś", "ź",
        "m", "n", "ń", "l", "ł", "r", "ch")
    private val SOFT_SPELL = mapOf("ć" to "ci", "ś" to "si", "ź" to "zi", "ń" to "ni", "dź" to "dzi")
    private val HARD_ONLY_Y = setOf("sz", "ż", "cz", "c", "dz", "rz", "s", "z")
    private val VOICE_PAIR = mapOf("p" to "b", "b" to "p", "t" to "d", "d" to "t", "k" to "g", "g" to "k", "f" to "w", "w" to "f",
        "s" to "z", "z" to "s", "sz" to "ż", "ż" to "sz", "c" to "dz", "dz" to "c", "ć" to "dź", "ś" to "ź", "ź" to "ś")
    /** Głoski, z którymi da się utworzyć zbitkę z „r” (pra – rpa). */
    private val R_CLUSTER = setOf("p", "b", "t", "d", "k", "g", "f", "w", "ch")

    /** Sylaba: spółgłoska + samogłoska z poprawną pisownią (ć + a → cia, ć + i → ci). */
    fun syl(c: String, v: String): String {
        val soft = SOFT_SPELL[c] ?: return c + v
        return if (v == "i") soft else soft + v
    }

    /** Samogłoski siatki dla głoski: po głoskach twardych „y” zamiast „i”, po miękkich „i” zamiast „y”. */
    fun gridVowels(c: String): List<String> = when {
        c in SOFT_SPELL -> listOf("a", "e", "i", "o", "u")
        c in HARD_ONLY_Y -> listOf("a", "e", "y", "o", "u")
        else -> listOf("a", "e", "y", "o", "u")
    }

    /** Rzędy siatki (jak w tabelach sylab i logatomów): każdy rząd – ta sama budowa dla kolejnych samogłosek. */
    fun gridRows(c: String): List<Pair<String, List<String>>> {
        val vs = gridVowels(c)
        val rows = ArrayList<Pair<String, List<String>>>()
        rows += "spółgłoska + samogłoska" to vs.map { syl(c, it) }
        rows += "samogłoska + spółgłoska" to vs.map { it + c }
        rows += "między samogłoskami" to vs.map { it + syl(c, it) }
        rows += "podwójnie" to vs.map { "$it$c-${syl(c, it)}" }
        VOICE_PAIR[c]?.let { p -> rows += "dźwięczna / bezdźwięczna ($p – $c)" to vs.map { "$it$p-${syl(c, it)}" } }
        if (c !in setOf("m", "n", "ń")) rows += "z „m” ($c – m)" to vs.map { "$it$c-m$it" }
        if (c in R_CLUSTER) rows += "zbitka z „r” (${c}r – r$c)" to vs.map { "${c}r$it-r${syl(c, it)}" }
        if (c in R_CLUSTER && c != "ch") rows += "zbitka z „ł” (${c}ł – ł$c)" to vs.map { "${c}ł$it-ł${syl(c, it)}" }
        return rows
    }

    /** Kolumny: dla każdej samogłoski – kolejne układy z tą samogłoską. */
    fun gridColumns(c: String): List<Pair<String, List<String>>> {
        val rows = gridRows(c)
        return gridVowels(c).indices.map { j -> "samogłoska „${gridVowels(c)[j]}”" to rows.map { it.second[j] } }
    }

    // ------------------------------------------------------------- zdania (samogłoski, zamiana samogłosek)

    private val VOWEL_LETTERS = "aąeęioóuy"

    /** Liczba sylab w wyrazie: każda samogłoska osobno (też w rozziewie), „i” przed samogłoską po spółgłosce – tylko zmiękcza. */
    fun syllableCount(text: String): Int {
        var n = 0
        for (word in text.lowercase().split(Regex("[^a-ząćęłńóśźż]+")).filter { it.isNotEmpty() }) {
            word.forEachIndexed { i, ch ->
                if (ch !in VOWEL_LETTERS) return@forEachIndexed
                val prevCons = i > 0 && word[i - 1] !in VOWEL_LETTERS
                if (ch == 'i' && prevCons && i + 1 < word.length && word[i + 1] in VOWEL_LETTERS) return@forEachIndexed
                n++
            }
        }
        return n
    }

    /** Oznacza rozziew kropką między dwiema samogłoskami („teatr” → „te·atr”, „mała Ania” → „mała · Ania”). */
    fun markHiatus(text: String): String {
        val sb = StringBuilder()
        val low = text.lowercase()
        for (i in text.indices) {
            sb.append(text[i])
            if (i + 1 >= text.length) continue
            val a = low[i]; val b = low[i + 1]
            val softI = a == 'i' && i > 0 && low[i - 1] !in VOWEL_LETTERS && low[i - 1] != ' '
            if (a in VOWEL_LETTERS && b in VOWEL_LETTERS && !softI) sb.append('·')
            if (a in VOWEL_LETTERS && b == ' ' && i + 2 < low.length && low[i + 2] in VOWEL_LETTERS) sb.append(" ·")
        }
        return sb.toString()
    }

    /** Zdania do „Powiedz to samogłoskami” i „Jedna samogłoska”: krótkie, codzienne (także pytania). */
    fun sentences(): List<String> {
        val proverbs = SpontaneousContent.SERIES.filter { it.proverb }.map { it.prompt.trimEnd('…', '.') + " " + it.expected + "." }
        val questions = VoiceContent.intonationItems().filter { it.question }.map { it.text }.shuffled().take(10)
        val short = VoiceContent.EMOTION_SENTENCES.filter { it.split(" ").size in 3..7 && it.none { ch -> ch.isDigit() } }
        return proverbs + questions + short
    }

    /** Samogłoski zdania, słowo po słowie („Kto rano wstaje” → [o, ao, ae]). */
    fun vowelGroups(sentence: String): List<String> =
        sentence.split(Regex("\\s+")).map { VoiceContent.nameVowels(it).joinToString("") }.filter { it.isNotEmpty() }

    /** Każdy ciąg samogłosek zamieniony na jedną samogłoskę [v] („Ala ma kota”, a → „Ala ma kata”). */
    fun swapVowels(sentence: String, v: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < sentence.length) {
            val ch = sentence[i]
            if (ch.lowercaseChar() in VOWEL_LETTERS) {
                val upper = ch.isUpperCase()
                while (i < sentence.length && sentence[i].lowercaseChar() in VOWEL_LETTERS) i++
                sb.append(if (upper) v.uppercase() else v)
            } else { sb.append(ch); i++ }
        }
        return sb.toString()
    }

    /** Liczba sylab po zamianie: tyle, ile ciągów samogłosek. */
    fun swapSyllables(sentence: String): Int = Regex("[$VOWEL_LETTERS]+").findAll(sentence.lowercase()).count()

    /** Mowa szyfrowana: przed każdym słowem samogłoska i łącznik („a-Pewna a-pani”). */
    fun cipher(sentence: String, v: String): String =
        sentence.split(Regex("\\s+")).filter { it.isNotBlank() }.joinToString(" ") { "$v-$it" }

    // ------------------------------------------------------------- nosówki

    /** Jak brzmi „ą”/„ę” w danym miejscu słowa. */
    enum class Nasal(val label: String, val rule: String, val o: String, val e: String) {
        M("om / em", "przed p, b – na końcu zamykasz wargi, jak do „m”", "om", "em"),
        N("on / en", "przed t, d, c, dz – język na zębach, jak do „n”", "on", "en"),
        N_CZ("on / en (język przy dziąsłach)", "przed cz, dż – jak „n”, tylko język dalej, przy dziąsłach", "on", "en"),
        NI("oń / eń", "przed ć, dź (ci, dzi) – jak miękkie „ń”", "oń", "eń"),
        NG("on / en jak w „bank”", "przed k, g – tył języka przy podniebieniu, jak „n” w słowie „bank”", "on", "en"),
        ORAL("o / e bez nosowości", "przed l, ł – czyste „o”, „e”, bez nosowania", "o", "e"),
        FULL("pełne ą / ę", "przed s, z, sz, ż, rz, f, w, ch, ś, ź – pełna nosowość, bez „m” i „n”", "ą", "ę"),
        END_E("e na końcu", "„ę” na końcu słowa – zwykłe „e” albo z lekką nosowością (bez przesady)", "ą", "e"),
        END_A("ą na końcu", "„ą” na końcu słowa – nosowo, ale bez dodawania „m”", "ą", "ę");

        /** Odpowiedź z quizu, którą uznajemy (np. „o/e bez nosowości” dla „e” na końcu). */
        fun accepts(answer: Nasal): Boolean = answer == this || (this == N_CZ && answer == N) ||
            (this == END_E && answer == ORAL) || (this == END_A && answer == FULL)
    }

    /** Odpowiedzi w quizie (przyciski). */
    val NASAL_ANSWERS = listOf(Nasal.M, Nasal.N, Nasal.NI, Nasal.NG, Nasal.ORAL, Nasal.FULL)

    /** Rodzaj wymowy nosówki na pozycji [i] słowa. */
    fun nasalAt(word: String, i: Int): Nasal {
        val w = word.lowercase()
        val rest = w.substring(i + 1)
        val isE = w[i] == 'ę'
        return when {
            rest.isEmpty() || !rest[0].isLetter() -> if (isE) Nasal.END_E else Nasal.END_A
            rest.startsWith("cz") || rest.startsWith("dż") -> Nasal.N_CZ
            rest.startsWith("ci") || rest.startsWith("dzi") || rest.startsWith("ć") || rest.startsWith("dź") -> Nasal.NI
            rest.startsWith("si") || rest.startsWith("zi") || rest.startsWith("ś") || rest.startsWith("ź") -> Nasal.FULL
            rest.startsWith("dz") -> Nasal.N
            rest.startsWith("ch") || rest.startsWith("sz") || rest.startsWith("rz") -> Nasal.FULL
            rest[0] in "szżfwh" -> Nasal.FULL
            rest[0] in "pb" -> Nasal.M
            rest[0] in "tdc" -> Nasal.N
            rest[0] in "kg" -> Nasal.NG
            rest[0] in "lł" -> Nasal.ORAL
            else -> Nasal.FULL
        }
    }

    /** Pierwsza nosówka w słowie (do quizu). */
    fun firstNasal(word: String): Int = word.lowercase().indexOfFirst { it == 'ą' || it == 'ę' }

    /** Jak przeczytać słowo: nosówki zamienione na to, co słychać, w nawiasach („dąb” → „d[om]b”). */
    fun nasalHint(word: String): String {
        val sb = StringBuilder()
        word.forEachIndexed { i, ch ->
            if (ch.lowercaseChar() == 'ą' || ch.lowercaseChar() == 'ę') {
                val n = nasalAt(word, i)
                sb.append("[").append(if (ch.lowercaseChar() == 'ą') n.o else n.e).append("]")
            } else sb.append(ch)
        }
        return sb.toString()
    }

    /** Słowa z nosówkami w różnych pozycjach – lista własna. */
    private val BASE_NASAL_WORDS = listOf(
        "dąb", "ząb", "zęby", "kąpiel", "bęben", "tępy", "sęp", "rąbać", "głęboki", "gołębie",
        "kąt", "mądry", "pięta", "prędko", "święto", "pędzel", "zakręt", "wędka", "gorący", "błąd",
        "ręcznik", "pajęczyna", "gorączka", "łączyć", "zajączek", "tęcza",
        "pięć", "chęć", "pamięć", "zięć", "mącić", "będzie", "kręcić", "wziąć", "zdjęcie", "dziękować",
        "ręka", "mąka", "łąka", "pęk", "okrągły", "dziękuję", "księga", "węgiel", "pociąg", "kęs",
        "wziął", "wzięli", "zaczęła", "zaczął", "minął", "zginęła", "ciął", "dął",
        "wąs", "gęś", "mąż", "wąż", "język", "księżyc", "gęsty", "wąski", "mięso", "książka", "węch", "wąchać",
        "gęsi", "więzienie", "gąsienica",
        "idę", "chcę", "kawę", "piszę", "idą", "mogą", "wodą", "proszę"
    )

    val NASAL_WORDS: List<String> get() = BASE_NASAL_WORDS + Materials.nasalWords().filter { firstNasal(it) >= 0 }

    // ------------------------------------------------------------- ślimak

    /** Spirala (3 zwoje) od zewnątrz do środka – punkty w kwadracie 0..1. */
    val SPIRAL_POINTS: List<Pair<Double, Double>> = (0..240).map { k ->
        val t = k / 240.0
        val ang = t * 3 * 2 * Math.PI - Math.PI / 2
        val r = 0.46 - 0.40 * t
        0.5 + r * kotlin.math.cos(ang) to 0.5 + r * kotlin.math.sin(ang)
    }
}

/** Postęp rysowania ślimaka (palcem albo myszą). Współrzędne w kwadracie 0..1. */
class SpiralTracker {
    val points get() = BookContent.SPIRAL_POINTS
    @Volatile var index = 0
        private set
    @Volatile var startMs = 0L
        private set
    @Volatile var endMs = 0L
        private set
    /** Czy wolno teraz rysować (w trakcie nagrania). */
    @Volatile var active = false

    fun reset() { index = 0; startMs = 0; endMs = 0 }

    val progress: Double get() = index.toDouble() / (points.size - 1)

    /** Punkt dotyku/kursora. Zwraca true, gdy rysunek się przesunął. */
    fun feed(x: Double, y: Double, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!active || index >= points.size - 1) return false
        var best = -1
        var bestD = 0.07
        for (k in index..minOf(points.size - 1, index + 30)) {
            val (px, py) = points[k]
            val d = kotlin.math.hypot(px - x, py - y)
            if (d < bestD) { bestD = d; best = k }
        }
        if (best <= index) return false
        if (startMs == 0L) startMs = nowMs
        index = best
        if (index >= points.size - 1) endMs = nowMs
        return true
    }
}

/** Stan nowych ćwiczeń dla jednego ekranu ćwiczeń głosu. */
class BookVoice(private val prefs: SharedPreferences) {

    companion object {
        val HANDLED = setOf(Exercise.SEGMENTS, Exercise.BURSTS, Exercise.SWELL, Exercise.SPIRAL, Exercise.WORD_STRESS,
            Exercise.VOWEL_TALK, Exercise.VOWEL_PAIRS, Exercise.HIATUS, Exercise.SYL_GRID, Exercise.VOWEL_SWAP, Exercise.NASALS) +
            Book2Voice.HANDLED
        /** Ćwiczenia z rozpoznawaniem mowy (potrzebny model). */
        val NEEDS_MODEL = setOf(Exercise.VOWEL_PAIRS, Exercise.NASALS) + Book2Voice.NEEDS_MODEL
        /** Nagranie bez tłumienia szumów (oddech, długie dźwięki, sylaby). */
        val RAW = setOf(Exercise.SEGMENTS, Exercise.BURSTS, Exercise.SWELL, Exercise.SPIRAL, Exercise.WORD_STRESS,
            Exercise.VOWEL_TALK, Exercise.HIATUS, Exercise.SYL_GRID, Exercise.VOWEL_SWAP) + Book2Voice.RAW
        /** Wykres tonu na żywo. */
        val PITCH = setOf(Exercise.SWELL, Exercise.SPIRAL, Exercise.WORD_STRESS, Exercise.VOWEL_TALK) + Book2Voice.PITCH
        /** Ćwiczenia z przyciskiem „Wzór” (lektor). */
        val SAMPLE = setOf(Exercise.WORD_STRESS, Exercise.VOWEL_TALK, Exercise.VOWEL_PAIRS, Exercise.HIATUS, Exercise.SYL_GRID,
            Exercise.VOWEL_SWAP, Exercise.NASALS) + Book2Voice.SAMPLE
    }

    /** Ćwiczenia z wersji 2.5 (partytura, emocje, uśmiech, akcent, pułapki, zoo). */
    val b2 = Book2Voice(prefs)
    var ui: BookUi? = null
        set(v) { field = v; b2.ui = v }
    val spiral = SpiralTracker()

    // --- ustawienia (zapamiętywane)
    var segPattern = BookContent.SEG_PATTERNS.firstOrNull { it.key == prefs.getString("bk_seg", "3") } ?: BookContent.SEG_PATTERNS[0]
    var segSound = (prefs.getString("bk_segSound", "s") ?: "s").takeIf { it in BookContent.SEG_SOUNDS } ?: "s"
    var burstSound = (prefs.getString("bk_burst", "p") ?: "p").takeIf { it in BookContent.BURST_SOUNDS } ?: "p"
    var swellSound = (prefs.getString("bk_swell", "a") ?: "a").takeIf { it in BookContent.SWELL_SOUNDS } ?: "a"
    var spiralVowel = (prefs.getString("bk_spiral", "a") ?: "a").takeIf { it in BookContent.STRESS_VOWELS + "i" } ?: "a"
    var stressMode = runCatching { BookContent.StressMode.valueOf(prefs.getString("bk_stress", "FIRST") ?: "FIRST") }
        .getOrDefault(BookContent.StressMode.FIRST)
    var gridCons = (prefs.getString("bk_gridC", "p") ?: "p").takeIf { it in BookContent.GRID_CONSONANTS } ?: "p"
    var gridColumns = prefs.getBoolean("bk_gridCols", false)
    var gridWhisper = prefs.getBoolean("bk_gridWhisper", false)
    var gridTempo = runCatching { VoiceContent.StaccatoTempo.valueOf(prefs.getString("bk_gridTempo", "CALM") ?: "CALM") }
        .getOrDefault(VoiceContent.StaccatoTempo.CALM)
    var gridStep = 0
    var swapVowel = (prefs.getString("bk_swapV", "a") ?: "a").takeIf { it in listOf("a", "e", "y", "i", "o", "u") } ?: "a"
    var swapCipher = prefs.getBoolean("bk_cipher", false)
    var pairsListen = false

    // --- treść bieżącej próby
    var stressItems: List<BookContent.StressItem> = emptyList()
    var talkSentence = ""
    var pairs: List<Pair<String, String>> = emptyList()
    var pairTargets: List<String> = emptyList()
    var listenPair: Pair<String, String>? = null
    var listenWord = ""
    var listenOk = 0
    var listenAll = 0
    var hiatus: List<String> = emptyList()
    var swapSentence = ""
    var nasalWords: List<String> = emptyList()
    val nasalAnswers = ArrayList<BookContent.Nasal?>()

    private fun save(key: String, v: String) = prefs.edit().putString(key, v).apply()
    private fun save(key: String, v: Boolean) = prefs.edit().putBoolean(key, v).apply()
    private fun refresh() = ui?.refresh()

    fun handles(e: Exercise) = e in HANDLED

    // ------------------------------------------------------------------ treść

    /** Nowa treść ćwiczenia ([next] – po wyniku albo „Inne”: kolejny rząd/zestaw). */
    fun newContent(e: Exercise, next: Boolean = true) {
        when (e) {
            Exercise.WORD_STRESS -> {
                val c = BookContent.STRESS_CONSONANTS.random()
                val vs = BookContent.STRESS_VOWELS.shuffled().take(3)
                stressItems = vs.mapIndexed { i, v ->
                    BookContent.StressItem(v, c, when (stressMode) {
                        BookContent.StressMode.FIRST -> 0
                        BookContent.StressMode.SECOND -> 1
                        BookContent.StressMode.MIXED -> i % 2
                    })
                }
            }
            Exercise.VOWEL_TALK -> talkSentence = BookContent.sentences().filter { it != talkSentence }.random()
            Exercise.VOWEL_PAIRS -> {
                val all = BookContent.VOWEL_PAIRS.filter { (a, b) -> VoskEngine.inVocabulary(a) && VoskEngine.inVocabulary(b) }
                    .ifEmpty { BookContent.VOWEL_PAIRS }
                // 4 pary bez powtórzeń słów
                val chosen = ArrayList<Pair<String, String>>()
                for (p in all.shuffled()) {
                    if (chosen.none { it.first in listOf(p.first, p.second) || it.second in listOf(p.first, p.second) }) chosen += p
                    if (chosen.size == 4) break
                }
                pairs = chosen
                pairTargets = chosen.map { if (Math.random() < 0.5) it.first else it.second }
                listenPair = null; listenWord = ""
            }
            Exercise.HIATUS -> hiatus = BookContent.HIATUS.shuffled().distinct().take(5)
            Exercise.SYL_GRID -> if (next) gridStep++
            Exercise.VOWEL_SWAP -> {
                val pool = BookContent.sentences().filter { it.split(" ").size in 3..8 }
                swapSentence = pool.filter { it != swapSentence }.ifEmpty { pool }.random()
            }
            Exercise.NASALS -> {
                // pięć słów z różnych rodzajów wymowy
                val byKind = BookContent.NASAL_WORDS.groupBy { BookContent.nasalAt(it, BookContent.firstNasal(it)) }
                nasalWords = byKind.keys.shuffled().take(5).map { byKind.getValue(it).random() }
                nasalAnswers.clear()
            }
            else -> b2.newContent(e, next)
        }
    }

    private fun ensure(e: Exercise) {
        val empty = when (e) {
            Exercise.WORD_STRESS -> stressItems.isEmpty()
            Exercise.VOWEL_TALK -> talkSentence.isEmpty()
            Exercise.VOWEL_PAIRS -> pairs.isEmpty()
            Exercise.HIATUS -> hiatus.isEmpty()
            Exercise.VOWEL_SWAP -> swapSentence.isEmpty()
            Exercise.NASALS -> nasalWords.isEmpty()
            else -> false
        }
        if (empty) newContent(e, next = false)
    }

    // ------------------------------------------------------------------ siatka sylab

    fun gridLines(): List<Pair<String, List<String>>> =
        if (gridColumns) BookContent.gridColumns(gridCons) else BookContent.gridRows(gridCons)

    fun gridCurrent(): Pair<String, List<String>> = gridLines().let { it[Math.floorMod(gridStep, it.size)] }

    fun gridTempoHow(): String = when (gridTempo) {
        VoiceContent.StaccatoTempo.CALM -> "spokojnie – ok. dwie sylaby na sekundę"
        VoiceContent.StaccatoTempo.FASTER -> "szybciej – trzy, cztery sylaby na sekundę"
        VoiceContent.StaccatoTempo.FAST -> "szybko – cztery i więcej na sekundę, nadal wyraźnie"
    }

    fun gridExpected(): Int = gridCurrent().second.sumOf { BookContent.syllableCount(it.replace("-", " ")) }

    // ------------------------------------------------------------------ opcje

    fun options(e: Exercise): List<BookOpt> {
        ensure(e)
        val o = ArrayList<BookOpt>()
        when (e) {
            Exercise.SEGMENTS -> {
                BookContent.SEG_PATTERNS.forEach { p -> o += BookOpt("⏱ ${p.label}", p == segPattern) { segPattern = p; save("bk_seg", p.key); refresh() } }
                BookContent.SEG_SOUNDS.forEach { s -> o += BookOpt(if (s == "f") "f (fuknięcia)" else "$s (syk)", s == segSound) {
                    segSound = s; save("bk_segSound", s); refresh() } }
            }
            Exercise.BURSTS -> BookContent.BURST_SOUNDS.forEach { s -> o += BookOpt(s, s == burstSound) { burstSound = s; save("bk_burst", s); refresh() } }
            Exercise.SWELL -> BookContent.SWELL_SOUNDS.forEach { s -> o += BookOpt(s, s == swellSound) { swellSound = s; save("bk_swell", s); refresh() } }
            Exercise.SPIRAL -> (BookContent.STRESS_VOWELS + "i").forEach { v -> o += BookOpt(v, v == spiralVowel) { spiralVowel = v; save("bk_spiral", v); refresh() } }
            Exercise.WORD_STRESS -> BookContent.StressMode.values().forEach { m -> o += BookOpt(m.label, m == stressMode) {
                stressMode = m; save("bk_stress", m.name); newContent(e); refresh() } }
            Exercise.VOWEL_PAIRS -> {
                o += BookOpt("🎤 czytam", !pairsListen) { pairsListen = false; refresh() }
                o += BookOpt("👂 ze słuchu", pairsListen) { pairsListen = true; nextListen(); refresh() }
                if (pairsListen) {
                    o += BookOpt("🔊 posłuchaj jeszcze raz") { if (listenWord.isNotEmpty()) ui?.speak(listenWord) }
                    listenPair?.let { p -> listOf(p.first, p.second).forEach { w -> o += BookOpt("➜ $w") { answerListen(w) } } }
                }
            }
            Exercise.SYL_GRID -> {
                BookContent.GRID_CONSONANTS.forEach { c -> o += BookOpt(c, c == gridCons) { gridCons = c; gridStep = 0; save("bk_gridC", c); refresh() } }
                o += BookOpt("☰ wierszami", !gridColumns) { gridColumns = false; gridStep = 0; save("bk_gridCols", false); refresh() }
                o += BookOpt("▥ kolumnami", gridColumns) { gridColumns = true; gridStep = 0; save("bk_gridCols", true); refresh() }
                o += BookOpt("🗣 głosem", !gridWhisper) { gridWhisper = false; save("bk_gridWhisper", false); refresh() }
                o += BookOpt("🤫 szeptem", gridWhisper) { gridWhisper = true; save("bk_gridWhisper", true); refresh() }
                VoiceContent.StaccatoTempo.values().forEach { t -> o += BookOpt("⏱ ${t.label}", t == gridTempo) {
                    gridTempo = t; save("bk_gridTempo", t.name); refresh() } }
                o += BookOpt("Następny ${if (gridColumns) "kolumna" else "rząd"} ›") { gridStep++; refresh() }
            }
            Exercise.VOWEL_SWAP -> {
                listOf("a", "e", "y", "i", "o", "u").forEach { v -> o += BookOpt(v, v == swapVowel && !swapCipher) {
                    swapVowel = v; swapCipher = false; save("bk_swapV", v); save("bk_cipher", false); refresh() } }
                o += BookOpt("🔐 mowa szyfrowana ($swapVowel-)", swapCipher) { swapCipher = true; save("bk_cipher", true); refresh() }
            }
            Exercise.NASALS -> {
                val k = nasalAnswers.size
                if (k < nasalWords.size) BookContent.NASAL_ANSWERS.forEach { n -> o += BookOpt(n.label) { answerNasal(n) } }
                else o += BookOpt("🔁 Zgadnij jeszcze raz") { nasalAnswers.clear(); refresh() }
            }
            else -> return b2.options(e)
        }
        return o
    }

    private fun nextListen() {
        val all = BookContent.VOWEL_PAIRS.filter { it != listenPair }
        val p = all.random()
        listenPair = if (Math.random() < 0.5) p else p.second to p.first
        listenWord = if (Math.random() < 0.5) p.first else p.second
        ui?.speak(listenWord)
    }

    private fun answerListen(w: String) {
        if (listenPair == null) return
        listenAll++
        val heard = listenWord
        val ok = w == heard
        if (ok) listenOk++
        if (listenAll % 8 == 0) ui?.save(Exercise.VOWEL_PAIRS.name, mapOf("listen" to 100.0 * listenOk / listenAll),
            "ze słuchu $listenOk/$listenAll")
        nextListen()
        refresh()
        ui?.status((if (ok) "✅ Tak, było „$heard”." else "➖ Było „$heard”, nie „$w”.") +
            "  Ze słuchu: $listenOk z $listenAll. Posłuchaj kolejnego słowa…", if (ok) Tone.GOOD else Tone.WARN)
    }

    private fun answerNasal(n: BookContent.Nasal) {
        val k = nasalAnswers.size
        if (k >= nasalWords.size) return
        nasalAnswers += n
        val w = nasalWords[k]
        val right = BookContent.nasalAt(w, BookContent.firstNasal(w))
        val ok = right.accepts(n)
        refresh()
        ui?.status((if (ok) "✅ " else "➖ ") + "„$w” → ${BookContent.nasalHint(w)}: ${right.rule}." +
            if (nasalAnswers.size >= nasalWords.size) "  Teraz naciśnij Start i przeczytaj wszystkie słowa." else "",
            if (ok) Tone.GOOD else Tone.WARN)
    }

    fun nasalQuizScore(): Double? {
        if (nasalAnswers.isEmpty()) return null
        val ok = nasalAnswers.withIndex().count { (i, a) ->
            val w = nasalWords.getOrNull(i) ?: return@count false
            a != null && BookContent.nasalAt(w, BookContent.firstNasal(w)).accepts(a)
        }
        return 100.0 * ok / nasalAnswers.size
    }

    // ------------------------------------------------------------------ polecenie i podpowiedzi

    /** Wielkość polecenia (sp na telefonie; komputer przelicza). */
    fun promptSize(e: Exercise): Float = when (e) {
        Exercise.SEGMENTS, Exercise.BURSTS -> 24f
        Exercise.SWELL, Exercise.SPIRAL -> 30f
        Exercise.WORD_STRESS -> 34f
        Exercise.VOWEL_TALK, Exercise.VOWEL_SWAP -> 22f
        Exercise.VOWEL_PAIRS -> if (pairsListen) 26f else 30f
        Exercise.HIATUS, Exercise.NASALS -> 24f
        Exercise.SYL_GRID -> 26f
        else -> b2.promptSize(e)
    }

    fun prompt(e: Exercise): String {
        ensure(e)
        return when (e) {
            Exercise.SEGMENTS -> segPattern.phases.joinToString("\n") { (snd, s) ->
                if (!snd) "⏸  zatrzymaj  $s s"
                else if (segSound == "f") "f  ".repeat(s).trim() + "   ($s)"
                else segSound.repeat(4) + "…  $s s"
            }
            Exercise.BURSTS -> (1..7).joinToString("\n") { n -> List(n) { burstSound }.joinToString(" ") } + "\n…"
            Exercise.SWELL -> (if (swellSound == "mmm") "mmmmmm" else swellSound.repeat(7)) + "\n\ncicho ↗ głośno ↘ cicho"
            Exercise.SPIRAL -> spiralVowel.repeat(6) + "…"
            Exercise.WORD_STRESS -> stressItems.joinToString("     ") { it.shown }
            Exercise.VOWEL_TALK -> "„$talkSentence”\n\n" + BookContent.vowelGroups(talkSentence).joinToString("   ")
            Exercise.VOWEL_PAIRS -> if (pairsListen) {
                listenPair?.let { "Które słowo usłyszałeś?\n\n${it.first}   czy   ${it.second}" } ?: "Naciśnij „👂 ze słuchu”."
            } else pairTargets.joinToString("    ") + "\n\n(nie: " + pairs.mapIndexed { i, p ->
                if (pairTargets[i] == p.first) p.second else p.first }.joinToString(" · ") + ")"
            Exercise.HIATUS -> hiatus.joinToString("\n") { BookContent.markHiatus(it) }
            Exercise.SYL_GRID -> gridCurrent().let { (name, items) ->
                val n = gridLines().size
                "${items.joinToString("   ")}\n\n${if (gridColumns) "kolumna" else "rząd"} ${Math.floorMod(gridStep, n) + 1} z $n: $name" +
                    if (gridWhisper) " · szeptem" else ""
            }
            Exercise.VOWEL_SWAP -> (if (swapCipher) BookContent.cipher(swapSentence, swapVowel) else BookContent.swapVowels(swapSentence, swapVowel)) +
                "\n\n(" + swapSentence + ")"
            Exercise.NASALS -> {
                val k = nasalAnswers.size
                val lines = nasalWords.mapIndexed { i, w ->
                    when {
                        i < k -> {
                            val right = BookContent.nasalAt(w, BookContent.firstNasal(w))
                            val ok = nasalAnswers[i]?.let { right.accepts(it) } == true
                            "$w  →  ${BookContent.nasalHint(w)}  ${if (ok) "✅" else "➖"}"
                        }
                        i == k -> "➜ $w  →  ?"
                        else -> w
                    }
                }
                (if (k < nasalWords.size) "Jak zabrzmi „${nasalWords[k].lowercase()[BookContent.firstNasal(nasalWords[k])]}” w słowie „${nasalWords[k]}”?\n\n" else "") +
                    lines.joinToString("\n")
            }
            else -> b2.prompt(e)
        }
    }

    /** Komunikat pod poleceniem przed startem. */
    fun hint(e: Exercise): String = when (e) {
        Exercise.SEGMENTS -> "Wdech nosem, potem Start. Aplikacja odlicza: dźwięk – zatrzymanie – dźwięk. W przerwie nie dobieraj powietrza."
        Exercise.BURSTS -> "W serii szybko: ${burstSound}-${burstSound}-${burstSound}. Między seriami wyraźna pauza (ok. 1 s), ale bez nowego wdechu."
        Exercise.SWELL -> "Najgłośniej w połowie wydechu. Pilnuj wysokości – na wykresie tonu linia ma być płaska."
        Exercise.SPIRAL -> "Naciśnij Start, zacznij „${spiralVowel.repeat(3)}” i prowadź palcem po spirali od zielonej kropki. Rysunek kończy się w środku."
        Exercise.WORD_STRESS -> "Akcent = mocniej i trochę wyżej. Między wyrazami krótka przerwa. Najpierw możesz posłuchać wzoru."
        Exercise.VOWEL_TALK -> if (talkSentence.trimEnd().endsWith("?")) "To pytanie – na końcu ton idzie w górę, nawet na samych samogłoskach."
            else "Mów samogłoski tak, jakbyś mówił całe zdanie – z melodią i emocją."
        Exercise.VOWEL_PAIRS -> if (pairsListen) "Posłuchaj słowa i wybierz przycisk ze słowem, które usłyszałeś."
            else "Czytaj słowa z górnego wiersza z przerwą między nimi. Wyraźnie otwieraj usta – samogłoska decyduje o znaczeniu."
        Exercise.HIATUS -> "Między samogłoskami przy kropce – maleńkie odcięcie, jakby nowy początek. Wyrazy czytaj z przerwą."
        Exercise.SYL_GRID -> "Każda sylaba osobno, równo. Tempo: ${gridTempoHow()}." +
            if (gridWhisper) " Szeptem – bez głosu, ale z pełną pracą warg i języka." else ""
        Exercise.VOWEL_SWAP -> if (swapCipher) "Przed każdym słowem dodaj „$swapVowel-”. Czytaj płynnie, w rytmie zdania." else
            "Każdą samogłoskę zamień na „$swapVowel” – usta otwieraj tak, jak wymaga ta samogłoska."
        Exercise.NASALS -> if (nasalAnswers.size < nasalWords.size) "Wybierz odpowiedź przyciskiem. Potem przeczytasz wszystkie słowa."
            else "Naciśnij Start i przeczytaj wszystkie słowa po kolei, z przerwą."
        else -> b2.hint(e)
    }

    /** (koniec po ciszy w ms, najdłuższe nagranie w ms, ton na żywo). */
    fun params(e: Exercise): Triple<Int, Int, Boolean> = when (e) {
        Exercise.SEGMENTS -> Triple(9_000, (segPattern.totalSec + 12) * 1000, false)
        Exercise.BURSTS -> Triple(2_200, 60_000, false)
        Exercise.SWELL -> Triple(900, 45_000, true)
        Exercise.SPIRAL -> Triple(900, 60_000, true)
        Exercise.WORD_STRESS -> Triple(1_600, 15_000, true)
        Exercise.VOWEL_TALK -> Triple(1_600, 25_000, true)
        Exercise.VOWEL_PAIRS -> Triple(1_800, 20_000, false)
        Exercise.HIATUS -> Triple(2_000, 40_000, false)
        Exercise.SYL_GRID -> Triple(1_500, 40_000, false)
        Exercise.VOWEL_SWAP -> Triple(1_500, 30_000, false)
        Exercise.NASALS -> Triple(2_000, 30_000, false)
        else -> b2.params(e)
    }

    /** Komunikat w trakcie nagrania. */
    fun recordingStatus(e: Exercise): String = when (e) {
        Exercise.SEGMENTS -> "Zaczynaj – ${segPattern.phases.first().second} s dźwięku…"
        Exercise.BURSTS -> "$burstSound – pauza – $burstSound $burstSound – pauza – $burstSound $burstSound $burstSound…"
        Exercise.SWELL -> "Cicho… coraz głośniej… i znów ciszej…"
        Exercise.SPIRAL -> "„${spiralVowel.repeat(3)}” i rysuj ślimaka…"
        Exercise.WORD_STRESS -> stressItems.joinToString(" – ") { it.shown } + "…"
        Exercise.VOWEL_TALK -> "Same samogłoski, z melodią zdania…"
        Exercise.VOWEL_PAIRS -> pairTargets.joinToString(" – ") + "…"
        Exercise.HIATUS -> "Wyraz – przerwa – wyraz…"
        Exercise.SYL_GRID -> gridCurrent().second.joinToString(" ") + "…"
        Exercise.VOWEL_SWAP -> "Czytaj zamienione zdanie…"
        Exercise.NASALS -> nasalWords.joinToString(" – ") + "…"
        else -> b2.recordingStatus(e)
    }

    fun onRecordStart(e: Exercise) {
        if (e == Exercise.SPIRAL) { spiral.reset(); spiral.active = true }
    }

    fun onRecordEnd() { spiral.active = false }

    /** Podgląd na żywo co ~100 ms. [sinceSpeech] – sekundy od początku głosu (null – jeszcze cisza). */
    fun live(e: Exercise, sinceSpeech: Double?): BookLive? = when (e) {
        Exercise.SEGMENTS -> {
            if (sinceSpeech == null) BookLive("wdech… i start", null)
            else {
                var t = sinceSpeech
                var out: BookLive? = null
                for ((snd, s) in segPattern.phases) {
                    if (t < s) {
                        val left = kotlin.math.ceil(s - t).toInt()
                        out = if (snd) BookLive((if (segSound == "f") "f! f! " else segSound.repeat(3) + "… ") + left, if (segSound == "f") "Fukaj – jedno „f” na sekundę" else "Równy, cichy syk…")
                        else BookLive("⏸ $left", "Zatrzymaj powietrze – nie dobieraj go")
                        break
                    }
                    t -= s
                }
                out ?: BookLive("✓", "Koniec – oddychaj swobodnie.", stop = t > 0.8)
            }
        }
        Exercise.SPIRAL -> BookLive((if (sinceSpeech != null) "%.1f s".format(sinceSpeech) else "") +
            "   🐌 ${(spiral.progress * 100).toInt()}%", null)
        Exercise.SWELL -> sinceSpeech?.let { BookLive("%.1f s".format(it)) }
        else -> null
    }

    /** Tekst dla lektora („Wzór”). */
    fun sample(e: Exercise): String? {
        ensure(e)
        return when (e) {
            Exercise.WORD_STRESS -> stressItems.joinToString(". ") { if (it.stressed == 0) it.vowel + "-" + it.cons + it.vowel else it.vowel + it.cons + it.vowel }
            Exercise.VOWEL_TALK -> talkSentence
            Exercise.VOWEL_PAIRS -> if (pairsListen) listenWord.ifEmpty { null } else pairTargets.joinToString(". ")
            Exercise.HIATUS -> hiatus.joinToString(". ")
            Exercise.SYL_GRID -> gridCurrent().second.joinToString(", ") { it.replace("-", " ") }
            Exercise.VOWEL_SWAP -> swapSentence
            Exercise.NASALS -> nasalWords.joinToString(". ")
            else -> b2.sample(e)
        }
    }

    /** Dane bieżącej próby do oceny. */
    fun snapshot(e: Exercise): BookSnap = BookSnap(
        e, segPattern, segSound, burstSound, swellSound, spiralVowel, spiral.progress,
        if (spiral.startMs > 0 && spiral.endMs > 0) (spiral.endMs - spiral.startMs) / 1000.0 else null,
        stressItems, talkSentence, pairs, pairTargets, hiatus,
        gridCons, gridCurrent().first, gridCurrent().second, gridExpected(), gridWhisper, gridTempo,
        swapSentence, swapVowel, swapCipher, nasalWords, nasalQuizScore(),
        if (e in Book2Voice.HANDLED) b2.snapshot(e) else null
    )

    /** Wynik oceny (wywołuje ekran po analizie) – ćwiczenia z kilkoma nagraniami przechodzą do kolejnego etapu. */
    fun onResult(e: Exercise, values: Map<String, Double?>) = b2.onResult(e, values)
}

/** Niezmienna kopia stanu próby – do oceny w tle. */
class BookSnap(
    val ex: Exercise,
    val segPattern: BookContent.SegPattern, val segSound: String,
    val burstSound: String, val swellSound: String, val spiralVowel: String,
    val spiralProgress: Double, val spiralDrawSec: Double?,
    val stressItems: List<BookContent.StressItem>, val talkSentence: String,
    val pairs: List<Pair<String, String>>, val pairTargets: List<String>,
    val hiatus: List<String>,
    val gridCons: String, val gridName: String, val gridItems: List<String>, val gridExpected: Int, val gridWhisper: Boolean,
    val gridTempo: VoiceContent.StaccatoTempo,
    val swapSentence: String, val swapVowel: String, val swapCipher: Boolean,
    val nasalWords: List<String>, val nasalQuiz: Double?,
    val b2: Book2Snap? = null
)
