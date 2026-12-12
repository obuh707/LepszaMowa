package pl.treningwymowy.app

/** Treści ćwiczeń głosu i artykulacji. */
object VoiceContent {

    /** Sekcje menu ćwiczeń głosu (w kolejności). */
    val SECTIONS = linkedMapOf(
        "breath" to tr("Oddech", "Breathing"),
        "voice" to tr("Głos i głośność", "Voice and loudness"),
        "melody" to tr("Melodia, rytm i tempo", "Melody, rhythm and pace"),
        "art" to tr("Artykulacja", "Articulation"),
        "life" to tr("Mowa w prawdziwych warunkach", "Speech in real-life conditions"),
        "measure" to tr("Pomiary", "Measurements")
    )

    enum class Exercise(val title: String, val icon: String, val instruction: String, val section: String) {
        EXHALE(tr("Długi wydech – świeca", "Long exhale – candle"), "🕯",
            tr("Trzymaj telefon ok. 20 cm od ust. Weź szybki wdech nosem i wydychaj na „ffff” jak najdłużej i jak najrówniej – pasek ma się nie chwiać.", "Hold the phone about 20 cm (8 in) from your mouth. Take a quick breath through your nose and breathe out on “ffff” as long and as evenly as you can – the bar should not wobble."), "breath"),
        PUFFS(tr("Migający płomień", "Flickering flame"), "🔥",
            tr("Dmuchaj krótkimi wydechami „f! f! fff! f!” – raz krótko, raz dłużej, jakbyś poruszał płomieniem świecy. Przez 10 sekund.", "Blow short puffs “f! f! fff! f!” – sometimes short, sometimes longer, as if moving a candle flame. For 10 seconds."), "breath"),
        BREATH_WORDS(tr("Ile słów na jednym oddechu", "How many words on one breath"), "🌬",
            tr("Weź głęboki wdech i czytaj słowa po kolei na jednym wydechu, bez dobierania powietrza. Gdy zabraknie tchu – po prostu przestań.", "Take a deep breath and read the words in order on one exhale, without taking another breath. When you run out of breath – just stop."), "breath"),
        COUNT(tr("Liczenie na jednym oddechu", "Counting on one breath"), "🔢",
            tr("Weź oddech i licz na głos „jeden, dwa, trzy…” na jednym wydechu – głośno do samego końca.", "Take a breath and count aloud “one, two, three…” on one exhale – loudly right to the end."), "breath"),
        VOWEL(tr("Długie „aaaa”", "Long “aaah”"), "🅰",
            tr("Weź głęboki oddech i wydłużaj „aaaa” tak długo, jak możesz – równo i mocno, do końca oddechu.", "Take a deep breath and hold “aaah” as long as you can – steady and strong, to the end of your breath."), "voice"),
        ZONE(tr("Zielona strefa głośności", "Green loudness zone"), "🟩",
            tr("Czytaj tekst na głos tak, by wskaźnik głośności był w zielonej strefie.", "Read the text aloud so that the loudness meter stays in the green zone."), "voice"),
        EMOTION(tr("Jedno zdanie – różne emocje", "One sentence – different emotions"), "🎭",
            tr("Przeczytaj to samo zdanie trzy razy, za każdym razem z inną emocją. Przesadzaj śmiało – to ćwiczenie melodii i głośności.", "Read the same sentence three times, each time with a different emotion. Feel free to exaggerate – this exercises melody and loudness."), "melody"),
        GLIDE(tr("Zjeżdżalnia tonu", "Pitch slide"), "🎢",
            tr("Na „aaaa” przejedź głosem od najniższego do najwyższego tonu i z powrotem w dół.", "On “aaah”, slide your voice from your lowest to your highest pitch and back down."), "melody"),
        INTONATION(tr("Pytanie czy stwierdzenie", "Question or statement"), "❓",
            tr("Przeczytaj zdanie z właściwą intonacją: pytanie – ton w górę na końcu, stwierdzenie – w dół.", "Read the sentence with the right intonation: a question – pitch goes up at the end, a statement – down."), "melody"),
        SINGSONG(tr("Liczenie śpiewnie", "Sing-song counting"), "🎵",
            tr("Trzy rundy z krótką przerwą (2 s) między nimi: policz od 1 do 5 zwyczajnie, potem od 1 do 5 śpiewnie – wysoko i nisko, „po całej skali” – i znów od 1 do 5 zwyczajnie. Zobaczysz, czy zwykłe liczenie stało się żywsze.", "Three rounds with a short pause (2 s) between them: count from 1 to 5 normally, then from 1 to 5 in a sing-song voice – high and low, “all over the scale” – and again from 1 to 5 normally. You’ll see whether your normal counting became livelier."), "melody"),
        MEANING(tr("Słowo brzmi jak znaczenie", "Word sounds like its meaning"), "🔉",
            tr("Powiedz dwa słowa z krótką przerwą między nimi tak, żeby głos oddawał ich znaczenie – np. „wysoko” wysoko, a „nisko” nisko; „długi” długo, „krótki” krótko.", "Say two words with a short pause between them so that your voice shows their meaning – e.g. “high” high and “low” low; “long” long, “short” short."), "melody"),
        MELODIC(tr("Mowa śpiewana (dwa dźwięki)", "Melodic speech (two notes)"), "🎶",
            tr("Wypowiedz zwrot śpiewnie, na dwóch dźwiękach: sylaby ze strzałką ↑ wyżej, pozostałe niżej. Telefon wibracją podaje rytm – po jednej sylabie na wibrację. Najpierw posłuchaj wzoru (🔊).", "Say the phrase in a sing-song way on two notes: syllables with the ↑ arrow higher, the others lower. The phone gives the rhythm by vibrating – one syllable per vibration. Listen to the example first (🔊)."), "melody"),
        RHYTHM(tr("Mówienie w rytm", "Speaking to a beat"), "🎼",
            tr("Mów po jednej sylabie na każde uderzenie – podświetlona sylaba pokazuje, gdzie jesteś.", "Say one syllable on each beat – the highlighted syllable shows where you are."), "melody"),
        PACING(tr("Tablica tempa", "Pacing board"), "🟦",
            tr("Czytaj zdanie i przy każdym słowie dotknij kolejnego pola. Jedno słowo – jedno dotknięcie. To Ty nadajesz tempo – spokojnie i równo.", "Read the sentence and tap the next box with each word. One word – one tap. You set the pace – calmly and evenly."), "melody"),
        LOGOTOMY(tr("Sylaby (logotomy)", "Syllables (nonsense)"), "🔡",
            tr("Czytaj sylaby wyraźnie i równo, w spokojnym tempie. Każda sylaba osobno, z pracą warg i języka.", "Read the syllables clearly and evenly, at a calm pace. Each syllable separately, working your lips and tongue."), "art"),
        DDK("Pa-ta-ka", "🥁",
            tr("Powtarzaj sylaby jak najszybciej, ale równo i wyraźnie, przez około 8 sekund.", "Repeat the syllables as fast as you can, but evenly and clearly, for about 8 seconds."), "art"),
        TWISTERS(tr("Łamańce językowe", "Tongue twisters"), "👅",
            tr("Czytaj łamańce językowe – każde słowo jest oceniane osobno.", "Read the tongue twisters – each word is checked separately."), "art"),
        LONG_READ(tr("Czytanie dłuższego tekstu", "Reading a longer text"), "📄",
            tr("Przeczytaj cały tekst na głos. Sprawdzimy, czy głośność i wyraźność utrzymują się do końca.", "Read the whole text aloud. We’ll check whether loudness and clarity last to the end."), "life"),
        SCENE(tr("Scenki z życia", "Everyday role-plays"), "🎭",
            tr("Lektor jest drugą osobą w rozmowie. Odpowiadaj pełnymi zdaniami.", "The narrator is the other person in the conversation. Answer in full sentences."), "life"),
        NOISE(tr("Mówienie w hałasie", "Speaking in noise"), "🔊",
            tr("Telefon włączy szum tła. Przez pierwsze 2 sekundy nic nie mów (pomiar szumu), potem czytaj tekst tak, żeby przebić się przez gwar – wskaźnik w zielonej strefie. Zacznij od cichego szumu i podnoś poziom, gdy będzie łatwo.", "The phone will play background noise. Say nothing for the first 2 seconds (noise measurement), then read the text so you get through the noise – meter in the green zone. Start with quiet noise and raise the level when it gets easy."), "life"),
        WALK(tr("Mówienie w ruchu", "Speaking while walking"), "🚶",
            tr("Dwie próby po 30 sekund: najpierw mów na siedząco, potem to samo w czasie chodzenia. Trzymaj telefon w ręce, tak samo w obu próbach (nie w kieszeni).", "Two tries of 30 seconds: first speak while sitting, then the same while walking. Hold the phone in your hand the same way in both tries (not in a pocket)."), "life"),
        TREMOR(tr("Drżenie głosu", "Voice tremor"), "〰",
            tr("Mów „aaaa” spokojnie, w wygodnej wysokości i zwykłej głośności, przez ok. 7 sekund. Nie rób crescendo – liczy się równy dźwięk. Telefon ok. 20 cm od ust.", "Say “aaah” calmly, at a comfortable pitch and normal loudness, for about 7 seconds. Don’t get louder – a steady sound is what counts. Phone about 20 cm (8 in) from your mouth."), "measure"),
        FATIGUE(tr("Test zmęczenia głosu", "Voice fatigue test"), "🔋",
            tr("Policz na głos od 1 do 50, w zwykłym tempie i głośności (oddech bierz, kiedy chcesz). Sprawdzimy, czy pod koniec głos słabnie lub zmienia wysokość.", "Count aloud from 1 to 50 at your normal pace and loudness (breathe whenever you like). We’ll check whether your voice weakens or changes pitch towards the end."), "measure")
    }

