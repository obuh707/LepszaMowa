package pl.treningwymowy.app

/**
 * Strategie komunikacyjne przy mowie trudnej do zrozumienia – treści własne
 * (inspiracja: zalecenia logopedyczne dla osób z dyzartrią i ich rozmówców).
 */
object CommunicationContent {

    /** „Zanim zaczniesz mówić” – zasady dla mówiącego. */
    val SPEAKER_RULES = listOf(
        "✋ Zasygnalizuj początek" to "Unieś dłoń albo powiedz „Chcę coś powiedzieć” – rozmówca skupi się na Tobie od pierwszego słowa.",
        "📌 Podaj temat" to "Jedno słowo na start: „Lekarz.”, „Zakupy.”, „Wnuki.” – resztę łatwiej zrozumieć, gdy wiadomo, o czym mowa.",
        "✂ Mów prosto" to "Krótkie zdania, najważniejsze słowo na początku. Jedna myśl – jedno zdanie.",
        "👐 Pomagaj sobie gestem" to "Pokaż, wskaż, narysuj w powietrzu, pokaż na palcach liczbę.",
        "🏁 Zasygnalizuj koniec" to "„To wszystko.” albo kiwnięcie głową – rozmówca wie, że może odpowiedzieć.",
        "🔤 Gdy nie rozumie" to "Pokaż pierwszą literę słowa, przeliteruj je albo napisz – telefon może przeczytać na głos."
    )

    /** Sygnały do pokazania rozmówcy (duży napis, opcjonalnie odczytany). */
    val SIGNALS = listOf(
        "▶" to "Chcę coś powiedzieć",
        "⏸" to "Daj mi chwilę",
        "🔁" to "Powiedz, co zrozumiałeś",
        "✍" to "Napiszę to",
        "🔤" to "Pokażę pierwszą literę",
        "■" to "To wszystko"
    )

    val TOPICS = listOf("Zdrowie, lekarz", "Samopoczucie, ból", "Jedzenie", "Zakupy", "Rodzina", "Dom", "Pieniądze, rachunki",
        "Wyjście, spacer", "Telefon, wiadomość", "Telewizja, radio", "Pogoda", "Plany na jutro")

    /** Gotowe zwroty do odczytania przez telefon. */
    val QUICK_PHRASES = listOf(
        "Mam trudność z mówieniem. Proszę o cierpliwość.",
        "Słyszę dobrze, proszę mówić do mnie normalnie.",
        "Proszę powtórzyć, co pan zrozumiał.",
        "Potrzebuję chwili.",
        "Napiszę to.",
        "Dziękuję bardzo.",
        "Proszę o szklankę wody.",
        "Gdzie jest toaleta?",
        "Chciałbym zapłacić kartą.",
        "Proszę zadzwonić do mojej rodziny."
    )

    /** Porady dla rodziny i rozmówców. */
    val PARTNER_TIPS = listOf(
        "Patrz na mnie i daj mi całą uwagę – wycisz telewizor i radio.",
        "Upewnij się, o czym mówimy – zapytaj o temat, zanim zgadniesz szczegóły.",
        "Powtarzaj słowa, które zrozumiałeś – wtedy wiem, czego brakuje.",
        "Nie udawaj, że rozumiesz. Powiedz: „Zrozumiałem do słowa …”.",
        "Zachęcaj do pisania, gestów i pokazywania – to też rozmowa.",
        "Gdy jestem zmęczony, pytaj tak, żebym mógł odpowiedzieć „tak” albo „nie”.",
        "Umówmy się na limit prób (np. 3). Potem przerwa albo tablica liter – bez nerwów.",
        "Nie kończ za mnie zdań, chyba że o to poproszę. Daj mi czas.",
        "Mów do mnie zwykłym głosem i tempem – słyszę dobrze, nie trzeba krzyczeć.",
        "Rozmawiajmy twarzą w twarz, blisko, w dobrym świetle i w ciszy.",
        "Ważne rozmowy planujmy na porę dnia, kiedy mam najwięcej sił.",
        "Przy tablicy liter: potwierdzaj każdą literę i zgaduj słowo dopiero, gdy jesteś prawie pewien."
    )

    /** Lista kontrolna przed rozmową lub ćwiczeniami: (sekcja, pozycje). */
    val CHECKLIST = listOf(
        "Otoczenie" to listOf(
            "Cichy pokój – wyłączony telewizor i radio, zamknięte okno",
            "Dobre światło na mojej twarzy – widać usta",
            "Mało rzeczy rozpraszających wzrok",
            "Rozmówca blisko, twarzą w twarz",
            "Pod ręką notes albo tablica liter w telefonie",
            "Rozmowa na odległość – wideorozmowa zamiast zwykłego telefonu"),
        "Postawa" to listOf(
            "Siedzę prosto, stopy płasko na podłodze",
            "Plecy oparte, barki luźne, szyja wydłużona",
            "Głowa prosto – broda ani zadarta, ani opuszczona",
            "Kilka spokojnych oddechów „do brzucha”",
            "Szklanka wody pod ręką")
    )

    /** Alfabet do tablicy liter. */
    val ALPHABET = listOf("A", "Ą", "B", "C", "Ć", "D", "E", "Ę", "F", "G", "H", "I", "J", "K", "L", "Ł", "M", "N", "Ń", "O",
        "Ó", "P", "R", "S", "Ś", "T", "U", "W", "Y", "Z", "Ź", "Ż")

    /** Poziom szumu tła (dB względem pełnej skali mikrofonu) → ocena. */
    fun noiseVerdict(db: Double): Pair<String, Int> = when {
        db < -55 -> "Cicho – dobre warunki do rozmowy i ćwiczeń." to 0
        db < -45 -> "Umiarkowany szum – jeśli możesz, wycisz telewizor lub zamknij okno." to 1
        else -> "Głośno – poszukaj cichszego miejsca, inaczej trudno Cię będzie zrozumieć." to 2
    }
}
