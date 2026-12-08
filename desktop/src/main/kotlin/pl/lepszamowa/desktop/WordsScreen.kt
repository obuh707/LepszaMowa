package pl.lepszamowa.desktop

import pl.treningwymowy.app.ExerciseLists
import pl.treningwymowy.app.SentenceMatcher
import pl.treningwymowy.app.SentenceMatcher.WordStatus
import pl.treningwymowy.app.SpontaneousHistory
import pl.treningwymowy.app.VoskEngine
import pl.treningwymowy.app.WordMatcher
import pl.treningwymowy.app.WordMatcher.Verdict
import pl.treningwymowy.app.WordSets
import java.awt.BorderLayout
import java.awt.Component
import java.awt.Dimension
import javax.swing.BorderFactory
import javax.swing.ButtonGroup
import javax.swing.JCheckBox
import javax.swing.JComboBox
import javax.swing.JLabel
import javax.swing.JOptionPane
import javax.swing.JPanel
import javax.swing.JRadioButton
import javax.swing.JScrollPane
import javax.swing.JTextArea
import javax.swing.SwingConstants
import javax.swing.Timer
import kotlin.math.roundToInt

/** Czytanie słów i zdań na głos z oceną wymowy (jak na telefonie). */
/**
 * [preset] – gotowa lista (np. łamańce językowe) czytana jak zdania; [historyKey] – pod jakim kluczem zapisać wynik.
 */
