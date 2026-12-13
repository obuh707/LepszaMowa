package pl.lepszamowa.desktop

import pl.treningwymowy.app.LadderContent
import pl.treningwymowy.app.LadderContent.Level
import pl.treningwymowy.app.SpontaneousHistory
import java.awt.BorderLayout
import java.awt.Component
import javax.swing.BorderFactory
import javax.swing.JOptionPane
import javax.swing.JPanel
import kotlin.math.roundToInt

/**
 * Drabinka głoski (jak w telefonie): głoska → sylaby → słowa → pary → wyrażenia → zdania → tekst → rozmowa.
 * Głoskę, sylaby i rozmowę ocenia się samemu (wzór, nagranie, odsłuch, lusterko), resztę – rozpoznawaniem mowy.
 */
class LadderScreen(private val win: MainWindow) : JPanel(BorderLayout()), Screen {
    override val component: Component get() = this

    private val prefs = App.getSharedPreferences("ladder", 0)
    private val body = JPanel(BorderLayout()).apply { background = Palette.bg }
    private var sound = LadderContent.sound(prefs.getString("sound", "r") ?: "r")
    private var onList = true

    // samoocena
    private var selfLevel: Level? = null
    private var selfItems: List<String> = emptyList()
    private var selfIndex = 0
    private var selfGood = 0
    private var recorder: Recorder? = null
    private var lastRaw: ShortArray? = null
    private val status = wrapLabel(" ", 16, Palette.textSecondary, width = 760)

    init {
        background = Palette.bg
        add(header("Drabinka głoski") { if (onList) win.showHome() else { stopAudio(); showLevels() } }, BorderLayout.NORTH)
        add(body, BorderLayout.CENTER)
        showLevels()
    }

    private fun show(build: (JPanel) -> Unit) {
        body.removeAll()
        val col = column()
        col.border = BorderFactory.createEmptyBorder(10, 40, 24, 40)
        build(col)
        body.add(scroll(col), BorderLayout.CENTER)
        body.revalidate(); body.repaint()
    }

    // ------------------------------------------------------------ lista poziomów

    private fun showLevels() {
        onList = true
        selfLevel = null
        val all = runCatching { SpontaneousHistory.load(App) }.getOrDefault(emptyList())
        fun last(level: Level) = all.lastOrNull { it.task == LadderContent.historyKey(sound, level) }?.value("passed")
        val current = Level.values().firstOrNull { (last(it) ?: 0.0) < LadderContent.PASS_PCT } ?: Level.TALK
        show { col ->
            col.add(row(*LadderContent.SOUNDS.map { s ->
                RoundButton(s.sounds, primary = s.key == sound.key, size = 15).apply {
                    toolTipText = s.title
                    addActionListener { sound = s; prefs.edit().putString("sound", s.key).apply(); showLevels() }
                }
            }.toTypedArray()))
            col.add(gap(8))
            col.add(wrapLabel(sound.title, 26, Palette.accentDark, bold = true))
            col.add(wrapLabel(sound.howTo, 16, width = 760))
            col.add(gap(4))
            col.add(wrapLabel("Idź po kolei – poziom jest zaliczony przy ${LadderContent.PASS_PCT.roundToInt()}% udanych prób. " +
                "Głoskę, sylaby i rozmowę oceniasz sam (wzór, nagranie, odsłuch, lusterko), resztę ocenia rozpoznawanie mowy.",
                14, Palette.textSecondary, width = 760))
            col.add(gap(10))
            col.add(TileGrid(minTile = 300, maxCols = 3, tileHeight = 104).apply {
                Level.values().forEachIndexed { i, lv ->
                    val pct = last(lv)
                    val mark = when {
                        pct != null && pct >= LadderContent.PASS_PCT -> "✓ zaliczone"
                        lv == current -> "› teraz ten"
                        else -> ""
                    }
                    val sub = listOfNotNull(mark.ifEmpty { null }, pct?.let { "ostatnio ${it.roundToInt()}%" }).joinToString(" · ")
                        .ifEmpty { if (lv.selfCheck) "ocena własna" else "ocena rozpoznawaniem mowy" }
                    add(Tile(lv.icon, "${i + 1}. ${lv.title}", sub, if (lv == current) Hues.TEAL else Hues.BLUE, big = false) { openLevel(lv) })
                }
            })
            col.add(gap(12))
            col.add(row(RoundButton("Lusterko (aplikacja Kamera)").apply { addActionListener { Mirror.open(this) } }))
        }
    }

    private fun openLevel(lv: Level) {
        val items = sound.items(lv)
        if (items.isEmpty()) return
        if (lv.selfCheck) { startSelf(lv); return }
        if (!ModelState.ready) {
            JOptionPane.showMessageDialog(this, ModelState.message.ifEmpty { "Rozpoznawanie mowy jeszcze się przygotowuje – chwilę." }); return
        }
        val list = if (lv == Level.PAIRS) items else items.shuffled()
        win.open(WordsScreen(win, preset = "Drabinka ${sound.sounds} – ${lv.title.lowercase()}" to list,
            historyKey = LadderContent.historyKey(sound, lv), presetSentences = lv.sentences, presetShuffle = false,
            onExit = { win.open(LadderScreen(win)) }))
    }

    // ------------------------------------------------------------ samoocena

