package pl.treningwymowy.app

import pl.treningwymowy.app.SpontaneousHistory.Metric

/** Wszystkie rodzaje ćwiczeń zapisywane w historii – z miarami do wykresów postępów. */
object ExerciseRegistry {

    class Info(val key: String, val title: String, val icon: String, val metrics: List<Metric>)

    private val SPEECH = SpontaneousHistory.METRICS.filter { it.key != "score" }

    val ALL: List<Info> = listOf(
        Info("WORDS", tr("Słowa", "Words"), "🔤", listOf(
            Metric("firstTry", tr("Za 1. razem", "First time"), "%", true), Metric("passed", tr("Zaliczone", "Passed"), "%", true))),
        Info("SENTENCES", tr("Zdania", "Sentences"), "📝", listOf(
            Metric("firstTry", tr("Za 1. razem", "First time"), "%", true), Metric("passed", tr("Zaliczone", "Passed"), "%", true))),
        Info("TWISTERS", tr("Łamańce językowe", "Tongue twisters"), "👅", listOf(
            Metric("firstTry", tr("Za 1. razem", "First time"), "%", true), Metric("passed", tr("Zaliczone", "Passed"), "%", true))),
        Info("STRESS", tr("Akcent w zdaniu", "Sentence stress"), "❗", listOf(
            Metric("firstTry", tr("Za 1. razem", "First time"), "%", true), Metric("passed", tr("Zaliczone", "Passed"), "%", true))),
    ) + SpontaneousContent.Task.values().map { t ->
        Info(t.name, t.title, t.icon, listOf(Metric("score", scoreLabel(t), "", true)) + SPEECH)
    } + listOf(
        Info("VOWEL", tr("Długie „aaaa”", "Long “aaah”"), "🅰", listOf(
            Metric("duration", tr("Czas", "Time"), "s", true), Metric("loudness", tr("Głośność", "Loudness"), "dB", true),
            Metric("loudnessSd", tr("Wahania głośności", "Loudness variation"), "dB", false), Metric("drop", tr("Słabnięcie", "Fading"), "dB", false),
            Metric("pitchSd", tr("Wahania tonu", "Pitch variation"), tr("półt.", "st"), false), Metric("tremorF0", tr("Drżenie tonu", "Pitch tremor"), "%", false),
            Metric("tremorAmp", tr("Drżenie głośności", "Loudness tremor"), "%", false))),
        Info(CheckupActivity.KEY, tr("Test tygodniowy", "Weekly test"), "📋", CheckupActivity.METRICS.map { Metric(it.key, it.label, it.unit, it.higher) }),
        Info("TREMOR", tr("Drżenie głosu", "Voice tremor"), "〰", listOf(
            Metric("tremorF0", tr("Drżenie tonu", "Pitch tremor"), "%", false), Metric("tremorAmp", tr("Drżenie głośności", "Loudness tremor"), "%", false),
            Metric("tremorHz", tr("Rytm drżenia", "Tremor rate"), "Hz", null), Metric("jitter", "Jitter", "%", false),
            Metric("shimmer", "Shimmer", "%", false), Metric("pitch", tr("Wysokość głosu", "Voice pitch"), "Hz", null))),
        Info("FATIGUE", tr("Test zmęczenia głosu", "Voice fatigue test"), "🔋", listOf(
            Metric("drop", tr("Spadek głośności", "Loudness drop"), "dB", false), Metric("pitchChange", tr("Zmiana wysokości", "Pitch change"), tr("półt.", "st"), null),
            Metric("count", tr("Doliczono do", "Counted to"), "", true))),
        Info("NOISE", tr("Mówienie w hałasie", "Speaking in noise"), "🔊", listOf(
            Metric("inZone", tr("W strefie", "In zone"), "%", true), Metric("snr", tr("Przewaga nad szumem", "Above noise"), "dB", true),
            Metric("loudness", tr("Głośność", "Loudness"), "dB", true))),
        Info("WALK", tr("Mówienie w ruchu", "Speaking while walking"), "🚶", listOf(
            Metric("loudDiff", tr("Zmiana głośności w ruchu", "Loudness change when moving"), "dB", true), Metric("rateDiff", tr("Zmiana tempa w ruchu", "Pace change when moving"), "%", null),
            Metric("clarityWalk", tr("Wyraźność w ruchu", "Clarity when moving"), "%", true))),
        Info("MELODIC", tr("Mowa śpiewana", "Melodic speech"), "🎶", listOf(
            Metric("match", tr("Zgodność melodii", "Melody match"), "%", true), Metric("step", tr("Różnica dźwięków", "Note difference"), tr("półt.", "st"), true))),
        Info("PACING", tr("Tablica tempa", "Pacing board"), "🟦", listOf(
            Metric("accuracy", tr("Wyraźne słowa", "Clear words"), "%", true), Metric("tapCv", tr("Nierówność tempa", "Pace unevenness"), "%", false),
            Metric("rate", tr("Tempo", "Pace"), "syl/s", null))),
        Info("COUNT", tr("Liczenie na oddechu", "Counting on one breath"), "🔢", listOf(
            Metric("count", tr("Doliczono do", "Counted to"), "", true), Metric("fade", tr("Słabnięcie głosu", "Voice fading"), "dB", false),
            Metric("loudness", tr("Głośność", "Loudness"), "dB", true))),
        Info("ZONE", tr("Zielona strefa", "Green zone"), "🟩", listOf(
            Metric("inZone", tr("W strefie", "In zone"), "%", true), Metric("below", tr("Za cicho", "Too quiet"), "%", false),
            Metric("loudness", tr("Głośność", "Loudness"), "dB", true))),
        Info("GLIDE", tr("Zjeżdżalnia tonu", "Pitch slide"), "🎢", listOf(Metric("range", tr("Rozpiętość", "Range"), tr("półtony", "semitones"), true))),
        Info("INTONATION", tr("Pytanie/stwierdzenie", "Question/statement"), "❓", listOf(
            Metric("correct", tr("Trafność", "Accuracy"), "%", true), Metric("change", tr("Zmiana tonu na końcu", "Pitch change at the end"), tr("półt.", "st"), null))),
        Info("DDK", "Pa-ta-ka", "🥁", listOf(
            Metric("rate", tr("Sylaby na sekundę", "Syllables per second"), "syl/s", true), Metric("regularity", tr("Nierówność", "Unevenness"), "%", false),
            Metric("drop", tr("Słabnięcie", "Fading"), "dB", false))),
        Info("RHYTHM", tr("Mówienie w rytm", "Speaking to a beat"), "🎼", listOf(
            Metric("deviation", tr("Odchylenie od rytmu", "Off-beat"), "%", false), Metric("accuracy", tr("Wyraźne słowa", "Clear words"), "%", true),
            Metric("fadeChange", tr("Zmiana tempa bez rytmu", "Pace change without beat"), "%", null), Metric("freeRate", tr("Tempo bez rytmu", "Pace without beat"), "syl/s", null))),
        Info("SCENE", tr("Scenki", "Role-plays"), "🎭", SPEECH),
        Info("BREATH_WORDS", tr("Słowa na jednym oddechu", "Words on one breath"), "🌬", listOf(
            Metric("count", tr("Liczba słów", "Number of words"), "", true), Metric("duration", tr("Czas wydechu", "Exhale time"), "s", true))),
        Info("EXHALE", tr("Długi wydech", "Long exhale"), "🕯", listOf(
            Metric("duration", tr("Czas", "Time"), "s", true), Metric("loudnessSd", tr("Nierówność", "Unevenness"), "dB", false),
            Metric("drop", tr("Słabnięcie", "Fading"), "dB", false))),
        Info("PUFFS", tr("Migający płomień", "Flickering flame"), "🔥", listOf(
            Metric("puffs", tr("Liczba wydechów", "Number of puffs"), "", true), Metric("rate", tr("Na sekundę", "Per second"), "", true))),
        Info("RELAX", tr("Rozluźnienie", "Relaxation"), "🧘", listOf(Metric("minutes", tr("Czas", "Time"), "min", true))),
        Info("LOGOTOMY", tr("Sylaby (logotomy)", "Syllables (nonsense)"), "🔡", listOf(
            Metric("match", tr("Zgodność liczby sylab", "Syllable count match"), "%", true), Metric("regularity", tr("Nierówność rytmu", "Rhythm unevenness"), "%", false),
            Metric("drop", tr("Słabnięcie", "Fading"), "dB", false))),
        Info("SINGSONG", tr("Liczenie śpiewnie", "Sing-song counting"), "🎵", listOf(
            Metric("after", tr("Melodia po śpiewaniu", "Melody after singing"), tr("półt.", "st"), true), Metric("gain", tr("Zysk melodii", "Melody gain"), tr("półt.", "st"), true),
            Metric("sing", tr("Melodia śpiewnie", "Sung melody"), tr("półt.", "st"), true))),
        Info("MEANING", tr("Słowo brzmi jak znaczenie", "Word sounds like its meaning"), "🔉", listOf(Metric("match", tr("Trafione", "Hits"), "%", true))),
        Info("EMOTION", tr("Jedno zdanie – różne emocje", "One sentence – different emotions"), "🎭", listOf(
            Metric("pitchSpread", tr("Różnica tonu", "Pitch difference"), tr("półt.", "st"), true), Metric("loudSpread", tr("Różnica głośności", "Loudness difference"), "dB", true),
            Metric("range", tr("Melodia", "Melody"), tr("półt.", "st"), true))),
        Info("LONG_READ", tr("Dłuższy tekst", "Longer text"), "📄", listOf(
            Metric("accuracy", tr("Poprawne słowa", "Correct words"), "%", true)) + SPEECH)
    )

