package pl.lepszamowa.desktop

import pl.treningwymowy.app.SpontaneousHistory
import pl.treningwymowy.app.VoiceAnalysis
import pl.treningwymowy.app.VoiceContent
import pl.treningwymowy.app.VoskEngine
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Component
import java.awt.Dimension
import javax.swing.JComponent
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.SwingConstants
import javax.swing.Timer
import kotlin.math.abs
import kotlin.math.roundToInt

/** Ćwiczenia i pomiary głosu – analiza wspólna z aplikacją na telefon. */
class VoiceScreen(private val win: MainWindow) : JPanel(BorderLayout()), Screen {
    override val component: Component get() = this

    enum class Ex(val title: String, val instruction: String, val endSilence: Int, val maxMs: Int, val pitch: Boolean, val autoStopSec: Double = 0.0) {
        VOWEL("Długie „aaaa”", "Weź głęboki oddech i wydłużaj „aaaa” tak długo, jak możesz – równo i mocno, do końca oddechu.", 700, 60_000, true),
        TREMOR("Drżenie głosu", "Mów „aaaa” spokojnie, w wygodnej wysokości i zwykłej głośności, przez ok. 7 sekund. Bez wysiłku – liczy się równy dźwięk. W pomieszczeniu powinno być cicho.", 1_000, 15_000, true, 7.5),
        ZONE("Zielona strefa głośności", "Czytaj tekst na głos tak, żeby pasek był w zielonym polu. Strefę ustawisz przyciskami „ciszej / głośniej”.", 5_000, 180_000, false),
        DDK("Pa-ta-ka", "Powtarzaj „pa-ta-ka” jak najszybciej, ale równo i wyraźnie, przez 8 sekund.", 1_500, 15_000, false, 8.0),
        GLIDE("Zjeżdżalnia tonu", "Na „aaaa” przejedź głosem od najniższego do najwyższego tonu i z powrotem w dół.", 1_200, 20_000, true),
        INTONATION("Pytanie czy stwierdzenie", "Przeczytaj zdanie z właściwą melodią: pytanie – ton w górę na końcu, stwierdzenie – w dół.", 1_000, 8_000, true),
        FATIGUE("Test zmęczenia głosu", "Policz na głos od 1 do 50, zwykłym głosem i tempem. Na końcu naciśnij Stop. Sprawdzimy, czy pod koniec głos słabnie.", 4_000, 120_000, false)
    }

    private val prefs = App.getSharedPreferences("voice", 0)
    private val body = JPanel(BorderLayout()).apply { background = Palette.bg }
    private var ex = Ex.VOWEL
    private var recorder: Recorder? = null
    private var token = 0
    private var speechStart = 0L
    private var lastRaw: ShortArray? = null
    private var zone = prefs.getFloat("zone", -26f).toDouble()
    private var reading = VoiceContent.READING_TEXTS.first()
    private var intonation = VoiceContent.intonationItems().first()

    private val prompt = JLabel(" ", SwingConstants.CENTER).apply { font = Fonts.bold(34); foreground = Palette.text }
    private val bigNumber = JLabel(" ", SwingConstants.CENTER).apply { font = Fonts.bold(30); foreground = Palette.accent }
    private val status = JLabel(" ").apply { font = Fonts.plain(17); foreground = Palette.textSecondary }
    private val meter = LiveMeter()
    private val mainBtn = RoundButton("●  Start", primary = true, size = 19)
    private val playBtn = RoundButton("▶  Odsłuchaj nagranie")
    private val results = Compact(java.awt.FlowLayout()).apply { layout = javax.swing.BoxLayout(this, javax.swing.BoxLayout.Y_AXIS); isOpaque = false; alignmentX = Component.LEFT_ALIGNMENT }
    private val options = row()

    init {
        background = Palette.bg
        add(header("Ćwiczenia głosu") { if (body.componentCount > 0 && inExercise) showMenu() else win.showHome() }, BorderLayout.NORTH)
        add(body, BorderLayout.CENTER)
        mainBtn.addActionListener { if (recorder != null) recorder?.stop() else start() }
        playBtn.addActionListener { lastRaw?.let { Sound.play(it) } }
        showMenu()
    }

    private var inExercise = false

