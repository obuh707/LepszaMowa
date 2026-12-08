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

        tts = TextToSpeech(this, this)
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
        photosButton?.text = "Moje zdjęcia do opisu: ${photoSet().size} – dodaj / usuń"
        unsplashButton?.text = if (Unsplash.enabled(this)) "🌐 Losowe zdjęcia z Unsplash: włączone"
            else "🌐 Losowe zdjęcia z Unsplash: wyłączone"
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
            text = "Używaj losowych zdjęć z Unsplash"
            isChecked = Unsplash.enabled(this@SpontaneousActivity) || Unsplash.key(this@SpontaneousActivity).isEmpty()
        }
        box.addView(keyEdit); box.addView(on)
        AlertDialog.Builder(this)
            .setTitle("Zdjęcia z Unsplash")
            .setMessage("Wklej klucz „Access Key” ze strony unsplash.com/developers (Your apps → Twoja aplikacja). " +
                "Klucz zostaje tylko w telefonie. Potrzebny jest internet. Gdy Unsplash nie odpowie, pokażę Twoje zdjęcia.")
            .setView(box)
            .setPositiveButton("Zapisz") { _, _ ->
                Unsplash.save(this, keyEdit.text.toString(), on.isChecked)
                updatePhotosButton()
            }
            .setNegativeButton("Anuluj", null)
            .show()
    }

    private fun managePhotos() {
        val n = photoSet().size
        val b = AlertDialog.Builder(this)
            .setTitle("Zdjęcia do opisywania")
            .setMessage("Wybierz z galerii zdjęcia, które będziesz opisywać – najlepiej takie, na których coś się dzieje (rodzina, wycieczki, uroczystości). Teraz: $n.")
            .setPositiveButton("Dodaj zdjęcia") { _, _ -> pickPhotos.launch(arrayOf("image/*")) }
            .setNegativeButton("Zamknij", null)
        if (n > 0) b.setNeutralButton("Usuń wszystkie") { _, _ -> savePhotos(emptySet()); updatePhotosButton() }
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
                .setTitle("Pobrać model mowy?")
                .setMessage("Mowa spontaniczna jest analizowana w telefonie. Potrzebny jest polski model mowy (ok. 50 MB) – pobiera się tylko raz.")
                .setPositiveButton("Pobierz") { _, _ -> downloadModel(then) }
                .setNegativeButton("Anuluj", null)
                .show()
        }
    }

    private fun downloadModel(then: () -> Unit) {
        menuInfo.text = "Pobieranie modelu…"
        worker.execute {
            try {
                VoskEngine.download(this) { pct ->
                    handler.post { menuInfo.text = if (pct in 0..99) "Pobieranie modelu… $pct%" else "Rozpakowywanie…" }
                }
                handler.post { loadModel(then) }
            } catch (e: Exception) {
                handler.post {
                    menuInfo.setText(R.string.spontaneous_info)
                    info("Błąd pobierania", "Sprawdź internet i spróbuj ponownie.\n(${e.message})")
                }
            }
        }
    }

    private fun loadModel(then: () -> Unit) {
        menuInfo.text = "Wczytywanie modelu mowy…"
        worker.execute {
            try {
                VoskEngine.load(this)
                handler.post { menuInfo.setText(R.string.spontaneous_info); then() }
            } catch (e: Throwable) {
                handler.post {
                    menuInfo.setText(R.string.spontaneous_info)
                    info("Błąd modelu", "Nie udało się wczytać modelu mowy.\n(${e.message})")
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
                sellText = "Sprzedaj ${SpontaneousContent.PRODUCTS.random()} ${SpontaneousContent.BUYERS.random()}."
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
            Task.OPEN_QUESTION -> openQ = SpontaneousContent.OPEN_QUESTIONS.filter { it != openQ }.random()
            Task.CALM_REPLY -> {
                complaint = SpontaneousContent.COMPLAINTS.filter { it != complaint }.random()
                steps = SpontaneousContent.CALM_STEPS
            }
            Task.HUMOR -> {
                val h = SpontaneousContent.HUMOR_TOPICS.filter { it != humorTopic }.random()
                humorTopic = h
                steps = listOf("Prawda – co każdy wie o: ${h.nom}", "Nie znoszę ${h.gen}, bo…", "Uwielbiam ${h.acc}, bo…")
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
                .setTitle("Brak zdjęć")
                .setMessage("Najpierw dodaj z galerii kilka zdjęć do opisywania.")
                .setPositiveButton("Dodaj zdjęcia") { _, _ -> pickPhotos.launch(arrayOf("image/*")) }
                .setNegativeButton("Anuluj", null)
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
        taskStatus.text = "⏳ Pobieram zdjęcie z Unsplash…"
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
                    val msg = e.message ?: "brak połączenia"
                    if (photoSet().isNotEmpty()) {
                        useUnsplash = false
                        photo = Uri.parse(photoSet().random())
                        showTask()
                        taskStatus.setTextColor(ContextCompat.getColor(this, R.color.warn))
                        taskStatus.text = "Unsplash: $msg Pokazuję Twoje zdjęcie."
                    } else {
                        mainButton.isEnabled = false
                        taskStatus.setTextColor(ContextCompat.getColor(this, R.color.warn))
                        taskStatus.text = "Nie udało się pobrać zdjęcia: $msg Naciśnij „Inne”, aby spróbować ponownie, albo dodaj swoje zdjęcia."
                    }
                }
            }
        }
    }

    /** „Zdjęcie: Autor / Unsplash” – oba z linkami (wymóg wytycznych Unsplash). */
    private fun unsplashCredit(p: Unsplash.Photo): CharSequence {
        val sb = android.text.SpannableStringBuilder("Zdjęcie: ")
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
            Task.CATEGORY -> "Kategoria:\n$category"
            Task.RETELL -> {
                toggleTextButton.visibility = View.VISIBLE
                toggleTextButton.setText(if (storyTextVisible) R.string.hide_text else R.string.show_text)
                if (storyTextVisible) {
                    taskPrompt.textSize = 20f
                    story!!.text
                } else "„${story!!.title}”"
            }
            Task.STRUCTURE, Task.SELL, Task.SPINE, Task.CALM_REPLY, Task.HUMOR -> stepsPrompt()
            Task.LETTER -> { taskPrompt.textSize = 30f; "Litera:\n$letter" }
            Task.SPAN -> { taskPrompt.textSize = 24f; "🔊 Posłuchaj i powtórz\n\nZdanie z $spanLen słów" +
                (if (spanBest > 0) "\n(najlepiej: $spanBest)" else "") }
            Task.AUTOMATIC -> {
                taskPrompt.textSize = 26f
                val sr = series!!
                if (sr.proverb) "„${sr.prompt}”\n\nDokończ przysłowie" else sr.prompt
            }
            Task.OPENING -> { taskPrompt.textSize = 24f; openingTopic }
            Task.SENSES -> { taskPrompt.textSize = 24f; "$sensesTopic\n\n👁  👂  👃  👅  ✋" }
            Task.SMALL_TALK -> "„$smallTalk”"
            Task.OPEN_QUESTION -> {
                taskPrompt.textSize = 24f
                "Zamiast:\n„${openQ!!.closed}”\n\nzapytaj tak, żeby ktoś opowiedział historię."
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
                "$brevityTopic\n\nRunda ${brevityRound + 1} z 3:  ok. ${SpontaneousContent.BREVITY_TARGETS[brevityRound]} słów"
            }
            Task.YES_AND -> "„$yesAnd”"
            Task.SUMMARY -> {
                toggleTextButton.visibility = View.VISIBLE
                toggleTextButton.setText(if (storyTextVisible) R.string.hide_text else R.string.show_text)
                if (storyTextVisible) {
                    taskPrompt.textSize = 20f
                    ramble!!.text
                } else "„${ramble!!.title}”"
            }
            Task.WRONG_NAME -> wnCurrent?.let {
                taskPrompt.textSize = 110f
                it.emoji
            } ?: run {
                taskPrompt.textSize = 22f
                "Po starcie pojawi się pierwszy przedmiot.\nMasz ${SpontaneousContent.WRONG_NAME_MS / 1000} sekund."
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
            sb.append("\nPlan: ${scenario!!.plan.name}")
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

    private fun stepHeader(): String = when (task) {
        Task.STRUCTURE -> scenario!!.text
        Task.SELL -> sellText
        Task.CALM_REPLY -> "„$complaint”"
        Task.HUMOR -> "Temat: ${humorTopic!!.nom}"
        else -> "Bohater: $spineHero"
    }

    /** Krótka nazwa kroku na przycisk („Problem – co nie działa” → „Problem”). */
    private fun shortStep(st: String) = st.substringBefore(" – ").trimEnd('…', ' ').ifEmpty { st }

    private fun nextStep() {
        stepIndex++
        stepTimes.add(System.currentTimeMillis() - recordStart)
        showPromptForTask()
        mainButton.text = if (stepIndex < steps.size - 1) "➜ Dalej: ${shortStep(steps[stepIndex + 1])}" else "■ Skończyłem"
    }

    private fun setReady(reading: Boolean = false) {
        state = State.READY
        mainButton.isEnabled = true
        mainButton.text = "🎤 Zaczynam mówić"
        taskStatus.setTextColor(ContextCompat.getColor(this, R.color.text))
        taskStatus.text = when {
            reading && task == Task.RETELL -> "🔊 Posłuchaj historyjki…"
            reading && task == Task.SUMMARY -> "🔊 Posłuchaj…"
            task == Task.CATEGORY || task == Task.LETTER -> "Gdy naciśniesz przycisk, ruszy minuta."
            task == Task.SPAN && taskStatus.text.startsWith("✅") || task == Task.SPAN && taskStatus.text.startsWith("➖") -> taskStatus.text
            task == Task.SPAN -> "Posłuchaj zdania (🔊 – możesz odtworzyć jeszcze raz), potem naciśnij przycisk i powtórz."
            task == Task.AUTOMATIC -> "Mów płynnie, bez pośpiechu – jak piosenkę, którą znasz na pamięć."
            task in SpontaneousContent.STEP_TASKS -> "Przejrzyj plan. W trakcie mówienia naciskaj przycisk przy każdym kolejnym kroku."
            task == Task.BREVITY && brevityRound > 0 -> taskStatus.text   // zostaw wynik poprzedniej rundy
            task == Task.YES_AND -> "Zacznij od „Tak, i…” – rozwiń pomysł, dorzuć coś od siebie."
            task == Task.OPENING -> "Pierwsze zdanie = miejsce, czas albo akcja. Np. „Była trzecia w nocy, gdy…”"
            task == Task.SENSES -> "Mów o tym, co było widać, słychać, czuć – zapachy, smaki, ciepło i zimno."
            task == Task.SMALL_TALK -> "Odpowiedz, dorzuć coś od siebie i zapytaj o coś, co zaprasza do opowieści."
            task == Task.OPEN_QUESTION -> "Zacznij od „Co…”, „Jak…”, „Dlaczego…” albo „Opowiedz…”."
            task == Task.PUNCHLINE -> "Przeczytaj na głos. Przed pogrubioną puentą – krótka pauza."
            task == Task.WRONG_NAME -> "Nie zastanawiaj się – mów pierwsze, co przyjdzie do głowy. Pomyłki są tu celem!"
            else -> "Zastanów się chwilę, potem naciśnij przycisk i mów."
        }
    }

    /** Lektor czyta polecenie (historyjkę – zawsze, pozostałe – gdy lektor włączony lub na żądanie). */
    private fun readTask(force: Boolean) {
        if (!ttsReady) {
            if ((task == Task.RETELL || task == Task.SUMMARY) && !force) { storyTextVisible = true; showPromptForTask(); setReady() }
            return
        }
        if (!force && !lectorOn && task !in setOf(Task.RETELL, Task.SUMMARY, Task.YES_AND, Task.SMALL_TALK, Task.CALM_REPLY,
                Task.SPAN, Task.AUTOMATIC)) return
        stopPlayer()
        val text = when (task) {
            Task.QUESTION -> question
            Task.STORY3 -> "Wymyśl historyjkę ze słowami: ${words3.joinToString(", ")}."
            Task.PICTURE -> "Opisz, co widzisz na zdjęciu."
            Task.CATEGORY -> "Wymień jak najwięcej słów z kategorii: $category."
            Task.RETELL -> "Posłuchaj historyjki. ${story!!.text} Teraz opowiedz ją własnymi słowami."
            Task.STRUCTURE -> "${scenario!!.text} Plan: ${steps.joinToString(". ") { shortStep(it) }}."
            Task.SELL -> "$sellText Problem, rozwiązanie, korzyść."
            Task.SPINE -> "Opowiedz bajkę. Bohater: $spineHero."
            Task.BREVITY -> "$brevityTopic Odpowiedz w około ${SpontaneousContent.BREVITY_TARGETS[brevityRound]} słowach."
            Task.YES_AND -> yesAnd
            Task.SUMMARY -> "Posłuchaj. ${ramble!!.text} Teraz powiedz krótko, o co chodziło."
            Task.WRONG_NAME -> "Nazywaj przedmioty źle. Jak najszybciej."
            Task.OPENING -> "Zacznij opowieść od razu od sceny. Temat: $openingTopic."
            Task.SENSES -> sensesTopic
            Task.SMALL_TALK -> smallTalk
            Task.OPEN_QUESTION -> "Zamiast pytać: ${openQ!!.closed} Zapytaj ciekawiej."
            Task.CALM_REPLY -> complaint
            Task.HUMOR -> "Powiedz coś zabawnego. Temat: ${humorTopic!!.nom}."
            Task.PUNCHLINE -> "Przeczytaj żart. Przed puentą zrób krótką pauzę."
            Task.LETTER -> "Słowa na literę $letter."
            Task.SPAN -> spanSentence
            Task.AUTOMATIC -> series!!.prompt.trimEnd('…', '.') 
        }
        if (task == Task.SPAN) tts.setSpeechRate(0.8f)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTT_READY + (token++))
        tts.setSpeechRate(0.9f)
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        val r = tts.setLanguage(Locale("pl", "PL"))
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
                        isCategory -> "🎤 Wymieniaj…"
                        isWrong -> "🎤 Szybko, źle, dalej!"
                        task in SpontaneousContent.STEP_TASKS -> "🎤 Słucham… Przycisk = następny krok."
                        else -> "🎤 Słucham… Naciśnij „Skończyłem”, gdy zakończysz."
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
            taskStatus.text = "Nie udało się włączyć mikrofonu."
            return
        }
        recorder = rec
        state = State.RECORDING
        recordStart = System.currentTimeMillis()
        mainButton.text = "■ Skończyłem"
        micLevel.visibility = View.VISIBLE
        timerText.visibility = View.VISIBLE
        taskStatus.setTextColor(ContextCompat.getColor(this, R.color.accent))
        taskStatus.text = if (isCategory) "🎤 Wymieniaj słowa!" else "🎤 Mów…"
        if (task in SpontaneousContent.STEP_TASKS) {
            stepIndex = 0
            stepTimes.clear()
            stepTimes.add(0L)
            showPromptForTask()
            mainButton.text = "➜ Dalej: ${shortStep(steps[1])}"
        }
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
            taskStatus.text = if (result.peak < 1500) "Nie usłyszałem głosu. Mów głośniej albo bliżej telefonu i spróbuj jeszcze raz."
                else "Nie wychwyciłem wypowiedzi. Spróbuj jeszcze raz."
            return
        }
        state = State.ANALYZING
        mainButton.isEnabled = false
        mainButton.text = "⏳"
        taskStatus.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
        taskStatus.text = "⏳ Analizuję wypowiedź…"

        val t = task
        val myToken = token
        val saveRec = getSharedPreferences("settings", MODE_PRIVATE).getBoolean("record", true)
        val ctx = Analysis(t, question, words3, category, story)
        when (t) {
            Task.STRUCTURE, Task.SELL, Task.SPINE, Task.CALM_REPLY, Task.HUMOR -> {
                ctx.header = stepHeader()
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
                RecordingStore.save(this, "Mowa_spontaniczna", "${stamp}_${t.name.lowercase()}", result.pcm)
            }
            if (analysis != null && !brevityInterim && t != Task.SPAN) {
                runCatching { SpontaneousHistory.append(this, t, analysis.metrics, analysis.score, analysis.detail) }
            }
            handler.post {
                if (myToken != token) return@post
                lastWav = wav
                if (analysis == null) {
                    setReady()
                    taskStatus.text = "Błąd analizy. Spróbuj jeszcze raz."
                } else if (brevityInterim) brevityNextRound(analysis.metrics.wordCount)
                else if (t == Task.SPAN) spanAfter(analysis)
                else showResults(analysis)
            }
        }
    }

    // ---------------------------------------------------------------- analiza

    private class Analysis(
        val task: Task, val question: String, val words3: List<String>,
        val category: String, var story: SpontaneousContent.Story?
    ) {
        var words: List<SpeechMetrics.Word> = emptyList()
        lateinit var metrics: SpeechMetrics.Result
        var score: Double? = null
        var detail = ""
        var keywordHits: List<Pair<String, Boolean>> = emptyList()
        var highlighted: Set<Int> = emptySet()      // indeksy słów do wyróżnienia (słowa kluczowe / z kategorii)
        var categoryWords: List<String> = emptyList()
        var pictureCredit: String? = null
        // nowe zadania
        var header = ""
        var planName = ""
        var steps: List<String> = emptyList()
        var stepSec: List<Double> = emptyList()
        var brevityPrev: List<Int> = emptyList()
        var brevityAll: List<Int> = emptyList()
        var yesStart = false
        var butCount = 0
        var krotkoStart = false
        var things: List<SpontaneousContent.Thing> = emptyList()
        var reactions: List<Long> = emptyList()
        var skipped = 0
        var realNames: List<String> = emptyList()
        var example = ""
        var joke: SpontaneousContent.Joke? = null
        var hot: List<String> = emptyList()
        var good: List<String> = emptyList()
        var loudOverZone: Double? = null
        var boring: List<String> = emptyList()
        var sceneStart = false
        var senseHits: List<Pair<SpontaneousContent.Sense, List<String>>> = emptyList()
        var newWords: List<String> = emptyList()
        var asked = false
        var askedOpen = false
        var firstWord = ""
        var punchGap: Double? = null
        var punchDb: Double? = null
        var punchFound = false
        var letterWords: List<String> = emptyList()
        var otherWords: List<String> = emptyList()
        var spanScore = 0.0
        var heard = ""
        var spanLog: List<Triple<String, Boolean, String>> = emptyList()
        var series: SpontaneousContent.Series? = null
        var checks: List<SentenceMatcher.WordCheck> = emptyList()
    }

    /** Głośność (dB) fragmentu nagrania 16 kHz / 16 bit, czasy w sekundach. */
    private fun rmsDb(pcm: ByteArray, startSec: Double, endSec: Double): Double? {
        val from = (startSec * 16000).toInt().coerceAtLeast(0) * 2
        val to = minOf((endSec * 16000).toInt() * 2, pcm.size - 1)
        if (to - from < 320) return null
        var sum = 0.0
        var n = 0
        var i = from
        while (i + 1 < to) {
            val v = ((pcm[i].toInt() and 0xff) or (pcm[i + 1].toInt() shl 8)).toShort().toDouble()
            sum += v * v; n++; i += 2
        }
        return 20 * kotlin.math.log10(kotlin.math.sqrt(sum / n) / 32768.0 + 1e-9)
    }

    private val zoneDb: Double get() = getSharedPreferences("voice", MODE_PRIVATE).getFloat("zone", -26f).toDouble()

    private fun analyze(a: Analysis, result: VoiceRecorder.Result): Analysis {
        val hyp = VoskEngine.recognizeFree(result.pcm)
        val words = hyp.words.indices.mapNotNull { i ->
            val s = hyp.starts.getOrNull(i) ?: return@mapNotNull null
            val e = hyp.ends.getOrNull(i) ?: return@mapNotNull null
            SpeechMetrics.Word(hyp.words[i], s, e, hyp.wordConfidences.getOrNull(i))
        }
        a.words = words
        a.metrics = SpeechMetrics.compute(SpeechMetrics.rawFromNormalized(result.pcm, result.gain), words)
        val spoken = words.map { it.text }
        val content = spoken.map { WordMatcher.normalize(it) }.filter { it.isNotEmpty() && !SpeechMetrics.isFiller(it) && !it.contains("unk") }

        fun keywords(list: List<String>) {
            val hits = list.map { k -> k to SpeechMetrics.keywordFound(k, spoken) }
            a.keywordHits = hits.map { it.first to (it.second != null) }
            a.highlighted = hits.mapNotNull { it.second }.toSet()
            a.score = if (list.isEmpty()) null else 100.0 * hits.count { it.second != null } / list.size
            a.detail = hits.joinToString(", ") { (k, i) -> (if (i != null) "✓" else "✗") + k }
        }
        when (a.task) {
            Task.QUESTION -> { a.score = a.metrics.wordCount.toDouble(); a.detail = a.question }
            Task.PICTURE -> {
                a.score = a.metrics.uniqueWords.toDouble()
                a.detail = a.pictureCredit ?: "różne słowa"
            }
            Task.STORY3 -> keywords(a.words3)
            Task.RETELL -> keywords(a.story?.keywords ?: emptyList())
            Task.CATEGORY -> {
                val seen = LinkedHashMap<String, Int>()
                words.forEachIndexed { i, w ->
                    val n = WordMatcher.normalize(w.text)
                    if (n.length >= 2 && !SpeechMetrics.isFiller(n) && n !in SpeechMetrics.FUNCTION_WORDS &&
                        !w.text.contains("[unk]") && seen.keys.none { SpeechMetrics.keywordFound(it, listOf(n)) != null }) {
                        seen[n] = i
                    }
                }
                a.categoryWords = seen.keys.toList()
                a.highlighted = seen.values.toSet()
                a.score = seen.size.toDouble()
                a.detail = "${a.category}: ${seen.keys.joinToString(", ")}"
            }
            Task.LETTER -> {
                val l = a.header.lowercase()
                val good = LinkedHashMap<String, Int>()
                val other = LinkedHashSet<String>()
                words.forEachIndexed { i, w ->
                    val n = WordMatcher.normalize(w.text)
                    if (n.length < 2 || SpeechMetrics.isFiller(n) || w.text.contains("[unk]")) return@forEachIndexed
                    if (n.startsWith(l)) {
                        if (n !in SpeechMetrics.FUNCTION_WORDS && good.keys.none { SpeechMetrics.keywordFound(it, listOf(n)) != null }) good[n] = i
                    } else if (n !in SpeechMetrics.FUNCTION_WORDS) other += n
                }
                a.letterWords = good.keys.toList()
                a.otherWords = other.toList()
                a.highlighted = good.values.toSet()
                a.score = good.size.toDouble()
                a.detail = "${a.header}: ${good.keys.joinToString(", ")}"
            }
            Task.SPAN -> {
                val ev = SentenceMatcher.evaluate(a.header, hyp.words, hyp.wordConfidences)
                a.spanScore = ev.score.toDouble()
                a.checks = ev.words
                a.heard = content.joinToString(" ")
                a.detail = a.header
            }
            Task.AUTOMATIC -> {
                val sr = a.series!!
                val ev = SentenceMatcher.evaluate(sr.expected, hyp.words, hyp.wordConfidences)
                a.checks = ev.words
                a.score = ev.score * 100.0
                a.detail = sr.prompt
            }
            Task.STRUCTURE, Task.SELL, Task.SPINE, Task.CALM_REPLY, Task.HUMOR -> {
                a.score = 100.0 * a.stepSec.size / a.steps.size.coerceAtLeast(1)
                a.detail = a.header + " | " + a.steps.zip(a.stepSec).joinToString(", ") { (st, sec) ->
                    "${shortStep(st)} ${sec.roundToInt()} s" }
                if (a.task == Task.CALM_REPLY) {
                    val joined = " " + content.joinToString(" ") + " "
                    a.hot = SpontaneousContent.HOT_PHRASES.filter { joined.contains(" " + WordMatcher.normalize(it)) }
                    a.good = SpontaneousContent.CALM_GOOD.filter { joined.contains(" " + WordMatcher.normalize(it)) }
                    a.loudOverZone = a.metrics.loudnessDb?.let { it - zoneDb }
                    a.score = 0.6 * a.score!! + (if (a.hot.isEmpty()) 40.0 else 0.0)
                    if (a.hot.isNotEmpty()) a.detail += " | gorące zwroty: " + a.hot.joinToString(", ")
                }
            }
            Task.OPENING -> {
                val first6 = content.take(6).joinToString(" ")
                a.boring = SpontaneousContent.BORING_OPENERS.filter { (" $first6 ").contains(" $it") }
                a.sceneStart = content.take(4).any { it in SpontaneousContent.SCENE_STARTERS }
                a.firstWord = content.take(6).joinToString(" ")
                a.score = when { a.boring.isEmpty() && a.sceneStart -> 100.0; a.boring.isEmpty() -> 70.0; else -> 20.0 }
                a.detail = "${a.header} | początek: ${a.firstWord}"
            }
            Task.SENSES -> {
                val hl = mutableSetOf<Int>()
                a.senseHits = SpontaneousContent.SENSES.map { sense ->
                    val found = mutableListOf<String>()
                    words.forEachIndexed { i, w ->
                        val n = WordMatcher.normalize(w.text)
                        if (sense.stems.any { n.startsWith(it) }) { hl += i; if (n !in found) found += n }
                    }
                    sense to found
                }
                a.highlighted = hl
                val covered = a.senseHits.count { it.second.isNotEmpty() }
                a.score = covered * 20.0
                a.detail = a.header + " | " + a.senseHits.filter { it.second.isNotEmpty() }.joinToString(", ") { it.first.name }
            }
            Task.SMALL_TALK -> {
                val prompt = WordMatcher.normalize(a.header).split(" ")
                a.newWords = content.filter { w ->
                    w.length >= 3 && w !in SpeechMetrics.FUNCTION_WORDS && w !in SpontaneousContent.QUESTION_WORDS &&
                        SpeechMetrics.keywordFound(w, prompt) == null
                }.distinct()
                val tail = content.takeLast(12)
                a.askedOpen = tail.any { it in SpontaneousContent.QUESTION_WORDS }
                a.asked = a.askedOpen || "czy" in tail
                a.score = minOf(40.0, a.newWords.size * 8.0) + (if (a.asked) 30.0 else 0.0) + (if (a.askedOpen) 30.0 else 0.0)
                a.detail = a.header
            }
            Task.OPEN_QUESTION -> {
                val c = content.dropWhile { it == "a" || it == "i" || it == "no" || it == "to" }
                a.firstWord = c.firstOrNull() ?: ""
                a.askedOpen = a.firstWord in SpontaneousContent.OPEN_STARTERS
                a.score = when {
                    a.askedOpen && c.size >= 4 -> 100.0
                    a.askedOpen -> 70.0
                    else -> 20.0
                }
                a.detail = a.header + " → " + c.joinToString(" ")
            }
            Task.PUNCHLINE -> {
                val j = a.joke!!
                val first = WordMatcher.normalize(j.punch).split(" ").first()
                val idx = words.indices.lastOrNull { SpeechMetrics.keywordFound(first, listOf(words[it].text)) != null } ?: -1
                if (idx > 0) {
                    a.punchFound = true
                    a.highlighted = (idx until words.size).toSet()
                    a.punchGap = (words[idx].start - words[idx - 1].end).coerceAtLeast(0.0)
                    val pd = rmsDb(result.pcm, words[idx].start, words.last().end)
                    val sd = rmsDb(result.pcm, words.first().start, words[idx - 1].end)
                    if (pd != null && sd != null) a.punchDb = pd - sd
                }
                val pauseOk = a.punchGap?.let { it in 0.3..1.6 } == true
                val loudOk = a.punchDb?.let { it >= -3 } == true
                a.score = (if (pauseOk) 50.0 else 0.0) + (if (loudOk) 50.0 else 0.0)
                a.detail = j.punch + (a.punchGap?.let { " | pauza %.2f s".format(it) } ?: " | puenty nie rozpoznano")
            }
            Task.BREVITY -> {
                a.brevityAll = a.brevityPrev + a.metrics.wordCount
                val targets = SpontaneousContent.BREVITY_TARGETS
                // trafność: średnie odchylenie od celu w procentach
                val dev = a.brevityAll.zip(targets).map { (n, t) -> kotlin.math.abs(n - t) * 100.0 / t }.average()
                a.score = (100 - dev).coerceAtLeast(0.0)
                a.detail = a.header + " | " + a.brevityAll.zip(targets).joinToString(", ") { (n, t) -> "$t→$n" }
            }
            Task.YES_AND -> {
                val content = spoken.map { WordMatcher.normalize(it) }.filter { !SpeechMetrics.isFiller(it) && it.isNotEmpty() }
                a.yesStart = content.getOrNull(0) == "tak" && content.getOrNull(1) in setOf("i", "a", "oraz", "jeszcze", "do")
                a.butCount = content.count { it == "ale" }
                a.score = (if (a.yesStart) 50.0 else 0.0) + (if (a.butCount == 0) 50.0 else 0.0)
                a.detail = a.header
            }
            Task.SUMMARY -> {
                keywords(a.story?.keywords ?: emptyList())
                val content = spoken.map { WordMatcher.normalize(it) }.filter { !SpeechMetrics.isFiller(it) && it.isNotEmpty() }
                a.krotkoStart = content.getOrNull(0)?.startsWith("krót") == true || content.getOrNull(0) == "w" &&
                    content.getOrNull(1)?.startsWith("skrócie") == true
                a.detail = "${a.header} | ${a.metrics.wordCount} słów | " + a.detail
            }
            Task.WRONG_NAME -> {
                a.realNames = a.things.map { it.name }.distinct().filter { SpeechMetrics.keywordFound(it, spoken) != null }
                a.score = a.reactions.size.toDouble()
                val mean = if (a.reactions.isEmpty()) null else a.reactions.average() / 1000.0
                a.detail = "nazwane ${a.reactions.size}, zawahania ${a.skipped}" + (mean?.let { ", reakcja %.1f s".format(it) } ?: "")
            }
        }
        return a
    }

    // ---------------------------------------------------------------- wyniki

    private fun showResults(a: Analysis) {
        state = State.RESULT
        taskPanel.visibility = View.GONE
        resultPanel.visibility = View.VISIBLE
        resultContainer.removeAllViews()
        val m = a.metrics

        fun color(res: Int) = ContextCompat.getColor(this, res)
        fun text(t: CharSequence, size: Float, colorRes: Int = R.color.text, bold: Boolean = false, top: Int = 0) =
            TextView(this).apply {
                text = t
                textSize = size
                setTextColor(color(colorRes))
                if (bold) setTypeface(typeface, Typeface.BOLD)
                setPadding(0, dp(top), 0, dp(4))
                resultContainer.addView(this)
            }

        text("${a.task.icon}  ${a.task.title}", 22f, R.color.accent, bold = true)
        when (a.task) {
            Task.QUESTION -> text(a.question, 17f, R.color.text_secondary)
            Task.CATEGORY -> text("Kategoria: ${a.category}", 17f, R.color.text_secondary)
            Task.RETELL -> text("Historyjka: „${a.story?.title}”", 17f, R.color.text_secondary)
            Task.STRUCTURE, Task.SELL, Task.SPINE, Task.BREVITY, Task.CALM_REPLY, Task.HUMOR, Task.OPENING, Task.SENSES ->
                text(a.header + if (a.planName.isNotEmpty()) "\nPlan: ${a.planName}" else "", 17f, R.color.text_secondary)
            Task.YES_AND -> text("Pomysł: „${a.header}”", 17f, R.color.text_secondary)
            Task.SUMMARY -> text("Wypowiedź: „${a.header}”", 17f, R.color.text_secondary)
            Task.SMALL_TALK -> text("Zagajenie: „${a.header}”", 17f, R.color.text_secondary)
            Task.OPEN_QUESTION -> text("Zamiast: „${a.header}”", 17f, R.color.text_secondary)
            Task.PUNCHLINE -> text(a.header, 17f, R.color.text_secondary)
            Task.AUTOMATIC -> text(a.header, 17f, R.color.text_secondary)
            else -> {}
        }

        if (m.wordCount == 0) {
            text("Nie rozpoznałem żadnych słów. Spróbuj mówić wyraźniej i bliżej telefonu.", 20f, R.color.bad, top = 12)
            return
        }

        // --- wynik zadania ---
        when (a.task) {
            Task.STORY3, Task.RETELL -> {
                val found = a.keywordHits.count { it.second }
                val label = if (a.task == Task.STORY3) "Użyte słowa" else "Kluczowe informacje"
                text("$label: $found z ${a.keywordHits.size}", 24f,
                    if (found == a.keywordHits.size) R.color.good else if (found * 2 >= a.keywordHits.size) R.color.warn else R.color.bad,
                    bold = true, top = 12)
                text(a.keywordHits.joinToString("   ") { (k, ok) -> (if (ok) "✅ " else "❌ ") + k }, 18f)
            }
            Task.LETTER -> {
                text("Słowa na „${a.header}”: ${a.letterWords.size}", 24f, R.color.good, bold = true, top = 12)
                text(a.letterWords.joinToString(", ").ifEmpty { "—" }, 18f)
                if (a.otherWords.isNotEmpty()) text("Inne słowa (nie na „${a.header}”): ${a.otherWords.take(10).joinToString(", ")}", 15f, R.color.text_secondary, top = 4)
                text("Dla porównania: wiele osób wymienia w minutę kilkanaście słów. Ważniejsze od wyniku jest to, żeby z tygodnia na tydzień szło łatwiej – zobaczysz to w „Postępach”.",
                    14f, R.color.text_secondary, top = 4)
            }
            Task.SPAN -> {
                text("Najdłuższe powtórzone zdanie: ${a.score?.roundToInt() ?: 0} słów", 24f, R.color.good, bold = true, top = 12)
                a.spanLog.forEach { (sent, ok, heard) ->
                    text((if (ok) "✅ " else "➖ ") + "(${sent.split(" ").size}) $sent", 17f, if (ok) R.color.text else R.color.warn, top = 4)
                    if (!ok) text("   usłyszałem: „$heard”", 14f, R.color.text_secondary)
                }
                text("To ćwiczenie pamięci słuchowej i dokładności. Pomaga powtarzać zdanie w myślach, zanim zaczniesz mówić.",
                    14f, R.color.text_secondary, top = 6)
            }
            Task.AUTOMATIC -> {
                val pct = a.score?.roundToInt() ?: 0
                text("Poprawnie: $pct%", 24f, if (pct >= 80) R.color.good else R.color.warn, bold = true, top = 12)
                val sb = SpannableStringBuilder()
                a.checks.forEach { c ->
                    val st = sb.length
                    sb.append(c.word).append("  ")
                    val col = when (c.status) {
                        SentenceMatcher.WordStatus.OK -> R.color.good
                        SentenceMatcher.WordStatus.UNCLEAR -> R.color.warn
                        else -> R.color.bad
                    }
                    sb.setSpan(ForegroundColorSpan(ContextCompat.getColor(this, col)), st, st + c.word.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                text(sb, 19f, top = 4)
                text("Zielone – wyraźnie, pomarańczowe – niewyraźnie, czerwone – pominięte lub inne słowo.", 14f, R.color.text_secondary)
            }
            Task.CATEGORY -> {
                text("Wymieniono: ${a.categoryWords.size} różnych słów", 24f, R.color.good, bold = true, top = 12)
                text(a.categoryWords.joinToString(", "), 18f)
                text("Aplikacja nie sprawdza, czy słowa pasują do kategorii – liczy różne słowa.", 14f, R.color.text_secondary)
            }
            Task.PICTURE -> text("Opis: ${m.wordCount} słów, w tym ${m.uniqueWords} różnych", 22f, R.color.good, bold = true, top = 12)
            Task.QUESTION -> text("Odpowiedź: ${m.wordCount} słów w ${m.durationSec.roundToInt()} s", 22f, R.color.good, bold = true, top = 12)
            Task.STRUCTURE, Task.SELL, Task.SPINE -> showStepResults(a, ::text)
            Task.HUMOR -> {
                showStepResults(a, ::text)
                text("Śmieszy najczęściej to, co prawdziwe i znajome, powiedziane krótko – z najważniejszym słowem na samym końcu zdania.",
                    15f, R.color.text_secondary, top = 4)
            }
            Task.CALM_REPLY -> {
                showStepResults(a, ::text)
                text(if (a.hot.isEmpty()) "✅ Żadnego zwrotu, który dolewa oliwy do ognia."
                    else "➖ Padło: ${a.hot.joinToString(", ") { "„$it”" }}. Takie zwroty zwykle jeszcze bardziej denerwują.",
                    19f, if (a.hot.isEmpty()) R.color.good else R.color.warn, top = 8)
                if (a.good.isNotEmpty()) text("✅ Dobre zwroty: ${a.good.joinToString(", ") { "„$it”" }}", 17f, R.color.good)
                else text("Spróbuj: „Rozumiem, że…”, „Upewnię się, czy dobrze rozumiem…”, „Proponuję…”.", 16f, R.color.text_secondary)
                a.loudOverZone?.let { d ->
                    text(if (d > 6) "➖ Głos był podniesiony (o ${d.roundToInt()} dB ponad Twoją zieloną strefę). Spokojny, równy ton uspokaja rozmówcę."
                        else "✅ Głos spokojny – w Twojej zwykłej głośności.", 17f, if (d > 6) R.color.warn else R.color.good)
                }
            }
            Task.OPENING -> {
                text(if (a.boring.isEmpty()) "✅ Bez nudnego wstępu" else "➖ Wstęp zabrał pierwsze sekundy: ${a.boring.joinToString(", ") { "„$it”" }}",
                    21f, if (a.boring.isEmpty()) R.color.good else R.color.warn, bold = true, top = 12)
                text(if (a.sceneStart) "✅ Zacząłeś od sceny – czasu, miejsca albo akcji."
                    else "Spróbuj zacząć od „Kiedy…”, „Było…”, „Pewnego dnia…” – słuchacz od razu jest w środku historii.", 18f,
                    if (a.sceneStart) R.color.good else R.color.text)
                text("Twój początek: „${a.firstWord}…”", 16f, R.color.text_secondary)
            }
            Task.SENSES -> {
                val covered = a.senseHits.count { it.second.isNotEmpty() }
                text("Zmysły w opisie: $covered z 5", 24f, if (covered >= 3) R.color.good else R.color.warn, bold = true, top = 12)
                a.senseHits.forEach { (sense, found) ->
                    text(if (found.isEmpty()) "➖ ${sense.icon} ${sense.name}" else "✅ ${sense.icon} ${sense.name}: ${found.take(5).joinToString(", ")}",
                        18f, if (found.isEmpty()) R.color.text_secondary else R.color.text)
                }
                text("Im więcej zmysłów, tym wyraźniejszy „film” w głowie słuchacza. Najczęściej brakuje zapachu i dotyku.", 15f, R.color.text_secondary, top = 4)
            }
            Task.SMALL_TALK -> {
                text(if (a.newWords.size >= 5) "✅ Dorzuciłeś coś od siebie" else "➖ Mało od siebie – to było trochę jak lustro",
                    21f, if (a.newWords.size >= 5) R.color.good else R.color.warn, bold = true, top = 12)
                text(when {
                    a.askedOpen -> "✅ Zakończyłeś pytaniem, które zaprasza do opowieści."
                    a.asked -> "➖ Było pytanie na „tak/nie”. Spróbuj „Co…”, „Jak…”, „Dlaczego…”."
                    else -> "➖ Na końcu zabrakło pytania – oddaj rozmówcy głos."
                }, 18f, if (a.askedOpen) R.color.good else R.color.warn)
            }
            Task.OPEN_QUESTION -> {
                text(if (a.askedOpen) "✅ Pytanie otwarte (zaczyna się od „${a.firstWord}”)"
                    else "➖ To wciąż pytanie zamknięte${if (a.firstWord.isNotEmpty()) " (zaczyna się od „${a.firstWord}”)" else ""}",
                    21f, if (a.askedOpen) R.color.good else R.color.warn, bold = true, top = 12)
                text("Przykład: „${a.example}”", 18f, top = 4)
            }
            Task.PUNCHLINE -> {
                if (!a.punchFound) text("Nie rozpoznałem puenty. Przeczytaj cały żart wyraźnie, do końca.", 20f, R.color.warn, top = 12)
                a.punchGap?.let { g ->
                    val ok = g in 0.3..1.6
                    text("Pauza przed puentą: %.1f s".format(g), 22f, if (ok) R.color.good else R.color.warn, bold = true, top = 12)
                    text(when {
                        g < 0.3 -> "Za krótko – puenta „zlewa się” ze wstępem. Zatrzymaj się na pół sekundy."
                        g > 1.6 -> "Trochę za długo – słuchacz może pomyśleć, że to koniec."
                        else -> "W sam raz – słuchacz zdążył zgadywać, co będzie dalej."
                    }, 17f)
                }
                a.punchDb?.let { d ->
                    text(if (d >= -3) "✅ Puenta wyraźna, nie ciszej niż reszta." else "➖ Puenta o ${(-d).roundToInt()} dB ciszej – najważniejsze słowo powiedz pewnie.",
                        18f, if (d >= -3) R.color.good else R.color.warn)
                }
            }
            Task.BREVITY -> {
                text("Krócej i krócej", 24f, R.color.good, bold = true, top = 12)
                val targets = SpontaneousContent.BREVITY_TARGETS
                a.brevityAll.zip(targets).forEachIndexed { i, (n, t) ->
                    val ok = kotlin.math.abs(n - t) <= maxOf(3, t / 4)
                    text("${if (ok) "✅" else "➖"} Runda ${i + 1}: cel ok. $t słów → $n", 19f, if (ok) R.color.text else R.color.warn)
                }
                val last = a.brevityAll.lastOrNull() ?: 0
                text(when {
                    last <= 16 -> "Udało się zmieścić sedno w kilkunastu słowach – tak brzmi dobra, krótka odpowiedź."
                    else -> "Ostatnia wersja wyszła dłuższa. Zostaw tylko to, bez czego słuchacz by nie zrozumiał."
                }, 16f, top = 6)
                text("Poniżej – ostatnia, najkrótsza wersja.", 14f, R.color.text_secondary)
            }
            Task.YES_AND -> {
                text(if (a.yesStart) "✅ Zacząłeś od „Tak, i…”" else "➖ Spróbuj zacząć dokładnie od „Tak, i…”", 21f,
                    if (a.yesStart) R.color.good else R.color.warn, bold = true, top = 12)
                text(if (a.butCount == 0) "✅ Ani jednego „ale” – pomysł przyjęty i rozwinięty."
                    else "➖ „Ale” padło ${a.butCount} ${if (a.butCount == 1) "raz" else "razy"} – zamiast hamować, spróbuj dodać.", 19f,
                    if (a.butCount == 0) R.color.good else R.color.warn)
                text("„Tak, i…” uczy przyjmować to, co mówi rozmówca, i budować na tym – rozmowa płynie dalej, a nam łatwiej coś dopowiedzieć.",
                    15f, R.color.text_secondary, top = 4)
            }
            Task.SUMMARY -> {
                val found = a.keywordHits.count { it.second }
                val n = a.metrics.wordCount
                text("Najważniejsze informacje: $found z ${a.keywordHits.size}", 22f,
                    if (found * 3 >= a.keywordHits.size * 2) R.color.good else R.color.warn, bold = true, top = 12)
                text(a.keywordHits.joinToString("   ") { (k, ok) -> (if (ok) "✅ " else "❌ ") + k }, 18f)
                text(if (n <= 25) "✅ Długość: $n słów – zwięźle." else "➖ Długość: $n słów – spróbuj zmieścić się w jednym zdaniu (do ok. 25 słów).",
                    19f, if (n <= 25) R.color.good else R.color.warn, top = 6)
                if (!a.krotkoStart) text("Wskazówka: zacznij od „Krótko mówiąc…” – to pomaga od razu przejść do sedna.", 15f, R.color.text_secondary)
            }
            Task.WRONG_NAME -> {
                text("Nazwane przedmioty: ${a.reactions.size}", 24f, R.color.good, bold = true, top = 12)
                if (a.reactions.isNotEmpty()) {
                    val mean = a.reactions.average() / 1000.0
                    text("Średni czas do pierwszego słowa: %.1f s".format(mean), 19f,
                        if (mean <= 1.5) R.color.good else R.color.warn)
                }
                if (a.skipped > 0) text("Zawahania (ponad 5 s ciszy): ${a.skipped}", 19f, R.color.warn)
                if (a.realNames.isNotEmpty()) text("Wyrwały się prawdziwe nazwy: ${a.realNames.joinToString(", ")} – to normalne, mózg lubi utarte ścieżki 🙂",
                    17f, R.color.text_secondary, top = 4)
                text("Ta zabawa uczy wyłączać wewnętrznego cenzora. Im mniej oceniasz, tym szybciej mówisz – w zwykłej rozmowie też.",
                    15f, R.color.text_secondary, top = 4)
            }
        }

        // --- tak Cię zrozumiałem ---
        text("Tak Cię zrozumiałem:", 18f, bold = true, top = 16)
        val sb = SpannableStringBuilder()
        a.words.forEachIndexed { i, w ->
            if (i > 0) sb.append(" ")
            val s = sb.length
            sb.append(w.text.replace("[unk]", "…"))
            val e = sb.length
            when {
                SpeechMetrics.isFiller(w.text) ->
                    sb.setSpan(ForegroundColorSpan(color(R.color.text_secondary)), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                i in m.lowConfidenceWords || w.text.contains("[unk]") -> {
                    sb.setSpan(ForegroundColorSpan(color(R.color.warn)), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb.setSpan(UnderlineSpan(), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
            if (i in a.highlighted) {
                sb.setSpan(StyleSpan(Typeface.BOLD), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                if (i !in m.lowConfidenceWords)
                    sb.setSpan(ForegroundColorSpan(color(R.color.accent)), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        text(sb, 19f)
        text("Pomarańczowe, podkreślone – słowa rozpoznane niepewnie (prawdopodobnie niewyraźne).", 14f, R.color.text_secondary)

        if (a.task == Task.WRONG_NAME) {
            text("Wyniki zapisano – porównasz je na ekranie „Postępy”.", 14f, R.color.text_secondary, top = 12)
            findViewById<Button>(R.id.playRecordingButton).isEnabled = lastWav?.exists() == true
            return
        }

        // --- miary ---
        text("Jak mówiłeś:", 18f, bold = true, top = 16)
        fun metric(label: String, value: String, comment: String, colorRes: Int) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(10), dp(14), dp(10))
                setBackgroundResource(R.drawable.bg_card)
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
            }
            card.addView(TextView(this).apply {
                text = "$label:  $value"
                textSize = 19f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(color(colorRes))
            })
            card.addView(TextView(this).apply {
                text = comment
                textSize = 16f
                setTextColor(color(R.color.text))
            })
            resultContainer.addView(card)
        }

        m.clarityPct?.let { c ->
            metric("Zrozumiałość", "$c%",
                when {
                    c >= 85 -> "Większość słów była wyraźna."
                    c >= 65 -> "Część słów była niewyraźna – zwróć uwagę na podkreślone słowa."
                    else -> "Dużo słów było niewyraźnych. Mów wolniej i mocniej otwieraj usta."
                },
                if (c >= 85) R.color.good else if (c >= 65) R.color.warn else R.color.bad)
        }

        m.loudnessDb?.let { db ->
            val drop = listOfNotNull(m.fadeDb?.takeIf { it >= 4 }?.let { "pod koniec wypowiedzi głos cichnie o ${it.roundToInt()} dB" },
                m.phraseEndDropDb?.takeIf { it >= 4 }?.let { "końcówki zdań są ciszej o ${it.roundToInt()} dB" })
            val levelText = when {
                db < -38 -> "Cicho – mów głośniej, jakbyś mówił do kogoś w drugim końcu pokoju."
                db > -18 -> "Głośno."
                else -> "Dobra głośność."
            }
            metric("Głośność", "${db.roundToInt()} dB",
                levelText + if (drop.isNotEmpty()) " Uwaga: " + drop.joinToString("; ") + "." else " Głos równy do końca.",
                if (db < -38 || drop.isNotEmpty()) R.color.warn else R.color.good)
        }

        val rate = m.speechRate
        metric("Tempo", "%.1f sylaby/s".format(rate),
            when {
                rate < 2.5 -> "Wolno (w tym przerwy). Bez przerw: %.1f syl/s.".format(m.articulationRate)
                rate > 5.0 -> "Szybko – spróbuj zwolnić, mowa będzie wyraźniejsza."
                else -> "Dobre tempo. Bez przerw: %.1f syl/s.".format(m.articulationRate)
            },
            if (rate in 2.5..5.0) R.color.good else R.color.warn)

        metric("Przerwy", "${m.pauseCount} (%.0f na minutę)".format(m.pausesPerMinute),
            buildString {
                append("Średnio %.1f s.".format(m.meanPauseSec))
                if (m.longPauseCount > 0) append(" Długich przerw (≥ 2 s): ${m.longPauseCount}.")
                if (m.fillerCount > 0) append(" Wtrąceń „yyy/eee”: ${m.fillerCount}.")
            },
            if (m.longPauseCount >= 3 || m.fillerCount >= 5) R.color.warn else R.color.good)

        if (m.verbalFillers.isNotEmpty()) {
            val total = m.verbalFillers.values.sum()
            metric("Protezy językowe", "$total",
                m.verbalFillers.entries.joinToString(", ") { "„${it.key}” ×${it.value}" } +
                    ". Zamiast nich zrób krótką pauzę – brzmi pewniej i daje czas na oddech.",
                if (total >= 3) R.color.warn else R.color.good)
        }

        m.pitchRangeSt?.let { st ->
            metric("Melodia", "%.1f półtonu".format(st),
                when {
                    st < 3 -> "Mowa dość monotonna. Spróbuj mówić bardziej „śpiewnie”, podnosząc głos na ważnych słowach."
                    st < 5 -> "Umiarkowana melodia."
                    else -> "Żywa, zróżnicowana melodia."
                },
                if (st < 3) R.color.warn else R.color.good)
        }

        text("Wyniki zapisano – porównasz je na ekranie „Postępy”.", 14f, R.color.text_secondary, top = 12)
        findViewById<Button>(R.id.playRecordingButton).isEnabled = lastWav?.exists() == true
    }

    /** Czas mówienia o każdym kroku planu i krótkie wskazówki. */
    private fun showStepResults(a: Analysis, text: (CharSequence, Float, Int, Boolean, Int) -> TextView) {
        val reached = a.stepSec.size
        val all = a.steps.size
        text(if (reached == all) "Wszystkie kroki planu: $all z $all" else "Kroki planu: $reached z $all", 24f,
            if (reached == all) R.color.good else R.color.warn, true, 12)
        val total = a.stepSec.sum().coerceAtLeast(0.1)
        a.steps.forEachIndexed { i, st ->
            val sec = a.stepSec.getOrNull(i)
            val line = if (sec == null) "❌ ${shortStep(st)} – pominięty"
                else "✅ ${shortStep(st)} – ${sec.roundToInt()} s"
            text(line, 19f, if (sec == null) R.color.bad else R.color.text, false, 0)
        }
        val tips = mutableListOf<String>()
        if (reached < all) tips += "Nie wszystkie kroki zostały zaznaczone. Plan pomaga nie zgubić wątku – przejdź go do końca, nawet jednym zdaniem na krok."
        a.steps.zip(a.stepSec).filter { it.second < 3 }.forEach { tips += "„${shortStep(it.first)}” trwało bardzo krótko – dodaj jedno konkretne zdanie albo przykład." }
        if (reached >= 3) a.steps.zip(a.stepSec).maxByOrNull { it.second }?.takeIf { it.second / total > 0.55 }?.let {
            tips += "Najwięcej czasu zajęło „${shortStep(it.first)}”. Pilnuj proporcji – słuchacz czeka też na resztę."
        }
        if (tips.isEmpty()) tips += "Dobre proporcje – wypowiedź miała wyraźny początek, środek i koniec."
        text(tips.joinToString("\n\n"), 16f, R.color.text, false, 6)
    }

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
            a.detail = "najdłuższe: $spanBest słów"
            worker.execute { runCatching { SpontaneousHistory.append(this, Task.SPAN, a.metrics, a.score, a.detail) } }
            showResults(a)
            return
        }
        pickSpanSentence()
        showPromptForTask()
        taskStatus.text = if (ok) "✅ Dobrze! Teraz zdanie z $spanLen słów." else "➖ Nie całkiem. Jeszcze jedna próba – zdanie z $spanLen słów."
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
        taskStatus.text = "Runda $brevityRound: $words słów (cel ok. $target) ${if (ok) "✓" else ""}\n" +
            "Teraz to samo w ok. $next słowach."
        if (lectorOn && ttsReady) tts.speak("Teraz to samo w około $next słowach.", TextToSpeech.QUEUE_FLUSH, null, UTT_READY + (token++))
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