    fun get(key: String) = ALL.firstOrNull { it.key == key }

    fun scoreLabel(t: SpontaneousContent.Task) = when (t) {
        SpontaneousContent.Task.STORY3, SpontaneousContent.Task.RETELL -> tr("Słowa kluczowe %", "Key words %")
        SpontaneousContent.Task.CATEGORY -> tr("Liczba słów", "Number of words")
        SpontaneousContent.Task.PICTURE -> tr("Różne słowa", "Different words")
        SpontaneousContent.Task.QUESTION -> tr("Długość (słowa)", "Length (words)")
        SpontaneousContent.Task.STRUCTURE, SpontaneousContent.Task.SELL, SpontaneousContent.Task.SPINE -> tr("Kroki planu %", "Plan steps %")
        SpontaneousContent.Task.BREVITY -> tr("Trafność długości %", "Length accuracy %")
        SpontaneousContent.Task.YES_AND -> tr("„Tak, i…” %", "“Yes, and…” %")
        SpontaneousContent.Task.SUMMARY -> tr("Najważniejsze informacje %", "Key information %")
        SpontaneousContent.Task.WRONG_NAME -> tr("Nazwane przedmioty", "Objects named")
        SpontaneousContent.Task.CALM_REPLY -> tr("Spokojna odpowiedź %", "Calm reply %")
        SpontaneousContent.Task.HUMOR -> tr("Kroki planu %", "Plan steps %")
        SpontaneousContent.Task.OPENING -> tr("Mocny początek %", "Strong opening %")
        SpontaneousContent.Task.SENSES -> tr("Zmysły %", "Senses %")
        SpontaneousContent.Task.SMALL_TALK -> tr("Pogawędka %", "Small talk %")
        SpontaneousContent.Task.OPEN_QUESTION -> tr("Pytanie otwarte %", "Open question %")
        SpontaneousContent.Task.PUNCHLINE -> tr("Pauza i puenta %", "Pause and punchline %")
        SpontaneousContent.Task.LETTER -> tr("Słowa na literę", "Words with the letter")
        SpontaneousContent.Task.SPAN -> tr("Najdłuższe zdanie (słowa)", "Longest sentence (words)")
        SpontaneousContent.Task.AUTOMATIC -> tr("Poprawnie %", "Correct %")
        SpontaneousContent.Task.INTRODUCE -> tr("Przedstawienie się %", "Introduction %")
        SpontaneousContent.Task.RALLY -> tr("Odbita piłeczka %", "Ball returned %")
        SpontaneousContent.Task.PARAPHRASE -> tr("Parafraza i pytanie %", "Paraphrase and question %")
        SpontaneousContent.Task.I_MESSAGE -> tr("Spokojna prośba %", "Calm request %")
        SpontaneousContent.Task.BREATH -> tr("Oddech przed odpowiedzią %", "Breath before answering %")
        SpontaneousContent.Task.WORD_INJECT -> tr("Wplecione słowa %", "Words woven in %")
        SpontaneousContent.Task.STORY_START -> tr("Długość (słowa)", "Length (words)")
        SpontaneousContent.Task.MORAL -> tr("Kroki planu %", "Plan steps %")
        SpontaneousContent.Task.SIMILAR -> tr("Podobieństwa %", "Similarities %")
        SpontaneousContent.Task.FLOW -> tr("Płynność %", "Fluency %")
        SpontaneousContent.Task.EXPLAIN -> tr("Jasne wyjaśnienie %", "Clear explanation %")
        SpontaneousContent.Task.COMPLIMENT -> tr("Przyjęty komplement %", "Compliment accepted %")
        SpontaneousContent.Task.PRAISE -> tr("Konkretna pochwała %", "Specific praise %")
    }

    /** Miary mowy spontanicznej jako mapa – do zapisu ćwiczeń, które je liczą (scenki, czytanie). */
    fun speechValues(m: SpeechMetrics.Result): Map<String, Double?> = VoiceExerciseAnalyzer.speechValues(m)
}