    private fun showMenu() {
        stopAll()
        inExercise = false
        body.removeAll()
        val col = column()
        col.add(wrapLabel("Wybierz ćwiczenie", 20, Palette.text, bold = true))
        col.add(gap(10))
        for (e in Ex.values()) {
            col.add(RoundButton(e.title, size = 18).apply {
                alignmentX = Component.LEFT_ALIGNMENT
                maximumSize = Dimension(560, 56)
                preferredSize = Dimension(560, 56)
                horizontalAlignment = SwingConstants.LEFT
                addActionListener { open(e) }
            })
            col.add(gap(8))
        }
        col.add(gap(8))
        col.add(wrapLabel("Pomiary z mikrofonu komputera są orientacyjne. Najlepiej używać zawsze tego samego mikrofonu " +
            "(np. słuchawek z mikrofonem) i ćwiczyć w cichym pomieszczeniu – wtedy wyniki można porównywać.", 14, Palette.textSecondary, width = 700))
        body.add(scroll(col), BorderLayout.CENTER)
        body.revalidate(); body.repaint()
    }

    private fun open(e: Ex) {
        ex = e
        inExercise = true
        newContent()
        showExercise()
    }

    private fun newContent() {
        when (ex) {
            Ex.ZONE -> reading = VoiceContent.READING_TEXTS.filter { it != reading }.random()
            Ex.INTONATION -> intonation = VoiceContent.intonationItems().filter { it.text != intonation.text }.random()
            else -> {}
        }
    }

    private fun showExercise() {
        stopAll()
        body.removeAll()
        val col = column()
        col.add(wrapLabel(ex.title, 24, Palette.accent, bold = true))
        col.add(gap(4))
        col.add(wrapLabel(ex.instruction, 16, Palette.text, width = 760))
        col.add(gap(6))
        buildOptions()
        col.add(options)
        col.add(gap(12))
        prompt.font = Fonts.bold(34)
        prompt.text = when (ex) {
            Ex.VOWEL, Ex.TREMOR -> "aaaaaa…"
            Ex.DDK -> "pa-ta-ka"
            Ex.GLIDE -> "aaa  ↗  ↘"
            Ex.FATIGUE -> "1, 2, 3 … 50"
            Ex.INTONATION -> "<html><div style='text-align:center'><span style='font-size:16pt;color:${Palette.hex(Palette.accent)}'>" +
                (if (intonation.question) "PYTANIE ↗" else "STWIERDZENIE ↘") + "</span><br>${escape(intonation.text)}</div></html>"
            Ex.ZONE -> { prompt.font = Fonts.plain(20); "<html><div style='width:740px'>${escape(reading.second)}</div></html>" }
        }
        prompt.alignmentX = Component.LEFT_ALIGNMENT
        col.add(prompt)
        col.add(gap(8))
        bigNumber.alignmentX = Component.LEFT_ALIGNMENT
        col.add(bigNumber)
        meter.reset()
        meter.showPitch = ex.pitch
        meter.zoneDb = if (ex == Ex.ZONE) zone else null
        meter.preferredSize = Dimension(700, if (ex.pitch) 150 else 50)
        meter.maximumSize = Dimension(Int.MAX_VALUE, if (ex.pitch) 150 else 50)
        meter.alignmentX = Component.LEFT_ALIGNMENT
        col.add(meter)
        col.add(gap(8))
        status.alignmentX = Component.LEFT_ALIGNMENT
        col.add(status)
        col.add(gap(10))
        playBtn.isEnabled = false
        mainBtn.text = "●  Start"
        col.add(row(mainBtn, playBtn, RoundButton("Inne").apply { addActionListener { newContent(); showExercise() } },
            RoundButton("‹  Lista ćwiczeń").apply { addActionListener { showMenu() } }))
        col.add(gap(14))
        results.removeAll()
        col.add(results)
        setStatus(bestText() ?: "Naciśnij Start, gdy będziesz gotowy.")
        body.add(scroll(col), BorderLayout.CENTER)
        body.revalidate(); body.repaint()
    }

    private fun buildOptions() {
        options.removeAll()
        if (ex == Ex.ZONE) {
            options.add(RoundButton("− ciszej", size = 15).apply { addActionListener { setZone(zone - 2) } })
            options.add(JLabel("Strefa: ${zone.roundToInt()} dB").apply { font = Fonts.bold(16); foreground = Palette.accentDark })
            options.add(RoundButton("+ głośniej", size = 15).apply { addActionListener { setZone(zone + 2) } })
        }
        options.revalidate(); options.repaint()
    }

