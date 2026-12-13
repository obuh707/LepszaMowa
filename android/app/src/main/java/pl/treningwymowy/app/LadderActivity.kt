package pl.treningwymowy.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import pl.treningwymowy.app.LadderContent.Level
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Drabinka głoski: jedna głoska od izolacji, przez sylaby, słowa, pary, wyrażenia i zdania, aż do tekstu i rozmowy.
 * Poziomy z mową oceniane są rozpoznawaniem (sesja słów/zdań), głoska, sylaby i rozmowa – samodzielnie, z lusterkiem
 * i odsłuchem własnego nagrania. Poziom zaliczony przy ≥ 80% – wtedy drabinka poleca następny.
 */
class LadderActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var root: LinearLayout
    private lateinit var mirror: MirrorView
    private lateinit var tts: TextToSpeech
    private var ttsReady = false
    private var sound = LadderContent.SOUNDS.first()

    // --- samoocena (głoska, sylaby, rozmowa) ---
    private var selfLevel: Level? = null
    private var selfItems: List<String> = emptyList()
    private var selfIndex = 0
    private var selfGood = 0
    private var recorder: VoiceRecorder? = null
    private var player: MediaPlayer? = null
    private var lastWav: File? = null

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun color(r: Int) = ContextCompat.getColor(this, r)
    private val prefs get() = getSharedPreferences("ladder", MODE_PRIVATE)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "Drabinka głoski"
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        sound = LadderContent.sound(prefs.getString("sound", "r") ?: "r")
        mirror = MirrorView(this)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(24))
        }
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(color(R.color.bg))
            addView(mirror, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220)).apply {
                setMargins(dp(16), dp(8), dp(16), 0)
            })
            addView(ScrollView(this@LadderActivity).apply { addView(root) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        }
        setContentView(outer)
        SystemBars.apply(this)
        tts = TextToSpeech(this, this, LectorVoiceDialog.engine(this))
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { if (!onList) { stopAudio(); selfLevel = null; showLevels() } else finish() }
        })
        showLevels()
    }

    override fun onResume() {
        super.onResume()
        if (onList) showLevels()          // po powrocie z sesji słów/zdań – świeże wyniki
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        tts.setLanguage(Locale("pl", "PL"))
        tts.setSpeechRate(0.75f)
        ttsReady = true
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        mirror.onPermissionResult(requestCode, grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED)
    }

    // ------------------------------------------------------------------ widoki

    private fun text(t: CharSequence, size: Float, c: Int = R.color.text, bold: Boolean = false, top: Int = 0, center: Boolean = false) =
        TextView(this).apply {
            text = t; textSize = size; setTextColor(color(c))
            if (bold) setTypeface(typeface, Typeface.BOLD)
            if (center) gravity = Gravity.CENTER
            setPadding(0, dp(top), 0, dp(4))
            root.addView(this)
        }

    private fun button(label: String, primary: Boolean = false, height: Int = 58, onClick: () -> Unit) =
        (if (primary) Button(this, null, 0, R.style.PrimaryButton) else Button(this)).apply {
            text = label
            textSize = 18f
            isAllCaps = false
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setPadding(dp(16), 0, dp(16), 0)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(height)).apply { topMargin = dp(8) }
            setOnClickListener { onClick() }
            root.addView(this)
        }

    private fun row(vararg buttons: Pair<String, () -> Unit>) {
        val r = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = dp(8) }
        }
        buttons.forEachIndexed { i, (label, action) ->
            r.addView(Button(this).apply {
                text = label; textSize = 16f; isAllCaps = false
                setOnClickListener { action() }
                layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f).apply { if (i > 0) marginStart = dp(8) }
            })
        }
        root.addView(r)
    }

    private fun mirrorLabel() = if (mirror.isOn) "🪞 Schowaj lusterko" else "🪞 Lusterko (kamera)"

    // ------------------------------------------------------------------ lista poziomów

    /** Czy widać listę poziomów (a nie samoocenę lub jej wynik). */
    private var onList = true

    private fun showLevels() {
        onList = true
        root.removeAllViews()
        val all = SpontaneousHistory.load(this)
        fun last(level: Level) = all.lastOrNull { it.task == LadderContent.historyKey(sound, level) }?.value("passed")
        button("🔤  Głoska: ${sound.title}  ▾") { chooseSound() }
        text(sound.sounds, 40f, R.color.accent_dark, bold = true, top = 8, center = true)
        text(sound.howTo, 16f)
        button(mirrorLabel()) { mirror.toggle(); showLevels() }
        val current = Level.values().firstOrNull { (last(it) ?: 0.0) < LadderContent.PASS_PCT } ?: Level.TALK
        text("Idź po kolei – poziom jest zaliczony przy ${LadderContent.PASS_PCT.roundToInt()}% udanych prób. " +
            "Głoskę, sylaby i rozmowę oceniasz sam (lusterko i odsłuch nagrania), resztę ocenia rozpoznawanie mowy.",
            14f, R.color.text_secondary, top = 8)
        Level.values().forEachIndexed { i, lv ->
            val pct = last(lv)
            val mark = when {
                pct != null && pct >= LadderContent.PASS_PCT -> "✅"
                lv == current -> "▶"
                else -> "○"
            }
            val res = pct?.let { "  ·  ${it.roundToInt()}%" } ?: ""
            button("$mark  ${i + 1}. ${lv.icon} ${lv.title}$res", primary = lv == current) { openLevel(lv) }
        }
        text("Wskazówka: przy zdaniach i tekście warto włączyć w ustawieniach „Lektor czyta na głos” – najpierw posłuchasz wzoru.",
            14f, R.color.text_secondary, top = 10)
    }

    private fun chooseSound() {
        val labels = LadderContent.SOUNDS.map { "${it.sounds}  –  ${it.title}" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Którą głoskę ćwiczymy?")
            .setSingleChoiceItems(labels, LadderContent.SOUNDS.indexOf(sound)) { d, which ->
                sound = LadderContent.SOUNDS[which]
                prefs.edit().putString("sound", sound.key).apply()
                d.dismiss()
                showLevels()
            }
            .setNegativeButton("Anuluj", null)
            .show()
    }

    private fun openLevel(lv: Level) {
        val items = sound.items(lv)
        if (items.isEmpty()) return
        if (lv.selfCheck) { startSelf(lv); return }
        val list = if (lv == Level.PAIRS) items else items.shuffled()
        startActivity(Intent(this, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_MODE, if (lv.sentences) ExerciseLists.MODE_SENTENCES else ExerciseLists.MODE_WORDS)
            .putStringArrayListExtra(MainActivity.EXTRA_WORDS, ArrayList(list))
            .putExtra(MainActivity.EXTRA_LIST_NAME, "Drabinka ${sound.sounds} – ${lv.title.lowercase()}")
            .putExtra(MainActivity.EXTRA_HISTORY_KEY, LadderContent.historyKey(sound, lv)))
    }

    // ------------------------------------------------------------------ samoocena

    private fun startSelf(lv: Level) {
        selfLevel = lv
        selfItems = if (lv == Level.TALK) sound.items(lv) else sound.items(lv).let { if (it.size > 6) it.shuffled().take(6) else it }
        selfIndex = 0
        selfGood = 0
        if (!mirror.isOn && lv != Level.TALK) mirror.start()
        showSelfItem()
    }

    private fun showSelfItem() {
        val lv = selfLevel ?: return
        onList = false
        stopAudio()
        root.removeAllViews()
        text("${lv.icon} ${lv.title}  ·  ${selfIndex + 1} z ${selfItems.size}", 18f, R.color.accent, bold = true)
        val item = selfItems[selfIndex]
        text(item, if (lv == Level.TALK) 24f else 38f, R.color.text, bold = true, top = 10, center = lv != Level.TALK)
        text(when (lv) {
            Level.SOUND -> "Wymów głoskę 3–5 razy. Patrz w lusterko: ${sound.howTo}"
            Level.SYLLABLES -> "Przeczytaj sylaby wyraźnie, w równym rytmie. Każda sylaba osobno, z pracą warg i języka."
            else -> "Odpowiedz 2–3 pełnymi zdaniami. Mów spokojnie i staraj się wyraźnie wymawiać głoskę ${sound.sounds.lowercase()}."
        }, 15f, R.color.text_secondary, top = 6)
        row("🔊 Wzór" to { speak(item) }, "🎤 Nagraj" to { recordSelf() }, "▶ Odsłuchaj" to { playLast() })
        button(mirrorLabel()) { mirror.toggle(); showSelfItem() }
        text("Jak poszło?", 18f, bold = true, top = 14)
        row("👍 Wyszło" to { rate(true) }, "👎 Jeszcze nie" to { rate(false) })
        statusView = text("", 15f, R.color.text_secondary, top = 6)
    }

    private var statusView: TextView? = null
    private fun status(t: String, c: Int = R.color.text_secondary) { statusView?.text = t; statusView?.setTextColor(color(c)) }

    private fun speak(t: String) {
        if (!ttsReady) return
        tts.speak(t.replace(" · ", ", "), TextToSpeech.QUEUE_FLUSH, null, "ladder")
    }

    private fun recordSelf() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1)
            return
        }
        stopAudio()
        if (ttsReady) tts.stop()
        val talk = selfLevel == Level.TALK
        val rec = VoiceRecorder(object : VoiceRecorder.Listener {
            override fun onLevel(level: Float) {}
            override fun onSpeechStart() { runOnUiThread { status("🎤 Słucham…", R.color.accent) } }
            override fun onFinished(result: VoiceRecorder.Result) {
                runOnUiThread {
                    recorder = null
                    if (!result.speechDetected) { status("Nie usłyszałem głosu – spróbuj jeszcze raz, bliżej telefonu.", R.color.warn); return@runOnUiThread }
                    val f = File(cacheDir, "drabinka.wav")
                    runCatching { f.writeBytes(RecordingStore.wav(result.pcm)) }
                    lastWav = f
                    status("Nagrane – odsłuchaj i oceń, czy głoska brzmiała dobrze.", R.color.text)
                    playLast()
                }
            }
        }, if (talk) 2_500 else 1_200, if (talk) 60_000 else 15_000, 8_000)
        if (!rec.start()) { status("Nie udało się włączyć mikrofonu.", R.color.bad); return }
        recorder = rec
        status("🎤 Mów… (nagrywanie skończy się samo po chwili ciszy)", R.color.accent)
    }

    private fun playLast() {
        val f = lastWav ?: return status("Najpierw nagraj próbę (🎤).")
        stopPlayer()
        runCatching {
            player = MediaPlayer().apply { setDataSource(f.absolutePath); prepare(); start() }
        }
    }

    private fun stopPlayer() { player?.let { runCatching { it.stop() }; it.release() }; player = null }

    private fun stopAudio() {
        recorder?.cancel(); recorder = null
        stopPlayer()
    }

    private fun rate(ok: Boolean) {
        if (ok) selfGood++
        selfIndex++
        if (selfIndex < selfItems.size) { showSelfItem(); return }
        val lv = selfLevel ?: return
        val pct = 100.0 * selfGood / selfItems.size
        runCatching {
            SpontaneousHistory.appendGeneric(this, LadderContent.historyKey(sound, lv),
                mapOf("passed" to pct, "items" to selfItems.size.toDouble()), "samoocena: ${sound.sounds}")
        }
        stopAudio()
        root.removeAllViews()
        val passed = pct >= LadderContent.PASS_PCT
        text("${lv.icon} ${lv.title}", 20f, R.color.accent, bold = true)
        text(if (passed) "✅ Zaliczone: ${pct.roundToInt()}%" else "Wynik: ${pct.roundToInt()}% – powtórz ten poziom", 24f,
            if (passed) R.color.good else R.color.warn, bold = true, top = 8)
        text(if (passed) "Świetnie! Możesz przejść na kolejny poziom drabinki."
            else "Zostań na tym poziomie jeszcze chwilę – patrz w lusterko i porównuj nagranie ze wzorem.", 16f, top = 6)
        button("🔁 Jeszcze raz", primary = !passed) { startSelf(lv) }
        val next = Level.values().getOrNull(lv.ordinal + 1)
        if (next != null) button("⏭ Następny poziom: ${next.title}", primary = passed) { selfLevel = null; openLevel(next) }
        button("☰ Lista poziomów") { selfLevel = null; showLevels() }
        selfLevel = null
    }

    override fun onPause() {
        super.onPause()
        stopAudio()
        if (ttsReady) tts.stop()
    }

    override fun onDestroy() {
        stopAudio()
        mirror.stop()
        tts.shutdown()
        super.onDestroy()
    }
}
