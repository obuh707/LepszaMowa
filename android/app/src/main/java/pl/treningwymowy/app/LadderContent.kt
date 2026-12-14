package pl.treningwymowy.app

/**
 * „Drabinka głoski” – ćwiczenie jednej głoski od najłatwiejszego do najtrudniejszego:
 * głoska → sylaby → słowa → dłuższe słowa → pary podobnych słów → wyrażenia → zdania → krótki tekst → rozmowa.
 * Słowa krótkie i zdania pochodzą z zestawów [WordSets]; reszta – tutaj (materiał własny).
 */
object LadderContent {

    /** Poziom drabinki; selfCheck = ocena własna (z lusterkiem), inaczej ocena rozpoznawaniem mowy. */
    enum class Level(val title: String, val icon: String, val selfCheck: Boolean, val sentences: Boolean) {
        SOUND("Sama głoska", "🔈", true, false),
        SYLLABLES("Sylaby", "🔡", true, false),
        WORDS("Krótkie słowa", "🔤", false, false),
        LONG_WORDS("Dłuższe słowa", "📏", false, false),
        PAIRS("Pary podobnych słów", "⚖", false, false),
        PHRASES("Wyrażenia", "🧩", false, true),
        SENTENCES("Zdania", "📝", false, true),
        TEXT("Krótki tekst", "📄", false, true),
        TALK("Rozmowa", "💬", true, false)
    }

    /** Próg zaliczenia poziomu (% pozycji zaliczonych). */
    const val PASS_PCT = 80.0

    class Sound(
        val key: String,                 // = id zestawu w WordSets
        val title: String,
        val sounds: String,              // co ćwiczymy (duże litery na ekranie)
        val howTo: String,               // jak ułożyć narządy mowy
        val isolation: List<String>,     // głoska w izolacji (wydłużona / powtarzana)
        val syllables: List<String>,     // grupy sylab do powtarzania
        val longWords: List<String>,
        val pairs: List<Pair<String, String>>,
        val phrases: List<String>,
        val texts: List<String>,
        val talk: List<String>,          // pytania do odpowiedzi pełnym zdaniem
        private val ownWords: List<String> = emptyList(),       // dla głosek bez zestawu w WordSets (z pakietów)
        private val ownSentences: List<String> = emptyList()
    ) {
        val set: WordSets.WordSet? get() = WordSets.get(key)
        val words: List<String> get() = (set?.words?.filter { VoiceAnalysis.syllabify(it).size <= 2 }?.ifEmpty { set?.words } ?: emptyList()) + ownWords
        val sentences: List<String> get() = (set?.sentences ?: emptyList()) + ownSentences

        /** Dodatki z zaimportowanych pakietów materiałów dla tej głoski. */
        private val extras: List<Materials.LadderExtra> get() = Materials.ladder().filter { it.sound == key }

        /** Pozycje danego poziomu (dla poziomów ocenianych rozpoznawaniem – lista do sesji). */
        fun items(level: Level): List<String> {
            val ex = extras
            return when (level) {
                Level.SOUND -> isolation + ex.flatMap { it.isolation }
                Level.SYLLABLES -> syllables + ex.flatMap { it.syllables }
                Level.WORDS -> words + ex.flatMap { it.words }
                Level.LONG_WORDS -> longWords + ex.flatMap { it.longWords }
                Level.PAIRS -> (pairs + ex.flatMap { it.pairs }).flatMap { listOf(it.first, it.second) }
                Level.PHRASES -> phrases + ex.flatMap { it.phrases }
                Level.SENTENCES -> sentences + ex.flatMap { it.sentences }
                Level.TEXT -> texts + ex.flatMap { it.texts }
                Level.TALK -> talk + ex.flatMap { it.talk }
            }.distinct()
        }
    }

