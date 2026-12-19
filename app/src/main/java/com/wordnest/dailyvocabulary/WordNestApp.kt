package com.wordnest.dailyvocabulary

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.wordnest.dailyvocabulary.di.AppContainer
import com.wordnest.dailyvocabulary.notifications.NotificationChannels
import com.wordnest.dailyvocabulary.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class WordNestApp : Application() {

    lateinit var container: AppContainer
        private set

    /** Lives for the whole process — used only for startup work (seeding,
     *  channel creation) that must survive past any single Activity. */
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createNotificationChannels()

        applicationScope.launch {
            container.vocabularyRepository.ensureSeeded(this@WordNestApp)
            val settings = container.preferencesRepository.settings.first()
            ReminderScheduler.syncAll(this@WordNestApp, settings.notifications)
            // The big WordNet pool loads after the curated words, so the app is usable at once.
            // Idioms and phrasal verbs are small and load first, so the first day already has them.
            runCatching { container.vocabularyRepository.ensurePhrasesSeeded(this@WordNestApp) }
            runCatching { container.vocabularyRepository.ensureWordNetSeeded(this@WordNestApp) }
            runCatching { container.vocabularyRepository.retireOldPhrases() }
            runCatching { container.vocabularyRepository.ensureWiktionarySeeded(this@WordNestApp) }
        }
        applicationScope.launch {
            val lang = container.preferencesRepository.settings.first().languageCode
            if (lang != "en") container.translationRepository.ensurePack(lang)
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channels = NotificationChannels.definitions(this).map { def ->
            NotificationChannel(def.id, def.name, NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = def.description
            }
        }
        manager.createNotificationChannels(channels)
    }
}
