package pl.treningwymowy.app

/** Treści zadań mowy spontanicznej. */
object SpontaneousContent {

    /** Sekcje menu (w kolejności). */
    class Section(val title: String, val info: String)
    val SECTIONS = mapOf(
        "basic" to Section(tr("Podstawy", "Basics"), ""),
        "clear" to Section(tr("Mów jasno i na luzie", "Speak clearly and easily"), tr("Gotowe plany wypowiedzi i zabawy na myślenie w biegu. Nie musi być idealnie – ma być jasno.", "Ready-made speaking plans and games for thinking on your feet. It doesn’t have to be perfect – just clear.")),
        "story" to Section(tr("Opowiadanie", "Storytelling"), tr("Jak zacząć, żeby słuchacz chciał słuchać dalej, i jak sprawić, by zobaczył to, o czym mówisz.", "How to start so the listener wants to hear more, and how to make them see what you are talking about.")),
        "talk" to Section(tr("Rozmowa", "Conversation"), tr("Przedstawianie się, pogawędka, dobre pytania, słuchanie ze zrozumieniem i spokojna rozmowa o tym, co przeszkadza.", "Introducing yourself, small talk, good questions, active listening and calmly talking about what bothers you.")),
        "humor" to Section(tr("Z humorem", "With humour"), tr("Humor zbliża ludzi. Tu ćwiczysz pomysły i wyczucie chwili – pauzę przed puentą.", "Humour brings people together. Here you practise ideas and timing – the pause before the punchline.")),
        "memory" to Section(tr("Słowa i pamięć", "Words and memory"), tr("Szukanie słów, pamięć słuchowa i mowa automatyczna – pomocne m.in. po udarze i przy kłopotach ze znajdowaniem słów.", "Word finding, auditory memory and automatic speech – helpful e.g. after a stroke and with word-finding difficulties."))
    )

    enum class Task(val title: String, val icon: String, val instruction: String, val section: String = "basic") {
        QUESTION(tr("Pytania otwarte", "Open questions"), "💬",
            tr("Odpowiedz na pytanie pełnymi zdaniami. Mów spokojnie, około minuty.", "Answer the question in full sentences. Speak calmly for about a minute.")),
        STORY3(tr("Historyjka z trzech słów", "Three-word story"), "🧩",
            tr("Wymyśl krótką historyjkę, w której użyjesz wszystkich trzech słów.", "Make up a short story that uses all three words.")),
        PICTURE(tr("Opis obrazka", "Describe a picture"), "🖼",
            tr("Opisz zdjęcie: kto lub co na nim jest, co się dzieje, gdzie to jest, jakie są kolory.", "Describe the photo: who or what is in it, what is happening, where it is, what the colours are.")),
        CATEGORY(tr("Wymień jak najwięcej", "Name as many as you can"), "⏱",
            tr("Masz minutę. Wymieniaj jak najwięcej różnych słów z kategorii.", "You have one minute. Name as many different words from the category as you can.")),
        RETELL(tr("Opowiedz własnymi słowami", "Retell in your own words"), "📖",
            tr("Posłuchaj historyjki, a potem opowiedz ją własnymi słowami.", "Listen to the story, then tell it in your own words.")),
        // --- mów jasno i na luzie ---
        STRUCTURE(tr("Mów według planu", "Speak to a plan"), "🧭",
            tr("Mów krok po kroku według planu. Gdy przechodzisz do kolejnego kroku, naciśnij duży przycisk.", "Speak step by step following the plan. When you move on to the next step, press the big button."), "clear"),
        SELL(tr("Sprzedaj to!", "Sell it!"), "🛒",
            tr("Przekonaj tę osobę do zakupu: jaki ma problem, jak go rozwiąże ta rzecz i co dzięki temu zyska.", "Persuade this person to buy it: what problem they have, how this thing solves it and what they gain."), "clear"),
        BREVITY(tr("Krócej i krócej", "Shorter and shorter"), "✂️",
            tr("Powiedz to samo trzy razy: najpierw w ok. 50 słowach, potem w 25, na koniec w 12.", "Say the same thing three times: first in about 50 words, then in 25, and finally in 12."), "clear"),
        SUMMARY(tr("Krótko mówiąc", "In short"), "🎯",
            tr("Posłuchaj rozwlekłej wypowiedzi. Streść ją jednym zdaniem, zaczynając od „Krótko mówiąc…”.", "Listen to a long-winded message. Sum it up in one sentence, starting with “In short…”."), "clear"),
        BREATH(tr("Oddech przed odpowiedzią", "Breathe before answering"), "🌬",
            tr("Po pytaniu nie zaczynaj od razu. Naciśnij przycisk, weź spokojny wdech nosem i dopiero wtedy odpowiedz – bez „yyy” na początku.", "After the question, don’t start straight away. Press the button, take a calm breath through your nose and only then answer – without “um” at the start."), "clear"),
        SIMILAR(tr("Co je łączy?", "What do they have in common?"), "🔗",
            tr("Dwie rzeczy, które nic ze sobą nie łączy. Znajdź jak najwięcej podobieństw – śmiało, im zabawniej, tym lepiej: „Oba…”, „Tak samo jak…”.", "Two things that have nothing to do with each other. Find as many similarities as you can – the funnier the better: “Both…”, “Just like…”."), "clear"),
        FLOW(tr("Strumień myśli", "Stream of thought"), "🌊",
            tr("Mów przez około minutę o tym, co widzisz, słyszysz i myślisz – tu i teraz. Nie zatrzymuj się i nie oceniaj, liczy się płynność.", "Talk for about a minute about what you see, hear and think – here and now. Don’t stop and don’t judge – fluency is what counts."), "clear"),
        EXPLAIN(tr("Wyjaśnij prosto", "Explain simply"), "🧭",
            tr("Wyjaśnij codzienną czynność tak, żeby zrozumiał ją ktoś, kto robi to pierwszy raz. Najpierw w jednym zdaniu o co chodzi, potem kroki po kolei.", "Explain an everyday task so that someone doing it for the first time would understand. First say in one sentence what it is about, then the steps in order."), "clear"),
        WRONG_NAME(tr("Zła nazwa", "Wrong name"), "🙃",
            tr("Na ekranie pojawiają się przedmioty. Nazwij każdy szybko i ŹLE – byle jak, byle nie prawdziwą nazwą.", "Objects appear on the screen. Name each one quickly and WRONGLY – anything, as long as it’s not the real name."), "clear"),
        // --- opowiadanie ---
        SPINE(tr("Oś opowieści", "Story spine"), "🪢",
            tr("Opowiedz bajkę, zaczynając każdą część od podanych słów. Przyciskiem przechodzisz dalej.", "Tell a fairy tale, starting each part with the given words. Use the button to move on."), "story"),
        WORD_INJECT(tr("Niespodziewane słowo", "Surprise word"), "🎲",
            tr("Opowiadaj historię na podany temat. Co 20 sekund pojawi się nowe słowo – wpleć je w opowieść, nawet jeśli nie pasuje!", "Tell a story on the given topic. Every 20 seconds a new word appears – weave it into the story, even if it doesn’t fit!"), "story"),
        STORY_START(tr("Dokończ historię", "Finish the story"), "📖",
            tr("Masz pierwsze zdanie historii. Opowiadaj dalej – co się stało, kto się pojawił, jak to się skończyło.", "You have the first sentence of a story. Carry on – what happened, who appeared, how it ended."), "story"),
        MORAL(tr("Historia z morałem", "Story with a moral"), "💡",
            tr("Opowiedz prawdziwą historię w trzech krokach: co się wydarzyło, co się przez to zmieniło i jaki z tego wniosek. Przyciskiem przechodzisz dalej.", "Tell a true story in three steps: what happened, what changed because of it and what the lesson is. Use the button to move on."), "story"),
        OPENING(tr("Mocny początek", "Strong opening"), "🎬",
            tr("Masz 30 sekund na początek opowieści. Zacznij od razu od sceny – bez „Dzień dobry, chciałbym opowiedzieć…”.", "You have 30 seconds to start a story. Start straight with a scene – no “Hello, I’d like to tell you…”."), "story"),
        SENSES(tr("Film w głowie", "Film in your head"), "👁",
            tr("Opisz wspomnienie tak, żeby słuchacz je zobaczył, usłyszał, poczuł zapach, smak i dotyk.", "Describe a memory so that the listener can see it, hear it, smell, taste and touch it."), "story"),
        // --- rozmowa ---
        COMPLIMENT(tr("Przyjmij komplement", "Accept a compliment"), "🌷",
            tr("Ktoś mówi Ci komplement. Podziękuj, nie zbywaj go („e tam”, „to nic takiego”) i pociągnij rozmowę jednym zdaniem.", "Someone pays you a compliment. Say thank you, don’t brush it off (“oh, it’s nothing”) and keep the conversation going with one sentence."), "talk"),
        PRAISE(tr("Pochwal konkretnie", "Praise specifically"), "👏",
            tr("Pochwal kogoś konkretnie: co dokładnie zrobił i co to dla Ciebie znaczyło. Zamiast „super” – „Dzięki temu, że…”.", "Praise someone specifically: what exactly they did and what it meant to you. Instead of “great” – “Thanks to you…”."), "talk"),
        INTRODUCE(tr("Przedstaw się", "Introduce yourself"), "👋",
            tr("Wyobraź sobie sytuację i zacznij rozmowę: pierwsze zdanie, przedstaw się i powiedz, o co chodzi. Głośno i pewnie.", "Imagine the situation and start the conversation: a first sentence, introduce yourself and say what it is about. Loud and confident."), "talk"),
        YES_AND(tr("Tak, i…", "Yes, and…"), "🤝",
            tr("Posłuchaj pomysłu. Przyjmij go, zaczynając od „Tak, i…”, i dodaj coś od siebie. Bez „ale”!", "Listen to the idea. Accept it by starting with “Yes, and…” and add something of your own. No “but”!"), "talk"),
        SMALL_TALK(tr("Pogawędka", "Small talk"), "☕",
            tr("Ktoś zagaduje. Nie odbijaj jak lustro – dorzuć coś od siebie i zakończ pytaniem, które otwiera rozmowę.", "Someone starts chatting. Don’t just mirror them – add something of your own and end with a question that opens up the conversation."), "talk"),
        OPEN_QUESTION(tr("Pytanie, które otwiera", "A question that opens up"), "❓",
            tr("Zamień nudne pytanie na takie, po którym rozmówca opowie historię. Nie zaczynaj od „czy”.", "Turn a boring question into one that makes the other person tell a story. Don’t start with “do/are/is”."), "talk"),
        RALLY(tr("Odbij piłeczkę", "Return the ball"), "🎾",
            tr("Rozmowa jest jak tenis. Posłuchaj, co mówi rozmówca: zareaguj, dorzuć coś od siebie i odbij pytaniem. Przyciskiem przechodzisz dalej.", "Conversation is like tennis. Listen to what the other person says: react, add something of your own and return a question. Use the button to move on."), "talk"),
        PARAPHRASE(tr("Czy dobrze rozumiem?", "Do I understand correctly?"), "👂",
            tr("Posłuchaj rozmówcy. Oddaj sens jego słów własnymi słowami („Jeśli dobrze rozumiem…”) i zadaj jedno pytanie, które pogłębia temat.", "Listen to the other person. Put the meaning of their words in your own words (“If I understand correctly…”) and ask one question that goes deeper."), "talk"),
        CALM_REPLY(tr("Spokojnie pod ostrzałem", "Calm under fire"), "🥋",
            tr("Ktoś jest zdenerwowany. Odpowiedz spokojnie, krok po kroku – przyciskiem przechodzisz do kolejnego kroku.", "Someone is upset. Answer calmly, step by step – use the button to move to the next step."), "talk"),
        I_MESSAGE(tr("Powiedz, co Ci przeszkadza", "Say what bothers you"), "🕊",
            tr("Powiedz spokojnie, co Ci przeszkadza: co się stało, jak się z tym czujesz i o co prosisz. Bez oskarżeń. Przyciskiem przechodzisz dalej.", "Calmly say what bothers you: what happened, how you feel about it and what you are asking for. No accusations. Use the button to move on."), "talk"),
        // --- humor ---
        HUMOR(tr("Z przymrużeniem oka", "Tongue in cheek"), "😄",
            tr("Powiedz coś zabawnego o codziennej sprawie: najpierw prawda, potem za co jej nie znosisz, a na koniec – za co ją uwielbiasz.", "Say something funny about an everyday thing: first the truth, then why you can’t stand it, and finally – why you love it."), "humor"),
        PUNCHLINE(tr("Pauza przed puentą", "Pause before the punchline"), "⏸",
            tr("Przeczytaj żart. Przed puentą (pogrubioną) zrób krótką pauzę, a puentę powiedz wyraźnie i nie ciszej.", "Read the joke. Make a short pause before the punchline (in bold), and say the punchline clearly and no quieter."), "humor"),
        // --- słowa i pamięć ---
        LETTER(tr("Słowa na literę", "Words with a letter"), "🔤",
            tr("Masz minutę. Wymieniaj jak najwięcej różnych słów zaczynających się na podaną literę. Bez imion i nazw własnych.", "You have one minute. Name as many different words starting with the given letter as you can. No names or proper nouns."), "memory"),
        SPAN(tr("Coraz dłuższe zdania", "Longer and longer sentences"), "🧠",
            tr("Posłuchaj zdania i powtórz je dokładnie. Po udanej próbie zdanie się wydłuża. Dwie nieudane próby z rzędu kończą ćwiczenie.", "Listen to the sentence and repeat it exactly. After a successful try the sentence gets longer. Two failed tries in a row end the exercise."), "memory"),
        AUTOMATIC(tr("Mowa automatyczna", "Automatic speech"), "🔁",
            tr("Wymień po kolei to, o co prosi zadanie – albo dokończ przysłowie. To mowa „z pamięci”, bez szukania słów.", "Say in order what the task asks for – or finish the saying. This is speech “from memory”, without searching for words."), "memory")
    }