    private fun setZone(v: Double) {
        zone = v.coerceIn(-50.0, -8.0)
        prefs.edit().putFloat("zone", zone.toFloat()).apply()
        meter.zoneDb = zone
        buildOptions()
    }

    private fun setStatus(t: String, c: Color = Palette.textSecondary) { status.foreground = c; status.setHtml(t, 760) }

    private fun bestText(): String? {
        val (key, label, unit) = when (ex) {
            Ex.VOWEL -> Triple("duration", "Rekord", "s")
            Ex.GLIDE -> Triple("range", "Rekord", "półtonów")
            Ex.DDK -> Triple("rate", "Rekord", "sylaby/s")
            else -> return null
        }
        val v = SpontaneousHistory.load(App).filter { it.task == ex.name }.mapNotNull { it.value(key) }
        return if (v.isEmpty()) null else "$label: ${"%.1f".format(v.max())} $unit"
    }

    // ------------------------------------------------------------ nagrywanie

    private fun start() {
        Tts.stop(); Sound.stop()
        results.removeAll(); results.revalidate()
        val my = ++token
        meter.reset()
        speechStart = 0
        val rec = Recorder(ex.endSilence, ex.maxMs, 10_000, ex.pitch,
            onFrame = { db, hz -> App.ui { if (my == token) { meter.setLevel(db); if (hz >= 0) meter.addPitch(hz) } } },
            onSpeechStart = { App.ui { if (my == token) speechStart = System.currentTimeMillis() } },
            onDone = { r -> App.ui { if (my == token) onRecorded(r) } })
        recorder = rec
        if (!rec.start()) return
        mainBtn.text = "■  Stop"
        setStatus(when (ex) {
            Ex.FATIGUE -> "Licz od 1 do 50… Naciśnij Stop po pięćdziesięciu."
            Ex.ZONE -> "Czytaj – trzymaj pasek w zielonym polu. Stop na końcu."
            else -> "Nagrywam…"
        }, Palette.accent)
        val startAt = System.currentTimeMillis()
        Timer(100) { t ->
            if (my != token || recorder == null) { (t.source as Timer).stop(); return@Timer }
            val since = if (speechStart > 0) (System.currentTimeMillis() - speechStart) / 1000.0 else 0.0
            bigNumber.text = when {
                ex.autoStopSec > 0 -> if (speechStart > 0) "${(ex.autoStopSec - since).coerceAtLeast(0.0).roundToInt()} s" else " "
                ex == Ex.VOWEL -> if (speechStart > 0) "%.1f s".format(since) else " "
                else -> ((System.currentTimeMillis() - startAt) / 1000).toInt().let { "%d:%02d".format(it / 60, it % 60) }
            }
            if (ex.autoStopSec > 0 && speechStart > 0 && since >= ex.autoStopSec) recorder?.stop()
        }.start()
    }

    private fun onRecorded(r: Recording) {
        recorder = null
        mainBtn.text = "●  Start"
        bigNumber.text = " "
        if (r.error != null) { setStatus("Błąd mikrofonu: ${r.error.message}", Palette.bad); return }
        if (!r.speechDetected) { setStatus("Nie usłyszałem głosu. Mów głośniej albo bliżej mikrofonu i spróbuj jeszcze raz.", Palette.warn); return }
        lastRaw = r.raw
        playBtn.isEnabled = true
        setStatus("Analizuję…")
        val e = ex
        val my = token
        val ctxZone = zone
        val inton = intonation
        App.worker.execute {
            val out = runCatching { analyze(e, r, ctxZone, inton) }.getOrNull()
            App.ui {
                if (my != token) return@ui
                if (out == null) { setStatus("Nie udało się przeanalizować – spróbuj jeszcze raz (dłużej / wyraźniej).", Palette.warn); return@ui }
                if (out.values.isNotEmpty()) runCatching { SpontaneousHistory.appendGeneric(App, e.name, out.values, out.detail) }
                showResult(out)
            }
        }
    }

    private class Out {
        var headline = ""
        var color: Color = Palette.good
        val cards = ArrayList<JComponent>()
        var chart: List<Double>? = null
        var chartTitle = "Głośność w kolejnych odcinkach nagrania"
        var chartUnit = "dB"
        var values: Map<String, Double?> = emptyMap()
        var detail = ""
        fun card(l: String, v: String, c: String, col: Color) { cards += resultCard(l, v, c, col) }
    }

