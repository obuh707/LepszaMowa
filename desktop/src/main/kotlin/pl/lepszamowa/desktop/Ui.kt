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
import kotlin.math.ln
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

/**
 * Etykieta HTML, która zawija tekst do szerokości okna (a nie do stałej liczby pikseli).
 * Szerokość bierze z przewijanej kolumny ekranu ([Column]) minus marginesy kart po drodze;
 * poza kolumną (np. w okienkach dialogowych) używa [fallbackWidth]. Bardzo długie linie są
 * ograniczone do [maxWidth] – łatwiej się czyta.
 */
open class WrapLabel(text: String = "") : JLabel(text) {
    var fallbackWidth = 0
    var maxWidth = 1300

    private fun available(): Int = contentWidth(this).let { if (it > 0) it else fallbackWidth }

    override fun getPreferredSize(): Dimension {
        if (isPreferredSizeSet) return super.getPreferredSize()
        val v = getClientProperty(javax.swing.plaf.basic.BasicHTML.propertyKey) as? javax.swing.text.View
            ?: return super.getPreferredSize()
        val ins = insets
        val limit = available().let { if (it <= 0) fallbackWidth else it }.coerceAtMost(maxWidth)
        // szerokość tekstu w jednej linii (widok HTML pamięta ostatnie zawinięcie – najpierw „rozwijamy” go)
        v.setSize(100_000f, 0f)
        val natural = kotlin.math.ceil(v.getPreferredSpan(javax.swing.text.View.X_AXIS)).toInt() + ins.left + ins.right
        val w = if (limit > 40) minOf(natural, limit) else natural
        v.setSize((w - ins.left - ins.right).toFloat(), 0f)
        val h = kotlin.math.ceil(v.getPreferredSpan(javax.swing.text.View.Y_AXIS)).toInt()
        return Dimension(w, h + ins.top + ins.bottom)
    }

    override fun getMaximumSize(): Dimension = preferredSize
}

/** Komórka o z góry ustalonej szerokości (np. w [CardGrid]) – tekst w środku zawija się do niej, a nie do okna. */
interface FixedWidth { val fixedWidth: Int }

/**
 * Szerokość, jaką ma do dyspozycji [comp]: najbliższa komórka [FixedWidth] albo kolumna ekranu ([Column]),
 * minus marginesy kontenerów po drodze. 0 – nieznana (np. okno dialogowe).
 */
fun contentWidth(comp: Component): Int {
    var extra = 0
    var c: java.awt.Container? = comp.parent
    while (c != null) {
        if (c is FixedWidth && c.fixedWidth > 0) return c.fixedWidth - c.insets.left - c.insets.right - extra
        if (c is Column) return c.width - c.insets.left - c.insets.right - extra
        extra += c.insets.left + c.insets.right
        c = c.parent
    }
    return 0
}

/**
 * Karty wyników obok siebie: tyle kolumn, ile się zmieści (karta ≥ [minCell] px, najwyżej [maxCols]);
 * karty w jednym rzędzie mają równą wysokość.
 */
class CardGrid(private val minCell: Int = 300, private val maxCols: Int = 3, private val gapPx: Int = 12) : JPanel(null) {
    private class Cell(content: JComponent) : JPanel(BorderLayout()), FixedWidth {
        override var fixedWidth = 0
        init { isOpaque = false; add(content, BorderLayout.CENTER) }
    }

    init { isOpaque = false; alignmentX = Component.LEFT_ALIGNMENT }

    fun addCard(card: JComponent) { card.maximumSize = null; add(Cell(card)) }

    private fun avail() = contentWidth(this).let { if (it > 0) it else if (width > 0) width else 900 }
    private fun cols(w: Int) = ((w + gapPx) / (minCell + gapPx)).coerceIn(1, maxCols).coerceAtMost(componentCount.coerceAtLeast(1))
    private fun cellW(w: Int, n: Int) = (w - (n - 1) * gapPx) / n

    /** Wysokości rzędów przy szerokości [w] (ustawia też szerokość komórek, żeby tekst dobrze się zawinął). */
    private fun rows(w: Int): List<Int> {
        val n = cols(w); val cw = cellW(w, n)
        components.forEach { c ->
            val cell = c as Cell
            if (cell.fixedWidth != cw) { cell.fixedWidth = cw; invalidateDown(cell) }   // zapamiętane rozmiary są już nieaktualne
        }
        return components.toList().chunked(n).map { r -> r.maxOf { it.preferredSize.height } }
    }

