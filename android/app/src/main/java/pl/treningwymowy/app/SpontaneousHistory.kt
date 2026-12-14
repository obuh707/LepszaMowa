package pl.treningwymowy.app

import android.content.Context
import org.json.JSONObject
import java.io.File

/** Historia sesji mowy spontanicznej – jedna linia JSON na wypowiedź (plik w pamięci aplikacji). */
object SpontaneousHistory {

    private const val FILE = "spontaneous_history.jsonl"

    class Entry(val json: JSONObject) {
        val time: Long get() = json.optLong("time")
        val task: String get() = json.optString("task")
        fun value(key: String): Double? =
            if (json.has(key) && !json.isNull(key)) json.optDouble(key).takeIf { !it.isNaN() } else null
    }

    /** Miary dostępne na wykresie: klucz, nazwa, jednostka, czy „więcej = lepiej” (null = zależy). */
    class Metric(val key: String, val label: String, val unit: String, val higherBetter: Boolean?)

    val METRICS = listOf(
        Metric("loudness", "Głośność", "dB", true),
        Metric("fade", "Słabnięcie głosu", "dB", false),
        Metric("rate", "Tempo", "syl/s", null),
        Metric("pausesPerMin", "Przerwy", "na min", false),
        Metric("pitchRange", "Melodia", "półtony", true),
        Metric("clarity", "Zrozumiałość", "%", true),
        Metric("score", "Wynik zadania", "", true),
        Metric("syntax", "Składnia (AI)", "/5", true),
        Metric("sense", "Sens i spójność (AI)", "/5", true),
        Metric("onTopic", "Zgodność z zadaniem (AI)", "/5", true)
    )

    /** Wywoływane po każdym nowym wpisie (klucz ćwiczenia) – np. plan dnia „po kolei” na Androidzie. */
    @Volatile var onSaved: ((String) -> Unit)? = null

    /** Zapis wypowiedzi; zwraca czas wpisu (do późniejszego dopisania ocen AI – [amend]). */
    fun append(ctx: Context, task: SpontaneousContent.Task, m: SpeechMetrics.Result, score: Double?, detail: String): Long {
        val time = System.currentTimeMillis()
        val o = JSONObject().apply {
            put("time", time)
            put("task", task.name)
            put("duration", m.durationSec)
            put("words", m.wordCount)
            put("rate", m.speechRate)
            put("articulation", m.articulationRate)
            put("pausesPerMin", m.pausesPerMinute)
            put("longPauses", m.longPauseCount)
            m.loudnessDb?.let { put("loudness", it) }
            m.fadeDb?.let { put("fade", it) }
            m.phraseEndDropDb?.let { put("phraseDrop", it) }
            m.pitchRangeSt?.let { put("pitchRange", it) }
            m.clarityPct?.let { put("clarity", it) }
            put("fillers", m.fillerCount)
            score?.let { put("score", it) }
            put("detail", detail)
        }
        File(ctx.filesDir, FILE).appendText(o.toString() + "\n")
        runCatching { onSaved?.invoke(task.name) }
        return time
    }

    /** Dopisuje wartości do istniejącego wpisu (np. oceny AI, które przychodzą po zapisie wypowiedzi). */
    @Synchronized
    fun amend(ctx: Context, time: Long, task: String, values: Map<String, Double?>) {
        val f = File(ctx.filesDir, FILE)
        if (!f.exists()) return
        var changed = false
        val lines = f.readLines().map { line ->
            val o = runCatching { JSONObject(line) }.getOrNull() ?: return@map line
            if (changed || o.optLong("time") != time || o.optString("task") != task) return@map line
            for ((k, v) in values) if (v != null && !v.isNaN()) o.put(k, v)
            changed = true
            o.toString()
        }
        if (changed) f.writeText(lines.joinToString("\n", postfix = "\n"))
    }

    /** Zapis dowolnego ćwiczenia: klucz z ExerciseRegistry i wartości miar. */
    fun appendGeneric(ctx: Context, key: String, values: Map<String, Double?>, detail: String = "") {
        val o = JSONObject().apply {
            put("time", System.currentTimeMillis())
            put("task", key)
            for ((k, v) in values) if (v != null && !v.isNaN()) put(k, v)
            put("detail", detail)
        }
        File(ctx.filesDir, FILE).appendText(o.toString() + "\n")
        runCatching { onSaved?.invoke(key) }
    }

    /** Dni (początek doby, ms) z co najmniej jednym ćwiczeniem. */
    fun activeDays(ctx: Context): Set<Long> = load(ctx).map { dayStart(it.time) }.toSet()

    fun dayStart(time: Long): Long {
        val c = java.util.Calendar.getInstance()
        c.timeInMillis = time
        c.set(java.util.Calendar.HOUR_OF_DAY, 0); c.set(java.util.Calendar.MINUTE, 0)
        c.set(java.util.Calendar.SECOND, 0); c.set(java.util.Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    /** Liczba kolejnych dni z ćwiczeniami, kończąc na dziś (albo wczoraj, jeśli dziś jeszcze nie było). */
    fun streak(ctx: Context): Int {
        val days = activeDays(ctx)
        val c = java.util.Calendar.getInstance()
        var day = dayStart(c.timeInMillis)
        if (day !in days) { c.add(java.util.Calendar.DAY_OF_YEAR, -1); day = dayStart(c.timeInMillis) }
        var n = 0
        while (day in days) {
            n++
            c.add(java.util.Calendar.DAY_OF_YEAR, -1)
            day = dayStart(c.timeInMillis)
        }
        return n
    }

    /** Skład planu dnia: klucz ćwiczenia i ile razy dziennie (zgodnie z DailyPlanActivity). */
    val PLAN = listOf("RELAX" to 1, "VOWEL" to 3, "DDK" to 1, "ZONE" to 1, "SENTENCES" to 1, "QUESTION" to 1)

    /** Ile pozycji planu dnia wykonano dziś (wykonane, wszystkie). */
    fun planProgress(ctx: Context): Pair<Int, Int> {
        val today = dayStart(System.currentTimeMillis())
        val todays = load(ctx).filter { dayStart(it.time) == today }
        val done = PLAN.count { (key, times) -> todays.count { it.task == key } >= times }
        return done to PLAN.size
    }

    fun load(ctx: Context): List<Entry> {
        val f = File(ctx.filesDir, FILE)
        if (!f.exists()) return emptyList()
        return f.readLines().mapNotNull { line ->
            runCatching { Entry(JSONObject(line)) }.getOrNull()
        }
    }

    fun clear(ctx: Context) {
        File(ctx.filesDir, FILE).delete()
    }
}