    // ---------------------------------------------------------------- mowa śpiewana

    /** Zwroty do intonowania na dwóch dźwiękach (sylaba akcentowana – wyżej). */
    private val MELODIC_PHRASES_PL = listOf("dzień dobry", "dziękuję bardzo", "poproszę wodę", "dobranoc", "do widzenia",
        "smacznego", "mam na imię", "chcę herbaty", "gdzie jest łazienka", "pomóż mi proszę", "miłego dnia",
        "otwórz okno", "zamknij drzwi", "wszystkiego dobrego", "jestem głodny", "idę spać", "czekam na ciebie",
        "dobrze się czuję", "zadzwoń do mnie", "kocham was bardzo", "jutro sobota", "piękna pogoda")

    /** Sylaby zwrotu i to, czy są „wysokie” (przedostatnia sylaba słowa wielosylabowego). */
    val MELODIC_PHRASES: List<String> get() = byLang(MELODIC_PHRASES_PL, VoiceContentEn.MELODIC_PHRASES)

    fun melodicPattern(phrase: String): List<Pair<String, Boolean>> {
        if (Lang.EN) return phrase.split(" ").filter { it.isNotBlank() }.flatMap { w ->
            w.split("-").filter { it.isNotEmpty() }.map { s ->
                val letters = s.filter { it.isLetter() }
                val high = letters.isNotEmpty() && letters.all { it.isUpperCase() } && s != "I"   // WIELKIE litery = sylaba akcentowana
                (if (high) s.lowercase(Lang.locale) else s) to high
            }
        }
        val words = phrase.split(" ").filter { it.isNotBlank() }
        val out = ArrayList<Pair<String, Boolean>>()
        for (w in words) {
            val syl = VoiceAnalysis.syllabify(w)
            syl.forEachIndexed { i, s -> out.add(s to (syl.size >= 2 && i == syl.size - 2)) }
        }
        return out
    }