    override fun getPreferredSize(): Dimension {
        val w = avail()
        val r = rows(w)
        return Dimension(w, r.sum() + (r.size - 1).coerceAtLeast(0) * gapPx)
    }
    override fun getMaximumSize(): Dimension = Dimension(Int.MAX_VALUE, preferredSize.height)
    override fun getMinimumSize(): Dimension = Dimension(minCell, preferredSize.height)

    override fun doLayout() {
        val n = cols(width); val cw = cellW(width, n)
        val r = rows(width)
        var y = 0
        components.toList().chunked(n).forEachIndexed { ri, row ->
            row.forEachIndexed { i, c -> c.setBounds(i * (cw + gapPx), y, cw, r[ri]) }
            y += r[ri] + gapPx
        }
    }
}

private fun invalidateDown(c: java.awt.Container) {
    c.invalidate()
    for (k in c.components) if (k is java.awt.Container) invalidateDown(k)
}

/** Tekst z zawijaniem (HTML w JLabel). [width] – szerokość zawijania tylko poza ekranem z kolumną (dialogi). */
fun wrapLabel(text: String, size: Int = 17, color: Color = Palette.text, bold: Boolean = false, width: Int = 0): JLabel =
    WrapLabel().apply {
        font = if (bold) Fonts.bold(size) else Fonts.plain(size)
        foreground = color
        fallbackWidth = width
        setHtml(text, width)
        alignmentX = Component.LEFT_ALIGNMENT
    }

fun JLabel.setHtml(text: String, width: Int = 0) {
    val esc = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>")
    if (this is WrapLabel) {
        if (width > 0) fallbackWidth = width
        this.text = "<html>$esc</html>"
    } else this.text = if (width > 0) "<html><div style='width:${width}px'>$esc</div></html>" else "<html>$esc</html>"
}

/** Surowy HTML (np. kolorowane słowa), zawijany do szerokości okna. */
fun htmlLabel(html: String, size: Int = 18, width: Int = 0): JLabel = WrapLabel().apply {
    font = Fonts.plain(size)
    foreground = Palette.text
    fallbackWidth = width
    text = "<html>$html</html>"
    alignmentX = Component.LEFT_ALIGNMENT
}

