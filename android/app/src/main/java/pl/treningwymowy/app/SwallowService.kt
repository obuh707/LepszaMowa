package pl.treningwymowy.app

import android.Manifest
import android.app.Activity
import androidx.appcompat.app.AlertDialog
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView

/**
 * Przypomnienia o przełykaniu śliny: delikatna wibracja co kilka minut przez wybrany czas.
 * Działa w tle (usługa pierwszoplanowa z powiadomieniem „Zatrzymaj”), także przy wygaszonym ekranie.
 */
class SwallowService : Service() {

    companion object {
        const val EXTRA_INTERVAL_MIN = "interval"
        const val EXTRA_DURATION_MIN = "duration"
        const val EXTRA_SOUND = "sound"
        private const val ACTION_STOP = "pl.treningwymowy.app.SWALLOW_STOP"
        private const val CHANNEL = "swallow"
        private const val NOTIF_ID = 4711
        @Volatile var running = false
            private set

        fun start(ctx: Context, intervalMin: Int, durationMin: Int, sound: Boolean) {
            val i = Intent(ctx, SwallowService::class.java)
                .putExtra(EXTRA_INTERVAL_MIN, intervalMin).putExtra(EXTRA_DURATION_MIN, durationMin).putExtra(EXTRA_SOUND, sound)
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i) else ctx.startService(i)
        }

        fun stop(ctx: Context) { ctx.stopService(Intent(ctx, SwallowService::class.java)) }

        /** Okno ustawień: co ile minut, jak długo, z dźwiękiem czy bez. */
        fun showDialog(a: Activity) {
            val prefs = a.getSharedPreferences("swallow", Context.MODE_PRIVATE)
            val dp = a.resources.displayMetrics.density
            val box = LinearLayout(a).apply {
                orientation = LinearLayout.VERTICAL
                setPadding((20 * dp).toInt(), (8 * dp).toInt(), (20 * dp).toInt(), 0)
            }
            fun label(t: String) = TextView(a).apply { text = t; textSize = 17f; setPadding(0, (12 * dp).toInt(), 0, (4 * dp).toInt()) }
            fun group(values: List<Int>, unit: String, selected: Int): RadioGroup = RadioGroup(a).apply {
                orientation = RadioGroup.HORIZONTAL
                values.forEach { v ->
                    addView(RadioButton(a).apply {
                        id = 1000 + v; text = "$v $unit"; textSize = 16f
                        isChecked = v == selected
                    })
                }
            }
            box.addView(TextView(a).apply {
                text = tr("Telefon delikatnie zawibruje co kilka minut – to sygnał, żeby przełknąć ślinę. " +
                    "Przydaje się przy czytaniu, oglądaniu telewizji czy pracy przy stole.",
                    "The phone will vibrate gently every few minutes – a signal to swallow your saliva. " +
                    "Useful while reading, watching TV or working at a table.")
                textSize = 15f
            })
            box.addView(label(tr("Co ile minut:", "How often (minutes):")))
            val gInt = group(listOf(1, 2, 3, 5), "min", prefs.getInt("interval", 2))
            box.addView(gInt)
            box.addView(label(tr("Jak długo:", "For how long:")))
            val gDur = group(listOf(15, 30, 60, 120), "min", prefs.getInt("duration", 30))
            box.addView(gDur)
            val sound = CheckBox(a).apply { text = tr("Także cichy dźwięk", "Also a quiet sound"); textSize = 16f; isChecked = prefs.getBoolean("sound", false) }
            box.addView(sound)
            val b = AlertDialog.Builder(a)
                .setTitle(tr("💧 Przypomnienie o przełykaniu", "💧 Swallowing reminder"))
                .setView(box)
                .setPositiveButton(if (running) tr("Uruchom od nowa", "Restart") else "Start") { _, _ ->
                    val iv = (gInt.checkedRadioButtonId - 1000).takeIf { it > 0 } ?: 2
                    val du = (gDur.checkedRadioButtonId - 1000).takeIf { it > 0 } ?: 30
                    prefs.edit().putInt("interval", iv).putInt("duration", du).putBoolean("sound", sound.isChecked).apply()
                    if (Build.VERSION.SDK_INT >= 33 &&
                        a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        androidx.core.app.ActivityCompat.requestPermissions(a, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 7)
                    }
                    start(a, iv, du, sound.isChecked)
                }
                .setNegativeButton(tr("Anuluj", "Cancel"), null)
            if (running) b.setNeutralButton(tr("Zatrzymaj", "Stop")) { _, _ -> stop(a) }
            b.show()
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var wake: PowerManager.WakeLock? = null
    private var intervalMs = 120_000L
    private var endAt = 0L
    private var count = 0
    private var sound = false
    private var tone: ToneGenerator? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { stopSelf(); return START_NOT_STICKY }
        val iv = intent?.getIntExtra(EXTRA_INTERVAL_MIN, 2) ?: 2
        val du = intent?.getIntExtra(EXTRA_DURATION_MIN, 30) ?: 30
        sound = intent?.getBooleanExtra(EXTRA_SOUND, false) ?: false
        intervalMs = iv * 60_000L
        endAt = System.currentTimeMillis() + du * 60_000L
        count = 0
        createChannel()
        val n = notification(tr("Co $iv min przez $du min", "Every $iv min for $du min"))
        if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(NOTIF_ID, n)
        running = true
        wake?.let { if (it.isHeld) it.release() }
        wake = (getSystemService(POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "TreningWymowy:swallow").apply { acquire(du * 60_000L + 10_000L) }
        if (sound && tone == null) tone = runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 35) }.getOrNull()
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed(::remind, intervalMs)
        return START_NOT_STICKY
    }

    private fun remind() {
        if (System.currentTimeMillis() >= endAt) { stopSelf(); return }
        count++
        runCatching {
            val v: Vibrator? = if (Build.VERSION.SDK_INT >= 31) getSystemService(VibratorManager::class.java)?.defaultVibrator
                else @Suppress("DEPRECATION") getSystemService(VIBRATOR_SERVICE) as? Vibrator
            v?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 160, 140, 160), intArrayOf(0, 150, 0, 150), -1))
        }
        if (sound) runCatching { tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 120) }
        val left = ((endAt - System.currentTimeMillis()) / 60_000).coerceAtLeast(0)
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
            .notify(NOTIF_ID, notification(tr("Przypomnienie nr $count • zostało ok. $left min", "Reminder no. $count • about $left min left")))
        handler.postDelayed(::remind, intervalMs)
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CHANNEL, tr("Przypomnienia o przełykaniu", "Swallowing reminders"), NotificationManager.IMPORTANCE_LOW))
    }

    private fun notification(text: String): Notification {
        val stop = PendingIntent.getService(this, 1, Intent(this, SwallowService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val open = PendingIntent.getActivity(this, 2, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        return androidx.core.app.NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(tr("💧 Przełykanie – przypomnienia włączone", "💧 Swallowing – reminders on"))
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(open)
            .addAction(0, tr("Zatrzymaj", "Stop"), stop)
            .build()
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacksAndMessages(null)
        wake?.let { if (it.isHeld) it.release() }
        tone?.release()
        super.onDestroy()
    }
}
