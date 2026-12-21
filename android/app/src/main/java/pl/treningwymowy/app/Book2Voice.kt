package pl.treningwymowy.app

import android.content.SharedPreferences
import pl.treningwymowy.app.VoiceContent.Exercise

/**
 * Ćwiczenia z wersji 2.5 (pomysły z podręcznika dobrego mówienia – tylko mechanika, treści własne):
 * partytura tekstu, stopniowanie emocji, uśmiech w głosie, akcent w trudnych wyrazach, pułapki wymowy
 * i zoo głosowe. Stan i treść wspólne dla telefonu i komputera; [BookVoice] przekazuje tu te ćwiczenia.
 */
object Book2Content {

    // ------------------------------------------------------------ partytura tekstu

    /** Teksty do zaznaczania pauz (własne). */
    val SCORE_TEXTS = listOf(
        "Rano wyszedłem z domu wcześniej niż zwykle. Na przystanku nie było nikogo, autobus przyjechał pusty, a kierowca uśmiechnął się do mnie, jakby wiedział, że to będzie dobry dzień.",
        "Mój dziadek mawiał, że ogród uczy cierpliwości. Siejesz w kwietniu, podlewasz w maju, a pierwsze pomidory zrywasz dopiero w sierpniu. I każdy smakuje tak, jakby był pierwszy.",
        "Drodzy sąsiedzi, w sobotę o dziesiątej sprzątamy podwórko. Prosimy o rękawice i dobry humor. Po pracy zapraszamy na kawę i ciasto do altany przy trzepaku.",
        "Kiedy pierwszy raz stanąłem na scenie, nogi miałem jak z waty. Spojrzałem na salę, wziąłem głęboki oddech i zacząłem mówić. Po minucie strach zniknął, a zostało tylko to, co chciałem powiedzieć.",
        "W naszym mieście jest stara piekarnia. Pachnie w niej chlebem, cynamonem i drewnem. Pani Ania zna klientów po imieniu, a dzieciom zawsze daje rogalika na drogę.",
        "Wczoraj wieczorem zgasło światło w całej dzielnicy. Zapaliliśmy świeczki, wyjęliśmy stare gry i przez dwie godziny nikt nie zajrzał do telefonu. Szkoda, że prąd wrócił tak szybko."
    )

    fun scoreWords(text: String): List<String> = text.split(Regex("\\s+")).filter { it.isNotBlank() }

    /** Proponowane pauzy: po słowach kończących się znakiem interpunkcyjnym (bez ostatniego słowa). */
    fun scoreSuggested(text: String): Set<Int> {
        val w = scoreWords(text)
        return w.indices.filter { it < w.size - 1 && w[it].last() in ".,;:!?–" }.toSet()
    }

    // ------------------------------------------------------------ stopniowanie emocji

    /** Neutralne teksty do czytania w różnych rolach (własne przepisy). */
    val EMO_TEXTS = listOf(
        "Ugotuj ziemniaki w osolonej wodzie. Gdy będą miękkie, odcedź je i dodaj łyżkę masła.",
        "Pokrój jabłka w kostkę, posyp cynamonem i piecz pół godziny w średnio nagrzanym piekarniku.",
        "Do garnka wlej litr wody, wrzuć dwie marchewki, pietruszkę i kawałek selera. Gotuj na małym ogniu.",
        "Jajka ubij z cukrem na puszystą masę. Dodaj mąkę, wymieszaj delikatnie i przełóż do formy.",
        "Ogórki umyj, pokrój w plasterki i zalej śmietaną. Dodaj szczyptę soli i trochę koperku."
    )

    /** Rola: kierunek zmian głośności, rozpiętości tonu i tempa względem odczytu neutralnego (+1 / −1 / 0). */
    enum class Role(val label: String, val icon: String, val how: String, val loud: Int, val range: Int, val rate: Int) {
        JOY("radość", "😄", "od zadowolenia do euforii – coraz żywsza melodia, głośniej, szybciej", +1, +1, +1),
        SAD("smutek", "😢", "od przygnębienia do rozpaczy – coraz ciszej, wolniej, ton opada", -1, -1, -1),
        SCOLD("reprymenda", "😠", "od łagodnej uwagi do burzy – coraz mocniej, ostrzej, z naciskiem na słowa", +1, +1, 0),
        FOREIGN("dla cudzoziemca", "🌍", "sylabizując coraz wolniej i dokładniej – „patrz mi na usta”", 0, 0, -1)
    }