    /** Głoski wbudowane + nowe głoski z pakietów materiałów (wpis „ladder” z polem „title” i nieznanym „sound”). */
    val SOUNDS: List<Sound> get() {
        val base = BASE_SOUNDS
        val known = base.map { it.key }.toSet()
        val extra = Materials.ladder().filter { it.sound !in known && it.title != null }
            .groupBy { it.sound }
            .map { (key, list) ->
                val first = list.first()
                // pozostałe treści tej głoski dokłada Sound.items() przez Materials.ladder()
                Sound(key, first.title ?: key, first.letters ?: key.uppercase(),
                    first.howTo ?: "Ćwicz starannie, z lusterkiem – najpierw powoli, potem coraz szybciej.",
                    emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
            }
        return base + extra
    }

    private val BASE_SOUNDS = listOf(
        Sound("r", "Głoska r", "R",
            "Czubek języka unieś za górne zęby i pozwól mu drgać na wydechu. Pomaga: szybkie „d-d-d” albo „tr”, a potem dłuższe „trrr”.",
            listOf("rrrr", "trrr", "drrr", "brrr", "prrr"),
            listOf("ra · ro · re · ru · ry", "ar · or · er · ur · yr", "ara · oro · ere · uru · yry",
                "tra · tro · tre · tru · try", "dra · dro · dre · dru · dry", "bra · bro · bre · bru · bry",
                "kra · kro · kre · kru · kry", "gra · gro · gre · gru · gry"),
            listOf("rakieta", "rabarbar", "dyrektor", "orkiestra", "kartofel", "parasolka", "pracownik", "rowerzysta",
                "restauracja", "ogrodnik", "marmolada", "przyroda", "rozmowa", "drukarka"),
            listOf("rak" to "lak", "rata" to "lata", "rano" to "lano", "rama" to "lama", "kura" to "kula", "pora" to "pola", "rok" to "lok"),
            listOf("rano w parku", "stary rower", "ruda wiewiórka", "kartka z życzeniami", "w teatrze", "drewniana brama",
                "trzy krowy", "na targu"),
            listOf("Rano Robert jeździ rowerem dookoła rynku. Przy ratuszu kupuje gazetę i bułkę z serem. Potem wraca przez park, gdzie rude wiewiórki biegają po drzewach.",
                "W ogrodzie dziadka rosną marchew, rzodkiewka i rabarbar. Dziadek codziennie rano podlewa grządki, a w sobotę zrywa truskawki na kompot."),
            listOf("Jak wygląda Twój poranek?", "Co rośnie w Twoim ogrodzie albo na balkonie?", "Dokąd lubisz jeździć na wycieczki?")),
        Sound("l", "Głoska l", "L",
            "Czubek języka oprzyj o dziąsła za górnymi zębami, boki języka luźne – powietrze płynie bokami. Bez zaokrąglania warg (to nie „ł”).",
            listOf("llll", "la la la", "le le le", "li li li"),
            listOf("la · lo · le · lu · li", "al · ol · el · ul · il", "ala · olo · ele · ulu · ili",
                "pla · plo · ple · plu", "kla · klo · kle · klu", "fla · flo · fle · flu", "bla · blo · ble · blu"),
            listOf("lokomotywa", "lemoniada", "telefon", "kalendarz", "olimpiada", "malina", "lodówka", "laleczka",
                "ulica", "lekarstwo", "pelargonia", "klawiatura"),
            listOf("lata" to "łata", "lama" to "rama", "lak" to "rak", "kula" to "kura", "lampa" to "rampa", "lok" to "rok", "lano" to "rano"),
            listOf("lody malinowe", "na polu", "w lesie", "list do Leny", "lalka w kołysce", "klucz do lodówki", "lampka na stole"),
            listOf("Latem Lena lubi lody malinowe. Wieczorem siada na ławce przy lesie i słucha, jak śpiewają ptaki. Lampa nad ławką zapala się, gdy robi się ciemno.",
                "Lekarz polecił mi spacery po lesie i lemoniadę z cytryną. Lubię chodzić aleją lipową, a potem odpoczywać w fotelu."),
            listOf("Jakie lody lubisz najbardziej?", "Jak wygląda las jesienią?", "Co lubisz robić latem?")),
        Sound("s", "Syczące: s, z, c, dz", "S Z C DZ",
            "Zęby blisko siebie, wargi w lekkim uśmiechu, czubek języka za dolnymi zębami. Powietrze płynie wąską szczeliną środkiem.",
            listOf("ssss", "zzzz", "c c c", "dz dz dz"),
            listOf("sa · so · se · su · sy", "za · zo · ze · zu · zy", "ca · co · ce · cu · cy", "dza · dzo · dze · dzu · dzy",
                "asa · oso · ese", "sta · sto · ste · stu", "ska · sko · ske · sku"),
            listOf("samochód", "sałatka", "zegarek", "cebula", "sukienka", "zabawka", "cytryna", "sąsiadka", "słoneczniki", "kosmetyczka"),
            listOf("sok" to "szok", "kasa" to "kasza", "sum" to "szum", "kosa" to "koza", "sad" to "zad", "kos" to "kosz"),
            listOf("sok z cytryny", "zegar w salonie", "sałatka z cebulą", "w samochodzie", "zielony sad", "cicha zatoka"),
            listOf("Sąsiadka z naprzeciwka sadzi w sadzie cebulę i sałatę. Co sobotę sprzedaje na targu soki z jabłek. Jej syn Zenek pomaga jej nosić skrzynki.",
                "Rano słońce świeci przez okno. Siadam przy stole, piję sok z cytryny i słucham radia. Za oknem cicho śpiewają sikorki."),
            listOf("Co zwykle jesz na śniadanie?", "Opisz swój samochód albo rower.", "Jak spędzasz sobotę?")),
        Sound("sz", "Szumiące: sz, ż/rz, cz, dż", "SZ Ż CZ DŻ",
            "Wargi lekko wysunięte i zaokrąglone, czubek języka uniesiony za górne zęby (nie dotyka ich). Szum jak szelest liści.",
            listOf("szszsz", "żżżż", "cz cz cz", "dż dż dż"),
            listOf("sza · szo · sze · szu", "ża · żo · że · żu", "cza · czo · cze · czu", "dża · dżo · dże · dżu",
                "asza · oszo · esze", "szta · szto · szte", "szka · szko · szke"),
            listOf("szachownica", "żyrafa", "czekolada", "czajniczek", "szuflada", "żaglówka", "szczoteczka", "dżungla",
                "czereśnia", "warsztat"),
            listOf("szok" to "sok", "kasza" to "kasa", "szum" to "sum", "czar" to "car", "szal" to "żal", "szyje" to "żyje", "kosz" to "kos"),
            listOf("szara szafa", "czarna czapka", "żółta żaglówka", "szklanka herbaty", "w szufladzie", "czekolada z orzechami"),
            listOf("W szufladzie leży szal babci i czarna czapka. Babcia szyje nową poszewkę, a dziadek czyta gazetę przy czajniku. Szary kot śpi na szafie.",
                "Na jeziorze pływa żółta żaglówka. Żeglarze szykują się do rejsu, a dzieci żegnają ich z brzegu i machają czapkami."),
            listOf("Co trzymasz w szufladzie biurka?", "Opisz swoją ulubioną czapkę albo szal.", "Jak wygląda Twoja kuchnia?")),
        Sound("si", "Ciszące: ś, ź, ć, dź, ń", "Ś Ź Ć DŹ",
            "Środek języka unieś do podniebienia, czubek za dolnymi zębami, wargi w uśmiechu. Szum miękki i wysoki.",
            listOf("śśśś", "źźźź", "ć ć ć", "dź dź dź"),
            listOf("sia · sio · się · siu", "zia · zio · zię · ziu", "cia · cio · cię · ciu", "dzia · dzio · dzię · dziu",
                "nia · nio · nię · niu", "aśa · ośo · eśe"),
            listOf("ciasteczko", "siekiera", "dziewczynka", "ziemniaki", "niedźwiedź", "ciężarówka", "śniadanie", "dzieciństwo"),
            listOf("Kasia" to "kasa", "Kasia" to "kasza", "kosi" to "kosy", "nosi" to "nosy", "wozi" to "wozy", "kozi" to "kozy"),
            listOf("ciepła herbata", "na śniadanie", "dzień dziecka", "ziemniaki z koperkiem", "siedem sikorek", "w cieniu"),
            listOf("Dziadek siedzi w cieniu pod wiśnią. Ciocia niesie mu ciasto i ciepłą herbatę. Dzieci bawią się obok i liczą, ile sikorek siedzi na gałęzi.",
                "Jesienią zbieramy ziemniaki i dynie. Wieczorem cała rodzina siada do kolacji i opowiada, co się zdarzyło w ciągu dnia."),
            listOf("Co zjadłeś dziś na śniadanie?", "Jak wspominasz swoje dzieciństwo?", "Kogo lubisz odwiedzać?")),
        Sound("kg", "Tylnojęzykowe: k, g, ch", "K G CH",
            "Tył języka unosi się i dotyka podniebienia miękkiego – jak przy „kaszlnięciu”. Czubek języka spokojnie za dolnymi zębami.",
            listOf("k k k", "g g g", "chchch", "ka ga ka ga"),
            listOf("ka · ko · ke · ku · ky", "ga · go · ge · gu", "cha · cho · che · chu", "aka · oko · eke", "aga · ogo · ege",
                "kla · kra · kwa", "gla · gra · gwa"),
            listOf("kukułka", "gołębie", "kalafior", "kogucik", "gitara", "kangury", "chomiki", "kuchenka", "galaretka", "kokarda"),
            listOf("kura" to "góra", "kra" to "gra", "kłos" to "głos", "kość" to "gość", "krab" to "grab"),
            listOf("kubek kakao", "gorąca kawa", "chleb z masłem", "gdzie jest klucz", "kolorowe kredki", "w kuchni"),
            listOf("Kuba gotuje w kuchni kakao. Kot kręci się koło kuchenki i czeka na kawałek kiełbasy. Gdy kakao jest gotowe, Kuba woła całą rodzinę.",
                "W galerii wisi obraz z kogutem i kurami. Goście chodzą od obrazu do obrazu i głośno komentują kolory."),
            listOf("Co lubisz gotować?", "Jakie zwierzęta lubisz?", "Gdzie kupujesz chleb?")),
        Sound("pb", "Wargowe: p, b, m, f, w", "P B M F W",
            "Wargi mocno się zamykają i wyraźnie otwierają. Przy f i w – dolna warga dotyka górnych zębów.",
            listOf("p p p", "b b b", "mmmm", "ffff", "wwww"),
            listOf("pa · po · pe · pu · py", "ba · bo · be · bu · by", "ma · mo · me · mu", "fa · fo · fe · fu", "wa · wo · we · wu",
                "pe · be · pe · be", "pa · ba · ma · pa · ba · ma"),
            listOf("parasol", "biedronka", "motylek", "fortepian", "wiewiórka", "pomarańcza", "banany", "mieszkanie",
                "fotografia", "wakacje"),
            listOf("pije" to "bije", "pas" to "bas", "półka" to "bułka", "pal" to "bal", "pąk" to "bąk", "puk" to "buk", "fala" to "wala"),
            listOf("biała bułka", "pod mostem", "mama i babcia", "w autobusie", "pyszne pierogi", "fioletowe fiołki"),
            listOf("Babcia piecze pyszne pierogi z borówkami. Mama pomaga jej lepić, a wnuki podjadają owoce z miski. Po obiedzie wszyscy idą na spacer nad wodę.",
                "W wakacje pojechaliśmy pociągiem nad morze. Po plaży biegały mewy, a w porcie pływały małe łodzie i statki."),
            listOf("Jakie pierogi lubisz najbardziej?", "Opowiedz o wakacjach nad wodą.", "Co widać z Twojego okna?"))
    )

    fun sound(key: String) = SOUNDS.firstOrNull { it.key == key } ?: SOUNDS.first()

    /** Klucz historii dla poziomu (sesje słów i zdań zapisują tu % zaliczonych). */
    fun historyKey(s: Sound, level: Level) = "LADDER_${s.key}_${level.name}"
}
