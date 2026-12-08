package pl.lepszamowa.desktop

import java.awt.BasicStroke
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Component
import java.awt.Cursor
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.GraphicsEnvironment
import java.awt.RenderingHints
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.SwingConstants
import kotlin.math.max
import kotlin.math.min

/** Kolory „spokojny turkus” – te same co w aplikacji na Androida. */
object Palette {
    val bg = Color(0xF3F8F7)
    val surface = Color(0xFFFFFF)
    val text = Color(0x17302B)
    val textSecondary = Color(0x5B6F6A)
    val accent = Color(0x0F6E56)
    val accentDark = Color(0x085041)
    val accentLight = Color(0xE1F5EE)
    val accentBorder = Color(0x9FE1CB)
    val cardBorder = Color(0xD3E8E2)
    val good = Color(0x2E7D32)
    val warn = Color(0xB26A00)
    val bad = Color(0xB4583A)

    fun hex(c: Color) = "#%02x%02x%02x".format(c.red, c.green, c.blue)
}

object Fonts {
    /** Segoe UI na Windows, w innym systemie – domyślny bezszeryfowy. */
    val family: String by lazy {
        val names = GraphicsEnvironment.getLocalGraphicsEnvironment().availableFontFamilyNames.toSet()
        listOf("Segoe UI", "DejaVu Sans", "SansSerif").first { it in names || it == "SansSerif" }
    }
    fun plain(size: Int) = Font(family, Font.PLAIN, size)
    fun bold(size: Int) = Font(family, Font.BOLD, size)
}

/** Tekst z zawijaniem (HTML w JLabel). */
fun wrapLabel(text: String, size: Int = 17, color: Color = Palette.text, bold: Boolean = false, width: Int = 0): JLabel =
    JLabel().apply {
        font = if (bold) Fonts.bold(size) else Fonts.plain(size)
        foreground = color
        setHtml(text, width)
        alignmentX = Component.LEFT_ALIGNMENT
    }

fun JLabel.setHtml(text: String, width: Int = 0) {
    val esc = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>")
    this.text = if (width > 0) "<html><div style='width:${width}px'>$esc</div></html>" else "<html>$esc</html>"
}

/** Surowy HTML (np. kolorowane słowa). */
fun htmlLabel(html: String, size: Int = 18, width: Int = 0): JLabel = JLabel().apply {
    font = Fonts.plain(size)
    foreground = Palette.text
    text = if (width > 0) "<html><div style='width:${width}px'>$html</div></html>" else "<html>$html</html>"
    alignmentX = Component.LEFT_ALIGNMENT
}

fun escape(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

/** Zaokrąglony przycisk: główny (turkusowy) albo zwykły (biały z obwódką). */
class RoundButton(text: String, val primary: Boolean = false, size: Int = 17) : JButton(text) {
    init {
        font = Fonts.bold(size)
        foreground = if (primary) Color.WHITE else Palette.accentDark
        isContentAreaFilled = false
        isFocusPainted = false
        isBorderPainted = false
        isOpaque = false
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        border = BorderFactory.createEmptyBorder(10, 22, 10, 22)
    }

    override fun paintComponent(g: Graphics) {
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        val arc = 18
        val pressed = model.isPressed
        val hover = model.isRollover
        when {
            !isEnabled -> { g2.color = Color(0xE4ECEA); g2.fillRoundRect(0, 0, width - 1, height - 1, arc, arc) }
            primary -> {
                g2.color = if (pressed || hover) Palette.accentDark else Palette.accent
                g2.fillRoundRect(0, 0, width - 1, height - 1, arc, arc)
            }
            else -> {
                g2.color = if (pressed || hover) Palette.accentLight else Palette.surface
                g2.fillRoundRect(0, 0, width - 1, height - 1, arc, arc)
                g2.color = Palette.accentBorder
                g2.stroke = BasicStroke(1.5f)
                g2.drawRoundRect(1, 1, width - 3, height - 3, arc, arc)
            }
        }
        g2.dispose()
        foreground = if (!isEnabled) Color(0x9AA9A5) else if (primary) Color.WHITE else Palette.accentDark
        super.paintComponent(g)
    }
}

/** Biała karta z zaokrąglonymi rogami. */
open class Card(layout: java.awt.LayoutManager = BorderLayout()) : JPanel(layout) {
    var fill: Color = Palette.surface
    var line: Color = Palette.cardBorder
    init {
        isOpaque = false
        border = BorderFactory.createEmptyBorder(14, 18, 14, 18)
    }
    override fun paintComponent(g: Graphics) {
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g2.color = fill
        g2.fillRoundRect(0, 0, width - 1, height - 1, 20, 20)
        g2.color = line
        g2.stroke = BasicStroke(1.2f)
        g2.drawRoundRect(0, 0, width - 1, height - 1, 20, 20)
        g2.dispose()
        super.paintComponent(g)
    }
}

/** Kafelek na ekranie głównym. */
class Tile(icon: String, title: String, sub: String, onClick: () -> Unit) : Card() {
    private var hover = false
    init {
        layout = BoxLayout(this, BoxLayout.Y_AXIS)
        border = BorderFactory.createEmptyBorder(20, 22, 20, 22)
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        add(JLabel(icon).apply { font = Fonts.bold(30); foreground = Palette.accent })
        add(Box.createVerticalStrut(8))
        add(JLabel(title).apply { font = Fonts.bold(21); foreground = Palette.text })
        add(Box.createVerticalStrut(4))
        add(JLabel(sub).apply { font = Fonts.plain(15); foreground = Palette.textSecondary })
        addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) = onClick()
            override fun mouseEntered(e: MouseEvent) { hover = true; fill = Palette.accentLight; line = Palette.accentBorder; repaint() }
            override fun mouseExited(e: MouseEvent) { hover = false; fill = Palette.surface; line = Palette.cardBorder; repaint() }
        })
    }
}