    // ---------------------------------------------------------------- hałas

    class NoiseType(val key: String, val label: String)
    val NOISES = listOf(NoiseType("cafe", tr("☕ gwar kawiarni", "☕ café chatter")), NoiseType("street", tr("🚗 ulica", "🚗 street")), NoiseType("tv", tr("📺 szum", "📺 static")))
    /** Poziomy szumu (ok. 6 dB różnicy między kolejnymi). Zaczynamy od cichego i podnosimy, gdy idzie dobrze. */
    val NOISE_LEVELS = listOf(tr("1 bardzo cichy", "1 very quiet") to 0.025, tr("2 cichy", "2 quiet") to 0.05, tr("3 średni", "3 medium") to 0.10, tr("4 głośny", "4 loud") to 0.18)
    const val NOISE_DEFAULT = 0.05

    // ---------------------------------------------------------------- mowa w ruchu

    private val WALK_TOPICS_PL = listOf("Opowiadaj, co dziś jadłeś i co lubisz jeść.", "Opowiadaj, jak wygląda Twoje mieszkanie.",
        "Opowiadaj o swoim ulubionym miejscu na spacer.", "Opisz, co robiłeś wczoraj od rana do wieczora.",
        "Opowiadaj o swojej rodzinie.", "Opowiadaj o ostatnich wakacjach.", "Opowiadaj, jak przygotować Twoje ulubione danie.")
    const val WALK_MS = 30_000

