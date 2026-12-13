package pl.treningwymowy.app

import android.Manifest
import android.app.Dialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Rozmowa i porady: tablica liter, „powiedz za mnie”, sygnały rozmowy z licznikiem prób,
 * zasady „zanim zaczniesz mówić”, „mów dużo · głośno · krótko”, porady dla rodziny
 * i lista kontrolna otoczenia i postawy (z pomiarem szumu w pokoju).
 */
class CommunicationActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    companion object {
        /** Otwórz od razu listę kontrolną (przed sesją ćwiczeń) – po „Gotowe” wynik RESULT_OK. */
        const val EXTRA_CHECKLIST = "checklist"
    }

    private enum class Screen { MENU, BOARD, SAY, SIGNALS, RULES, CLEAR, FAMILY, CHECKLIST }

    private lateinit var root: LinearLayout
    private lateinit var tts: TextToSpeech
    private var ttsReady = false
    private var screen = Screen.MENU
    private var fromSession = false

    // tablica liter
    private var spelling = true
    private val spelled = StringBuilder()
    private var boardDisplay: TextView? = null

    // licznik prób
    private var tries = 0
    private var triesView: TextView? = null
    private var helpBox: LinearLayout? = null

    // pomiar szumu
    private var recorder: VoiceRecorder? = null

    private val prefs get() = getSharedPreferences("communication", MODE_PRIVATE)
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun color(r: Int) = ContextCompat.getColor(this, r)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "Rozmowa i porady"
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(24))
        }
        setContentView(ScrollView(this).apply { setBackgroundColor(color(R.color.bg)); addView(root) })
        SystemBars.apply(this)
        tts = TextToSpeech(this, this, LectorVoiceDialog.engine(this))
        fromSession = intent.getBooleanExtra(EXTRA_CHECKLIST, false)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (screen == Screen.MENU || fromSession) finish() else show(Screen.MENU)
            }
        })
        show(if (fromSession) Screen.CHECKLIST else Screen.MENU)
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        tts.setLanguage(Locale("pl", "PL"))
        tts.setSpeechRate(0.9f)
        ttsReady = true
    }

    private fun speak(t: String) {
        if (ttsReady && t.isNotBlank()) tts.speak(t, TextToSpeech.QUEUE_FLUSH, null, "comm")
    }

    // ------------------------------------------------------------------ widoki

    private fun text(t: CharSequence, size: Float, c: Int = R.color.text, bold: Boolean = false, top: Int = 0,
                     center: Boolean = false, parent: LinearLayout = root) =
        TextView(this).apply {
            text = t; textSize = size; setTextColor(color(c))
            if (bold) setTypeface(typeface, Typeface.BOLD)
            if (center) gravity = Gravity.CENTER
            setPadding(0, dp(top), 0, dp(4))
            parent.addView(this)
        }

    private fun button(label: String, primary: Boolean = false, height: Int = 60, parent: LinearLayout = root, onClick: () -> Unit) =
        (if (primary) Button(this, null, 0, R.style.PrimaryButton) else Button(this)).apply {
            text = label; textSize = 18f; isAllCaps = false
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setPadding(dp(16), 0, dp(16), 0)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(height)).apply { topMargin = dp(8) }
            setOnClickListener { onClick() }
            parent.addView(this)
        }

    private fun row(items: Array<Pair<String, () -> Unit>>, height: Int = 56, parent: LinearLayout = root): LinearLayout {
        val r = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = dp(6) }
        }
        items.forEachIndexed { i, (label, action) ->
            r.addView(Button(this).apply {
                text = label; textSize = 17f; isAllCaps = false
                setOnClickListener { action() }
                layoutParams = LinearLayout.LayoutParams(0, dp(height), 1f).apply { if (i > 0) marginStart = dp(6) }
            })
        }
        parent.addView(r)
        return r
    }

    private fun card(title: String, body: String) {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = dp(8) }
        }
        text(title, 18f, R.color.accent_dark, bold = true, parent = c)
        text(body, 16f, parent = c)
        root.addView(c)
    }

    /** Duży napis dla rozmówcy (na cały ekran); dotknięcie zamyka. */
    private fun showBig(t: String, read: Boolean = prefs.getBoolean("readSignals", true)) {
        if (read) speak(t)
        val d = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        d.setContentView(TextView(this).apply {
            text = t
            textSize = if (t.length <= 3) 140f else if (t.length < 30) 46f else 34f
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(color(R.color.text))
            setBackgroundColor(color(R.color.bg))
            setPadding(dp(24), dp(24), dp(24), dp(24))
            setOnClickListener { d.dismiss() }
        })
        d.show()
    }

    private fun share(subject: String, body: String) {
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }, "Udostępnij"))
    }

    // ------------------------------------------------------------------ ekrany

    private fun show(s: Screen) {
        stopNoise()
        screen = s
        root.removeAllViews()
        boardDisplay = null; triesView = null; helpBox = null
        when (s) {
            Screen.MENU -> menu()
            Screen.BOARD -> board()
            Screen.SAY -> say()
            Screen.SIGNALS -> signals()
            Screen.RULES -> rules()
            Screen.CLEAR -> clear()
            Screen.FAMILY -> family()
            Screen.CHECKLIST -> checklist()
        }
        (root.parent as? ScrollView)?.scrollTo(0, 0)
    }

    private fun menu() {
        text("Narzędzia do rozmowy", 20f, R.color.accent, bold = true)
        button("🔤  Tablica liter – pierwsza litera, literowanie, tak/nie") { show(Screen.BOARD) }
        button("🗣  Powiedz za mnie – telefon przeczyta") { show(Screen.SAY) }
        button("📣  Sygnały rozmowy i licznik prób") { show(Screen.SIGNALS) }
        text("Porady", 20f, R.color.accent, bold = true, top = 16)
        button("✋  Zanim zaczniesz mówić") { show(Screen.RULES) }
        button("💪  Mów DUŻO · GŁOŚNO · KRÓTKO") { show(Screen.CLEAR) }
        button("👪  Porady dla rodziny i rozmówców") { show(Screen.FAMILY) }
        button("✅  Lista kontrolna: otoczenie i postawa") { show(Screen.CHECKLIST) }
    }

    // --- tablica liter ---

    private fun board() {
        text("Tablica liter", 20f, R.color.accent, bold = true)
        val mode = row(height = 50, items = arrayOf(
            (if (spelling) "✓ Literowanie" else "Literowanie") to { spelling = true; spelled.clear(); show(Screen.BOARD) },
            (if (!spelling) "✓ Pierwsza litera" else "Pierwsza litera") to { spelling = false; spelled.clear(); show(Screen.BOARD) }))
        mode.getChildAt(if (spelling) 0 else 1)?.let { (it as Button).setTextColor(color(R.color.accent)) }
        text(if (spelling) "Dotykaj kolejnych liter słowa. Rozmówca potwierdza każdą literę. „🔊 Powiedz” – telefon przeczyta słowo."
            else "Dotknij pierwszej litery słowa i powiedz całe słowo – litera podpowie rozmówcy, czego szukać.",
            15f, R.color.text_secondary)
        boardDisplay = TextView(this).apply {
            textSize = 40f; setTypeface(typeface, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(color(R.color.accent_dark)); setBackgroundResource(R.drawable.bg_card)
            minHeight = dp(90); setPadding(dp(8), dp(8), dp(8), dp(8))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = dp(8) }
            setOnClickListener { if (spelled.isNotEmpty()) showBig(spelled.toString(), read = false) }
        }
        root.addView(boardDisplay)
        updateBoard()
        CommunicationContent.ALPHABET.chunked(5).forEach { letters ->
            row(height = 64, items = letters.map { l -> l to { tapLetter(l) } }.toTypedArray())
        }
        if (spelling) {
            row(items = arrayOf("␣ odstęp" to { spelled.append(' '); updateBoard() },
                "⌫ cofnij" to { if (spelled.isNotEmpty()) spelled.setLength(spelled.length - 1); updateBoard() },
                "✖ wyczyść" to { spelled.clear(); updateBoard() }))
            row(items = arrayOf("🔊 Powiedz" to { speak(spelled.toString().lowercase()) },
                "⛶ Pokaż duże" to { if (spelled.isNotEmpty()) showBig(spelled.toString(), read = false) }))
        }
        text("Szybka odpowiedź", 17f, bold = true, top = 12)
        row(height = 70, items = arrayOf("✔ TAK" to { showBig("TAK") }, "✖ NIE" to { showBig("NIE") }, "? NIE WIEM" to { showBig("NIE WIEM") }))
    }

    private fun tapLetter(l: String) {
        if (spelling) spelled.append(l) else { spelled.clear(); spelled.append(l) }
        updateBoard()
        if (!spelling) showBig(l, read = false)
    }

    private fun updateBoard() {
        boardDisplay?.text = if (spelled.isEmpty()) "…" else spelled.toString()
    }

    // --- powiedz za mnie ---

    private fun say() {
        text("Powiedz za mnie", 20f, R.color.accent, bold = true)
        text("Napisz zdanie (albo podyktuj klawiaturze głosowej) – telefon przeczyta je na głos i pokaże dużymi literami.",
            15f, R.color.text_secondary)
        val edit = EditText(this).apply {
            textSize = 22f; minLines = 2; gravity = Gravity.TOP
            setText(prefs.getString("lastSay", "") ?: "")
        }
        root.addView(edit)
        row(items = arrayOf(
            "🔊 Przeczytaj" to { val t = edit.text.toString(); prefs.edit().putString("lastSay", t).apply(); speak(t) },
            "⛶ Pokaż duże" to { val t = edit.text.toString(); if (t.isNotBlank()) showBig(t) }))
        text("Gotowe zwroty", 17f, bold = true, top = 12)
        for (p in CommunicationContent.QUICK_PHRASES) button(p, height = 56) { showBig(p) }
    }

    // --- sygnały i licznik prób ---

    private fun signals() {
        text("Sygnały rozmowy", 20f, R.color.accent, bold = true)
        text("Dotknij, żeby pokazać rozmówcy duży napis (telefon może go też przeczytać).", 15f, R.color.text_secondary)
        CheckBox(this).apply {
            text = "Czytaj sygnały na głos"; textSize = 16f
            isChecked = prefs.getBoolean("readSignals", true)
            setOnCheckedChangeListener { _, c -> prefs.edit().putBoolean("readSignals", c).apply() }
            root.addView(this)
        }
        CommunicationContent.SIGNALS.chunked(2).forEach { pair ->
            row(height = 64, items = pair.map { (icon, t) -> "$icon $t" to { showBig(t) } }.toTypedArray())
        }
        button("📌  Temat: …") {
            val topics = CommunicationContent.TOPICS.toTypedArray()
            androidx.appcompat.app.AlertDialog.Builder(this).setTitle("O czym chcesz mówić?")
                .setItems(topics) { _, i -> showBig("Temat: ${topics[i]}") }
                .setNegativeButton("Anuluj", null).show()
        }

        val limit = prefs.getInt("triesLimit", 3)
        text("Licznik prób", 20f, R.color.accent, bold = true, top = 16)
        text("Gdy rozmówca nie zrozumiał, dotknij „Nie zrozumiał”. Po $limit próbach – zmiana sposobu, bez frustracji.",
            15f, R.color.text_secondary)
        triesView = text("", 22f, bold = true, top = 4)
        row(height = 64, items = arrayOf("✖ Nie zrozumiał" to { tries++; updateTries() }, "✔ Zrozumiał" to { tries = 0; updateTries() }))
        val limits = (2..5).map { n -> (if (n == limit) "✓ limit $n" else "limit $n") to { prefs.edit().putInt("triesLimit", n).apply(); show(Screen.SIGNALS) } }
        row(height = 48, items = limits.toTypedArray())
        helpBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(helpBox)
        updateTries()
    }

    private fun updateTries() {
        val limit = prefs.getInt("triesLimit", 3)
        triesView?.text = if (tries == 0) "Próba 1 z $limit" else if (tries < limit) "Próba ${tries + 1} z $limit" else "Limit prób wykorzystany"
        triesView?.setTextColor(color(if (tries >= limit) R.color.warn else R.color.text))
        val box = helpBox ?: return
        box.removeAllViews()
        if (tries < limit) return
        text("Zmień sposób:", 17f, bold = true, top = 8, parent = box)
        button("🫁  Przerwa – oddech, łyk wody", parent = box) { showBig("Daj mi chwilę") }
        button("🔤  Pierwsza litera / literowanie", parent = box) { tries = 0; show(Screen.BOARD) }
        button("✍  Napiszę – telefon przeczyta", parent = box) { tries = 0; show(Screen.SAY) }
        button("❓  Pytania „tak / nie”", parent = box) { showBig("Zadawaj mi pytania „tak” albo „nie”") }
    }

    // --- porady ---

    private fun rules() {
        text("Zanim zaczniesz mówić", 20f, R.color.accent, bold = true)
        for ((t, b) in CommunicationContent.SPEAKER_RULES) card(t, b)
        button("📣  Sygnały rozmowy", primary = true) { show(Screen.SIGNALS) }
    }

    private fun clear() {
        text("Mów DUŻO · GŁOŚNO · KRÓTKO", 20f, R.color.accent, bold = true)
        for ((t, b) in VoiceContent.CLEAR_SPEECH_RULES) card(t, b)
        text("Ćwicz na coraz dłuższych tekstach: najpierw wyrażenia, potem zdania, akapit i cała strona.", 15f, R.color.text_secondary, top = 8)
        button("📄  Ćwicz w czytaniu (z oceną trzech zasad)", primary = true) {
            getSharedPreferences("voice", MODE_PRIVATE).edit().putBoolean("breathMarks", true).putBoolean("clearSpeech", true).apply()
            startActivity(Intent(this, VoiceExercisesActivity::class.java)
                .putExtra(VoiceExercisesActivity.EXTRA_EXERCISE, VoiceContent.Exercise.LONG_READ.name))
        }
        button("📝  Ćwicz na zdaniach i wyrażeniach") {
            startActivity(Intent(this, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_MODE, ExerciseLists.MODE_SENTENCES)
                .putStringArrayListExtra(MainActivity.EXTRA_WORDS, ArrayList(WordSets.get("life")?.sentences?.shuffled()?.take(10) ?: emptyList()))
                .putExtra(MainActivity.EXTRA_LIST_NAME, "Dużo · głośno · krótko")
                .putExtra(MainActivity.EXTRA_HISTORY_KEY, "SENTENCES"))
        }
    }

    private fun family() {
        text("Porady dla rodziny i rozmówców", 20f, R.color.accent, bold = true)
        text("Pokaż albo wyślij bliskim – rozmowa to praca dwóch osób.", 15f, R.color.text_secondary)
        CommunicationContent.PARTNER_TIPS.forEachIndexed { i, t -> text("${i + 1}. $t", 17f, top = 6) }
        button("📤  Udostępnij porady", primary = true) {
            share("Jak ze mną rozmawiać",
                "Jak ze mną rozmawiać – kilka próśb:\n\n" +
                    CommunicationContent.PARTNER_TIPS.mapIndexed { i, t -> "${i + 1}. $t" }.joinToString("\n") +
                    "\n\nDziękuję! 🙂")
        }
    }

    // --- lista kontrolna ---

    private fun checklist() {
        text("Lista kontrolna", 20f, R.color.accent, bold = true)
        text("Zaznacz, co już jest gotowe. Dobre warunki to połowa sukcesu w rozmowie i w ćwiczeniach.", 15f, R.color.text_secondary)
        for ((section, items) in CommunicationContent.CHECKLIST) {
            text(section, 18f, R.color.accent_dark, bold = true, top = 10)
            for (item in items) root.addView(CheckBox(this).apply { text = item; textSize = 17f; setPadding(dp(4), dp(6), 0, dp(6)) })
        }
        text("Szum w pokoju", 18f, R.color.accent_dark, bold = true, top = 12)
        val result = text("Zmierz, jak głośno jest wokół (5 sekund ciszy).", 16f)
        button("🎚  Zmierz szum") { measureNoise(result) }
        if (fromSession) button("▶  Gotowe – zaczynamy", primary = true) { setResult(RESULT_OK); finish() }
        if (!getSharedPreferences("settings", MODE_PRIVATE).getBoolean("checklist", false) && !fromSession)
            text("Możesz włączyć tę listę przed każdą sesją słów i zdań – w ustawieniach ćwiczenia („Lista kontrolna przed sesją”).",
                14f, R.color.text_secondary, top = 10)
    }

    private fun measureNoise(out: TextView) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1)
            return
        }
        stopNoise()
        val levels = ArrayList<Double>()
        out.text = "🤫 Cisza… mierzę (5 s)"
        out.setTextColor(color(R.color.accent))
        val rec = VoiceRecorder(object : VoiceRecorder.Listener {
            override fun onLevel(level: Float) {}
            override fun onSpeechStart() {}
            override fun onFinished(result: VoiceRecorder.Result) {
                runOnUiThread {
                    recorder = null
                    val v = synchronized(levels) { levels.sorted() }
                    if (v.size < 20) { out.text = "Nie udało się zmierzyć – spróbuj jeszcze raz."; return@runOnUiThread }
                    val med = v[v.size / 2]
                    val (msg, lvl) = CommunicationContent.noiseVerdict(med)
                    out.text = "Szum: ${med.roundToInt()} dB.  $msg"
                    out.setTextColor(color(when (lvl) { 0 -> R.color.good; 1 -> R.color.warn; else -> R.color.bad }))
                }
            }
        }, 600_000, 5_000, 600_000, { _, db -> synchronized(levels) { levels.add(db) } }, true)
        if (!rec.start()) { out.text = "Nie udało się włączyć mikrofonu."; return }
        recorder = rec
    }

    private fun stopNoise() { recorder?.cancel(); recorder = null }

    override fun onPause() {
        super.onPause()
        stopNoise()
    }

    override fun onDestroy() {
        stopNoise()
        tts.stop()
        tts.shutdown()
        super.onDestroy()
    }
}