/** Pionowy panel na treść z marginesami; w przewijaniu dopasowuje się do szerokości okna (tekst się zawija). */
class Column : JPanel(), javax.swing.Scrollable {
    init {
        layout = BoxLayout(this, BoxLayout.Y_AXIS)
        background = Palette.bg
        border = BorderFactory.createEmptyBorder(18, 26, 18, 26)
    }
    override fun getPreferredScrollableViewportSize(): Dimension = preferredSize
    override fun getScrollableUnitIncrement(r: java.awt.Rectangle, o: Int, d: Int) = 18
    override fun getScrollableBlockIncrement(r: java.awt.Rectangle, o: Int, d: Int) = r.height - 40
    override fun getScrollableTracksViewportWidth() = true
    override fun getScrollableTracksViewportHeight() = false
}

fun column(): JPanel = Column()

fun scroll(c: JComponent): JScrollPane = JScrollPane(c).apply {
    border = null
    viewport.background = Palette.bg
    verticalScrollBar.unitIncrement = 18
    horizontalScrollBarPolicy = JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
}

/** Panel, który w pionowym układzie nie rozciąga się ponad swoją wysokość. */
open class Compact(layout: java.awt.LayoutManager) : JPanel(layout) {
    override fun getMaximumSize(): Dimension = Dimension(Int.MAX_VALUE, preferredSize.height)
}

fun row(vararg items: Component, gap: Int = 10): JPanel = Compact(FlowLayout(FlowLayout.LEFT, gap, 4)).apply {
    isOpaque = false
    alignmentX = Component.LEFT_ALIGNMENT
    items.forEach { add(it) }
}

fun gap(h: Int) = Box.createVerticalStrut(h)

/** Nagłówek ekranu z przyciskiem powrotu. */
fun header(title: String, onBack: () -> Unit): JPanel = JPanel(BorderLayout()).apply {
    background = Palette.bg
    border = BorderFactory.createEmptyBorder(12, 18, 4, 18)
    add(RoundButton("‹  Menu", size = 15).apply { addActionListener { onBack() } }, BorderLayout.WEST)
    add(JLabel(title, SwingConstants.CENTER).apply { font = Fonts.bold(22); foreground = Palette.accent }, BorderLayout.CENTER)
    add(Box.createHorizontalStrut(110), BorderLayout.EAST)
}

/** Karta wyniku: miara, wartość, komentarz. */
fun resultCard(label: String, value: String, comment: String, color: Color): JComponent = Card().apply {
    layout = BoxLayout(this, BoxLayout.Y_AXIS)
    alignmentX = Component.LEFT_ALIGNMENT
    add(wrapLabel("$label:  $value", 18, color, bold = true))
    if (comment.isNotEmpty()) { add(gap(4)); add(wrapLabel(comment, 15, Palette.text, width = 620)) }
    maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height + 40)
}

/**
 * Wskaźnik na żywo: pasek głośności (z opcjonalną zieloną strefą) i – gdy włączony – linia wysokości głosu.
 */
class LiveMeter : JComponent() {
    var zoneDb: Double? = null
    var showPitch = false
    private var level = -90.0
    private val pitch = ArrayList<Double>()

    init { preferredSize = Dimension(600, 70) }