    /** Zadania z planem wypowiedzi zaznaczanym przyciskiem (kroki). */
    val STEP_TASKS = setOf(Task.STRUCTURE, Task.SELL, Task.SPINE, Task.CALM_REPLY, Task.HUMOR, Task.RALLY, Task.I_MESSAGE, Task.MORAL)

    // ------------------------------------------------------- zadania z inspiracji książkami (materiał własny)

    /** „Niespodziewane słowo”: co tyle sekund pojawia się nowe słowo do wplecenia w opowieść. */
    const val INJECT_EVERY_S = 20
    const val INJECT_MAX = 5
    private val INJECT_TOPICS_PL = listOf("Mój najdziwniejszy dzień", "Wycieczka, która poszła nie tak", "Wizyta u sąsiada",
        "Zwykły poranek, który zrobił się niezwykły", "Zakupy na targu", "Podróż pociągiem")
    private val INJECT_WORDS_PL = listOf("parasol", "słoń", "rakieta", "babcia", "pizza", "latarnia", "pingwin", "zegarek", "rower",
        "tort", "kapelusz", "ogórek", "list", "gitara", "smok", "deszcz", "telefon", "wiadro", "fortepian", "kaktus",
        "balon", "klucz", "krowa", "pociąg", "lody")

    /** „Co je łączy?”: para rzeczy bez związku – szukamy podobieństw. */
    private val SIMILAR_PAIRS_PL = listOf("kot i fotel", "pies i parasol", "babcia i biblioteka", "ryba i rower", "słoń i szafa",
        "pszczoła i fabryka", "dziecko i ogród", "żółw i autobus", "kura i budzik", "koń i pociąg", "kwiat i telefon",
        "ptak i samolot", "chleb i książka", "księżyc i zegar")
    private val SIMILAR_MARKERS_PL = listOf("oba", "obie", "obydwa", "oboje", "też", "również", "tak samo", "podobnie", "zarówno",
        "tak jak", "jeden i drugi", "każdy z nich", "i to", "też ma", "też jest", "też może")

    /** „Dokończ historię”: pierwsze zdanie, dalej opowiada użytkownik. */
    private val STORY_STARTS_PL = listOf(
        "Otworzyłem drzwi, a na wycieraczce leżała paczka z moim imieniem – ale bez nadawcy…",
        "Telefon zadzwonił o trzeciej w nocy. Odezwał się głos, którego nie słyszałem od lat…",
        "W autobusie ktoś zostawił walizkę. Kierowca spojrzał na mnie i powiedział: „Pan ją weźmie”…",
        "Pies sąsiadów przyniósł mi rano stary, zardzewiały klucz…",
        "Na strychu, pod starym kocem, znalazłam zeszyt z napisem „Nie otwierać przed świętami”…",
        "Wysiadłem z pociągu na stacji, której nie było na żadnej mapie…",
        "Babcia powiedziała: „Mam dla ciebie tajemnicę, ale musisz mi coś obiecać”…",
        "Kiedy wróciłem z wakacji, w moim ogrodzie stał namiot…")

    /** „Strumień myśli”: długie przerwy liczymy od tylu sekund (jak w miarach mowy). */
    const val FLOW_TARGET_S = 60

    /** „Wyjaśnij prosto”: codzienne czynności do wyjaśnienia krok po kroku. */
    private val EXPLAIN_TOPICS_PL = listOf("Jak zaparzyć herbatę?", "Jak ugotować jajko na miękko?", "Jak wysłać SMS?",
        "Jak dojść z Twojego domu do najbliższego sklepu?", "Jak zasadzić kwiatek w doniczce?", "Jak przyszyć guzik?",
        "Jak zrobić dobrą kanapkę?", "Jak włączyć pralkę?", "Jak przygotować się do wizyty u lekarza?",
        "Jak zrobić zdjęcie telefonem i wysłać je rodzinie?")
    private val ORDER_WORDS_PL = listOf("najpierw", "na początku", "potem", "następnie", "później", "po czym", "po tym",
        "na koniec", "na końcu", "wreszcie", "dopiero", "kiedy", "gdy", "teraz", "zanim")

    /** „Historia z morałem”: iskra – zmiana – wniosek. */
    private val MORAL_TOPICS_PL = listOf("Raz, kiedy się pomyliłem…", "Dzień, w którym ktoś mi pomógł",
        "Coś, czego nauczyło mnie dziecko albo wnuk", "Sytuacja, w której się bałem, a jednak spróbowałem",
        "Rada, którą dostałem i która się sprawdziła", "Pierwszy dzień w nowym miejscu")
    private val MORAL_STEPS_PL = listOf("Iskra – co się wydarzyło (konkretna sytuacja)", "Zmiana – co się zmieniło w Tobie albo w bohaterze",
        "Wniosek – czego to uczy słuchacza")

    /** Komplementy do przyjęcia. */
    private val COMPLIMENTS_PL = listOf("Ale ładnie dziś wyglądasz!", "Świetnie to wczoraj ugotowałeś!", "Masz naprawdę piękny ogród.",
        "Bardzo mądrze to powiedziałeś na zebraniu.", "Ładny sweter – bardzo ci pasuje.", "Ale ładnie śpiewasz!",
        "Dzięki tobie wszystko się udało.", "Pięknie mówisz – wyraźnie i spokojnie.", "Masz świetną pamięć do imion!")
    private val THANKS_PL = listOf("dziękuję", "dzięki", "miło mi", "cieszę się", "to miłe", "bardzo mi miło", "dziękuje")
    /** Zbywanie komplementu – umniejsza i sygnalizuje, że opinia drugiej osoby się nie liczy. */
    private val DISMISS_PL = listOf("e tam", "nic takiego", "to nic", "nie przesadzaj", "bez przesady", "daj spokój", "coś ty",
        "każdy by", "przesadzasz", "to nie ja", "gdzie tam", "skądże")
    private val COUNTER_PL = listOf("ty też", "pan też", "pani też", "ty również", "pan również", "pani również")

    /** „Pochwal konkretnie”: sytuacje, w których ktoś zasłużył na pochwałę. */
    private val PRAISE_SITUATIONS_PL = listOf("Sąsiad pomógł Ci wnieść zakupy na trzecie piętro.",
        "Wnuczka nauczyła Cię wysyłać zdjęcia telefonem.", "Kolega zorganizował wspólne wyjście do kina.",
        "Pani w przychodni spokojnie wszystko Ci wyjaśniła.", "Syn naprawił Ci cieknący kran.",
        "Koleżanka upiekła ciasto na Twoje urodziny.", "Kierowca autobusu poczekał, aż dobiegniesz.",
        "Logopeda cierpliwie powtarzał z Tobą ćwiczenia.")
    private val EFFECT_WORDS_PL = listOf("dzięki temu", "dzięki tobie", "dzięki panu", "dzięki pani", "bo ", "teraz mogę",
        "teraz już", "przez to", "bardzo mi", "naprawdę mi", "ułatwił", "ułatwiła", "pomogło", "pomogła", "pomógł")


