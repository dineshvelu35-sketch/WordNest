package com.wordnest.dailyvocabulary.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "wordnest_settings")

enum class ThemeMode { LIGHT, DARK, SYSTEM }


/** The four goals from section 3 of the spec. */
enum class DailyGoal(val wordsPerDay: Int) {
    CASUAL(1), REGULAR(3), RECOMMENDED(5), INTENSIVE(10)
}

data class NotificationSettings(
    val morningEnabled: Boolean = true,
    val morningHour: Int = 7,
    val morningMinute: Int = 0,
    val eveningEnabled: Boolean = false,
    val eveningHour: Int = 20,
    val eveningMinute: Int = 0,
    val quizReminderEnabled: Boolean = false,
    val quizHour: Int = 12,
    val quizMinute: Int = 30,
    val streakReminderEnabled: Boolean = false,
    val streakHour: Int = 21,
    val streakMinute: Int = 0
)

data class UserSettings(
    val onboardingComplete: Boolean = false,
    val languageCode: String = "en",
    val englishLevel: EnglishLevel = EnglishLevel.BEGINNER,
    val dailyGoal: DailyGoal = DailyGoal.RECOMMENDED,
    val themeMode: ThemeMode = ThemeMode.LIGHT, // Light is the default per section 21.
    val reducedAnimations: Boolean = false,
    val fontScale: Float = 1.0f,
    val notifications: NotificationSettings = NotificationSettings()
)

/**
 * Settings live in Jetpack DataStore rather than Room: they are a handful of
 * small, frequently-read values with no relational structure, which is
 * exactly what DataStore (not SharedPreferences, per section 23) is for.
 */
class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val ENGLISH_LEVEL = stringPreferencesKey("english_level")
        val DAILY_GOAL = intPreferencesKey("daily_goal_words")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REDUCED_ANIMATIONS = booleanPreferencesKey("reduced_animations")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val MORNING_ENABLED = booleanPreferencesKey("morning_enabled")
        val MORNING_HOUR = intPreferencesKey("morning_hour")
        val MORNING_MINUTE = intPreferencesKey("morning_minute")
        val EVENING_ENABLED = booleanPreferencesKey("evening_enabled")
        val EVENING_HOUR = intPreferencesKey("evening_hour")
        val EVENING_MINUTE = intPreferencesKey("evening_minute")
        val QUIZ_REMINDER_ENABLED = booleanPreferencesKey("quiz_reminder_enabled")
        val STREAK_REMINDER_ENABLED = booleanPreferencesKey("streak_reminder_enabled")
        val QUIZ_HOUR = intPreferencesKey("quiz_hour")
        val QUIZ_MINUTE = intPreferencesKey("quiz_minute")
        val STREAK_HOUR = intPreferencesKey("streak_hour")
        val STREAK_MINUTE = intPreferencesKey("streak_minute")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            onboardingComplete = prefs[Keys.ONBOARDING_COMPLETE] ?: false,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
            englishLevel = prefs[Keys.ENGLISH_LEVEL]?.let(EnglishLevel::valueOf) ?: EnglishLevel.BEGINNER,
            dailyGoal = prefs[Keys.DAILY_GOAL]?.let { words ->
                DailyGoal.entries.find { it.wordsPerDay == words }
            } ?: DailyGoal.RECOMMENDED,
            themeMode = prefs[Keys.THEME_MODE]?.let(ThemeMode::valueOf) ?: ThemeMode.LIGHT,
            reducedAnimations = prefs[Keys.REDUCED_ANIMATIONS] ?: false,
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            notifications = NotificationSettings(
                morningEnabled = prefs[Keys.MORNING_ENABLED] ?: true,
                morningHour = prefs[Keys.MORNING_HOUR] ?: 7,
                morningMinute = prefs[Keys.MORNING_MINUTE] ?: 0,
                eveningEnabled = prefs[Keys.EVENING_ENABLED] ?: false,
                eveningHour = prefs[Keys.EVENING_HOUR] ?: 20,
                eveningMinute = prefs[Keys.EVENING_MINUTE] ?: 0,
                quizReminderEnabled = prefs[Keys.QUIZ_REMINDER_ENABLED] ?: false,
                quizHour = prefs[Keys.QUIZ_HOUR] ?: 12,
                quizMinute = prefs[Keys.QUIZ_MINUTE] ?: 30,
                streakReminderEnabled = prefs[Keys.STREAK_REMINDER_ENABLED] ?: false,
                streakHour = prefs[Keys.STREAK_HOUR] ?: 21,
                streakMinute = prefs[Keys.STREAK_MINUTE] ?: 0
            )
        )
    }

    suspend fun setOnboardingComplete(complete: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETE] = complete }
    }

    suspend fun setLanguageCode(code: String) {
        context.dataStore.edit { it[Keys.LANGUAGE_CODE] = code }
    }

    suspend fun setEnglishLevel(level: EnglishLevel) {
        context.dataStore.edit { it[Keys.ENGLISH_LEVEL] = level.name }
    }

    suspend fun setDailyGoal(goal: DailyGoal) {
        context.dataStore.edit { it[Keys.DAILY_GOAL] = goal.wordsPerDay }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setReducedAnimations(reduced: Boolean) {
        context.dataStore.edit { it[Keys.REDUCED_ANIMATIONS] = reduced }
    }

    suspend fun setFontScale(scale: Float) {
        context.dataStore.edit { it[Keys.FONT_SCALE] = scale }
    }

    suspend fun setMorningReminder(enabled: Boolean, hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.MORNING_ENABLED] = enabled
            it[Keys.MORNING_HOUR] = hour
            it[Keys.MORNING_MINUTE] = minute
        }
    }

    suspend fun setEveningReminder(enabled: Boolean, hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.EVENING_ENABLED] = enabled
            it[Keys.EVENING_HOUR] = hour
            it[Keys.EVENING_MINUTE] = minute
        }
    }

    suspend fun setQuizReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.QUIZ_REMINDER_ENABLED] = enabled }
    }

    suspend fun setStreakReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.STREAK_REMINDER_ENABLED] = enabled }
    }

    suspend fun setQuizReminderTime(hour: Int, minute: Int) {
        context.dataStore.edit { it[Keys.QUIZ_HOUR] = hour; it[Keys.QUIZ_MINUTE] = minute }
    }

    suspend fun setStreakReminderTime(hour: Int, minute: Int) {
        context.dataStore.edit { it[Keys.STREAK_HOUR] = hour; it[Keys.STREAK_MINUTE] = minute }
    }

    suspend fun resetAll() {
        context.dataStore.edit { it.clear() }
    }
}