    fun setLevel(db: Double) { level = db; repaint() }
    fun addPitch(hz: Double) { pitch.add(hz); if (pitch.size > 150) pitch.removeAt(0); repaint() }
    fun reset() { level = -90.0; pitch.clear(); repaint() }

    override fun paintComponent(g: Graphics) {
        val g2 = g as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        val barH = 26
        val y0 = if (showPitch) height - barH - 4 else (height - barH) / 2
        val w = width - 2
        fun x(db: Double) = (((db + 70) / 70).coerceIn(0.0, 1.0) * w).toInt()
        g2.color = Color(0xE7EFED)
        g2.fillRoundRect(0, y0, w, barH, 14, 14)
        zoneDb?.let { z ->
            g2.color = Color(0xC8EBDD)
            g2.fillRect(x(z - 6), y0, x(z + 6) - x(z - 6), barH)
        }
        val lv = x(level)
        val c = zoneDb?.let { z -> if (level < z - 6) Palette.warn else if (level > z + 6) Palette.bad else Palette.accent } ?: Palette.accent
        g2.color = c
        g2.fillRoundRect(0, y0, max(lv, 0), barH, 14, 14)
        if (showPitch && pitch.isNotEmpty()) {
            val top = 4; val h = y0 - 10
            val v = pitch.filter { it > 0 }
            if (v.size >= 2) {
                val lo = min(v.min(), 80.0); val hi = max(v.max(), lo + 60)
                g2.color = Palette.accentDark
                g2.stroke = BasicStroke(2.2f)
                var prev: Pair<Int, Int>? = null
                pitch.forEachIndexed { i, hz ->
                    if (hz <= 0) { prev = null; return@forEachIndexed }
                    val px = (i * w / 150.0).toInt()
                    val py = top + (h - (hz - lo) / (hi - lo) * h).toInt()
                    prev?.let { (ax, ay) -> g2.drawLine(ax, ay, px, py) }
                    prev = px to py
                }
            }
        }
    }
}

/** Prosty wykres liniowy (wyniki w czasie, głośność w odcinkach, wysokość głosu). */
class LineChart(private var values: List<Double>, private var unit: String, private var labels: List<String> = emptyList()) : JComponent() {
    init { preferredSize = Dimension(640, 220); alignmentX = Component.LEFT_ALIGNMENT; maximumSize = Dimension(Int.MAX_VALUE, 240) }

    fun setData(v: List<Double>, u: String, l: List<String> = emptyList()) { values = v; unit = u; labels = l; repaint() }

    override fun paintComponent(g: Graphics) {
        val g2 = g as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g2.color = Palette.surface
        g2.fillRoundRect(0, 0, width - 1, height - 1, 18, 18)
        g2.color = Palette.cardBorder
        g2.drawRoundRect(0, 0, width - 1, height - 1, 18, 18)
        if (values.size < 2) {
            g2.font = Fonts.plain(15); g2.color = Palette.textSecondary
            g2.drawString("Za mało danych do wykresu", 20, height / 2)
            return
        }
        val left = 62; val right = 16; val top = 16; val bottom = 34
        val lo0 = values.min(); val hi0 = values.max()
        val pad = max((hi0 - lo0) * 0.12, 0.5)
        val lo = lo0 - pad; val hi = hi0 + pad
        fun px(i: Int) = left + (i * (width - left - right).toDouble() / (values.size - 1)).toInt()
        fun py(v: Double) = top + ((hi - v) / (hi - lo) * (height - top - bottom)).toInt()
        g2.font = Fonts.plain(12)
        for (k in 0..3) {
            val v = lo + (hi - lo) * k / 3
            val y = py(v)
            g2.color = Color(0xEDF3F1); g2.drawLine(left, y, width - right, y)
            g2.color = Palette.textSecondary
            g2.drawString(fmt(v) + if (k == 3) " $unit" else "", 8, y + 4)
        }
        g2.color = Palette.accent
        g2.stroke = BasicStroke(2.4f)
        for (i in 1 until values.size) g2.drawLine(px(i - 1), py(values[i - 1]), px(i), py(values[i]))
        if (values.size <= 40) for (i in values.indices) g2.fillOval(px(i) - 4, py(values[i]) - 4, 8, 8)
        g2.color = Palette.textSecondary
        if (labels.size >= 2) {
            g2.drawString(labels.first(), left, height - 10)
            val lw = g2.fontMetrics.stringWidth(labels.last())
            g2.drawString(labels.last(), width - right - lw, height - 10)
        }
    }

    private fun fmt(v: Double) = if (kotlin.math.abs(v) >= 100) "%.0f".format(v) else "%.1f".format(v)
}