fun escape(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

/** Zaokrąglony przycisk: główny (turkusowy) albo zwykły (biały z obwódką). */
class RoundButton(text: String, val primary: Boolean = false, size: Int = 17) : JButton(text) {
    /** ▶ i ⏸ nie ma w czcionce Segoe UI (wychodzi pusty kwadrat) – zamieniamy na znaki, które są. */
    override fun setText(text: String?) {
        super.setText(text?.replace("▶", "►")?.replace("⏸", "||")?.replace("⏹", "■"))
    }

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

/** Spokojne kolory sekcji – ikony i paski kafelków. */
object Hues {
    val TEAL = Color(0x0F6E56) to Color(0xE1F5EE)
    val BLUE = Color(0x2F5F9E) to Color(0xE5EEF9)
    val VIOLET = Color(0x6B4FA0) to Color(0xEFE9F8)
    val AMBER = Color(0x9A5B00) to Color(0xFBF0DC)
    val ROSE = Color(0xA3485A) to Color(0xF9E6EA)
    val GREEN = Color(0x3D7A2A) to Color(0xE8F3E1)
    val ALL = listOf(TEAL, BLUE, VIOLET, AMBER, ROSE, GREEN)
}

/** Znaczek kafelka: emoji (jednobarwne, w kolorze sekcji), gdy Windows ma czcionkę emoji – inaczej znak zastępczy. */
object Glyphs {
    private val emojiFamily: String? by lazy {
        val names = GraphicsEnvironment.getLocalGraphicsEnvironment().availableFontFamilyNames.toSet()
        listOf("Segoe UI Emoji", "Segoe UI Symbol", "Noto Emoji").firstOrNull { it in names }
    }

    /** Czcionka i tekst znaczka: [icon] jeśli da się go wyświetlić, inaczej [fallback]. */
    fun pick(icon: String, fallback: String, size: Int): Pair<Font, String> {
        val clean = icon.replace("\uFE0F", "")
        if (clean.isNotEmpty()) {
            val f = Font(Fonts.family, Font.BOLD, size)
            if (clean.codePoints().allMatch { it < 0x1F000 } && f.canDisplayUpTo(clean) == -1) return f to clean
            emojiFamily?.let { fam ->
                val ef = Font(fam, Font.PLAIN, size)
                if (ef.canDisplayUpTo(clean) == -1) return ef to clean
            }
        }
        return Font(Fonts.family, Font.BOLD, size) to fallback
    }
}

/** Kwadrat z zaokrąglonymi rogami i znaczkiem w środku. */
class Badge(icon: String, fallback: String, private val hue: Pair<Color, Color>, private val box: Int) : JComponent() {
    private val glyph = Glyphs.pick(icon, fallback, (box * 0.48).toInt())
    init { preferredSize = Dimension(box, box); minimumSize = preferredSize; maximumSize = preferredSize }
    override fun paintComponent(g: Graphics) {
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        g2.color = hue.second
        g2.fillRoundRect(0, 0, box, box, box / 3, box / 3)
        g2.color = hue.first
        g2.font = glyph.first
        val fm = g2.fontMetrics
        val t = glyph.second
        g2.drawString(t, (box - fm.stringWidth(t)) / 2, (box - fm.height) / 2 + fm.ascent)
        g2.dispose()
    }
}

/**
 * Kafelek: znaczek w kolorze sekcji, tytuł i krótki opis (do 2–3 linii).
 * [big] – duży kafelek ekranu głównego (znaczek nad tytułem). Najechanie myszą: lekkie „uniesienie” i obwódka.
 */
class Tile(
    icon: String, title: String, sub: String,
    private val hue: Pair<Color, Color> = Hues.TEAL,
    val big: Boolean = true,
    onClick: () -> Unit
) : JPanel() {
    private var hover = false
    private var pressed = false
    private val arc = 22

    init {
        isOpaque = false
        isFocusable = true
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        toolTipText = sub.takeIf { it.isNotEmpty() }
        val titleL = JLabel("<html>${escape(title)}</html>").apply { font = Fonts.bold(if (big) 21 else 17); foreground = Palette.text }
        val subL = JLabel("<html>${escape(if (big) sub else shortSub(sub))}</html>").apply {
            font = Fonts.plain(if (big) 15 else 13); foreground = Palette.textSecondary; verticalAlignment = SwingConstants.TOP
        }
        val badge = Badge(icon, title.take(1).uppercase(), hue, if (big) 58 else 44)
        if (big) {
            layout = BorderLayout(0, 12)
            border = BorderFactory.createEmptyBorder(22, 24, 20, 22)
            add(badge.wrapLeft(), BorderLayout.NORTH)
            add(JPanel(BorderLayout(0, 4)).apply { isOpaque = false; add(titleL, BorderLayout.NORTH); add(subL, BorderLayout.CENTER) }, BorderLayout.CENTER)
        } else {
            layout = BorderLayout(14, 0)
            border = BorderFactory.createEmptyBorder(14, 20, 12, 14)
            add(JPanel(BorderLayout()).apply { isOpaque = false; add(badge, BorderLayout.NORTH) }, BorderLayout.WEST)
            add(JPanel(BorderLayout(0, 3)).apply { isOpaque = false; add(titleL, BorderLayout.NORTH); add(subL, BorderLayout.CENTER) }, BorderLayout.CENTER)
        }
        val ma = object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) { onClick() }
            override fun mousePressed(e: MouseEvent) { pressed = true; repaint() }
            override fun mouseReleased(e: MouseEvent) { pressed = false; repaint() }
            override fun mouseEntered(e: MouseEvent) { hover = true; repaint() }
            override fun mouseExited(e: MouseEvent) { hover = false; pressed = false; repaint() }
        }
        addMouseListener(ma)
        // klawiatura: Tab między kafelkami, Enter / spacja otwiera
        addKeyListener(object : java.awt.event.KeyAdapter() {
            override fun keyPressed(e: java.awt.event.KeyEvent) {
                if (e.keyCode == java.awt.event.KeyEvent.VK_ENTER || e.keyCode == java.awt.event.KeyEvent.VK_SPACE) onClick()
            }
        })
        addFocusListener(object : java.awt.event.FocusAdapter() {
            override fun focusGained(e: java.awt.event.FocusEvent) = repaint()
            override fun focusLost(e: java.awt.event.FocusEvent) = repaint()
        })
    }

    /** Opis na kafelek: pierwsze zdanie, najwyżej ok. 95 znaków (całość w dymku po najechaniu). */
    private fun shortSub(t: String): String {
        // koniec zdania: słowo z min. 3 liter + . ! ? i wielka litera dalej (bez cięcia na „ok. 20”, „f! f!”)
        val first = t.split(Regex("(?<=\\p{Ll}{3}[.!?])\\s+(?=[\\p{Lu}„])")).first()
        return if (first.length <= 95) first else first.take(92).substringBeforeLast(' ') + "…"
    }

    private fun JComponent.wrapLeft() = JPanel(BorderLayout()).apply { isOpaque = false; add(this@wrapLeft, BorderLayout.WEST) }

    override fun paintComponent(g: Graphics) {
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        val lift = if (hover && !pressed) 2 else 0
        val w = width - 7; val h = height - 7
        // miękki cień
        val shadow = if (hover) 5 else 3
        for (i in shadow downTo 1) {
            g2.color = Color(23, 48, 43, if (hover) 10 else 7)
            g2.fillRoundRect(3 - i / 2, 3 + i - lift, w + i, h + i / 2, arc + i, arc + i)
        }
        g2.color = if (pressed) hue.second else Palette.surface
        g2.fillRoundRect(2, 2 - lift, w, h, arc, arc)
        // pasek w kolorze sekcji
        g2.clip = java.awt.geom.RoundRectangle2D.Float(2f, (2 - lift).toFloat(), w.toFloat(), h.toFloat(), arc.toFloat(), arc.toFloat())
        g2.color = hue.first
        if (big) g2.fillRect(2, 2 - lift, w, 6) else g2.fillRect(2, 2 - lift, 6, h)
        g2.clip = null
        g2.color = if (hover || isFocusOwner) hue.first else Palette.cardBorder
        g2.stroke = BasicStroke(if (hover || isFocusOwner) 1.8f else 1.2f)
        g2.drawRoundRect(2, 2 - lift, w, h, arc, arc)
        g2.dispose()
    }

    override fun paintChildren(g: Graphics) {
        val lift = if (hover && !pressed) 2 else 0
        g.translate(0, -lift); super.paintChildren(g); g.translate(0, lift)
    }
}

