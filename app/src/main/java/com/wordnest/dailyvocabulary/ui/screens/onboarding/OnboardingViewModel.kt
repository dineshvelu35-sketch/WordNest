package com.wordnest.dailyvocabulary.ui.screens.onboarding

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.data.prefs.DailyGoal
import com.wordnest.dailyvocabulary.data.prefs.EnglishLevel
import com.wordnest.dailyvocabulary.data.prefs.UserPreferencesRepository
import kotlinx.coroutines.launch

/** The five onboarding steps from section 3 of the master spec. */
enum class OnboardingStep {
    INTRO, LANGUAGE, LEVEL, GOAL, REMINDER_TIME
}

class OnboardingViewModel(
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    var step by mutableStateOf(OnboardingStep.INTRO)
        private set

    var selectedLanguage by mutableStateOf("en")
        private set
    var selectedLevel by mutableStateOf(EnglishLevel.BEGINNER)
        private set
    var selectedGoal by mutableStateOf(DailyGoal.RECOMMENDED)
        private set
    var reminderHour by mutableStateOf(7)
        private set
    var reminderMinute by mutableStateOf(0)
        private set

    var isComplete by mutableStateOf(false)
        private set

    fun selectLanguage(code: String) { selectedLanguage = code }
    fun selectLevel(level: EnglishLevel) { selectedLevel = level }
    fun selectGoal(goal: DailyGoal) { selectedGoal = goal }
    fun selectReminderTime(hour: Int, minute: Int) { reminderHour = hour; reminderMinute = minute }

    fun nextStep() {
        step = when (step) {
            OnboardingStep.INTRO -> OnboardingStep.LANGUAGE
            OnboardingStep.LANGUAGE -> OnboardingStep.LEVEL
            OnboardingStep.LEVEL -> OnboardingStep.GOAL
            OnboardingStep.GOAL -> OnboardingStep.REMINDER_TIME
            OnboardingStep.REMINDER_TIME -> { finish(); OnboardingStep.REMINDER_TIME }
        }
    }

    /** Skip (section 3: "Include a Skip option. Do not require personal information")
     *  still saves whatever defaults/selections are current — it only shortcuts the
     *  remaining questions, it never discards the choices already made. */
    fun skip() = finish()

    private fun finish() {
        viewModelScope.launch {
            preferencesRepository.setLanguageCode(selectedLanguage)
            preferencesRepository.setEnglishLevel(selectedLevel)
            preferencesRepository.setDailyGoal(selectedGoal)
            preferencesRepository.setMorningReminder(enabled = true, hour = reminderHour, minute = reminderMinute)
            preferencesRepository.setOnboardingComplete(true)
            isComplete = true
        }
    }
}