    // ------------------------------------------------------- rozmowa: nowe zadania

    /** „Przedstaw się”: rodzaj sytuacji, opis i podpowiedź, jak zacząć. */
    class Intro(val kind: String, val situation: String, val tip: String)
    private val INTROS_PL = listOf(
        Intro("Wspólny znajomy", "Na imieninach u kuzynki stoi obok Ciebie ktoś, kto – jak słyszałeś – pracuje z Twoim bratem.",
            "Zacznij od wspólnej osoby: „Pan chyba zna mojego brata…?”, potem imię."),
        Intro("Wspólny znajomy", "Na weselu przy stole siedzi osoba, o której przyjaciółka mówiła, że razem chodziły do szkoły.",
            "Wspólna znajoma to gotowy temat: „Słyszałem, że zna pani Basię…”."),
        Intro("Wprost", "Na zebraniu wspólnoty siada obok Ciebie nowy sąsiad. Jeszcze się nie znacie.",
            "Najprościej: „Dzień dobry, jestem … z trzeciego piętra”, i jedno pytanie."),
        Intro("Wprost", "Pierwszy dzień na zajęciach (np. basen, chór, kurs komputerowy). Obok stoi ktoś, kto też jest tu nowy.",
            "Powitanie, imię i coś o sytuacji: „Też pierwszy raz?”."),
        Intro("Sprawa do załatwienia", "Podchodzisz do kierownika sklepu, bo chcesz porozmawiać o reklamacji pralki.",
            "Konkretnie: powitanie, imię i nazwisko, sprawa w jednym zdaniu, prośba o chwilę rozmowy."),
        Intro("Sprawa do załatwienia", "Dzwonisz do przychodni, żeby umówić wizytę u nowego lekarza.",
            "Bez długiego wstępu: kim jesteś i czego potrzebujesz."),
        Intro("Sprawa do załatwienia", "Zaczepiasz administratora budynku na korytarzu, bo od tygodnia nie działa światło na klatce.",
            "Powitanie, kim jesteś, sprawa w jednym zdaniu i prośba."),
        Intro("Przypomnienie", "W sklepie widzisz osobę, którą poznałeś latem na wczasach. Ona chyba Cię nie poznaje.",
            "„Chyba się znamy – poznaliśmy się w …”, potem imię i szczegół z tamtego spotkania."),
        Intro("Przypomnienie", "Na festynie podchodzisz do dawnego kolegi z pracy, którego nie widziałeś kilka lat.",
            "Przypomnij, skąd się znacie, i zapytaj, co u niego."),
        Intro("Pytanie o drogę", "Jesteś w obcym mieście i szukasz poczty. Na przystanku czeka starsza pani.",
            "„Przepraszam, czy wie pani, gdzie…?” – a potem możesz dorzucić coś od siebie."),
        Intro("Pytanie o drogę", "Na dużym festynie szukasz stoiska z miodem. Obok przechodzi ktoś z identyfikatorem organizatora.",
            "Krótko, uprzejmie, z podziękowaniem na końcu."),
        Intro("Komplement", "Na wystawie w domu kultury ktoś długo ogląda ten sam obraz co Ty.",
            "Zacznij od tego, co widzicie oboje: „Piękne kolory, prawda? Co pan o tym myśli?”.")
    )
    private val INTRO_PHRASES_PL = listOf("nazywam się", "mam na imię", "jestem", "to ja", "moje nazwisko", "z tej strony")
    private val GREETINGS_PL = listOf("dzień dobry", "dobry wieczór", "cześć", "witam", "witaj", "przepraszam", "dobry")

    /** „Odbij piłeczkę”: rozmówca mówi coś o sobie. */
    private val RALLY_LINES_PL = listOf(
        "W weekend byłem na rybach nad jeziorem.",
        "Wczoraj upiekłam pierwszy raz chleb na zakwasie.",
        "Zapisałam się na kurs tańca.",
        "Wnuczka nauczyła mnie robić zdjęcia telefonem.",
        "Byliśmy w niedzielę w górach, ale pogoda nas zaskoczyła.",
        "Kupiłem rower elektryczny.",
        "Oglądałam wczoraj stary film z młodości.",
        "Posadziłem w ogródku pomidory.",
        "Mój pies nauczył się nowej sztuczki.",
        "Wróciłam właśnie z sanatorium.",
        "Czytam teraz książkę o historii naszego miasta.",
        "Przeprowadzamy się w przyszłym miesiącu."
    )
    private val RALLY_STEPS_PL = listOf("Reakcja – co o tym myślisz albo czujesz", "Coś od siebie na ten temat", "Pytanie z powrotem")

    /** „Czy dobrze rozumiem?”: wypowiedzi rozmówcy do sparafrazowania. */
    private val PARAPHRASE_LINES_PL = listOf(
        "Mam już dość tych remontów na naszej ulicy. Codziennie stoję w korku, a autobus i tak się spóźnia.",
        "Nie wiem, czy iść na to spotkanie klasowe. Niby chcę wszystkich zobaczyć, ale boję się, że nikogo nie poznam.",
        "Syn chce, żebym przeprowadziła się bliżej nich, ale tu mam przyjaciół, działkę i swoje miejsca.",
        "Lekarz kazał mi więcej chodzić, ale jak jest zimno i ślisko, to po prostu boję się wyjść z domu.",
        "W pracy dostałem nowe zadanie i niby to wyróżnienie, ale mam wrażenie, że nikt mi nie wyjaśnił, o co chodzi.",
        "Wnuki przyjeżdżają coraz rzadziej. Rozumiem, że mają swoje sprawy, ale trochę mi przykro.",
        "Chciałbym nauczyć się obsługi komputera, ale wszystko tam jest takie szybkie i nie chcę ciągle prosić o pomoc.",
        "Sąsiadka zaproponowała, żebyśmy razem chodzili na spacery. Fajny pomysł, tylko ona chodzi bardzo szybko.",
        "Zastanawiam się, czy nie kupić psa. Byłoby mi raźniej, ale nie wiem, czy dam radę z codziennymi spacerami.",
        "Na zebraniu znowu nikt mnie nie słuchał. Mówiłem o ważnej sprawie, a wszyscy rozmawiali o czymś innym."
    )
    private val PARAPHRASE_STARTS_PL = listOf("jeśli dobrze rozumiem", "dobrze rozumiem", "rozumiem że", "czyli", "chodzi o to",
        "mówisz że", "mówi pan że", "mówi pani że", "jeżeli dobrze", "z tego co mówisz", "z tego co pan mówi", "z tego co pani mówi")

    /** „Powiedz, co Ci przeszkadza”: sytuacje do spokojnej rozmowy. */
    private val I_SITUATIONS_PL = listOf(
        "Sąsiad z góry od tygodnia słucha głośno muzyki późnym wieczorem.",
        "Znajomy znowu spóźnił się pół godziny i nie dał znać.",
        "Ktoś w rodzinie ciągle przerywa Ci, gdy mówisz.",
        "Sąsiad kolejny raz zastawił samochodem Twój wyjazd z garażu.",
        "Kolega pożyczył od Ciebie książkę pół roku temu i jej nie oddaje.",
        "Ktoś bliski robi wszystko za Ciebie, choć chcesz radzić sobie sam.",
        "W kolejce do lekarza ktoś wchodzi przed Tobą „tylko na chwilkę”.",
        "Wnuk przy każdym obiedzie siedzi z nosem w telefonie."
    )
    private val I_STEPS_PL = listOf("Co się stało – same fakty, bez ocen", "Jak się z tym czujesz albo jaki to ma skutek",
        "O co prosisz – konkretnie i uprzejmie")
    /** Zwroty oskarżające – zwykle wywołują obronę zamiast rozmowy. */
    private val BLAME_PHRASES_PL = listOf("zawsze", "nigdy", "znowu", "jak zwykle", "przez ciebie", "przez pana", "przez panią",
        "co ty sobie", "nie da się z tobą", "w ogóle cię nie obchodzi", "egoista", "egoistka")
    /** Zwroty „ja” i prośby – mówią o sobie, nie atakują. */
    private val I_GOOD_PL = listOf("czuję", "martwi mnie", "przeszkadza mi", "zależy mi", "jest mi", "przykro mi",
        "proszę", "czy mógłbyś", "czy mogłabyś", "czy mógłby pan", "czy mogłaby pani", "czy moglibyśmy", "dziękuję",
        "byłoby mi", "wolałbym", "wolałabym")

    /** „Oddech przed odpowiedzią”: ile sekund ciszy na wdech przed pierwszym słowem to dobrze. */
    const val BREATH_MIN_S = 1.0
    const val BREATH_MAX_S = 5.0


    // ------------------------------------------------------- plany wypowiedzi

    class Plan(val name: String, val steps: List<String>, val tip: String)
    class Scenario(val plan: Plan, val text: String)

    private val PLAN_WHAT_PL = Plan("Co? – I co z tego? – Co dalej?",
        listOf("Co? – o czym mówię", "I co z tego? – dlaczego to ważne", "Co dalej? – co proponuję"),
        "Uniwersalny plan na rozmowę, zebranie i pogawędkę.")
    private val PLAN_PSB_PL = Plan("Problem – Rozwiązanie – Korzyść",
        listOf("Problem – co nie działa", "Rozwiązanie – co konkretnie zrobić", "Korzyść – co dzięki temu zyskamy"),
        "Plan na przekonywanie i propozycje.")
    private val PLAN_ANSWER_PL = Plan("Odpowiedź – Przykład – Po co",
        listOf("Odpowiedź w jednym zdaniu", "Przykład, który ją ilustruje", "Dlaczego to ważne dla pytającego"),
        "Plan na pytanie z zaskoczenia.")
    private val PLAN_COMPARE_PL = Plan("Podobieństwa – Różnice – Wniosek",
        listOf("Co je łączy", "Czym się różnią", "Wniosek – co wybieram i dlaczego"),
        "Plan na porównanie dwóch rzeczy.")
    private val PLAN_TOAST_PL = Plan("Toast",
        listOf("Z jakiej okazji się spotykamy", "Co mnie łączy z tą osobą", "Krótkie wspomnienie", "Podziękowanie i życzenia"),
        "Plan na toast, życzenia i przemówienie okolicznościowe.")
    private val PLAN_SORRY_PL = Plan("Przeprosiny",
        listOf("Przyznaję, co zrobiłem", "Rozumiem, jak to na Ciebie wpłynęło", "Co zrobię, żeby to naprawić"),
        "Krótko, bez tłumaczenia się i bez „ale”.")
    private val PLAN_FEEDBACK_PL = Plan("Życzliwa uwaga",
        listOf("Co zauważyłem – same fakty", "Jaki to ma skutek", "Pytanie: jak Ty to widzisz?", "Co proponuję na przyszłość"),
        "Plan na przekazanie uwagi tak, by nikogo nie urazić.")
    private val PLAN_STORY_PL = Plan("Opowieść z puentą",
        listOf("Bohater – kto i gdzie", "Kłopot – co poszło nie tak", "Iskra – co pomogło", "Zmiana – co się zmieniło", "Puenta – czego to uczy"),
        "Plan na osobistą historię, którą ludzie zapamiętają.")
    private val PLAN_REQUEST_PL = Plan("Prośba z uzasadnieniem",
        listOf("Poproś uprzejmie", "Wyjaśnij, dlaczego", "Daj wybór", "Upewnij się, że się zgadzamy"),
        "Ludzie chętniej się zgadzają, gdy wiedzą „dlaczego” i mają wybór.")