    val LEVELS = listOf("neutralnie", "lekko", "wyraźnie", "skrajnie – na całego")

    // ------------------------------------------------------------ uśmiech w głosie

    val SMILE_SENTENCES = listOf(
        "Dzień dobry, dzwonię w sprawie wczorajszego zamówienia.",
        "Bardzo się cieszę, że mogę dziś z państwem porozmawiać.",
        "Zapraszam na spotkanie w czwartek o osiemnastej.",
        "Dziękuję za wiadomość, odpowiem jeszcze dzisiaj.",
        "Witam wszystkich, zaczynamy za dwie minuty.",
        "Proszę się nie martwić, wszystko da się załatwić."
    )

    // ------------------------------------------------------------ akcent w trudnych wyrazach

    /** Wyraz podzielony na sylaby, indeks sylaby akcentowanej i zasada. */
    class StressWord(val syllables: List<String>, val stressed: Int, val rule: String) {
        val word get() = syllables.joinToString("")
        fun shown(i: Int = stressed) = syllables.mapIndexed { k, s -> if (k == i) s.uppercase() else s }.joinToString("·")
    }

    private const val R_YKA = "wyrazy z łaciny i greki na -yka, -ika: akcent na trzeciej sylabie od końca"
    private const val R_SMY = "czas przeszły z -śmy, -ście: akcent tam, gdzie bez tej końcówki (trzecia od końca)"
    private const val R_BY = "tryb przypuszczający: akcent tam, gdzie bez -by…, -byśmy (trzecia lub czwarta od końca)"
    private const val R_NIE = "„nie” przed wyrazem jednosylabowym bierze akcent na siebie"
    private const val R_PRZY = "przyimek przed jednosylabowym zaimkiem bierze akcent na siebie"
    private const val R_NORM = "zwykle w polszczyźnie: akcent na przedostatniej sylabie"

    val STRESS_WORDS = listOf(
        StressWord(listOf("mu", "zy", "ka"), 0, R_YKA),
        StressWord(listOf("fi", "zy", "ka"), 0, R_YKA),
        StressWord(listOf("tech", "ni", "ka"), 0, R_YKA),
        StressWord(listOf("po", "li", "ty", "ka"), 1, R_YKA),
        StressWord(listOf("gra", "ma", "ty", "ka"), 1, R_YKA),
        StressWord(listOf("ma", "te", "ma", "ty", "ka"), 2, R_YKA),
        StressWord(listOf("re", "pu", "bli", "ka"), 1, R_YKA),
        StressWord(listOf("czy", "ta", "li", "śmy"), 1, R_SMY),
        StressWord(listOf("by", "li", "śmy"), 0, R_SMY),
        StressWord(listOf("zro", "bi", "li", "śmy"), 1, R_SMY),
        StressWord(listOf("pi", "sa", "li", "ście"), 1, R_SMY),
        StressWord(listOf("po", "mo", "gli", "by", "śmy"), 1, R_BY),
        StressWord(listOf("słu", "cha", "li", "by", "ście"), 1, R_BY),
        StressWord(listOf("zro", "bił", "bym"), 0, R_BY),
        StressWord(listOf("nie", "mam"), 0, R_NIE),
        StressWord(listOf("nie", "był"), 0, R_NIE),
        StressWord(listOf("przy", "mnie"), 0, R_PRZY),
        StressWord(listOf("za", "nim"), 0, R_PRZY),
        StressWord(listOf("ka", "na", "pa"), 1, R_NORM),
        StressWord(listOf("te", "le", "fon"), 1, R_NORM),
        StressWord(listOf("po", "ma", "rań", "cza"), 2, R_NORM),
        StressWord(listOf("czy", "ta", "li"), 1, R_NORM)
    )

    // ------------------------------------------------------------ pułapki wymowy

