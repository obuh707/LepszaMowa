package pl.treningwymowy.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import pl.treningwymowy.app.SentenceMatcher.WordStatus
import pl.treningwymowy.app.VoiceContent.Exercise
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.roundToInt

class VoiceExercisesActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    companion object {
        const val EXTRA_EXERCISE = "exercise"
        private const val PREFS = "voice"
        private const val UTT_SCENE = "scene_"
        private const val UTT_SAMPLE = "sample_"
        private const val DDK_SECONDS = 8
    }

    private enum class State { MENU, READY, COUNTIN, RECORDING, ANALYZING, SCENE, RESULT }

    // --- widoki ---
    private lateinit var menuPanel: View
    private lateinit var menuList: LinearLayout
    private lateinit var menuInfo: TextView
    private lateinit var exercisePanel: View
    private lateinit var titleView: TextView
    private lateinit var instruction: TextView
    private lateinit var options: LinearLayout
    private lateinit var prompt: TextView
    private lateinit var bigNumber: TextView
    private lateinit var meter: LiveMeterView
    private lateinit var status: TextView
    private lateinit var mainButton: Button
    private lateinit var resultPanel: View
    private lateinit var result: LinearLayout

    // --- stan ---
    private var state = State.MENU
    private var ex = Exercise.VOWEL
    private var token = 0
    private var recorder: VoiceRecorder? = null
    private var recordStart = 0L
    private var speechStart = 0L
    private var lastWav: File? = null
    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var tts: TextToSpeech
    private var ttsReady = false
    private var tone: ToneGenerator? = null

    // --- treści ćwiczeń ---
    private var readingText: Pair<String, String> = VoiceContent.READING_TEXTS.first()
    private var intonationItem = VoiceContent.intonationItems().first()
    private var ddkVariant = "pa-ta-ka"
    private var rhythmRate = 2.5
    private var rhythmCue = "sound"            // sound / vibrate / visual
    private var rhythmStress = false           // sylaba akcentowana z mocniejszym impulsem
    private var rhythmStressIdx = -1
    private var rhythmFree = false             // próba „bez rytmu” (wygaszanie podpowiedzi)
    private var lastCuedRate: Double? = null   // tempo z próby z rytmem – do porównania
    private var rhythmSentence = ""
    private var rhythmSyllables: List<Pair<String, Boolean>> = emptyList()   // (sylaba, koniec słowa)
    private var zoneTarget = -26.0

    // --- sylaby (logotomy) ---
    private var logoPattern = VoiceContent.LogoPattern.CV
    private var logoText = "pa  po  pe  pu  pi  py"
    private var logoExpected = 6

    // --- interpretacja: to samo zdanie z trzema emocjami ---
    private var emoSentence = VoiceContent.EMOTION_SENTENCES.first()
    private var emoList: List<Pair<String, String>> = VoiceContent.EMOTIONS.take(3)
    private var emoIdx = 0
    private val emoTakes = ArrayList<ShortArray>()

    // --- mówienie w hałasie ---
    private var noiseType = "cafe"
    private var noiseLevel = VoiceContent.NOISE_DEFAULT
    private var noiseTrack: android.media.AudioTrack? = null
    private val liveDb = ArrayList<Double>()          // poziom co 20 ms (NOISE)
    private var noiseFloorDb: Double? = null

    // --- mówienie w ruchu ---
    private var walkTopic = VoiceContent.WALK_TOPICS.first()
    private var walkPhase = 0
    private val walkTakes = ArrayList<VoiceRecorder.Result>()
    private val walkMotion = ArrayList<Double>()       // odchylenie przyspieszenia w każdej próbie
    private val accel = ArrayList<Double>()
    private var accelListener: android.hardware.SensorEventListener? = null

    // --- mowa śpiewana ---
    private var melodicPhrase = VoiceContent.MELODIC_PHRASES.first()
    private var melodic: List<Pair<String, Boolean>> = emptyList()
    private var melodicCurrent = -1

    // --- tablica tempa ---
    private var pacingSentence = ""
    private var pacingBoard: PacingBoardView? = null
    private val pacingTaps = ArrayList<Long>()

    // --- scenki ---
    private var scene = VoiceContent.SCENES.first()
    private var turn = 0
    private var turnRetried = false
    private val sceneRaw = ArrayList<ShortArray>()
    private val sceneWords = ArrayList<List<SpeechMetrics.Word>>()
    private val dialog = SpannableStringBuilder()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_voice)
        SystemBars.apply(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setTitle(getString(R.string.voice_title))

        menuPanel = findViewById(R.id.vMenuPanel)
        menuList = findViewById(R.id.vMenuList)
        menuInfo = findViewById(R.id.vMenuInfo)
        exercisePanel = findViewById(R.id.vExercisePanel)
        titleView = findViewById(R.id.vTitle)
        instruction = findViewById(R.id.vInstruction)
        options = findViewById(R.id.vOptions)
        prompt = findViewById(R.id.vPrompt)
        bigNumber = findViewById(R.id.vBigNumber)
        status = findViewById(R.id.vStatus)
        mainButton = findViewById(R.id.vMainButton)
        resultPanel = findViewById(R.id.vResultPanel)
        result = findViewById(R.id.vResultContainer)
        meter = LiveMeterView(this)
        findViewById<FrameLayout>(R.id.vMeterBox).addView(meter,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        zoneTarget = prefs.getFloat("zone", -26f).toDouble()
        rhythmRate = prefs.getFloat("rhythm", 2.5f).toDouble()
        rhythmCue = prefs.getString("rhythmCue", "sound") ?: "sound"
        rhythmStress = prefs.getBoolean("rhythmStress", false)
        ddkVariant = prefs.getString("ddk", "pa-ta-ka") ?: "pa-ta-ka"
        noiseType = prefs.getString("noiseType", "cafe") ?: "cafe"
        // poziom zapisany w starszej wersji (głośniejsze poziomy) – zaczynamy od cichego
        noiseLevel = prefs.getFloat("noiseLevel", VoiceContent.NOISE_DEFAULT.toFloat()).toDouble()
            .takeIf { lv -> VoiceContent.NOISE_LEVELS.any { abs(it.second - lv) < 0.005 } } ?: VoiceContent.NOISE_DEFAULT

        buildMenu()
        mainButton.setOnClickListener { onMain() }
        findViewById<Button>(R.id.vSampleButton).setOnClickListener { playSample() }
        findViewById<Button>(R.id.vOtherButton).setOnClickListener { newContent(); showExercise() }
        findViewById<Button>(R.id.vMenuButton).setOnClickListener { showMenu() }
        findViewById<Button>(R.id.vPlayButton).setOnClickListener { playLast() }
        findViewById<Button>(R.id.vAgainButton).setOnClickListener { showExercise() }
        findViewById<Button>(R.id.vNextButton).setOnClickListener { newContent(); showExercise() }
        findViewById<Button>(R.id.vResultMenuButton).setOnClickListener { showMenu() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { if (state == State.MENU) finish() else showMenu() }
        })

        tts = TextToSpeech(this, this)
        tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 70) }.getOrNull()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1)
        }
        intent.getStringExtra(EXTRA_EXERCISE)?.let { key ->
            runCatching { Exercise.valueOf(key) }.getOrNull()?.let { open(it) }
        }
    }

    // ------------------------------------------------------------------ menu

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun color(r: Int) = ContextCompat.getColor(this, r)

    private fun buildMenu() {
        var section = ""
        for (e in Exercise.values()) {
            if (e.section != section) {
                section = e.section
                menuList.addView(TextView(this).apply {
                    text = VoiceContent.SECTIONS[section] ?: ""
                    textSize = 18f
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(color(R.color.accent))
                    setPadding(dp(4), dp(18), dp(4), dp(2))
                })
            }
            menuList.addView(Button(this).apply {
                text = "${e.icon}  ${e.title}"
                textSize = 20f
                isAllCaps = false
                gravity = android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
                setPadding(dp(18), 0, dp(18), 0)
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(64))
                    .apply { topMargin = dp(6) }
                setOnClickListener { open(e) }
            })
        }
        menuList.addView(Button(this).apply {
            text = getString(R.string.progress_button)
            textSize = 19f
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(60))
                .apply { topMargin = dp(18) }
            setOnClickListener { startActivity(Intent(this@VoiceExercisesActivity, ProgressActivity::class.java)) }
        })
    }

    private fun needsModel(e: Exercise) =
        e in setOf(Exercise.COUNT, Exercise.RHYTHM, Exercise.SCENE, Exercise.LONG_READ, Exercise.BREATH_WORDS,
            Exercise.WALK, Exercise.PACING, Exercise.FATIGUE)

    private fun open(e: Exercise) {
        if (e == Exercise.TWISTERS) {
            startActivity(Intent(this, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_MODE, ExerciseLists.MODE_SENTENCES)
                .putStringArrayListExtra(MainActivity.EXTRA_WORDS, ArrayList(VoiceContent.TONGUE_TWISTERS))
                .putExtra(MainActivity.EXTRA_LIST_NAME, "Łamańce językowe")
                .putExtra(MainActivity.EXTRA_HISTORY_KEY, "TWISTERS"))
            return
        }
        val go = { ex = e; newContent(); showExercise() }
        if (needsModel(e)) ModelGate.ensure(this, { s -> menuInfo.text = s.ifEmpty { getString(R.string.voice_info) } }, go)
        else go()
    }

    private fun showMenu() {
        stopEverything()
        state = State.MENU
        menuPanel.visibility = View.VISIBLE
        exercisePanel.visibility = View.GONE
        resultPanel.visibility = View.GONE
    }

    // --------------------------------------------------------------- treści

    private fun newContent() {
        when (ex) {
            Exercise.ZONE, Exercise.LONG_READ, Exercise.NOISE ->
                readingText = VoiceContent.READING_TEXTS.filter { it != readingText }.random()
            Exercise.WALK -> {
                walkTopic = VoiceContent.WALK_TOPICS.filter { it != walkTopic }.random()
                walkPhase = 0; walkTakes.clear(); walkMotion.clear()
            }
            Exercise.MELODIC -> {
                melodicPhrase = VoiceContent.MELODIC_PHRASES.filter { it != melodicPhrase }.random()
                melodic = VoiceContent.melodicPattern(melodicPhrase)
            }
            Exercise.PACING -> {
                pacingSentence = (WordSets.SETS.flatMap { it.sentences } + ExerciseLists.DEFAULT_SENTENCES)
                    .filter { it != pacingSentence && SentenceMatcher.tokens(it).size in 4..9 }.random()
            }
            Exercise.INTONATION ->
                intonationItem = VoiceContent.intonationItems().filter { it.text != intonationItem.text }.random()
            Exercise.RHYTHM -> {
                rhythmSentence = (ExerciseLists.load(this, ExerciseLists.MODE_SENTENCES) + WordSets.SETS.flatMap { it.sentences })
                    .filter { it != rhythmSentence }.ifEmpty { ExerciseLists.DEFAULT_SENTENCES }.random()
                rhythmSyllables = SentenceMatcher.tokens(rhythmSentence).flatMap { w ->
                    val s = VoiceAnalysis.syllabify(w)
                    s.mapIndexed { i, syl -> syl to (i == s.size - 1) }
                }
                pickRhythmStress()
                lastCuedRate = null
                rhythmFree = false
            }
            Exercise.SCENE -> scene = VoiceContent.SCENES.filter { it != scene }.random()
            Exercise.LOGOTOMY -> {
                val (t, n) = VoiceContent.logotomy(logoPattern)
                logoText = t; logoExpected = n
            }
            Exercise.EMOTION -> {
                emoSentence = VoiceContent.EMOTION_SENTENCES.filter { it != emoSentence }.random()
                emoList = VoiceContent.EMOTIONS.shuffled().take(3)
                emoIdx = 0
                emoTakes.clear()
            }
            else -> {}
        }
    }

    private fun chip(label: String, selected: Boolean, onClick: () -> Unit) = Button(this).apply {
        text = label
        textSize = 15f
        isAllCaps = false
        setTextColor(color(if (selected) R.color.accent else R.color.text))
        if (selected) setTypeface(typeface, Typeface.BOLD)
        setOnClickListener { onClick() }
    }

    private fun buildOptions() {
        options.removeAllViews()
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE).edit()
        when (ex) {
            Exercise.LOGOTOMY -> for (pt in VoiceContent.LogoPattern.values()) options.addView(chip(pt.label, pt == logoPattern) {
                logoPattern = pt; newContent(); showExercise()
            })
            Exercise.DDK -> for (v in VoiceContent.DDK_VARIANTS) options.addView(chip(v, v == ddkVariant) {
                ddkVariant = v; prefs.putString("ddk", v).apply(); showExercise()
            })
            Exercise.RHYTHM -> {
                for ((key, label) in listOf("sound" to "🔔 dźwięk", "vibrate" to "📳 wibracja", "visual" to "👁 tylko światło"))
                    options.addView(chip(label, rhythmCue == key) {
                        rhythmCue = key; prefs.putString("rhythmCue", key).apply(); buildOptions()
                    })
                options.addView(chip(if (rhythmStress) "❗ z akcentem" else "bez akcentu", rhythmStress) {
                    rhythmStress = !rhythmStress; prefs.putBoolean("rhythmStress", rhythmStress).apply()
                    pickRhythmStress(); prompt.text = rhythmPrompt(-1); buildOptions()
                })
            }
            Exercise.NOISE -> {
                for (n in VoiceContent.NOISES) options.addView(chip(n.label, n.key == noiseType) {
                    noiseType = n.key; prefs.putString("noiseType", n.key).apply(); buildOptions()
                })
                for ((label, lv) in VoiceContent.NOISE_LEVELS) options.addView(chip(label, abs(lv - noiseLevel) < 0.005) {
                    noiseLevel = lv; prefs.putFloat("noiseLevel", lv.toFloat()).apply(); buildOptions()
                })
                options.addView(chip("▶ posłuchaj szumu", false) { previewNoise() })
            }
            Exercise.ZONE -> {
                options.addView(chip("− ciszej", false) { setZone(zoneTarget - 2) })
                options.addView(chip("Strefa: ${zoneTarget.roundToInt()} dB", true) {})
                options.addView(chip("+ głośniej", false) { setZone(zoneTarget + 2) })
            }
            else -> {}
        }
    }

    private var tempoBar: View? = null

    /** Suwak tempa 1,5–4,0 sylaby/s (krok 0,1) – tylko w ćwiczeniu „Mówienie w rytm”. */
    private fun updateTempoBar() {
        val box = options.parent.parent as LinearLayout
        tempoBar?.let { box.removeView(it) }
        tempoBar = null
        if (ex != Exercise.RHYTHM) return
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            isBaselineAligned = false
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(4))
        }
        val label = TextView(this).apply {
            textSize = 16f; setTextColor(color(R.color.accent_dark))
            text = "Tempo: %.1f syl/s".format(rhythmRate)
            layoutParams = LinearLayout.LayoutParams(dp(150), ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        val bar = android.widget.SeekBar(this).apply {
            max = 25                                   // 1,5 … 4,0
            progress = ((rhythmRate - 1.5) * 10).roundToInt().coerceIn(0, 25)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: android.widget.SeekBar?, p: Int, fromUser: Boolean) {
                    rhythmRate = 1.5 + p / 10.0
                    label.text = "Tempo: %.1f syl/s".format(rhythmRate)
                }
                override fun onStartTrackingTouch(sb: android.widget.SeekBar?) {}
                override fun onStopTrackingTouch(sb: android.widget.SeekBar?) {
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit().putFloat("rhythm", rhythmRate.toFloat()).apply()
                }
            })
        }
        row.addView(label); row.addView(bar)
        val idx = box.indexOfChild(options.parent as View)
        box.addView(row, idx + 1)
        tempoBar = row
    }

    /** Sylaba akcentowana: przedostatnia sylaba losowego dłuższego słowa (akcent polski). */
    private fun pickRhythmStress() {
        rhythmStressIdx = -1
        if (!rhythmStress || rhythmSyllables.isEmpty()) return
        // granice słów w liście sylab
        val words = ArrayList<IntRange>()
        var start = 0
        rhythmSyllables.forEachIndexed { i, (_, end) -> if (end) { words.add(start..i); start = i + 1 } }
        val candidates = words.filter { r -> r.count() >= 2 || rhythmSyllables[r.first].first.length >= 4 }
        val w = (candidates.ifEmpty { words }).random()
        rhythmStressIdx = if (w.count() >= 2) w.last - 1 else w.first
    }

    private val vibrator: android.os.Vibrator? by lazy {
        if (android.os.Build.VERSION.SDK_INT >= 31)
            (getSystemService(android.os.VibratorManager::class.java))?.defaultVibrator
        else @Suppress("DEPRECATION") (getSystemService(VIBRATOR_SERVICE) as? android.os.Vibrator)
    }

    /** Impuls rytmu: dźwięk / wibracja / nic (tylko podświetlenie). Akcent – mocniej i dłużej. */
    private fun cue(strong: Boolean) {
        when (rhythmCue) {
            "sound" -> tone?.startTone(if (strong) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_BEEP, if (strong) 110 else 40)
            "vibrate" -> runCatching {
                vibrator?.vibrate(android.os.VibrationEffect.createOneShot(if (strong) 110L else 35L, if (strong) 255 else 120))
            }
        }
    }

    private fun setZone(v: Double) {
        zoneTarget = v.coerceIn(-45.0, -8.0)
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putFloat("zone", zoneTarget.toFloat()).apply()
        meter.setZone(zoneTarget)
        buildOptions()
    }

    private fun showExercise() {
        stopEverything()
        menuPanel.visibility = View.GONE
        resultPanel.visibility = View.GONE
        exercisePanel.visibility = View.VISIBLE
        titleView.text = "${ex.icon}  ${ex.title}"
        instruction.text = ex.instruction
        buildOptions()
        updateTempoBar()
        updatePacingBoard()
        meter.reset()
        if (ex == Exercise.EMOTION) { emoIdx = 0; emoTakes.clear() }
        meter.showPitch = ex in setOf(Exercise.VOWEL, Exercise.GLIDE, Exercise.INTONATION, Exercise.EMOTION,
            Exercise.TREMOR, Exercise.MELODIC)
        meter.setZone(if (ex == Exercise.ZONE || ex == Exercise.NOISE) zoneTarget else null)
        (meter.parent as View).layoutParams.height = dp(if (meter.showPitch) 170 else 60)
        (meter.parent as View).requestLayout()
        bigNumber.text = ""
        prompt.textSize = 28f
        prompt.gravity = android.view.Gravity.CENTER
        prompt.text = when (ex) {
            Exercise.VOWEL -> "aaaaaaaa…"
            Exercise.COUNT -> "1, 2, 3, 4, 5…"
            Exercise.GLIDE -> "aaa ↗ ↘"
            Exercise.INTONATION -> intonationPrompt()
            Exercise.DDK -> ddkVariant
            Exercise.RHYTHM -> rhythmPrompt(-1)
            Exercise.SCENE -> "🎭 ${scene.title}"
            Exercise.ZONE, Exercise.LONG_READ -> {
                prompt.textSize = 20f
                prompt.gravity = android.view.Gravity.START
                readingText.second
            }
            Exercise.TWISTERS -> ""
            Exercise.BREATH_WORDS -> {
                prompt.textSize = 20f
                prompt.gravity = android.view.Gravity.START
                breathWordsPrompt(-1)
            }
            Exercise.EXHALE -> "fffffffff…"
            Exercise.PUFFS -> "f!  f!  fff!  f!  ffff!"
            Exercise.LOGOTOMY -> { prompt.textSize = 34f; logoText }
            Exercise.EMOTION -> emotionPrompt()
            Exercise.NOISE -> {
                prompt.textSize = 20f
                prompt.gravity = android.view.Gravity.START
                readingText.second
            }
            Exercise.WALK -> { prompt.textSize = 22f; walkPrompt() }
            Exercise.TREMOR -> "aaaaaa…  (ok. 7 s)"
            Exercise.FATIGUE -> "1, 2, 3 … 50"
            Exercise.MELODIC -> melodicPrompt(-1)
            Exercise.PACING -> { prompt.textSize = 24f; pacingSentence }
        }
        val best = bestText()
        setStatus(when {
            best != null -> best
            ex == Exercise.RHYTHM -> "Najpierw usłyszysz 3 uderzenia na wejście, potem mów po jednej sylabie na uderzenie."
            ex == Exercise.MELODIC -> "Posłuchaj wzoru (🔊). Po starcie: 3 wibracje na wejście, potem jedna sylaba na wibrację."
            ex == Exercise.PACING -> "Naciśnij Start, potem czytaj – przy każdym słowie dotknij kolejnego pola."
            ex == Exercise.WALK && walkPhase == 1 -> "Teraz wstań i idź spokojnym krokiem. Naciśnij Start i mów dalej na ten sam temat."
            ex == Exercise.TREMOR -> "Wygodna wysokość, zwykła głośność – bez wysiłku. Ważna jest cisza wokół."
            else -> "Naciśnij przycisk, gdy będziesz gotowy."
        }, R.color.text_secondary)
        state = State.READY
        mainButton.isEnabled = true
        mainButton.text = when (ex) {
            Exercise.SCENE -> "▶ Zacznij rozmowę"
            Exercise.RHYTHM -> "▶ Start"
            Exercise.EMOTION -> "🎤 Nagraj: ${emoList[emoIdx].first}"
            Exercise.WALK -> if (walkPhase == 0) "🎤 Próba 1: na siedząco" else "🚶 Próba 2: w czasie chodzenia"
            else -> "🎤 Start"
        }
    }

    private fun walkPrompt(): CharSequence {
        val sb = SpannableStringBuilder()
        sb.append(if (walkPhase == 0) "PRÓBA 1 z 2: SIEDZĄC" else "PRÓBA 2 z 2: IDĄC 🚶")
        sb.setSpan(ForegroundColorSpan(color(R.color.accent)), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.setSpan(RelativeSizeSpan(0.75f), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.append("\n").append(walkTopic)
        return sb
    }

    /** Sylaby zwrotu: wysokie ↑ pogrubione; `current` – podświetlona w trakcie. */
    private fun melodicPrompt(current: Int): CharSequence {
        val sb = SpannableStringBuilder()
        melodic.forEachIndexed { i, (syl, high) ->
            val s = sb.length
            sb.append(if (high) "↑$syl" else syl)
            if (high) {
                sb.setSpan(StyleSpan(Typeface.BOLD), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(android.text.style.SuperscriptSpan(), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            if (i == current) {
                sb.setSpan(ForegroundColorSpan(color(R.color.accent)), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(RelativeSizeSpan(1.3f), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(UnderlineSpan(), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            } else if (i < current) {
                sb.setSpan(ForegroundColorSpan(color(R.color.text_secondary)), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            if (i < melodic.size - 1) sb.append("  ")
        }
        return sb
    }

    /** Tablica tempa pod tekstem – tylko w ćwiczeniu „Tablica tempa”. */
    private fun updatePacingBoard() {
        val box = exercisePanel as LinearLayout
        pacingBoard?.let { box.removeView(it) }
        pacingBoard = null
        if (ex != Exercise.PACING) return
        val n = SentenceMatcher.tokens(pacingSentence).size
        val board = PacingBoardView(this).apply {
            count = n
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(if (n > 6) 150 else 90))
        }
        val idx = box.indexOfChild(findViewById(R.id.vPromptScroll))
        box.addView(board, idx + 1)
        pacingBoard = board
    }

    /** Emocja do zagrania (duża) i zdanie, z numerem wersji. */
    private fun emotionPrompt(): CharSequence {
        val sb = SpannableStringBuilder()
        val head = "Wersja ${emoIdx + 1} z 3: ${emoList[emoIdx].first.uppercase()}"
        sb.append(head)
        sb.setSpan(ForegroundColorSpan(color(R.color.accent)), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.setSpan(RelativeSizeSpan(0.62f), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.append("\n„").append(emoSentence).append("”")
        return sb
    }

    private fun intonationPrompt(): CharSequence {
        val sb = SpannableStringBuilder()
        val label = if (intonationItem.question) "PYTANIE ↗" else "STWIERDZENIE ↘"
        sb.append(label)
        sb.setSpan(ForegroundColorSpan(color(R.color.accent)), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.setSpan(RelativeSizeSpan(0.6f), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.append("\n").append(intonationItem.text)
        return sb
    }

    /** Zdanie podzielone na sylaby; sylaba `current` wyróżniona. */
    private fun rhythmPrompt(current: Int): CharSequence {
        val sb = SpannableStringBuilder()
        rhythmSyllables.forEachIndexed { i, (syl, wordEnd) ->
            val s = sb.length
            sb.append(syl)
            if (i == rhythmStressIdx) {
                sb.setSpan(StyleSpan(Typeface.BOLD), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(RelativeSizeSpan(1.45f), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            if (i == current) {
                sb.setSpan(ForegroundColorSpan(color(R.color.accent)), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(RelativeSizeSpan(1.35f), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(UnderlineSpan(), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            } else if (i < current) {
                sb.setSpan(ForegroundColorSpan(color(R.color.text_secondary)), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            if (i < rhythmSyllables.size - 1) sb.append(if (wordEnd) "   " else "·")
        }
        return sb
    }

    private fun bestText(): String? {
        val (key, label, unit, higher) = when (ex) {
            Exercise.VOWEL -> listOf("duration", "Rekord", "s", true)
            Exercise.COUNT -> listOf("count", "Rekord: doliczono do", "", true)
            Exercise.GLIDE -> listOf("range", "Rekord", "półtonów", true)
            Exercise.DDK -> listOf("rate", "Rekord", "syl/s", true)
            Exercise.BREATH_WORDS -> listOf("count", "Rekord: słów na jednym oddechu", "", true)
            Exercise.EXHALE -> listOf("duration", "Rekord wydechu", "s", true)
            Exercise.PUFFS -> listOf("puffs", "Rekord: wydechów", "", true)
            else -> return null
        }
        val v = SpontaneousHistory.load(this).filter { it.task == ex.name }.mapNotNull { it.value(key as String) }
        if (v.isEmpty()) return null
        val best = if (higher as Boolean) v.max() else v.min()
        return "$label: ${"%.1f".format(best).removeSuffix(",0").removeSuffix(".0")} $unit"
    }

    private fun setStatus(t: CharSequence, c: Int) {
        status.text = t
        status.setTextColor(color(c))
    }

    // ------------------------------------------------------------ TTS / wzorzec

    override fun onInit(s: Int) {
        if (s != TextToSpeech.SUCCESS) return
        val r = tts.setLanguage(Locale("pl", "PL"))
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) return
        tts.setSpeechRate(0.9f)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) {
                if (id?.startsWith(UTT_SCENE) == true) handler.post { if (state == State.SCENE) startSceneRecording() }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) {
                if (id?.startsWith(UTT_SCENE) == true) handler.post { if (state == State.SCENE) startSceneRecording() }
            }
        })
        ttsReady = true
    }

    private fun speak(text: String, id: String, rate: Float = 0.9f) {
        if (!ttsReady) return
        tts.setSpeechRate(rate)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id + (token))
        tts.setSpeechRate(0.9f)
    }

    private fun playSample() {
        if (state == State.RECORDING || state == State.COUNTIN || state == State.ANALYZING || recorder != null) return
        stopPlayer()
        when (ex) {
            Exercise.INTONATION -> speak(intonationItem.text, UTT_SAMPLE, 0.8f)
            Exercise.RHYTHM -> speak(rhythmSentence, UTT_SAMPLE, 0.6f)
            Exercise.LOGOTOMY -> speak(logoText.replace("  ", ", "), UTT_SAMPLE, 0.6f)
            Exercise.EMOTION -> speak(emoSentence, UTT_SAMPLE)
            Exercise.MELODIC -> playMelodicModel()
            Exercise.PACING -> speak(pacingSentence, UTT_SAMPLE, 0.6f)
            Exercise.WALK -> speak(walkTopic, UTT_SAMPLE)
            Exercise.SCENE -> if (state == State.SCENE && turn < scene.lines.size) speak(scene.lines[turn].first, UTT_SAMPLE)
                else speak(ex.instruction, UTT_SAMPLE)
            else -> speak(ex.instruction, UTT_SAMPLE)
        }
    }

    // ------------------------------------------------------------- nagrywanie

    private fun onMain() {
        try {
            onMainUnsafe()
        } catch (t: Throwable) {
            runCatching { CrashLog.save(this, "start: ${ex.name}", t) }
            stopEverything()
            state = State.READY
            mainButton.text = "🎤 Start"
            setStatus("Błąd: ${t.javaClass.simpleName}: ${t.message}", R.color.bad)
        }
    }

    private fun onMainUnsafe() {
        when (state) {
            State.READY -> when (ex) {
                Exercise.SCENE -> startScene()
                Exercise.RHYTHM -> if (rhythmFree) startRhythmFree() else startRhythm()
                Exercise.MELODIC -> startMelodic()
                Exercise.PACING -> startPacing()
                else -> startSimple()
            }
            State.RECORDING, State.SCENE, State.COUNTIN -> recorder?.stop()
            else -> {}
        }
    }

    private fun hasMic(): Boolean {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) return true
        ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1)
        return false
    }

    /**
     * Startuje nagrywanie z podglądem na żywo. withPitch – liczy ton co 40 ms (w wątku nagrywania).
     */
    private fun record(
        endSilenceMs: Int, maxMs: Int, noSpeechMs: Int, withPitch: Boolean,
        unprocessed: Boolean = false,
        onFrameDb: ((Double) -> Unit)? = null,
        onDone: (VoiceRecorder.Result) -> Unit
    ): Boolean {
        if (!hasMic()) return false
        if (ttsReady) tts.stop()
        stopPlayer()
        val my = ++token
        val ring = ShortArray(640)
        var frames = 0
        val frameListener: (ShortArray, Double) -> Unit = { frame, db ->
            System.arraycopy(ring, 320, ring, 0, 320)
            System.arraycopy(frame, 0, ring, 320, minOf(320, frame.size))
            frames++
            var hz = -1.0
            if (withPitch && frames >= 2 && frames % 2 == 0) hz = if (db > -50) ProsodyAnalyzer.pitchOfWindow(ring) else 0.0
            handler.post {
                if (my == token) {
                    meter.setLevel(db)
                    if (hz >= 0) meter.addPitch(hz)
                    onFrameDb?.invoke(db)
                }
            }
        }
        val rec = VoiceRecorder(object : VoiceRecorder.Listener {
            override fun onLevel(level: Float) {}
            override fun onSpeechStart() { if (my == token) speechStart = System.currentTimeMillis() }
            override fun onFinished(result: VoiceRecorder.Result) {
                if (my != token) return
                recorder = null
                onDone(result)
            }
        }, endSilenceMs, maxMs, noSpeechMs, frameListener, unprocessed)
        if (!rec.start()) {
            setStatus("Nie udało się włączyć mikrofonu.", R.color.bad)
            return false
        }
        recorder = rec
        recordStart = System.currentTimeMillis()
        speechStart = 0L
        return true
    }

    private fun startSimple() {
        val (endSilence, maxMs, pitch) = when (ex) {
            Exercise.VOWEL -> Triple(700, 60_000, true)
            Exercise.COUNT -> Triple(1_500, 60_000, false)
            Exercise.ZONE -> Triple(5_000, 180_000, false)
            Exercise.GLIDE -> Triple(1_200, 20_000, true)
            Exercise.INTONATION -> Triple(1_000, 8_000, true)
            Exercise.DDK -> Triple(1_200, 15_000, false)
            Exercise.LONG_READ -> Triple(5_000, 240_000, false)
            Exercise.BREATH_WORDS -> Triple(1_200, 120_000, false)
            Exercise.EXHALE -> Triple(1_500, 90_000, false)
            Exercise.PUFFS -> Triple(2_500, 20_000, false)
            Exercise.LOGOTOMY -> Triple(1_500, 20_000, false)
            Exercise.EMOTION -> Triple(1_200, 12_000, true)
            Exercise.TREMOR -> Triple(1_000, 15_000, true)
            Exercise.FATIGUE -> Triple(4_000, 120_000, false)
            Exercise.NOISE -> Triple(600_000, 180_000, false)
            Exercise.WALK -> Triple(VoiceContent.WALK_MS + 5_000, VoiceContent.WALK_MS, false)
            else -> Triple(1_500, 30_000, false)
        }
        // ćwiczenia z długim, równym dźwiękiem lub szumem oddechu – bez tłumienia szumów telefonu
        val raw = ex in setOf(Exercise.EXHALE, Exercise.PUFFS, Exercise.VOWEL, Exercise.GLIDE, Exercise.TREMOR, Exercise.NOISE)
        liveDb.clear()
        noiseFloorDb = null
        val frameHook: ((Double) -> Unit)? = if (ex == Exercise.NOISE) { db -> onNoiseFrame(db) } else null
        val noSpeech = if (ex == Exercise.NOISE || ex == Exercise.WALK) 30_000 else 10_000
        if (ex == Exercise.NOISE) startNoise()
        if (ex == Exercise.WALK) startAccel()
        if (!record(endSilence, maxMs, noSpeech, pitch, unprocessed = raw, onFrameDb = frameHook) { onRecorded(it) }) {
            stopNoise(); stopAccel(); return
        }
        state = State.RECORDING
        mainButton.text = "■ Stop"
        setStatus(when (ex) {
            Exercise.VOWEL -> "🎤 Weź oddech i mów „aaaa”…"
            Exercise.COUNT -> "🎤 Weź oddech i licz…"
            Exercise.DDK -> "🎤 Powtarzaj „$ddkVariant” przez $DDK_SECONDS sekund…"
            Exercise.GLIDE -> "🎤 Od najniższego do najwyższego tonu…"
            Exercise.ZONE -> "🎤 Czytaj – trzymaj wskaźnik w zielonej strefie"
            Exercise.LONG_READ -> "🎤 Czytaj cały tekst – naciśnij Stop na końcu"
            Exercise.BREATH_WORDS -> "🎤 Weź wdech i czytaj na jednym oddechu…"
            Exercise.EXHALE -> "🎤 Wdech nosem i długie, równe „ffff”…"
            Exercise.PUFFS -> "🎤 Krótkie wydechy przez 10 sekund…"
            Exercise.LOGOTOMY -> "🎤 Czytaj sylaby – każdą osobno, równo…"
            Exercise.EMOTION -> "🎤 Powiedz zdanie ${emoList[emoIdx].first}…"
            Exercise.TREMOR -> "🎤 Spokojne, równe „aaaa”…"
            Exercise.FATIGUE -> "🎤 Licz od 1 do 50… Naciśnij Stop po pięćdziesięciu."
            Exercise.NOISE -> "🤫 Cisza – mierzę szum tła (2 s)…"
            Exercise.WALK -> if (walkPhase == 0) "🎤 Mów na siedząco…" else "🚶 Idź i mów…"
            else -> "🎤 Mów…"
        }, R.color.accent)
        tick()
    }

    private fun tick() {
        if (state != State.RECORDING && state != State.SCENE) return
        val sinceSpeech = if (speechStart > 0) (System.currentTimeMillis() - speechStart) / 1000.0 else 0.0
        when (ex) {
            Exercise.VOWEL, Exercise.EXHALE -> bigNumber.text = if (speechStart > 0) "%.1f s".format(sinceSpeech) else ""
            Exercise.PUFFS -> {
                bigNumber.text = if (speechStart > 0) "${(10 - sinceSpeech).coerceAtLeast(0.0).roundToInt()} s" else ""
                if (speechStart > 0 && sinceSpeech >= 10) recorder?.stop()
            }
            Exercise.DDK -> {
                bigNumber.text = if (speechStart > 0) "${(DDK_SECONDS - sinceSpeech).coerceAtLeast(0.0).roundToInt()} s" else ""
                if (speechStart > 0 && sinceSpeech >= DDK_SECONDS) recorder?.stop()
            }
            Exercise.TREMOR -> {
                bigNumber.text = if (speechStart > 0) "%.1f s".format(sinceSpeech) else ""
                if (speechStart > 0 && sinceSpeech >= 7.5) recorder?.stop()
            }
            Exercise.WALK -> {
                val s = ((System.currentTimeMillis() - recordStart) / 1000).toInt()
                bigNumber.text = "${(VoiceContent.WALK_MS / 1000 - s).coerceAtLeast(0)} s"
            }
            Exercise.ZONE, Exercise.LONG_READ, Exercise.SCENE, Exercise.NOISE, Exercise.FATIGUE -> {
                val s = ((System.currentTimeMillis() - recordStart) / 1000).toInt()
                bigNumber.text = "%d:%02d".format(s / 60, s % 60)
            }
            else -> {}
        }
        handler.postDelayed({ tick() }, 100)
    }

    private fun recordError(r: VoiceRecorder.Result): Boolean {
        val e = r.error ?: return false
        runCatching { CrashLog.save(this, "nagrywanie: ${ex.name}", e) }
        state = State.READY
        mainButton.isEnabled = true
        mainButton.text = "🎤 Start"
        setStatus("Błąd nagrywania: ${e.javaClass.simpleName}: ${e.message}\n(szczegóły pokażą się na ekranie startowym)", R.color.bad)
        return true
    }

    private fun onRecorded(r: VoiceRecorder.Result) {
        bigNumber.text = ""
        stopNoise()
        val motion = stopAccel()
        if (recordError(r)) return
        if (ex == Exercise.WALK && r.speechDetected) {
            walkTakes.add(r)
            walkMotion.add(motion ?: 0.0)
            if (walkPhase == 0) {
                walkPhase = 1
                state = State.READY
                prompt.text = walkPrompt()
                meter.reset()
                mainButton.text = "🚶 Próba 2: w czasie chodzenia"
                setStatus("Dobrze. Teraz wstań i idź spokojnym krokiem – naciśnij Start i mów dalej na ten sam temat.", R.color.text)
                return
            }
        }
        if (!r.speechDetected) {
            state = State.READY
            mainButton.text = "🎤 Start"
            setStatus(if (r.peak < 1500) "Nie usłyszałem głosu. Mów głośniej albo bliżej telefonu i spróbuj jeszcze raz."
                else "Nie wychwyciłem głosu. Spróbuj jeszcze raz.", R.color.warn)
            return
        }
        if (ex == Exercise.EMOTION) {
            emoTakes.add(SpeechMetrics.rawFromNormalized(r.pcm, r.gain))
            runCatching { File(cacheDir, "cwiczenie.wav").writeBytes(RecordingStore.wav(r.pcm)); lastWav = File(cacheDir, "cwiczenie.wav") }
            if (emoTakes.size < emoList.size) {
                emoIdx = emoTakes.size
                state = State.READY
                prompt.text = emotionPrompt()
                meter.reset()
                mainButton.text = "🎤 Nagraj: ${emoList[emoIdx].first}"
                setStatus("Dobrze. Teraz to samo zdanie ${emoList[emoIdx].first}.", R.color.text)
                return
            }
        }
        state = State.ANALYZING
        mainButton.isEnabled = false
        mainButton.text = "⏳"
        setStatus("⏳ Analizuję…", R.color.text_secondary)
        val e = ex
        val my = token
        val ctx = Ctx(e, readingText, intonationItem, ddkVariant, zoneTarget)
        ctx.logo = logoText to logoExpected
        ctx.emotions = emoList.map { it.second }
        ctx.emoTakes = ArrayList(emoTakes)
        ctx.emoSentence = emoSentence
        ctx.noiseDb = noiseFloorDb
        ctx.melodic = melodic
        ctx.pacingSentence = pacingSentence
        ctx.pacingTaps = ArrayList(pacingTaps)
        ctx.noiseType = noiseType
        ctx.noiseLevel = noiseLevel
        ctx.liveDb = ArrayList(liveDb)
        ctx.walkTakes = ArrayList(walkTakes)
        ctx.walkMotion = ArrayList(walkMotion)
        if (e == Exercise.WALK) { walkPhase = 0; walkTakes.clear(); walkMotion.clear() }
        worker.execute {
            val wav = File(cacheDir, "cwiczenie.wav")
            runCatching { wav.writeBytes(RecordingStore.wav(r.pcm)) }
            val out = try { analyze(ctx, r) } catch (t: Throwable) {
                runCatching { CrashLog.save(this, "analiza: ${e.name}", t) }
                null
            }
            handler.post {
                if (my != token) return@post
                lastWav = wav
                if (out == null) {
                    state = State.READY
                    mainButton.isEnabled = true
                    mainButton.text = "🎤 Start"
                    setStatus("Nie udało się przeanalizować nagrania – spróbuj jeszcze raz (mów dłużej / wyraźniej).", R.color.warn)
                } else showResult(out)
            }
        }
    }

    // ----------------------------------------------------------------- analizy

    private class Ctx(
        val ex: Exercise, val reading: Pair<String, String>, val intonation: VoiceContent.IntonationItem,
        val ddk: String, val zone: Double
    ) {
        var logo: Pair<String, Int> = "" to 0
        var emotions: List<String> = emptyList()
        var emoTakes: List<ShortArray> = emptyList()
        var emoSentence = ""
        var noiseDb: Double? = null
        var liveDb: List<Double> = emptyList()
        var walkTakes: List<VoiceRecorder.Result> = emptyList()
        var walkMotion: List<Double> = emptyList()
        var melodic: List<Pair<String, Boolean>> = emptyList()
        var pacingSentence = ""
        var pacingTaps: List<Long> = emptyList()
        var noiseType = ""
        var noiseLevel = 0.0
    }

    /** Wynik do pokazania: nagłówek, karty miar, opcjonalnie kolorowany tekst i wykres. */
    private class Out(val ex: Exercise) {
        var headline = ""
        var headlineColor = R.color.good
        val cards = ArrayList<Triple<String, String, Pair<String, Int>>>()   // (miara, wartość, (komentarz, kolor))
        var colored: CharSequence? = null
        var chart: List<Double>? = null
        var chartTitle = "Głośność w kolejnych odcinkach nagrania:"
        var chartUnit = "dB"
        var values: Map<String, Double?> = emptyMap()
        var detail = ""
        var offerFade = false
        fun card(label: String, value: String, comment: String, c: Int) { cards.add(Triple(label, value, comment to c)) }
    }

    private fun analyze(c: Ctx, r: VoiceRecorder.Result): Out? {
        val raw = SpeechMetrics.rawFromNormalized(r.pcm, r.gain)
        val o = Out(c.ex)
        when (c.ex) {
            Exercise.VOWEL -> {
                val v = VoiceAnalysis.sustainedVowel(raw) ?: return null
                o.headline = "Czas: %.1f s".format(v.durationSec)
                o.headlineColor = if (v.durationSec >= 15) R.color.good else if (v.durationSec >= 8) R.color.warn else R.color.bad
                o.card("Głośność", "${v.meanDb.roundToInt()} dB",
                    if (v.meanDb < -38) "Cicho – spróbuj mocniej, z brzucha." else "Dobra moc głosu.",
                    if (v.meanDb < -38) R.color.warn else R.color.good)
                o.card("Równość głośności", "± %.1f dB".format(v.loudnessSdDb),
                    if (v.loudnessSdDb > 4) "Głośność się wahała – staraj się prowadzić głos równo." else "Równy, stabilny głos.",
                    if (v.loudnessSdDb > 4) R.color.warn else R.color.good)
                o.card("Słabnięcie", "%.1f dB".format(v.dropDb),
                    if (v.dropDb > 6) "Pod koniec głos wyraźnie słabnie – utrzymuj moc do końca oddechu." else "Głos utrzymany do końca.",
                    if (v.dropDb > 6) R.color.warn else R.color.good)
                v.pitchSdSt?.let {
                    o.card("Stabilność tonu", "± %.2f półtonu".format(it),
                        if (it > 0.6) "Ton drżał lub się zmieniał – próbuj trzymać jedną wysokość." else "Stabilny ton (${v.pitchHz?.roundToInt()} Hz).",
                        if (it > 0.6) R.color.warn else R.color.good)
                }
                val tr = runCatching { VoiceAnalysis.tremor(raw) }.getOrNull()
                tr?.let { t ->
                    o.card("Drżenie głosu", tremorLabel(t.level),
                        "Ton: ±%.1f%%, głośność: ±%.0f%%. Dokładniejszy pomiar: ćwiczenie „Drżenie głosu”.".format(t.f0ModPct, t.ampModPct),
                        if (t.level == 0) R.color.good else R.color.warn)
                }
                o.values = mapOf("duration" to v.durationSec, "loudness" to v.meanDb, "loudnessSd" to v.loudnessSdDb,
                    "drop" to v.dropDb, "pitchSd" to v.pitchSdSt, "tremorF0" to tr?.f0ModPct, "tremorAmp" to tr?.ampModPct)
                o.detail = "%.1f s".format(v.durationSec)
            }
            Exercise.GLIDE -> {
                val g = VoiceAnalysis.glide(raw) ?: return null
                o.headline = "Rozpiętość: %.1f półtonu".format(g.rangeSt)
                o.headlineColor = if (g.rangeSt >= 12) R.color.good else if (g.rangeSt >= 7) R.color.warn else R.color.bad
                o.card("Od – do", "${g.minHz.roundToInt()} – ${g.maxHz.roundToInt()} Hz",
                    when {
                        g.rangeSt >= 12 -> "Ponad oktawa – świetnie!"
                        g.rangeSt >= 7 -> "Dobrze. Spróbuj sięgnąć jeszcze wyżej (np. jak pisk) i niżej."
                        else -> "Mała rozpiętość – przesadzaj: zacznij bardzo nisko, skończ bardzo wysoko."
                    }, if (g.rangeSt >= 7) R.color.good else R.color.warn)
                o.values = mapOf("range" to g.rangeSt)
                o.detail = "${g.minHz.roundToInt()}–${g.maxHz.roundToInt()} Hz"
            }
            Exercise.INTONATION -> {
                val i = VoiceAnalysis.intonation(raw) ?: return null
                val want = if (c.intonation.question) VoiceAnalysis.Contour.RISING else VoiceAnalysis.Contour.FALLING
                val ok = i.contour == want
                o.headline = when {
                    ok && c.intonation.question -> "✅ Brzmiało jak pytanie"
                    ok -> "✅ Brzmiało jak stwierdzenie"
                    i.contour == VoiceAnalysis.Contour.UNCLEAR -> "Końcówka była płaska – wyraźniej ${if (c.intonation.question) "podnieś" else "obniż"} ton"
                    c.intonation.question -> "To zabrzmiało jak stwierdzenie – na końcu podnieś ton"
                    else -> "To zabrzmiało jak pytanie – na końcu obniż ton"
                }
                o.headlineColor = if (ok) R.color.good else R.color.warn
                o.card("Zmiana tonu na końcu", "%+.1f półtonu".format(i.finalChangeSt),
                    "Pytanie: wyraźnie w górę (powyżej +1,5). Stwierdzenie: w dół (poniżej −1).",
                    if (ok) R.color.good else R.color.warn)
                o.values = mapOf("correct" to if (ok) 100.0 else 0.0, "change" to i.finalChangeSt)
                o.detail = c.intonation.text
            }
            Exercise.DDK -> {
                val d = VoiceAnalysis.ddk(raw) ?: return null
                o.headline = "%.1f sylaby na sekundę".format(d.rate)
                o.headlineColor = if (d.rate >= 5) R.color.good else if (d.rate >= 3.5) R.color.warn else R.color.bad
                o.card("Sylaby", "${d.syllables} w %.1f s".format(d.durationSec),
                    if (d.rate >= 5) "Szybko i sprawnie." else "Spróbuj trochę szybciej – ale wyraźnie.",
                    if (d.rate >= 5) R.color.good else R.color.warn)
                o.card("Nierówność rytmu", "${d.regularityCv.roundToInt()}%",
                    if (d.regularityCv > 20) "Rytm był nierówny – lepiej wolniej, ale równo." else "Równy rytm.",
                    if (d.regularityCv > 20) R.color.warn else R.color.good)
                o.card("Słabnięcie", "%.1f dB".format(d.dropDb),
                    if (d.dropDb > 6) "Pod koniec sylaby cichły – utrzymuj głośność." else "Głośność utrzymana.",
                    if (d.dropDb > 6) R.color.warn else R.color.good)
                o.values = mapOf("rate" to d.rate, "regularity" to d.regularityCv, "drop" to d.dropDb)
                o.detail = c.ddk
            }
            Exercise.ZONE -> {
                val z = VoiceAnalysis.zone(raw, c.zone) ?: return null
                o.headline = "W zielonej strefie: ${z.inZonePct}% czasu"
                o.headlineColor = if (z.inZonePct >= 70) R.color.good else if (z.inZonePct >= 40) R.color.warn else R.color.bad
                o.card("Za cicho", "${z.belowPct}%", if (z.belowPct > 25) "Często za cicho – mów mocniej." else "OK",
                    if (z.belowPct > 25) R.color.warn else R.color.good)
                o.card("Za głośno", "${z.abovePct}%", if (z.abovePct > 25) "Często powyżej strefy." else "OK",
                    if (z.abovePct > 25) R.color.warn else R.color.good)
                o.card("Średnia głośność", "${z.meanDb.roundToInt()} dB (strefa ${c.zone.roundToInt()} ± 6)",
                    z.fadeDb?.let { if (it > 4) "Pod koniec głos słabł o ${it.roundToInt()} dB." else "Głośność równa do końca." } ?: "",
                    if ((z.fadeDb ?: 0.0) > 4) R.color.warn else R.color.good)
                o.chart = VoiceAnalysis.loudnessSegments(raw, 5.0)
                o.values = mapOf("inZone" to z.inZonePct.toDouble(), "below" to z.belowPct.toDouble(), "loudness" to z.meanDb)
                o.detail = c.reading.first
            }
            Exercise.COUNT -> {
                val hyp = VoskEngine.recognizeFree(r.pcm)
                val nums = VoiceAnalysis.numbers(hyp.words)
                val upTo = VoiceAnalysis.countedUpTo(nums)
                val m = SpeechMetrics.compute(raw, words(hyp))
                o.headline = "Doliczono do $upTo"
                o.headlineColor = if (upTo >= 15) R.color.good else if (upTo >= 8) R.color.warn else R.color.bad
                o.card("Rozpoznane", nums.joinToString(", ").ifEmpty { "—" },
                    if (nums.size > upTo) "Część liczb była niewyraźna lub pominięta." else "Wszystkie liczby po kolei.",
                    if (nums.size > upTo) R.color.warn else R.color.good)
                m.fadeDb?.let {
                    o.card("Słabnięcie głosu", "%.1f dB".format(it),
                        if (it > 5) "Ostatnie liczby były dużo ciszej – lepiej zakończyć wcześniej, ale głośno." else "Głos równy do końca.",
                        if (it > 5) R.color.warn else R.color.good)
                }
                o.values = mapOf("count" to upTo.toDouble(), "fade" to m.fadeDb, "loudness" to m.loudnessDb)
                o.detail = "do $upTo"
            }
            Exercise.LONG_READ -> {
                val hyp = VoskEngine.recognizeFree(r.pcm)
                val ev = SentenceMatcher.evaluate(c.reading.second, hyp.words, hyp.wordConfidences)
                val m = SpeechMetrics.compute(raw, words(hyp))
                val acc = (ev.score * 100).roundToInt()
                o.headline = "Poprawnie przeczytane słowa: $acc%"
                o.headlineColor = if (acc >= 85) R.color.good else if (acc >= 65) R.color.warn else R.color.bad
                o.colored = coloredText(ev.words)
                speechCards(o, m)
                o.chart = VoiceAnalysis.loudnessSegments(raw, 10.0)
                o.values = mapOf("accuracy" to acc.toDouble()) + ExerciseRegistry.speechValues(m)
                o.detail = c.reading.first
            }
            Exercise.LOGOTOMY -> {
                val d = VoiceAnalysis.ddk(raw) ?: return null
                val (text, expected) = c.logo
                val diff = abs(d.syllables - expected)
                val match = 100.0 * minOf(d.syllables, expected) / maxOf(d.syllables, expected)
                o.headline = if (diff <= 1) "✅ Sylab: ${d.syllables} z $expected" else "Sylab: ${d.syllables} z $expected"
                o.headlineColor = if (diff <= 1) R.color.good else R.color.warn
                o.card("Liczba sylab", "${d.syllables} / $expected",
                    when {
                        diff <= 1 -> "Każda sylaba wyraźnie oddzielona."
                        d.syllables < expected -> "Część sylab się zlała – zrób między nimi małe odstępy i wyraźniej otwieraj usta."
                        else -> "Wyszło więcej sylab niż trzeba – mów płynniej, bez dodatkowych przydechów."
                    }, if (diff <= 1) R.color.good else R.color.warn)
                o.card("Równość rytmu", "${d.regularityCv.roundToInt()}% zmienności",
                    if (d.regularityCv > 25) "Rytm był nierówny – spróbuj jak metronom: ta, ta, ta." else "Równy, spokojny rytm.",
                    if (d.regularityCv > 25) R.color.warn else R.color.good)
                o.card("Głośność do końca", "%.1f dB spadku".format(d.dropDb),
                    if (d.dropDb > 6) "Ostatnie sylaby cichły – ostatnia ma być tak samo wyraźna jak pierwsza." else "Wszystkie sylaby równie mocne.",
                    if (d.dropDb > 6) R.color.warn else R.color.good)
                o.values = mapOf("match" to match, "regularity" to d.regularityCv, "drop" to d.dropDb)
                o.detail = text.replace("  ", " ")
            }
            Exercise.EMOTION -> {
                if (c.emoTakes.size < 2) return null
                data class Take(val label: String, val pitchHz: Double?, val rangeSt: Double?, val loudDb: Double?, val sec: Double)
                val takes = c.emoTakes.mapIndexed { i, t ->
                    val f0 = ProsodyAnalyzer.pitchTrack(t).filter { it > 0 }.sorted()
                    val med = if (f0.size >= 10) f0[f0.size / 2] else null
                    val range = if (f0.size >= 20) VoiceAnalysis.semitones(f0[(f0.size * 0.9).toInt().coerceAtMost(f0.size - 1)], f0[f0.size / 10]) else null
                    Take(c.emotions.getOrElse(i) { "?" }, med, range, VoiceAnalysis.zone(t, -26.0)?.meanDb, t.size / 16000.0)
                }
                val meds = takes.mapNotNull { it.pitchHz }.map { VoiceAnalysis.semitones(it) }
                val louds = takes.mapNotNull { it.loudDb }
                val pitchSpread = if (meds.size >= 2) meds.max() - meds.min() else 0.0
                val loudSpread = if (louds.size >= 2) louds.max() - louds.min() else 0.0
                val distinct = pitchSpread >= 2.5 || loudSpread >= 4.0
                o.headline = if (distinct) "✅ Wersje wyraźnie różne" else "Wersje brzmiały dość podobnie"
                o.headlineColor = if (distinct) R.color.good else R.color.warn
                o.card("Różnice między wersjami", "ton %.1f półt. · głośność %.0f dB".format(pitchSpread, loudSpread),
                    if (distinct) "Słychać różne emocje – melodia i siła głosu się zmieniały."
                    else "Spróbuj przesadzić: radość i zdziwienie wyżej i żywiej, smutek niżej i ciszej, złość mocniej.",
                    if (distinct) R.color.good else R.color.warn)
                for (t in takes) {
                    o.card(t.label.replaceFirstChar { it.uppercase() },
                        listOfNotNull(t.pitchHz?.let { "${it.roundToInt()} Hz" }, t.rangeSt?.let { "melodia %.1f półt.".format(it) },
                            t.loudDb?.let { "${it.roundToInt()} dB" }, "%.1f s".format(t.sec)).joinToString(" · "),
                        when (t.label) {
                            "smutek" -> "Smutek zwykle: niżej, ciszej, wolniej."
                            "radość" -> "Radość zwykle: wyżej, żywa melodia."
                            "zdziwienie" -> "Zdziwienie: ton idzie mocno w górę."
                            "złość" -> "Złość: mocniej i twardziej, krócej."
                            "spokój" -> "Spokój: równo, umiarkowanie, bez skoków."
                            "duma" -> "Duma: pewnie, głośniej, ze wzniesieniem."
                            else -> "Obawa: ciszej, niepewnie, z wahaniem."
                        }, R.color.text)
                }
                o.values = mapOf("pitchSpread" to pitchSpread, "loudSpread" to loudSpread,
                    "range" to takes.mapNotNull { it.rangeSt }.takeIf { it.isNotEmpty() }?.average())
                o.detail = "${c.emoSentence} (${c.emotions.joinToString(", ")})"
            }
            Exercise.EXHALE -> {
                // wydech może chwilowo słabnąć – dopuszczamy przerwy do 0,5 s
                val v = VoiceAnalysis.sustainedVowel(raw, maxGapFrames = 50) ?: return null
                o.headline = "Wydech: %.1f s".format(v.durationSec)
                o.headlineColor = if (v.durationSec >= 15) R.color.good else if (v.durationSec >= 8) R.color.warn else R.color.bad
                o.card("Równość wydechu", "± %.1f dB".format(v.loudnessSdDb),
                    if (v.loudnessSdDb > 4) "Strumień powietrza się wahał – wydychaj spokojniej i równiej." else "Równy, spokojny strumień powietrza.",
                    if (v.loudnessSdDb > 4) R.color.warn else R.color.good)
                o.card("Słabnięcie", "%.1f dB".format(v.dropDb),
                    if (v.dropDb > 8) "Pod koniec wydech mocno słabł – zostaw sobie małą rezerwę powietrza." else "Wydech utrzymany do końca.",
                    if (v.dropDb > 8) R.color.warn else R.color.good)
                o.values = mapOf("duration" to v.durationSec, "loudnessSd" to v.loudnessSdDb, "drop" to v.dropDb)
                o.detail = "%.1f s".format(v.durationSec)
            }
            Exercise.PUFFS -> {
                val d = VoiceAnalysis.ddk(raw) ?: return null
                o.headline = "Krótkich wydechów: ${d.syllables}"
                o.headlineColor = if (d.syllables >= 15) R.color.good else R.color.warn
                o.card("Tempo", "%.1f na sekundę".format(d.rate),
                    "Zmieniaj długość wydechów – raz krótko, raz dłużej. Brzuch powinien pracować przy każdym „f”.",
                    R.color.good)
                o.values = mapOf("puffs" to d.syllables.toDouble(), "rate" to d.rate)
                o.detail = "${d.syllables} wydechów"
            }
            Exercise.BREATH_WORDS -> {
                val list = RelaxContent.BREATH_WORDS
                val text = list.joinToString(", ")
                val grammar = (list + ExerciseLists.DEFAULT_WORDS).map { WordMatcher.normalize(it) }.distinct()
                val hyp = VoskEngine.recognize(r.pcm, grammar)
                val ev = SentenceMatcher.evaluate(text, hyp.words, hyp.wordConfidences) { VoskEngine.inVocabulary(it) }
                val reached = VoiceAnalysis.wordsReached(ev.words)
                val prevBest = SpontaneousHistory.load(this).filter { it.task == "BREATH_WORDS" }
                    .mapNotNull { it.value("count") }.maxOrNull()
                val starts = hyp.starts.filterNotNull()
                val ends = hyp.ends.filterNotNull()
                val dur = if (starts.isNotEmpty() && ends.isNotEmpty()) ends.last() - starts.first() else 0.0
                o.headline = if (reached > 0) "Na jednym oddechu: $reached ${slowa(reached)}" else "Nie rozpoznałem słów z listy"
                o.headlineColor = if (reached > 0) R.color.good else R.color.bad
                if (reached > 0) {
                    o.card("Doszedłeś do słowa", "„${list[reached - 1]}”",
                        when {
                            prevBest == null -> "To Twój pierwszy wynik. Następnym razem spróbuj dojść choć o jedno słowo dalej – do „${list.getOrElse(reached) { list.last() }}”."
                            reached > prevBest -> "🎉 Nowy rekord! Poprzednio: ${prevBest.toInt()}."
                            else -> "Rekord: ${prevBest.toInt()}. Spróbuj dojść do „${list.getOrElse(prevBest.toInt()) { list.last() }}”."
                        }, R.color.good)
                    o.card("Czas wydechu", "%.1f s".format(dur),
                        "Czytaj spokojnie i oszczędnie – nie wypuszczaj powietrza między słowami.", R.color.good)
                    val unclear = ev.words.take(reached).count {
                        it.status == SentenceMatcher.WordStatus.UNCLEAR || it.status == SentenceMatcher.WordStatus.WRONG
                    }
                    if (unclear > 0) o.card("Niewyraźne słowa", "$unclear",
                        "Pod koniec oddechu słowa często stają się niewyraźne – lepiej skończyć wcześniej, ale wyraźnie.",
                        R.color.warn)
                    o.colored = breathWordsPrompt(reached, ev.words)
                }
                o.values = mapOf("count" to reached.toDouble(), "duration" to dur)
                o.detail = if (reached > 0) "do „${list[reached - 1]}”" else ""
            }
            Exercise.TREMOR -> {
                val t = VoiceAnalysis.tremor(raw) ?: return null
                o.headline = tremorLabel(t.level)
                o.headlineColor = when (t.level) { 0 -> R.color.good; 1 -> R.color.warn; else -> R.color.bad }
                o.card("Drżenie tonu", "±%.2f%%".format(t.f0ModPct) + (t.f0FreqHz?.let { " (%.1f Hz)".format(it) } ?: ""),
                    when {
                        t.f0ModPct >= 1.2 && t.f0Prominence >= 3 -> "Wysokość głosu wyraźnie faluje w regularnym rytmie."
                        t.f0ModPct >= 0.7 && t.f0Prominence >= 2.5 -> "Lekkie, regularne falowanie wysokości."
                        else -> "Wysokość stabilna."
                    }, if (t.f0ModPct >= 0.7 && t.f0Prominence >= 2.5) R.color.warn else R.color.good)
                o.card("Drżenie głośności", "±%.1f%%".format(t.ampModPct) + (t.ampFreqHz?.let { " (%.1f Hz)".format(it) } ?: ""),
                    when {
                        t.ampModPct >= 10 && t.ampProminence >= 3 -> "Głośność wyraźnie faluje w regularnym rytmie."
                        t.ampModPct >= 6 && t.ampProminence >= 2.5 -> "Lekkie, regularne falowanie głośności."
                        else -> "Głośność stabilna."
                    }, if (t.ampModPct >= 6 && t.ampProminence >= 2.5) R.color.warn else R.color.good)
                if (t.level > 0) t.freqHz?.let { f ->
                    o.card("Rytm drżenia", "%.1f razy na sekundę".format(f),
                        "Tyle razy na sekundę głos „faluje”. Warto obserwować, czy to się zmienia w kolejnych pomiarach.", R.color.text)
                }
                t.jitterPct?.let { j ->
                    o.card("Jitter (nieregularność drgań)", "%.2f%%".format(j),
                        if (j > 1.5) "Drgania fałdów głosowych są nieregularne – głos może brzmieć szorstko." else "Drgania regularne.",
                        if (j > 1.5) R.color.warn else R.color.good)
                }
                t.shimmerPct?.let { sh ->
                    o.card("Shimmer (zmienność siły drgań)", "%.1f%%".format(sh),
                        if (sh > 6) "Siła kolejnych drgań mocno się zmienia – głos może brzmieć chrapliwie." else "Siła drgań równa.",
                        if (sh > 6) R.color.warn else R.color.good)
                }
                o.card("Pomiar", "%.1f s stabilnego „aaa”, ton %d Hz".format(t.durationSec, t.meanHz.roundToInt()),
                    "Wynik orientacyjny (mikrofon telefonu) – nie jest diagnozą. Najlepiej mierzyć zawsze w tych samych warunkach i porównywać wykresy w „Postępach”.",
                    R.color.text_secondary)
                o.chart = t.contour
                o.chartTitle = "Wysokość głosu w czasie (falowanie = drżenie):"
                o.chartUnit = "Hz"
                o.values = mapOf("tremorF0" to t.f0ModPct, "tremorAmp" to t.ampModPct, "tremorHz" to t.freqHz,
                    "jitter" to t.jitterPct, "shimmer" to t.shimmerPct, "pitch" to t.meanHz, "level" to t.level.toDouble())
                o.detail = tremorLabel(t.level)
            }
            Exercise.FATIGUE -> {
                val f = VoiceAnalysis.fatigue(raw) ?: return null
                val hyp = VoskEngine.recognizeFree(r.pcm)
                val upTo = VoiceAnalysis.countedUpTo(VoiceAnalysis.numbers(hyp.words))
                val drop = f.startDb - f.endDb
                val pitchCh = if (f.startHz != null && f.endHz != null) VoiceAnalysis.semitones(f.endHz, f.startHz) else null
                val prev = SpontaneousHistory.load(this).filter { it.task == "FATIGUE" }.lastOrNull()?.value("drop")
                o.headline = if (drop > 6) "Głos słabnie o %.0f dB".format(drop) else "Głos równy do końca"
                o.headlineColor = if (drop > 6) R.color.warn else R.color.good
                o.card("Głośność: początek → koniec", "${f.startDb.roundToInt()} → ${f.endDb.roundToInt()} dB",
                    when {
                        drop > 6 -> "Wyraźny spadek pod koniec – głos się męczy. Rób przerwy i bierz oddech częściej."
                        drop > 3 -> "Lekki spadek głośności pod koniec."
                        else -> "Głośność utrzymana do końca."
                    }, if (drop > 3) R.color.warn else R.color.good)
                pitchCh?.let {
                    o.card("Wysokość głosu: początek → koniec", "%+.1f półtonu".format(it),
                        if (abs(it) > 2) "Wysokość głosu wyraźnie się zmieniła pod koniec." else "Wysokość stabilna.",
                        if (abs(it) > 2) R.color.warn else R.color.good)
                }
                o.card("Doliczono do", if (upTo > 0) "$upTo" else "—",
                    if (upTo in 1..44) "Część liczb była niewyraźna lub nie dokończono do 50." else "", R.color.text)
                prev?.let { p -> o.card("Poprzedni test", "spadek %.0f dB".format(p),
                    "Zrób test rano i wieczorem – zobaczysz, czy głos męczy się w ciągu dnia.", R.color.text_secondary) }
                o.chart = f.segments
                o.values = mapOf("drop" to drop, "pitchChange" to pitchCh, "count" to upTo.toDouble(), "loudness" to f.startDb)
                o.detail = "spadek %.0f dB".format(drop)
            }
            Exercise.NOISE -> {
                val n = c.noiseDb ?: return null
                val speech = c.liveDb.drop(100).filter { it > n + 4 }
                if (speech.size < 50) return null
                val corrected = speech.map { 10 * kotlin.math.log10(Math.pow(10.0, it / 10) - Math.pow(10.0, n / 10)) }
                val mean = corrected.average()
                val inZone = 100.0 * corrected.count { abs(it - c.zone) <= 6 } / corrected.size
                val below = 100.0 * corrected.count { it < c.zone - 6 } / corrected.size
                val snr = mean - n
                val quiet = SpontaneousHistory.load(this).filter { it.task == "ZONE" }.lastOrNull()?.value("loudness")
                o.headline = "W zielonej strefie: ${inZone.roundToInt()}% czasu"
                o.headlineColor = if (inZone >= 70) R.color.good else if (inZone >= 40) R.color.warn else R.color.bad
                o.card("Przewaga głosu nad szumem", "%+.0f dB".format(snr),
                    when {
                        snr >= 10 -> "Głos wyraźnie ponad gwarem – łatwo Cię zrozumieć."
                        snr >= 5 -> "Słychać Cię, ale w głośniejszym miejscu będzie trudniej."
                        else -> "Głos ginie w szumie – mów mocniej, z oddechu, bez krzyku."
                    }, if (snr >= 10) R.color.good else R.color.warn)
                o.card("Twój głos (bez szumu)", "${mean.roundToInt()} dB (strefa ${c.zone.roundToInt()} ± 6)",
                    if (below > 25) "Często poniżej strefy (${below.roundToInt()}% czasu)." else "Dobrze trzymana głośność.",
                    if (below > 25) R.color.warn else R.color.good)
                quiet?.let { q ->
                    val d = mean - q
                    o.card("W porównaniu z ciszą", "%+.0f dB".format(d),
                        if (d >= 2) "W hałasie mówisz głośniej niż w ciszy – tak właśnie powinno być." else "W hałasie mówisz tak samo jak w ciszy (lub ciszej) – spróbuj świadomie dodać głosu.",
                        if (d >= 2) R.color.good else R.color.warn)
                }
                val lvIdx = VoiceContent.NOISE_LEVELS.indexOfFirst { abs(it.second - c.noiseLevel) < 0.005 }
                val lvName = VoiceContent.NOISE_LEVELS.getOrNull(lvIdx)?.first ?: ""
                o.card("Szum tła", "${n.roundToInt()} dB – poziom $lvName (${VoiceContent.NOISES.firstOrNull { it.key == c.noiseType }?.label ?: ""})",
                    when {
                        snr >= 12 && inZone >= 70 && lvIdx in 0 until VoiceContent.NOISE_LEVELS.size - 1 ->
                            "Świetnie Ci idzie – następnym razem spróbuj poziomu „${VoiceContent.NOISE_LEVELS[lvIdx + 1].first}”."
                        snr < 5 && lvIdx > 0 ->
                            "Na tym poziomie jest trudno – wróć do poziomu „${VoiceContent.NOISE_LEVELS[lvIdx - 1].first}” i podnoś stopniowo."
                        snr < 5 -> "Jeśli nadal trudno, ścisz telefon przyciskiem głośności – liczy się różnica między Tobą a szumem."
                        else -> "Zostań na tym poziomie, aż będzie łatwo."
                    }, R.color.text_secondary)
                o.values = mapOf("inZone" to inZone, "loudness" to mean, "snr" to snr, "noise" to n)
                o.detail = c.reading.first
            }
            Exercise.WALK -> {
                if (c.walkTakes.size < 2) return null
                val ms = c.walkTakes.map { t ->
                    val hyp = VoskEngine.recognizeFree(t.pcm)
                    SpeechMetrics.compute(SpeechMetrics.rawFromNormalized(t.pcm, t.gain), words(hyp))
                }
                val (sit, walk) = ms[0] to ms[1]
                val loudD = if (sit.loudnessDb != null && walk.loudnessDb != null) walk.loudnessDb - sit.loudnessDb else null
                val rateD = if (sit.speechRate > 0) 100 * (walk.speechRate - sit.speechRate) / sit.speechRate else null
                val moving = c.walkMotion.getOrNull(1) ?: 0.0
                o.headline = when {
                    loudD == null -> "Porównanie: siedząc i idąc"
                    loudD <= -3 -> "W ruchu głos cichnie o ${(-loudD).roundToInt()} dB"
                    else -> "W ruchu głos się utrzymał"
                }
                o.headlineColor = if (loudD != null && loudD <= -3) R.color.warn else R.color.good
                if (moving < 0.5) o.card("Ruch", "nie wykryto chodu",
                    "Telefon prawie się nie poruszał w 2. próbie – czy na pewno szedłeś? Wynik może nie pokazywać różnicy.", R.color.warn)
                loudD?.let { o.card("Głośność", "${sit.loudnessDb!!.roundToInt()} → ${walk.loudnessDb!!.roundToInt()} dB",
                    if (it <= -3) "Gdy uwagę zajmuje chodzenie, głos słabnie. Ćwicz: idź i mów „za dwóch”." else "Głośność bez zmian – świetnie.",
                    if (it <= -3) R.color.warn else R.color.good) }
                rateD?.let { o.card("Tempo mowy", "%.1f → %.1f syl/s".format(sit.speechRate, walk.speechRate),
                    when {
                        it > 15 -> "W ruchu mówisz szybciej – zwolnij, rób pauzy."
                        it < -15 -> "W ruchu mówisz wolniej i z większymi przerwami – to normalne, gdy uwaga się dzieli."
                        else -> "Tempo podobne."
                    }, if (abs(it) > 15) R.color.warn else R.color.good) }
                o.card("Przerwy na minutę", "%.0f → %.0f".format(sit.pausesPerMinute, walk.pausesPerMinute), "", R.color.text)
                if (sit.clarityPct != null && walk.clarityPct != null) o.card("Wyraźne słowa", "${sit.clarityPct}% → ${walk.clarityPct}%",
                    if (walk.clarityPct < sit.clarityPct - 10) "W ruchu mowa jest mniej wyraźna." else "", 
                    if (walk.clarityPct < sit.clarityPct - 10) R.color.warn else R.color.good)
                o.card("Słowa", "${sit.wordCount} → ${walk.wordCount}", "Liczba słów w 30 sekund.", R.color.text_secondary)
                o.values = mapOf("loudDiff" to loudD, "rateDiff" to rateD, "loudWalk" to walk.loudnessDb,
                    "clarityWalk" to walk.clarityPct?.toDouble(), "motion" to moving)
                o.detail = ""
            }
            Exercise.MELODIC -> {
                val pat = c.melodic
                val pitches = VoiceAnalysis.syllablePitches(raw, pat.size) ?: return null
                if (pitches.size < pat.size / 2) return null
                val st = pitches.map { it?.let { hz -> VoiceAnalysis.semitones(hz) } }
                val hi = pat.indices.filter { pat[it].second && it < st.size && st[it] != null }.map { st[it]!! }
                val lo = pat.indices.filter { !pat[it].second && it < st.size && st[it] != null }.map { st[it]!! }
                if (hi.isEmpty() || lo.isEmpty()) return null
                val diff = hi.average() - lo.average()
                val mid = (hi.average() + lo.average()) / 2
                val marks = pat.indices.map { i ->
                    val v = st.getOrNull(i)
                    when {
                        v == null -> null
                        diff < 1.0 -> !pat[i].second
                        else -> (v > mid) == pat[i].second
                    }
                }
                val ok = marks.count { it == true }
                val pct = 100.0 * ok / pat.size
                o.headline = "Melodia zgodna w ${pct.roundToInt()}%"
                o.headlineColor = if (pct >= 80) R.color.good else if (pct >= 50) R.color.warn else R.color.bad
                o.card("Różnica dźwięków", "%+.1f półtonu".format(diff),
                    when {
                        diff >= 2.5 -> "Wyraźne dwa dźwięki – tak trzymać."
                        diff >= 1.0 -> "Różnica jest, ale mała – wyższe sylaby śpiewaj jeszcze wyżej."
                        else -> "Prawie jeden dźwięk – przesadź: sylaby ze strzałką wyraźnie wyżej, jak w piosence."
                    }, if (diff >= 2.5) R.color.good else R.color.warn)
                if (pitches.size != pat.size) o.card("Sylaby", "${pitches.size} z ${pat.size}",
                    "Nie wszystkie sylaby były osobno – pomaga wolniejsze tempo i wyraźne otwieranie ust.", R.color.warn)
                val sb = SpannableStringBuilder()
                pat.forEachIndexed { i, (syl, high) ->
                    val s0 = sb.length
                    sb.append((if (high) "↑" else "") + syl)
                    val m = marks.getOrNull(i)
                    sb.setSpan(ForegroundColorSpan(color(when (m) { true -> R.color.good; false -> R.color.warn; null -> R.color.text_secondary })),
                        s0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    if (high) sb.setSpan(StyleSpan(Typeface.BOLD), s0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb.append("  ")
                }
                o.colored = sb
                o.values = mapOf("match" to pct, "step" to diff)
                o.detail = pat.joinToString("") { it.first }
            }
            Exercise.PACING -> {
                val hyp = VoskEngine.recognizeFree(r.pcm)
                val ev = SentenceMatcher.evaluate(c.pacingSentence, hyp.words, hyp.wordConfidences)
                val m = SpeechMetrics.compute(raw, words(hyp))
                val acc = (ev.score * 100).roundToInt()
                val taps = c.pacingTaps
                val n = SentenceMatcher.tokens(c.pacingSentence).size
                val iv = taps.zipWithNext { a, b -> (b - a) / 1000.0 }
                val cv = if (iv.size >= 2) 100 * kotlin.math.sqrt(iv.sumOf { (it - iv.average()) * (it - iv.average()) } / iv.size) / iv.average() else null
                val perMin = if (iv.isNotEmpty()) 60 / iv.average() else null
                o.headline = "Wyraźne słowa: $acc%"
                o.headlineColor = if (acc >= 85) R.color.good else if (acc >= 65) R.color.warn else R.color.bad
                o.card("Dotknięcia", "${taps.size} z $n",
                    if (taps.size == n) "Każde słowo miało swoje pole." else "Liczba dotknięć różni się od liczby słów – jedno słowo, jedno pole.",
                    if (taps.size == n) R.color.good else R.color.warn)
                cv?.let { o.card("Równość tempa", "${it.roundToInt()}% zmienności",
                    if (it > 35) "Odstępy między słowami bardzo różne – spróbuj jak metronom." else "Równe, spokojne tempo.",
                    if (it > 35) R.color.warn else R.color.good) }
                perMin?.let { o.card("Tempo", "${it.roundToInt()} słów/min (%.1f syl/s)".format(m.speechRate),
                    if (m.speechRate > 4.5) "Wciąż dość szybko – tablica ma pomóc zwolnić." else "Spokojne tempo – dobrze dla wyrazistości.",
                    if (m.speechRate > 4.5) R.color.warn else R.color.good) }
                o.colored = coloredText(ev.words)
                o.values = mapOf("accuracy" to acc.toDouble(), "tapCv" to cv, "rate" to m.speechRate)
                o.detail = c.pacingSentence
            }
            else -> return null
        }
        return o
    }

    private fun tremorLabel(level: Int) = when (level) {
        0 -> "Nie widać drżenia głosu"
        1 -> "Lekkie drżenie głosu"
        else -> "Wyraźne drżenie głosu"
    }

    // ------------------------------------------------------------- hałas tła

    private fun startNoise() {
        stopNoise()
        noiseTrack = runCatching { SoundSynth.noise(noiseType, noiseLevel).also { it.play() } }.getOrNull()
    }

    private fun stopNoise() {
        noiseTrack?.let { runCatching { it.stop() }; runCatching { it.release() } }
        noiseTrack = null
    }

    private fun previewNoise() {
        if (state != State.READY) return
        startNoise()
        handler.postDelayed({ if (state == State.READY) stopNoise() }, 3000)
    }

    /** Poziom co 20 ms; pierwsze 2 s = pomiar szumu tła. */
    private fun onNoiseFrame(db: Double) {
        if (state != State.RECORDING) return
        liveDb.add(db)
        if (liveDb.size == 100) {
            noiseFloorDb = liveDb.subList(10, 100).sorted()[45]
            setStatus("🎤 Teraz czytaj – przebij się przez gwar. Stop na końcu.", R.color.accent)
        }
    }

    // ------------------------------------------------------------- ruch (akcelerometr)

    private fun startAccel() {
        stopAccel()
        accel.clear()
        val sm = getSystemService(SENSOR_SERVICE) as? android.hardware.SensorManager ?: return
        val sensor = sm.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER) ?: return
        val l = object : android.hardware.SensorEventListener {
            override fun onSensorChanged(e: android.hardware.SensorEvent) {
                val (x, y, z) = Triple(e.values[0].toDouble(), e.values[1].toDouble(), e.values[2].toDouble())
                accel.add(kotlin.math.sqrt(x * x + y * y + z * z))
            }
            override fun onAccuracyChanged(s: android.hardware.Sensor?, a: Int) {}
        }
        sm.registerListener(l, sensor, android.hardware.SensorManager.SENSOR_DELAY_GAME)
        accelListener = l
    }

    /** Zatrzymuje pomiar i zwraca odchylenie standardowe przyspieszenia (m/s²). */
    private fun stopAccel(): Double? {
        val l = accelListener ?: return null
        (getSystemService(SENSOR_SERVICE) as? android.hardware.SensorManager)?.unregisterListener(l)
        accelListener = null
        if (accel.size < 10) return null
        val m = accel.average()
        return kotlin.math.sqrt(accel.sumOf { (it - m) * (it - m) } / accel.size)
    }

    // ------------------------------------------------------------- mowa śpiewana

    private fun melodicBaseHz(): Double =
        SpontaneousHistory.load(this).filter { it.task == "TREMOR" }.lastOrNull()?.value("pitch")?.coerceIn(85.0, 300.0) ?: 150.0

    private fun playMelodicModel() {
        val base = melodicBaseHz()
        val high = base * Math.pow(2.0, 4 / 12.0)
        stopNoise()
        noiseTrack = runCatching {
            SoundSynth.tones(melodic.map { (if (it.second) high else base) to 480 }).also { it.play() }
        }.getOrNull()
    }

    private val vib: android.os.Vibrator? get() = vibrator

    private fun startMelodic() {
        stopNoise()   // wzór (tony) nie może trafić do nagrania
        val beat = 650L
        val total = (3 + melodic.size) * beat + 1600
        if (!record(60_000, total.toInt() + 2000, 15_000, true) { r -> melodicCurrent = -1; prompt.text = melodicPrompt(-1); onRecorded(r) }) return
        state = State.RECORDING
        mainButton.text = "■ Stop"
        setStatus("Wejście: 3 wibracje…", R.color.accent)
        val my = token
        for (k in 0 until 3) handler.postDelayed({
            if (my == token) runCatching { vib?.vibrate(android.os.VibrationEffect.createOneShot(30L, 90)) }
        }, k * beat)
        melodic.forEachIndexed { i, (_, high) ->
            handler.postDelayed({
                if (my != token || state != State.RECORDING) return@postDelayed
                melodicCurrent = i
                prompt.text = melodicPrompt(i)
                setStatus(if (high) "↑ wyżej" else "niżej", R.color.accent)
                runCatching { vib?.vibrate(android.os.VibrationEffect.createOneShot(if (high) 120L else 50L, if (high) 255 else 140)) }
            }, (3 + i) * beat)
        }
        handler.postDelayed({ if (my == token && state == State.RECORDING) recorder?.stop() }, (3 + melodic.size) * beat + 1200)
    }

    // ------------------------------------------------------------- tablica tempa

    private fun startPacing() {
        val board = pacingBoard ?: return
        pacingTaps.clear()
        board.reset()
        if (!record(60_000, 60_000, 15_000, false) { r -> board.enabledTaps = false; board.invalidate(); onRecorded(r) }) return
        state = State.RECORDING
        mainButton.text = "■ Stop"
        setStatus("🎤 Czytaj – przy każdym słowie dotknij kolejnego pola.", R.color.accent)
        board.enabledTaps = true
        board.invalidate()
        val my = token
        board.onTap = { k ->
            pacingTaps.add(System.currentTimeMillis())
            runCatching { vib?.vibrate(android.os.VibrationEffect.createOneShot(20L, 80)) }
            if (k >= board.count) handler.postDelayed({ if (my == token && state == State.RECORDING) recorder?.stop() }, 900)
        }
        tick()
    }

    private fun slowa(n: Int) = when {
        n == 1 -> "słowo"
        n % 10 in 2..4 && n % 100 !in 12..14 -> "słowa"
        else -> "słów"
    }

    /** Lista słów do czytania; po próbie – przeczytane na zielono (niewyraźne na pomarańczowo), reszta szara. */
    private fun breathWordsPrompt(reached: Int, checks: List<SentenceMatcher.WordCheck>? = null): CharSequence {
        val sb = SpannableStringBuilder()
        RelaxContent.BREATH_WORDS.forEachIndexed { i, w ->
            if (i > 0) sb.append(", ")
            val s = sb.length
            sb.append(w)
            if (reached >= 0) {
                val st = checks?.getOrNull(i)?.status
                val col = when {
                    i >= reached -> R.color.text_secondary
                    st == SentenceMatcher.WordStatus.UNCLEAR || st == SentenceMatcher.WordStatus.WRONG ||
                        st == SentenceMatcher.WordStatus.MISSING -> R.color.warn
                    else -> R.color.good
                }
                sb.setSpan(ForegroundColorSpan(color(col)), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                if (i == reached - 1) sb.setSpan(StyleSpan(Typeface.BOLD), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        return sb
    }

    private fun words(h: VoskEngine.Hypothesis): List<SpeechMetrics.Word> = h.words.indices.mapNotNull { i ->
        val s = h.starts.getOrNull(i) ?: return@mapNotNull null
        val e = h.ends.getOrNull(i) ?: return@mapNotNull null
        SpeechMetrics.Word(h.words[i], s, e, h.wordConfidences.getOrNull(i))
    }

    private fun speechCards(o: Out, m: SpeechMetrics.Result) {
        m.clarityPct?.let {
            o.card("Zrozumiałość", "$it%", if (it >= 85) "Wyraźnie." else "Część słów niewyraźna.",
                if (it >= 85) R.color.good else R.color.warn)
        }
        m.loudnessDb?.let { db ->
            val fade = m.fadeDb?.takeIf { it >= 4 }
            o.card("Głośność", "${db.roundToInt()} dB",
                (if (db < -38) "Cicho. " else "Dobra głośność. ") + (fade?.let { "Pod koniec ciszej o ${it.roundToInt()} dB." } ?: "Równo do końca."),
                if (db < -38 || fade != null) R.color.warn else R.color.good)
        }
        o.card("Tempo", "%.1f syl/s".format(m.speechRate),
            if (m.speechRate > 5) "Szybko – zwolnij." else if (m.speechRate < 2.5) "Wolno." else "Dobre tempo.",
            if (m.speechRate in 2.5..5.0) R.color.good else R.color.warn)
        if (m.verbalFillers.isNotEmpty()) {
            val total = m.verbalFillers.values.sum()
            o.card("Protezy językowe", "$total",
                m.verbalFillers.entries.joinToString(", ") { "„${it.key}” ×${it.value}" } + ". Spróbuj zastąpić je pauzą.",
                if (total >= 3) R.color.warn else R.color.good)
        }
        m.pitchRangeSt?.let {
            o.card("Melodia", "%.1f półtonu".format(it), if (it < 3) "Monotonnie – więcej melodii." else "Żywa melodia.",
                if (it < 3) R.color.warn else R.color.good)
        }
    }

    private fun coloredText(checks: List<SentenceMatcher.WordCheck>): CharSequence {
        val sb = SpannableStringBuilder()
        checks.forEachIndexed { k, c ->
            if (k > 0) sb.append(" ")
            val s = sb.length
            sb.append(c.word)
            val col = when (c.status) {
                WordStatus.OK -> R.color.good
                WordStatus.UNCLEAR -> R.color.warn
                WordStatus.WRONG, WordStatus.MISSING -> R.color.bad
                WordStatus.SKIPPED -> R.color.text_secondary
            }
            sb.setSpan(ForegroundColorSpan(color(col)), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (c.status != WordStatus.OK) sb.setSpan(UnderlineSpan(), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return sb
    }

    // ------------------------------------------------------- mówienie w rytm

    private fun startRhythm() {
        if (!hasMic()) return
        val beatMs = (1000 / rhythmRate).toLong()
        val countIn = 3
        val total = rhythmSyllables.size
        val maxMs = ((countIn + total + 4) * beatMs + 3000).toInt()
        // dźwięk metronomu trafia do mikrofonu – wibracja i samo światło nie
        if (!record(600_000, maxMs, maxMs, false) { onRhythmRecorded(it, free = false) }) return
        state = State.COUNTIN
        mainButton.text = "■ Stop"
        var beat = 0
        val my = token
        val runnable = object : Runnable {
            override fun run() {
                if (my != token || (state != State.COUNTIN && state != State.RECORDING)) return
                if (beat < countIn) {
                    cue(false)
                    bigNumber.text = "${countIn - beat}"
                    setStatus("Przygotuj się…", R.color.text_secondary)
                } else {
                    state = State.RECORDING
                    val i = beat - countIn
                    bigNumber.text = ""
                    setStatus("🎤 Jedna sylaba na uderzenie", R.color.accent)
                    if (i < total) { cue(i == rhythmStressIdx); prompt.text = rhythmPrompt(i) }
                    else if (i >= total + 1) { prompt.text = rhythmPrompt(total); recorder?.stop(); return }
                }
                beat++
                handler.postDelayed(this, beatMs)
            }
        }
        handler.post(runnable)
    }

    /** Wygaszanie podpowiedzi: to samo zdanie bez rytmu, użytkownik sam włącza i kończy nagranie. */
    private fun offerFree() {
        showExercise()
        rhythmFree = true
        prompt.text = rhythmPrompt(-1)
        setStatus("Teraz to samo zdanie bez podpowiedzi. Postaraj się mówić w tym samym spokojnym tempie.", R.color.text)
        mainButton.text = "🎤 Start bez rytmu"
    }

    private fun startRhythmFree() {
        if (!record(1_500, 25_000, 10_000, false) { onRhythmRecorded(it, free = true) }) return
        state = State.RECORDING
        mainButton.text = "■ Stop"
        setStatus("🎤 Czytaj spokojnie, bez rytmu…", R.color.accent)
    }

    private fun onRhythmRecorded(r: VoiceRecorder.Result, free: Boolean) {
        bigNumber.text = ""
        if (recordError(r)) return
        if (!r.speechDetected) {
            state = State.READY; mainButton.text = if (free) "🎤 Start bez rytmu" else "▶ Start"
            setStatus("Nie usłyszałem głosu – spróbuj jeszcze raz, trochę głośniej.", R.color.warn)
            return
        }
        state = State.ANALYZING
        mainButton.isEnabled = false
        setStatus("⏳ Analizuję…", R.color.text_secondary)
        val sentence = rhythmSentence
        val target = rhythmRate
        val sylCount = rhythmSyllables.size
        val cued = lastCuedRate
        val my = token
        worker.execute {
            val wav = File(cacheDir, "cwiczenie.wav")
            runCatching { wav.writeBytes(RecordingStore.wav(r.pcm)) }
            var measured: Double? = null
            val out = try {
                val grammar = (SentenceMatcher.tokens(sentence).map { WordMatcher.normalize(it) } + ExerciseLists.DEFAULT_WORDS +
                    ExerciseLists.load(this, ExerciseLists.MODE_SENTENCES).flatMap { s -> SentenceMatcher.tokens(s).map { WordMatcher.normalize(it) } })
                    .filter { it.isNotEmpty() }.distinct()
                val hyp = VoskEngine.recognize(r.pcm, grammar)
                val ev = SentenceMatcher.evaluate(sentence, hyp.words, hyp.wordConfidences) { VoskEngine.inVocabulary(it) }
                val starts = hyp.starts.filterNotNull()
                val ends = hyp.ends.filterNotNull()
                val o = Out(Exercise.RHYTHM)
                o.colored = coloredText(ev.words)
                val acc = (ev.score * 100).roundToInt()
                if (starts.isNotEmpty() && ends.isNotEmpty() && ends.last() > starts.first()) {
                    val rate = sylCount / (ends.last() - starts.first())
                    measured = rate
                    if (!free) {
                        val dev = 100 * abs(rate - target) / target
                        o.headline = if (dev <= 15) "✅ Tempo zgodne z rytmem" else if (rate > target) "Trochę szybciej niż rytm" else "Trochę wolniej niż rytm"
                        o.headlineColor = if (dev <= 15) R.color.good else R.color.warn
                        o.card("Twoje tempo", "%.1f syl/s (rytm: %.1f)".format(rate, target),
                            "Odchylenie: ${dev.roundToInt()}%. " + if (dev <= 15) "Dobrze trzymasz rytm." else "Spokojnie – wsłuchaj się w uderzenia i dopasuj do nich.",
                            if (dev <= 15) R.color.good else R.color.warn)
                        o.values = mapOf("deviation" to dev, "accuracy" to acc.toDouble())
                        o.offerFade = true
                    } else {
                        val base = cued ?: target
                        val change = 100 * (rate - base) / base
                        o.headline = when {
                            abs(change) <= 15 -> "✅ Tempo utrzymane bez podpowiedzi"
                            change > 0 -> "Bez rytmu mowa przyspieszyła"
                            else -> "Bez rytmu mówiłeś wolniej"
                        }
                        o.headlineColor = if (abs(change) <= 15) R.color.good else R.color.warn
                        o.card("Z rytmem → bez rytmu", "%.1f → %.1f syl/s".format(base, rate),
                            when {
                                abs(change) <= 15 -> "Świetnie – rytm został „w głowie”. Możesz spróbować szybszego tempa."
                                change > 0 -> "Przyspieszenie o ${change.roundToInt()}%. Nic nie szkodzi – poćwicz jeszcze raz z rytmem, potem znów bez."
                                else -> "Zwolnienie o ${(-change).roundToInt()}%. Spokojne tempo jest w porządku."
                            }, if (abs(change) <= 15) R.color.good else R.color.warn)
                        o.values = mapOf("accuracy" to acc.toDouble(), "freeRate" to rate, "fadeChange" to change)
                    }
                } else {
                    o.headline = "Nie udało się zmierzyć tempa – spróbujmy jeszcze raz"
                    o.headlineColor = R.color.warn
                    o.values = mapOf("accuracy" to acc.toDouble())
                }
                o.card("Wyraźne słowa", "$acc%", if (acc >= 85) "Wyraźnie." else "Kilka słów warto powtórzyć – są podkreślone.",
                    if (acc >= 85) R.color.good else R.color.warn)
                o.detail = (if (free) "bez rytmu: " else "%.1f syl/s: ".format(target)) + sentence
                o
            } catch (t: Throwable) { null }
            handler.post {
                if (my != token) return@post
                lastWav = wav
                if (!free) lastCuedRate = measured
                rhythmFree = false
                if (out == null) { state = State.READY; mainButton.isEnabled = true; setStatus("Nie udało się przeanalizować – spróbujmy jeszcze raz.", R.color.warn) }
                else showResult(out)
            }
        }
    }

    // ------------------------------------------------------------------ scenki

    private fun startScene() {
        if (!hasMic()) return
        stopEverything()
        state = State.SCENE
        turn = 0
        turnRetried = false
        sceneRaw.clear()
        sceneWords.clear()
        dialog.clear()
        prompt.textSize = 19f
        prompt.gravity = android.view.Gravity.START
        mainButton.text = "■ Skończyłem"
        mainButton.isEnabled = false
        sceneTurn()
    }

    private fun appendDialog(who: String, text: String, colorRes: Int) {
        if (dialog.isNotEmpty()) dialog.append("\n\n")
        val s = dialog.length
        dialog.append(who).append(" ")
        dialog.setSpan(StyleSpan(Typeface.BOLD), s, dialog.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        val t = dialog.length
        dialog.append(text)
        dialog.setSpan(ForegroundColorSpan(color(colorRes)), t, dialog.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        prompt.text = SpannableStringBuilder(dialog)
        (prompt.parent as? android.widget.ScrollView)?.post { (prompt.parent as android.widget.ScrollView).fullScroll(View.FOCUS_DOWN) }
    }

    private fun sceneTurn() {
        if (state != State.SCENE) return
        if (turn >= scene.lines.size) { finishScene(); return }
        val (line, hint) = scene.lines[turn]
        appendDialog("🗨", line, R.color.accent)
        setStatus("🔊 Słuchaj…  (podpowiedź: $hint)", R.color.text_secondary)
        mainButton.isEnabled = false
        if (ttsReady) speak(line, UTT_SCENE) else handler.postDelayed({ startSceneRecording() }, 1500)
    }

    private fun startSceneRecording() {
        if (state != State.SCENE) return
        val hint = scene.lines.getOrNull(turn)?.second ?: ""
        if (!record(2_500, 40_000, 10_000, false) { onSceneRecorded(it) }) return
        mainButton.isEnabled = true
        setStatus("🎤 Twoja kolej – $hint", R.color.accent)
        tick()
    }

    private fun onSceneRecorded(r: VoiceRecorder.Result) {
        bigNumber.text = ""
        if (recordError(r)) { state = State.READY; return }
        mainButton.isEnabled = false
        if (!r.speechDetected) {
            if (!turnRetried) {
                turnRetried = true
                setStatus("Nie usłyszałem odpowiedzi – powtórzę pytanie.", R.color.warn)
                handler.postDelayed({ if (state == State.SCENE && ttsReady) speak(scene.lines[turn].first, UTT_SCENE) else startSceneRecording() }, 1200)
            } else {
                turnRetried = false
                turn++
                handler.postDelayed({ sceneTurn() }, 800)
            }
            return
        }
        turnRetried = false
        setStatus("⏳ …", R.color.text_secondary)
        val my = token
        worker.execute {
            val hyp = runCatching { VoskEngine.recognizeFree(r.pcm) }.getOrNull()
            val raw = SpeechMetrics.rawFromNormalized(r.pcm, r.gain)
            handler.post {
                if (my != token || state != State.SCENE) return@post
                sceneRaw.add(raw)
                sceneWords.add(hyp?.let { words(it) } ?: emptyList())
                appendDialog("🙂", hyp?.text?.replace("[unk]", "…")?.ifEmpty { "(niezrozumiałe)" } ?: "(niezrozumiałe)", R.color.text)
                turn++
                handler.postDelayed({ sceneTurn() }, 600)
            }
        }
    }

    private fun finishScene() {
        state = State.ANALYZING
        setStatus("⏳ Analizuję rozmowę…", R.color.text_secondary)
        val raws = ArrayList(sceneRaw)
        val ws = ArrayList(sceneWords)
        val transcript = SpannableStringBuilder(dialog)
        val title = scene.title
        val my = token
        worker.execute {
            // łączymy odpowiedzi w jedno nagranie (z 0,5 s ciszy między nimi)
            val gap = ShortArray(8000)
            val total = raws.sumOf { it.size + gap.size }
            val all = ShortArray(total)
            val words = ArrayList<SpeechMetrics.Word>()
            var pos = 0
            for ((k, raw) in raws.withIndex()) {
                val off = pos / 16000.0
                System.arraycopy(raw, 0, all, pos, raw.size)
                ws[k].forEach { w -> words.add(w.copy(start = w.start + off, end = w.end + off)) }
                pos += raw.size + gap.size
            }
            val wav = File(cacheDir, "cwiczenie.wav")
            runCatching {
                val bytes = ByteArray(all.size * 2)
                for (i in all.indices) { bytes[2 * i] = (all[i].toInt() and 0xFF).toByte(); bytes[2 * i + 1] = ((all[i].toInt() shr 8) and 0xFF).toByte() }
                wav.writeBytes(RecordingStore.wav(bytes))
            }
            val o = Out(Exercise.SCENE)
            if (words.isEmpty()) {
                o.headline = "Nie rozpoznałem odpowiedzi"
                o.headlineColor = R.color.bad
            } else {
                val m = SpeechMetrics.compute(all, words)
                o.headline = "Scenka „$title” – ${m.wordCount} słów"
                speechCards(o, m)
                o.values = ExerciseRegistry.speechValues(m)
            }
            o.colored = transcript
            o.detail = title
            handler.post {
                if (my != token) return@post
                lastWav = wav
                showResult(o)
            }
        }
    }

    // ------------------------------------------------------------------ wyniki

    private fun showResult(o: Out) {
        state = State.RESULT
        exercisePanel.visibility = View.GONE
        resultPanel.visibility = View.VISIBLE
        result.removeAllViews()
        if (o.values.isNotEmpty()) runCatching { SpontaneousHistory.appendGeneric(this, o.ex.name, o.values, o.detail) }

        fun text(t: CharSequence, size: Float, c: Int = R.color.text, bold: Boolean = false, top: Int = 0) =
            TextView(this).apply {
                text = t; textSize = size; setTextColor(color(c))
                if (bold) setTypeface(typeface, Typeface.BOLD)
                setPadding(0, dp(top), 0, dp(4))
                result.addView(this)
            }
        text("${o.ex.icon}  ${o.ex.title}", 21f, R.color.accent, bold = true)
        text(o.headline, 24f, o.headlineColor, bold = true, top = 8)

        for ((label, value, cm) in o.cards) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(8), dp(12), dp(8))
                setBackgroundResource(R.drawable.bg_card)
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
            }
            card.addView(TextView(this).apply {
                text = "$label:  $value"; textSize = 18f
                setTypeface(typeface, Typeface.BOLD); setTextColor(color(cm.second))
            })
            if (cm.first.isNotEmpty()) card.addView(TextView(this).apply {
                text = cm.first; textSize = 15f; setTextColor(color(R.color.text))
            })
            result.addView(card)
        }
        o.chart?.takeIf { it.size >= 2 }?.let { seg ->
            text(o.chartTitle, 16f, bold = true, top = 12)
            result.addView(ChartView(this).apply {
                setBackgroundResource(R.drawable.bg_card)
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(190))
                setData(seg, listOf("początek", "koniec"), o.chartUnit)
            })
        }
        o.colored?.let {
            text(when (o.ex) {
                Exercise.SCENE -> "Rozmowa:"
                Exercise.BREATH_WORDS -> "Przeczytane słowa (zielone), niewyraźne (pomarańczowe):"
                else -> "Tekst (zielone – dobrze, podkreślone – niewyraźne):"
            }, 16f, bold = true, top = 12)
            text(it, 18f)
        }
        if (o.offerFade && lastCuedRate != null) {
            result.addView(Button(this, null, 0, R.style.PrimaryButton).apply {
                text = "🎯  Teraz to samo zdanie bez rytmu"
                textSize = 17f
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56)).apply { topMargin = dp(12) }
                setOnClickListener { offerFree() }
            })
            text("Wygaszanie podpowiedzi: sprawdzimy, czy spokojne tempo zostanie bez metronomu.", 14f, R.color.text_secondary)
        }
        val best = bestText()
        if (best != null) text(best, 15f, R.color.text_secondary, top = 10)
        findViewById<Button>(R.id.vPlayButton).isEnabled = lastWav?.exists() == true
    }

    // ------------------------------------------------------------------ różne

    private fun playLast() {
        val f = lastWav ?: return
        stopPlayer()
        try {
            player = MediaPlayer().apply {
                setDataSource(f.absolutePath)
                setOnCompletionListener { stopPlayer() }
                prepare(); start()
            }
        } catch (e: Exception) { stopPlayer() }
    }

    private fun stopPlayer() {
        player?.let { runCatching { it.stop() }; it.release() }
        player = null
    }

    private fun stopEverything() {
        token++
        handler.removeCallbacksAndMessages(null)
        recorder?.cancel()
        recorder = null
        stopNoise()
        stopAccel()
        pacingBoard?.enabledTaps = false
        if (ttsReady) tts.stop()
        stopPlayer()
        if (::bigNumber.isInitialized) bigNumber.text = ""
        if (::mainButton.isInitialized) mainButton.isEnabled = true
    }

    override fun onPause() {
        super.onPause()
        if (state == State.RECORDING || state == State.COUNTIN || state == State.SCENE) {
            showExercise()
            setStatus("Przerwano – naciśnij Start, aby zacząć od nowa.", R.color.text_secondary)
        } else if (ttsReady) tts.stop()
    }

    override fun onDestroy() {
        stopEverything()
        worker.shutdown()
        tts.shutdown()
        tone?.release()
        super.onDestroy()
    }
}
