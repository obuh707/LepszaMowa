package pl.treningwymowy.app

/**
 * Ćwiczenia oddechowe i rozluźniające prowadzone przez lektora.
 * Każda sesja to kroki: polecenie (czytane na głos) i albo czas na wykonanie,
 * albo rytm oddechu (wdech – zatrzymanie – wydech) powtarzany kilka razy.
 */
object RelaxContent {

    /** Rytm oddechu w sekundach. */
    class Pacer(
        val inhale: Int, val hold: Int, val exhale: Int, val rest: Int = 0, val reps: Int = 5,
        val inhaleLabel: String = "Wdech nosem", val exhaleLabel: String = "Wydech ustami",
        val holdLabel: String = "Zatrzymaj"
    )

    class Step(val text: String, val seconds: Int = 0, val pacer: Pacer? = null)

    class Session(val title: String, val icon: String, val intro: String, val steps: List<Step>)

    /** Minuta spokojnego oddechu przed sesją: wydech dłuższy niż wdech. */
    val WARMUP = Session("Spokojny oddech", "🌬", "Minuta wyciszenia przed ćwiczeniami.", listOf(
        Step("Usiądź wygodnie, opuść ramiona i rozluźnij twarz.", 4),
        Step("Oddychaj w rytm koła – wydech dłuższy niż wdech.", 0,
            Pacer(4, 0, 6, reps = 6, inhaleLabel = "Spokojny wdech nosem", exhaleLabel = "Długi wydech ustami")),
        Step("Dobrze. Zaczynamy – spokojnie, bez pośpiechu.", 3)
    ))

