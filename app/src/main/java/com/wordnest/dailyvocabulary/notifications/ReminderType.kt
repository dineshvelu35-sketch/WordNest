package com.wordnest.dailyvocabulary.notifications

import com.wordnest.dailyvocabulary.data.prefs.NotificationSettings

/** One per reminder channel (section 5). [requestCode] must be stable and
 *  unique per type — it's what lets [ReminderScheduler] cancel/replace one
 *  reminder's alarm without touching the others. */
enum class ReminderType(val channelId: String, val requestCode: Int) {
    MORNING(NotificationChannels.MORNING_ID, 1001),
    EVENING(NotificationChannels.EVENING_ID, 1002),
    QUIZ(NotificationChannels.QUIZ_ID, 1003),
    STREAK(NotificationChannels.STREAK_ID, 1004);

    companion object {
        fun isEnabled(type: ReminderType, settings: NotificationSettings): Boolean = when (type) {
            MORNING -> settings.morningEnabled
            EVENING -> settings.eveningEnabled
            QUIZ -> settings.quizReminderEnabled
            STREAK -> settings.streakReminderEnabled
        }

        /** [QUIZ] and [STREAK] don't have their own time-of-day settings in
         *  section 5's simplified model here — they ride on fixed times
         *  (late morning / late evening) rather than adding two more time
         *  pickers to onboarding/settings. */
        fun hourAndMinute(type: ReminderType, settings: NotificationSettings): Pair<Int, Int> = when (type) {
            MORNING -> settings.morningHour to settings.morningMinute
            EVENING -> settings.eveningHour to settings.eveningMinute
            QUIZ -> settings.quizHour to settings.quizMinute
            STREAK -> settings.streakHour to settings.streakMinute
        }
    }
}