    private val TONGUE_TWISTERS_PL = listOf(
        "Stół z powyłamywanymi nogami.",
        "Król Karol kupił królowej Karolinie korale koloru koralowego.",
        "Czarna krowa w kropki bordo gryzła trawę, kręcąc mordą.",
        "Szedł Sasza suchą szosą.",
        "Trzy pstrągi w trzcinach trzepotały trzema płetwami.",
        "Szczupły szczupak szczerzył szczęki w szuwarach.",
        "Cieśla ciesał cienkie deski w cieniu cisów.",
        "Rozrzucone rzodkiewki rzucały rzęsisty cień.",
        "Pchła pchnęła pchłę, a pchła pchłę pchnęła.",
        "Wróbel wrócił w wiosenny wieczór do wierzby.",
        "Dzięcioł dziobał dziuplę w dziewięciu drzewach.",
        "Grzegorz grzebał grzebieniem w grządce z grzybami.",
        "Kasia kosiła kosą krzaki koło kościoła.",
        "Żaba żuła żółte żołędzie na żwirze.",
        // głoski szumiące
        "Sześć szarych szczurów szuka szczypiorku w szopie.",
        "Szymon szyje szare szorty z szorstkiego szalu.",
        "Czujna czapla czeka, czy czarny czajnik czknie.",
        "Pszczółka brzęczy w szczelinie zaszronionej szyby.",
        // syczące i ciszące
        "Zośka z Zuzią zbierały zioła za zagrodą.",
        "Cicha ciocia ciągnie ciężkie ciasto z cieplarni.",
        "Siedem sikorek siedziało na sośnie przy sianie.",
        "Ćma ćwiczyła ćwierkanie z ćwierkającym wróblem.",
        "Dźwig dźwiga dziesięć dzwonów do dzwonnicy.",
        // r i l
        "Rudy rak rano rwał różowe róże przy rowie.",
        "Trzech tragarzy targało trzy trzeszczące skrzynie.",
        "Lena lubi lody z lodówki w lilowej lodziarni.",
        "Lata leciały, lecz lipa ledwo urosła.",
        "Karol i Klara kroili kalarepę na kolację.",
        // tylnojęzykowe i wargowe
        "Kuba kupił kubek kakao w kiosku koło kina.",
        "Gruby gołąb gruchał głośno na gałęzi grabu.",
        "Chudy chomik chrupał chrupki w chłodnej chatce.",
        "Mama myje miskę, a Michał myje miotłę.",
        "Bardzo bogaty baran bawił się bębenkiem.",
        "Wesoła wiewiórka wiozła wiśnie wiklinowym wózkiem.",
        "Fryderyk fruwał fantazyjnie na fioletowym fotelu.",
        // nosowe i zbitki
        "Pięć pięknych pąków przy płocie pękło w południe.",
        "Gęś gęga, gąsior gęga, gąsięta też gęgają.",
        "Krzysiek krzyczał, że krzesło skrzypi w przedpokoju.",
        "Strzyżyk strzepnął strzępek z pstrokatego płaszcza.",
        "Pstrokaty pstrąg prześlizgnął się pod przęsłem."
    )

    class IntonationItem(val text: String, val question: Boolean)

    /** Te same słowa – raz jako pytanie, raz jako stwierdzenie. */
    private val INTONATION_BASES_PL = listOf(
        "Idziesz do domu", "Mama już wróciła", "Jutro będzie padać", "To jest twoja książka",
        "Kupiłeś chleb", "Zamknąłeś drzwi", "Pociąg już odjechał", "Masz wolny wieczór",
        "Obiad jest gotowy", "Dzwonił do ciebie lekarz", "Lubisz kawę z mlekiem", "Spotkamy się w niedzielę",
        "Dzieci już śpią", "Sklep jest otwarty", "Babcia przyjedzie w sobotę", "Pada śnieg",
        "Wyłączyłeś światło", "Zjesz z nami kolację", "Pies był na spacerze", "Autobus się spóźnia",
        "Lubisz pierogi", "Czytałeś tę książkę", "Kot wszedł na dach", "Masz bilet",
        "Woda już się gotuje", "Jedziemy jutro nad jezioro", "Dostałeś moją wiadomość", "Listonosz już był",
        "Znasz drogę", "To był twój pomysł"
    )