    val SESSIONS = listOf(
        Session("Rozluźnienie całego ciała", "🧘",
            "Krótkie wyciszenie na początek treningu – na stojąco lub na siedząco.", listOf(
                Step("Stań lub usiądź wygodnie. Stopy oprzyj pewnie o podłogę.", 5),
                Step("Przeciągnij się powoli, jak kot po drzemce – ręce w górę, plecy wyciągnięte.", 10),
                Step("Jeśli chcesz, zamknij oczy. Skup się tylko na swoim ciele.", 6),
                Step("Rozluźnij czoło, policzki i szczękę. Zęby lekko rozsunięte, język miękki.", 8),
                Step("Opuść ramiona. Niech ręce zwisają ciężko i swobodnie.", 8),
                Step("Teraz oddychaj spokojnie, w rytm koła na ekranie.", 0,
                    Pacer(4, 0, 6, reps = 5, inhaleLabel = "Wdech", exhaleLabel = "Wydech")),
                Step("Dobrze. Otwórz oczy i poczuj, że ciało jest luźniejsze.", 4)
            )),
        Session("Szyja i ramiona", "🙆",
            "Rozluźnienie okolic krtani – mięśnie szyi i barków mocno wpływają na głos.", listOf(
                Step("Powoli opuść brodę w stronę klatki piersiowej i wróć. Powtórz kilka razy, bez szarpania.", 15),
                Step("Powoli przechyl głowę do prawego ramienia, potem do lewego. Ruchy łagodne.", 15),
                Step("Zataczaj ramionami koła do przodu.", 10),
                Step("Teraz koła ramionami do tyłu.", 10),
                Step("Unieś ramiona wysoko do uszu… i opuść je swobodnie w dół. Jeszcze dwa razy.", 12),
                Step("Strzepnij dłonie, jakbyś strząsał z nich wodę.", 8),
                Step("Strząśnij też stopy – najpierw jedną, potem drugą. Oddychaj swoim rytmem.", 10)
            )),
        Session("Szyja – przód i boki", "🦒",
            "Delikatne rozciąganie przodu szyi. Napięta szyja utrudnia swobodny ruch krtani i męczy głos. Ma być wyczuwalne, ale bez bólu i zawrotów głowy.", listOf(
                Step("Usiądź prosto. Ramiona i żuchwa luźne, zęby lekko rozsunięte.", 5),
                Step("Połóż obie dłonie płasko tuż pod obojczykami. Delikatnie przesuń skórę w dół.", 8),
                Step("Trzymając dłonie, powoli kieruj brodę w stronę sufitu. Wydłużaj szyję – nie odchylaj głowy bezwładnie do tyłu. Spokojnie oddychaj.", 15),
                Step("Wróć powoli do prostej pozycji.", 5),
                Step("Teraz obie dłonie pod prawym obojczykiem. Skieruj brodę w górę i powoli obróć głowę w lewo – broda po skosie do góry. Oddychaj.", 15),
                Step("Wróć powoli do środka.", 5),
                Step("Dłonie pod lewym obojczykiem. Broda w górę i powoli obrót głowy w prawo. Oddychaj spokojnie.", 15),
                Step("Wróć do środka. Opuść dłonie, poruszaj luźno ramionami. Szyja powinna być lżejsza.", 6)
            )),
        Session("Napnij i rozluźnij", "💪",
            "Napinamy po kolei mięśnie i puszczamy – uczymy się czuć różnicę między napięciem a luzem.", listOf(
                Step("Podkurcz mocno palce stóp… trzymaj… i puść.", 10),
                Step("Napnij uda i pośladki… trzymaj… i rozluźnij.", 10),
                Step("Napnij brzuch… trzymaj… i puść.", 10),
                Step("Zaciśnij pięści i napnij ręce… trzymaj… i rozluźnij dłonie.", 10),
                Step("Unieś ramiona i napnij plecy… trzymaj… i opuść.", 10),
                Step("Zaciśnij powieki, ściągnij wargi i napnij policzki… trzymaj… i rozluźnij twarz.", 10),
                Step("Teraz wszystko naraz: weź wdech i napnij całe ciało, licząc w myślach do pięciu.", 7),
                Step("Wypuść powietrze ustami i rozluźnij się całkowicie. Oddychaj swobodnie.", 10)
            )),
        Session("Przeciąganie i ziewanie", "🥱",
            "Ziewanie i mruczenie otwierają gardło i rozluźniają krtań.", listOf(
                Step("Wyciągnij lewą rękę w górę, a prawą nogę w dół. Poczuj rozciąganie po skosie.", 8),
                Step("Teraz odwrotnie: prawa ręka w górę, lewa noga w dół.", 8),
                Step("Obie ręce w górę i wspięcie na palce. Śmiało możesz ziewnąć.", 8),
                Step("Ziewnij szeroko kilka razy – z otwartym gardłem.", 12),
                Step("Delikatnie pomrucz „mmm”, jakby coś Ci smakowało. Bez wysiłku, cicho.", 12),
                Step("Pomlaskaj lekko i pogaworz jak małe dziecko – bez konkretnych sylab.", 12)
            )),
        Session("Oddech: usta i nos", "👃",
            "Ćwiczymy różne drogi oddechu – spokojnie, bez pośpiechu.", listOf(
                Step("Najpierw wdech i wydech ustami.", 0,
                    Pacer(3, 0, 4, reps = 5, inhaleLabel = "Wdech ustami", exhaleLabel = "Wydech ustami")),
                Step("Teraz wdech nosem, wydech ustami.", 0,
                    Pacer(3, 0, 5, reps = 5, inhaleLabel = "Wdech nosem", exhaleLabel = "Wydech ustami")),
                Step("A teraz odwrotnie: wdech ustami, wydech nosem.", 0,
                    Pacer(3, 0, 5, reps = 5, inhaleLabel = "Wdech ustami", exhaleLabel = "Wydech nosem"))
            )),
        Session("Zapach róży", "🌹",
            "Spokojny, głęboki wdech nosem z chwilą zatrzymania.", listOf(
                Step("Wyobraź sobie, że wąchasz pachnącą różę w ogrodzie.", 5),
                Step("Wciągaj zapach nosem, zatrzymaj go na chwilę, wypuść powoli nosem.", 0,
                    Pacer(4, 2, 6, reps = 6, inhaleLabel = "Wąchaj różę", holdLabel = "Zapamiętaj zapach",
                        exhaleLabel = "Wydech nosem"))
            )),
        Session("Ciepły oddech", "🤲",
            "Długi, ciepły wydech – jakbyś ogrzewał dłonie zimą.", listOf(
                Step("Podstaw dłoń przed usta.", 4),
                Step("Weź lekki, głęboki wdech i chuchaj ciepłym powietrzem na dłoń.", 0,
                    Pacer(3, 0, 7, rest = 1, reps = 5, inhaleLabel = "Wdech", exhaleLabel = "Chuchaj ciepło"))
            )),
        Session("Ramiona i oddech", "🙌",
            "Ruch rąk pomaga wydłużyć wydech.", listOf(
                Step("Stań swobodnie, ręce opuszczone.", 4),
                Step("Z szybkim wdechem unoś ręce bokiem, z powolnym wydechem ustami opuszczaj je równo.", 0,
                    Pacer(2, 0, 7, rest = 1, reps = 5, inhaleLabel = "Wdech – ręce w górę",
                        exhaleLabel = "Powoli w dół – wydech")),
                Step("Na koniec szybki wdech i parsknij powietrzem przez luźne wargi, jak koń: „prrr”.", 8)
            )),
        Session("Oddech przeponowy", "📕",
            "Oddech „do brzucha” – najlepsze oparcie dla głosu. Na leżąco z książką na brzuchu albo na siedząco z dłonią na brzuchu.", listOf(
                Step("Połóż się na plecach i połóż na brzuchu książkę. Możesz też usiąść i położyć dłoń na brzuchu.", 8),
                Step("Wdech nosem – tak, by książka lub dłoń się uniosła. Wydech ustami bardzo powoli – brzuch opada.", 0,
                    Pacer(3, 0, 6, rest = 1, reps = 8, inhaleLabel = "Wdech – brzuch w górę",
                        exhaleLabel = "Powolny wydech – brzuch opada")),
                Step("Nie wypuszczaj powietrza do końca – zostaw małą rezerwę. Jeszcze kilka spokojnych oddechów.", 0,
                    Pacer(3, 0, 5, reps = 4, inhaleLabel = "Wdech", exhaleLabel = "Wydech"))
            )),
        Session("Napięcie i oddech", "✊",
            "Krótkie napięcie z zatrzymaniem oddechu, potem całkowity luz. Pomaga pozbyć się napięcia po stresie.", listOf(
                Step("Usiądź lub połóż się wygodnie.", 4),
                Step("Z wdechem napnij całe ciało, zatrzymaj powietrze i napięcie, potem puść wszystko z wydechem.", 0,
                    Pacer(3, 5, 6, rest = 4, reps = 3, inhaleLabel = "Wdech – napnij",
                        holdLabel = "Trzymaj… 101, 102, 103…", exhaleLabel = "Puść – wydech")),
                Step("Oddychaj teraz swobodnie, w swoim rytmie.", 10)
            )),
        Session("Relaks na leżąco", "🌿",
            "Kilka minut odpoczynku – najlepiej na koniec dnia.", listOf(
                Step("Połóż się wygodnie na plecach, ręce luźno wzdłuż ciała. Zamknij oczy.", 8),
                Step("Wyobraź sobie, że leżysz na ciepłej, zielonej łące. Jest cicho i przyjemnie.", 10),
                Step("Oddychaj spokojnie, jak tuż przed zaśnięciem.", 0,
                    Pacer(4, 0, 6, rest = 2, reps = 6, inhaleLabel = "Spokojny wdech", exhaleLabel = "Spokojny wydech")),
                Step("Teraz nie pilnuj oddechu – niech oddycha się sam. Po prostu odpoczywaj.", 45),
                Step("Powoli przeciągnij się, ziewnij i otwórz oczy.", 8)
            )),
        Session("Przed rozmową", "🫶",
            "Dwie minuty na uspokojenie przed ważną rozmową, telefonem albo wystąpieniem.", listOf(
                Step("Zauważ, co czujesz – może przyspieszone serce, może suche usta. To normalne i minie.", 7),
                Step("Powiedz sobie w myślach: „Jestem trochę zdenerwowany – i to jest w porządku”.", 6),
                Step("Teraz oddech: wydech dwa razy dłuższy niż wdech. To najszybszy sposób, żeby ciało zwolniło.", 0,
                    Pacer(3, 0, 6, rest = 1, reps = 6, inhaleLabel = "Wdech nosem", exhaleLabel = "Długi wydech ustami")),
                Step("Rozluźnij dłonie i ramiona. Jeśli możesz, napij się łyku wody.", 6),
                Step("Pomyśl o tym, co chcesz przekazać rozmówcy – nie o tym, jak wypadniesz.", 7),
                Step("Nie musi być idealnie. Wystarczy, że będzie jasno. Powodzenia!", 4)
            )),
        Session("Psia rozmowa", "🐕",
            "Zabawne ćwiczenie przepony: krótkie, energiczne „hau” pracują mięśniami brzucha.", listOf(
                Step("Połóż dłoń na brzuchu. Wyobraź sobie, że jesteś psem, który odpowiada innemu psu.", 6),
                Step("Poszczekaj krótko i energicznie: „hau! hau-hau!”. Poczuj, jak brzuch podskakuje pod dłonią.", 15),
                Step("Odpocznij i oddychaj swobodnie.", 8)
            )),
        Session("Jeden świadomy oddech", "🫧",
            "Najkrótsza przerwa w ciągu dnia: jeden uważny oddech i chwila zauważenia siebie. Dobrze robić to 2–3 razy dziennie, gdziekolwiek jesteś.", listOf(
                Step("Zatrzymaj się na chwilę, tam gdzie jesteś. Nic nie musisz zmieniać.", 5),
                Step("Weź jeden spokojny, świadomy wdech… i wydech.", 0,
                    Pacer(4, 1, 6, reps = 1, inhaleLabel = "Świadomy wdech", holdLabel = "Chwila", exhaleLabel = "Powolny wydech")),
                Step("Zauważ: jak się teraz czujesz? Gdzie w ciele czujesz oddech?", 8),
                Step("To wszystko. Możesz wrócić do swoich spraw – trochę bardziej obecny.", 4)
            )),
        Session("Żuchwa, język, oddech", "🔍",
            "Minutowy przegląd napięć. Często zaciskamy zęby i spłycamy oddech, sami o tym nie wiedząc – a to męczy głos.", listOf(
                Step("Zauważ swoją żuchwę. Czy zęby są zaciśnięte? Pozwól im się lekko rozsunąć.", 8),
                Step("Zauważ język. Czy jest przyklejony do podniebienia? Niech leży miękko na dnie ust.", 8),
                Step("Zauważ ramiona. Jeśli są uniesione – opuść je.", 6),
                Step("Zauważ oddech. Czy jest płytki, gdzieś pod szyją? Pozwól mu zejść niżej, do brzucha.", 0,
                    Pacer(4, 0, 6, reps = 4, inhaleLabel = "Wdech do brzucha", exhaleLabel = "Wydech – puść napięcie")),
                Step("Zapytaj siebie: czy to napięcie było mi teraz potrzebne? Zapamiętaj to luźne uczucie.", 7)
            )),
        Session("Oddech naprzemienny", "🔄",
            "Spokojny oddech na zmianę przez jedną i drugą dziurkę nosa – wycisza i porządkuje myśli. Pomiń, jeśli masz zatkany nos.", listOf(
                Step("Usiądź prosto, głowa lekko pochylona. Prawą dłoń unieś do nosa: kciuk przy prawej dziurce, palec środkowy przy lewej.", 8),
                Step("Zatkaj kciukiem prawą dziurkę i zrób spokojny wydech lewą.", 6),
                Step("Teraz rytm: wdech tą samą dziurką, potem zmień palec i wydech drugą. Dziurkę zmieniasz zawsze po wdechu.", 0,
                    Pacer(4, 0, 6, rest = 1, reps = 8, inhaleLabel = "Wdech tą samą dziurką", exhaleLabel = "Zmień palec – wydech drugą")),
                Step("Opuść dłoń i oddychaj swobodnie obiema dziurkami. Zauważ, czy jest spokojniej.", 8)
            )),
        Session("Dwadzieścia oddechów", "⭕",
            "Oddech połączony: wdech przechodzi w wydech bez przerwy, co piąty oddech głębszy. Uczy uważności – myśli uciekają, a Ty wracasz do oddechu. Jeśli zakręci się w głowie, przerwij i oddychaj zwyczajnie.", listOf(
                Step("Stań lub usiądź wygodnie. Oddychaj nosem, łącząc wdech z wydechem jak koło.", 5),
                Step("Cztery spokojne oddechy.", 0, Pacer(3, 0, 3, reps = 4, inhaleLabel = "Wdech", exhaleLabel = "Wydech")),
                Step("Piąty – głębszy.", 0, Pacer(5, 0, 5, reps = 1, inhaleLabel = "Głęboki wdech", exhaleLabel = "Długi wydech")),
                Step("Znowu cztery.", 0, Pacer(3, 0, 3, reps = 4, inhaleLabel = "Wdech", exhaleLabel = "Wydech")),
                Step("Głębiej.", 0, Pacer(5, 0, 5, reps = 1, inhaleLabel = "Głęboki wdech", exhaleLabel = "Długi wydech")),
                Step("Cztery.", 0, Pacer(3, 0, 3, reps = 4, inhaleLabel = "Wdech", exhaleLabel = "Wydech")),
                Step("Głębiej.", 0, Pacer(5, 0, 5, reps = 1, inhaleLabel = "Głęboki wdech", exhaleLabel = "Długi wydech")),
                Step("Ostatnie cztery.", 0, Pacer(3, 0, 3, reps = 4, inhaleLabel = "Wdech", exhaleLabel = "Wydech")),
                Step("I najgłębszy na koniec.", 0, Pacer(5, 1, 6, reps = 1, inhaleLabel = "Głęboki wdech", exhaleLabel = "Długi wydech")),
                Step("Oddychaj swobodnie. Ile razy myśli uciekły? To normalne – ważne, że wracałeś.", 8)
            )),
        Session("Korzenie", "🌳",
            "Oddech ugruntowujący: wyobrażenie korzeni pomaga poczuć pewny grunt pod nogami – dobre przed stresującą sytuacją. Na siedząco, na stojąco albo w czasie spaceru.", listOf(
                Step("Postaw stopy płasko na podłodze. Poczuj, jak ciało się na nich opiera.", 6),
                Step("Wyobraź sobie, że ze stóp wyrastają długie, mocne korzenie i sięgają głęboko w ziemię.", 8),
                Step("Z wdechem czerp przez korzenie spokój i siłę aż po czubek głowy. Z wydechem oddawaj ziemi napięcie.", 0,
                    Pacer(4, 0, 6, rest = 1, reps = 7, inhaleLabel = "Wdech – siła z ziemi", exhaleLabel = "Wydech – oddaj napięcie")),
                Step("Poczuj ciężar ciała i stabilność. Z tym uczuciem możesz iść dalej.", 6)
            )),
        Session("Szybko i wolno", "🐇",
            "Krótkie doświadczenie: szybki oddech pobudza, wolny uspokaja. Sprawdź na sobie, jak tempo oddechu zmienia samopoczucie. Przy zawrotach głowy od razu zwolnij.", listOf(
                Step("Zauważ, jak się teraz czujesz.", 5),
                Step("Przez chwilę oddychaj żwawo, krótko, nosem.", 0,
                    Pacer(1, 0, 1, reps = 10, inhaleLabel = "Wdech", exhaleLabel = "Wydech")),
                Step("Zatrzymaj się. Co czujesz? Może więcej energii, może szybsze serce.", 7),
                Step("Teraz bardzo spokojnie i wolno.", 0,
                    Pacer(4, 0, 7, rest = 1, reps = 6, inhaleLabel = "Powolny wdech", exhaleLabel = "Bardzo długi wydech")),
                Step("Porównaj: co się zmieniło? Ten spokojny rytm możesz wywołać zawsze, gdy chcesz się wyciszyć.", 8)
            )),
        Session("Oddech w marszu", "🚶",
            "Na spacerze: dopasuj oddech do kroków, wydech zawsze dłuższy niż wdech. Oddychaj nosem. Jeden krok – mniej więcej jedna sekunda.", listOf(
                Step("Idź swobodnym, trochę szybszym niż zwykle krokiem.", 6),
                Step("Wdech na dwa kroki, wydech na cztery.", 0,
                    Pacer(2, 0, 4, reps = 6, inhaleLabel = "Wdech – 2 kroki", exhaleLabel = "Wydech – 4 kroki")),
                Step("Teraz wdech na trzy kroki, wydech na sześć.", 0,
                    Pacer(3, 0, 6, reps = 5, inhaleLabel = "Wdech – 3 kroki", exhaleLabel = "Wydech – 6 kroków")),
                Step("Trudniej: wdech na trzy, zatrzymanie na jeden krok, wydech na osiem.", 0,
                    Pacer(3, 1, 8, reps = 4, inhaleLabel = "Wdech – 3 kroki", holdLabel = "Zatrzymaj – 1 krok", exhaleLabel = "Wydech – 8 kroków")),
                Step("Wróć do swobodnego oddechu i idź dalej swoim tempem.", 6)
            )),
        Session("Słomka i świeczki", "🥤",
            "Trzy zabawy oddechem, które wzmacniają mięśnie oddechowe i uczą panowania nad wydechem.", listOf(
                Step("Ułóż usta, jakbyś piła przez słomkę resztkę soku. Wciągaj powietrze przez wąską szczelinę warg, wypuszczaj swobodnie.", 0,
                    Pacer(4, 0, 4, rest = 1, reps = 5, inhaleLabel = "Wdech przez „słomkę”", exhaleLabel = "Swobodny wydech")),
                Step("Teraz tort urodzinowy: weź wdech i zdmuchuj świeczki krótkimi, mocnymi „fu!” – jedna po drugiej. Kilka razy.", 15),
                Step("A teraz zdyszany piesek: szybkie, płytkie oddechy z otwartymi ustami, potem coraz wolniej.", 10),
                Step("Odpocznij. Oddychaj spokojnie przez nos.", 6)
            )),
        Session("Dobieranie powietrza", "🪜",
            "Ćwiczenie kontroli oddechu: wypuszczasz trochę powietrza, dobierasz po troszku i kończysz długim wydechem. Oddychaj nosem, ramiona nieruchome.", listOf(
                Step("Weź spokojny wdech nosem.", 3),
                Step("Wypuść nosem trochę powietrza – tylko część.", 3),
                Step("Dobierz troszkę powietrza nosem.", 3),
                Step("I jeszcze troszkę.", 3),
                Step("Teraz długi, równy wydech nosem – licz w myślach do dziesięciu.", 10),
                Step("Odpocznij chwilę. I jeszcze raz: spokojny wdech.", 4),
                Step("Wypuść trochę… dobierz… dobierz jeszcze…", 8),
                Step("Długi wydech, do dziesięciu albo dalej.", 11),
                Step("Oddychaj swobodnie.", 5)
            ))
    )

