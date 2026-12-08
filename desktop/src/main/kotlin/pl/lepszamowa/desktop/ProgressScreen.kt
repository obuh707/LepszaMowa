package pl.lepszamowa.desktop

import pl.treningwymowy.app.SpontaneousHistory
import java.awt.BorderLayout
import java.awt.Component
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.swing.JComboBox
import javax.swing.JPanel

/** Wykresy wyników z kolejnych ćwiczeń. */
class ProgressScreen(private val win: MainWindow, private val initial: String? = null) : JPanel(BorderLayout()), Screen {
    override val component: Component get() = this

    private class Metric(val key: String, val label: String, val unit: String)
    private class Ex(val key: String, val title: String, val metrics: List<Metric>)

    private val all = listOf(
        Ex("WORDS", "Słowa", listOf(Metric("firstTry", "Za 1. razem", "%"), Metric("passed", "Zaliczone", "%"))),
        Ex("SENTENCES", "Zdania", listOf(Metric("firstTry", "Za 1. razem", "%"), Metric("passed", "Zaliczone", "%"))),
        Ex("VOWEL", "Długie „aaaa”", listOf(Metric("duration", "Czas", "s"), Metric("loudness", "Głośność", "dB"),
            Metric("drop", "Słabnięcie", "dB"), Metric("tremorF0", "Drżenie tonu", "%"), Metric("tremorAmp", "Drżenie głośności", "%"))),
        Ex("TREMOR", "Drżenie głosu", listOf(Metric("tremorF0", "Drżenie tonu", "%"), Metric("tremorAmp", "Drżenie głośności", "%"),
            Metric("tremorHz", "Rytm drżenia", "Hz"), Metric("jitter", "Jitter", "%"), Metric("shimmer", "Shimmer", "%"), Metric("pitch", "Wysokość głosu", "Hz"))),
        Ex("ZONE", "Zielona strefa", listOf(Metric("inZone", "W strefie", "%"), Metric("loudness", "Głośność", "dB"))),
        Ex("DDK", "Pa-ta-ka", listOf(Metric("rate", "Sylaby na sekundę", "syl/s"), Metric("regularity", "Nierówność", "%"))),
        Ex("GLIDE", "Zjeżdżalnia tonu", listOf(Metric("range", "Rozpiętość", "półtony"))),
        Ex("INTONATION", "Pytanie/stwierdzenie", listOf(Metric("correct", "Trafność", "%"), Metric("change", "Zmiana tonu", "półt."))),
        Ex("FATIGUE", "Test zmęczenia głosu", listOf(Metric("drop", "Spadek głośności", "dB"), Metric("pitchChange", "Zmiana wysokości", "półt."))),
        Ex(CheckupScreen.KEY, "Test tygodniowy", CheckupScreen.METRICS.map { Metric(it.key, it.label, it.unit) })
    )

    private val exBox = JComboBox(all.map { it.title }.toTypedArray()).apply { font = Fonts.plain(16) }
    private val metricBox = JComboBox<String>().apply { font = Fonts.plain(16) }
    private val chart = LineChart(emptyList(), "")
    private val info = wrapLabel("", 15, Palette.textSecondary, width = 760)

    init {
        background = Palette.bg
        add(header("Postępy") { win.showHome() }, BorderLayout.NORTH)
        val col = column()
        col.add(row(javax.swing.JLabel("Ćwiczenie:").apply { font = Fonts.plain(16) }, exBox,
            javax.swing.JLabel("   Miara:").apply { font = Fonts.plain(16) }, metricBox))
        col.add(gap(12))
        chart.preferredSize = java.awt.Dimension(760, 320)
        chart.maximumSize = java.awt.Dimension(Int.MAX_VALUE, 340)
        col.add(chart)
        col.add(gap(10))
        col.add(info)
        add(scroll(col), BorderLayout.CENTER)
        // domyślnie: ćwiczenie z najnowszym wpisem (albo wskazane)
        val hist = SpontaneousHistory.load(App)
        val start = initial ?: hist.lastOrNull { e -> all.any { it.key == e.task } }?.task
        exBox.selectedIndex = all.indexOfFirst { it.key == start }.coerceAtLeast(0)
        exBox.addActionListener { fillMetrics() }
        metricBox.addActionListener { draw() }
        fillMetrics()
    }

    private fun fillMetrics() {
        val ex = all[exBox.selectedIndex]
        metricBox.removeAllItems()
        ex.metrics.forEach { metricBox.addItem(it.label) }
        draw()
    }

    private fun draw() {
        val ex = all[exBox.selectedIndex]
        val m = ex.metrics.getOrNull(metricBox.selectedIndex) ?: return
        val entries = SpontaneousHistory.load(App).filter { it.task == ex.key }.mapNotNull { e -> e.value(m.key)?.let { e.time to it } }
        val df = SimpleDateFormat("d.MM", Locale("pl", "PL"))
        chart.setData(entries.map { it.second }, m.unit, entries.map { df.format(Date(it.first)) }.let { if (it.size >= 2) listOf(it.first(), it.last()) else it })
        info.setHtml(if (entries.isEmpty()) "Brak wyników tego ćwiczenia." else
            "Wyników: ${entries.size}. Ostatni: ${"%.1f".format(entries.last().second)} ${m.unit} (${df.format(Date(entries.last().first))}). " +
                "Pierwszy: ${"%.1f".format(entries.first().second)} ${m.unit}.", 760)
    }
}