    fun intonationItems(): List<IntonationItem> =
        INTONATION_BASES.flatMap { listOf(IntonationItem("$it?", true), IntonationItem("$it.", false)) }

    /** „Słowo brzmi jak znaczenie”: para słów i cecha głosu, która ma je odróżnić (pierwsze ma jej więcej). */
    enum class Dim(val label: String) { PITCH(tr("wyżej", "higher")), LOUD(tr("głośniej", "louder")), LONG(tr("dłużej", "longer")) }
    class MeaningPair(val first: String, val second: String, val dim: Dim, val tip: String)
    private val MEANING_PAIRS_PL = listOf(
        MeaningPair("wysoko", "nisko", Dim.PITCH, "„wysoko” – wysokim głosem, „nisko” – niskim"),
        MeaningPair("w górę", "w dół", Dim.PITCH, "„w górę” – ton idzie w górę, „w dół” – schodzi nisko"),
        MeaningPair("ptaszek", "niedźwiedź", Dim.PITCH, "ptaszek cienko i wysoko, niedźwiedź nisko i ciężko"),
        MeaningPair("głośno", "cicho", Dim.LOUD, "„głośno” – mocnym głosem, „cicho” – prawie szeptem"),
        MeaningPair("hałas", "cisza", Dim.LOUD, "„hałas” – głośno i twardo, „cisza” – miękko i cicho"),
        MeaningPair("ogromny", "malutki", Dim.LOUD, "„ogromny” – szeroko i mocno, „malutki” – drobno i cicho"),
        MeaningPair("długi", "krótki", Dim.LONG, "„długi” – rozciągnij słowo, „krótki” – krótko i szybko"),
        MeaningPair("powoli", "szybko", Dim.LONG, "„powoli” – rozciągnij każdą sylabę, „szybko” – jednym tchem"),
        MeaningPair("daleko", "blisko", Dim.LONG, "„daleko” – jakbyś wołał w dal, przeciągle; „blisko” – krótko")
    )

    private val DDK_VARIANTS_PL = listOf("pa-pa-pa", "ta-ta-ta", "ka-ka-ka", "pa-ta-ka",
        // rytmiczne pary sylab na jednym wydechu – koordynacja warg i języka
        "tu-kne", "stu-ku pu-ku", "ti-ki ta-ki", "ti-ki tu-ku")

    /**
     * „Zjeżdżalnia tonu”: samogłoska albo grupa samogłosek. W grupie samogłoski zmienia się płynnie w trakcie
     * jazdy w górę (i w odwrotnej kolejności w dół) – bez przerywania głosu. Ocena (rozpiętość tonu) jest ta sama.
     */
    class GlideSound(val key: String, val vowels: List<String>) {
        val isGroup get() = vowels.size > 1
        val label get() = vowels.joinToString("–")
        val prompt get() = if (isGroup) vowels.joinToString(" → ") { it.repeat(3) } + "  ↗\n" +
            vowels.reversed().joinToString(" → ") { it.repeat(3) } + "  ↘"
            else "${vowels[0].repeat(3)}  ↗  ↘"
        val instruction get() = if (isGroup)
            tr("Jedź głosem od najniższego do najwyższego tonu, płynnie zmieniając samogłoski: ",
                "Slide your voice from your lowest to your highest pitch, smoothly changing the vowels: ") +
                vowels.joinToString(" → ") { "“$it”" } + tr(". W dół – w odwrotnej kolejności. Nie przerywaj głosu.", ". Coming down – in reverse order. Don’t break the sound.")
            else tr("Na „${vowels[0].repeat(4)}” przejedź głosem od najniższego do najwyższego tonu i z powrotem w dół.",
                "On “${vowels[0].repeat(4)}”, slide your voice from your lowest to your highest pitch and back down.")
    }

