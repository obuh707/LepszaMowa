package pl.treningwymowy.app

import android.Manifest
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Tygodniowy test kontrolny: cztery krótkie próby zawsze w tej samej formie
 * (długie „aaa”, pa-ta-ka, czytanie stałego tekstu, 30 s mowy swobodnej) i jednostronicowy raport z porównaniem.
 */
class CheckupActivity : AppCompatActivity() {

    companion object {
        const val KEY = "CHECKUP"
        /** Stały tekst do czytania – ten sam co tydzień, żeby wyniki były porównywalne. */
        val TEXT = tr("Rano wyszedłem z domu i poszedłem na przystanek. Autobus spóźnił się kilka minut, więc rozmawiałem " +
            "z sąsiadką o pogodzie. Powiedziała, że w czwartek ma padać deszcz, a w sobotę znów zaświeci słońce. " +
            "W piekarni kupiłem świeży chleb, sześć bułek i ciasto z jabłkami. Wracając, zatrzymałem się przy parku, " +
            "gdzie dzieci grały w piłkę, a pies szczekał na gołębie.",
            "This morning I left the house and walked to the bus stop. The bus was a few minutes late, so I chatted " +
            "with my neighbour about the weather. She said it would rain on Thursday and the sun would come out again on Saturday. " +
            "At the bakery I bought fresh bread, six rolls and an apple cake. On the way back I stopped by the park, " +
            "where children were playing football and a dog was barking at the pigeons.")
        val TOPICS = byLang(listOf("Opowiedz, jak minął Ci ostatni tydzień.", "Opowiedz o swoim ulubionym posiłku i jak się go robi.",
            "Opowiedz o miejscu, które lubisz odwiedzać.", "Opowiedz, co zwykle robisz w niedzielę.",
            "Opowiedz o kimś z rodziny lub znajomych.", "Opowiedz o swoim hobby lub o tym, co lubisz robić."),
            listOf("Tell me how your last week went.", "Tell me about your favourite meal and how it is made.",
            "Tell me about a place you like to visit.", "Tell me what you usually do on Sundays.",
            "Tell me about someone in your family or a friend.", "Tell me about your hobby or something you like doing."))

        /** Miary raportu: klucz, nazwa, jednostka, czy więcej = lepiej (null – bez oceny). */
        class M(val key: String, val label: String, val unit: String, val higher: Boolean?)
        val METRICS = listOf(
            M("vowelDur", tr("Długie „aaa”", "Long “aaa”"), "s", true),
            M("vowelLoud", tr("Głośność „aaa”", "Loudness “aaa”"), "dB", true),
            M("tremorF0", tr("Drżenie tonu", "Pitch tremor"), "%", false),
            M("tremorAmp", tr("Drżenie głośności", "Loudness tremor"), "%", false),
            M("jitter", "Jitter", "%", false),
            M("shimmer", "Shimmer", "%", false),
            M("ddkRate", tr("Pa-ta-ka – tempo", "Pa-ta-ka – rate"), "syl/s", true),
            M("ddkCv", tr("Pa-ta-ka – nierówność", "Pa-ta-ka – unevenness"), "%", false),
            M("readAcc", tr("Czytanie – wyraźne słowa", "Reading – clear words"), "%", true),
            M("readRate", tr("Czytanie – tempo", "Reading – pace"), "syl/s", null),
            M("readLoud", tr("Czytanie – głośność", "Reading – loudness"), "dB", true),
            M("readFade", tr("Czytanie – słabnięcie", "Reading – fading"), "dB", false),
            M("freeLoud", tr("Mowa swobodna – głośność", "Free speech – loudness"), "dB", true),
            M("freePauses", tr("Mowa swobodna – przerwy/min", "Free speech – pauses/min"), "", null),
            M("freeRange", tr("Mowa swobodna – melodia", "Free speech – melody"), tr("półt.", "st"), true)
        )
    }

