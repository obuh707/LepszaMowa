package pl.lepszamowa.desktop

import pl.treningwymowy.app.Materials
import java.awt.BorderLayout
import java.awt.Component
import javax.swing.BorderFactory
import javax.swing.BoxLayout
import javax.swing.JCheckBox
import javax.swing.JFileChooser
import javax.swing.JOptionPane
import javax.swing.JPanel
import javax.swing.filechooser.FileNameExtensionFilter

/**
 * Materiały dodatkowe (jak w telefonie): import pakietów JSON (np. słowa i zdania z własnych książek)
 * i wybór ćwiczeń, do których pakiet dokłada treści. Pakiety są tylko na tym komputerze (%APPDATA%\LepszaMowa\materials).
 */
class MaterialsScreen(private val win: MainWindow) : JPanel(BorderLayout()), Screen {
    override val component: Component get() = this

    private val body = JPanel(BorderLayout()).apply { background = Palette.bg }

    init {
        background = Palette.bg
        add(header("Materiały dodatkowe") { win.showHome() }, BorderLayout.NORTH)
        add(body, BorderLayout.CENTER)
        refresh()
    }

    private fun refresh() {
        body.removeAll()
        val col = column()
        col.border = BorderFactory.createEmptyBorder(10, 40, 24, 40)
        col.add(wrapLabel("Tu możesz dodać własne słowa, zdania, łamańce i teksty – np. przygotowane z książek, które masz. " +
            "Pakiet to plik .json w formacie Lepszej Mowy. Treści zostają tylko na tym komputerze: program ich nie wysyła " +
            "i nie udostępnia. Importuj tylko materiały, z których możesz korzystać (np. na własny użytek).",
            15, Palette.textSecondary, width = 820))
        col.add(gap(8))
        col.add(row(RoundButton("Importuj pakiet (plik .json)", primary = true).apply { addActionListener { pick() } }))

        val packs = Materials.packs
        if (packs.isEmpty()) { col.add(gap(12)); col.add(wrapLabel("Brak zaimportowanych pakietów.", 17)) }
        for (p in packs) {
            col.add(gap(14))
            val card = Card().apply {
                layout = BoxLayout(this, BoxLayout.Y_AXIS)
                alignmentX = Component.LEFT_ALIGNMENT
            }
            card.add(wrapLabel(p.title, 20, Palette.accentDark, bold = true, width = 780))
            if (p.author.isNotEmpty()) card.add(wrapLabel(p.author, 15, Palette.textSecondary))
            card.add(wrapLabel(p.summary(), 14, Palette.textSecondary, width = 780))
            if (p.note.isNotEmpty()) card.add(wrapLabel(p.note, 13, Palette.textSecondary, width = 780))
            card.add(gap(6))
            card.add(wrapLabel("Dodawaj do ćwiczeń:", 16, bold = true))
            for (t in p.targets) card.add(JCheckBox("${t.label}  (${p.count(t)})").apply {
                font = Fonts.plain(16); isOpaque = false; alignmentX = Component.LEFT_ALIGNMENT
                isSelected = Materials.isEnabled(p.id, t)
                addActionListener { Materials.setEnabled(p.id, t, isSelected) }
            })
            card.add(gap(6))
            card.add(row(RoundButton("Usuń pakiet").apply { addActionListener {
                if (JOptionPane.showConfirmDialog(this@MaterialsScreen,
                        "Usunąć „${p.title}”? Treści znikną z ćwiczeń (wyniki w historii zostaną).",
                        "Usuń pakiet", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) { Materials.remove(p.id); refresh() }
            } }))
            col.add(card)
        }
        for ((file, err) in Materials.loadErrors) { col.add(gap(6)); col.add(wrapLabel("Nie udało się wczytać $file: $err", 14, Palette.warn, width = 820)) }
        col.add(gap(16))
        col.add(wrapLabel("Gdzie trafiają treści: nowe zestawy – w „Słowa i zdania” (oznaczone 📚); łamańce, teksty, szeregi, " +
            "zdania do emocji i pół wdechu – w ćwiczeniach głosu; dodatki do głosek – w „Drabince głoski”.",
            14, Palette.textSecondary, width = 820))
        body.add(scroll(col), BorderLayout.CENTER)
        body.revalidate(); body.repaint()
    }

    private fun pick() {
        val fc = JFileChooser().apply {
            dialogTitle = "Wybierz pakiet materiałów"
            isMultiSelectionEnabled = true
            fileFilter = FileNameExtensionFilter("Pakiety materiałów (*.json)", "json")
        }
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return
        val ok = ArrayList<String>()
        val bad = ArrayList<String>()
        for (f in fc.selectedFiles) {
            try {
                val p = Materials.import(f.readText(Charsets.UTF_8))
                ok += "✓ „${p.title}” – ${p.summary()}"
            } catch (e: Exception) {
                bad += "✗ ${f.name}: ${e.message}"
            }
        }
        refresh()
        JOptionPane.showMessageDialog(this, (ok + bad).joinToString("\n"),
            if (bad.isEmpty()) "Zaimportowano" else if (ok.isEmpty()) "Nie udało się" else "Zaimportowano częściowo",
            if (bad.isEmpty()) JOptionPane.INFORMATION_MESSAGE else JOptionPane.WARNING_MESSAGE)
    }

    override fun close() {}
}