    /** [word] – poprawnie, [wrong] – częsty błąd (zapis „jak słychać”), [confusion] – prawdziwe słowo, z którym błąd się myli. */
    class Pitfall(val word: String, val wrong: String, val kind: String, val rule: String, val confusion: String? = null)

    private const val K_TRZ = "trz, strz"
    private const val K_NAS = "nosówki"
    private const val K_HYPER = "nadpoprawność"
    private const val K_VOICE = "dźwięczność"
    private const val K_END = "końcówki"

    val BASE_PITFALLS = listOf(
        Pitfall("trzeba", "czeba", K_TRZ, "t i rz to dwie głoski – nie zlewaj ich w „cz”"),
        Pitfall("trzeci", "czeci", K_TRZ, "t i rz to dwie głoski – nie zlewaj ich w „cz”"),
        Pitfall("trzy", "czy", K_TRZ, "t i rz to dwie głoski – inaczej „trzy” brzmi jak „czy”", "czy"),
        Pitfall("ministrze", "miniszcze", K_TRZ, "s-t-rz: wszystkie trzy głoski"),
        Pitfall("będę", "bede", K_NAS, "w środku słowa ę przed d to „en”: będę = „bendę”, na końcu lekko „e”"),
        Pitfall("są", "som", K_NAS, "na końcu ą to nosowe „o”, nie „om”"),
        Pitfall("wąchać", "wonchać", K_NAS, "przed ch nosówka zostaje nosowa – bez „n”"),
        Pitfall("mięso", "mienso", K_NAS, "przed s nosówka zostaje nosowa – bez „n”"),
        Pitfall("wziąłem", "wzięłem", K_HYPER, "wziąć → wziąłem (mężczyzna), wzięłam (kobieta)"),
        Pitfall("zająłem", "zajęłem", K_HYPER, "zająć → zająłem (mężczyzna), zajęłam (kobieta)"),
        Pitfall("wziąć", "wziąść", K_HYPER, "bezokolicznik „wziąć” – bez „ś”"),
        Pitfall("włączać", "włanczać", K_HYPER, "„włączać” – nosowe ą, bez „n”"),
        Pitfall("poszedłem", "poszłem", K_HYPER, "iść → poszedłem (forma „poszłem” jest potoczna)"),
        Pitfall("gości", "kości", K_VOICE, "g jest dźwięczne – inaczej „gości” zabrzmią jak „kości”", "kości"),
        Pitfall("dama", "tama", K_VOICE, "d dźwięczne – z głosem od pierwszej chwili", "tama"),
        Pitfall("bije", "pije", K_VOICE, "b dźwięczne – wargi drgają razem z głosem", "pije"),
        Pitfall("koza", "kosa", K_VOICE, "z dźwięczne – słychać brzęczenie", "kosa"),
        Pitfall("szczyt", "szczy", K_END, "nie połykaj końcówki – wyraźne „t” na końcu"),
        Pitfall("most", "mos", K_END, "s-t na końcu: obie głoski"),
        Pitfall("kontrakt", "kontrak", K_END, "zbitka na końcu – wszystkie głoski"),
        Pitfall("wzrost", "wzros", K_END, "s-t na końcu: obie głoski")
    )

    // ------------------------------------------------------------ zoo głosowe

    enum class ZooDim(val label: String) { PITCH("wysoko – nisko"), LOUD("głośno – cicho"), LENGTH("długo – krótko") }

    /** Para zwierząt: [a] ma być wyżej / głośniej / dłużej niż [b]. */
    class ZooPair(val a: String, val aSound: String, val b: String, val bSound: String, val dim: ZooDim)

    val ZOO = listOf(
        ZooPair("🐱 kot", "miau", "🐄 krowa", "muuu", ZooDim.PITCH),
        ZooPair("🐭 mysz", "pi pi pi", "🐻 niedźwiedź", "bu bu bu", ZooDim.PITCH),
        ZooPair("🐦 ptaszek", "ćwir ćwir", "🐸 żaba", "kum kum", ZooDim.PITCH),
        ZooPair("🐶 pies", "hau hau!", "🐱 kotek", "mru mru", ZooDim.LOUD),
        ZooPair("🦁 lew", "aaau!", "🐭 myszka", "pi", ZooDim.LOUD),
        ZooPair("🐺 wilk", "auuuuu", "🦆 kaczka", "kwa", ZooDim.LENGTH),
        ZooPair("🫏 osioł", "iiiooo", "🐔 kura", "ko", ZooDim.LENGTH)
    )
}