    private val SCENARIOS_PL: List<Scenario> = listOf(
        Scenario(PLAN_WHAT_PL, "Sąsiad pyta, co słychać na Twoim osiedlu."),
        Scenario(PLAN_WHAT_PL, "Opowiedz rodzinie o wiadomości, którą ostatnio usłyszałeś w radiu lub telewizji."),
        Scenario(PLAN_WHAT_PL, "Na zebraniu wspólnoty proszą Cię o zdanie w sprawie nowego parkingu."),
        Scenario(PLAN_WHAT_PL, "Znajomy pyta, czy warto zapisać się na zajęcia, na które chodzisz."),
        Scenario(PLAN_WHAT_PL, "Lekarz pyta, jak się czujesz od ostatniej wizyty."),
        Scenario(PLAN_WHAT_PL, "Przyjaciel pyta, jak minął Ci weekend."),
        Scenario(PLAN_PSB_PL, "Zaproponuj rodzinie wspólny niedzielny spacer zamiast oglądania telewizji."),
        Scenario(PLAN_PSB_PL, "Przekonaj sąsiadów, żeby razem posadzić kwiaty przed blokiem."),
        Scenario(PLAN_PSB_PL, "Zaproponuj w pracy lub w klubie krótszy sposób prowadzenia zebrań."),
        Scenario(PLAN_PSB_PL, "Przekonaj wnuka lub znajomego, żeby odłożył telefon przy obiedzie."),
        Scenario(PLAN_PSB_PL, "Zaproponuj, jak lepiej podzielić się obowiązkami domowymi."),
        Scenario(PLAN_ANSWER_PL, "Ktoś pyta: „Jaka jest Twoja ulubiona pora dnia?”"),
        Scenario(PLAN_ANSWER_PL, "Ktoś pyta: „Co najbardziej lubisz w swoim mieście?”"),
        Scenario(PLAN_ANSWER_PL, "Ktoś pyta: „Czego nauczyło Cię życie?”"),
        Scenario(PLAN_ANSWER_PL, "Ktoś pyta: „Jak radzisz sobie ze stresem?”"),
        Scenario(PLAN_ANSWER_PL, "Ktoś pyta: „Jaką radę dałbyś młodszemu sobie?”"),
        Scenario(PLAN_ANSWER_PL, "Ktoś pyta: „Po co ćwiczysz wymowę?”"),
        Scenario(PLAN_COMPARE_PL, "Porównaj lato i zimę."),
        Scenario(PLAN_COMPARE_PL, "Porównaj podróż pociągiem i samochodem."),
        Scenario(PLAN_COMPARE_PL, "Porównaj zakupy w sklepie osiedlowym i w dużym markecie."),
        Scenario(PLAN_COMPARE_PL, "Porównaj czytanie książki i oglądanie filmu."),
        Scenario(PLAN_COMPARE_PL, "Porównaj psa i kota jako domowego zwierzaka."),
        Scenario(PLAN_COMPARE_PL, "Lepiej mieszkać na wsi czy w mieście?"),
        Scenario(PLAN_COMPARE_PL, "Lepiej wstawać wcześnie rano czy pracować do późna?"),
        Scenario(PLAN_COMPARE_PL, "Lepiej wakacje nad morzem czy w górach?"),
        Scenario(PLAN_ANSWER_PL, "Ktoś pyta: „Co jest lepsze – list czy telefon?”"),
        Scenario(PLAN_ANSWER_PL, "Ktoś pyta: „Warto mieć w domu ogródek?”"),
        Scenario(PLAN_ANSWER_PL, "Ktoś pyta: „Jaka jest najlepsza pora roku na spacer?”"),
        Scenario(PLAN_TOAST_PL, "Wznieś toast na urodzinach przyjaciela."),
        Scenario(PLAN_TOAST_PL, "Powiedz kilka słów na rocznicy ślubu znajomych."),
        Scenario(PLAN_TOAST_PL, "Pożegnaj kolegę, który przechodzi na emeryturę."),
        Scenario(PLAN_TOAST_PL, "Podziękuj gospodarzom na koniec rodzinnego obiadu."),
        Scenario(PLAN_SORRY_PL, "Spóźniłeś się pół godziny na umówione spotkanie."),
        Scenario(PLAN_SORRY_PL, "Zapomniałeś o urodzinach bliskiej osoby."),
        Scenario(PLAN_SORRY_PL, "Pożyczyłeś książkę i ją zniszczyłeś."),
        Scenario(PLAN_SORRY_PL, "Przerwałeś komuś w pół zdania przy wszystkich."),
        Scenario(PLAN_FEEDBACK_PL, "Sąsiad często gra głośno muzykę późnym wieczorem."),
        Scenario(PLAN_FEEDBACK_PL, "Kolega na spotkaniach często mówi bardzo szybko i trudno go zrozumieć."),
        Scenario(PLAN_FEEDBACK_PL, "Ktoś z rodziny regularnie zostawia bałagan w kuchni."),
        Scenario(PLAN_STORY_PL, "Opowiedz o czasie, gdy czegoś się bałeś, a jednak to zrobiłeś."),
        Scenario(PLAN_STORY_PL, "Opowiedz o czasie, gdy coś poszło zupełnie nie tak, jak planowałeś."),
        Scenario(PLAN_STORY_PL, "Opowiedz o osobie, która dała Ci dobrą radę w trudnej chwili."),
        Scenario(PLAN_STORY_PL, "Opowiedz o tym, jak nauczyłeś się czegoś trudnego."),
        Scenario(PLAN_STORY_PL, "Opowiedz o dniu, który zmienił Twoje plany."),
        Scenario(PLAN_REQUEST_PL, "Poproś sąsiada, żeby nie parkował przed Twoją bramą."),
        Scenario(PLAN_REQUEST_PL, "Poproś rodzinę, żeby w niedzielę rano było ciszej."),
        Scenario(PLAN_REQUEST_PL, "Poproś w sklepie o wymianę towaru bez paragonu."),
        Scenario(PLAN_REQUEST_PL, "Poproś kolegę, żeby oddał pożyczone pieniądze.")
    )

    // ---------------------------------------------------------- sprzedaj to!

    private val PRODUCTS_PL = listOf("parasol", "hulajnogę", "odkurzacz", "budzik", "kalosze", "termos", "lornetkę",
        "drabinę", "kosz piknikowy", "latarkę", "fotel bujany", "rower", "czajnik", "słownik",
        "doniczkę z bazylią", "ciepły szalik", "puzzle na tysiąc elementów", "hamak", "krem do opalania",
        "kalendarz ścienny", "rękawice ogrodowe", "pianino", "mapę papierową", "parasolkę dla psa")
    private val BUYERS_PL = listOf("strażakowi", "babci", "astronaucie", "nauczycielce", "rybakowi", "klaunowi w cyrku",
        "kucharzowi", "listonoszowi", "studentce", "rolnikowi", "pilotowi samolotu", "bibliotekarce",
        "piłkarzowi", "pingwinowi", "królowej", "detektywowi", "ogrodnikowi", "taksówkarzowi")

    // ------------------------------------------------------- oś opowieści

    private val SPINE_STEPS_PL = listOf("Dawno, dawno temu…", "Każdego dnia…", "Aż pewnego dnia…",
        "Przez to…", "A przez to…", "Aż w końcu…", "I od tej pory…")
    private val SPINE_HEROES_PL = listOf("stary latarnik nad morzem", "mała sowa w miejskim parku", "zapominalski czarodziej",
        "listonosz w górskiej wiosce", "kot, który nie lubił mleka", "piekarz z małego miasteczka",
        "rozgadana papuga", "nieśmiały smok", "babcia, która uwielbiała rower", "zegarmistrz z Krakowa",
        "jeż, który bał się ciemności", "kapitan statku bez wody", "robot sprzątający", "dziewczynka z latawcem")

    // --------------------------------------------------------- krócej i krócej

    private val BREVITY_TOPICS_PL = listOf("Jak minął Ci wczorajszy dzień?", "Opowiedz o swoim ulubionym miejscu.",
        "Jak zrobić dobrą herbatę?", "O czym był ostatni film lub książka, które pamiętasz?",
        "Czym się zajmowałeś zawodowo?", "Opowiedz o swoim hobby.", "Jak wygląda Twoja okolica?",
        "Jak dbać o zdrowie?", "Opowiedz o swojej rodzinie.", "Jak spędzasz niedziele?",
        "Co warto zobaczyć w Twoim mieście?", "Opisz swoje ulubione danie.")
    val BREVITY_TARGETS = listOf(50, 25, 12)

    // -------------------------------------------------------------- tak, i…

    private val YES_AND_PROMPTS_PL = listOf(
        "Zróbmy w sobotę piknik nad rzeką.", "Kupmy psa.", "Pomalujmy kuchnię na żółto.",
        "Pojedźmy w wakacje nad morze.", "Upieczmy dziś ciasto.", "Załóżmy na balkonie mały ogródek.",
        "Zróbmy rodzinny wieczór gier.", "Nauczmy się tańczyć.", "Wybierzmy się na koncert.",
        "Zorganizujmy przyjęcie niespodziankę dla sąsiadki.", "Zacznijmy codziennie chodzić na spacery.",
        "Napiszmy razem książkę kucharską.", "Zróbmy porządek w piwnicy.", "Zbudujmy karmnik dla ptaków.",
        "Pojedźmy rowerami do sąsiedniej wsi.", "Nagrajmy wspólną piosenkę.",
        "Przemeblujmy pokój.", "Otwórzmy małą kawiarnię.")

