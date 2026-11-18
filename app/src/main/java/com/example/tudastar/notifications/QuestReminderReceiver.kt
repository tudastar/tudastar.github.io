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
 * Esti emlékeztető: akkor szól, ha a gyerek aznap még nem tanult, vagy a pajtásnak valamire szüksége van.
 * Újraindítás és app-frissítés után újraütemezi az emlékeztetőt.
 */
class QuestReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val container = (context.applicationContext as TudastarApplication).session.container
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> container.reminderScheduler.applySchedule()
            AndroidQuestReminderScheduler.ACTION_REMIND -> {
                // A pajtás szükségletei is számítanak: ha éhes vagy szomjas, akkor is szól
                container.companionManager.refreshNeeds()
                val pet = container.companionManager.petState.value
                val learned = container.dailyQuest.learnedToday()
                val need = pet.urgentNeed
                if (!learned || need != null) {
                    val title = if (need != null) "🐾 ${pet.name}: ${need.request}" else "🐾 ${pet.name} hiányol téged!"
                    val text = when {
                        !learned && need != null -> "Gondoskodj róla, és tanuljatok ma is együtt egy kártyát!"
                        need != null -> "Nézz rá a pajtásodra, várja, hogy gondoskodj róla!"
                        else -> "Ma még nem tanultatok. Egy kártya és egy kvíz, és teljesül a napi küldetés!"
                    }
                    showReminder(context, title, text)
                }
            }
        }
    }

    private fun showReminder(context: Context, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        AndroidQuestReminderScheduler(context).ensureChannel()
        val openApp = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, AndroidQuestReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_quest)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(1, notification)
    }
}