class Book2Voice(private val prefs: SharedPreferences) {

    companion object {
        val HANDLED = setOf(Exercise.SCORE, Exercise.EMO_LEVELS, Exercise.SMILE, Exercise.STRESS_RULES, Exercise.PITFALLS, Exercise.ZOO)
        val NEEDS_MODEL = setOf(Exercise.PITFALLS)
        val RAW = setOf(Exercise.SCORE, Exercise.EMO_LEVELS, Exercise.SMILE, Exercise.STRESS_RULES, Exercise.ZOO)
        val PITCH = setOf(Exercise.EMO_LEVELS, Exercise.SMILE, Exercise.STRESS_RULES, Exercise.ZOO)
        val SAMPLE = setOf(Exercise.SCORE, Exercise.STRESS_RULES, Exercise.PITFALLS)
    }

    var ui: BookUi? = null
    private fun refresh() = ui?.refresh()
    private fun save(key: String, v: String) = prefs.edit().putString(key, v).apply()

    // --- partytura
    var scoreText = ""
    val scoreMarks = HashSet<Int>()
    // --- emocje
    var emoText = ""
    var emoRole = runCatching { Book2Content.Role.valueOf(prefs.getString("b2_role", "JOY") ?: "JOY") }.getOrDefault(Book2Content.Role.JOY)
    var emoStage = 0
    val emoMeasures = ArrayList<Triple<Double?, Double?, Double?>>()   // (głośność dB, rozpiętość półt., tempo syl/s)
    // --- uśmiech
    var smileSentence = ""
    var smileStage = 0
    var smileFirst: Pair<Double?, Double?>? = null                     // (jasność dB, ton Hz) bez uśmiechu
    // --- akcent
    var stressWords: List<Book2Content.StressWord> = emptyList()
    val stressAnswers = ArrayList<Int>()
    // --- pułapki
    var pitfalls: List<Book2Content.Pitfall> = emptyList()
    var pitfallShown: List<Pair<String, String>> = emptyList()        // kolejność przycisków w quizie
    val pitfallAnswers = ArrayList<Boolean>()
    // --- zoo
    var zoo: Book2Content.ZooPair = Book2Content.ZOO.first()
    private var zooStarted = false

    fun handles(e: Exercise) = e in HANDLED

    fun newContent(e: Exercise, next: Boolean = true) {
        when (e) {
            Exercise.SCORE -> {
                scoreText = (Book2Content.SCORE_TEXTS + Materials.scoreTexts()).filter { it != scoreText }.random()
                scoreMarks.clear(); scoreMarks += Book2Content.scoreSuggested(scoreText)
            }
            Exercise.EMO_LEVELS -> {
                if (next && emoStage > 0) return          // „Następne” po etapie – kolejny poziom tego samego tekstu
                emoText = (Book2Content.EMO_TEXTS + Materials.neutralTexts()).filter { it != emoText }.random()
                emoStage = 0; emoMeasures.clear()
            }
            Exercise.SMILE -> {
                if (next && smileStage > 0) return
                smileSentence = Book2Content.SMILE_SENTENCES.filter { it != smileSentence }.random()
                smileStage = 0; smileFirst = null
            }
            Exercise.STRESS_RULES -> {
                // trzy wyrazy o różnych zasadach, co najmniej jeden „wyjątek”
                val byRule = Book2Content.STRESS_WORDS.groupBy { it.rule }
                stressWords = byRule.keys.shuffled().take(3).map { byRule.getValue(it).random() }
                stressAnswers.clear()
            }
            Exercise.PITFALLS -> {
                val pool = (Materials.pitfalls().map { (w, wr) -> Book2Content.Pitfall(w, wr, "z pakietu", "poprawnie: „$w”") } +
                    Book2Content.BASE_PITFALLS)
                val byKind = pool.groupBy { it.kind }
                pitfalls = byKind.keys.shuffled().flatMap { k -> byKind.getValue(k).shuffled().take(1) }.take(5)
                    .let { if (it.size < 5) (it + pool.shuffled().filter { p -> p !in it }).take(5) else it }
                pitfallShown = pitfalls.map { p -> if (Math.random() < 0.5) p.word to p.wrong else p.wrong to p.word }
                pitfallAnswers.clear()
            }
            Exercise.ZOO -> if (next || !zooStarted) { zoo = Book2Content.ZOO.filter { it != zoo }.random(); zooStarted = true }
            else -> {}
        }
    }

