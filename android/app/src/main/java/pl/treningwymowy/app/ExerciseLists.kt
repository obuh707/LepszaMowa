package pl.treningwymowy.app

import android.content.Context

/** Listy słów i zdań do ćwiczeń – domyślne oraz zapisane przez użytkownika. */
object ExerciseLists {

    const val MODE_WORDS = "words"
    const val MODE_SENTENCES = "sentences"

    private const val PREFS = "lists"

    val DEFAULT_WORDS = listOf(
        "moneta", "moment", "motyka", "mata", "mama", "matka", "nugat", "naga", "noga",
        "napotykam", "nota", "notatka", "nuda", "ogon", "ogonek", "okap", "okup", "oko",
        "oman", "omen", "knot", "knotek", "kogo", "konto", "kontakt", "kokon", "Agatka",
        "antyk", "Ateny", "Atena", "atut", "apteka", "dogmat", "dogodny", "dokonany",
        "dukat", "dokument", "baty", "but", "buty"
    )

    val DEFAULT_SENTENCES = listOf(
        "Na macie leży złota moneta.",
        "Mama kupiła w sklepie nugat.",
        "Agatka ma nowe buty.",
        "Kot ma długi i puszysty ogon.",
        "Piesek wesoło merda ogonkiem.",
        "Nad kuchenką wisi nowy okap.",
        "Dukat to dawna złota moneta.",
        "Ateny są stolicą Grecji.",
        "Atena była boginią mądrości.",
        "Dziadek kupił stary antyk.",
        "Agatkę boli prawa noga.",
        "Ważny dokument leży na biurku.",
        "W banku założyłem nowe konto.",
        "Ten termin jest dla mnie dogodny.",
        "Mama poszła do apteki po leki.",
        "Na łące rośnie żółty oman.",
        "Czarny kot to podobno zły omen.",
        "Knot świecy jest za krótki.",
        "Mam stały kontakt z rodziną.",
        "Motyka stoi w ogrodzie.",
        "Kogo szukasz w tym tłumie?",
        "Na gałęzi wisi kokon motyla.",
        "W deszczowy dzień była straszna nuda.",
        "To był piękny moment.",
        "Cierpliwość to jego największy atut.",
        "Kot przymknął jedno oko.",
        "Zrobiłem krótką notatkę w zeszycie.",
        "Moja matka pięknie śpiewa.",
        "Moneta potoczyła się pod szafę.",
        "Poczekaj chwilę, to tylko moment.",
        "Dziadek kopie motyką grządki.",
        "Przy drzwiach leży nowa mata.",
        "Mama czyta wnukom bajkę.",
        "Matka Agatki pracuje w aptece.",
        "Na deser zjedliśmy kawałek nugatu.",
        "Skała na szczycie była zupełnie naga.",
        "Złamana noga szybko się zrosła.",
        "Często napotykam sąsiada na schodach.",
        "Każda nota tej melodii brzmi czysto.",
        "Ta notatka jest bardzo ważna.",
        "Lis się schował, ale wystawał mu ogon.",
        "Mały kotek goni własny ogonek.",
        "Okap w kuchni głośno szumi.",
        "Porywacze żądali wysokiego okupu.",
        "Oko sokoła widzi bardzo daleko.",
        "Oman ma duże, żółte kwiaty.",
        "Ten sen uznała za dobry omen.",
        "Knot lampy naftowej trzeba przyciąć.",
        "Mały knotek ledwo się tlił.",
        "Kogo zaprosimy na urodziny?",
        "Pensja wpłynęła na moje konto.",
        "Kontakt z naturą dobrze mi robi.",
        "Gąsienica owinęła się w kokon.",
        "Agatka rysuje kolorowe kwiaty.",
        "W muzeum stoi grecki antyk.",
        "Latem pojechaliśmy zwiedzać Ateny.",
        "Posąg Ateny stoi na wzgórzu.",
        "Dobry humor to twój największy atut.",
        "Apteka na rogu jest czynna całą dobę.",
        "Ta zasada nie jest dla mnie dogmatem.",
        "Pociąg o ósmej jest dla nas dogodny.",
        "To już fakt dokonany.",
        "Kupiec zapłacił złotym dukatem.",
        "Podpisz ten dokument długopisem.",
        "Woźnica trzymał w ręku dwa baty.",
        "Ten but uwiera mnie w palce.",
        "Buty stoją równo przy drzwiach.",
        "Nowe buty kupiłem na wyprzedaży."
    )

    fun defaults(mode: String) = if (mode == MODE_SENTENCES) DEFAULT_SENTENCES else DEFAULT_WORDS

    fun load(ctx: Context, mode: String): List<String> {
        val saved = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(mode, null)
            ?: return defaults(mode)
        return parse(saved).ifEmpty { defaults(mode) }
    }

    /** Lista z zestawu: „own” = własna (edytowalna), inaczej wbudowany zestaw z WordSets. */
    fun loadSet(ctx: Context, mode: String, setId: String): List<String> {
        if (setId == WordSets.ALL) return (load(ctx, mode) + WordSets.SETS.flatMap {
            if (mode == MODE_SENTENCES) it.sentences else it.words
        }).distinct().shuffled()
        val set = WordSets.get(setId) ?: return load(ctx, mode)
        return if (mode == MODE_SENTENCES) set.sentences else set.words
    }

    fun selectedSet(ctx: Context): String =
        ctx.getSharedPreferences("settings", Context.MODE_PRIVATE).getString("wordSet", WordSets.OWN) ?: WordSets.OWN

    fun setSelectedSet(ctx: Context, id: String) {
        ctx.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().putString("wordSet", id).apply()
    }

    fun setTitle(id: String) = if (id == WordSets.ALL) "losowo ze wszystkich" else WordSets.get(id)?.title ?: "Moja lista"

    fun save(ctx: Context, mode: String, items: List<String>) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(mode, items.joinToString("\n")).apply()
    }

    fun reset(ctx: Context, mode: String) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(mode).apply()
    }

    /** Jedna pozycja w linii; puste linie pomijane. */
    fun parse(text: String): List<String> =
        text.lines().map { it.trim() }.filter { it.isNotEmpty() }
}