    val GLIDE_SOUNDS = listOfNotNull(
        GlideSound("a", listOf("a")), GlideSound("o", listOf("o")), GlideSound("u", listOf("u")),
        GlideSound("e", listOf("e")), GlideSound("i", listOf("i")), if (Lang.EN) null else GlideSound("y", listOf("y")),
        GlideSound("uoa", listOf("u", "o", "a")), GlideSound("aou", listOf("a", "o", "u")),
        GlideSound("iea", listOf("i", "e", "a")), GlideSound("ui", listOf("u", "i")),
        GlideSound("oi", listOf("o", "i")), GlideSound("aeiou", listOf("a", "e", "i", "o", "u"))
    )

    /** Klucz ustawienia „losowo” – nowa samogłoska / grupa przy każdym „Inne”. */
    const val GLIDE_RANDOM = "random"

    fun glideSound(key: String): GlideSound = GLIDE_SOUNDS.firstOrNull { it.key == key } ?: GLIDE_SOUNDS.first()

    /** Zdania neutralne do czytania z różnymi emocjami (ćwiczenie interpretacyjne). */
    private val EMOTION_SENTENCES_PL = listOf(
        "Wróciłeś wcześniej.", "Jutro jedziemy nad morze.", "To jest twój prezent.", "Pociąg już przyjechał.",
        "Zostało nam tylko pięć minut.", "Dzwonił do ciebie sąsiad.", "Kupiłam nowy płaszcz.",
        "Dziś będzie padał śnieg.", "Spotkamy się w sobotę.", "Ktoś zostawił otwarte okno.",
        "Obiad stoi na stole.", "Wygraliśmy ten mecz.",
        "Ktoś puka do drzwi.", "Zgasło światło.", "Babcia przyjedzie jutro.", "Skończyło się mleko.",
        "Dostałem list z urzędu.", "Pada deszcz.", "Autobus właśnie odjechał.", "Wygrałam sto złotych.",
        "Kot przyniósł mysz.", "Zaprosili nas na wesele.", "Sklep jest już zamknięty.", "Ten film trwa trzy godziny.",
        "Sąsiedzi znowu robią remont.", "Mamy nowego wnuka.", "Klucze zostały w domu.", "Lekarz chce się ze mną zobaczyć.",
        "Spadł pierwszy śnieg.", "To już ostatni kawałek ciasta."
    )

    /** (polecenie, krótka nazwa) – po trzy losowe na jedną rundę. */
    private val EMOTIONS_PL = listOf(
        "z radością" to "radość", "ze smutkiem" to "smutek", "ze zdziwieniem" to "zdziwienie",
        "ze złością" to "złość", "spokojnie, jak lektor wiadomości" to "spokój",
        "z dumą" to "duma", "z obawą" to "obawa"
    )

    /**
     * Logotomy – sylaby bez znaczenia do ćwiczeń dykcyjnych, generowane:
     * spółgłoska + szereg samogłosek (a, o, e, u, i, y) w kilku układach.
     * Zwraca (tekst do przeczytania, oczekiwana liczba sylab).
     */
    enum class LogoPattern(val label: String) { CV("pa po pe…"), VCV("apa opo…"), CVC("pap pop…"), CLUSTER("tra tro…") }

    // po angielsku bez „y” jako samogłoski i bez polskich głosek (sz, cz, ż, ś…) – za to th, sh, ch, v
    private val VOWELS6 = byLang(listOf("a", "o", "e", "u", "i", "y"), listOf("a", "o", "e", "u", "i"))
    // spółgłoski twarde: po nich zamiast „i” piszemy „y” tam, gdzie „i” nie występuje (sz, cz, ż, rz, c, s, z, dz)
    private val HARD = listOf("sz", "cz", "ż", "rz", "c", "s", "z", "dz")
    private val CONSONANTS = byLang(listOf("p", "b", "m", "t", "d", "n", "k", "g", "l", "r", "f", "w", "ch",
        "s", "z", "c", "sz", "ż", "cz"), listOf("p", "b", "m", "t", "d", "n", "k", "g", "l", "r", "f", "v", "w",
        "s", "z", "sh", "ch", "th", "h", "j"))
    private val SOFT = listOf("ś" to "si", "ź" to "zi", "ć" to "ci", "dź" to "dzi", "ń" to "ni")
    private val CLUSTERS = byLang(listOf("tr", "kr", "pr", "br", "dr", "gr", "pl", "bl", "kl", "st", "sk", "szcz",
        "strz", "pt", "tk", "wzd", "chrz", "spr"), listOf("tr", "kr", "pr", "br", "dr", "gr", "pl", "bl", "kl", "st", "sk",
        "sp", "sl", "sn", "fl", "fr", "thr", "shr", "spr", "str", "scr", "spl"))

