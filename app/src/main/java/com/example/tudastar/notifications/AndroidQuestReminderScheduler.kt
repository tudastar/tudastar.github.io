package com.example.tudastar.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

/**
 * Napi tanulási emlékeztető ütemezése (AlarmManager, pontatlan napi ismétlés: nem kell külön engedély).
 * Alapból ki van kapcsolva; a szülő a Szülői sarokban kapcsolja be.
 */
class AndroidQuestReminderScheduler(private val context: Context) : QuestReminderScheduler {

    companion object {
        const val CHANNEL_ID = "daily_quest"
        const val ACTION_REMIND = "com.example.tudastar.action.DAILY_REMINDER"
        private const val REQUEST_CODE = 4201
    }

    private val prefs = context.getSharedPreferences("tudastar_reminder", Context.MODE_PRIVATE)

    override val isSupported = true

    override var isEnabled: Boolean
        get() = prefs.getBoolean("enabled", false)
        set(value) {
            prefs.edit().putBoolean("enabled", value).apply()
            applySchedule()
        }

    /** Az emlékeztető órája (0–23). */
    override var hourOfDay: Int
        get() = prefs.getInt("hour", 17)
        set(value) {
            prefs.edit().putInt("hour", value.coerceIn(0, 23)).apply()
            applySchedule()
        }

    private fun pendingIntent(): PendingIntent {
        val intent = Intent(context, QuestReminderReceiver::class.java).setAction(ACTION_REMIND)
        return PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** A beállítások szerint ütemez vagy töröl. Indításkor és újraindítás után is meghívódik. */
    override fun applySchedule() {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.cancel(pendingIntent())
        if (!isEnabled) return

        val first = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP, first.timeInMillis, AlarmManager.INTERVAL_DAY, pendingIntent()
        )
    }

    override fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Napi küldetés", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Esti emlékeztető, ha aznap még nem volt tanulás"
            }
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }
}
