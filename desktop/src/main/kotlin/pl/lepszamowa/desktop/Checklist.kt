package pl.lepszamowa.desktop

import pl.treningwymowy.app.CommunicationContent
import java.awt.BorderLayout
import java.awt.Component
import java.awt.Dimension
import javax.swing.BorderFactory
import javax.swing.JCheckBox
import javax.swing.JDialog
import javax.swing.JOptionPane
import javax.swing.JPanel
import javax.swing.SwingUtilities
import kotlin.math.roundToInt

/** „Lusterko” na komputerze: otwiera aplikację Kamera (Windows), żeby widzieć pracę ust podczas ćwiczeń. */
object Mirror {
    fun open(parent: Component) {
        val windows = System.getProperty("os.name").lowercase().contains("win")
        val ok = windows && runCatching {
            ProcessBuilder("cmd", "/c", "start", "", "microsoft.windows.camera:").start(); true
        }.getOrDefault(false)
        if (!ok) JOptionPane.showMessageDialog(parent,
            "Nie udało się otworzyć aplikacji Kamera. Uruchom ją ręcznie (Start → Kamera)\ni ustaw jej okno obok programu.")
    }
}

/**
 * Lista kontrolna otoczenia i postawy z pomiarem szumu w pokoju – jako panel (ekran „Rozmowa i porady”)
 * albo okno przed sesją słów i zdań ([showDialog]).
 */
class ChecklistPanel(onStart: (() -> Unit)? = null, onCancel: (() -> Unit)? = null) : JPanel(BorderLayout()) {
    private var recorder: Recorder? = null
    private val result = wrapLabel("Zmierz, jak głośno jest wokół (5 sekund ciszy).", 16, width = 680)

    init {
        isOpaque = false
        val col = column()
        col.isOpaque = false
        col.add(wrapLabel("Zaznacz, co już jest gotowe. Dobre warunki to połowa sukcesu w rozmowie i w ćwiczeniach.",
            15, Palette.textSecondary, width = 680))
        for ((section, items) in CommunicationContent.CHECKLIST) {
            col.add(gap(10))
            col.add(wrapLabel(section, 18, Palette.accentDark, bold = true))
            for (item in items) col.add(JCheckBox(item).apply { font = Fonts.plain(17); isOpaque = false; alignmentX = Component.LEFT_ALIGNMENT })
        }
        col.add(gap(12))
        col.add(wrapLabel("Szum w pokoju", 18, Palette.accentDark, bold = true))
        col.add(result)
        val btns = arrayListOf<Component>(RoundButton("Zmierz szum").apply { addActionListener { measure() } })
        if (onStart != null) btns += RoundButton("Gotowe – zaczynamy", primary = true).apply { addActionListener { stop(); onStart() } }
        if (onCancel != null) btns += RoundButton("Anuluj").apply { addActionListener { stop(); onCancel() } }
        col.add(gap(8))
        col.add(row(*btns.toTypedArray()))
        add(col, BorderLayout.CENTER)
    }

    private fun measure() {
        stop()
        val levels = ArrayList<Double>()
        result.foreground = Palette.accent
        result.setHtml("Cisza… mierzę (5 s)", 680)
        val rec = Recorder(600_000, 5_000, 600_000,
            onFrame = { db, _ -> synchronized(levels) { levels.add(db) } },
            onDone = { r ->
                App.ui {
                    recorder = null
                    if (r.error != null) { result.foreground = Palette.bad; result.setHtml("Błąd mikrofonu: ${r.error.message}", 680); return@ui }
                    val v = synchronized(levels) { levels.sorted() }
                    if (v.size < 20) { result.setHtml("Nie udało się zmierzyć – spróbuj jeszcze raz.", 680); return@ui }
                    val med = v[v.size / 2]
                    val (msg, lvl) = CommunicationContent.noiseVerdict(med)
                    result.foreground = when (lvl) { 0 -> Palette.good; 1 -> Palette.warn; else -> Palette.bad }
                    result.setHtml("Szum: ${med.roundToInt()} dB.  $msg", 680)
                }
            })
        if (rec.start()) recorder = rec
    }

    fun stop() { recorder?.cancel(); recorder = null }
}

object Checklist {
    /** Okno listy kontrolnej przed sesją; true – „Gotowe – zaczynamy”. */
    fun showDialog(parent: Component): Boolean {
        var ok = false
        val owner = SwingUtilities.getWindowAncestor(parent)
        val d = JDialog(owner, "Lista kontrolna", java.awt.Dialog.ModalityType.APPLICATION_MODAL)
        lateinit var panel: ChecklistPanel
        panel = ChecklistPanel(onStart = { ok = true; d.dispose() }, onCancel = { d.dispose() })
        d.contentPane = JPanel(BorderLayout()).apply {
            background = Palette.bg
            border = BorderFactory.createEmptyBorder(16, 20, 16, 20)
            add(scroll(panel.apply { isOpaque = false }), BorderLayout.CENTER)
        }
        d.addWindowListener(object : java.awt.event.WindowAdapter() {
            override fun windowClosed(e: java.awt.event.WindowEvent?) { panel.stop() }
        })
        d.size = Dimension(780, 720)
        d.setLocationRelativeTo(owner)
        d.isVisible = true
        return ok
    }
}