class WordsScreen(
    private val win: MainWindow,
    private val preset: Pair<String, List<String>>? = null,
    private val historyKey: String? = null
) : JPanel(BorderLayout()), Screen {
    override val component: Component get() = this

    private class Item(val text: String) { var firstTry = false; var passed = false; var heard: String? = null; var html: String? = null }

    private val prefs = App.getSharedPreferences("desktop", 0)
    private val body = JPanel(BorderLayout()).apply { background = Palette.bg }

    // ustawienia
    private val modeWords = JRadioButton("Słowa").apply { font = Fonts.plain(17); isOpaque = false }
    private val modeSentences = JRadioButton("Zdania").apply { font = Fonts.plain(17); isOpaque = false }
    private val setIds = listOf(WordSets.OWN) + WordSets.SETS.map { it.id }
    private val setBox = JComboBox((listOf("Moja lista") + WordSets.SETS.map { "${it.title} – ${it.hint}" }).toTypedArray()).apply { font = Fonts.plain(16) }
    private val lenBox = JComboBox(arrayOf("10 pozycji", "20 pozycji", "wszystkie")).apply { font = Fonts.plain(16) }
    private val lector = JCheckBox("Lektor czyta przed nagraniem").apply { font = Fonts.plain(16); isOpaque = false }
    private val shuffle = JCheckBox("Losowa kolejność").apply { font = Fonts.plain(16); isOpaque = false }

    // sesja
    private var items = listOf<Item>()
    private var idx = 0
    private var attempts = 0
    private var sentences = false
    private var recorder: Recorder? = null
    private var lastRaw: ShortArray? = null
    private var grammar: List<String> = emptyList()
    private var token = 0

    private val progress = JLabel(" ").apply { font = Fonts.plain(16); foreground = Palette.textSecondary }
    private val itemLabel = JLabel(" ", SwingConstants.CENTER).apply { font = Fonts.bold(48); foreground = Palette.text }
    private val status = JLabel(" ", SwingConstants.CENTER).apply { font = Fonts.plain(19); foreground = Palette.textSecondary }
    private val colored = JLabel(" ", SwingConstants.CENTER).apply { font = Fonts.plain(22) }
    private val meter = LiveMeter()
    private val listenBtn = RoundButton("▶  Posłuchaj")
    private val recBtn = RoundButton("●  Nagraj", primary = true)
    private val mineBtn = RoundButton("Odsłuchaj siebie")
    private val skipBtn = RoundButton("Pomiń")

    init {
        background = Palette.bg
        add(header(preset?.first ?: "Słowa i zdania") { win.showHome() }, BorderLayout.NORTH)
        add(body, BorderLayout.CENTER)
        ButtonGroup().apply { add(modeWords); add(modeSentences) }
        (if (prefs.getString("mode", "words") == "sentences") modeSentences else modeWords).isSelected = true
        setBox.selectedIndex = setIds.indexOf(ExerciseLists.selectedSet(App)).coerceAtLeast(0)
        lenBox.selectedIndex = prefs.getInt("len", 0)
        lector.isSelected = prefs.getBoolean("lector", true)
        shuffle.isSelected = prefs.getBoolean("shuffle", false)
        listenBtn.addActionListener { if (recorder == null) Tts.speak(items[idx].text, rate = if (sentences) -1 else -2) }
        recBtn.addActionListener { if (recorder != null) recorder?.stop() else startRecording() }
        mineBtn.addActionListener { lastRaw?.let { Sound.play(it) } }
        skipBtn.addActionListener { stopAll(); next() }
        if (preset != null) startPreset() else showSettings()
    }

    private fun mode() = if (modeSentences.isSelected) ExerciseLists.MODE_SENTENCES else ExerciseLists.MODE_WORDS

    // ------------------------------------------------------------ ustawienia

    private fun showSettings() {
        body.removeAll()
        val col = column()
        val card = Card().apply {
            layout = javax.swing.BoxLayout(this, javax.swing.BoxLayout.Y_AXIS)
            alignmentX = Component.LEFT_ALIGNMENT
            maximumSize = Dimension(760, 520)
        }
        card.add(wrapLabel("Co ćwiczymy?", 18, bold = true))
        card.add(row(modeWords, modeSentences))
        card.add(gap(8))
        card.add(wrapLabel("Zestaw", 18, bold = true))
        card.add(row(setBox))
        card.add(gap(8))
        card.add(wrapLabel("Długość sesji", 18, bold = true))
        card.add(row(lenBox))
        card.add(gap(8))
        card.add(row(lector, shuffle))
        col.add(card)
        col.add(gap(16))
        col.add(row(RoundButton("▶  Start", primary = true, size = 19).apply { addActionListener { start(null) } },
            RoundButton("Edytuj moją listę").apply { addActionListener { editOwnList() } }))
        col.add(gap(10))
        col.add(wrapLabel("Lektor czyta słowo, potem nagrywanie włącza się samo. Mów po sygnale „Mów teraz”. " +
            "Gdy słowo jest niewyraźne, program poprosi o powtórzenie.", 15, Palette.textSecondary, width = 700))
        if (!ModelState.ready) { col.add(gap(10)); col.add(wrapLabel(ModelState.message.ifEmpty { "Przygotowuję rozpoznawanie mowy…" }, 15, Palette.warn, width = 700)) }
        body.add(scroll(col), BorderLayout.CENTER)
        body.revalidate(); body.repaint()
    }

    private fun editOwnList() {
        val m = mode()
        val area = JTextArea(ExerciseLists.load(App, m).joinToString("\n"), 18, 40).apply { font = Fonts.plain(16) }
        val r = JOptionPane.showOptionDialog(this, JScrollPane(area),
            "Moja lista – ${if (m == ExerciseLists.MODE_WORDS) "słowa" else "zdania"} (jedna pozycja w linii)",
            JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, arrayOf("Zapisz", "Przywróć domyślne", "Anuluj"), "Zapisz")
        when (r) {
            0 -> ExerciseLists.parse(area.text).let { if (it.isEmpty()) ExerciseLists.reset(App, m) else ExerciseLists.save(App, m, it) }
            1 -> ExerciseLists.reset(App, m)
        }
    }

    // ------------------------------------------------------------ sesja

    private fun start(retry: List<String>?) {
        if (!ModelState.ready) {
            JOptionPane.showMessageDialog(this, ModelState.message.ifEmpty { "Rozpoznawanie mowy jeszcze się przygotowuje – chwilę." })
            return
        }
        val m = mode()
        sentences = m == ExerciseLists.MODE_SENTENCES
        val setId = setIds[setBox.selectedIndex]
        ExerciseLists.setSelectedSet(App, setId)
        prefs.edit().putString("mode", if (sentences) "sentences" else "words").putInt("len", lenBox.selectedIndex)
            .putBoolean("lector", lector.isSelected).putBoolean("shuffle", shuffle.isSelected).apply()
        val source = retry ?: ExerciseLists.loadSet(App, m, setId)
        val len = when (lenBox.selectedIndex) { 0 -> 10; 1 -> 20; else -> 0 }
        // kolejne sesje zaczynają się tam, gdzie skończyła poprzednia
        val rotKey = "rot_${m}_${setId}_${source.size}"
        val offset = if (source.isEmpty()) 0 else prefs.getInt(rotKey, 0) % source.size
        val ordered = when {
            retry != null -> source
            shuffle.isSelected -> source.shuffled()
            else -> source.drop(offset) + source.take(offset)
        }
        val chosen = if (len > 0 && retry == null) ordered.take(len) else ordered
        if (retry == null && len > 0 && source.size > len) prefs.edit().putInt(rotKey, (offset + len) % source.size).apply()
        grammar = buildList {
            addAll(ExerciseLists.load(App, ExerciseLists.MODE_WORDS))
            addAll(ExerciseLists.DEFAULT_WORDS)
            WordSets.SETS.forEach { s -> addAll(s.words); s.sentences.forEach { addAll(SentenceMatcher.tokens(it)) } }
            (ExerciseLists.load(App, ExerciseLists.MODE_SENTENCES) + chosen).forEach { addAll(SentenceMatcher.tokens(it)) }
        }.map { WordMatcher.normalize(it) }.filter { it.isNotEmpty() }.distinct()
        items = chosen.map { Item(it) }
        idx = 0
        showExerciseView()
        showItem()
    }

    /** Gotowa lista (łamańce): 10 losowych pozycji czytanych jak zdania. */
    private fun startPreset() {
        val list = preset!!.second
        sentences = true
        grammar = list.flatMap { SentenceMatcher.tokens(it) }.map { WordMatcher.normalize(it) }.filter { it.isNotEmpty() }.distinct()
        items = list.shuffled().take(10).map { Item(it) }
        idx = 0
        showExerciseView()
        showItem()
    }

    private fun startRetry(failed: List<String>) {
        if (preset != null) { items = failed.map { Item(it) }; idx = 0; showExerciseView(); showItem() } else start(failed)
    }

    private fun showExerciseView() {
        body.removeAll()
        val col = column()
        col.add(progress)
        col.add(gap(30))
        itemLabel.alignmentX = Component.CENTER_ALIGNMENT
        status.alignmentX = Component.CENTER_ALIGNMENT
        colored.alignmentX = Component.CENTER_ALIGNMENT
        val center = JPanel().apply {
            layout = javax.swing.BoxLayout(this, javax.swing.BoxLayout.Y_AXIS)
            isOpaque = false
            alignmentX = Component.LEFT_ALIGNMENT
            add(itemLabel); add(gap(20)); add(colored); add(gap(16)); add(status)
        }
        col.add(center)
        col.add(gap(20))
        meter.alignmentX = Component.LEFT_ALIGNMENT
        meter.maximumSize = Dimension(Int.MAX_VALUE, 50)
        meter.preferredSize = Dimension(600, 50)
        col.add(meter)
        col.add(gap(18))
        col.add(row(listenBtn, recBtn, mineBtn, skipBtn, RoundButton("Zakończ").apply { addActionListener { stopAll(); finish() } }))
        body.add(scroll(col), BorderLayout.CENTER)
        body.revalidate(); body.repaint()
    }

    private fun setStatus(t: String, c: java.awt.Color = Palette.textSecondary) { status.foreground = c; status.text = t }

    private fun showItem() {
        val it = items[idx]
        attempts = 0
        progress.text = "${if (sentences) "Zdanie" else "Słowo"} ${idx + 1} z ${items.size}"
        itemLabel.font = if (sentences) Fonts.bold(30) else Fonts.bold(52)
        itemLabel.text = if (sentences) "<html><div style='text-align:center;width:640px'>${escape(it.text)}</div></html>" else it.text
        colored.text = " "
        mineBtn.isEnabled = false
        lastRaw = null
        readThenRecord()
    }

    private fun readThenRecord() {
        val my = ++token
        if (lector.isSelected && Tts.available) {
            setStatus("Posłuchaj…")
            recBtn.isEnabled = false
            Tts.speak(items[idx].text, rate = if (sentences) -1 else -2) {
                App.ui { if (my == token) { recBtn.isEnabled = true; startRecording() } }
            }
        } else {
            setStatus("Naciśnij „Nagraj” i przeczytaj na głos.")
        }
    }

    private fun startRecording() {
        Tts.stop(); Sound.stop()
        val my = ++token
        meter.reset()
        val rec = Recorder(endSilenceMs = if (sentences) 1300 else 900, maxMs = if (sentences) 15_000 else 6_000, noSpeechMs = 7_000,
            onFrame = { db, _ -> App.ui { if (my == token) meter.setLevel(db) } },
            onDone = { r -> App.ui { if (my == token) onRecorded(r) } })
        recorder = rec
        if (!rec.start()) return
        recBtn.text = "■  Stop"
        setStatus("Mów teraz", Palette.accent)
    }

    private fun onRecorded(r: Recording) {
        recorder = null
        recBtn.text = "●  Nagraj"
        meter.setLevel(-90.0)
        if (r.error != null) { setStatus("Błąd mikrofonu: ${r.error.message}. Sprawdź, czy mikrofon jest podłączony.", Palette.bad); return }
        if (!r.speechDetected) { setStatus("Nie usłyszałem głosu – mów głośniej albo bliżej mikrofonu i naciśnij „Nagraj”.", Palette.warn); return }
        lastRaw = r.raw
        mineBtn.isEnabled = true
        setStatus("Sprawdzam…")
        val item = items[idx]
        val my = token
        val sent = sentences
        App.worker.execute {
            val res: Pair<Verdict, String?> = runCatching {
                val hyp = VoskEngine.recognize(r.pcmForVosk, grammar)
                if (sent) {
                    val ev = SentenceMatcher.evaluate(item.text, hyp.words, hyp.wordConfidences) { VoskEngine.inVocabulary(it) }
                    item.html = ev.words.joinToString(" ") { w ->
                        val c = when (w.status) {
                            WordStatus.OK -> Palette.good; WordStatus.UNCLEAR -> Palette.warn; else -> Palette.bad
                        }
                        "<span style='color:${Palette.hex(c)}'>${escape(w.word)}</span>"
                    }
                    ev.verdict to ev.heardText.ifEmpty { null }
                } else {
                    val text = hyp.text.replace("[unk]", "").trim()
                    if (WordMatcher.normalize(text).isEmpty()) Verdict.UNCLEAR to null
                    else WordMatcher.evaluate(item.text, listOf(text), hyp.confidence?.let { floatArrayOf(it) },
                        WordMatcher.VOSK_LOW_CONFIDENCE).let { it.verdict to it.heard }
                }
            }.getOrElse { Verdict.NOTHING_HEARD to null }
            App.ui { if (my == token) handle(item, res.first, res.second) }
        }
    }

    private fun handle(item: Item, v: Verdict, heard: String?) {
        item.heard = heard
        if (sentences && item.html != null) colored.text = "<html><div style='text-align:center;width:640px'>${item.html}</div></html>"
        when (v) {
            Verdict.CORRECT -> {
                if (attempts == 0) item.firstTry = true
                item.passed = true
                setStatus("✓  Dobrze!", Palette.good)
                later(1400) { next() }
            }
            else -> {
                attempts++
                val what = when (v) {
                    Verdict.WRONG -> "Usłyszałem coś innego${heard?.let { ": „$it”" } ?: ""}."
                    Verdict.NOTHING_HEARD -> "Nie rozpoznałem słów."
                    else -> "Niewyraźnie${heard?.let { " (usłyszałem „$it”)" } ?: ""}."
                }
                if (attempts < 3) {
                    setStatus("$what  Powtórz, proszę – spokojnie i wyraźnie.", Palette.warn)
                    later(1600) { readThenRecord() }
                } else {
                    setStatus("$what  Przechodzimy dalej – wrócisz do tego na końcu.", Palette.bad)
                    later(2000) { next() }
                }
            }
        }
    }

    private fun later(ms: Int, block: () -> Unit) {
        val my = token
        Timer(ms) { if (my == token) block() }.apply { isRepeats = false; start() }
    }

    private fun next() {
        if (idx < items.size - 1) { idx++; showItem() } else finish()
    }

    private fun stopAll() {
        token++
        recorder?.cancel(); recorder = null
        Tts.stop(); Sound.stop()
        recBtn.text = "●  Nagraj"
        recBtn.isEnabled = true
    }

    private fun finish() {
        stopAll()
        val n = items.size.coerceAtLeast(1)
        val first = 100.0 * items.count { it.firstTry } / n
        val passed = 100.0 * items.count { it.passed } / n
        if (items.isNotEmpty()) runCatching {
            SpontaneousHistory.appendGeneric(App, historyKey ?: if (sentences) "SENTENCES" else "WORDS",
                mapOf("firstTry" to first, "passed" to passed), preset?.first ?: ExerciseLists.setTitle(setIds[setBox.selectedIndex]))
        }
        body.removeAll()
        val col = column()
        col.add(wrapLabel("Podsumowanie", 24, Palette.accent, bold = true))
        col.add(gap(8))
        col.add(wrapLabel("Za pierwszym razem: ${first.roundToInt()}%   •   Zaliczone: ${passed.roundToInt()}%", 20, Palette.good, bold = true))
        col.add(gap(12))
        for (it in items) {
            val mark = when { it.firstTry -> "✓"; it.passed -> "✓ (po powtórce)"; else -> "✗" }
            val c = if (it.passed) Palette.text else Palette.bad
            col.add(wrapLabel("$mark   ${it.text}" + (if (!it.passed && it.heard != null) "   — usłyszałem: „${it.heard}”" else ""), 17, c, width = 760))
        }
        col.add(gap(16))
        val failed = items.filter { !it.passed }.map { it.text }
        val btns = ArrayList<Component>()
        if (failed.isNotEmpty()) btns += RoundButton("Poćwicz te do powtórki", primary = true).apply { addActionListener { startRetry(failed) } }
        btns += RoundButton("Nowa sesja").apply { addActionListener { if (preset != null) startPreset() else showSettings() } }
        btns += RoundButton("Menu").apply { addActionListener { win.showHome() } }
        col.add(row(*btns.toTypedArray()))
        body.add(scroll(col), BorderLayout.CENTER)
        body.revalidate(); body.repaint()
    }

    override fun close() { stopAll() }
}