    /** Gimnastyka narządów mowy i rezonans – rozgrzewka artykulacyjna przed czytaniem. */
    val ARTIC_SESSIONS = listOf(
        Session("Poranne budzenie głosu", "🌅", "Rano głos jest „zaspany”. Zamiast odchrząkiwać – nisko pomrucz: drgania pomagają oczyścić struny głosowe i głos szybciej brzmi jak Twój.", listOf(
            Step("Usiądź albo stań prosto, ale swobodnie. Ziewnij szeroko i przeciągnij się.", 8),
            Step("Połóż dłoń na górze klatki piersiowej. Wdech nosem, a na wydechu niskie, leniwe „mmmm” – poczuj drgania pod dłonią.", 0,
                Pacer(3, 0, 7, rest = 1, reps = 4, inhaleLabel = "Wdech nosem", exhaleLabel = "niskie mmmmm…")),
            Step("Mrucz jak niedźwiedź, który idzie do miodu – przenoś ciężar z nogi na nogę.", 12),
            Step("Z mruczenia przechodź w samogłoski, usta otwierają się dopiero na końcu: mmma… mmmo… mmmu… mmme… mmmi…", 15),
            Step("Teraz rytmicznie, jak marsz: mma-mma-mma, mmo-mmo-mmo, mmu-mmu-mmu.", 12),
            Step("Słowa z przeciągniętym „m”: mmmama, mmmasło, mmmorze, mmmiód, dommm, sommm.", 14),
            Step("Powiedz zwyczajnie: „Dzień dobry, mam na imię…” – posłuchaj, jak głos już się obudził.", 8),
            Step("Gotowe. Wypij szklankę wody – nawilżone gardło to łatwiejsze mówienie przez cały dzień.", 6)
        )),
        Session("Język", "👅", "Ruchliwy, sprawny język to wyraźne spółgłoski.", listOf(
            Step("Otwórz szeroko usta. Powoli wysuwaj język daleko do przodu i chowaj go głęboko. Kilka razy.", 15),
            Step("Czubkiem języka dotykaj na zmianę górnej i dolnej wargi.", 12),
            Step("Z otwartymi ustami obliż wargi dookoła – raz w prawo, raz w lewo.", 12),
            Step("Czubkiem języka „maluj” podniebienie: od górnych zębów w głąb ust.", 10),
            Step("Kląskaj językiem jak konik stukający kopytami.", 10),
            Step("Wysuń język i próbuj sięgnąć nim do nosa, potem do brody.", 10),
            Step("Szybko i lekko, żuchwa nieruchoma: ta-ta-ta, da-da-da, la-la-la, na-na-na.", 15)
        )),
        Session("Wargi", "👄", "Praca warg daje wyrazistość samogłoskom i głoskom p, b, m, f, w.", listOf(
            Step("Na zmianę: wargi w dzióbek – szeroki uśmiech. Wyraźnie, z pełnym ruchem.", 15),
            Step("Dzióbek przesuwaj w prawo i w lewo.", 10),
            Step("Parsknij luźnymi wargami jak koń: prrr.", 8),
            Step("Nadmuchaj policzki i przepychaj powietrze z jednego do drugiego.", 12),
            Step("Wymawiaj z dużym ruchem warg: u – i, u – i, o – e, o – e.", 12),
            Step("Szybko i wyraźnie: pa-pa-pa, ba-ba-ba, ma-ma-ma, fa-fa-fa, wa-wa-wa.", 15)
        )),
        Session("Żuchwa i podniebienie", "😮", "Luźna żuchwa i ruchliwe podniebienie miękkie – czysty, otwarty dźwięk.", listOf(
            Step("Powoli opuszczaj żuchwę jak najniżej i unoś ją. Usta i policzki rozluźnione.", 12),
            Step("Przesuwaj żuchwę powoli w prawo i w lewo.", 10),
            Step("Żuj wyimaginowaną gumę – szeroko i leniwie, z zamkniętymi ustami.", 10),
            Step("Ziewnij szeroko z otwartym gardłem. Poczuj, jak unosi się tył podniebienia.", 10),
            Step("Z otwartymi ustami: ka-ga, ka-ga, ka-ga. Pracuje tył języka.", 12),
            Step("Na przemian, wyraźnie: ang – ak, eng – ek, ong – ok, ung – uk.", 14)
        )),
        Session("Rezonans – mruczenie", "🐝", "Mruczenie „mmm” kieruje głos do przodu twarzy – brzmi pełniej, a gardło się nie męczy.", listOf(
            Step("Połóż dłonie lekko na policzkach, nie uciskając nosa.", 5),
            Step("Wdech nosem, a na wydechu długie „mmmm”. Szukaj drgań pod dłońmi.", 0,
                Pacer(3, 0, 7, rest = 1, reps = 4, inhaleLabel = "Wdech nosem", exhaleLabel = "mmmmmm…")),
            Step("Teraz krótko i sprężyście: m, m, m, m, m.", 8),
            Step("To samo z „nnnn”.", 0,
                Pacer(3, 0, 6, rest = 1, reps = 3, inhaleLabel = "Wdech nosem", exhaleLabel = "nnnnnn…")),
            Step("Połóż dłoń na czubku głowy i mrucz „mmm” – czy czujesz drgania?", 12),
            Step("Z mruczenia otwórz się na samogłoskę: mmma, mmmo, mmme, mmmu, mmmi.", 15)
        )),
        Session("Wołanie na odległość", "📣", "Głośno, ale bez krzyku – głos niesiony oddechem, nie gardłem.", listOf(
            Step("Stań swobodnie. Wyobraź sobie kogoś na końcu długiego ogrodu.", 6),
            Step("Weź wdech i zawołaj spokojnie, z przedłużeniem: haaalo!, heeej!", 12),
            Step("Sylaby z długą samogłoską: maaa, mooo, meee, muuu, miii, myyy.", 15),
            Step("Zawołaj imiona: Aaaniu! Maaarku! Ooolu!", 12),
            Step("Teraz to samo ciszej, jak do kogoś w pokoju obok – ale nadal wyraźnie.", 12),
            Step("Opuść ramiona, spokojny wydech. Gardło ma być luźne, nie zmęczone.", 6)
        ))
    )