    private fun vowelsFor(c: String) = if (!Lang.EN && c in HARD) listOf("a", "o", "e", "u", "y") else VOWELS6

    fun logotomy(pattern: LogoPattern): Pair<String, Int> = when (pattern) {
        LogoPattern.CV -> {
            if (!Lang.EN && Math.random() < 0.25) {
                val (_, sp) = SOFT.random()                    // np. sia sio sie siu si
                listOf("${sp}a", "${sp}o", "${sp}e", "${sp}u", sp).joinToString("  ") to 5
            } else {
                val c = CONSONANTS.random()
                val v = vowelsFor(c)
                v.joinToString("  ") { c + it } to v.size
            }
        }
        LogoPattern.VCV -> {
            // tylko spółgłoski, które wyraźnie przerywają dźwięk – inaczej „ala” zlewa się w jedną sylabę
            val c = byLang(listOf("p", "b", "t", "d", "k", "g", "f", "s", "sz"), listOf("p", "b", "t", "d", "k", "g", "f", "s", "sh")).random()
            val v = vowelsFor(c)
            v.joinToString("  ") { it + c + it } to v.size * 2
        }
        LogoPattern.CVC -> {
            val c = byLang(listOf("p", "b", "t", "d", "k", "g", "m", "n", "l", "r", "f", "s", "sz", "cz"),
                listOf("p", "b", "t", "d", "k", "g", "m", "n", "l", "f", "s", "sh", "ch")).random()
            val v = vowelsFor(c)
            v.joinToString("  ") { c + it + c } to v.size
        }
        LogoPattern.CLUSTER -> {
            val c = CLUSTERS.random()
            val v = if (!Lang.EN && (c.endsWith("cz") || c.endsWith("rz") || c.endsWith("z"))) listOf("a", "o", "e", "u", "y")
                else VOWELS6
            v.joinToString("  ") { c + it } to v.size
        }
    }

    class Scene(val title: String, val lines: List<Pair<String, String>>)   // (kwestia lektora, podpowiedź)

    private val SCENES_PL = listOf(
        Scene("W kawiarni", listOf(
            "Dzień dobry! Co podać?" to "np. kawę, herbatę, ciastko",
            "Dużą czy małą?" to "wybierz i powiedz, z czym",
            "Coś jeszcze do tego?" to "może coś słodkiego?",
            "Płaci pan kartą czy gotówką?" to "odpowiedz i podziękuj",
            "Dziękuję, smacznego! Zapraszam ponownie." to "pożegnaj się")),
        Scene("Telefon do przychodni", listOf(
            "Przychodnia, słucham?" to "przedstaw się i powiedz, w jakiej sprawie dzwonisz",
            "Do którego lekarza chce się pan zapisać?" to "podaj lekarza lub specjalność",
            "Jaki jest pana numer telefonu?" to "podaj numer, cyfra po cyfrze",
            "Pasuje wtorek o dziesiątej?" to "zgódź się albo zaproponuj inny termin",
            "Dobrze, zapisałam. Proszę przyjść dziesięć minut wcześniej." to "podziękuj i pożegnaj się")),
        Scene("Pytanie o drogę", listOf(
            "Przepraszam, czy wie pan, jak dojść na dworzec?" to "wytłumacz drogę",
            "Czy to daleko? Zdążę dojść w dziesięć minut?" to "oceń odległość",
            "A jest tam po drodze jakiś sklep?" to "opisz, co jest po drodze",
            "Bardzo dziękuję za pomoc!" to "odpowiedz uprzejmie")),
        Scene("W sklepie", listOf(
            "Dzień dobry, w czym mogę pomóc?" to "powiedz, czego szukasz",
            "Jaki rozmiar pan nosi?" to "podaj rozmiar lub opisz",
            "Mamy w kolorze czarnym i granatowym. Który woli pan?" to "wybierz i uzasadnij",
            "Przymierzalnia jest po lewej. Pasuje?" to "powiedz, czy pasuje",
            "Czy zapakować na prezent?" to "odpowiedz")),
        Scene("Rozmowa z sąsiadem", listOf(
            "Dzień dobry! Dawno pana nie widziałem. Co słychać?" to "opowiedz, co u ciebie",
            "A jak zdrowie rodziny?" to "opowiedz o bliskich",
            "Wybiera się pan gdzieś w weekend?" to "powiedz o planach",
            "Słyszał pan, że będą remontować naszą ulicę?" to "wyraź swoje zdanie",
            "No to do zobaczenia!" to "pożegnaj się")),
        Scene("U lekarza", listOf(
            "Dzień dobry, proszę usiąść. Co pana do mnie sprowadza?" to "opisz, co dolega",
            "Od kiedy to trwa?" to "podaj, od kiedy",
            "Czy bierze pan jakieś leki?" to "wymień leki lub powiedz, że nie",
            "Dobrze, wypiszę receptę. Ma pan jeszcze jakieś pytania?" to "zadaj pytanie lub podziękuj"))
    )