/**
 * Siatka kafelków dopasowana do szerokości okna: tyle kolumn, ile się zmieści (kafelek ≥ [minTile] px,
 * najwyżej [maxCols]), każdy kafelek tej samej wysokości [tileHeight].
 */
class TileGrid(private val minTile: Int = 300, private val maxCols: Int = 4, private val tileHeight: Int = 112,
               private val gapPx: Int = 14) : JPanel(null) {
    init { isOpaque = false; alignmentX = Component.LEFT_ALIGNMENT }

    private fun avail(): Int = contentWidth(this).let { if (it > 0) it else if (width > 0) width else 1000 }

    private fun cols(w: Int) = ((w + gapPx) / (minTile + gapPx)).coerceIn(1, maxCols)

    override fun getPreferredSize(): Dimension {
        val w = avail().coerceAtLeast(minTile)
        val rows = (componentCount + cols(w) - 1) / cols(w)
        return Dimension(w, rows * tileHeight + (rows - 1).coerceAtLeast(0) * gapPx + 6)
    }
    override fun getMaximumSize(): Dimension = Dimension(Int.MAX_VALUE, preferredSize.height)
    override fun getMinimumSize(): Dimension = Dimension(minTile, preferredSize.height)

    override fun doLayout() {
        val n = cols(width)
        val tw = (width - (n - 1) * gapPx) / n
        components.forEachIndexed { i, c ->
            c.setBounds((i % n) * (tw + gapPx), (i / n) * (tileHeight + gapPx), tw, tileHeight)
        }
    }
}