    // -------------------------------------------------------------- krótko mówiąc

    private val RAMBLES_PL = listOf(
        Story("Zebranie wspólnoty",
            "No więc, wiesz, byłem wczoraj na tym zebraniu, bo w sumie i tak nie miałem nic do roboty, " +
            "i tam długo rozmawiali o różnych rzeczach, o śmieciach, o tym, kto ma klucz do piwnicy, " +
            "ale najważniejsze było to, że od przyszłego miesiąca winda będzie remontowana i przez dwa tygodnie " +
            "trzeba będzie chodzić po schodach. Więc lepiej zrobić zakupy wcześniej.",
            listOf("winda", "remont", "schody", "tygodnie")),
        Story("Wizyta u lekarza",
            "Słuchaj, poszłam dziś do przychodni, kolejka była taka, że szkoda gadać, pani w rejestracji " +
            "coś mi tłumaczyła o nowym systemie, nic z tego nie zrozumiałam, ale w końcu weszłam do lekarza. " +
            "I on powiedział, że wyniki mam dobre, tylko mam więcej chodzić i pić więcej wody. " +
            "Za pół roku mam przyjść na kontrolę.",
            listOf("wyniki", "dobre", "chodzić", "woda", "kontrola")),
        Story("Wycieczka",
            "Dzwoniła Ania w sprawie tej wycieczki, wiesz, tej do Zakopanego, i mówiła, że autokar był już " +
            "zarezerwowany, ale coś się zmieniło z przewoźnikiem, długo o tym opowiadała, w każdym razie wyjazd " +
            "przesuwa się z piątku na sobotę rano, zbiórka o siódmej pod kościołem, a pieniądze trzeba oddać do środy.",
            listOf("Zakopane", "sobota", "siódma", "kościół", "pieniądze", "środa")),
        Story("Nowy telefon",
            "Kupiłem w końcu ten telefon, ale nie uwierzysz, jak długo wybierałem, chodziłem po sklepach, " +
            "czytałem opinie, pytałem sąsiada, który się zna. I wiesz co? Wziąłem taki z dużymi literami i głośnym " +
            "dzwonkiem, bo w starym nic nie słyszałem, a bateria trzyma prawie tydzień.",
            listOf("telefon", "litery", "dzwonek", "bateria", "tydzień")),
        Story("Ogród działkowy",
            "Byłam na działce i tak sobie myślę, że w tym roku chyba coś jest nie tak, bo pogoda dziwna, raz zimno, " +
            "raz gorąco, sąsiadka mówi, że to przez wiatr, ja tam nie wiem. W każdym razie pomidory w tym roku " +
            "nie urosły, za to truskawek było tyle, że zrobiłam dwadzieścia słoików dżemu.",
            listOf("pomidory", "nie", "truskawki", "słoiki", "dżem")),
        Story("Urodziny dziadka",
            "Mama prosiła, żeby Ci przekazać, ale najpierw opowiadała mi o swoim sąsiedzie i o tym, że w sklepie " +
            "podrożało masło, no i wreszcie powiedziała, że urodziny dziadka robimy w niedzielę o czternastej u cioci " +
            "Basi, a Ty masz przynieść sałatkę.",
            listOf("urodziny", "dziadek", "niedziela", "czternasta", "Basia", "sałatka")),
        Story("Biblioteka",
            "Wiesz, byłem w bibliotece, tej na rogu, gdzie kiedyś była poczta, i pani bibliotekarka, bardzo miła " +
            "zresztą, opowiadała mi, że jej córka studiuje w Poznaniu. Ale do rzeczy: biblioteka będzie zamknięta " +
            "przez cały sierpień, więc książki trzeba oddać do końca lipca.",
            listOf("biblioteka", "zamknięta", "sierpień", "książki", "lipiec"))
    )

    // ------------------------------------------------------------- zła nazwa

    class Thing(val emoji: String, val name: String)

    private val THINGS_PL = listOf(
        Thing("🍎", "jabłko"), Thing("🚲", "rower"), Thing("☂️", "parasol"), Thing("🔑", "klucz"),
        Thing("🐟", "ryba"), Thing("⏰", "budzik"), Thing("🥕", "marchewka"), Thing("🪑", "krzesło"),
        Thing("🐶", "pies"), Thing("🚗", "samochód"), Thing("📚", "książki"), Thing("🎈", "balon"),
        Thing("🍌", "banan"), Thing("🏠", "dom"), Thing("✏️", "ołówek"), Thing("🧦", "skarpety"),
        Thing("🥛", "mleko"), Thing("🌳", "drzewo"), Thing("🐱", "kot"), Thing("⚽", "piłka"),
        Thing("🎩", "kapelusz"), Thing("🔨", "młotek"), Thing("🕯️", "świeca"), Thing("🦆", "kaczka"),
        Thing("🍞", "chleb"), Thing("🥄", "łyżka"), Thing("👓", "okulary"), Thing("📞", "telefon"),
        Thing("🌻", "słonecznik"), Thing("🍓", "truskawka"), Thing("🚂", "pociąg"), Thing("✂️", "nożyczki"),
        Thing("🐸", "żaba"), Thing("🧀", "ser"), Thing("🎸", "gitara"), Thing("👟", "but")
    )
    const val WRONG_NAME_MS = 45_000


    private val QUESTIONS_PL = listOf(
        "Kto jest najciekawszą osobą, jaką spotkałeś w życiu?",
        "Dokąd najbardziej chciałbyś pojechać i dlaczego właśnie tam?",
        "Jakie wydarzenie najbardziej zmieniło Twoje życie?",
        "Jaka była najbardziej spontaniczna rzecz, jaką zrobiłeś?",
        "Od kogo nauczyłeś się najwięcej w życiu?",
        "Jakie marzenie chciałbyś jeszcze spełnić?",
        "Jaką cechę masz po mamie albo po tacie?",
        "Jakiej muzyki lubisz słuchać i przy jakiej okazji?",
        "Jakie jest Twoje ulubione danie i kto je najlepiej gotuje?",
        "Jakie zwierzę miałeś albo chciałbyś mieć – i dlaczego?",
        "Jak przygotowujesz swoją ulubioną herbatę lub kawę?",
        "Opowiedz o miejscu, w którym dorastałeś.",
        "Jak wygląda Twój typowy poranek?",
        "Opowiedz o najciekawszej podróży w Twoim życiu.",
        "Jakie jest Twoje ulubione danie i jak się je przygotowuje?",
        "Opowiedz o swojej pierwszej pracy.",
        "Co lubisz robić w wolnym czasie?",
        "Jaką porę roku lubisz najbardziej i dlaczego?",
        "Opowiedz o ważnej osobie w Twoim życiu.",
        "Jak wyglądały święta w Twoim rodzinnym domu?",
        "Opisz swoje mieszkanie lub dom.",
        "Jaką książkę lub film ostatnio pamiętasz? O czym była?",
        "Gdybyś mógł pojechać dokądkolwiek, gdzie byś pojechał i dlaczego?",
        "Opowiedz, jak minął Ci wczorajszy dzień.",
        "Jak wytłumaczyłbyś komuś drogę z Twojego domu do najbliższego sklepu?",
        "Opowiedz o zwierzęciu, które miałeś lub które lubisz.",
        "Czego nauczyłeś się w szkole, co przydaje Ci się do dziś?",
        "Jak zrobić jajecznicę? Opisz wszystkie kroki.",
        "Opowiedz o swoim ulubionym miejscu na spacer.",
        "Jakie zmiany w świecie najbardziej Cię zaskoczyły w ostatnich latach?",
        "Opowiedz o jakimś zabawnym zdarzeniu z przeszłości.",
        "Jak wyglądał dzień Twojego ślubu albo innej ważnej uroczystości?",
        "Jakie masz plany na najbliższy tydzień?",
        "Co zabrałbyś ze sobą na bezludną wyspę i dlaczego?",
        "Opowiedz o swoim hobby – jak się zaczęło?",
        "Jak dbasz o rośliny albo ogród? A jeśli nie masz ogrodu – jaki chciałbyś mieć?",
        "Opisz drogę do pracy albo do szkoły, którą kiedyś pokonywałeś codziennie.",
        "Jaka muzyka Ci się podoba? Kiedy jej słuchasz?",
        "Opowiedz o swoim mieście – co warto w nim zobaczyć?",
        "Jak przygotować się do wyjazdu na wakacje?"
    )

    private val CATEGORIES_PL = listOf(
        "zwierzęta", "owoce", "warzywa", "miasta w Polsce", "imiona", "zawody", "meble",
        "części ciała", "kolory", "rzeczy w kuchni", "kwiaty i rośliny", "pojazdy",
        "narzędzia", "dyscypliny sportu", "ubrania", "napoje", "ptaki", "kraje",
        "rzeczy w łazience", "słowa na literę M", "słowa na literę K", "słowa na literę P"
    )

    class Story(val title: String, val text: String, val keywords: List<String>)

