package com.wordnest.dailyvocabulary.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.wordnest.dailyvocabulary.data.prefs.NotificationSettings
import java.util.Calendar

private const val EXTRA_REMINDER_TYPE = "reminder_type"

/**
 * Schedules/cancels the four daily local-notification alarms (section 5).
 * Uses exact alarms when the platform currently allows them for this app,
 * and silently falls back to inexact delivery otherwise — Android 12+ lets
 * the user revoke the "Alarms & reminders" permission at any time, and a
 * missed reminder is a much smaller problem than a crash, so this never
 * throws for a revoked permission. [R.string.notif_exact_unavailable] is the
 * string Settings can show if it wants to surface that trade-off; this class
 * itself does not show UI.
 */
object ReminderScheduler {

    fun extractReminderType(intent: Intent): ReminderType? =
        intent.getStringExtra(EXTRA_REMINDER_TYPE)?.let { name ->
            ReminderType.entries.find { it.name == name }
        }

    /** Re-reads every reminder's enabled flag and (re)schedules or cancels
     *  it accordingly. Called from settings (when a toggle changes), from
     *  [BootCompletedReceiver], and by [ReminderAlarmReceiver] itself after
     *  each firing (exact alarms are one-shot, so a daily reminder has to
     *  re-arm its own next occurrence). */
    fun syncAll(context: Context, settings: NotificationSettings) {
        for (type in ReminderType.entries) {
            if (ReminderType.isEnabled(type, settings)) {
                val (hour, minute) = ReminderType.hourAndMinute(type, settings)
                schedule(context, type, hour, minute)
            } else {
                cancel(context, type)
            }
        }
    }

    fun schedule(context: Context, type: ReminderType, hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerAtMillis = nextOccurrence(hour, minute)
        val pendingIntent = pendingIntentFor(context, type)

        val canUseExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canUseExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    fun cancel(context: Context, type: ReminderType) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.cancel(pendingIntentFor(context, type))
    }

    private fun pendingIntentFor(context: Context, type: ReminderType): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_TYPE, type.name)
        }
        return PendingIntent.getBroadcast(
            context,
            type.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun nextOccurrence(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis
    }
}