    /** Teksty do dłuższego czytania i do „zielonej strefy”. */
    val READING_TEXTS: List<Pair<String, String>> get() = if (Lang.EN)
        SpontaneousContent.STORIES.map { it.title to it.text } + VoiceContentEn.EXTRA_READING_TEXTS else READING_TEXTS_PL

    private val READING_TEXTS_PL: List<Pair<String, String>> =
        SpontaneousContent.STORIES.map { it.title to it.text } + listOf(
            "Jesień w parku" to "Jesienią park wygląda zupełnie inaczej niż latem. Liście na drzewach zmieniają kolor " +
                "na żółty, pomarańczowy i czerwony. Wiatr strąca je na alejki, a dzieci z radością biegają po " +
                "szeleszczących stertach. Wiewiórki zbierają orzechy i chowają je na zimę. Starsi ludzie siadają " +
                "na ławkach i wystawiają twarze do ostatnich ciepłych promieni słońca. Wieczorem robi się chłodno, " +
                "więc spacerowicze zapinają płaszcze i wracają do domów na gorącą herbatę.",
            "Targ w sobotę" to "W każdą sobotę na rynku odbywa się targ. Rolnicy przywożą świeże warzywa, owoce, jajka " +
                "i domowe sery. Pani Krystyna sprzedaje miód z własnej pasieki, a jej mąż – kiszone ogórki. " +
                "Klienci przychodzą wcześnie rano, żeby wybrać najlepsze produkty. Można tu porozmawiać, " +
                "zapytać o przepis i spróbować czegoś nowego. Koło południa stragany pustoszeją, " +
                "a sprzedawcy pakują skrzynki i odjeżdżają do domów."
        )

    // ------------------------------------------------------- treści w języku aplikacji (wersja angielska: VoiceContentEn)

    val WALK_TOPICS: List<String> get() = byLang(WALK_TOPICS_PL, VoiceContentEn.WALK_TOPICS)
    val TONGUE_TWISTERS: List<String> get() = byLang(TONGUE_TWISTERS_PL, VoiceContentEn.TONGUE_TWISTERS)
    val INTONATION_BASES: List<String> get() = byLang(INTONATION_BASES_PL, VoiceContentEn.INTONATION_BASES)
    val MEANING_PAIRS: List<MeaningPair> get() = byLang(MEANING_PAIRS_PL, VoiceContentEn.MEANING_PAIRS)
    val DDK_VARIANTS: List<String> get() = byLang(DDK_VARIANTS_PL, VoiceContentEn.DDK_VARIANTS)
    val EMOTION_SENTENCES: List<String> get() = byLang(EMOTION_SENTENCES_PL, VoiceContentEn.EMOTION_SENTENCES)
    val EMOTIONS: List<Pair<String, String>> get() = byLang(EMOTIONS_PL, VoiceContentEn.EMOTIONS)
    val SCENES: List<Scene> get() = byLang(SCENES_PL, VoiceContentEn.SCENES)
}
