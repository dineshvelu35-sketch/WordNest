package com.wordnest.dailyvocabulary.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.wordnest.dailyvocabulary.di.AppContainer

/**
 * Manual ViewModel factory (no Hilt/Dagger — see di/AppContainer.kt for why).
 * Every screen ViewModel gets one branch here. It's a long `when`, not
 * clever — on purpose: a reflective or auto-registering factory would be
 * fewer lines but impossible to verify by reading in an environment where
 * this project can't actually be compiled to catch a wiring mistake.
 */
@Suppress("UNCHECKED_CAST")
class AppViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        val vm = createViewModel(modelClass, extras)
            ?: throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
        return vm as T
    }

    private fun createViewModel(modelClass: Class<*>, extras: CreationExtras): ViewModel? {
        return when (modelClass) {
            com.wordnest.dailyvocabulary.ui.screens.onboarding.OnboardingViewModel::class.java ->
                com.wordnest.dailyvocabulary.ui.screens.onboarding.OnboardingViewModel(container.preferencesRepository)

            com.wordnest.dailyvocabulary.ui.screens.home.HomeViewModel::class.java ->
                com.wordnest.dailyvocabulary.ui.screens.home.HomeViewModel(
                    container.vocabularyRepository, container.progressRepository,
                    container.gamificationRepository, container.preferencesRepository
                )

            else -> null
        }
    }
}
