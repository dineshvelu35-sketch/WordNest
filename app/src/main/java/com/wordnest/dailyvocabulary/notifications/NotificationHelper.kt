package com.wordnest.dailyvocabulary.notifications

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.wordnest.dailyvocabulary.MainActivity
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.WordNestApp
import kotlinx.coroutines.flow.first

/** Builds and shows the one notification for a fired [ReminderType], pulling
 *  real numbers (today's Word of the Day, words due, current streak) out of
 *  the repositories rather than using static copy — section 1's rule against
 *  fabricated-looking content applies to notification text too. */
object NotificationHelper {

    suspend fun show(context: Context, type: ReminderType) {
        val app = context.applicationContext as WordNestApp
        val container = app.container

        var openWordId: Int? = null
        val (title, body) = when (type) {
            ReminderType.MORNING -> {
                val word = container.dailyContentRepository.today().wordOfDay ?: return
                openWordId = word.id
                // The meaning itself is the most useful line, so the notification teaches even unopened.
                context.getString(R.string.notif_morning_title, word.word) to word.meaningEnglish
            }
            ReminderType.EVENING -> {
                val due = container.progressRepository.countDue()
                if (due <= 0) return // nothing to revise: no "0 words are waiting" nudge
                context.getString(R.string.notif_evening_title) to
                    context.getString(R.string.notif_evening_body, due)
            }
            ReminderType.QUIZ ->
                context.getString(R.string.notif_quiz_title) to context.getString(R.string.notif_quiz_body)
            ReminderType.STREAK -> {
                val todayIso = java.time.LocalDate.now().toString()
                val doneToday = container.gamificationRepository.observeAllActivity().first()
                    .any { it.dateIso == todayIso && (it.wordsLearned > 0 || it.wordsReviewed > 0) }
                val streak = container.gamificationRepository.currentAndLongestStreak().current
                // Only remind someone who has a streak to keep and has not studied yet today.
                if (doneToday || streak <= 0) return
                context.getString(R.string.notif_streak_title, streak) to
                    context.getString(R.string.notif_streak_body)
            }
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            type.requestCode,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                openWordId?.let { putExtra(MainActivity.EXTRA_OPEN_WORD_ID, it) }
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, type.channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        val notificationManager = NotificationManagerCompat.from(context)
        if (notificationManager.areNotificationsEnabled()) {
            // POST_NOTIFICATIONS is declared in the manifest and requested at
            // first run (section 5); if the user later revokes it this check
            // (and the try/catch below, which SecurityException would
            // otherwise surface from notify() on some OEM builds) keeps a
            // revoked permission from ever crashing a background alarm.
            try {
                notificationManager.notify(type.requestCode, notification)
            } catch (_: SecurityException) {
                // Permission revoked between the check and the call — ignore.
            }
        }
    }
}