    private fun ensure(e: Exercise) {
        val empty = when (e) {
            Exercise.SCORE -> scoreText.isEmpty()
            Exercise.EMO_LEVELS -> emoText.isEmpty()
            Exercise.SMILE -> smileSentence.isEmpty()
            Exercise.STRESS_RULES -> stressWords.isEmpty()
            Exercise.PITFALLS -> pitfalls.isEmpty()
            Exercise.ZOO -> !zooStarted
            else -> false
        }
        if (empty) newContent(e, next = false)
    }

    // ------------------------------------------------------------------ opcje

    fun options(e: Exercise): List<BookOpt> {
        ensure(e)
        val o = ArrayList<BookOpt>()
        when (e) {
            Exercise.SCORE -> {
                o += BookOpt("↺ pauzy na znakach") { scoreMarks.clear(); scoreMarks += Book2Content.scoreSuggested(scoreText); refresh() }
                o += BookOpt("✕ wyczyść") { scoreMarks.clear(); refresh() }
                val w = Book2Content.scoreWords(scoreText)
                w.forEachIndexed { i, word -> if (i < w.size - 1) o += BookOpt((if (i in scoreMarks) "$word |" else word), i in scoreMarks) {
                    if (!scoreMarks.remove(i)) scoreMarks += i; refresh()
                } }
            }
            Exercise.EMO_LEVELS -> Book2Content.Role.values().forEach { r ->
                o += BookOpt("${r.icon} ${r.label}", r == emoRole) { emoRole = r; save("b2_role", r.name); emoStage = 0; emoMeasures.clear(); refresh() }
            }
            Exercise.SMILE -> if (smileStage == 1) o += BookOpt("↺ od początku") { smileStage = 0; smileFirst = null; refresh() }
            Exercise.STRESS_RULES -> {
                val k = stressAnswers.size
                if (k < stressWords.size) {
                    val w = stressWords[k]
                    w.syllables.indices.forEach { i -> o += BookOpt(w.shown(i)) { answerStress(i) } }
                } else o += BookOpt("🔁 Zgadnij jeszcze raz") { stressAnswers.clear(); refresh() }
            }
            Exercise.PITFALLS -> {
                val k = pitfallAnswers.size
                if (k < pitfalls.size) {
                    val (a, b) = pitfallShown[k]
                    o += BookOpt(a) { answerPitfall(a) }
                    o += BookOpt(b) { answerPitfall(b) }
                } else o += BookOpt("🔁 Zgadnij jeszcze raz") { pitfallAnswers.clear(); refresh() }
            }
            Exercise.ZOO -> o += BookOpt("🎲 inne zwierzęta") { newContent(e); refresh() }
            else -> {}
        }
        return o
    }

    private fun answerStress(i: Int) {
        val k = stressAnswers.size
        if (k >= stressWords.size) return
        stressAnswers += i
        val w = stressWords[k]
        val ok = i == w.stressed
        refresh()
        ui?.status((if (ok) "✅ " else "➖ ") + "${w.shown()}: ${w.rule}." +
            if (stressAnswers.size >= stressWords.size) "  Teraz naciśnij Start i powiedz wszystkie trzy wyrazy." else "",
            if (ok) Tone.GOOD else Tone.WARN)
    }

    fun stressQuizScore(): Double? = if (stressAnswers.isEmpty()) null else
        100.0 * stressAnswers.withIndex().count { (i, a) -> stressWords.getOrNull(i)?.stressed == a } / stressAnswers.size

