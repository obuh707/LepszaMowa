package pl.treningwymowy.app

import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/**
 * Materiały dodatkowe: import pakietów (plików JSON, np. ze słowami i zdaniami z własnych książek)
 * i wybór ćwiczeń, do których każdy pakiet dokłada treści. Pakiety są tylko w pamięci tego telefonu.
 */
class MaterialsActivity : AppCompatActivity() {

    private lateinit var root: LinearLayout
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun color(r: Int) = ContextCompat.getColor(this, r)

    private val picker = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) importAll(uris)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "Materiały dodatkowe"
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(24))
        }
        setContentView(ScrollView(this).apply { setBackgroundColor(color(R.color.bg)); addView(root) })
        SystemBars.apply(this)
        show()
    }

    private fun text(t: CharSequence, size: Float, c: Int = R.color.text, bold: Boolean = false, top: Int = 0, parent: LinearLayout = root) =
        TextView(this).apply {
            text = t; textSize = size; setTextColor(color(c))
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(top), 0, dp(4))
            parent.addView(this)
        }

    private fun button(label: String, primary: Boolean = false, parent: LinearLayout = root, onClick: () -> Unit) =
        (if (primary) Button(this, null, 0, R.style.PrimaryButton) else Button(this)).apply {
            text = label; textSize = 17f; isAllCaps = false
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setPadding(dp(16), 0, dp(16), 0)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56)).apply { topMargin = dp(8) }
            setOnClickListener { onClick() }
            parent.addView(this)
        }

    private fun show() {
        root.removeAllViews()
        text("Materiały dodatkowe", 22f, R.color.accent, bold = true)
        text("Tu możesz dodać własne słowa, zdania, łamańce i teksty – np. przygotowane z książek, które masz. " +
            "Pakiet to plik .json w formacie Lepszej Mowy. Treści zostają tylko na tym telefonie: aplikacja ich nie wysyła " +
            "i nie udostępnia. Importuj tylko materiały, z których możesz korzystać (np. na własny użytek).",
            15f, R.color.text_secondary)
        button("📥  Importuj pakiet (plik .json)", primary = true) { picker.launch(arrayOf("application/json", "text/*", "application/octet-stream")) }

        val packs = Materials.packs
        if (packs.isEmpty()) text("Brak zaimportowanych pakietów.", 17f, top = 16)
        for (p in packs) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_card)
                setPadding(dp(14), dp(12), dp(14), dp(12))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    .apply { topMargin = dp(14) }
            }
            text("📚 ${p.title}", 19f, R.color.accent_dark, bold = true, parent = card)
            if (p.author.isNotEmpty()) text(p.author, 15f, R.color.text_secondary, parent = card)
            text(p.summary(), 14f, R.color.text_secondary, parent = card)
            if (p.note.isNotEmpty()) text(p.note, 13f, R.color.text_secondary, parent = card)
            text("Dodawaj do ćwiczeń:", 16f, bold = true, top = 6, parent = card)
            for (t in p.targets) card.addView(CheckBox(this).apply {
                text = "${t.label}  (${p.count(t)})"
                textSize = 16f
                isChecked = Materials.isEnabled(p.id, t)
                setOnCheckedChangeListener { _, on -> Materials.setEnabled(p.id, t, on) }
            })
            button("🗑  Usuń pakiet", parent = card) {
                AlertDialog.Builder(this).setTitle("Usunąć „${p.title}”?")
                    .setMessage("Treści z tego pakietu znikną z ćwiczeń. Wyniki w historii zostaną. Pakiet można zaimportować ponownie.")
                    .setPositiveButton("Usuń") { _, _ -> Materials.remove(p.id); show() }
                    .setNegativeButton("Anuluj", null).show()
            }
            root.addView(card)
        }
        for ((file, err) in Materials.loadErrors) text("⚠ Nie udało się wczytać $file: $err", 14f, R.color.warn, top = 8)
        text("Gdzie trafiają treści: nowe zestawy – w „Słowa i zdania” → wybór zestawu (oznaczone 📚); łamańce, teksty, " +
            "szeregi, zdania do emocji i pół wdechu – w ćwiczeniach głosu; dodatki do głosek – w „Drabince głoski”.",
            14f, R.color.text_secondary, top = 16)
    }

    private fun importAll(uris: List<Uri>) {
        val ok = ArrayList<String>()
        val bad = ArrayList<String>()
        for (u in uris) {
            try {
                val txt = contentResolver.openInputStream(u)?.use { it.readBytes().toString(Charsets.UTF_8) }
                    ?: throw IllegalArgumentException("Nie można otworzyć pliku.")
                val p = Materials.import(txt)
                ok += "„${p.title}” – ${p.summary()}"
            } catch (e: Exception) {
                bad += "${u.lastPathSegment ?: "plik"}: ${e.message}"
            }
        }
        show()
        AlertDialog.Builder(this)
            .setTitle(if (bad.isEmpty()) "Zaimportowano" else if (ok.isEmpty()) "Nie udało się" else "Zaimportowano częściowo")
            .setMessage((ok.map { "✓ $it" } + bad.map { "✗ $it" }).joinToString("\n\n"))
            .setPositiveButton("OK", null)
            .show()
    }
}