    /** Wszystkie sesje (rozluźnienie + gimnastyka buzi) – indeksy rozluźnienia bez zmian. */
    val ALL: List<Session> get() = SESSIONS + ARTIC_SESSIONS

    /**
     * Ciąg prostych słów do czytania na jednym oddechu (lista własna).
     * Cel: przy każdej próbie przeczytać choć o jedno słowo więcej.
     */
    val BREATH_WORDS = ("dom, kot, las, sok, ser, rok, nos, pies, most, kosz, mapa, lato, woda, sowa, noga, ręka, góra, pole, kino, ulica, okno, stół, lampa, kubek, talerz, widelec, nożyczki, zegar, poduszka, kołdra, sofa, dywan, półka, szafa, drzwi, schody, balkon, ogród, płot, brama, droga, rower, autobus, pociąg, tramwaj, samolot, statek, port, plaża, piasek, fala, morze, jezioro, rzeka, strumień, łąka, kwiat, róża, tulipan, trawa, drzewo, liść, gałąź, kora, korzeń, grzyb, jagoda, malina, jabłko, gruszka, śliwka, wiśnia, banan, cytryna, pomidor, ogórek, marchew, cebula, ziemniak, kapusta, chleb, bułka, masło, miód, mleko, kawa, herbata, zupa, kasza, ryż, makaron, pierogi, ciasto, cukier, sól, pieprz, garnek, patelnia, czajnik, kuchnia, lodówka, piekarnik, zlew, ręcznik, mydło, lustro, szczotka, grzebień, kapelusz, czapka, szalik, rękawice, kurtka, płaszcz, sweter, koszula, spodnie, spódnica, sukienka, buty, skarpety, guzik, kieszeń, torba, portfel, klucz, telefon, książka, gazeta, list, koperta, znaczek, ołówek, długopis, zeszyt, kartka, obraz, rama, ściana, sufit, podłoga, okap, kran, wanna, prysznic, świeca, zapałki, latarka, bateria, radio, telewizor, pilot, fotel, krzesło, biurko, szuflada, pudełko, worek, koszyk, wiadro, łopata, grabie, konewka, kwiatek, doniczka, nasiona, słońce, chmura, deszcz, wiatr, burza, tęcza, śnieg")
        .split(",").map { it.trim() }.filter { it.isNotEmpty() }
}