    private val STORIES_PL = listOf(
        Story("Zgubione klucze",
            "Pani Anna wróciła wieczorem z pracy i nie mogła znaleźć kluczy. Przeszukała torebkę i kieszenie płaszcza. " +
            "Zadzwoniła do sąsiada, który miał zapasowy komplet. Okazało się, że klucze zostawiła rano w drzwiach, " +
            "a sąsiad schował je, żeby nikt ich nie zabrał.",
            listOf("Anna", "praca", "klucze", "torebka", "sąsiad", "zapasowy", "drzwi", "rano", "schował")),
        Story("Wyprawa na grzyby",
            "W sobotę dziadek zabrał wnuka Tomka do lasu na grzyby. Wzięli dwa koszyki i kanapki. " +
            "Tomek znalazł dużego prawdziwka pod starym dębem. W drodze powrotnej zaczął padać deszcz, " +
            "więc schronili się w leśniczówce, gdzie leśniczy poczęstował ich gorącą herbatą.",
            listOf("dziadek", "Tomek", "las", "grzyby", "koszyk", "prawdziwek", "dębem", "deszcz", "leśniczy", "herbata")),
        Story("Urodzinowy tort",
            "Kasia chciała upiec mamie tort na urodziny. Kupiła mąkę, jajka i truskawki. " +
            "Niestety piekarnik się zepsuł w połowie pieczenia. Kasia poprosiła o pomoc babcię, " +
            "która mieszkała piętro niżej. Tort udał się wspaniale, a mama bardzo się wzruszyła.",
            listOf("Kasia", "tort", "mama", "urodziny", "truskawki", "piekarnik", "zepsuł", "babcia", "wzruszyła")),
        Story("Spóźniony pociąg",
            "Pan Marek jechał pociągiem na ważne spotkanie do Krakowa. Pociąg zatrzymał się w polu na godzinę, " +
            "bo na tory spadło drzewo. Pan Marek zadzwonił do szefa i przeprosił. " +
            "Spotkanie przełożono na następny dzień, a wieczór spędził na zwiedzaniu rynku.",
            listOf("Marek", "pociąg", "spotkanie", "Kraków", "drzewo", "tory", "szef", "przełożono", "rynek")),
        Story("Pies w parku",
            "Podczas spaceru w parku pani Zofia zauważyła małego psa bez obroży. Pies był głodny i przestraszony. " +
            "Pani Zofia dała mu kawałek bułki i zaprowadziła do weterynarza. " +
            "Okazało się, że pies ma czip, i po godzinie przyjechał po niego szczęśliwy właściciel.",
            listOf("park", "Zofia", "pies", "obroża", "głodny", "bułka", "weterynarz", "czip", "właściciel")),
        Story("Nowy rower",
            "Janek dostał na komunię nowy czerwony rower. Następnego dnia pojechał nim nad jezioro. " +
            "Po drodze złapał gumę, ale pomógł mu starszy pan, który naprawiał rowery w garażu. " +
            "Janek obiecał, że w wakacje przyjedzie mu pomóc.",
            listOf("Janek", "komunia", "czerwony", "rower", "jezioro", "guma", "garaż", "wakacje", "pomóc")),
        Story("Ogród babci",
            "Babcia Helena co roku sadzi w ogrodzie pomidory, ogórki i fasolę. Tego lata było bardzo sucho, " +
            "więc wnuczki codziennie wieczorem podlewały grządki. Na koniec sierpnia zebrały tyle pomidorów, " +
            "że babcia zrobiła z nich kilkanaście słoików przecieru.",
            listOf("Helena", "ogród", "pomidory", "ogórki", "sucho", "wnuczki", "podlewały", "sierpień", "słoiki")),
        Story("Koncert w szkole",
            "W szkole muzycznej odbywał się koncert. Ola miała zagrać na skrzypcach, ale bardzo się denerwowała. " +
            "Nauczyciel powiedział jej, żeby patrzyła na swoich rodziców. " +
            "Ola zagrała pięknie, a publiczność długo biła brawo.",
            listOf("szkoła", "koncert", "Ola", "skrzypce", "denerwowała", "nauczyciel", "rodzice", "brawo"))
    )

    // -------------------------------------------------------- mocny początek

    private val OPENING_TOPICS_PL = listOf("Twoja pierwsza samodzielna podróż", "Dzień, w którym coś się zepsuło w najgorszym momencie",
        "Najzabawniejsza wpadka, jaką pamiętasz", "Pierwszy dzień w nowej pracy lub szkole",
        "Spotkanie, które zmieniło Twój dzień", "Najdziwniejsze miejsce, w którym nocowałeś",
        "Chwila, w której było Ci naprawdę zimno", "Rodzinna uroczystość, o której się opowiada do dziś",
        "Zgubiłeś się w obcym miejscu", "Prezent, którego się nie spodziewałeś")
    /** Nudne otwarcia – zabierają pierwsze, najcenniejsze sekundy. */
    private val BORING_OPENERS_PL = listOf("dzień dobry", "nazywam się", "chciałbym", "chciałabym", "opowiem", "dziękuję",
        "witam", "moja historia", "to będzie", "no więc", "więc tak", "zacznę od")
    /** Słowa, od których zwykle zaczyna się scena (czas, miejsce, akcja). */
    private val SCENE_STARTERS_PL = listOf("kiedy", "gdy", "było", "była", "byłem", "byłam", "miałem", "miałam", "pewnego", "rano",
        "wieczorem", "nocą", "w", "stałem", "stałam", "siedziałem", "siedziałam", "szedłem", "szłam", "jechałem", "jechałam", "lat")

    // --------------------------------------------------------- film w głowie

    private val SENSES_TOPICS_PL = listOf("Opisz swój ulubiony poranek z dzieciństwa.", "Opisz sobotni targ albo bazar.",
        "Opisz Wigilię w Twoim rodzinnym domu.", "Opisz burzę latem.", "Opisz piekarnię wcześnie rano.",
        "Opisz dzień nad morzem albo nad jeziorem.", "Opisz spacer po lesie jesienią.", "Opisz kuchnię babci.",
        "Opisz zimowy wieczór w domu.", "Opisz dworzec albo przystanek w godzinach szczytu.")
    class Sense(val name: String, val icon: String, val stems: List<String>)
    private val SENSES_PL = listOf(
        Sense("wzrok", "👁", listOf("widzi", "widać", "widział", "zobacz", "patrz", "wyglą", "kolor", "jasn", "ciemn",
            "czerwon", "zielon", "niebiesk", "żółt", "biał", "czarn", "szar", "złot", "błyszcz", "świeci", "światł", "błysk", "lśni")),
        Sense("słuch", "👂", listOf("słysz", "słychać", "dźwięk", "głos", "cich", "cisz", "głośn", "szum", "śpiew", "dzwon",
            "hałas", "trzask", "szelest", "muzyk", "krzyk", "szept", "stuk", "grzmot", "gwar", "brzęk", "skrzyp")),
        Sense("węch", "👃", listOf("zapach", "pachn", "woń", "smród", "śmierdz", "aromat", "perfum", "wącha")),
        Sense("smak", "👅", listOf("smak", "słodk", "słon", "kwaśn", "gorzk", "pyszn", "chrupi", "soczyst", "ostry", "ostra", "piekąc")),
        Sense("dotyk", "✋", listOf("dotyk", "dotkn", "ciepł", "zimn", "gorąc", "mięk", "tward", "gładk", "szorstk", "mokr",
            "such", "chłod", "lodowat", "lepk", "puszyst", "kłuj", "parzy", "wilgot", "drapi"))
    )

    // --------------------------------------------------------------- pogawędka

    private val SMALL_TALK_PROMPTS_PL = listOf("Widział pan wczorajszy mecz?", "Ma pani działkę? Widzę, że ma pani nasiona.",
        "Jaki śliczny pies! Długo go pan ma?", "Coś pysznie pachnie – gotuje pani coś dobrego?",
        "Ładny szalik – sama pani zrobiła?", "Pani też pierwszy raz na tych zajęciach?",
        "Ale dziś zimno, prawda?", "Znowu te korki…", "Wszystko tak zdrożało!",
        "Długo pan czeka na autobus?", "Ładny macie ten ogródek.", "Widział pan, że rozkopali ulicę?",
        "Ten deszcz pada już trzeci dzień.", "Ale tłok w tym sklepie!", "Pierwszy raz pan tutaj?",
        "Piękny pies! Jak się wabi?", "Nareszcie piątek!", "Słyszał pan, że otwierają nowy park?",
        "Ależ dziś słońce!", "Pan też do lekarza?", "Ale ten czas leci, już grudzień.",
        // krótkie rozmowy „w przelocie”: taksówka, fryzjer, winda, poczekalnia, kolejka
        "Dokąd jedziemy? Ładny dzień na przejażdżkę.", "To co, jak zwykle krótko z boku?",
        "Na które piętro? Ta winda to dziś wyjątkowo wolna.", "Długo już pani czeka? Mnie wezwali na dziesiątą.",
        "Pan też po bilety na koncert?", "Przepraszam, czy to miejsce jest wolne?",
        "Ale ta kawa tu dobrze pachnie, często pan tu przychodzi?", "Pani wie, czy ta kolejka jest do kasy numer dwa?")
    private val QUESTION_WORDS_PL = setOf("jak", "jaki", "jaka", "jakie", "jakiego", "jakiej", "co", "czego", "czym", "gdzie", "kiedy",
        "dlaczego", "czemu", "który", "która", "które", "ile", "skąd", "dokąd", "kto", "kogo", "komu", "jakim", "jakimi")
    /** Początki pytań/próśb, które zapraszają do opowieści. */
    private val OPEN_STARTERS_PL = QUESTION_WORDS_PL + setOf("opowiedz", "opowiedzcie", "powiedz", "ciekawi", "ciekawe")

    class OpenQ(val closed: String, val example: String)
    private val OPEN_QUESTIONS_PL = listOf(
        OpenQ("Jak minął weekend?", "Co było najlepszego w ten weekend?"),
        OpenQ("Skąd pan jest?", "Co najbardziej pan pamięta z miejsca, w którym pan dorastał?"),
        OpenQ("Czym się pani zajmuje?", "Jak to się stało, że wybrała pani taką pracę?"),
        OpenQ("Smakowało?", "Co najbardziej smakowało Ci w tym obiedzie?"),
        OpenQ("Było fajnie na wycieczce?", "Co Cię najbardziej zaskoczyło na tej wycieczce?"),
        OpenQ("Lubisz czytać?", "Jaka książka ostatnio Cię wciągnęła i dlaczego?"),
        OpenQ("Dobrze się czujesz?", "Jak się dziś czujesz – co Ci dziś daje energię?"),
        OpenQ("Długo tu mieszkasz?", "Jak zmieniła się ta okolica, odkąd tu mieszkasz?"),
        OpenQ("Masz jakieś hobby?", "Co lubisz robić, kiedy nikt niczego od Ciebie nie chce?"),
        OpenQ("Byłeś kiedyś nad morzem?", "Jakie miejsce nad wodą najmilej wspominasz?"),
        OpenQ("Wszystko w porządku?", "Co dziś zajmuje Twoje myśli?"),
        OpenQ("Oglądałeś ten film?", "Jaki film ostatnio zapadł Ci w pamięć?")
    )

    // ------------------------------------------------------ spokojnie pod ostrzałem

