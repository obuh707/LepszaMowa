package pl.treningwymowy.app

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import pl.treningwymowy.app.BreathPacerView.Phase
import java.util.Locale
import kotlin.math.ceil

/** Oddech i rozluźnienie: sesje prowadzone przez lektora z kołem oddechu oraz pomiary oddechu. */
class RelaxActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    companion object {
        const val EXTRA_SESSION = "session"
        /** Rozgrzewka przed ćwiczeniami: od razu minuta oddechu, potem powrót. */
        const val EXTRA_WARMUP = "warmup"
        private const val PREFS = "relax"
    }

    private lateinit var menu: View
    private lateinit var sessionPanel: View
    private lateinit var donePanel: LinearLayout
    private lateinit var sTitle: TextView
    private lateinit var sCounter: TextView
    private lateinit var sText: TextView
    private lateinit var sRep: TextView
    private lateinit var pacer: BreathPacerView
    private lateinit var pauseButton: Button

    private lateinit var tts: TextToSpeech
    private var ttsReady = false
    private var cuesOn = true
    private val handler = Handler(Looper.getMainLooper())

    private var session = RelaxContent.SESSIONS.first()
    private var stepIdx = 0
    private var token = 0
    private var inAction = false
    private var paused = false
    private var actionStart = 0L
    private var pausedAt = 0L
    private var sessionStart = 0L
    private var lastPhaseKey = ""
    private var pendingSessionIndex: Int? = null
    private var warmup = false

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun color(r: Int) = ContextCompat.getColor(this, r)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = tr("Oddech i rozluźnienie", "Breathing and relaxation")
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        cuesOn = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("cues", true)

        val root = FrameLayout(this).apply { setBackgroundColor(color(R.color.bg)) }
        menu = buildMenu()
        sessionPanel = buildSessionPanel()
        donePanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(dp(20), dp(20), dp(20), dp(20)); visibility = View.GONE
        }
        root.addView(menu); root.addView(sessionPanel); root.addView(donePanel)
        setContentView(root)
        SystemBars.apply(this)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (warmup) { stop(); setResult(RESULT_OK); finish() }        // pominięcie rozgrzewki
                else if (menu.visibility == View.VISIBLE) finish() else showMenu()
            }
        })
        tts = TextToSpeech(this, this, LectorVoiceDialog.engine(this))
        val idx = intent.getIntExtra(EXTRA_SESSION, -1)
        if (idx in RelaxContent.SESSIONS.indices) pendingSessionIndex = idx   // start po gotowości lektora
        warmup = intent.getBooleanExtra(EXTRA_WARMUP, false)
        if (warmup) { menu.visibility = View.GONE; title = tr("Spokojny oddech", "Calm breathing") }
    }

    // ------------------------------------------------------------------ menu

    private fun header(t: String) = TextView(this).apply {
        text = t; textSize = 15f; setTypeface(typeface, Typeface.BOLD); setTextColor(color(R.color.accent))
        setPadding(0, dp(16), 0, dp(4))
    }

    private fun bigButton(t: String, onClick: () -> Unit) = Button(this).apply {
        text = t; textSize = 19f; isAllCaps = false; gravity = Gravity.START or Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = dp(4) }
        minHeight = dp(58)
        setOnClickListener { onClick() }
    }

    private fun buildMenu(): View {
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(16)) }
        list.addView(TextView(this).apply {
            text = tr("Oddech i rozluźnienie", "Breathing and relaxation"); textSize = 26f; setTypeface(typeface, Typeface.BOLD); setTextColor(color(R.color.text))
        })
        list.addView(TextView(this).apply {
            text = tr("Najlepiej raz lub dwa razy dziennie, przed ćwiczeniami głosu. Po każdym ćwiczeniu chwila odpoczynku. " +
                "Jeśli zakręci się w głowie – przerwij i oddychaj normalnie. Ćwiczenia w ruchu wykonuj ostrożnie, w razie potrzeby na siedząco.",
                "Best once or twice a day, before voice exercises. Rest for a moment after each exercise. " +
                "If you feel dizzy – stop and breathe normally. Do movement exercises carefully, sitting down if needed.")
            textSize = 15f; setTextColor(color(R.color.text_secondary)); setPadding(0, dp(6), 0, 0)
        })

        list.addView(header(tr("Pomiar oddechu (mikrofon)", "Breath measurement (microphone)")))
        for (e in listOf(VoiceContent.Exercise.BREATH_WORDS, VoiceContent.Exercise.EXHALE, VoiceContent.Exercise.PUFFS)) {
            list.addView(bigButton("${e.icon}  ${e.title}") {
                startActivity(Intent(this, VoiceExercisesActivity::class.java)
                    .putExtra(VoiceExercisesActivity.EXTRA_EXERCISE, e.name))
            })
        }

        list.addView(header(tr("Codzienne wsparcie", "Daily support")))
        list.addView(bigButton(tr("💧  Przypomnienie o przełykaniu", "💧  Swallowing reminder")) { SwallowService.showDialog(this) })
        list.addView(header(tr("Gimnastyka buzi i rezonans (z lektorem)", "Mouth exercises and resonance (with narrator)")))
        for (s in RelaxContent.ARTIC_SESSIONS) list.addView(bigButton("${s.icon}  ${s.title}") { startSessionObj(s) })

        list.addView(header(tr("Rozluźnienie i oddech (z lektorem)", "Relaxation and breathing (with narrator)")))
        RelaxContent.SESSIONS.forEachIndexed { i, s ->
            list.addView(bigButton("${s.icon}  ${s.title}") { startSession(i) })
        }

        list.addView(CheckBox(this).apply {
            text = tr("Lektor podpowiada „wdech” / „wydech”", "Narrator says “breathe in” / “breathe out”")
            textSize = 17f
            isChecked = cuesOn
            setPadding(0, dp(12), 0, 0)
            setOnCheckedChangeListener { _, v ->
                cuesOn = v
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("cues", v).apply()
            }
        })
        return ScrollView(this).apply { addView(list) }
    }

    private fun buildSessionPanel(): View {
        val p = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(12)); visibility = View.GONE
        }
        sTitle = TextView(this).apply { textSize = 19f; setTypeface(typeface, Typeface.BOLD); setTextColor(color(R.color.accent)) }
        sCounter = TextView(this).apply { textSize = 15f; setTextColor(color(R.color.text_secondary)) }
        sText = TextView(this).apply {
            textSize = 23f; setTextColor(color(R.color.text)); setPadding(0, dp(10), 0, dp(6)); setLineSpacing(dp(3).toFloat(), 1f)
        }
        pacer = BreathPacerView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        sRep = TextView(this).apply { textSize = 16f; gravity = Gravity.CENTER; setTextColor(color(R.color.text_secondary)) }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false }
        fun rowButton(t: String, onClick: () -> Unit) = Button(this).apply {
            text = t; textSize = 17f; isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(0, dp(58), 1f).apply { marginEnd = dp(4) }
            setOnClickListener { onClick() }
        }
        pauseButton = rowButton(tr("⏸ Pauza", "⏸ Pause")) { togglePause() }
        row.addView(pauseButton)
        row.addView(rowButton(tr("⏭ Dalej", "⏭ Next")) { nextStep() })
        row.addView(rowButton("Menu") { if (warmup) { stop(); setResult(RESULT_OK); finish() } else showMenu() })
        p.addView(sTitle); p.addView(sCounter); p.addView(sText); p.addView(pacer); p.addView(sRep); p.addView(row)
        return p
    }

    private fun showMenu() {
        stop()
        menu.visibility = View.VISIBLE
        sessionPanel.visibility = View.GONE
        donePanel.visibility = View.GONE
    }

    // --------------------------------------------------------------- lektor

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val r = tts.setLanguage(Lang.locale)
            if (r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.setSpeechRate(0.85f)
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) { handler.post { if (id == "step_$token") beginAction() } }
                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) { handler.post { if (id == "step_$token") beginAction() } }
                })
                ttsReady = true
            }
        }
        pendingSessionIndex?.let { pendingSessionIndex = null; startSession(it) }
        if (warmup && sessionPanel.visibility != View.VISIBLE) startSessionObj(RelaxContent.WARMUP)
    }

    private fun say(text: String, id: String) {
        if (ttsReady) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    // ---------------------------------------------------------------- sesja

    private fun startSession(i: Int) = startSessionObj(RelaxContent.SESSIONS[i])

    private fun startSessionObj(s: RelaxContent.Session) {
        session = s
        menu.visibility = View.GONE
        donePanel.visibility = View.GONE
        sessionPanel.visibility = View.VISIBLE
        sTitle.text = "${session.icon}  ${session.title}"
        sessionStart = System.currentTimeMillis()
        paused = false
        pauseButton.text = tr("⏸ Pauza", "⏸ Pause")
        startStep(0)
    }

    private fun startStep(i: Int) {
        stepIdx = i
        token++
        handler.removeCallbacksAndMessages(null)
        inAction = false
        lastPhaseKey = ""
        val step = session.steps[i]
        sCounter.text = tr("Krok ${i + 1} z ${session.steps.size}", "Step ${i + 1} of ${session.steps.size}")
        sText.text = step.text
        sRep.text = ""
        pacer.clear()
        if (paused) return
        val my = token
        if (ttsReady) {
            say(step.text, "step_$my")
            // zabezpieczenie, gdyby lektor nie zgłosił końca czytania
            handler.postDelayed({ if (my == token) beginAction() }, 2500L + step.text.length * 90L)
        } else {
            handler.postDelayed({ if (my == token) beginAction() }, 2500L)
        }
    }

    private fun beginAction() {
        if (inAction || paused) return
        inAction = true
        actionStart = System.currentTimeMillis()
        tick()
    }

    private fun tick() {
        if (!inAction || paused) return
        val step = session.steps[stepIdx]
        val elapsed = System.currentTimeMillis() - actionStart
        val p = step.pacer
        if (p == null) {
            val total = step.seconds * 1000L
            if (elapsed >= total) { nextStep(); return }
            pacer.showCountdown(ceil((total - elapsed) / 1000.0).toInt(), elapsed.toFloat() / total)
        } else {
            val phases = buildList {
                add(Triple(Phase.INHALE, p.inhale, p.inhaleLabel))
                if (p.hold > 0) add(Triple(Phase.HOLD, p.hold, p.holdLabel))
                add(Triple(Phase.EXHALE, p.exhale, p.exhaleLabel))
                if (p.rest > 0) add(Triple(Phase.REST, p.rest, tr("Odpocznij", "Rest")))
            }
            val cycleMs = phases.sumOf { it.second } * 1000L
            if (elapsed >= cycleMs * p.reps) { nextStep(); return }
            val rep = (elapsed / cycleMs).toInt()
            var t = elapsed % cycleMs
            var k = 0
            while (t >= phases[k].second * 1000L) { t -= phases[k].second * 1000L; k++ }
            val (phase, sec, label) = phases[k]
            val left = ceil((sec * 1000L - t) / 1000.0).toInt()
            pacer.show(phase, t.toFloat() / (sec * 1000f), label, left)
            sRep.text = tr("Powtórzenie ${rep + 1} z ${p.reps}", "Repetition ${rep + 1} of ${p.reps}")
            val key = "$rep-$k"
            if (key != lastPhaseKey) {
                lastPhaseKey = key
                val cue = when (phase) {
                    Phase.INHALE -> tr("wdech", "breathe in")
                    Phase.HOLD -> tr("zatrzymaj", "hold")
                    Phase.EXHALE -> tr("wydech", "breathe out")
                    else -> ""
                }
                if (cuesOn && cue.isNotEmpty()) say(cue, "cue")
            }
        }
        handler.postDelayed({ tick() }, 50)
    }

    private fun nextStep() {
        if (stepIdx + 1 < session.steps.size) startStep(stepIdx + 1) else finishSession()
    }

    private fun togglePause() {
        if (!paused) {
            paused = true
            pausedAt = System.currentTimeMillis()
            if (ttsReady) tts.stop()
            handler.removeCallbacksAndMessages(null)
            pauseButton.text = tr("▶ Wznów", "▶ Resume")
        } else {
            paused = false
            pauseButton.text = tr("⏸ Pauza", "⏸ Pause")
            if (inAction) {
                actionStart += System.currentTimeMillis() - pausedAt
                tick()
            } else startStep(stepIdx)
        }
    }

    private fun finishSession() {
        stop()
        val minutes = (System.currentTimeMillis() - sessionStart) / 60000.0
        runCatching {
            SpontaneousHistory.appendGeneric(this, "RELAX", mapOf("minutes" to minutes), session.title)
        }
        if (warmup) {        // rozgrzewka: od razu wracamy do ćwiczeń
            setResult(RESULT_OK)
            finish()
            return
        }
        sessionPanel.visibility = View.GONE
        donePanel.visibility = View.VISIBLE
        donePanel.removeAllViews()
        donePanel.addView(TextView(this).apply {
            text = tr("🎉 Gotowe!", "🎉 Done!"); textSize = 32f; setTypeface(typeface, Typeface.BOLD)
            setTextColor(color(R.color.good)); gravity = Gravity.CENTER
        })
        donePanel.addView(TextView(this).apply {
            text = "${session.title}\n%.0f min %02d s".format(Math.floor(minutes), ((minutes * 60) % 60).toInt()) +
                tr("\n\nTeraz dobry moment na ćwiczenia głosu.", "\n\nNow is a good moment for voice exercises.")
            textSize = 19f; gravity = Gravity.CENTER; setTextColor(color(R.color.text)); setPadding(0, dp(10), 0, dp(20))
        })
        val group = if (session in RelaxContent.ARTIC_SESSIONS) RelaxContent.ARTIC_SESSIONS else RelaxContent.SESSIONS
        val idx = group.indexOf(session)
        val current = session
        donePanel.addView(bigButton(tr("🔁  Jeszcze raz", "🔁  Again")) { startSessionObj(current) })
        if (idx >= 0 && idx + 1 < group.size) {
            val next = group[idx + 1]
            donePanel.addView(bigButton(tr("⏭  Następne: ${next.title}", "⏭  Next: ${next.title}")) { startSessionObj(next) })
        }
        donePanel.addView(bigButton(tr("🎵  Ćwiczenia głosu", "🎵  Voice exercises")) {
            startActivity(Intent(this, VoiceExercisesActivity::class.java))
        })
        donePanel.addView(bigButton("Menu") { showMenu() })
        say(tr("Gotowe. Brawo!", "Done. Well done!"), "done")
    }

    private fun stop() {
        token++
        inAction = false
        handler.removeCallbacksAndMessages(null)
        if (ttsReady) tts.stop()
    }

    override fun onPause() {
        super.onPause()
        if (sessionPanel.visibility == View.VISIBLE && !paused) togglePause()
    }

    override fun onDestroy() {
        stop()
        tts.shutdown()
        super.onDestroy()
    }
}
