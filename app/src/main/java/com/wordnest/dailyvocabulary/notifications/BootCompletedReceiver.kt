package com.wordnest.dailyvocabulary.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.wordnest.dailyvocabulary.WordNestApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** AlarmManager alarms are cleared on reboot, and a clock/timezone change can
 *  make an already-scheduled trigger time wrong — this receiver re-derives
 *  every enabled reminder's next trigger time from scratch in all three
 *  cases (and after an app update, which can behave like a fresh process on
 *  some OEM skins). */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val app = context.applicationContext as WordNestApp
                val settings = app.container.preferencesRepository.settings.first()
                ReminderScheduler.syncAll(context, settings.notifications)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
