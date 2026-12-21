package com.wordnest.dailyvocabulary

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.util.Log
import com.wordnest.dailyvocabulary.di.AppContainer
import com.wordnest.dailyvocabulary.notifications.NotificationChannels
import com.wordnest.dailyvocabulary.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val TAG = "WordNest"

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
            logged("phrases") { container.vocabularyRepository.ensurePhrasesSeeded(this@WordNestApp) }
            logged("wordnet") { container.vocabularyRepository.ensureWordNetSeeded(this@WordNestApp) }
            logged("retire") { container.vocabularyRepository.retireOldPhrases() }
            logged("wiktionary") { container.vocabularyRepository.ensureWiktionarySeeded(this@WordNestApp) }
            runCatching { Log.i(TAG, "seed counts ${container.vocabularyRepository.seedCounts()}") }
        }
        applicationScope.launch {
            val lang = container.preferencesRepository.settings.first().languageCode
            if (lang != "en") logged("translations $lang") { container.translationRepository.ensureBundled(lang) }
        }
    }

    /** Runs one seeding step; a failure is logged (tag WordNest) and the app carries on. */
    private suspend fun logged(step: String, block: suspend () -> Unit) {
        val started = System.currentTimeMillis()
        runCatching { block() }
            .onSuccess { Log.i(TAG, "seed $step done in ${System.currentTimeMillis() - started} ms") }
            .onFailure { Log.e(TAG, "seed $step failed", it) }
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