    private fun startSelf(lv: Level) {
        selfLevel = lv
        selfItems = if (lv == Level.TALK) sound.items(lv) else sound.items(lv).let { if (it.size > 6) it.shuffled().take(6) else it }
        selfIndex = 0
        selfGood = 0
        showSelfItem()
    }

    private fun showSelfItem() {
        val lv = selfLevel ?: return
        onList = false
        stopAudio()
        lastRaw = null
        val item = selfItems[selfIndex]
        show { col ->
            col.add(wrapLabel("${plain(lv.icon)} ${lv.title}  ·  ${selfIndex + 1} z ${selfItems.size}", 18, Palette.accent, bold = true))
            col.add(gap(10))
            col.add(wrapLabel(item, if (lv == Level.TALK) 28 else 44, Palette.text, bold = true, width = 760))
            col.add(gap(6))
            col.add(wrapLabel(when (lv) {
                Level.SOUND -> "Wymów głoskę 3–5 razy. Patrz w lusterko: ${sound.howTo}"
                Level.SYLLABLES -> "Przeczytaj sylaby wyraźnie, w równym rytmie. Każda sylaba osobno, z pracą warg i języka."
                else -> "Odpowiedz 2–3 pełnymi zdaniami. Mów spokojnie i staraj się wyraźnie wymawiać ${sound.sounds.lowercase()}."
            }, 15, Palette.textSecondary, width = 760))
            col.add(gap(10))
            col.add(row(
                RoundButton("Wzór").apply { addActionListener { Tts.speak(item.replace(" · ", ", "), -4) } },
                RoundButton("●  Nagraj", primary = true).apply { addActionListener { if (recorder != null) recorder?.stop() else record() } },
                RoundButton("Odsłuchaj siebie").apply { addActionListener { lastRaw?.let { Sound.play(it) } ?: setStatus("Najpierw nagraj próbę.") } },
                RoundButton("Lusterko").apply { addActionListener { Mirror.open(this) } }))
            col.add(gap(16))
            col.add(wrapLabel("Jak poszło?", 18, bold = true))
            col.add(row(
                RoundButton("✓ Wyszło", primary = true, size = 19).apply { addActionListener { rate(true) } },
                RoundButton("✗ Jeszcze nie", size = 19).apply { addActionListener { rate(false) } }))
            col.add(gap(6))
            col.add(status)
            setStatus(" ")
        }
    }

    private fun setStatus(t: String, c: java.awt.Color = Palette.textSecondary) { status.foreground = c; status.setHtml(t, 760) }

    private fun record() {
        Tts.stop(); Sound.stop()
        val talk = selfLevel == Level.TALK
        val rec = Recorder(if (talk) 2_500 else 1_200, if (talk) 60_000 else 15_000, 8_000,
            onSpeechStart = { App.ui { setStatus("Słucham…", Palette.accent) } },
            onDone = { r -> App.ui {
                recorder = null
                when {
                    r.error != null -> setStatus("Błąd mikrofonu: ${r.error.message}", Palette.bad)
                    !r.speechDetected -> setStatus("Nie usłyszałem głosu – spróbuj jeszcze raz, bliżej mikrofonu.", Palette.warn)
                    else -> { lastRaw = r.raw; setStatus("Nagrane – posłuchaj i oceń, czy głoska brzmiała dobrze.", Palette.text); Sound.play(r.raw) }
                }
            } })
        if (rec.start()) { recorder = rec; setStatus("Mów… (nagrywanie skończy się samo po chwili ciszy)", Palette.accent) }
    }

    private fun stopAudio() { recorder?.cancel(); recorder = null; Sound.stop(); Tts.stop() }

    private fun rate(ok: Boolean) {
        if (ok) selfGood++
        selfIndex++
        if (selfIndex < selfItems.size) { showSelfItem(); return }
        val lv = selfLevel ?: return
        val pct = 100.0 * selfGood / selfItems.size
        runCatching {
            SpontaneousHistory.appendGeneric(App, LadderContent.historyKey(sound, lv),
                mapOf("passed" to pct, "items" to selfItems.size.toDouble()), "samoocena: ${sound.sounds}")
        }
        stopAudio()
        val passed = pct >= LadderContent.PASS_PCT
        show { col ->
            col.add(wrapLabel(lv.title, 20, Palette.accent, bold = true))
            col.add(gap(6))
            col.add(wrapLabel(if (passed) "✓ Zaliczone: ${pct.roundToInt()}%" else "Wynik: ${pct.roundToInt()}% – powtórz ten poziom",
                26, if (passed) Palette.good else Palette.warn, bold = true))
            col.add(wrapLabel(if (passed) "Świetnie! Możesz przejść na kolejny poziom drabinki."
                else "Zostań na tym poziomie jeszcze chwilę – patrz w lusterko i porównuj nagranie ze wzorem.", 16, width = 760))
            col.add(gap(12))
            val btns = arrayListOf<Component>(RoundButton("Jeszcze raz", primary = !passed).apply { addActionListener { startSelf(lv) } })
            Level.values().getOrNull(lv.ordinal + 1)?.let { next ->
                btns += RoundButton("Następny poziom: ${next.title}", primary = passed).apply { addActionListener { openLevel(next) } }
            }
            btns += RoundButton("Lista poziomów").apply { addActionListener { showLevels() } }
            col.add(row(*btns.toTypedArray()))
        }
    }

    override fun close() { stopAudio() }
}
