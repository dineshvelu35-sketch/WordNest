package com.wordnest.dailyvocabulary.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.wordnest.dailyvocabulary.WordNestApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Fires once for whichever [ReminderType] its PendingIntent extra names,
 *  shows that reminder's notification, then re-arms itself for the same
 *  time tomorrow (see [ReminderScheduler] for why exact alarms need this). */
class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val type = ReminderScheduler.extractReminderType(intent) ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.Default).launch {
            try {
                val app = context.applicationContext as WordNestApp
                val settings = app.container.preferencesRepository.settings.first()

                if (ReminderType.isEnabled(type, settings.notifications)) {
                    NotificationHelper.show(context, type)
                    val (hour, minute) = ReminderType.hourAndMinute(type, settings.notifications)
                    ReminderScheduler.schedule(context, type, hour, minute)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