    private val COMPLAINTS_PL = listOf(
        "Czekam tu już pół godziny i nikt się mną nie zajmuje! To jakiś skandal!",
        "Znowu zostawiłeś bałagan w kuchni! Ile razy mam to powtarzać?",
        "Pana pies znowu szczekał całą noc! Nie da się spać!",
        "Zamówiłam to dwa tygodnie temu i dalej nic nie przyszło!",
        "Zajął pan moje miejsce parkingowe! Co pan sobie wyobraża?",
        "Ta kolejka w ogóle się nie rusza! Czy ktoś tu w ogóle pracuje?",
        "Obiecałeś, że zadzwonisz, i oczywiście nie zadzwoniłeś!",
        "Z pana mieszkania znowu kapie woda na mój sufit!",
        "Ten sprzęt zepsuł się po tygodniu! Chcę zwrotu pieniędzy!",
        "Dlaczego nikt mnie nie uprzedził, że dziś zamknięte?")
    private val CALM_STEPS_PL = listOf("Rozumiem – nazwij jego emocje", "Upewnię się, czy dobrze rozumiem – powtórz swoimi słowami",
        "Wyjaśnij spokojnie, dlaczego tak jest", "Zaproponuj wybór lub rozwiązanie")
    /** Zwroty, które dolewają oliwy do ognia (pierwsze słowa wystarczą do wykrycia). */
    private val HOT_PHRASES_PL = listOf("uspokój", "proszę się uspokoić", "niech się pan uspokoi", "niech się pani uspokoi",
        "takie są zasady", "takie są przepisy", "to nie moja sprawa", "nie mój problem", "co mam z tym zrobić",
        "nie zrozumiesz", "nie zrozumie pan", "nie zrozumie pani", "o co ci chodzi", "jaki masz problem",
        "nie będę powtarzać", "nie będę powtarzał", "dla twojego dobra", "ty zawsze", "ty nigdy", "zawsze to samo")
    private val CALM_GOOD_PL = listOf("rozumiem", "rozumie", "upewnię", "dobrze rozumiem", "proponuję", "możemy", "mogę", "przepraszam")

    // ----------------------------------------------------------------- humor

    class HTopic(val nom: String, val gen: String, val acc: String)
    private val HUMOR_TOPICS_PL = listOf(
        HTopic("korki", "korków", "korki"), HTopic("poniedziałki", "poniedziałków", "poniedziałki"),
        HTopic("odkurzanie", "odkurzania", "odkurzanie"), HTopic("budzik", "budzika", "budzik"),
        HTopic("zakupy w markecie", "zakupów w markecie", "zakupy w markecie"),
        HTopic("prognoza pogody", "prognozy pogody", "prognozę pogody"), HTopic("gotowanie", "gotowania", "gotowanie"),
        HTopic("kolejki", "kolejek", "kolejki"), HTopic("sprzątanie", "sprzątania", "sprzątanie"),
        HTopic("smartfon", "smartfona", "smartfon"), HTopic("remont", "remontu", "remont"),
        HTopic("wczesne wstawanie", "wczesnego wstawania", "wczesne wstawanie"), HTopic("pranie", "prania", "pranie"),
        HTopic("gimnastyka", "gimnastyki", "gimnastykę"), HTopic("zima", "zimy", "zimę"), HTopic("komary", "komarów", "komary"),
        HTopic("dieta", "diety", "dietę"), HTopic("urodziny", "urodzin", "urodziny"))

    /** Żarty do czytania: wstęp i puenta (puenta na końcu). */
    class Joke(val setup: String, val punch: String)
    private val JOKES_PL = listOf(
        Joke("Mówią, że sport to zdrowie. Dlatego codziennie oglądam go w", "telewizji."),
        Joke("Postanowiłem przejść na dietę od poniedziałku. Nie ustaliłem tylko, od którego", "poniedziałku."),
        Joke("Mój kot ma bardzo prosty plan dnia: śniadanie, drzemka i", "druga drzemka."),
        Joke("Kupiłem książkę o tym, jak przestać odkładać sprawy na później. Przeczytam ją", "jutro."),
        Joke("Lekarz kazał mi więcej chodzić. Więc teraz częściej chodzę", "do lodówki."),
        Joke("Mój telefon wie, gdzie jestem. Szkoda, że nie wie, gdzie są moje", "okulary."),
        Joke("Moja babcia mówi, że kiedyś wszystko było lepsze. Nawet", "kolejki."),
        Joke("Zapisałem się na siłownię. Chodzę tam regularnie – raz w miesiącu, żeby", "zapłacić."),
        Joke("Wczoraj ugotowałem obiad bez przepisu. Straż pożarna przyjechała", "bez wezwania."),
        Joke("Zawsze sprawdzam prognozę pogody, żeby wiedzieć, jaki parasol", "zapomnę zabrać."),
        Joke("Mój pies zna dwie komendy: siad i", "jednak nie."),
        Joke("Próbowałem medytować, ale cały czas myślałem, czy dobrze", "medytuję."),
        Joke("Kupiłem rower stacjonarny. Po roku jazdy dalej jestem w tym samym", "pokoju."),
        Joke("Mówią, że śmiech to zdrowie. Dlatego mój lekarz przepisał mi", "kabaret."),
        Joke("Sąsiad pożyczył ode mnie wiertarkę. Teraz to ja nie mogę spać przez jego", "remont."),
        Joke("Ustawiłem w telefonie przypomnienie, żeby nie zapominać. Zapomniałem tylko", "hasła.")
    )

    // ------------------------------------------------------------ słowa na literę

    private val LETTERS_PL = listOf("K", "P", "M", "B", "D", "T", "W", "G", "L", "R", "N", "O")

    // ------------------------------------------------------------ coraz dłuższe zdania

    /** Zdania do powtarzania, pogrupowane według liczby słów (3–12). */
    private val SPAN_SENTENCES_PL: Map<Int, List<String>> = listOf(
        "Kot pije mleko.", "Pada zimny deszcz.", "Słońce mocno grzeje.", "Nasz pies lubi długie spacery.",
        "W sobotę rano idziemy na targ.", "Mój brat gra na starej gitarze.", "Ptaki śpiewają głośno od samego rana.",
        "Babcia zrobiła na obiad pierogi z serem.", "Dzieci budują zamek z piasku na plaży.",
        "Na urlop pojedziemy w góry, bo wszyscy bardzo lubimy chodzić.", "Mama piecze ciasto.", "Dzieci grają w piłkę.",
        "Jutro jedziemy nad morze.", "Babcia czyta gazetę rano.", "Na stole stoi wazon.", "Pies szczeka na listonosza.",
        "W sobotę idziemy do kina.", "Sąsiad naprawia stary rower w garażu.", "Kupiłem świeży chleb w piekarni.", "Wieczorem oglądamy film z dziećmi.",
        "Dziadek codziennie rano spaceruje z psem po parku.", "Na półce w kuchni stoją trzy słoiki dżemu.",
        "Po obiedzie zawsze pijemy herbatę z cytryną.", "Pociąg do Krakowa odjeżdża o siódmej rano.",
        "W ogrodzie za domem rosną jabłonie, grusze i śliwy.", "Moja siostra mieszka w małym domu nad jeziorem.",
        "Każdej niedzieli cała rodzina spotyka się na wspólnym obiedzie.", "Kiedy zaczął padać deszcz, wszyscy schowali się pod drzewem.",
        "Wczoraj wieczorem sąsiadka przyniosła nam talerz ciepłych pączków z różą.", "Na targu kupiłam pomidory, ogórki, rzodkiewki i pęczek szczypiorku.",
        "Lekarz powiedział, że powinienem więcej chodzić i pić więcej wody.", "Nasz kot lubi spać na parapecie, kiedy świeci słońce.",
        "Jeśli jutro będzie ładna pogoda, pojedziemy rowerami do lasu na grzyby.", "Mój wnuk nauczył się jeździć na rowerze w czasie wakacji u nas.",
        "W bibliotece na rogu ulicy można wypożyczyć książki, gazety i filmy.", "Zanim wyjdziesz z domu, sprawdź, czy zamknąłeś okna i drzwi.",
        "Na urodziny babci upiekliśmy duży tort czekoladowy z truskawkami i bitą śmietaną.", "Każdego ranka sąsiad wychodzi z psem na długi spacer brzegiem rzeki.",
        "W zeszłym tygodniu kupiliśmy nową lodówkę, bo stara już przestała dobrze chłodzić.", "Kiedy byłem mały, w wakacje jeździłem do dziadków na wieś nad rzekę.",
        "Proszę kupić w sklepie mleko, chleb, masło, ser i kilka jabłek.", "Mama zadzwoniła, że przyjedzie w sobotę pociągiem i zostanie u nas tydzień."
    ).groupBy { it.split(" ").size }

    // ------------------------------------------------------------ mowa automatyczna

    /** Seria do wymienienia (prompt, oczekiwany tekst) albo przysłowie (początek, zakończenie). */
    class Series(val prompt: String, val expected: String, val proverb: Boolean = false)

    private val SERIES_PL = listOf(
        Series("Wymień dni tygodnia, od poniedziałku.", "poniedziałek wtorek środa czwartek piątek sobota niedziela"),
        Series("Wymień miesiące, od stycznia.", "styczeń luty marzec kwiecień maj czerwiec lipiec sierpień wrzesień październik listopad grudzień"),
        Series("Policz od jednego do dwudziestu.", "jeden dwa trzy cztery pięć sześć siedem osiem dziewięć dziesięć jedenaście dwanaście trzynaście czternaście piętnaście szesnaście siedemnaście osiemnaście dziewiętnaście dwadzieścia"),
        Series("Policz wstecz od dwudziestu do jednego.", "dwadzieścia dziewiętnaście osiemnaście siedemnaście szesnaście piętnaście czternaście trzynaście dwanaście jedenaście dziesięć dziewięć osiem siedem sześć pięć cztery trzy dwa jeden"),
        Series("Licz dziesiątkami do stu.", "dziesięć dwadzieścia trzydzieści czterdzieści pięćdziesiąt sześćdziesiąt siedemdziesiąt osiemdziesiąt dziewięćdziesiąt sto"),
        Series("Wymień pory roku, od wiosny.", "wiosna lato jesień zima"),
        Series("Wymień dni tygodnia od niedzieli wstecz.", "niedziela sobota piątek czwartek środa wtorek poniedziałek"),
        Series("Gdzie kucharek sześć…", "tam nie ma co jeść", true),
        Series("Nie chwal dnia…", "przed zachodem słońca", true),
        Series("Kto rano wstaje…", "temu Pan Bóg daje", true),
        Series("Lepszy wróbel w garści…", "niż gołąb na dachu", true),
        Series("Apetyt rośnie…", "w miarę jedzenia", true),
        Series("Co nagle…", "to po diable", true),
        Series("Darowanemu koniowi…", "nie zagląda się w zęby", true),
        Series("Kto pod kim dołki kopie…", "ten sam w nie wpada", true),
        Series("Nie ma tego złego…", "co by na dobre nie wyszło", true),
        Series("Prawdziwych przyjaciół…", "poznaje się w biedzie", true),
        Series("Bez pracy…", "nie ma kołaczy", true),
        Series("Mowa jest srebrem…", "a milczenie złotem", true),
        Series("Nie od razu…", "Kraków zbudowano", true),
        Series("Jak sobie pościelesz…", "tak się wyśpisz", true),
        Series("Czym skorupka za młodu nasiąknie…", "tym na starość trąci", true),
        Series("Ziarnko do ziarnka…", "a zbierze się miarka", true),
        Series("Wszędzie dobrze…", "ale w domu najlepiej", true),
        Series("Kto się czubi…", "ten się lubi", true),
        Series("Gość w dom…", "Bóg w dom", true),
        Series("Fortuna kołem…", "się toczy", true),
        Series("Głodnemu chleb…", "na myśli", true)
    )

