package com.example.tudastar.notifications

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.tudastar.MainActivity
import com.example.tudastar.R
import com.example.tudastar.TudastarApplication

/**
 * Esti emlékeztető: csak akkor szól, ha a gyerek aznap még nem tanult.
 * Újraindítás és app-frissítés után újraütemezi az emlékeztetőt.
 */
class QuestReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val container = (context.applicationContext as TudastarApplication).container
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> container.reminderScheduler.applySchedule()
            QuestReminderScheduler.ACTION_REMIND -> {
                if (!container.dailyQuest.learnedToday()) showReminder(context, container.companionManager.petState.value.name)
            }
        }
    }

    private fun showReminder(context: Context, petName: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        QuestReminderScheduler(context).ensureChannel()
        val openApp = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, QuestReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_quest)
            .setContentTitle("🐾 $petName hiányol téged!")
            .setContentText("Ma még nem tanultatok. Egy kártya és egy kvíz, és teljesül a napi küldetés!")
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(1, notification)
    }
}
