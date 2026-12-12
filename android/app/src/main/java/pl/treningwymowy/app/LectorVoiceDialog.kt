package pl.treningwymowy.app

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat

/**
 * Wybór głosu lektora: głos systemowy (np. Google) albo naturalne głosy Piper – pobierane raz
 * (ok. 20 MB), potem działają bez internetu. [onChange] – po zmianie głosu (np. odtworzenie lektora i próbka).
 */
object LectorVoiceDialog {

    /** Pakiet silnika do TextToSpeech(...): nasz silnik Piper, gdy wybrano pobrany głos; null = domyślny systemowy. */
    fun engine(ctx: Context): String? = if (PiperVoices.selected(ctx) != null) ctx.packageName else null

    fun show(act: Activity, onChange: () -> Unit) {
        val handler = Handler(Looper.getMainLooper())
        val d = act.resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        val list = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(8), dp(18), dp(8)) }
        var closed = false
        val downloading = HashMap<String, Int>()   // id → procent
        lateinit var rebuild: () -> Unit

        fun text(t: String, size: Float, secondary: Boolean = false) = TextView(act).apply {
            text = t; textSize = size
            setTextColor(ContextCompat.getColor(act, if (secondary) R.color.text_secondary else R.color.text))
        }
        fun smallButton(t: String, onClick: () -> Unit) = Button(act).apply {
            text = t; isAllCaps = false; textSize = 14f
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { marginEnd = dp(8) }
            setOnClickListener { onClick() }
        }
        val radios = ArrayList<RadioButton>()

        fun choose(id: String) {
            PiperVoices.select(act, id)
            onChange()
            rebuild()
        }

        rebuild = {
            list.removeAllViews(); radios.clear()
            list.addView(text(tr("Naturalne głosy Piper brzmią dużo lepiej niż zwykły lektor. Każdy pobiera się raz " +
                "(ok. 20 MB, najlepiej przez Wi-Fi) i potem działa bez internetu. Po wybraniu głosu usłyszysz próbkę.",
                "Natural Piper voices sound much better than the standard narrator. Each one downloads once " +
                "(about 20 MB, Wi-Fi is best) and then works offline. After choosing a voice you will hear a sample."), 15f))
            val sel = PiperVoices.selected(act)?.id ?: ""
            fun radio(label: String, checked: Boolean, enabled: Boolean, onPick: () -> Unit) = RadioButton(act).apply {
                text = label; textSize = 17f; isChecked = checked; isEnabled = enabled
                setPadding(paddingLeft, dp(6), paddingRight, dp(6))
                setOnClickListener { radios.forEach { r -> if (r !== this) r.isChecked = false }; onPick() }
                radios += this
            }
            list.addView(radio(tr("Głos systemowy (ustawienia Androida)", "System voice (Android settings)"), sel.isEmpty(), true) { choose("") }.apply {
                (layoutParams as? LinearLayout.LayoutParams)?.topMargin = dp(10)
            })
            for (v in PiperVoices.ALL) {
                val inst = PiperVoices.installed(act, v)
                list.addView(radio(tr("${v.name} – głos ${v.about}", "${v.name} – ${v.about} voice"), sel == v.id, inst) { choose(v.id) })
                val row = LinearLayout(act).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(32), 0, 0, dp(6)) }
                val pct = downloading[v.id]
                when {
                    pct != null -> {
                        row.addView(ProgressBar(act, null, android.R.attr.progressBarStyleHorizontal).apply {
                            max = 100; progress = pct
                            layoutParams = LinearLayout.LayoutParams(dp(160), ViewGroup.LayoutParams.WRAP_CONTENT)
                        })
                        row.addView(text(tr("  pobieram… $pct%", "  downloading… $pct%"), 14f, true))
                    }
                    inst -> row.addView(smallButton(tr("Usuń", "Delete")) {
                        AlertDialog.Builder(act).setMessage(tr("Usunąć głos ${v.name}? Można go później pobrać ponownie.", "Delete the voice ${v.name}? You can download it again later."))
                            .setPositiveButton(tr("Usuń", "Delete")) { _, _ -> PiperVoices.delete(act, v); onChange(); rebuild() }
                            .setNegativeButton(tr("Anuluj", "Cancel"), null).show()
                    })
                    else -> row.addView(smallButton(tr("Pobierz (${v.sizeMb} MB)", "Download (${v.sizeMb} MB)")) {
                        downloading[v.id] = 0; rebuild()
                        Thread {
                            val r = runCatching {
                                PiperVoices.download(act, v, { done, total ->
                                    if (total > 0) handler.post {
                                        val p = (done * 100 / total).toInt()
                                        if (downloading[v.id] != p) { downloading[v.id] = p; if (!closed) rebuild() }
                                    }
                                }, { closed || act.isFinishing })
                            }
                            handler.post {
                                downloading.remove(v.id)
                                if (closed || act.isFinishing) return@post
                                r.onSuccess { choose(v.id) }
                                    .onFailure { e ->
                                        AlertDialog.Builder(act).setTitle(tr("Nie udało się pobrać", "Download failed"))
                                            .setMessage(tr("Głos ${v.name}: ", "Voice ${v.name}: ") + (e.message ?: tr("brak połączenia", "no connection")))
                                            .setPositiveButton("OK", null).show()
                                        rebuild()
                                    }
                            }
                        }.start()
                    })
                }
                list.addView(row)
            }
            list.addView(text(tr("Głosy Piper (licencje otwarte) działają przez silnik sherpa-onnx. Można ich też używać " +
                "w innych aplikacjach: Ustawienia Androida → Zamiana tekstu na mowę → silnik „LepszaMowa”.",
                "Piper voices (open licences) run on the sherpa-onnx engine. You can also use them " +
                "in other apps: Android settings → Text-to-speech output → engine “Better Speech”."), 13f, true).apply {
                setPadding(0, dp(8), 0, 0)
            })
        }
        rebuild()
        AlertDialog.Builder(act)
            .setTitle(tr("Głos lektora", "Narrator voice"))
            .setView(ScrollView(act).apply { addView(list) })
            .setPositiveButton(tr("Zamknij", "Close"), null)
            .setOnDismissListener { closed = true }
            .show()
    }
}