    private fun answerPitfall(choice: String) {
        val k = pitfallAnswers.size
        if (k >= pitfalls.size) return
        val p = pitfalls[k]
        val ok = choice == p.word
        pitfallAnswers += ok
        refresh()
        ui?.status((if (ok) "✅ Tak: „${p.word}”" else "➖ Poprawnie: „${p.word}”, nie „${p.wrong}”") + " – ${p.rule}." +
            if (pitfallAnswers.size >= pitfalls.size) "  Teraz naciśnij Start i przeczytaj wszystkie słowa." else "",
            if (ok) Tone.GOOD else Tone.WARN)
    }

    fun pitfallQuizScore(): Double? = if (pitfallAnswers.isEmpty()) null else 100.0 * pitfallAnswers.count { it } / pitfallAnswers.size

    // ------------------------------------------------------------------ polecenie

    fun promptSize(e: Exercise): Float = when (e) {
        Exercise.SCORE -> 21f
        Exercise.EMO_LEVELS -> 22f
        Exercise.SMILE -> 26f
        Exercise.STRESS_RULES -> 30f
        Exercise.PITFALLS -> 26f
        Exercise.ZOO -> 26f
        else -> 26f
    }

    fun prompt(e: Exercise): String {
        ensure(e)
        return when (e) {
            Exercise.SCORE -> Book2Content.scoreWords(scoreText).mapIndexed { i, w -> if (i in scoreMarks) "$w  |" else w }.joinToString(" ")
            Exercise.EMO_LEVELS -> "${emoRole.icon} ${emoRole.label} – ${Book2Content.LEVELS[emoStage]}  (${emoStage + 1}/4)\n\n„$emoText”"
            Exercise.SMILE -> (if (smileStage == 0) "1/2  😐 zwyczajnie, bez uśmiechu" else "2/2  😊 z uśmiechem – kąciki ust w górę") +
                "\n\n„$smileSentence”"
            Exercise.STRESS_RULES -> {
                val k = stressAnswers.size
                if (k < stressWords.size) stressWords.mapIndexed { i, w ->
                    when {
                        i < k -> w.shown()
                        i == k -> "${w.word} ?"
                        else -> w.word
                    }
                }.joinToString("\n")
                else stressWords.joinToString("\n") { it.shown() }
            }
            Exercise.PITFALLS -> {
                val k = pitfallAnswers.size
                if (k < pitfalls.size) "Jak powiedzieć poprawnie?\n\n" + pitfallShown[k].let { "${it.first}   czy   ${it.second}" } +
                    "\n\n(${k + 1} z ${pitfalls.size})"
                else pitfalls.joinToString("   ·   ") { it.word }
            }
            Exercise.ZOO -> "${zoo.a}: „${zoo.aSound}”\n⏸\n${zoo.b}: „${zoo.bSound}”\n\n" + when (zoo.dim) {
                Book2Content.ZooDim.PITCH -> "pierwsze WYSOKO, drugie NISKO"
                Book2Content.ZooDim.LOUD -> "pierwsze GŁOŚNO, drugie CICHO"
                Book2Content.ZooDim.LENGTH -> "pierwsze DŁUGO, drugie KRÓTKO"
            }
            else -> ""
        }
    }

    fun hint(e: Exercise): String = when (e) {
        Exercise.SCORE -> "Przyciskami ze słowami stawiasz i zdejmujesz pauzę („|”) po słowie. Potem Start: pauza tylko tam, gdzie kreska – i tam spokojny oddech."
        Exercise.EMO_LEVELS -> "Rola: ${emoRole.how}. " + if (emoStage == 0) "Najpierw przeczytaj tekst zwyczajnie, bez emocji."
            else "Poziom ${emoStage} z 3 – mocniej niż poprzednio."
        Exercise.SMILE -> if (smileStage == 0) "Przeczytaj zdanie zwyczajnie, z poważną twarzą." else
            "Teraz to samo zdanie z uśmiechem – szczerym, z kącikami ust w górę. Głos sam się rozjaśni."
        Exercise.STRESS_RULES -> if (stressAnswers.size < stressWords.size) "Wybierz, na której sylabie pada akcent. Potem powiesz wszystkie wyrazy."
            else "Powiedz trzy wyrazy z przerwą. Sylaba WIELKIMI literami – mocniej i trochę wyżej."
        Exercise.PITFALLS -> if (pitfallAnswers.size < pitfalls.size) "Wybierz przyciskiem poprawną wymowę." else
            "Przeczytaj wszystkie słowa po kolei, z przerwą – starannie, jak w słowniku wymowy."
        Exercise.ZOO -> "Najpierw pierwsze zwierzę, przerwa (ok. 1 s), potem drugie. Przesadzaj śmiało – to rozgrzewka!"
        else -> ""
    }