/** Nagłówek sekcji menu: tytuł w kolorze i (opcjonalnie) jedno zdanie opisu. */
fun sectionHeader(title: String, info: String = "", hue: Pair<Color, Color> = Hues.TEAL): JComponent =
    JPanel().apply {
        layout = BoxLayout(this, BoxLayout.Y_AXIS)
        isOpaque = false
        alignmentX = Component.LEFT_ALIGNMENT
        add(JLabel(title).apply { font = Fonts.bold(20); foreground = hue.first; alignmentX = Component.LEFT_ALIGNMENT })
        if (info.isNotEmpty()) { add(Box.createVerticalStrut(2)); add(wrapLabel(info, 14, Palette.textSecondary)) }
        add(Box.createVerticalStrut(10))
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

/**
 * FlowLayout, który po zawinięciu do kolejnych linii podaje prawdziwą wysokość
 * (zwykły FlowLayout liczy wysokość jednej linii, więc zawinięte przyciski znikały).
 */
class WrapLayout(align: Int = LEFT, hgap: Int = 10, vgap: Int = 4) : FlowLayout(align, hgap, vgap) {
    override fun preferredLayoutSize(target: java.awt.Container) = size(target, true)
    override fun minimumLayoutSize(target: java.awt.Container) = size(target, false).apply { width -= hgap + 1 }

    private fun size(target: java.awt.Container, preferred: Boolean): Dimension = synchronized(target.treeLock) {
        var w = target.size.width
        var c: java.awt.Container? = target
        while (w == 0 && c?.parent != null) { c = c.parent; w = c.size.width }
        if (w == 0) w = Int.MAX_VALUE
        val ins = target.insets
        val maxW = w - (ins.left + ins.right + hgap * 2)
        val dim = Dimension(0, 0)
        var rowW = 0; var rowH = 0
        for (m in target.components) {
            if (!m.isVisible) continue
            val d = if (preferred) m.preferredSize else m.minimumSize
            if (rowW + d.width > maxW && rowW > 0) {
                dim.width = maxOf(dim.width, rowW); dim.height += rowH + vgap; rowW = 0; rowH = 0
            }
            if (rowW != 0) rowW += hgap
            rowW += d.width; rowH = maxOf(rowH, d.height)
        }
        dim.width = maxOf(dim.width, rowW); dim.height += rowH
        dim.width += ins.left + ins.right + hgap * 2
        dim.height += ins.top + ins.bottom + vgap * 2
        val scroll = javax.swing.SwingUtilities.getAncestorOfClass(javax.swing.JScrollPane::class.java, target)
        if (scroll != null && target.isValid) dim.width -= hgap + 1
        dim
    }
}

fun row(vararg items: Component, gap: Int = 10): JPanel = Compact(WrapLayout(FlowLayout.LEFT, gap, 4)).apply {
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
        if (showPitch) {
            // ton: 70–450 Hz w skali logarytmicznej (jak w telefonie) – stała skala z opisanymi liniami
            val top = 6.0; val bottom = (y0 - 8).toDouble()
            if (bottom - top < 40) return
            val lo = ln(70.0); val hi = ln(450.0)
            fun y(hz: Double) = (bottom - (bottom - top) * ((ln(hz) - lo) / (hi - lo)).coerceIn(0.0, 1.0)).toInt()
            g2.font = Fonts.plain(11)
            for (hz in listOf(100, 150, 200, 300)) {
                val yy = y(hz.toDouble())
                g2.color = Color(0xDDE8E5)
                g2.stroke = BasicStroke(1f)
                g2.drawLine(44, yy, w, yy)
                g2.color = Palette.textSecondary
                g2.drawString("$hz Hz", 0, yy + 4)
            }
            g2.color = Palette.accentDark
            g2.stroke = BasicStroke(2.2f)
            var prev: Pair<Int, Int>? = null
            pitch.forEachIndexed { i, hz ->
                // pojedynczy punkt między przerwami to zwykle trzask, nie głos
                val isolated = pitch.getOrElse(i - 1) { 0.0 } <= 0 && pitch.getOrElse(i + 1) { 0.0 } <= 0
                if (hz <= 0 || isolated) { prev = null; return@forEachIndexed }
                val px = 48 + (i * (w - 48) / 150.0).toInt()
                val py = y(hz)
                prev?.let { (ax, ay) -> g2.drawLine(ax, ay, px, py) }
                prev = px to py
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
