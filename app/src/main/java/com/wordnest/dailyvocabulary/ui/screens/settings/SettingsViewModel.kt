package com.wordnest.dailyvocabulary.ui.screens.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.data.local.dao.BookmarkDao
import com.wordnest.dailyvocabulary.data.local.dao.CustomWordDao
import com.wordnest.dailyvocabulary.data.local.entity.CustomWordEntity
import com.wordnest.dailyvocabulary.data.prefs.DailyGoal
import com.wordnest.dailyvocabulary.data.prefs.EnglishLevel
import com.wordnest.dailyvocabulary.data.prefs.ThemeMode
import com.wordnest.dailyvocabulary.data.prefs.UserPreferencesRepository
import com.wordnest.dailyvocabulary.data.prefs.UserSettings
import com.wordnest.dailyvocabulary.data.repository.GamificationRepository
import com.wordnest.dailyvocabulary.data.repository.ProgressRepository
import com.wordnest.dailyvocabulary.notifications.ReminderScheduler
import com.wordnest.dailyvocabulary.notifications.ReminderType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class SettingsViewModel(
    private val appContext: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val progressRepository: ProgressRepository,
    private val gamificationRepository: GamificationRepository,
    private val customWordDao: CustomWordDao,
    private val bookmarkDao: BookmarkDao
) : ViewModel() {

    val settings: StateFlow<UserSettings> = preferencesRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    fun setLanguage(code: String) = runInScope { preferencesRepository.setLanguageCode(code) }
    fun setEnglishLevel(level: EnglishLevel) = runInScope { preferencesRepository.setEnglishLevel(level) }
    fun setDailyGoal(goal: DailyGoal) = runInScope { preferencesRepository.setDailyGoal(goal) }
    fun setThemeMode(mode: ThemeMode) = runInScope { preferencesRepository.setThemeMode(mode) }
    fun setReducedAnimations(reduced: Boolean) = runInScope { preferencesRepository.setReducedAnimations(reduced) }
    fun setFontScale(scale: Float) = runInScope { preferencesRepository.setFontScale(scale) }

    fun setMorningReminder(enabled: Boolean, hour: Int = 7, minute: Int = 0) = runInScope {
        preferencesRepository.setMorningReminder(enabled, hour, minute)
        resyncReminders()
    }

    fun setEveningReminder(enabled: Boolean, hour: Int = 20, minute: Int = 0) = runInScope {
        preferencesRepository.setEveningReminder(enabled, hour, minute)
        resyncReminders()
    }

    fun setQuizReminderEnabled(enabled: Boolean) = runInScope {
        preferencesRepository.setQuizReminderEnabled(enabled)
        resyncReminders()
    }

    fun setStreakReminderEnabled(enabled: Boolean) = runInScope {
        preferencesRepository.setStreakReminderEnabled(enabled)
        resyncReminders()
    }

    /** New time for one reminder. Picking a time also turns that reminder on. */
    fun setReminderTime(type: ReminderType, hour: Int, minute: Int) = runInScope {
        when (type) {
            ReminderType.MORNING -> preferencesRepository.setMorningReminder(true, hour, minute)
            ReminderType.EVENING -> preferencesRepository.setEveningReminder(true, hour, minute)
            ReminderType.QUIZ -> {
                preferencesRepository.setQuizReminderTime(hour, minute)
                preferencesRepository.setQuizReminderEnabled(true)
            }
            ReminderType.STREAK -> {
                preferencesRepository.setStreakReminderTime(hour, minute)
                preferencesRepository.setStreakReminderEnabled(true)
            }
        }
        resyncReminders()
    }

    private suspend fun resyncReminders() {
        ReminderScheduler.syncAll(appContext, preferencesRepository.settings.first().notifications)
    }

    /** Clears mastery/XP/streak/quiz state. Deliberately does not touch
     *  bookmarks, custom words or the mistake book — see both repositories'
     *  reset methods for why. */
    fun resetProgress() = runInScope {
        progressRepository.clearAllProgress()
        gamificationRepository.resetAllGamificationData()
    }

    /**
     * A deliberately-scoped backup (section 17): settings, custom words and
     * bookmarks — the data a user would actually mind losing if they switch
     * phones. Mastery/XP/streak state is *not* included: section 17 frames
     * backup around "your words," and re-deriving mastery state from a
     * restored word list would silently fabricate a learning history that
     * never happened, which section 1's anti-fabrication rule rules out.
     */
    suspend fun buildBackupJson(): String {
        val settingsSnapshot = preferencesRepository.settings.first()
        val customWords = customWordDao.observeAll().first()
        val bookmarks = bookmarkDao.getAllOnce()

        val root = JSONObject()
        root.put("formatVersion", 1)
        root.put("languageCode", settingsSnapshot.languageCode)
        root.put("englishLevel", settingsSnapshot.englishLevel.name)
        root.put("dailyGoalWords", settingsSnapshot.dailyGoal.wordsPerDay)
        root.put("themeMode", settingsSnapshot.themeMode.name)

        val customArray = JSONArray()
        customWords.forEach { word ->
            customArray.put(
                JSONObject().apply {
                    put("word", word.word)
                    put("meaningEnglish", word.meaningEnglish)
                    put("meaningRegional", word.meaningRegional ?: JSONObject.NULL)
                    put("note", word.note ?: JSONObject.NULL)
                }
            )
        }
        root.put("customWords", customArray)

        // Bookmarks reference seed-dataset word ids directly (section 17);
        // restoring onto a different seed dataset version could point at the
        // wrong word, which is an acceptable, documented limitation for a
        // starter dataset that isn't expected to be reordered between builds.
        val bookmarkArray = JSONArray()
        bookmarks.forEach { bookmark ->
            bookmarkArray.put(
                JSONObject().apply {
                    put("wordId", bookmark.wordId)
                    put("isFavourite", bookmark.isFavourite)
                    put("note", bookmark.note ?: JSONObject.NULL)
                }
            )
        }
        root.put("bookmarks", bookmarkArray)
        return root.toString(2)
    }

    /** @return true if the backup was readable and applied. */
    suspend fun restoreFromBackupJson(json: String): Boolean {
        return try {
            val root = JSONObject(json)
            preferencesRepository.setLanguageCode(root.optString("languageCode", "en"))
            root.optString("englishLevel", null)?.let {
                preferencesRepository.setEnglishLevel(EnglishLevel.valueOf(it))
            }
            val goalWords = root.optInt("dailyGoalWords", DailyGoal.RECOMMENDED.wordsPerDay)
            DailyGoal.entries.find { it.wordsPerDay == goalWords }?.let { preferencesRepository.setDailyGoal(it) }
            root.optString("themeMode", null)?.let {
                preferencesRepository.setThemeMode(ThemeMode.valueOf(it))
            }

            val customArray = root.optJSONArray("customWords")
            if (customArray != null) {
                for (i in 0 until customArray.length()) {
                    val entry = customArray.getJSONObject(i)
                    customWordDao.insert(
                        CustomWordEntity(
                            word = entry.getString("word"),
                            meaningEnglish = entry.getString("meaningEnglish"),
                            meaningRegional = entry.optString("meaningRegional", null),
                            note = entry.optString("note", null),
                            createdAt = System.currentTimeMillis()
                        )
                    )
                }
            }

            val bookmarkArray = root.optJSONArray("bookmarks")
            if (bookmarkArray != null) {
                for (i in 0 until bookmarkArray.length()) {
                    val entry = bookmarkArray.getJSONObject(i)
                    bookmarkDao.upsert(
                        com.wordnest.dailyvocabulary.data.local.entity.BookmarkEntity(
                            wordId = entry.getInt("wordId"),
                            note = entry.optString("note", null),
                            isFavourite = entry.optBoolean("isFavourite", false),
                            addedAt = System.currentTimeMillis()
                        )
                    )
                }
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun runInScope(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