    /** (koniec po ciszy w ms, najdłuższe nagranie w ms, ton na żywo). */
    fun params(e: Exercise): Triple<Int, Int, Boolean> = when (e) {
        Exercise.SCORE -> Triple(2_500, 60_000, false)
        Exercise.EMO_LEVELS -> Triple(1_800, 30_000, true)
        Exercise.SMILE -> Triple(1_500, 15_000, true)
        Exercise.STRESS_RULES -> Triple(1_800, 20_000, true)
        Exercise.PITFALLS -> Triple(2_000, 30_000, false)
        Exercise.ZOO -> Triple(1_800, 15_000, true)
        else -> Triple(1_500, 30_000, false)
    }

    fun recordingStatus(e: Exercise): String = when (e) {
        Exercise.SCORE -> "Czytaj – pauza tylko przy kreskach…"
        Exercise.EMO_LEVELS -> "${emoRole.icon} ${Book2Content.LEVELS[emoStage]}…"
        Exercise.SMILE -> if (smileStage == 0) "😐 zwyczajnie…" else "😊 z uśmiechem…"
        Exercise.STRESS_RULES -> stressWords.joinToString(" – ") { it.shown() } + "…"
        Exercise.PITFALLS -> pitfalls.joinToString(" – ") { it.word } + "…"
        Exercise.ZOO -> "${zoo.aSound} … ${zoo.bSound}"
        else -> "Mów…"
    }

    fun sample(e: Exercise): String? {
        ensure(e)
        return when (e) {
            Exercise.SCORE -> Book2Content.scoreWords(scoreText).mapIndexed { i, w -> if (i in scoreMarks) w.trimEnd(',', ';', '–') + "." else w }.joinToString(" ")
            Exercise.STRESS_RULES -> stressWords.joinToString(". ") { it.word }
            Exercise.PITFALLS -> pitfalls.joinToString(". ") { it.word }
            else -> null
        }
    }

    /** Wynik oceny – zapamiętanie pomiarów etapów (emocje, uśmiech) i przejście do kolejnego etapu. */
    fun onResult(e: Exercise, values: Map<String, Double?>) {
        when (e) {
            Exercise.EMO_LEVELS -> {
                if (values["stage"] == null) return
                emoMeasures += Triple(values["loud"], values["range"], values["rate"])
                emoStage = if (emoStage >= 3) { emoMeasures.clear(); 0 } else emoStage + 1
            }
            Exercise.SMILE -> {
                if (values["stage"] == null) return
                if (smileStage == 0) { smileFirst = values["bright"] to values["f0"]; smileStage = 1 }
                else { smileStage = 0; smileFirst = null }
            }
            else -> {}
        }
    }

    fun snapshot(e: Exercise): Book2Snap = Book2Snap(
        e, scoreText, scoreMarks.toSet(), emoText, emoRole, emoStage, emoMeasures.toList(),
        smileSentence, smileStage, smileFirst, stressWords, stressQuizScore(), pitfalls, pitfallQuizScore(), zoo
    )
}

/** Niezmienna kopia stanu próby – do oceny w tle. */
class Book2Snap(
    val ex: Exercise,
    val scoreText: String, val scoreMarks: Set<Int>,
    val emoText: String, val emoRole: Book2Content.Role, val emoStage: Int, val emoMeasures: List<Triple<Double?, Double?, Double?>>,
    val smileSentence: String, val smileStage: Int, val smileFirst: Pair<Double?, Double?>?,
    val stressWords: List<Book2Content.StressWord>, val stressQuiz: Double?,
    val pitfalls: List<Book2Content.Pitfall>, val pitfallQuiz: Double?,
    val zoo: Book2Content.ZooPair
)
