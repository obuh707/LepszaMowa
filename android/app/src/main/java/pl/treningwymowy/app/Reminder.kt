package pl.treningwymowy.app

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.util.Calendar

/** Codzienne przypomnienie o ćwiczeniach (o wybranej godzinie, bez potrzeby dokładnych alarmów). */
object Reminder {

    private const val PREFS = "reminder"
    private const val CHANNEL = "cwiczenia"
    private const val NOTIF_ID = 1001

    fun isOn(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("on", false)
    fun hour(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("h", 10)
    fun minute(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("m", 0)

    fun set(ctx: Context, on: Boolean, h: Int = hour(ctx), m: Int = minute(ctx)) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("on", on).putInt("h", h).putInt("m", m).apply()
        if (on) schedule(ctx) else cancel(ctx)
    }

    private fun pending(ctx: Context): PendingIntent =
        PendingIntent.getBroadcast(ctx, 0, Intent(ctx, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val c = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour(ctx)); set(Calendar.MINUTE, minute(ctx))
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, c.timeInMillis, AlarmManager.INTERVAL_DAY, pending(ctx))
    }

    fun cancel(ctx: Context) {
        (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending(ctx))
    }

    fun show(ctx: Context) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CHANNEL, ctx.getString(R.string.reminder_channel),
            NotificationManager.IMPORTANCE_DEFAULT))
        val streak = SpontaneousHistory.streak(ctx)
        val text = if (streak > 0) tr("Masz już $streak ${if (streak == 1) "dzień" else "dni"} z rzędu – nie przerywaj serii!", "You're on a $streak-day streak – don't break it!")
            else tr("Kilka minut ćwiczeń głosu i wymowy – zaczynamy?", "A few minutes of voice and pronunciation practice – shall we start?")
        val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, DailyPlanActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(tr("Czas na trening mowy 🗣", "Time for speech practice 🗣"))
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(ctx).notify(NOTIF_ID, n) }   // brak zgody na powiadomienia = cicho
    }
}

class ReminderReceiver : BroadcastReceiver() {
    companion object { const val ACTION = "pl.treningwymowy.app.REMINDER" }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED ->
                if (Reminder.isOn(context)) Reminder.schedule(context)
            ACTION -> {
                // nie przypominaj, jeśli dziś już były ćwiczenia
                val today = SpontaneousHistory.dayStart(System.currentTimeMillis())
                if (today !in SpontaneousHistory.activeDays(context)) Reminder.show(context)
            }
        }
    }
}