    private fun analyze(e: Ex, r: Recording, zone: Double, inton: VoiceContent.IntonationItem): Out? {
        val raw = r.raw
        val o = Out()
        when (e) {
            Ex.VOWEL -> {
                val v = VoiceAnalysis.sustainedVowel(raw) ?: return null
                val t = runCatching { VoiceAnalysis.tremor(raw) }.getOrNull()
                o.headline = "Czas: %.1f s".format(v.durationSec)
                o.color = if (v.durationSec >= 15) Palette.good else if (v.durationSec >= 8) Palette.warn else Palette.bad
                o.card("Głośność", "${v.meanDb.roundToInt()} dB", if (v.meanDb < -38) "Cicho – spróbuj mocniej, z brzucha." else "Dobra moc głosu.",
                    if (v.meanDb < -38) Palette.warn else Palette.good)
                o.card("Równość głośności", "± %.1f dB".format(v.loudnessSdDb),
                    if (v.loudnessSdDb > 4) "Głośność się wahała – prowadź głos równo." else "Równy, stabilny głos.",
                    if (v.loudnessSdDb > 4) Palette.warn else Palette.good)
                o.card("Słabnięcie", "%.1f dB".format(v.dropDb),
                    if (v.dropDb > 6) "Pod koniec głos słabnie – utrzymuj moc do końca oddechu." else "Głos utrzymany do końca.",
                    if (v.dropDb > 6) Palette.warn else Palette.good)
                t?.let { o.card("Drżenie głosu", tremorLabel(it.level), "Ton: ±%.1f%%, głośność: ±%.0f%%.".format(it.f0ModPct, it.ampModPct),
                    if (it.level == 0) Palette.good else Palette.warn) }
                o.values = mapOf("duration" to v.durationSec, "loudness" to v.meanDb, "loudnessSd" to v.loudnessSdDb, "drop" to v.dropDb,
                    "pitchSd" to v.pitchSdSt, "tremorF0" to t?.f0ModPct, "tremorAmp" to t?.ampModPct)
                o.detail = "%.1f s".format(v.durationSec)
            }
            Ex.TREMOR -> {
                val t = VoiceAnalysis.tremor(raw) ?: return null
                o.headline = tremorLabel(t.level)
                o.color = when (t.level) { 0 -> Palette.good; 1 -> Palette.warn; else -> Palette.bad }
                o.card("Drżenie tonu", "±%.2f%%".format(t.f0ModPct) + (t.f0FreqHz?.let { " (%.1f Hz)".format(it) } ?: ""),
                    if (t.f0ModPct >= 0.7 && t.f0Prominence >= 2.5) "Wysokość głosu faluje w regularnym rytmie." else "Wysokość stabilna.",
                    if (t.f0ModPct >= 0.7 && t.f0Prominence >= 2.5) Palette.warn else Palette.good)
                o.card("Drżenie głośności", "±%.1f%%".format(t.ampModPct) + (t.ampFreqHz?.let { " (%.1f Hz)".format(it) } ?: ""),
                    if (t.ampModPct >= 6 && t.ampProminence >= 2.5) "Głośność faluje w regularnym rytmie." else "Głośność stabilna.",
                    if (t.ampModPct >= 6 && t.ampProminence >= 2.5) Palette.warn else Palette.good)
                t.jitterPct?.let { o.card("Jitter (nieregularność drgań)", "%.2f%%".format(it),
                    if (it > 1.5) "Drgania fałdów głosowych są nieregularne – głos może brzmieć szorstko." else "Drgania regularne.",
                    if (it > 1.5) Palette.warn else Palette.good) }
                t.shimmerPct?.let { o.card("Shimmer (zmienność siły drgań)", "%.1f%%".format(it),
                    if (it > 6) "Siła kolejnych drgań mocno się zmienia." else "Siła drgań równa.",
                    if (it > 6) Palette.warn else Palette.good) }
                o.card("Pomiar", "%.1f s stabilnego „aaa”, ton %d Hz".format(t.durationSec, t.meanHz.roundToInt()),
                    "Wynik orientacyjny – nie jest diagnozą. Mierz zawsze w tych samych warunkach i porównuj wykresy w „Postępach”.", Palette.textSecondary)
                o.chart = t.contour
                o.chartTitle = "Wysokość głosu w czasie (falowanie = drżenie)"
                o.chartUnit = "Hz"
                o.values = mapOf("tremorF0" to t.f0ModPct, "tremorAmp" to t.ampModPct, "tremorHz" to t.freqHz,
                    "jitter" to t.jitterPct, "shimmer" to t.shimmerPct, "pitch" to t.meanHz, "level" to t.level.toDouble())
                o.detail = tremorLabel(t.level)
            }
            Ex.ZONE -> {
                val z = VoiceAnalysis.zone(raw, zone) ?: return null
                o.headline = "W zielonej strefie: ${z.inZonePct}% czasu"
                o.color = if (z.inZonePct >= 70) Palette.good else if (z.inZonePct >= 40) Palette.warn else Palette.bad
                o.card("Za cicho", "${z.belowPct}%", if (z.belowPct > 25) "Często za cicho – mów mocniej." else "OK", if (z.belowPct > 25) Palette.warn else Palette.good)
                o.card("Za głośno", "${z.abovePct}%", if (z.abovePct > 25) "Często powyżej strefy." else "OK", if (z.abovePct > 25) Palette.warn else Palette.good)
                o.card("Średnia głośność", "${z.meanDb.roundToInt()} dB (strefa ${zone.roundToInt()} ± 6)",
                    z.fadeDb?.let { if (it > 4) "Pod koniec głos słabł o ${it.roundToInt()} dB." else "Głośność równa do końca." } ?: "",
                    if ((z.fadeDb ?: 0.0) > 4) Palette.warn else Palette.good)
                o.chart = VoiceAnalysis.loudnessSegments(raw, 5.0)
                o.values = mapOf("inZone" to z.inZonePct.toDouble(), "below" to z.belowPct.toDouble(), "loudness" to z.meanDb)
                o.detail = reading.first
            }
            Ex.DDK -> {
                val d = VoiceAnalysis.ddk(raw) ?: return null
                o.headline = "%.1f sylaby na sekundę".format(d.rate)
                o.color = if (d.rate >= 5) Palette.good else if (d.rate >= 3.5) Palette.warn else Palette.bad
                o.card("Sylaby", "${d.syllables} w %.1f s".format(d.durationSec), if (d.rate >= 5) "Szybko i sprawnie." else "Spróbuj trochę szybciej – ale wyraźnie.",
                    if (d.rate >= 5) Palette.good else Palette.warn)
                o.card("Nierówność rytmu", "${d.regularityCv.roundToInt()}%", if (d.regularityCv > 20) "Rytm był nierówny – lepiej wolniej, ale równo." else "Równy rytm.",
                    if (d.regularityCv > 20) Palette.warn else Palette.good)
                o.card("Słabnięcie", "%.1f dB".format(d.dropDb), if (d.dropDb > 6) "Pod koniec sylaby cichły." else "Głośność utrzymana.",
                    if (d.dropDb > 6) Palette.warn else Palette.good)
                o.values = mapOf("rate" to d.rate, "regularity" to d.regularityCv, "drop" to d.dropDb)
                o.detail = "pa-ta-ka"
            }
            Ex.GLIDE -> {
                val g = VoiceAnalysis.glide(raw) ?: return null
                o.headline = "Rozpiętość: %.1f półtonu".format(g.rangeSt)
                o.color = if (g.rangeSt >= 12) Palette.good else if (g.rangeSt >= 7) Palette.warn else Palette.bad
                o.card("Od – do", "${g.minHz.roundToInt()} – ${g.maxHz.roundToInt()} Hz", when {
                    g.rangeSt >= 12 -> "Ponad oktawa – świetnie!"
                    g.rangeSt >= 7 -> "Dobrze. Spróbuj sięgnąć jeszcze wyżej i niżej."
                    else -> "Mała rozpiętość – przesadzaj: zacznij bardzo nisko, skończ bardzo wysoko."
                }, if (g.rangeSt >= 7) Palette.good else Palette.warn)
                o.values = mapOf("range" to g.rangeSt)
                o.detail = "${g.minHz.roundToInt()}–${g.maxHz.roundToInt()} Hz"
            }
            Ex.INTONATION -> {
                val i = VoiceAnalysis.intonation(raw) ?: return null
                val want = if (inton.question) VoiceAnalysis.Contour.RISING else VoiceAnalysis.Contour.FALLING
                val ok = i.contour == want
                o.headline = when {
                    ok -> if (inton.question) "✓ Brzmiało jak pytanie" else "✓ Brzmiało jak stwierdzenie"
                    i.contour == VoiceAnalysis.Contour.UNCLEAR -> "Końcówka była płaska – wyraźniej ${if (inton.question) "podnieś" else "obniż"} ton"
                    inton.question -> "To zabrzmiało jak stwierdzenie – na końcu podnieś ton"
                    else -> "To zabrzmiało jak pytanie – na końcu obniż ton"
                }
                o.color = if (ok) Palette.good else Palette.warn
                o.card("Zmiana tonu na końcu", "%+.1f półtonu".format(i.finalChangeSt),
                    "Pytanie: wyraźnie w górę (powyżej +1,5). Stwierdzenie: w dół (poniżej −1).", if (ok) Palette.good else Palette.warn)
                o.values = mapOf("correct" to if (ok) 100.0 else 0.0, "change" to i.finalChangeSt)
                o.detail = inton.text
            }
            Ex.FATIGUE -> {
                val f = VoiceAnalysis.fatigue(raw) ?: return null
                val upTo = if (ModelState.ready) runCatching {
                    VoiceAnalysis.countedUpTo(VoiceAnalysis.numbers(VoskEngine.recognizeFree(r.pcmForVosk).words))
                }.getOrDefault(0) else 0
                val drop = f.startDb - f.endDb
                val pitchCh = if (f.startHz != null && f.endHz != null) VoiceAnalysis.semitones(f.endHz, f.startHz) else null
                o.headline = if (drop > 6) "Głos słabnie o %.0f dB".format(drop) else "Głos równy do końca"
                o.color = if (drop > 6) Palette.warn else Palette.good
                o.card("Głośność: początek → koniec", "${f.startDb.roundToInt()} → ${f.endDb.roundToInt()} dB", when {
                    drop > 6 -> "Wyraźny spadek pod koniec – głos się męczy. Rób przerwy i bierz oddech częściej."
                    drop > 3 -> "Lekki spadek głośności pod koniec."
                    else -> "Głośność utrzymana do końca."
                }, if (drop > 3) Palette.warn else Palette.good)
                pitchCh?.let { o.card("Wysokość głosu: początek → koniec", "%+.1f półtonu".format(it),
                    if (abs(it) > 2) "Wysokość głosu wyraźnie się zmieniła pod koniec." else "Wysokość stabilna.",
                    if (abs(it) > 2) Palette.warn else Palette.good) }
                if (upTo > 0) o.card("Doliczono do", "$upTo", if (upTo < 45) "Część liczb była niewyraźna lub nie dokończono do 50." else "", Palette.text)
                o.card("Wskazówka", "", "Zrób test rano i wieczorem – zobaczysz, czy głos męczy się w ciągu dnia.", Palette.textSecondary)
                o.chart = f.segments
                o.values = mapOf("drop" to drop, "pitchChange" to pitchCh, "count" to upTo.toDouble(), "loudness" to f.startDb)
                o.detail = "spadek %.0f dB".format(drop)
            }
        }
        return o
    }

    private fun tremorLabel(level: Int) = when (level) {
        0 -> "Nie widać drżenia głosu"
        1 -> "Lekkie drżenie głosu"
        else -> "Wyraźne drżenie głosu"
    }

    private fun showResult(o: Out) {
        setStatus("Gotowe. Wyniki poniżej – zapisane w „Postępach”.", Palette.good)
        results.removeAll()
        results.add(wrapLabel(o.headline, 24, o.color, bold = true))
        results.add(gap(8))
        o.cards.forEach { results.add(it); results.add(gap(8)) }
        o.chart?.takeIf { it.size >= 2 }?.let {
            results.add(gap(6))
            results.add(wrapLabel(o.chartTitle, 16, Palette.text, bold = true))
            results.add(gap(6))
            results.add(LineChart(it, o.chartUnit, listOf("początek", "koniec")))
        }
        bestText()?.let { results.add(gap(8)); results.add(wrapLabel(it, 15, Palette.textSecondary)) }
        results.revalidate(); results.repaint()
    }

    private fun stopAll() {
        token++
        recorder?.cancel(); recorder = null
        Tts.stop(); Sound.stop()
        mainBtn.text = "●  Start"
    }

    override fun close() { stopAll() }
}
