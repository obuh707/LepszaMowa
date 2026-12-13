package pl.lepszamowa.desktop

import pl.treningwymowy.app.CommunicationContent
import pl.treningwymowy.app.ExerciseLists
import pl.treningwymowy.app.VoiceContent
import pl.treningwymowy.app.WordSets
import java.awt.BorderLayout
import java.awt.Component
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.GridLayout
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.awt.event.KeyEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.AbstractAction
import javax.swing.BorderFactory
import javax.swing.JCheckBox
import javax.swing.JComponent
import javax.swing.JDialog
import javax.swing.JLabel
import javax.swing.JOptionPane
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JTextArea
import javax.swing.KeyStroke
import javax.swing.SwingConstants
import javax.swing.SwingUtilities

/**
 * Rozmowa i porady (jak w telefonie): tablica liter, „powiedz za mnie”, sygnały rozmowy z licznikiem prób,
 * zasady „zanim zaczniesz mówić”, „mów dużo · głośno · krótko”, porady dla rodziny i lista kontrolna.
 */
class CommunicationScreen(private val win: MainWindow) : JPanel(BorderLayout()), Screen {
    override val component: Component get() = this

    private val prefs = App.getSharedPreferences("communication", 0)
    private val body = JPanel(BorderLayout()).apply { background = Palette.bg }
    private var onMenu = true
    private var checklist: ChecklistPanel? = null

    // tablica liter
    private var spelling = true
    private val spelled = StringBuilder()
    private val boardDisplay = JLabel("…", SwingConstants.CENTER).apply { font = Fonts.bold(44); foreground = Palette.accentDark }

    // licznik prób
    private var tries = 0

    init {
        background = Palette.bg
        add(header("Rozmowa i porady") { if (onMenu) win.showHome() else showMenu() }, BorderLayout.NORTH)
        add(body, BorderLayout.CENTER)
        showMenu()
    }

    private fun show(build: (JPanel) -> Unit) {
        checklist?.stop(); checklist = null
        getInputMap(WHEN_IN_FOCUSED_WINDOW).clear(); actionMap.clear()
        body.removeAll()
        val col = column()
        col.border = BorderFactory.createEmptyBorder(10, 40, 24, 40)
        build(col)
        body.add(scroll(col), BorderLayout.CENTER)
        body.revalidate(); body.repaint()
    }

    private fun title(col: JPanel, t: String) { col.add(wrapLabel(t, 24, Palette.accent, bold = true)); col.add(gap(6)) }

    private fun infoCard(t: String, b: String): JComponent = Card().apply {
        layout = javax.swing.BoxLayout(this, javax.swing.BoxLayout.Y_AXIS)
        alignmentX = Component.LEFT_ALIGNMENT
        add(wrapLabel(t, 18, Palette.accentDark, bold = true))
        add(gap(4))
        add(wrapLabel(b, 16, Palette.text, width = 560))
    }

    private fun showMenu() {
        onMenu = true
        show { col ->
            col.add(sectionHeader("Narzędzia do rozmowy", "", Hues.BLUE))
            col.add(TileGrid(minTile = 290, maxCols = 3, tileHeight = 118).apply {
                add(Tile("🔤", "Tablica liter", "Pierwsza litera, literowanie, tak / nie", Hues.BLUE, big = false) { sub { board(it) } })
                add(Tile("🗣", "Powiedz za mnie", "Komputer przeczyta wpisane zdanie", Hues.BLUE, big = false) { sub { say(it) } })
                add(Tile("📣", "Sygnały i licznik prób", "Duże napisy dla rozmówcy, zmiana sposobu po kilku próbach", Hues.BLUE, big = false) { sub { signals(it) } })
            })
            col.add(gap(18))
            col.add(sectionHeader("Porady", "", Hues.GREEN))
            col.add(TileGrid(minTile = 290, maxCols = 3, tileHeight = 118).apply {
                add(Tile("✋", "Zanim zaczniesz mówić", "Początek, temat, prosto, gest, koniec", Hues.GREEN, big = false) { sub { rules(it) } })
                add(Tile("💪", "Mów dużo · głośno · krótko", "Trzy zasady wyraźnej mowy i ćwiczenie", Hues.GREEN, big = false) { sub { clear(it) } })
                add(Tile("👪", "Porady dla rodziny", "Jak ze mną rozmawiać – do skopiowania", Hues.GREEN, big = false) { sub { family(it) } })
                add(Tile("✓", "Lista kontrolna", "Otoczenie, postawa, szum w pokoju", Hues.GREEN, big = false) { sub { checklistView(it) } })
            })
        }
    }

