package pl.treningwymowy.app

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Calendar

/** Plan dnia: krótki zestaw ćwiczeń (ok. 10 minut), seria dni z rzędu i przypomnienie. */
class DailyPlanActivity : AppCompatActivity() {

    /** Pozycja planu: klucz w historii, ile razy dziennie, jak uruchomić. */
    private class Item(val key: String, val title: String, val icon: String, val times: Int, val launch: () -> Unit)

    private lateinit var root: LinearLayout
    private lateinit var itemsBox: LinearLayout
    private lateinit var streakText: TextView
    private lateinit var daysText: TextView
    private lateinit var reminderCheck: CheckBox

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun color(r: Int) = ContextCompat.getColor(this, r)

    private val items by lazy {
        listOf(
            Item("RELAX", tr("Rozgrzewka: rozluźnienie", "Warm-up: relaxation"), "🧘", 1) {
                startActivity(Intent(this, RelaxActivity::class.java).putExtra(RelaxActivity.EXTRA_SESSION, 0))
            },
            Item("VOWEL", tr("Długie „aaaa”", "Long “aaah”"), "🅰", 3) { voice(VoiceContent.Exercise.VOWEL) },
            Item("DDK", "Pa-ta-ka", "🥁", 1) { voice(VoiceContent.Exercise.DDK) },
            Item("ZONE", tr("Zielona strefa głośności", "Green loudness zone"), "🟩", 1) { voice(VoiceContent.Exercise.ZONE) },
            Item("SENTENCES", tr("5 zdań do przeczytania", "5 sentences to read"), "📝", 1) {
                val five = ExerciseLists.load(this, ExerciseLists.MODE_SENTENCES).shuffled().take(5)
                startActivity(Intent(this, MainActivity::class.java)
                    .putExtra(MainActivity.EXTRA_MODE, ExerciseLists.MODE_SENTENCES)
                    .putStringArrayListExtra(MainActivity.EXTRA_WORDS, ArrayList(five))
                    .putExtra(MainActivity.EXTRA_LIST_NAME, tr("Plan dnia", "Daily plan"))
                    .putExtra(MainActivity.EXTRA_HISTORY_KEY, "SENTENCES"))
            },
            Item("QUESTION", tr("Pytanie otwarte", "Open question"), "💬", 1) {
                startActivity(Intent(this, SpontaneousActivity::class.java)
                    .putExtra(SpontaneousActivity.EXTRA_TASK, SpontaneousContent.Task.QUESTION.name))
            }
        )
    }

    private fun voice(e: VoiceContent.Exercise) =
        startActivity(Intent(this, VoiceExercisesActivity::class.java).putExtra(VoiceExercisesActivity.EXTRA_EXERCISE, e.name))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = getString(R.string.plan_title)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(16))
        }
        streakText = TextView(this).apply {
            textSize = 22f; setTypeface(typeface, Typeface.BOLD); setTextColor(color(R.color.accent_dark))
            setBackgroundResource(R.drawable.bg_pill)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        root.addView(streakText)
        daysText = TextView(this).apply { textSize = 18f; setTextColor(color(R.color.text)); setPadding(0, dp(4), 0, dp(8)) }
        root.addView(daysText)
        root.addView(TextView(this).apply {
            text = tr("Dzisiejszy zestaw (ok. 10 minut). Dotknij ćwiczenia, aby je zacząć:", "Today’s set (about 10 minutes). Tap an exercise to start it:")
            textSize = 16f; setTextColor(color(R.color.text_secondary))
        })
        itemsBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(itemsBox)

        reminderCheck = CheckBox(this).apply {
            textSize = 18f
            setPadding(0, dp(16), 0, 0)
            isChecked = Reminder.isOn(this@DailyPlanActivity)
            setOnClickListener {
                if (isChecked) {
                    askNotificationPermission()
                    Reminder.set(this@DailyPlanActivity, true)
                } else Reminder.set(this@DailyPlanActivity, false)
                updateReminderText()
            }
        }
        root.addView(reminderCheck)
        root.addView(Button(this).apply {
            text = tr("Zmień godzinę przypomnienia", "Change reminder time")
            isAllCaps = false
            setOnClickListener {
                TimePickerDialog(this@DailyPlanActivity, { _, h, m ->
                    Reminder.set(this@DailyPlanActivity, true, h, m)
                    reminderCheck.isChecked = true
                    askNotificationPermission()
                    updateReminderText()
                }, Reminder.hour(this@DailyPlanActivity), Reminder.minute(this@DailyPlanActivity), true).show()
            }
        })
        root.addView(Button(this).apply {
            text = getString(R.string.progress_button)
            isAllCaps = false
            textSize = 18f
            setOnClickListener { startActivity(Intent(this@DailyPlanActivity, ProgressActivity::class.java)) }
        })

        setContentView(ScrollView(this).apply { setBackgroundColor(color(R.color.bg)); addView(root) })
        SystemBars.apply(this)
        updateReminderText()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun updateReminderText() {
        reminderCheck.text = tr("Przypominaj codziennie o %d:%02d", "Remind me every day at %d:%02d").format(Reminder.hour(this), Reminder.minute(this))
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 2)
        }
    }

    private fun refresh() {
        val history = SpontaneousHistory.load(this)
        val today = SpontaneousHistory.dayStart(System.currentTimeMillis())
        val todays = history.filter { SpontaneousHistory.dayStart(it.time) == today }

        val streak = SpontaneousHistory.streak(this)
        streakText.text = if (streak > 0) tr("🔥 $streak ${if (streak == 1) "dzień" else "dni"} z rzędu", "🔥 $streak ${if (streak == 1) "day" else "days"} in a row") else tr("Zacznij serię już dziś!", "Start a streak today!")

        // ostatnie 14 dni
        val active = SpontaneousHistory.activeDays(this)
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -13)
        val sb = StringBuilder(tr("Ostatnie 2 tygodnie:  ", "Last 2 weeks:  "))
        repeat(14) {
            sb.append(if (SpontaneousHistory.dayStart(c.timeInMillis) in active) "🟢" else "⚪")
            c.add(Calendar.DAY_OF_YEAR, 1)
        }
        daysText.text = sb

        itemsBox.removeAllViews()
        var doneAll = true
        for (item in items) {
            val n = todays.count { e -> e.task == item.key }
            val done = n >= item.times
            if (!done) doneAll = false
            itemsBox.addView(Button(this).apply {
                text = (if (done) "✅  " else "${item.icon}  ") + item.title +
                    if (item.times > 1) "  (${minOf(n, item.times)}/${item.times})" else ""
                textSize = 19f
                isAllCaps = false
                setTextColor(color(if (done) R.color.good else R.color.text))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(64))
                    .apply { topMargin = dp(6) }
                setOnClickListener { item.launch() }
            })
        }
        if (doneAll) itemsBox.addView(TextView(this).apply {
            text = tr("🎉 Plan na dziś wykonany – brawo!", "🎉 Today’s plan done – well done!")
            textSize = 20f; setTypeface(typeface, Typeface.BOLD); setTextColor(color(R.color.good))
            setPadding(0, dp(10), 0, 0)
        })
    }
}