    // ------------------------------------------------------- treści w języku aplikacji (wersja angielska: SpontaneousContentEn)

    val INJECT_TOPICS get() = if (Lang.EN) SpontaneousContentEn.INJECT_TOPICS else INJECT_TOPICS_PL
    val INJECT_WORDS get() = if (Lang.EN) SpontaneousContentEn.INJECT_WORDS else INJECT_WORDS_PL
    val SIMILAR_PAIRS get() = if (Lang.EN) SpontaneousContentEn.SIMILAR_PAIRS else SIMILAR_PAIRS_PL
    val SIMILAR_MARKERS get() = if (Lang.EN) SpontaneousContentEn.SIMILAR_MARKERS else SIMILAR_MARKERS_PL
    val STORY_STARTS get() = if (Lang.EN) SpontaneousContentEn.STORY_STARTS else STORY_STARTS_PL
    val EXPLAIN_TOPICS get() = if (Lang.EN) SpontaneousContentEn.EXPLAIN_TOPICS else EXPLAIN_TOPICS_PL
    val ORDER_WORDS get() = if (Lang.EN) SpontaneousContentEn.ORDER_WORDS else ORDER_WORDS_PL
    val MORAL_TOPICS get() = if (Lang.EN) SpontaneousContentEn.MORAL_TOPICS else MORAL_TOPICS_PL
    val MORAL_STEPS get() = if (Lang.EN) SpontaneousContentEn.MORAL_STEPS else MORAL_STEPS_PL
    val COMPLIMENTS get() = if (Lang.EN) SpontaneousContentEn.COMPLIMENTS else COMPLIMENTS_PL
    val THANKS get() = if (Lang.EN) SpontaneousContentEn.THANKS else THANKS_PL
    val DISMISS get() = if (Lang.EN) SpontaneousContentEn.DISMISS else DISMISS_PL
    val COUNTER get() = if (Lang.EN) SpontaneousContentEn.COUNTER else COUNTER_PL
    val PRAISE_SITUATIONS get() = if (Lang.EN) SpontaneousContentEn.PRAISE_SITUATIONS else PRAISE_SITUATIONS_PL
    val EFFECT_WORDS get() = if (Lang.EN) SpontaneousContentEn.EFFECT_WORDS else EFFECT_WORDS_PL
    val INTROS get() = if (Lang.EN) SpontaneousContentEn.INTROS else INTROS_PL
    val INTRO_PHRASES get() = if (Lang.EN) SpontaneousContentEn.INTRO_PHRASES else INTRO_PHRASES_PL
    val GREETINGS get() = if (Lang.EN) SpontaneousContentEn.GREETINGS else GREETINGS_PL
    val RALLY_LINES get() = if (Lang.EN) SpontaneousContentEn.RALLY_LINES else RALLY_LINES_PL
    val RALLY_STEPS get() = if (Lang.EN) SpontaneousContentEn.RALLY_STEPS else RALLY_STEPS_PL
    val PARAPHRASE_LINES get() = if (Lang.EN) SpontaneousContentEn.PARAPHRASE_LINES else PARAPHRASE_LINES_PL
    val PARAPHRASE_STARTS get() = if (Lang.EN) SpontaneousContentEn.PARAPHRASE_STARTS else PARAPHRASE_STARTS_PL
    val I_SITUATIONS get() = if (Lang.EN) SpontaneousContentEn.I_SITUATIONS else I_SITUATIONS_PL
    val I_STEPS get() = if (Lang.EN) SpontaneousContentEn.I_STEPS else I_STEPS_PL
    val BLAME_PHRASES get() = if (Lang.EN) SpontaneousContentEn.BLAME_PHRASES else BLAME_PHRASES_PL
    val I_GOOD get() = if (Lang.EN) SpontaneousContentEn.I_GOOD else I_GOOD_PL
    val PLAN_WHAT get() = if (Lang.EN) SpontaneousContentEn.PLAN_WHAT else PLAN_WHAT_PL
    val PLAN_PSB get() = if (Lang.EN) SpontaneousContentEn.PLAN_PSB else PLAN_PSB_PL
    val PLAN_ANSWER get() = if (Lang.EN) SpontaneousContentEn.PLAN_ANSWER else PLAN_ANSWER_PL
    val PLAN_COMPARE get() = if (Lang.EN) SpontaneousContentEn.PLAN_COMPARE else PLAN_COMPARE_PL
    val PLAN_TOAST get() = if (Lang.EN) SpontaneousContentEn.PLAN_TOAST else PLAN_TOAST_PL
    val PLAN_SORRY get() = if (Lang.EN) SpontaneousContentEn.PLAN_SORRY else PLAN_SORRY_PL
    val PLAN_FEEDBACK get() = if (Lang.EN) SpontaneousContentEn.PLAN_FEEDBACK else PLAN_FEEDBACK_PL
    val PLAN_STORY get() = if (Lang.EN) SpontaneousContentEn.PLAN_STORY else PLAN_STORY_PL
    val PLAN_REQUEST get() = if (Lang.EN) SpontaneousContentEn.PLAN_REQUEST else PLAN_REQUEST_PL
    val SCENARIOS get() = if (Lang.EN) SpontaneousContentEn.SCENARIOS else SCENARIOS_PL
    val PRODUCTS get() = if (Lang.EN) SpontaneousContentEn.PRODUCTS else PRODUCTS_PL
    val BUYERS get() = if (Lang.EN) SpontaneousContentEn.BUYERS else BUYERS_PL
    val SPINE_STEPS get() = if (Lang.EN) SpontaneousContentEn.SPINE_STEPS else SPINE_STEPS_PL
    val SPINE_HEROES get() = if (Lang.EN) SpontaneousContentEn.SPINE_HEROES else SPINE_HEROES_PL
    val BREVITY_TOPICS get() = if (Lang.EN) SpontaneousContentEn.BREVITY_TOPICS else BREVITY_TOPICS_PL
    val YES_AND_PROMPTS get() = if (Lang.EN) SpontaneousContentEn.YES_AND_PROMPTS else YES_AND_PROMPTS_PL
    val RAMBLES get() = if (Lang.EN) SpontaneousContentEn.RAMBLES else RAMBLES_PL
    val THINGS get() = if (Lang.EN) SpontaneousContentEn.THINGS else THINGS_PL
    val QUESTIONS get() = if (Lang.EN) SpontaneousContentEn.QUESTIONS else QUESTIONS_PL
    val CATEGORIES get() = if (Lang.EN) SpontaneousContentEn.CATEGORIES else CATEGORIES_PL
    val STORIES get() = if (Lang.EN) SpontaneousContentEn.STORIES else STORIES_PL
    val OPENING_TOPICS get() = if (Lang.EN) SpontaneousContentEn.OPENING_TOPICS else OPENING_TOPICS_PL
    val BORING_OPENERS get() = if (Lang.EN) SpontaneousContentEn.BORING_OPENERS else BORING_OPENERS_PL
    val SCENE_STARTERS get() = if (Lang.EN) SpontaneousContentEn.SCENE_STARTERS else SCENE_STARTERS_PL
    val SENSES_TOPICS get() = if (Lang.EN) SpontaneousContentEn.SENSES_TOPICS else SENSES_TOPICS_PL
    val SENSES get() = if (Lang.EN) SpontaneousContentEn.SENSES else SENSES_PL
    val SMALL_TALK_PROMPTS get() = if (Lang.EN) SpontaneousContentEn.SMALL_TALK_PROMPTS else SMALL_TALK_PROMPTS_PL
    val QUESTION_WORDS get() = if (Lang.EN) SpontaneousContentEn.QUESTION_WORDS else QUESTION_WORDS_PL
    val OPEN_STARTERS get() = if (Lang.EN) SpontaneousContentEn.OPEN_STARTERS else OPEN_STARTERS_PL
    val OPEN_QUESTIONS get() = if (Lang.EN) SpontaneousContentEn.OPEN_QUESTIONS else OPEN_QUESTIONS_PL
    val COMPLAINTS get() = if (Lang.EN) SpontaneousContentEn.COMPLAINTS else COMPLAINTS_PL
    val CALM_STEPS get() = if (Lang.EN) SpontaneousContentEn.CALM_STEPS else CALM_STEPS_PL
    val HOT_PHRASES get() = if (Lang.EN) SpontaneousContentEn.HOT_PHRASES else HOT_PHRASES_PL
    val CALM_GOOD get() = if (Lang.EN) SpontaneousContentEn.CALM_GOOD else CALM_GOOD_PL
    val HUMOR_TOPICS get() = if (Lang.EN) SpontaneousContentEn.HUMOR_TOPICS else HUMOR_TOPICS_PL
    val JOKES get() = if (Lang.EN) SpontaneousContentEn.JOKES else JOKES_PL
    val LETTERS get() = if (Lang.EN) SpontaneousContentEn.LETTERS else LETTERS_PL
    val SPAN_SENTENCES get() = if (Lang.EN) SpontaneousContentEn.SPAN_SENTENCES else SPAN_SENTENCES_PL
    val SERIES get() = if (Lang.EN) SpontaneousContentEn.SERIES else SERIES_PL

    /** Czy na końcu wypowiedzi padło pytanie zamknięte (na „tak/nie”): po polsku „czy…”, po angielsku „do you…”, „is it…”. */
    fun askedYesNo(tail: List<String>): Boolean {
        if (!Lang.EN) return "czy" in tail
        val aux = setOf("do", "does", "did", "are", "is", "was", "were", "have", "has", "had", "can", "could",
            "would", "will", "should", "shall", "may", "might")
        val subj = setOf("you", "it", "he", "she", "they", "we", "i", "there", "that", "this", "your", "anyone", "anybody")
        return tail.zipWithNext().any { (a, b) -> a in aux && b in subj }
    }
}