    private fun sub(build: (JPanel) -> Unit) { onMenu = false; show(build) }

    // ------------------------------------------------------------ duży napis

    /** Duży napis dla rozmówcy na cały ekran; kliknięcie lub Esc zamyka. */
    private fun showBig(t: String, read: Boolean = prefs.getBoolean("readSignals", true)) {
        if (read) Tts.speak(t, 0)
        val owner = SwingUtilities.getWindowAncestor(this)
        val d = JDialog(owner, "", java.awt.Dialog.ModalityType.MODELESS)
        d.isUndecorated = true
        val label = JLabel("<html><div style='text-align:center'>${escape(t)}</div></html>", SwingConstants.CENTER).apply {
            font = Fonts.bold(if (t.length <= 3) 220 else if (t.length < 30) 72 else 52)
            foreground = Palette.text
            isOpaque = true
            background = Palette.bg
            border = BorderFactory.createEmptyBorder(40, 60, 40, 60)
            addMouseListener(object : MouseAdapter() { override fun mouseClicked(e: MouseEvent) = d.dispose() })
        }
        d.contentPane = label
        d.rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "close")
        d.rootPane.actionMap.put("close", object : AbstractAction() { override fun actionPerformed(e: java.awt.event.ActionEvent?) = d.dispose() })
        val bounds = (owner?.graphicsConfiguration ?: GraphicsEnvironment.getLocalGraphicsEnvironment().defaultScreenDevice.defaultConfiguration).bounds
        d.bounds = bounds
        d.isVisible = true
    }

    // ------------------------------------------------------------ tablica liter

    private fun board(col: JPanel) {
        title(col, "Tablica liter")
        col.add(row(
            RoundButton(if (spelling) "✓ Literowanie" else "Literowanie", primary = spelling, size = 15).apply {
                addActionListener { spelling = true; spelled.clear(); sub { board(it) } } },
            RoundButton(if (!spelling) "✓ Pierwsza litera" else "Pierwsza litera", primary = !spelling, size = 15).apply {
                addActionListener { spelling = false; spelled.clear(); sub { board(it) } } }))
        col.add(wrapLabel(if (spelling) "Klikaj kolejne litery słowa (albo pisz na klawiaturze). Rozmówca potwierdza każdą literę. „Powiedz” – komputer przeczyta słowo."
            else "Kliknij pierwszą literę słowa i powiedz całe słowo – litera podpowie rozmówcy, czego szukać.", 15, Palette.textSecondary, width = 760))
        col.add(gap(8))
        val display = Card(BorderLayout()).apply {
            add(boardDisplay, BorderLayout.CENTER)
            preferredSize = Dimension(760, 110); maximumSize = Dimension(Int.MAX_VALUE, 110); alignmentX = Component.LEFT_ALIGNMENT
        }
        col.add(display)
        updateBoard()
        col.add(gap(8))
        val grid = JPanel(GridLayout(0, 8, 8, 8)).apply {
            isOpaque = false; alignmentX = Component.LEFT_ALIGNMENT
            for (l in CommunicationContent.ALPHABET) add(RoundButton(l, size = 24).apply {
                preferredSize = Dimension(80, 60); addActionListener { tapLetter(l) } })
            maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
        }
        col.add(grid)
        if (spelling) {
            col.add(gap(6))
            col.add(row(
                RoundButton("Odstęp").apply { addActionListener { spelled.append(' '); updateBoard() } },
                RoundButton("Cofnij").apply { addActionListener { if (spelled.isNotEmpty()) spelled.setLength(spelled.length - 1); updateBoard() } },
                RoundButton("Wyczyść").apply { addActionListener { spelled.clear(); updateBoard() } },
                RoundButton("Powiedz", primary = true).apply { addActionListener { Tts.speak(spelled.toString().lowercase(), 0) } },
                RoundButton("Pokaż duże").apply { addActionListener { if (spelled.isNotEmpty()) showBig(spelled.toString(), read = false) } }))
        }
        col.add(gap(12))
        col.add(wrapLabel("Szybka odpowiedź", 18, bold = true))
        col.add(row(
            RoundButton("✓ TAK", size = 22).apply { addActionListener { showBig("TAK") } },
            RoundButton("✗ NIE", size = 22).apply { addActionListener { showBig("NIE") } },
            RoundButton("? NIE WIEM", size = 22).apply { addActionListener { showBig("NIE WIEM") } }))
        // pisanie z klawiatury
        val im = getInputMap(WHEN_IN_FOCUSED_WINDOW)
        for (l in CommunicationContent.ALPHABET.filter { it.length == 1 && it[0] in 'A'..'Z' }) {
            im.put(KeyStroke.getKeyStroke(l[0]), "letter_$l")
            im.put(KeyStroke.getKeyStroke(l[0].lowercaseChar()), "letter_$l")
            actionMap.put("letter_$l", object : AbstractAction() { override fun actionPerformed(e: java.awt.event.ActionEvent?) { tapLetter(l) } })
        }
    }

    private fun tapLetter(l: String) {
        if (spelling) spelled.append(l) else { spelled.clear(); spelled.append(l) }
        updateBoard()
        if (!spelling) showBig(l, read = false)
    }

    private fun updateBoard() { boardDisplay.text = if (spelled.isEmpty()) "…" else spelled.toString() }

    // ------------------------------------------------------------ powiedz za mnie

    private fun say(col: JPanel) {
        title(col, "Powiedz za mnie")
        col.add(wrapLabel("Napisz zdanie – komputer przeczyta je na głos i może pokazać dużymi literami.", 15, Palette.textSecondary, width = 760))
        val area = JTextArea(prefs.getString("lastSay", "") ?: "", 3, 40).apply { font = Fonts.plain(22); lineWrap = true; wrapStyleWord = true }
        col.add(JScrollPane(area).apply { alignmentX = Component.LEFT_ALIGNMENT; maximumSize = Dimension(Int.MAX_VALUE, 120) })
        col.add(row(
            RoundButton("Przeczytaj", primary = true).apply { addActionListener {
                prefs.edit().putString("lastSay", area.text).apply(); Tts.speak(area.text, 0) } },
            RoundButton("Pokaż duże").apply { addActionListener { if (area.text.isNotBlank()) showBig(area.text) } }))
        col.add(gap(12))
        col.add(wrapLabel("Gotowe zwroty", 18, bold = true))
        for (p in CommunicationContent.QUICK_PHRASES) col.add(row(RoundButton(p, size = 16).apply { addActionListener { showBig(p) } }))
    }

    // ------------------------------------------------------------ sygnały i licznik prób

    private fun signals(col: JPanel) {
        title(col, "Sygnały rozmowy")
        col.add(wrapLabel("Kliknij, żeby pokazać rozmówcy duży napis na cały ekran (kliknięcie albo Esc zamyka).", 15, Palette.textSecondary, width = 760))
        col.add(row(JCheckBox("Czytaj sygnały na głos").apply {
            font = Fonts.plain(16); isOpaque = false; isSelected = prefs.getBoolean("readSignals", true)
            addActionListener { prefs.edit().putBoolean("readSignals", isSelected).apply() }
        }))
        col.add(row(*CommunicationContent.SIGNALS.map { (_, t) -> RoundButton(t, size = 17).apply { addActionListener { showBig(t) } } }.toTypedArray()))
        col.add(row(RoundButton("Temat: …").apply { addActionListener {
            val topics = CommunicationContent.TOPICS.toTypedArray()
            val r = JOptionPane.showInputDialog(this@CommunicationScreen, "O czym chcesz mówić?", "Temat",
                JOptionPane.QUESTION_MESSAGE, null, topics, topics[0]) as String?
            if (r != null) showBig("Temat: $r")
        } }))
        val limit = prefs.getInt("triesLimit", 3)
        col.add(gap(16))
        title(col, "Licznik prób")
        col.add(wrapLabel("Gdy rozmówca nie zrozumiał, kliknij „Nie zrozumiał”. Po $limit próbach – zmiana sposobu, bez frustracji.", 15, Palette.textSecondary, width = 760))
        val triesLabel = wrapLabel("", 22, bold = true)
        val help = Compact(java.awt.FlowLayout()).apply { layout = javax.swing.BoxLayout(this, javax.swing.BoxLayout.Y_AXIS); isOpaque = false; alignmentX = Component.LEFT_ALIGNMENT }
        fun update() {
            triesLabel.foreground = if (tries >= limit) Palette.warn else Palette.text
            triesLabel.setHtml(if (tries < limit) "Próba ${tries + 1} z $limit" else "Limit prób wykorzystany")
            help.removeAll()
            if (tries >= limit) {
                help.add(wrapLabel("Zmień sposób:", 17, bold = true))
                help.add(row(
                    RoundButton("Przerwa – oddech, łyk wody").apply { addActionListener { showBig("Daj mi chwilę") } },
                    RoundButton("Litery").apply { addActionListener { tries = 0; sub { board(it) } } },
                    RoundButton("Napiszę – komputer przeczyta").apply { addActionListener { tries = 0; sub { say(it) } } },
                    RoundButton("Pytania „tak / nie”").apply { addActionListener { showBig("Zadawaj mi pytania „tak” albo „nie”") } }))
            }
            help.revalidate(); help.repaint()
        }
        col.add(triesLabel)
        col.add(row(
            RoundButton("✗ Nie zrozumiał", primary = true).apply { addActionListener { tries++; update() } },
            RoundButton("✓ Zrozumiał").apply { addActionListener { tries = 0; update() } }))
        col.add(row(*(2..5).map { n -> RoundButton("limit $n", primary = n == limit, size = 14).apply {
            addActionListener { prefs.edit().putInt("triesLimit", n).apply(); sub { signals(it) } } } }.toTypedArray()))
        col.add(help)
        update()
    }

    // ------------------------------------------------------------ porady

    private fun rules(col: JPanel) {
        title(col, "Zanim zaczniesz mówić")
        col.add(CardGrid(minCell = 340).apply {
            for ((t, b) in CommunicationContent.SPEAKER_RULES) addCard(infoCard(plain(t), b))
        })
        col.add(gap(10))
        col.add(row(RoundButton("Sygnały rozmowy", primary = true).apply { addActionListener { sub { signals(it) } } }))
    }

    private fun clear(col: JPanel) {
        title(col, "Mów DUŻO · GŁOŚNO · KRÓTKO")
        col.add(CardGrid(minCell = 300).apply {
            for ((t, b) in VoiceContent.CLEAR_SPEECH_RULES) addCard(infoCard(t, b))
        })
        col.add(gap(8))
        col.add(wrapLabel("Ćwicz na coraz dłuższych tekstach: najpierw wyrażenia, potem zdania, akapit i cała strona.", 15, Palette.textSecondary, width = 760))
        col.add(row(
            RoundButton("Ćwicz w czytaniu (ocena trzech zasad)", primary = true).apply { addActionListener {
                App.getSharedPreferences("voice", 0).edit().putBoolean("breathMarks", true).putBoolean("clearSpeech", true).apply()
                win.open(VoiceScreen(win, start = VoiceContent.Exercise.LONG_READ))
            } },
            RoundButton("Ćwicz na zdaniach").apply { addActionListener {
                if (!ModelState.ready) { JOptionPane.showMessageDialog(this, ModelState.message.ifEmpty { "Rozpoznawanie mowy jeszcze się przygotowuje – chwilę." }); return@addActionListener }
                win.open(WordsScreen(win, preset = "Dużo · głośno · krótko" to (WordSets.get("life")?.sentences ?: ExerciseLists.DEFAULT_SENTENCES),
                    historyKey = "SENTENCES", onExit = { win.open(CommunicationScreen(win)) }))
            } }))
    }

    private fun familyText() = "Jak ze mną rozmawiać – kilka próśb:\n\n" +
        CommunicationContent.PARTNER_TIPS.mapIndexed { i, t -> "${i + 1}. $t" }.joinToString("\n") + "\n\nDziękuję! :)"

    private fun family(col: JPanel) {
        title(col, "Porady dla rodziny i rozmówców")
        col.add(wrapLabel("Pokaż, wydrukuj albo wyślij bliskim – rozmowa to praca dwóch osób.", 15, Palette.textSecondary, width = 760))
        CommunicationContent.PARTNER_TIPS.forEachIndexed { i, t -> col.add(gap(4)); col.add(wrapLabel("${i + 1}. $t", 18, width = 760)) }
        col.add(gap(12))
        col.add(row(
            RoundButton("Kopiuj do schowka", primary = true).apply { addActionListener {
                Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(familyText()), null)
                JOptionPane.showMessageDialog(this, "Skopiowane – wklej do e-maila albo komunikatora.")
            } },
            RoundButton("Zapisz do pliku").apply { addActionListener {
                val f = java.io.File(App.documents, "Jak ze mną rozmawiać.txt")
                runCatching { f.writeText(familyText(), Charsets.UTF_8) }
                    .onSuccess { JOptionPane.showMessageDialog(this, "Zapisano: ${f.absolutePath}"); runCatching { java.awt.Desktop.getDesktop().open(f) } }
                    .onFailure { JOptionPane.showMessageDialog(this, "Nie udało się zapisać: ${it.message}") }
            } }))
    }

    private fun checklistView(col: JPanel) {
        title(col, "Lista kontrolna")
        val p = ChecklistPanel()
        p.alignmentX = Component.LEFT_ALIGNMENT
        checklist = p
        col.add(p)
        col.add(gap(8))
        col.add(wrapLabel("Możesz włączyć tę listę przed każdą sesją słów i zdań – w ustawieniach „Słowa i zdania”.", 14, Palette.textSecondary, width = 760))
    }

    override fun close() { checklist?.stop(); Tts.stop() }
}

