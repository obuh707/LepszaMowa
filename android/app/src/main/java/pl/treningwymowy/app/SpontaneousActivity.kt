package pl.treningwymowy.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Typeface
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import pl.treningwymowy.app.SpontaneousContent.Task
import pl.treningwymowy.app.SpontaneousAnalyzer.Analysis
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.roundToInt

class SpontaneousActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    companion object {
        const val EXTRA_TASK = "task"
        private const val PREFS_PHOTOS = "photos"
        private const val KEY_PHOTOS = "uris"
        private const val MAX_MS = 120_000
        private const val CATEGORY_MS = 60_000
        private const val OPENING_MS = 30_000
        private const val THINK_SILENCE_MS = 8_000
        private const val UTT_READY = "ready_"
    }

    private enum class State { MENU, READY, RECORDING, ANALYZING, RESULT }

    // --- widoki ---
    private lateinit var menuPanel: View
    private lateinit var menuList: LinearLayout
    private lateinit var menuInfo: TextView
    private lateinit var taskPanel: View
    private lateinit var taskTitle: TextView
    private lateinit var taskInstruction: TextView
    private lateinit var taskImage: ImageView
    private lateinit var taskPrompt: TextView
    private lateinit var toggleTextButton: Button
    private lateinit var timerText: TextView
    private lateinit var micLevel: View
    private lateinit var meter: LiveMeterView
    private lateinit var taskStatus: TextView
    private lateinit var mainButton: Button
    private lateinit var resultPanel: View
    private lateinit var resultContainer: LinearLayout
    private var photosButton: Button? = null
    private var unsplashButton: Button? = null
    private var llmButton: Button? = null
    private lateinit var taskCredit: TextView

    // --- stan ---
    private var state = State.MENU
    private var task = Task.QUESTION
    private var question = ""
    private var words3: List<String> = emptyList()
    private var category = ""
    private var story: SpontaneousContent.Story? = null
    private var photo: Uri? = null
    private var useUnsplash = false                 // bieżące zdjęcie z Unsplash zamiast z galerii
    private var unsplashPhoto: Unsplash.Photo? = null
    private var storyTextVisible = false

    // --- zadania z planem (kroki zaznaczane przyciskiem) ---
    private var scenario: SpontaneousContent.Scenario? = null
    private var sellText = ""
    private var spineHero = ""
    private var steps: List<String> = emptyList()
    private var stepIndex = 0
    private val stepTimes = mutableListOf<Long>()   // ms od początku nagrania, w którym zaczął się krok
    private var userStopped = false
    // --- krócej i krócej ---
    private var brevityTopic = ""
    private var brevityRound = 0
    private val brevityCounts = mutableListOf<Int>()
    // --- tak, i… / krótko mówiąc ---
    private var yesAnd = ""
    private var ramble: SpontaneousContent.Story? = null
    // --- opowiadanie, rozmowa, humor ---
    private var openingTopic = ""
    private var sensesTopic = ""
    private var smallTalk = ""
    private var intro: SpontaneousContent.Intro? = null
    private var rallyLine = ""
    private var paraLine = ""
    private var iSituation = ""
    private var injectTopic = ""
    private var injectWords: List<String> = emptyList()
    private var injectShown = 0
    private var similarPair = ""
    private var storyStart = ""
    private var explainTopic = ""
    private var moralTopic = ""
    private var compliment = ""
    private var praiseSit = ""
    private var openQ: SpontaneousContent.OpenQ? = null
    private var complaint = ""
    private var humorTopic: SpontaneousContent.HTopic? = null
    private var joke: SpontaneousContent.Joke? = null
    // --- słowa i pamięć ---
    private var letter = "K"
    private var spanLen = 3
    private var spanFails = 0
    private var spanBest = 0
    private var spanSentence = ""
    private val spanUsed = mutableSetOf<String>()
    private val spanLog = mutableListOf<Triple<String, Boolean, String>>()   // (zdanie, udane, usłyszane)
    private var series: SpontaneousContent.Series? = null
    // --- zła nazwa ---
    private var wnCurrent: SpontaneousContent.Thing? = null
    private var wnPool = ArrayDeque<SpontaneousContent.Thing>()
    private val wnShown = mutableListOf<SpontaneousContent.Thing>()
    private val wnReactions = mutableListOf<Long>()
    private var wnSkipped = 0
    private var wnAwaiting = false
    private var wnShownAt = 0L
    private var wnTimeout: Runnable? = null

    private lateinit var tts: TextToSpeech
    private var ttsReady = false
    private var lectorOn = true
    private var recorder: VoiceRecorder? = null
    private var recordStart = 0L
    private val worker = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var lastWav: File? = null
    private var token = 0

    private val pickPhotos = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNullOrEmpty()) return@registerForActivityResult
        val set = photoSet().toMutableSet()
        for (u in uris) {
            runCatching { contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            set.add(u.toString())
        }
        savePhotos(set)
        updatePhotosButton()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_spontaneous)
        SystemBars.apply(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        title = getString(R.string.spontaneous_title)

        menuPanel = findViewById(R.id.menuPanel)
        menuList = findViewById(R.id.menuList)
        menuInfo = findViewById(R.id.menuInfo)
        taskPanel = findViewById(R.id.taskPanel)
        taskTitle = findViewById(R.id.taskTitle)
        taskInstruction = findViewById(R.id.taskInstruction)
        taskImage = findViewById(R.id.taskImage)
        taskCredit = findViewById(R.id.taskCredit)
        taskCredit.movementMethod = android.text.method.LinkMovementMethod.getInstance()
        taskPrompt = findViewById(R.id.taskPrompt)
        toggleTextButton = findViewById(R.id.toggleTextButton)
        timerText = findViewById(R.id.timerText)
        micLevel = findViewById(R.id.spMicLevel)
        meter = LiveMeterView(this)
        (micLevel as android.widget.FrameLayout).addView(meter, android.widget.FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        taskStatus = findViewById(R.id.taskStatus)
        mainButton = findViewById(R.id.mainButton)
        resultPanel = findViewById(R.id.resultPanel)
        resultContainer = findViewById(R.id.resultContainer)

        lectorOn = getSharedPreferences("settings", MODE_PRIVATE).getBoolean("lector", true)
        buildMenu()

        mainButton.setOnClickListener {
            when (state) {
                State.READY -> startRecording()
                State.RECORDING -> {
                    if (task in SpontaneousContent.STEP_TASKS && stepIndex < steps.size - 1) nextStep()
                    else { userStopped = true; recorder?.stop() }
                }
                else -> {}
            }
        }
        findViewById<Button>(R.id.listenInstructionButton).setOnClickListener { readTask(force = true) }
        findViewById<Button>(R.id.otherTaskButton).setOnClickListener { stopEverything(); newContent(); showTask() }
        findViewById<Button>(R.id.taskMenuButton).setOnClickListener { showMenu() }
        toggleTextButton.setOnClickListener {
            storyTextVisible = !storyTextVisible
            showPromptForTask()
        }
        findViewById<Button>(R.id.playRecordingButton).setOnClickListener { playLast() }
        findViewById<Button>(R.id.againButton).setOnClickListener { showTask() }  // „Krócej i krócej” – od 1. rundy
        findViewById<Button>(R.id.nextButton).setOnClickListener { newContent(); showTask() }
        findViewById<Button>(R.id.resultMenuButton).setOnClickListener { showMenu() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (state == State.MENU) finish() else showMenu()
            }
        })

        tts = TextToSpeech(this, this, LectorVoiceDialog.engine(this))
        intent.getStringExtra(EXTRA_TASK)?.let { key ->
            runCatching { Task.valueOf(key) }.getOrNull()?.let { t -> ensureModel { task = t; newContent(); showTask() } }
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1)
        }
    }

    // ------------------------------------------------------------------ menu

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun buildMenu() {
        var lastSection = "basic"
        for (t in Task.values()) {
            if (t.section != lastSection) {
                lastSection = t.section
                val sec = SpontaneousContent.SECTIONS[t.section]!!
                menuList.addView(TextView(this).apply {
                    text = sec.title
                    textSize = 19f
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(ContextCompat.getColor(this@SpontaneousActivity, R.color.accent))
                    setPadding(dp(4), dp(22), dp(4), 0)
                })
                menuList.addView(TextView(this).apply {
                    text = sec.info
                    textSize = 15f
                    setTextColor(ContextCompat.getColor(this@SpontaneousActivity, R.color.text_secondary))
                    setPadding(dp(4), dp(2), dp(4), dp(2))
                })
            }
            menuList.addView(Button(this).apply {
                text = "${t.icon}  ${t.title}"
                textSize = 21f
                isAllCaps = false
                gravity = android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
                setPadding(dp(18), 0, dp(18), 0)
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(72))
                    .apply { topMargin = dp(8) }
                setOnClickListener { ensureModel { task = t; newContent(); showTask() } }
            })
            if (t == Task.PICTURE) {
                photosButton = Button(this).apply {
                    textSize = 15f
                    isAllCaps = false
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52))
                    setOnClickListener { managePhotos() }
                }
                menuList.addView(photosButton)
                unsplashButton = Button(this).apply {
                    textSize = 15f
                    isAllCaps = false
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52))
                        .apply { topMargin = dp(4) }
                    setOnClickListener { unsplashSettings() }
                }
                menuList.addView(unsplashButton)
                updatePhotosButton()
            }
        }
        llmButton = Button(this).apply {
            textSize = 17f
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(60))
                .apply { topMargin = dp(24) }
            setOnClickListener { llmSettings() }
        }
        menuList.addView(llmButton)
        updateLlmButton()
        menuList.addView(Button(this).apply {
            text = getString(R.string.progress_button)
            textSize = 20f
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(68))
                .apply { topMargin = dp(24) }
            setOnClickListener { startActivity(Intent(this@SpontaneousActivity, ProgressActivity::class.java)) }
        })
    }

    private fun showMenu() {
        stopEverything()
        state = State.MENU
        menuPanel.visibility = View.VISIBLE
        taskPanel.visibility = View.GONE
        resultPanel.visibility = View.GONE
    }

    // --------------------------------------------------------------- zdjęcia

    private fun photoSet(): Set<String> =
        getSharedPreferences(PREFS_PHOTOS, MODE_PRIVATE).getStringSet(KEY_PHOTOS, emptySet()) ?: emptySet()

    private fun savePhotos(set: Set<String>) {
        getSharedPreferences(PREFS_PHOTOS, MODE_PRIVATE).edit().putStringSet(KEY_PHOTOS, HashSet(set)).apply()
    }

    private fun updatePhotosButton() {
        photosButton?.text = tr("Moje zdjęcia do opisu: ${photoSet().size} – dodaj / usuń", "My photos to describe: ${photoSet().size} – add / remove")
        unsplashButton?.text = if (Unsplash.enabled(this)) tr("🌐 Losowe zdjęcia z Unsplash: włączone", "🌐 Random photos from Unsplash: on")
            else tr("🌐 Losowe zdjęcia z Unsplash: wyłączone", "🌐 Random photos from Unsplash: off")
    }

    /** Klucz Unsplash (Access Key) i włączenie losowych zdjęć. */
    private fun unsplashSettings() {
        val pad = dp(16)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(pad, pad / 2, pad, 0) }
        val keyEdit = android.widget.EditText(this).apply {
            hint = "Access Key"
            setText(Unsplash.key(this@SpontaneousActivity))
            isSingleLine = true
            textSize = 15f
        }
        val on = android.widget.CheckBox(this).apply {
            text = tr("Używaj losowych zdjęć z Unsplash", "Use random photos from Unsplash")
            isChecked = Unsplash.enabled(this@SpontaneousActivity) || Unsplash.key(this@SpontaneousActivity).isEmpty()
        }
        box.addView(keyEdit); box.addView(on)
        AlertDialog.Builder(this)
            .setTitle(tr("Zdjęcia z Unsplash", "Photos from Unsplash"))
            .setMessage(tr("Wklej klucz „Access Key” ze strony unsplash.com/developers (Your apps → Twoja aplikacja). " +
                "Klucz zostaje tylko w telefonie. Potrzebny jest internet. Gdy Unsplash nie odpowie, pokażę Twoje zdjęcia.",
                "Paste the “Access Key” from unsplash.com/developers (Your apps → your app). " +
                "The key stays on your phone only. Internet is required. If Unsplash doesn’t respond, I’ll show your photos."))
            .setView(box)
            .setPositiveButton(tr("Zapisz", "Save")) { _, _ ->
                Unsplash.save(this, keyEdit.text.toString(), on.isChecked)
                updatePhotosButton()
            }
            .setNegativeButton(tr("Anuluj", "Cancel"), null)
            .show()
    }

    // ------------------------------------------------------- analiza AI

    private fun updateLlmButton() {
        val cfg = SpeechLlm.config(this)
        llmButton?.text = tr("🤖 Składnia i sens (AI): ", "🤖 Grammar and sense (AI): ") + if (cfg.ready) tr("włączona – ", "on – ") + cfg.provider.label.substringBefore(" (") else tr("wyłączona", "off")
    }

    /** Wybór dostawcy modelu językowego, klucz API, model i włączenie analizy składni i sensu. */
    private fun llmSettings() {
        val cfg = SpeechLlm.config(this)
        val pad = dp(16)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(pad, pad / 2, pad, 0) }
        val group = android.widget.RadioGroup(this)
        val ids = HashMap<Int, SpeechLlm.Provider>()
        for (p in SpeechLlm.Provider.values()) {
            val rb = android.widget.RadioButton(this).apply { text = p.label; textSize = 15f; id = View.generateViewId() }
            ids[rb.id] = p
            group.addView(rb)
            if (p == cfg.provider) rb.isChecked = true
        }
        fun label(t: String) = TextView(this).apply { text = t; textSize = 14f; setPadding(0, dp(10), 0, 0)
            setTextColor(ContextCompat.getColor(this@SpontaneousActivity, R.color.text_secondary)) }
        val keyLabel = label("")
        val keyEdit = android.widget.EditText(this).apply {
            isSingleLine = true; textSize = 15f
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val modelEdit = android.widget.EditText(this).apply { isSingleLine = true; textSize = 15f }
        val urlLabel = label(tr("Adres serwera (np. https://openrouter.ai/api/v1):", "Server address (e.g. https://openrouter.ai/api/v1):"))
        val urlEdit = android.widget.EditText(this).apply { isSingleLine = true; textSize = 15f; setText(cfg.url) }
        val on = android.widget.CheckBox(this).apply {
            text = tr("Oceniaj składnię i sens po każdej wypowiedzi", "Check grammar and sense after every answer")
            isChecked = cfg.on || cfg.key.isEmpty()
        }
        var current = cfg.provider
        fun showProvider(p: SpeechLlm.Provider) {
            current = p
            keyLabel.text = tr("Klucz API (${p.keyHint}):", "API key (${p.keyHint}):")
            keyEdit.setText(SpeechLlm.keyFor(this, p))
            modelEdit.setText(SpeechLlm.modelFor(this, p))
            val openai = p == SpeechLlm.Provider.OPENAI
            urlLabel.visibility = if (openai) View.VISIBLE else View.GONE
            urlEdit.visibility = if (openai) View.VISIBLE else View.GONE
        }
        group.setOnCheckedChangeListener { _, id -> ids[id]?.let { showProvider(it) } }
        box.addView(group)
        box.addView(keyLabel); box.addView(keyEdit)
        box.addView(label("Model:")); box.addView(modelEdit)
        box.addView(urlLabel); box.addView(urlEdit)
        box.addView(on)
        showProvider(cfg.provider)
        fun save() {
            SpeechLlm.save(this, current, keyEdit.text.toString(), modelEdit.text.toString(), urlEdit.text.toString(), on.isChecked)
            updateLlmButton()
        }
        val dlg = AlertDialog.Builder(this)
            .setTitle(tr("Analiza składni i sensu (AI)", "Grammar and sense analysis (AI)"))
            .setMessage(tr("Po wypowiedzi rozpoznany TEKST (bez nagrania) jest wysyłany do wybranego modelu językowego, " +
                "który ocenia budowę zdań, logikę i zgodność z zadaniem oraz podpowiada, jak powiedzieć to lepiej. " +
                "Działa w zadaniach z mówieniem pełnymi zdaniami. Potrzebny jest internet i własny klucz API – zostaje tylko w telefonie.",
                "After each answer, the recognised TEXT (not the recording) is sent to the chosen language model, " +
                "which rates sentence structure, logic and relevance to the task and suggests how to say it better. " +
                "Works in tasks where you speak in full sentences. Needs internet and your own API key – it stays on your phone only."))
            .setView(android.widget.ScrollView(this).apply { addView(box) })
            .setPositiveButton(tr("Zapisz", "Save")) { _, _ -> save() }
            .setNeutralButton(tr("Sprawdź", "Test"), null)
            .setNegativeButton(tr("Anuluj", "Cancel"), null)
            .create()
        dlg.setOnShowListener {
            dlg.getButton(android.content.DialogInterface.BUTTON_NEUTRAL).setOnClickListener { btn ->
                btn.isEnabled = false
                val test = SpeechLlm.Config(current, keyEdit.text.toString().trim(),
                    modelEdit.text.toString().trim().ifEmpty { current.defaultModel },
                    urlEdit.text.toString().trim().ifEmpty { SpeechLlm.DEFAULT_OPENAI_URL }, true)
                Thread {
                    val r = runCatching { SpeechLlm.test(test) }
                    handler.post {
                        btn.isEnabled = true
                        if (isFinishing) return@post
                        r.onSuccess { info(tr("Połączenie działa ✅", "Connection works ✅"), tr("Model ${test.model} odpowiedział: „${it.take(60)}”", "Model ${test.model} replied: “${it.take(60)}”")) }
                            .onFailure { info(tr("Nie działa", "Not working"), it.message ?: tr("brak połączenia", "no connection")) }
                    }
                }.start()
            }
        }
        dlg.show()
    }

    private fun managePhotos() {
        val n = photoSet().size
        val b = AlertDialog.Builder(this)
            .setTitle(tr("Zdjęcia do opisywania", "Photos to describe"))
            .setMessage(tr("Wybierz z galerii zdjęcia, które będziesz opisywać – najlepiej takie, na których coś się dzieje (rodzina, wycieczki, uroczystości). Teraz: $n.", "Choose photos from your gallery to describe – ideally ones where something is happening (family, trips, celebrations). Now: $n."))
            .setPositiveButton(tr("Dodaj zdjęcia", "Add photos")) { _, _ -> pickPhotos.launch(arrayOf("image/*")) }
            .setNegativeButton(tr("Zamknij", "Close"), null)
        if (n > 0) b.setNeutralButton(tr("Usuń wszystkie", "Remove all")) { _, _ -> savePhotos(emptySet()); updatePhotosButton() }
        b.show()
    }

    /** Wczytuje zdjęcie pomniejszone i obrócone zgodnie z EXIF. */
    private fun loadBitmap(uri: Uri, maxDim: Int = 1400): Bitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) sample *= 2
        val bmp = contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        }
        val rotation = contentResolver.openInputStream(uri)?.use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        if (bmp != null && rotation != 0f)
            Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(rotation) }, true)
        else bmp
    } catch (e: Exception) {
        null
    }

    // ------------------------------------------------------------ model mowy

    private fun ensureModel(then: () -> Unit) {
        when {
            VoskEngine.isLoaded -> then()
            VoskEngine.isInstalled(this) -> loadModel(then)
            else -> AlertDialog.Builder(this)
                .setTitle(tr("Pobrać model mowy?", "Download the speech model?"))
                .setMessage(tr("Mowa spontaniczna jest analizowana w telefonie. Potrzebny jest polski model mowy (ok. 50 MB) – pobiera się tylko raz.", "Spontaneous speech is analysed on the phone. It needs an English speech model (about 40 MB) – it downloads only once."))
                .setPositiveButton(tr("Pobierz", "Download")) { _, _ -> downloadModel(then) }
                .setNegativeButton(tr("Anuluj", "Cancel"), null)
                .show()
        }
    }

    private fun downloadModel(then: () -> Unit) {
        menuInfo.text = tr("Pobieranie modelu…", "Downloading model…")
        worker.execute {
            try {
                VoskEngine.download(this) { pct ->
                    handler.post { menuInfo.text = if (pct in 0..99) tr("Pobieranie modelu… $pct%", "Downloading model… $pct%") else tr("Rozpakowywanie…", "Unpacking…") }
                }
                handler.post { loadModel(then) }
            } catch (e: Exception) {
                handler.post {
                    menuInfo.setText(R.string.spontaneous_info)
                    info(tr("Błąd pobierania", "Download error"), tr("Sprawdź internet i spróbuj ponownie.\n(${e.message})", "Check the internet and try again.\n(${e.message})"))
                }
            }
        }
    }

    private fun loadModel(then: () -> Unit) {
        menuInfo.text = tr("Wczytywanie modelu mowy…", "Loading speech model…")
        worker.execute {
            try {
                VoskEngine.load(this)
                handler.post { menuInfo.setText(R.string.spontaneous_info); then() }
            } catch (e: Throwable) {
                handler.post {
                    menuInfo.setText(R.string.spontaneous_info)
                    info(tr("Błąd modelu", "Model error"), tr("Nie udało się wczytać modelu mowy.\n(${e.message})", "Could not load the speech model.\n(${e.message})"))
                }
            }
        }
    }

    // --------------------------------------------------------------- zadania

    /** Losuje nową treść dla bieżącego typu zadania. */
    private fun newContent() {
        when (task) {
            Task.QUESTION -> question = SpontaneousContent.QUESTIONS.filter { it != question }.random()
            Task.STORY3 -> {
                val pool = ExerciseLists.load(this, ExerciseLists.MODE_WORDS)
                    .let { if (it.size >= 3) it else ExerciseLists.DEFAULT_WORDS }
                words3 = pool.shuffled().distinctBy { WordMatcher.normalize(it) }.take(3)
            }
            Task.PICTURE -> {
                useUnsplash = Unsplash.enabled(this)
                unsplashPhoto = null
                val photos = photoSet().toList()
                photo = if (photos.isEmpty()) null
                    else Uri.parse(photos.filter { it != photo?.toString() }.ifEmpty { photos }.random())
            }
            Task.CATEGORY -> category = SpontaneousContent.CATEGORIES.filter { it != category }.random()
            Task.RETELL -> {
                story = SpontaneousContent.STORIES.filter { it != story }.random()
                storyTextVisible = false
            }
            Task.STRUCTURE -> {
                scenario = SpontaneousContent.SCENARIOS.filter { it != scenario }.random()
                steps = scenario!!.plan.steps
            }
            Task.SELL -> {
                sellText = tr("Sprzedaj ${SpontaneousContent.PRODUCTS.random()} ${SpontaneousContent.BUYERS.random()}.",
                    "Sell ${SpontaneousContent.PRODUCTS.random()} to ${SpontaneousContent.BUYERS.random()}.")
                steps = SpontaneousContent.PLAN_PSB.steps
            }
            Task.SPINE -> {
                spineHero = SpontaneousContent.SPINE_HEROES.filter { it != spineHero }.random()
                steps = SpontaneousContent.SPINE_STEPS
            }
            Task.BREVITY -> brevityTopic = SpontaneousContent.BREVITY_TOPICS.filter { it != brevityTopic }.random()
            Task.YES_AND -> yesAnd = SpontaneousContent.YES_AND_PROMPTS.filter { it != yesAnd }.random()
            Task.SUMMARY -> {
                ramble = SpontaneousContent.RAMBLES.filter { it != ramble }.random()
                storyTextVisible = false
            }
            Task.WRONG_NAME -> {}
            Task.OPENING -> openingTopic = SpontaneousContent.OPENING_TOPICS.filter { it != openingTopic }.random()
            Task.SENSES -> sensesTopic = SpontaneousContent.SENSES_TOPICS.filter { it != sensesTopic }.random()
            Task.SMALL_TALK -> smallTalk = SpontaneousContent.SMALL_TALK_PROMPTS.filter { it != smallTalk }.random()
            Task.INTRODUCE -> intro = SpontaneousContent.INTROS.filter { it != intro }.random()
            Task.RALLY -> { rallyLine = SpontaneousContent.RALLY_LINES.filter { it != rallyLine }.random(); steps = SpontaneousContent.RALLY_STEPS }
            Task.PARAPHRASE -> paraLine = SpontaneousContent.PARAPHRASE_LINES.filter { it != paraLine }.random()
            Task.I_MESSAGE -> { iSituation = SpontaneousContent.I_SITUATIONS.filter { it != iSituation }.random(); steps = SpontaneousContent.I_STEPS }
            Task.BREATH -> question = SpontaneousContent.QUESTIONS.filter { it != question }.random()
            Task.WORD_INJECT -> {
                injectTopic = SpontaneousContent.INJECT_TOPICS.filter { it != injectTopic }.random()
                injectWords = SpontaneousContent.INJECT_WORDS.shuffled().take(SpontaneousContent.INJECT_MAX); injectShown = 0
            }
            Task.STORY_START -> storyStart = SpontaneousContent.STORY_STARTS.filter { it != storyStart }.random()
            Task.MORAL -> { moralTopic = SpontaneousContent.MORAL_TOPICS.filter { it != moralTopic }.random(); steps = SpontaneousContent.MORAL_STEPS }
            Task.SIMILAR -> similarPair = SpontaneousContent.SIMILAR_PAIRS.filter { it != similarPair }.random()
            Task.FLOW -> {}
            Task.EXPLAIN -> explainTopic = SpontaneousContent.EXPLAIN_TOPICS.filter { it != explainTopic }.random()
            Task.COMPLIMENT -> compliment = SpontaneousContent.COMPLIMENTS.filter { it != compliment }.random()
            Task.PRAISE -> praiseSit = SpontaneousContent.PRAISE_SITUATIONS.filter { it != praiseSit }.random()
            Task.OPEN_QUESTION -> openQ = SpontaneousContent.OPEN_QUESTIONS.filter { it != openQ }.random()
            Task.CALM_REPLY -> {
                complaint = SpontaneousContent.COMPLAINTS.filter { it != complaint }.random()
                steps = SpontaneousContent.CALM_STEPS
            }
            Task.HUMOR -> {
                val h = SpontaneousContent.HUMOR_TOPICS.filter { it != humorTopic }.random()
                humorTopic = h
                steps = listOf(tr("Prawda – co każdy wie o: ${h.nom}", "The truth – what everyone knows about ${h.nom}"), tr("Nie znoszę ${h.gen}, bo…", "I can’t stand ${h.gen} because…"), tr("Uwielbiam ${h.acc}, bo…", "I love ${h.acc} because…"))
            }
            Task.PUNCHLINE -> joke = SpontaneousContent.JOKES.filter { it != joke }.random()
            Task.LETTER -> letter = SpontaneousContent.LETTERS.filter { it != letter }.random()
            Task.SPAN -> {}
            Task.AUTOMATIC -> series = SpontaneousContent.SERIES.filter { it != series }.random()
        }
    }

    /** Nowe zdanie o bieżącej długości (unika powtórek w tej serii). */
    private fun pickSpanSentence() {
        val pool = SpontaneousContent.SPAN_SENTENCES[spanLen] ?: SpontaneousContent.SPAN_SENTENCES.values.flatten()
        spanSentence = (pool.filter { it !in spanUsed }.ifEmpty { pool }).random()
        spanUsed += spanSentence
    }

    private fun showTask() {
        stopEverything()
        if (task == Task.PICTURE && photo == null && !useUnsplash) {
            showMenu()
            AlertDialog.Builder(this)
                .setTitle(tr("Brak zdjęć", "No photos"))
                .setMessage(tr("Najpierw dodaj z galerii kilka zdjęć do opisywania.", "First add a few photos from your gallery to describe."))
                .setPositiveButton(tr("Dodaj zdjęcia", "Add photos")) { _, _ -> pickPhotos.launch(arrayOf("image/*")) }
                .setNegativeButton(tr("Anuluj", "Cancel"), null)
                .show()
            return
        }
        menuPanel.visibility = View.GONE
        resultPanel.visibility = View.GONE
        taskPanel.visibility = View.VISIBLE
        taskTitle.text = "${task.icon}  ${task.title}"
        taskInstruction.text = task.instruction
        brevityRound = 0
        brevityCounts.clear()
        if (task == Task.SPAN) {
            spanLen = 3; spanFails = 0; spanBest = 0; spanLog.clear(); spanUsed.clear()
            pickSpanSentence()
        }
        stepIndex = 0
        wnCurrent = null
        timerText.visibility = View.INVISIBLE
        micLevel.visibility = View.INVISIBLE

        taskImage.visibility = View.GONE
        toggleTextButton.visibility = View.GONE
        taskCredit.visibility = View.GONE
        if (task == Task.PICTURE && useUnsplash) {
            showUnsplashPicture()
            return
        }
        if (task == Task.PICTURE) {
            val bmp = photo?.let { loadBitmap(it) }
            if (bmp == null) {
                // zdjęcie usunięte z telefonu – wyrzuć z listy i spróbuj innego
                savePhotos(photoSet() - (photo?.toString() ?: ""))
                updatePhotosButton()
                photo = null
                newContent()
                showTask()
                return
            }
            taskImage.setImageBitmap(bmp)
            taskImage.visibility = View.VISIBLE
        }
        showPromptForTask()
        setReady(reading = true)
        readTask(force = false)
    }

    /** Pobiera losowe zdjęcie z Unsplash w tle; po błędzie wraca do zdjęć z galerii. */
    private fun showUnsplashPicture() {
        showPromptForTask()
        state = State.READY
        mainButton.isEnabled = false
        mainButton.text = "⏳"
        taskStatus.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
        taskStatus.text = tr("⏳ Pobieram zdjęcie z Unsplash…", "⏳ Getting a photo from Unsplash…")
        val my = token
        val key = Unsplash.key(this)
        worker.execute {
            val result = runCatching {
                val p = Unsplash.randomScene(key)
                val bmp = Unsplash.loadBitmap(p.imageUrl)
                Unsplash.trackDownload(key, p)
                p to bmp
            }
            handler.post {
                if (my != token || state == State.MENU) return@post
                result.onSuccess { (p, bmp) ->
                    unsplashPhoto = p
                    taskImage.setImageBitmap(bmp)
                    taskImage.visibility = View.VISIBLE
                    taskCredit.text = unsplashCredit(p)
                    taskCredit.visibility = View.VISIBLE
                    mainButton.isEnabled = true
                    setReady(reading = true)
                    readTask(force = false)
                }.onFailure { e ->
                    val msg = e.message ?: tr("brak połączenia", "no connection")
                    if (photoSet().isNotEmpty()) {
                        useUnsplash = false
                        photo = Uri.parse(photoSet().random())
                        showTask()
                        taskStatus.setTextColor(ContextCompat.getColor(this, R.color.warn))
                        taskStatus.text = tr("Unsplash: $msg Pokazuję Twoje zdjęcie.", "Unsplash: $msg Showing your photo.")
                    } else {
                        mainButton.isEnabled = false
                        taskStatus.setTextColor(ContextCompat.getColor(this, R.color.warn))
                        taskStatus.text = tr("Nie udało się pobrać zdjęcia: $msg Naciśnij „Inne”, aby spróbować ponownie, albo dodaj swoje zdjęcia.", "Could not get a photo: $msg Press “Other” to try again, or add your own photos.")
                    }
                }
            }
        }
    }

    /** „Zdjęcie: Autor / Unsplash” – oba z linkami (wymóg wytycznych Unsplash). */
    private fun unsplashCredit(p: Unsplash.Photo): CharSequence {
        val sb = android.text.SpannableStringBuilder(tr("Zdjęcie: ", "Photo: "))
        fun link(text: String, url: String) {
            val s = sb.length
            sb.append(text)
            sb.setSpan(object : android.text.style.ClickableSpan() {
                override fun onClick(widget: View) {
                    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                }
            }, s, sb.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        link(p.author, p.authorUrl)
        sb.append(" / ")
        link("Unsplash", "https://unsplash.com/?" + Unsplash.UTM)
        return sb
    }

    private fun showPromptForTask() {
        taskPrompt.textSize = 28f
        taskPrompt.text = when (task) {
            Task.QUESTION -> question
            Task.STORY3 -> words3.joinToString("   ·   ")
            Task.PICTURE -> ""
            Task.CATEGORY -> tr("Kategoria:\n$category", "Category:\n$category")
            Task.RETELL -> {
                toggleTextButton.visibility = View.VISIBLE
                toggleTextButton.setText(if (storyTextVisible) R.string.hide_text else R.string.show_text)
                if (storyTextVisible) {
                    taskPrompt.textSize = 20f
                    story!!.text
                } else tr("„${story!!.title}”", "“${story!!.title}”")
            }
            Task.STRUCTURE, Task.SELL, Task.SPINE, Task.CALM_REPLY, Task.HUMOR, Task.RALLY, Task.I_MESSAGE -> stepsPrompt()
            Task.INTRODUCE -> { taskPrompt.textSize = 22f; "${intro!!.kind}\n\n${intro!!.situation}" }
            Task.PARAPHRASE -> { taskPrompt.textSize = 22f; tr("„$paraLine”", "“$paraLine”") }
            Task.BREATH -> question
            Task.MORAL -> stepsPrompt()
            Task.WORD_INJECT -> { taskPrompt.textSize = 22f; injectPrompt() }
            Task.STORY_START -> { taskPrompt.textSize = 22f; tr("„$storyStart”", "“$storyStart”") }
            Task.SIMILAR -> tr("Co łączy:\n$similarPair?", "What do these have in common:\n$similarPair?")
            Task.FLOW -> { taskPrompt.textSize = 22f; tr("Rozejrzyj się i mów:\nco widzisz, słyszysz, czujesz, myślisz…", "Look around and talk:\nwhat you see, hear, feel, think…") }
            Task.EXPLAIN -> explainTopic
            Task.COMPLIMENT -> tr("„$compliment”", "“$compliment”")
            Task.PRAISE -> { taskPrompt.textSize = 22f; praiseSit }
            Task.LETTER -> { taskPrompt.textSize = 30f; tr("Litera:\n$letter", "Letter:\n$letter") }
            Task.SPAN -> { taskPrompt.textSize = 24f; tr("🔊 Posłuchaj i powtórz\n\nZdanie z $spanLen słów", "🔊 Listen and repeat\n\nSentence of $spanLen words") +
                (if (spanBest > 0) tr("\n(najlepiej: $spanBest)", "\n(best: $spanBest)") else "") }
            Task.AUTOMATIC -> {
                taskPrompt.textSize = 26f
                val sr = series!!
                if (sr.proverb) tr("„${sr.prompt}”\n\nDokończ przysłowie", "“${sr.prompt}”\n\nFinish the saying") else sr.prompt
            }
            Task.OPENING -> { taskPrompt.textSize = 24f; openingTopic }
            Task.SENSES -> { taskPrompt.textSize = 24f; "$sensesTopic\n\n👁  👂  👃  👅  ✋" }
            Task.SMALL_TALK -> tr("„$smallTalk”", "“$smallTalk”")
            Task.OPEN_QUESTION -> {
                taskPrompt.textSize = 24f
                tr("Zamiast:\n„${openQ!!.closed}”\n\nzapytaj tak, żeby ktoś opowiedział historię.", "Instead of:\n“${openQ!!.closed}”\n\nask so that someone tells a story.")
            }
            Task.PUNCHLINE -> {
                taskPrompt.textSize = 24f
                val sb = SpannableStringBuilder(joke!!.setup + " … ")
                val st = sb.length
                sb.append(joke!!.punch)
                sb.setSpan(ForegroundColorSpan(ContextCompat.getColor(this, R.color.accent)), st, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(android.text.style.RelativeSizeSpan(1.25f), st, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb
            }
            Task.BREVITY -> {
                taskPrompt.textSize = 24f
                tr("$brevityTopic\n\nRunda ${brevityRound + 1} z 3:  ok. ${SpontaneousContent.BREVITY_TARGETS[brevityRound]} słów", "$brevityTopic\n\nRound ${brevityRound + 1} of 3:  about ${SpontaneousContent.BREVITY_TARGETS[brevityRound]} words")
            }
            Task.YES_AND -> tr("„$yesAnd”", "“$yesAnd”")
            Task.SUMMARY -> {
                toggleTextButton.visibility = View.VISIBLE
                toggleTextButton.setText(if (storyTextVisible) R.string.hide_text else R.string.show_text)
                if (storyTextVisible) {
                    taskPrompt.textSize = 20f
                    ramble!!.text
                } else tr("„${ramble!!.title}”", "“${ramble!!.title}”")
            }
            Task.WRONG_NAME -> wnCurrent?.let {
                taskPrompt.textSize = 110f
                it.emoji
            } ?: run {
                taskPrompt.textSize = 22f
                tr("Po starcie pojawi się pierwszy przedmiot.\nMasz ${SpontaneousContent.WRONG_NAME_MS / 1000} sekund.", "After you start, the first object will appear.\nYou have ${SpontaneousContent.WRONG_NAME_MS / 1000} seconds.")
            }
        }
    }

    /** Sytuacja i plan wypowiedzi – bieżący krok wyróżniony, zrobione wyszarzone. */
    private fun stepsPrompt(): CharSequence {
        taskPrompt.textSize = 19f
        val header = stepHeader()
        val sb = SpannableStringBuilder()
        sb.append(header)
        sb.setSpan(android.text.style.RelativeSizeSpan(1.2f), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        if (task == Task.STRUCTURE) {
            val s = sb.length
            sb.append(tr("\nPlan: ${scenario!!.plan.name}", "\nPlan: ${scenario!!.plan.name}"))
            sb.setSpan(ForegroundColorSpan(ContextCompat.getColor(this, R.color.text_secondary)), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(StyleSpan(Typeface.NORMAL), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        sb.append("\n")
        val recording = state == State.RECORDING
        steps.forEachIndexed { i, st ->
            sb.append("\n")
            val s = sb.length
            val mark = when {
                recording && i < stepIndex -> "✓ "
                recording && i == stepIndex -> "➜ "
                else -> "${i + 1}. "
            }
            sb.append(mark + st)
            val c = when {
                recording && i < stepIndex -> R.color.text_secondary
                recording && i == stepIndex -> R.color.accent
                else -> R.color.text
            }
            sb.setSpan(ForegroundColorSpan(ContextCompat.getColor(this, c)), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (!(recording && i == stepIndex)) sb.setSpan(StyleSpan(Typeface.NORMAL), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            else sb.setSpan(android.text.style.RelativeSizeSpan(1.15f), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return sb
    }

    /** „Niespodziewane słowo”: temat, aktualne słowo i wcześniejsze. */
    private fun injectPrompt(): CharSequence {
        if (injectShown == 0) return tr("Temat: $injectTopic\n\nSłowa pojawią się po starcie.", "Topic: $injectTopic\n\nThe words will appear after you start.")
        val sb = SpannableStringBuilder(tr("Temat: $injectTopic\n\nWpleć słowo:\n", "Topic: $injectTopic\n\nWeave in the word:\n"))
        val st = sb.length
        sb.append(injectWords[injectShown - 1])
        sb.setSpan(ForegroundColorSpan(ContextCompat.getColor(this, R.color.accent)), st, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.setSpan(android.text.style.RelativeSizeSpan(1.6f), st, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.setSpan(StyleSpan(Typeface.BOLD), st, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        if (injectShown > 1) sb.append(tr("\n\nwcześniej: ", "\n\nearlier: ") + injectWords.take(injectShown - 1).joinToString(", "))
        return sb
    }

    private fun stepHeader(): String = when (task) {
        Task.STRUCTURE -> scenario!!.text
        Task.SELL -> sellText
        Task.CALM_REPLY -> tr("„$complaint”", "“$complaint”")
        Task.RALLY -> tr("„$rallyLine”", "“$rallyLine”")
        Task.I_MESSAGE -> iSituation
        Task.MORAL -> tr("Temat: $moralTopic", "Topic: $moralTopic")
        Task.HUMOR -> tr("Temat: ${humorTopic!!.nom}", "Topic: ${humorTopic!!.nom}")
        else -> tr("Bohater: $spineHero", "Hero: $spineHero")
    }

    /** Krótka nazwa kroku na przycisk („Problem – co nie działa” → „Problem”). */
    private fun shortStep(st: String) = SpontaneousAnalyzer.shortStep(st)

    private fun nextStep() {
        stepIndex++
        stepTimes.add(System.currentTimeMillis() - recordStart)
        showPromptForTask()
        mainButton.text = if (stepIndex < steps.size - 1) tr("➜ Dalej: ${shortStep(steps[stepIndex + 1])}", "➜ Next: ${shortStep(steps[stepIndex + 1])}") else tr("■ Skończyłem", "■ I’m done")
    }

    private fun setReady(reading: Boolean = false) {
        state = State.READY
        mainButton.isEnabled = true
        mainButton.text = tr("🎤 Zaczynam mówić", "🎤 Start speaking")
        taskStatus.setTextColor(ContextCompat.getColor(this, R.color.text))
        taskStatus.text = when {
            reading && task == Task.RETELL -> tr("🔊 Posłuchaj historyjki…", "🔊 Listen to the story…")
            reading && task == Task.SUMMARY -> tr("🔊 Posłuchaj…", "🔊 Listen…")
            task == Task.CATEGORY || task == Task.LETTER -> tr("Gdy naciśniesz przycisk, ruszy minuta.", "When you press the button, the minute starts.")
            task == Task.SPAN && taskStatus.text.startsWith("✅") || task == Task.SPAN && taskStatus.text.startsWith("➖") -> taskStatus.text
            task == Task.SPAN -> tr("Posłuchaj zdania (🔊 – możesz odtworzyć jeszcze raz), potem naciśnij przycisk i powtórz.", "Listen to the sentence (🔊 – you can play it again), then press the button and repeat it.")
            task == Task.AUTOMATIC -> tr("Mów płynnie, bez pośpiechu – jak piosenkę, którą znasz na pamięć.", "Speak smoothly, without rushing – like a song you know by heart.")
            task in SpontaneousContent.STEP_TASKS -> tr("Przejrzyj plan. W trakcie mówienia naciskaj przycisk przy każdym kolejnym kroku.", "Look over the plan. While speaking, press the button at each new step.")
            task == Task.BREVITY && brevityRound > 0 -> taskStatus.text   // zostaw wynik poprzedniej rundy
            task == Task.YES_AND -> tr("Zacznij od „Tak, i…” – rozwiń pomysł, dorzuć coś od siebie.", "Start with “Yes, and…” – develop the idea, add something of your own.")
            task == Task.OPENING -> tr("Pierwsze zdanie = miejsce, czas albo akcja. Np. „Była trzecia w nocy, gdy…”", "First sentence = a place, a time or an action. E.g. “It was three in the morning when…”")
            task == Task.SENSES -> tr("Mów o tym, co było widać, słychać, czuć – zapachy, smaki, ciepło i zimno.", "Talk about what you could see, hear, feel – smells, tastes, warmth and cold.")
            task == Task.SMALL_TALK -> tr("Odpowiedz, dorzuć coś od siebie i zapytaj o coś, co zaprasza do opowieści.", "Answer, add something of your own and ask something that invites a story.")
            task == Task.OPEN_QUESTION -> tr("Zacznij od „Co…”, „Jak…”, „Dlaczego…” albo „Opowiedz…”.", "Start with “What…”, “How…”, “Why…” or “Tell me…”.")
            task == Task.INTRODUCE -> tr("Podpowiedź: ${intro!!.tip}", "Tip: ${intro!!.tip}")
            task == Task.PARAPHRASE -> tr("Zacznij od „Jeśli dobrze rozumiem…”, oddaj sens własnymi słowami i zadaj jedno pytanie.", "Start with “If I understand correctly…”, put the meaning in your own words and ask one question.")
            task == Task.BREATH -> tr("Naciśnij przycisk, weź spokojny wdech nosem (1–2 sekundy) i dopiero wtedy zacznij mówić.", "Press the button, take a calm breath through your nose (1–2 seconds) and only then start speaking.")
            task == Task.WORD_INJECT -> tr("Zacznij opowiadać. Co ${SpontaneousContent.INJECT_EVERY_S} s pojawi się nowe słowo do wplecenia.", "Start telling the story. Every ${SpontaneousContent.INJECT_EVERY_S} s a new word to weave in will appear.")
            task == Task.SIMILAR -> tr("Zaczynaj od „Oba…”, „Tak samo jak…”, „Też…” – im więcej podobieństw, tym lepiej.", "Start with “Both…”, “Just like…”, “Also…” – the more similarities, the better.")
            task == Task.FLOW -> tr("Mów bez zatrzymywania przez ok. minutę. Gdy brakuje słów – opisz to, co masz najbliżej.", "Speak without stopping for about a minute. When words run out – describe what is closest to you.")
            task == Task.EXPLAIN -> tr("Najpierw jedno zdanie, o co chodzi. Potem kroki: „najpierw…, potem…, na koniec…”.", "First one sentence about what it is. Then the steps: “first…, then…, finally…”.")
            task == Task.COMPLIMENT -> tr("Podziękuj, nie zbywaj i dopowiedz coś od siebie.", "Say thank you, don’t brush it off, and add something of your own.")
            task == Task.PRAISE -> tr("Powiedz, co dokładnie ktoś zrobił i co to dla Ciebie znaczyło.", "Say exactly what someone did and what it meant to you.")
            task == Task.STORY_START -> tr("Opowiadaj dalej: co się stało, kto się pojawił, jak się skończyło.", "Carry on: what happened, who appeared, how it ended.")
            task == Task.PUNCHLINE -> tr("Przeczytaj na głos. Przed pogrubioną puentą – krótka pauza.", "Read it aloud. Before the bold punchline – a short pause.")
            task == Task.WRONG_NAME -> tr("Nie zastanawiaj się – mów pierwsze, co przyjdzie do głowy. Pomyłki są tu celem!", "Don’t think – say the first thing that comes to mind. Mistakes are the goal here!")
            else -> tr("Zastanów się chwilę, potem naciśnij przycisk i mów.", "Think for a moment, then press the button and speak.")
        }
    }

    /** Lektor czyta polecenie (historyjkę – zawsze, pozostałe – gdy lektor włączony lub na żądanie). */
    private fun readTask(force: Boolean) {
        if (!ttsReady) {
            if ((task == Task.RETELL || task == Task.SUMMARY) && !force) { storyTextVisible = true; showPromptForTask(); setReady() }
            return
        }
        if (!force && !lectorOn && task !in setOf(Task.RETELL, Task.SUMMARY, Task.YES_AND, Task.SMALL_TALK, Task.CALM_REPLY,
                Task.RALLY, Task.PARAPHRASE, Task.BREATH, Task.COMPLIMENT,
                Task.SPAN, Task.AUTOMATIC)) return
        stopPlayer()
        val text = when (task) {
            Task.QUESTION -> question
            Task.STORY3 -> tr("Wymyśl historyjkę ze słowami: ${words3.joinToString(", ")}.", "Make up a story with the words: ${words3.joinToString(", ")}.")
            Task.PICTURE -> tr("Opisz, co widzisz na zdjęciu.", "Describe what you see in the photo.")
            Task.CATEGORY -> tr("Wymień jak najwięcej słów z kategorii: $category.", "Name as many words as you can from the category: $category.")
            Task.RETELL -> tr("Posłuchaj historyjki. ${story!!.text} Teraz opowiedz ją własnymi słowami.", "Listen to the story. ${story!!.text} Now tell it in your own words.")
            Task.STRUCTURE -> "${scenario!!.text} Plan: ${steps.joinToString(". ") { shortStep(it) }}."
            Task.SELL -> tr("$sellText Problem, rozwiązanie, korzyść.", "$sellText Problem, solution, benefit.")
            Task.SPINE -> tr("Opowiedz bajkę. Bohater: $spineHero.", "Tell a fairy tale. The hero: $spineHero.")
            Task.BREVITY -> tr("$brevityTopic Odpowiedz w około ${SpontaneousContent.BREVITY_TARGETS[brevityRound]} słowach.", "$brevityTopic Answer in about ${SpontaneousContent.BREVITY_TARGETS[brevityRound]} words.")
            Task.YES_AND -> yesAnd
            Task.SUMMARY -> tr("Posłuchaj. ${ramble!!.text} Teraz powiedz krótko, o co chodziło.", "Listen. ${ramble!!.text} Now say briefly what it was about.")
            Task.WRONG_NAME -> tr("Nazywaj przedmioty źle. Jak najszybciej.", "Name the objects wrongly. As fast as you can.")
            Task.OPENING -> tr("Zacznij opowieść od razu od sceny. Temat: $openingTopic.", "Start the story straight with a scene. Topic: $openingTopic.")
            Task.SENSES -> sensesTopic
            Task.SMALL_TALK -> smallTalk
            Task.OPEN_QUESTION -> tr("Zamiast pytać: ${openQ!!.closed} Zapytaj ciekawiej.", "Instead of asking: ${openQ!!.closed} Ask something more interesting.")
            Task.CALM_REPLY -> complaint
            Task.INTRODUCE -> intro!!.situation
            Task.RALLY -> rallyLine
            Task.PARAPHRASE -> paraLine
            Task.I_MESSAGE -> iSituation
            Task.BREATH -> question
            Task.WORD_INJECT -> tr("Opowiedz historię. Temat: $injectTopic.", "Tell a story. Topic: $injectTopic.")
            Task.STORY_START -> storyStart
            Task.MORAL -> tr("Opowiedz historię z morałem. Temat: $moralTopic", "Tell a story with a moral. Topic: $moralTopic")
            Task.SIMILAR -> tr("Co łączy $similarPair?", "What do $similarPair have in common?")
            Task.FLOW -> tr("Mów o tym, co widzisz i myślisz, bez zatrzymywania.", "Talk about what you see and think, without stopping.")
            Task.EXPLAIN -> explainTopic
            Task.COMPLIMENT -> compliment
            Task.PRAISE -> praiseSit
            Task.HUMOR -> tr("Powiedz coś zabawnego. Temat: ${humorTopic!!.nom}.", "Say something funny. Topic: ${humorTopic!!.nom}.")
            Task.PUNCHLINE -> tr("Przeczytaj żart. Przed puentą zrób krótką pauzę.", "Read the joke. Make a short pause before the punchline.")
            Task.LETTER -> tr("Słowa na literę $letter.", "Words beginning with $letter.")
            Task.SPAN -> spanSentence
            Task.AUTOMATIC -> series!!.prompt.trimEnd('…', '.') 
        }
        if (task == Task.SPAN) tts.setSpeechRate(0.8f)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTT_READY + (token++))
        tts.setSpeechRate(0.9f)
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        val r = tts.setLanguage(Lang.locale)
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) return
        tts.setSpeechRate(0.9f)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                handler.post { if (state == State.READY) setReady() }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {}
        })
        ttsReady = true
    }

    // ------------------------------------------------------------- nagrywanie

    private fun startRecording() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1)
            return
        }
        if (ttsReady) tts.stop()
        stopPlayer()
        val myToken = ++token
        val isCategory = task == Task.CATEGORY || task == Task.LETTER
        val isWrong = task == Task.WRONG_NAME
        val vad = if (isWrong) LiveVad(
            onStart = { handler.post { if (myToken == token) wnSpeechStart() } },
            onEnd = { handler.post { if (myToken == token) wnSpeechEnd() } }) else null
        userStopped = false
        val rec = VoiceRecorder(object : VoiceRecorder.Listener {
            override fun onLevel(level: Float) {}
            override fun onSpeechStart() {
                if (myToken == token) {
                    taskStatus.setTextColor(ContextCompat.getColor(this@SpontaneousActivity, R.color.accent))
                    taskStatus.text = when {
                        isCategory -> tr("🎤 Wymieniaj…", "🎤 Keep naming…")
                        isWrong -> tr("🎤 Szybko, źle, dalej!", "🎤 Fast, wrong, next!")
                        task in SpontaneousContent.STEP_TASKS -> tr("🎤 Słucham… Przycisk = następny krok.", "🎤 Listening… Button = next step.")
                        else -> tr("🎤 Słucham… Naciśnij „Skończyłem”, gdy zakończysz.", "🎤 Listening… Press “I’m done” when you finish.")
                    }
                }
            }
            override fun onFinished(result: VoiceRecorder.Result) {
                if (myToken != token) return
                recorder = null
                onRecorded(result)
            }
        },
            endSilenceMs = when { isCategory -> CATEGORY_MS + 1000; isWrong -> SpontaneousContent.WRONG_NAME_MS + 1000; else -> THINK_SILENCE_MS },
            maxMs = when { isCategory -> CATEGORY_MS; isWrong -> SpontaneousContent.WRONG_NAME_MS; task == Task.OPENING -> OPENING_MS; else -> MAX_MS },
            noSpeechTimeoutMs = 10_000,
            frameListener = { _, db ->
                vad?.feed(db)
                handler.post { if (myToken == token) meter.setLevel(db) }
            })
        meter.reset()
        meter.setZone(getSharedPreferences("voice", MODE_PRIVATE).getFloat("zone", -26f).toDouble())
        if (!rec.start()) {
            taskStatus.text = tr("Nie udało się włączyć mikrofonu.", "Could not turn on the microphone.")
            return
        }
        recorder = rec
        state = State.RECORDING
        recordStart = System.currentTimeMillis()
        mainButton.text = tr("■ Skończyłem", "■ I’m done")
        micLevel.visibility = View.VISIBLE
        timerText.visibility = View.VISIBLE
        taskStatus.setTextColor(ContextCompat.getColor(this, R.color.accent))
        taskStatus.text = if (isCategory) tr("🎤 Wymieniaj słowa!", "🎤 Name the words!") else tr("🎤 Mów…", "🎤 Speak…")
        if (task in SpontaneousContent.STEP_TASKS) {
            stepIndex = 0
            stepTimes.clear()
            stepTimes.add(0L)
            showPromptForTask()
            mainButton.text = tr("➜ Dalej: ${shortStep(steps[1])}", "➜ Next: ${shortStep(steps[1])}")
        }
        if (task == Task.WORD_INJECT) { injectShown = 1; showPromptForTask() }
        if (isWrong) {
            wnPool = ArrayDeque(SpontaneousContent.THINGS.shuffled())
            wnShown.clear(); wnReactions.clear(); wnSkipped = 0
            wnNext()
        }
        tick()
    }

    private fun tick() {
        if (state != State.RECORDING) return
        val sec = ((System.currentTimeMillis() - recordStart) / 1000).toInt()
        if (task == Task.WORD_INJECT) {
            val n = (sec / SpontaneousContent.INJECT_EVERY_S + 1).coerceAtMost(injectWords.size)
            if (n > injectShown) {
                injectShown = n; showPromptForTask()
                runCatching { (getSystemService(VIBRATOR_SERVICE) as android.os.Vibrator)
                    .vibrate(android.os.VibrationEffect.createOneShot(120, android.os.VibrationEffect.DEFAULT_AMPLITUDE)) }
            }
        }
        timerText.text = if (task == Task.CATEGORY || task == Task.LETTER) "${(CATEGORY_MS / 1000 - sec).coerceAtLeast(0)} s"
            else if (task == Task.WRONG_NAME) "${(SpontaneousContent.WRONG_NAME_MS / 1000 - sec).coerceAtLeast(0)} s"
            else if (task == Task.OPENING) "${(OPENING_MS / 1000 - sec).coerceAtLeast(0)} s"
            else "%d:%02d".format(sec / 60, sec % 60)
        handler.postDelayed({ tick() }, 250)
    }

    private fun onRecorded(result: VoiceRecorder.Result) {
        micLevel.visibility = View.INVISIBLE
        timerText.visibility = View.INVISIBLE
        val endMs = System.currentTimeMillis() - recordStart
        wnTimeout?.let { handler.removeCallbacks(it) }
        wnAwaiting = false
        val shownThings = wnShown.toList()
        if (task == Task.WRONG_NAME) { wnCurrent = null; showPromptForTask() }
        if (!result.speechDetected) {
            setReady()
            showPromptForTask()
            taskStatus.setTextColor(ContextCompat.getColor(this, R.color.warn))
            taskStatus.text = if (result.peak < 1500) tr("Nie usłyszałem głosu. Mów głośniej albo bliżej telefonu i spróbuj jeszcze raz.", "I did not hear your voice. Speak louder or closer to the phone and try again.")
                else tr("Nie wychwyciłem wypowiedzi. Spróbuj jeszcze raz.", "I didn’t catch what you said. Try again.")
            return
        }
        state = State.ANALYZING
        mainButton.isEnabled = false
        mainButton.text = "⏳"
        taskStatus.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
        taskStatus.text = tr("⏳ Analizuję wypowiedź…", "⏳ Analysing your answer…")

        val t = task
        val myToken = token
        val saveRec = getSharedPreferences("settings", MODE_PRIVATE).getBoolean("record", true)
        val ctx = Analysis(t, question, words3, category, story)
        when (t) {
            Task.INTRODUCE -> { ctx.header = intro!!.situation; ctx.introKind = intro!!.kind; ctx.example = intro!!.tip }
            Task.PARAPHRASE -> ctx.header = paraLine
            Task.WORD_INJECT -> { ctx.header = injectTopic; ctx.words3 = injectWords.take(injectShown.coerceAtLeast(1)) }
            Task.STORY_START -> ctx.header = storyStart
            Task.SIMILAR -> ctx.header = similarPair
            Task.EXPLAIN -> ctx.header = explainTopic
            Task.COMPLIMENT -> ctx.header = compliment
            Task.PRAISE -> ctx.header = praiseSit
            Task.BREATH -> if (result.speechStartSec >= 0) ctx.breathDelay = result.speechStartSec
            Task.STRUCTURE, Task.SELL, Task.SPINE, Task.CALM_REPLY, Task.HUMOR, Task.RALLY, Task.I_MESSAGE, Task.MORAL -> {
                ctx.header = when (t) { Task.RALLY -> rallyLine; Task.MORAL -> moralTopic; else -> stepHeader() }
                ctx.planName = if (t == Task.STRUCTURE) scenario!!.plan.name else if (t == Task.SELL) SpontaneousContent.PLAN_PSB.name else ""
                ctx.steps = steps
                // ostatni krok kończy się z końcem nagrania (bez ciszy, po której nagranie stanęło samo)
                val end = (if (userStopped) endMs else endMs - THINK_SILENCE_MS).coerceAtLeast(stepTimes.last() + 1)
                ctx.stepSec = (stepTimes + end).zipWithNext { a, b -> (b - a) / 1000.0 }
            }
            Task.BREVITY -> { ctx.header = brevityTopic; ctx.brevityPrev = brevityCounts.toList() }
            Task.YES_AND -> ctx.header = yesAnd
            Task.SUMMARY -> { ctx.header = ramble!!.title; ctx.story = ramble }
            Task.OPENING -> ctx.header = openingTopic
            Task.LETTER -> ctx.header = letter
            Task.SPAN -> ctx.header = spanSentence
            Task.AUTOMATIC -> { ctx.header = series!!.prompt; ctx.series = series }
            Task.SENSES -> ctx.header = sensesTopic
            Task.SMALL_TALK -> ctx.header = smallTalk
            Task.OPEN_QUESTION -> { ctx.header = openQ!!.closed; ctx.example = openQ!!.example }
            Task.PUNCHLINE -> { ctx.header = joke!!.setup + " … " + joke!!.punch; ctx.joke = joke }
            Task.WRONG_NAME -> {
                ctx.things = shownThings
                ctx.reactions = wnReactions.toList()
                ctx.skipped = wnSkipped
            }
            else -> {}
        }
        val brevityInterim = t == Task.BREVITY && brevityRound < SpontaneousContent.BREVITY_TARGETS.size - 1
        if (t == Task.PICTURE && useUnsplash) unsplashPhoto?.let { ctx.pictureCredit = "Unsplash: ${it.author} (${it.query})" }
        worker.execute {
            val analysis = try {
                analyze(ctx, result)
            } catch (e: Exception) {
                null
            }
            // nagranie: do odsłuchu (plik tymczasowy) i ewentualnie do folderu Muzyka
            val wav = File(cacheDir, "ostatnia_wypowiedz.wav")
            runCatching { wav.writeBytes(RecordingStore.wav(result.pcm)) }
            if (saveRec && analysis != null) {
                val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date())
                RecordingStore.save(this, tr("Mowa_spontaniczna", "Spontaneous_speech"), "${stamp}_${t.name.lowercase()}", result.pcm)
            }
            if (analysis != null && !brevityInterim && t != Task.SPAN) {
                analysis.historyTime = runCatching {
                    SpontaneousHistory.append(this, t, analysis.metrics, analysis.score, analysis.detail)
                }.getOrNull()
                analysis.llmSlot = SpeechLlm.enabled(this) && SpeechLlm.applies(analysis)
            }
            handler.post {
                if (myToken != token) return@post
                lastWav = wav
                if (analysis == null) {
                    setReady()
                    taskStatus.text = tr("Błąd analizy. Spróbuj jeszcze raz.", "Analysis error. Try again.")
                } else if (brevityInterim) brevityNextRound(analysis.metrics.wordCount)
                else if (t == Task.SPAN) spanAfter(analysis)
                else showResults(analysis)
            }
        }
    }

    // ---------------------------------------------------------------- analiza

    private val zoneDb: Double get() = getSharedPreferences("voice", MODE_PRIVATE).getFloat("zone", -26f).toDouble()

    private fun analyze(a: Analysis, result: VoiceRecorder.Result): Analysis =
        SpontaneousAnalyzer.analyze(a, result.pcm, SpeechMetrics.rawFromNormalized(result.pcm, result.gain), zoneDb)

    private fun toneColor(t: Tone) = when (t) {
        Tone.TEXT -> R.color.text
        Tone.SECONDARY -> R.color.text_secondary
        Tone.GOOD -> R.color.good
        Tone.WARN -> R.color.warn
        Tone.BAD -> R.color.bad
        Tone.ACCENT -> R.color.accent
    }

    private fun showResults(a: Analysis) {
        state = State.RESULT
        taskPanel.visibility = View.GONE
        resultPanel.visibility = View.VISIBLE
        resultContainer.removeAllViews()
        for (item in SpontaneousAnalyzer.report(a)) {
            if (item is SpontaneousAnalyzer.Item.Slot) {
                val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
                resultContainer.addView(box)
                startLlm(a, box)
            } else addItem(resultContainer, item)
        }
        findViewById<Button>(R.id.playRecordingButton).isEnabled = lastWav?.exists() == true
    }




    private fun addItem(container: LinearLayout, item: SpontaneousAnalyzer.Item) {
        fun color(res: Int) = ContextCompat.getColor(this, res)
        when (item) {
            is SpontaneousAnalyzer.Item.Line -> container.addView(TextView(this).apply {
                text = item.text; textSize = item.size
                setTextColor(color(toneColor(item.tone)))
                if (item.bold) setTypeface(typeface, Typeface.BOLD)
                setPadding(0, dp(item.top), 0, dp(4))
                setTextIsSelectable(true)
            })
            is SpontaneousAnalyzer.Item.Segs -> container.addView(TextView(this).apply {
                val sb = SpannableStringBuilder()
                for (g in item.segs) {
                    val st = sb.length
                    sb.append(g.text)
                    val end = st + g.text.trimEnd().length
                    sb.setSpan(ForegroundColorSpan(color(toneColor(g.tone))), st, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    if (g.bold) sb.setSpan(StyleSpan(Typeface.BOLD), st, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    if (g.underline) sb.setSpan(UnderlineSpan(), st, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                text = sb; textSize = item.size
                setTextColor(color(R.color.text))
                setPadding(0, dp(item.top), 0, dp(4))
            })
            is SpontaneousAnalyzer.Item.Card -> {
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(14), dp(10), dp(14), dp(10))
                    setBackgroundResource(R.drawable.bg_card)
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
                }
                card.addView(TextView(this).apply {
                    text = "${item.label}:  ${item.value}"; textSize = 19f
                    setTypeface(typeface, Typeface.BOLD); setTextColor(color(toneColor(item.tone)))
                })
                if (item.comment.isNotEmpty()) card.addView(TextView(this).apply {
                    text = item.comment; textSize = 16f; setTextColor(color(R.color.text))
                })
                container.addView(card)
            }
            SpontaneousAnalyzer.Item.Slot -> {}
        }
    }

    /** Ocena składni i sensu przez model językowy – w osobnym wątku (sieć), wynik trafia do [box]. */
    private fun startLlm(a: Analysis, box: LinearLayout) {
        SpeechLlm.waitingItems().forEach { addItem(box, it) }
        val my = token
        val cfg = SpeechLlm.config(this)
        Thread {
            val r = runCatching { SpeechLlm.analyze(cfg, a) }
            r.getOrNull()?.let { fb ->
                a.historyTime?.let { tm -> runCatching { SpontaneousHistory.amend(this, tm, a.task.name, SpeechLlm.historyValues(fb)) } }
            }
            handler.post {
                if (my != token || state != State.RESULT || isFinishing) return@post
                box.removeAllViews()
                r.onSuccess { fb -> SpeechLlm.items(fb).forEach { addItem(box, it) } }
                    .onFailure { e -> SpeechLlm.errorItems(e.message ?: tr("brak połączenia", "no connection")).forEach { addItem(box, it) } }
            }
        }.start()
    }

    // ---------------------------------------------------------------- wyniki


    /** „Coraz dłuższe zdania”: zaliczona próba wydłuża zdanie, dwie nieudane z rzędu kończą. */
    private fun spanAfter(a: Analysis) {
        val ok = a.spanScore >= 0.8
        spanLog.add(Triple(spanSentence, ok, a.heard))
        var finished = false
        if (ok) {
            spanBest = maxOf(spanBest, spanLen)
            spanFails = 0
            if (spanLen >= 12) finished = true else spanLen++
        } else {
            spanFails++
            if (spanFails >= 2) finished = true
        }
        if (finished) {
            a.score = spanBest.toDouble()
            a.spanLog = spanLog.toList()
            a.detail = tr("najdłuższe: $spanBest słów", "longest: $spanBest words")
            worker.execute { runCatching { SpontaneousHistory.append(this, Task.SPAN, a.metrics, a.score, a.detail) } }
            showResults(a)
            return
        }
        pickSpanSentence()
        showPromptForTask()
        taskStatus.text = if (ok) tr("✅ Dobrze! Teraz zdanie z $spanLen słów.", "✅ Well done! Now a sentence of $spanLen words.") else tr("➖ Nie całkiem. Jeszcze jedna próba – zdanie z $spanLen słów.", "➖ Not quite. One more try – a sentence of $spanLen words.")
        setReady()
        taskStatus.setTextColor(ContextCompat.getColor(this, if (ok) R.color.good else R.color.warn))
        handler.postDelayed({ if (state == State.READY && task == Task.SPAN) readTask(true) }, 1500)
    }

    /** „Krócej i krócej”: wynik rundy i przejście do następnej, krótszej. */
    private fun brevityNextRound(words: Int) {
        val target = SpontaneousContent.BREVITY_TARGETS[brevityRound]
        brevityCounts.add(words)
        brevityRound++
        showPromptForTask()
        setReady()
        val next = SpontaneousContent.BREVITY_TARGETS[brevityRound]
        val ok = kotlin.math.abs(words - target) <= maxOf(3, target / 4)
        taskStatus.setTextColor(ContextCompat.getColor(this, if (ok) R.color.good else R.color.warn))
        taskStatus.text = tr("Runda $brevityRound: $words słów (cel ok. $target) ", "Round $brevityRound: $words words (target about $target) ") + (if (ok) "✓" else "") + "\n" +
            tr("Teraz to samo w ok. $next słowach.", "Now the same in about $next words.")
        if (lectorOn && ttsReady) tts.speak(tr("Teraz to samo w około $next słowach.", "Now the same in about $next words."), TextToSpeech.QUEUE_FLUSH, null, UTT_READY + (token++))
    }

    // ------------------------------------------------------------ zła nazwa

    private fun wnNext() {
        if (state != State.RECORDING) return
        if (wnPool.isEmpty()) wnPool = ArrayDeque(SpontaneousContent.THINGS.shuffled())
        val t = wnPool.removeFirst()
        wnCurrent = t
        wnShown.add(t)
        wnShownAt = System.currentTimeMillis()
        wnAwaiting = true
        showPromptForTask()
        wnTimeout?.let { handler.removeCallbacks(it) }
        val r = Runnable {
            if (state == State.RECORDING && wnAwaiting && wnCurrent === t) { wnSkipped++; wnNext() }
        }
        wnTimeout = r
        handler.postDelayed(r, 5000)
    }

    private fun wnSpeechStart() {
        if (state != State.RECORDING || !wnAwaiting) return
        wnAwaiting = false
        wnTimeout?.let { handler.removeCallbacks(it) }
        wnReactions.add(System.currentTimeMillis() - wnShownAt)
    }

    private fun wnSpeechEnd() {
        if (state != State.RECORDING || wnAwaiting) return
        val my = wnCurrent
        handler.postDelayed({ if (wnCurrent === my) wnNext() }, 150)
    }

    /** Prosty wykrywacz mowy na żywo (ramki 20 ms): próg względem szumu tła. Wołany w wątku nagrywania. */
    private class LiveVad(val onStart: () -> Unit, val onEnd: () -> Unit) {
        private var n = 0
        private var acc = 0.0
        private var noise = -60.0
        private var on = false
        private var run = 0
        private var sil = 0
        fun feed(db: Double) {
            n++
            if (n <= 10) {
                acc += db
                if (n == 10) noise = (acc / 10).coerceIn(-75.0, -42.0)
                return
            }
            if (!on) {
                if (db > noise + 12) {
                    if (++run >= 3) { on = true; run = 0; sil = 0; onStart() }
                } else {
                    run = 0
                    if (db < noise + 6) noise = (noise * 0.98 + db * 0.02).coerceIn(-75.0, -42.0)
                }
            } else {
                if (db < noise + 8) {
                    if (++sil >= 15) { on = false; sil = 0; onEnd() }
                } else sil = 0
            }
        }
    }

    // ---------------------------------------------------------- odtwarzanie

    private fun playLast() {
        val f = lastWav ?: return
        stopPlayer()
        try {
            player = MediaPlayer().apply {
                setDataSource(f.absolutePath)
                setOnCompletionListener { stopPlayer() }
                prepare()
                start()
            }
        } catch (e: Exception) {
            stopPlayer()
        }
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
        if (ttsReady) tts.stop()
        stopPlayer()
    }

    private fun info(title: String, msg: String) {
        if (isFinishing) return
        AlertDialog.Builder(this).setTitle(title).setMessage(msg).setPositiveButton("OK", null).show()
    }

    override fun onPause() {
        super.onPause()
        if (state == State.RECORDING) {
            stopEverything()
            setReady()
            timerText.visibility = View.INVISIBLE
            micLevel.visibility = View.INVISIBLE
        } else if (ttsReady) {
            tts.stop()
        }
    }

    override fun onDestroy() {
        stopEverything()
        worker.shutdown()
        tts.shutdown()
        super.onDestroy()
    }
}