    private enum class Step(val title: String, val instruction: String) {
        VOWEL(tr("Długie „aaa”", "Long “aaa”"), tr("Weź głęboki oddech i mów „aaaa” jak najdłużej – równo, w wygodnej wysokości.", "Take a deep breath and say “aaah” as long as you can – steadily, at a comfortable pitch.")),
        DDK("Pa-ta-ka", tr("Powtarzaj „pa-ta-ka” jak najszybciej, ale równo i wyraźnie, przez 8 sekund.", "Repeat “pa-ta-ka” as fast as you can, but evenly and clearly, for 8 seconds.")),
        READ(tr("Czytanie", "Reading"), tr("Przeczytaj tekst na głos, zwykłym głosem i tempem. Na końcu naciśnij Stop.", "Read the text aloud in your normal voice and pace. Press Stop at the end.")),
        FREE(tr("Mowa swobodna", "Free speech"), tr("Mów przez 30 sekund na podany temat.", "Talk for 30 seconds on the given topic."))
    }

    private val handler = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var root: LinearLayout
    private lateinit var stepTitle: TextView
    private lateinit var stepInfo: TextView
    private lateinit var prompt: TextView
    private lateinit var timer: TextView
    private lateinit var meter: LiveMeterView
    private lateinit var status: TextView
    private lateinit var mainButton: Button
    private lateinit var skipButton: Button
    private var recorder: VoiceRecorder? = null
    private var stepIdx = -1
    private var recording = false
    private var speechStart = 0L
    private var recordStart = 0L
    private var token = 0
    private val values = LinkedHashMap<String, Double?>()
    private val topic: String get() = TOPICS[Calendar.getInstance().get(Calendar.WEEK_OF_YEAR) % TOPICS.size]

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun col(r: Int) = ContextCompat.getColor(this, r)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        title = tr("📋 Test tygodniowy", "📋 Weekly test")
        val scroll = ScrollView(this).apply { isFillViewport = true; setBackgroundColor(col(R.color.bg)) }
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(14), dp(18), dp(18)) }
        scroll.addView(root)
        setContentView(scroll)
        SystemBars.apply(this)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { stopRecording(); finish() }
        })
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1)
        showIntro()
    }

    private fun text(t: CharSequence, size: Float, c: Int = R.color.text, bold: Boolean = false, top: Int = 0, parent: LinearLayout = root) =
        TextView(this).apply {
            text = t; textSize = size; setTextColor(col(c))
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(top), 0, dp(4))
            parent.addView(this)
        }

    private fun button(t: String, primary: Boolean = false, onClick: () -> Unit) =
        (if (primary) Button(this, null, 0, R.style.PrimaryButton) else Button(this)).apply {
            text = t; textSize = 18f; isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)).apply { topMargin = dp(10) }
            setOnClickListener { onClick() }
            root.addView(this)
        }

    private fun history() = SpontaneousHistory.load(this).filter { it.task == KEY }

    // ------------------------------------------------------------------ wstęp

    private fun showIntro() {
        root.removeAllViews()
        text(tr("📋 Test tygodniowy", "📋 Weekly test"), 24f, R.color.accent, bold = true)
        text(tr("Cztery krótkie próby, zawsze w tej samej formie – razem ok. 3 minut. Raz w tygodniu, najlepiej o podobnej porze dnia " +
            "i w cichym miejscu. Dzięki temu łatwo zauważyć zmianę i pokazać wyniki logopedzie lub lekarzowi.",
            "Four short tasks, always in the same form – about 3 minutes in total. Once a week, ideally at a similar time of day " +
            "and in a quiet place. This makes it easy to notice change and show the results to your speech therapist or doctor."), 17f, top = 6)
        Step.values().forEachIndexed { i, s -> text("${i + 1}. ${s.title}", 18f, top = if (i == 0) 10 else 0) }
        val h = history()
        h.lastOrNull()?.let { last ->
            val days = ((System.currentTimeMillis() - last.time) / 86_400_000L).toInt()
            text(when {
                days == 0 -> tr("Ostatni test: dzisiaj.", "Last test: today.")
                days < 6 -> tr("Ostatni test: $days ${if (days == 1) "dzień" else "dni"} temu. Najlepiej co 7 dni.", "Last test: $days ${if (days == 1) "day" else "days"} ago. Every 7 days is best.")
                else -> tr("Ostatni test: $days dni temu – czas na kolejny.", "Last test: $days days ago – time for the next one.")
            }, 16f, if (days >= 6) R.color.accent else R.color.text_secondary, top = 10)
        }
        button(tr("▶  Zacznij test", "▶  Start the test"), primary = true) { ModelGate.ensure(this, { s -> if (s.isNotEmpty()) showStatus(s) }) { startStep(0) } }
        if (h.isNotEmpty()) button(tr("📄  Ostatni raport", "📄  Last report")) { showReport(METRICS.associate { m -> m.key to h.last().value(m.key) }, saved = true) }
        button(tr("‹  Wróć", "‹  Back")) { finish() }
    }

    private fun showStatus(s: String) { if (::status.isInitialized) status.text = s else text(s, 15f, R.color.text_secondary) }

    // ------------------------------------------------------------------ kroki

    private fun startStep(i: Int) {
        stepIdx = i
        val s = Step.values()[i]
        root.removeAllViews()
        text(tr("Krok ${i + 1} z ${Step.values().size}", "Step ${i + 1} of ${Step.values().size}"), 15f, R.color.text_secondary)
        stepTitle = text(s.title, 24f, R.color.accent, bold = true)
        stepInfo = text(s.instruction, 17f)
        prompt = text(when (s) {
            Step.VOWEL -> "aaaaaa…"
            Step.DDK -> "pa-ta-ka"
            Step.READ -> TEXT
            Step.FREE -> topic
        }, if (s == Step.READ) 20f else 28f, bold = s != Step.READ, top = 10)
        prompt.gravity = if (s == Step.READ) Gravity.START else Gravity.CENTER
        timer = text("", 30f, R.color.accent, bold = true).apply { gravity = Gravity.CENTER }
        meter = LiveMeterView(this)
        root.addView(FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(60))
            addView(meter, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        })
        status = text(tr("Naciśnij Start, gdy będziesz gotowy.", "Press Start when you are ready."), 16f, R.color.text_secondary, top = 6)
        mainButton = button("🎤  Start", primary = true) { if (recording) recorder?.stop() else record() }
        skipButton = button(tr("Pomiń ten krok", "Skip this step")) { stopRecording(); next() }
    }

    private fun record() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1); return
        }
        val s = Step.values()[stepIdx]
        val (endSilence, maxMs) = when (s) {
            Step.VOWEL -> 700 to 45_000
            Step.DDK -> 1_500 to 15_000
            Step.READ -> 6_000 to 120_000
            Step.FREE -> 31_000 to 30_000
        }
        val my = ++token
        val rec = VoiceRecorder(object : VoiceRecorder.Listener {
            override fun onLevel(level: Float) {}
            override fun onSpeechStart() { if (my == token) speechStart = System.currentTimeMillis() }
            override fun onFinished(result: VoiceRecorder.Result) {
                if (my != token) return
                handler.post { recorder = null; recording = false; onRecorded(s, result) }
            }
        }, endSilence, maxMs, 10_000, { _, db -> handler.post { if (my == token) meter.setLevel(db) } }, s == Step.VOWEL)
        if (!rec.start()) { status.text = tr("Nie udało się włączyć mikrofonu.", "Could not turn on the microphone."); return }
        recorder = rec
        recording = true
        speechStart = 0
        recordStart = System.currentTimeMillis()
        mainButton.text = "■  Stop"
        status.text = tr("🎤 Nagrywam…", "🎤 Recording…")
        status.setTextColor(col(R.color.accent))
        tick(my)
    }

    private fun tick(my: Int) {
        if (!recording || my != token) return
        val s = Step.values()[stepIdx]
        val since = if (speechStart > 0) (System.currentTimeMillis() - speechStart) / 1000.0 else 0.0
        when (s) {
            Step.VOWEL -> timer.text = if (speechStart > 0) "%.1f s".format(since) else ""
            Step.DDK -> {
                timer.text = if (speechStart > 0) "${(8 - since).coerceAtLeast(0.0).roundToInt()} s" else ""
                if (speechStart > 0 && since >= 8) recorder?.stop()
            }
            Step.FREE -> timer.text = "${(30 - (System.currentTimeMillis() - recordStart) / 1000).coerceAtLeast(0)} s"
            Step.READ -> {
                val t = ((System.currentTimeMillis() - recordStart) / 1000).toInt()
                timer.text = "%d:%02d".format(t / 60, t % 60)
            }
        }
        handler.postDelayed({ tick(my) }, 100)
    }

    private fun stopRecording() {
        token++
        recorder?.cancel()
        recorder = null
        recording = false
    }

    private fun onRecorded(s: Step, r: VoiceRecorder.Result) {
        timer.text = ""
        if (r.error != null || !r.speechDetected) {
            mainButton.text = "🎤  Start"
            status.setTextColor(col(R.color.warn))
            status.text = tr("Nie usłyszałem głosu – spróbuj jeszcze raz (bliżej telefonu).", "I did not hear your voice – try again (closer to the phone).")
            return
        }
        mainButton.isEnabled = false
        skipButton.isEnabled = false
        status.setTextColor(col(R.color.text_secondary))
        status.text = tr("⏳ Analizuję…", "⏳ Analysing…")
        worker.execute {
            val res = runCatching { analyze(s, r) }.getOrElse { runCatching { CrashLog.save(this, "test: ${s.name}", it) }; null }
            handler.post {
                mainButton.isEnabled = true
                skipButton.isEnabled = true
                if (res == null) {
                    mainButton.text = "🎤  Start"
                    status.setTextColor(col(R.color.warn))
                    status.text = tr("Nie udało się przeanalizować – spróbuj jeszcze raz.", "Could not analyse – try again.")
                    return@post
                }
                values.putAll(res.first)
                status.setTextColor(col(R.color.good))
                status.text = "✓ ${res.second}"
                mainButton.text = if (stepIdx < Step.values().size - 1) tr("Dalej  ›", "Next  ›") else tr("📋  Pokaż raport", "📋  Show report")
                mainButton.setOnClickListener { next() }
            }
        }
    }

    private fun next() {
        if (stepIdx < Step.values().size - 1) startStep(stepIdx + 1)
        else {
            if (values.values.any { it != null })
                runCatching { SpontaneousHistory.appendGeneric(this, KEY, values, tr("test tygodniowy", "weekly test")) }
            showReport(values, saved = false)
        }
    }

    private fun words(h: VoskEngine.Hypothesis) = h.words.indices.mapNotNull { i ->
        val st = h.starts.getOrNull(i) ?: return@mapNotNull null
        val en = h.ends.getOrNull(i) ?: return@mapNotNull null
        SpeechMetrics.Word(h.words[i], st, en, h.wordConfidences.getOrNull(i))
    }

    /** Zwraca (wartości, krótkie podsumowanie kroku). */
    private fun analyze(s: Step, r: VoiceRecorder.Result): Pair<Map<String, Double?>, String>? {
        val raw = SpeechMetrics.rawFromNormalized(r.pcm, r.gain)
        return when (s) {
            Step.VOWEL -> {
                val v = VoiceAnalysis.sustainedVowel(raw) ?: return null
                val t = runCatching { VoiceAnalysis.tremor(raw) }.getOrNull()
                mapOf("vowelDur" to v.durationSec, "vowelLoud" to v.meanDb, "tremorF0" to t?.f0ModPct,
                    "tremorAmp" to t?.ampModPct, "jitter" to t?.jitterPct, "shimmer" to t?.shimmerPct, "pitch" to t?.meanHz) to
                    "%.1f s".format(v.durationSec)
            }
            Step.DDK -> {
                val d = VoiceAnalysis.ddk(raw) ?: return null
                mapOf("ddkRate" to d.rate, "ddkCv" to d.regularityCv) to tr("%.1f sylaby/s", "%.1f syllables/s").format(d.rate)
            }
            Step.READ -> {
                val h = VoskEngine.recognizeFree(r.pcm)
                val ev = SentenceMatcher.evaluate(TEXT, h.words, h.wordConfidences)
                val m = SpeechMetrics.compute(raw, words(h))
                mapOf("readAcc" to ev.score * 100.0, "readRate" to m.speechRate, "readLoud" to m.loudnessDb, "readFade" to m.fadeDb) to
                    tr("wyraźne słowa: ${(ev.score * 100).roundToInt()}%", "clear words: ${(ev.score * 100).roundToInt()}%")
            }
            Step.FREE -> {
                val h = VoskEngine.recognizeFree(r.pcm)
                val m = SpeechMetrics.compute(raw, words(h))
                mapOf("freeLoud" to m.loudnessDb, "freePauses" to m.pausesPerMinute, "freeRange" to m.pitchRangeSt) to
                    tr("${m.wordCount} słów", "${m.wordCount} words")
            }
        }
    }

    // ------------------------------------------------------------------ raport

    private fun fmt(v: Double?, unit: String) = v?.let { (if (abs(it) >= 10) "%.0f" else "%.1f").format(it) + if (unit.isNotEmpty()) " $unit" else "" } ?: "—"

    /** Strzałka i kolor zmiany względem poprzedniego testu. */
    private fun change(m: M, now: Double?, prev: Double?): Pair<String, Int> {
        if (now == null || prev == null) return "" to R.color.text_secondary
        val d = now - prev
        val small = when (m.unit) { "dB" -> 2.0; "%" -> if (m.key == "readAcc") 5.0 else maxOf(0.3, abs(prev) * 0.15); "s" -> 1.5; else -> abs(prev) * 0.1 }
        if (abs(d) < small) return "≈" to R.color.text_secondary
        val better = m.higher?.let { if (it) d > 0 else d < 0 }
        return (if (d > 0) "↑" else "↓") to when (better) { true -> R.color.good; false -> R.color.bad; null -> R.color.text }
    }

    private fun showReport(now: Map<String, Double?>, saved: Boolean) {
        root.removeAllViews()
        val h = history()
        val prev = if (saved) h.dropLast(1).lastOrNull() else h.dropLast(1).lastOrNull()
        val first = h.firstOrNull()?.takeIf { h.size >= 3 }
        text(tr("📋 Raport – test tygodniowy", "📋 Report – weekly test"), 22f, R.color.accent, bold = true)
        text(SimpleDateFormat("d MMMM yyyy", Lang.locale).format(Date(h.lastOrNull()?.time ?: System.currentTimeMillis())) +
            tr("  •  test nr ${h.size}", "  •  test no. ${h.size}"), 15f, R.color.text_secondary)
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        root.addView(header)
        fun cell(parent: LinearLayout, t: String, w: Float, c: Int = R.color.text, bold: Boolean = false, size: Float = 15f) =
            parent.addView(TextView(this).apply {
                text = t; textSize = size; setTextColor(col(c)); if (bold) setTypeface(typeface, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w)
            })
        cell(header, tr("Miara", "Measure"), 2.3f, R.color.text_secondary, true, 13f)
        cell(header, tr("Teraz", "Now"), 1.2f, R.color.text_secondary, true, 13f)
        cell(header, "Poprz.", 1.2f, R.color.text_secondary, true, 13f)
        if (first != null) cell(header, tr("Pierwszy", "First"), 1.2f, R.color.text_secondary, true, 13f)
        for (m in METRICS) {
            val v = now[m.key]
            if (v == null && prev?.value(m.key) == null) continue
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(6), 0, dp(6))
            }
            val (arrow, c) = change(m, v, prev?.value(m.key))
            cell(row, m.label, 2.3f)
            cell(row, fmt(v, m.unit) + if (arrow.isNotEmpty()) " $arrow" else "", 1.2f, c, true)
            cell(row, fmt(prev?.value(m.key), m.unit), 1.2f, R.color.text_secondary)
            if (first != null) cell(row, fmt(first.value(m.key), m.unit), 1.2f, R.color.text_secondary)
            root.addView(row)
        }
        text(tr("↑/↓ zielone – zmiana na lepsze, czerwone – na gorsze, ≈ – bez wyraźnej zmiany. Pojedynczy wynik może się wahać " +
            "(zmęczenie, pora dnia, hałas) – ważny jest kierunek z kilku tygodni. Pomiar orientacyjny, nie jest badaniem medycznym.",
            "↑/↓ green – a change for the better, red – for the worse, ≈ – no clear change. A single result can vary " +
            "(tiredness, time of day, noise) – what matters is the trend over several weeks. An approximate measurement, not a medical examination."),
            13f, R.color.text_secondary, top = 10)
        button(tr("📄  Zapisz raport PDF i udostępnij", "📄  Save PDF report and share"), primary = true) { exportPdf(now) }
        button(tr("📈  Wykresy w „Postępach”", "📈  Charts in “Progress”")) {
            startActivity(Intent(this, ProgressActivity::class.java).putExtra(ProgressActivity.EXTRA_EXERCISE, KEY))
        }
        button(tr("Zamknij", "Close")) { finish() }
    }

    // ------------------------------------------------------------------ PDF

    private fun exportPdf(now: Map<String, Double?>) {
        val h = history()
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val c = page.canvas
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 11f; color = 0xFF17302B.toInt() }
        val bold = Paint(p).apply { typeface = Typeface.DEFAULT_BOLD }
        val grey = Paint(p).apply { color = 0xFF5B6F6A.toInt(); textSize = 9f }
        val accent = Paint(bold).apply { color = 0xFF0F6E56.toInt(); textSize = 18f }
        var y = 50f
        c.drawText("${Lang.appName} – " + tr("raport z testu tygodniowego", "weekly test report"), 40f, y, accent); y += 20
        c.drawText(SimpleDateFormat("d MMMM yyyy, HH:mm", Lang.locale).format(Date()) + tr("   •   liczba testów: ${h.size}", "   •   number of tests: ${h.size}"), 40f, y, grey); y += 26
        val cols = floatArrayOf(40f, 230f, 310f, 390f, 470f)
        listOf(tr("Miara", "Measure"), tr("Teraz", "Now"), tr("Poprzedni", "Previous"), tr("Pierwszy", "First"), tr("Zmiana", "Change")).forEachIndexed { i, t -> c.drawText(t, cols[i], y, bold) }
        y += 6; c.drawLine(40f, y, 555f, y, grey); y += 14
        val prev = h.dropLast(1).lastOrNull()
        val first = h.firstOrNull()
        for (m in METRICS) {
            val v = now[m.key]
            if (v == null && prev?.value(m.key) == null) continue
            val (arrow, cr) = change(m, v, prev?.value(m.key))
            c.drawText(m.label, cols[0], y, p)
            c.drawText(fmt(v, m.unit), cols[1], y, bold)
            c.drawText(fmt(prev?.value(m.key), m.unit), cols[2], y, p)
            c.drawText(fmt(first?.value(m.key), m.unit), cols[3], y, p)
            c.drawText(when (cr) { R.color.good -> tr("$arrow lepiej", "$arrow better"); R.color.bad -> tr("$arrow gorzej", "$arrow worse"); else -> arrow }, cols[4], y,
                Paint(p).apply { color = when (cr) { R.color.good -> 0xFF2E7D32.toInt(); R.color.bad -> 0xFFB4583A.toInt(); else -> 0xFF5B6F6A.toInt() } })
            y += 17
        }
        // małe wykresy trendu z kolejnych testów
        y += 14
        c.drawText(tr("Trend z kolejnych testów", "Trend across tests"), 40f, y, bold); y += 12
        val trend = listOf("vowelDur", "ddkRate", "readAcc", "readLoud", "tremorF0", "freeLoud")
        val w = 160f; val hh = 70f
        trend.forEachIndexed { i, key ->
            val m = METRICS.first { it.key == key }
            val x0 = 40f + (i % 3) * (w + 17.5f)
            val y0 = y + (i / 3) * (hh + 34f)
            val series = h.mapNotNull { it.value(key) }
            c.drawText("${m.label} (${m.unit})", x0, y0 + 10, grey)
            val box = Paint(grey).apply { style = Paint.Style.STROKE; strokeWidth = 0.5f }
            c.drawRect(x0, y0 + 14, x0 + w, y0 + 14 + hh, box)
            if (series.size >= 2) {
                val lo = series.min(); val hi = series.max().let { if (it - lo < 1e-6) lo + 1 else it }
                val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0F6E56.toInt(); strokeWidth = 1.6f }
                val pts = series.mapIndexed { k, v ->
                    (x0 + 6 + k * (w - 12) / (series.size - 1)) to (y0 + 14 + hh - 6 - ((v - lo) / (hi - lo) * (hh - 12)).toFloat())
                }
                pts.zipWithNext { a, b -> c.drawLine(a.first, a.second, b.first, b.second, line) }
                pts.forEach { (px, py) -> c.drawCircle(px, py, 2f, line) }
                c.drawText(fmt(series.last(), ""), x0 + w - 30, y0 + 26, grey)
            } else c.drawText(tr("za mało testów", "not enough tests"), x0 + 40, y0 + 14 + hh / 2, grey)
        }
        y += 2 * (hh + 34f) + 10
        c.drawText(tr("Stały tekst do czytania i ta sama kolejność prób co tydzień. Wyniki orientacyjne (mikrofon telefonu) – nie są", "The same reading text and order of tasks every week. Approximate results (phone microphone) – not a"), 40f, y, grey); y += 12
        c.drawText(tr("badaniem medycznym. Pojedynczy wynik może się wahać; ważny jest kierunek zmian z kilku tygodni.", "medical examination. A single result can vary; what matters is the trend over several weeks."), 40f, y, grey)
        doc.finishPage(page)
        val name = tr("raport_", "report_") + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) + ".pdf"
        val uri: Uri? = try {
            val cv = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/${Lang.recordingsFolder}")
            }
            contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv)?.also { u ->
                contentResolver.openOutputStream(u)?.use { doc.writeTo(it) }
            }
        } catch (e: Exception) { null } finally { doc.close() }
        if (uri == null) {
            android.widget.Toast.makeText(this, tr("Nie udało się zapisać PDF.", "Could not save the PDF."), android.widget.Toast.LENGTH_LONG).show()
            return
        }
        android.widget.Toast.makeText(this, tr("Zapisano w Pobranych/${Lang.recordingsFolder}: $name", "Saved in Downloads/${Lang.recordingsFolder}: $name"), android.widget.Toast.LENGTH_LONG).show()
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${Lang.appName} – " + tr("raport z testu tygodniowego", "weekly test report"))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }, tr("Udostępnij raport", "Share report")))
    }

    override fun onPause() {
        super.onPause()
        if (recording) { stopRecording(); if (stepIdx >= 0) startStep(stepIdx) }
    }

    override fun onDestroy() {
        stopRecording()
        worker.shutdown()
        super.onDestroy()
    }
}
