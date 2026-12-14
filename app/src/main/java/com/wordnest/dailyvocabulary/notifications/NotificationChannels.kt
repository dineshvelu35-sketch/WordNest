package com.wordnest.dailyvocabulary.notifications

import android.content.Context
import com.wordnest.dailyvocabulary.R

/**
 * The four reminder channels from section 5 of the master spec (morning,
 * evening, quiz, streak). Defined as plain data here — not
 * android.app.NotificationChannel itself — so this file has no minSdk-26
 * dependency and can be read/tested on any API level; WordNestApp only
 * turns these into real channels on API 26+, where channels exist at all.
 */
object NotificationChannels {
    const val MORNING_ID = "morning_vocabulary"
    const val EVENING_ID = "evening_revision"
    const val QUIZ_ID = "daily_quiz"
    const val STREAK_ID = "streak_reminder"

    data class Definition(val id: String, val name: String, val description: String)

    fun definitions(context: Context): List<Definition> = listOf(
        Definition(
            MORNING_ID,
            context.getString(R.string.notif_channel_morning_name),
            context.getString(R.string.notif_channel_morning_desc)
        ),
        Definition(
            EVENING_ID,
            context.getString(R.string.notif_channel_evening_name),
            context.getString(R.string.notif_channel_evening_desc)
        ),
        Definition(
            QUIZ_ID,
            context.getString(R.string.notif_channel_quiz_name),
            context.getString(R.string.notif_channel_quiz_desc)
        ),
        Definition(
            STREAK_ID,
            context.getString(R.string.notif_channel_streak_name),
            context.getString(R.string.notif_channel_streak_desc)
        )
    )
}
