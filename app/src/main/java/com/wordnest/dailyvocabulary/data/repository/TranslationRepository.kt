package com.wordnest.dailyvocabulary.data.repository

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import android.content.Context
import android.util.Log
import com.wordnest.dailyvocabulary.data.local.dao.TranslationDao
import com.wordnest.dailyvocabulary.data.local.entity.TranslationEntity
import com.wordnest.dailyvocabulary.data.seed.SeedAssets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

enum class LanguagePackState { NOT_NEEDED, MISSING, DOWNLOADING, READY, FAILED }

/**
 * English to Tamil / Telugu / Hindi translation for the words that have no hand-written
 * translation (the WordNet pool, idioms, phrasal verbs) and for quiz explanations.
 *
 * Every meaning and example that ships with the app is translated ahead of time (IndicTrans2,
 * see tools/translate) and bundled in assets/translations/<lang>.tsv.gz. The file for the
 * learner's language is copied into the translations table on first use, so translations work
 * offline from the first launch with no download.
 *
 * Google ML Kit on-device translation stays as an optional extra, only for text the app does not
 * ship (words the learner adds): its language pack (about 30 MB) downloads only when asked.
 * Machine translation is usually understandable but not always natural, which is why the
 * screens label it "Auto-translated".
 */
class TranslationRepository(private val dao: TranslationDao, private val context: Context) {

    private val bundleLoads = ConcurrentHashMap<String, Deferred<Unit>>()
    private val bundleScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Copies the bundled translations for [lang] into the database once per bundle version.
     * Safe to call often; callers wait for the copy that is in progress.
     */
    suspend fun ensureBundled(lang: String) {
        if (lang !in SUPPORTED) return
        bundleLoads.getOrPut(lang) {
            bundleScope.async {
                val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                val key = "bundle_version_$lang"
                if (prefs.getInt(key, 0) == BUNDLE_VERSION && dao.count(lang) > 0) {
                    Log.i("WordNest", "translations $lang rows=${dao.count(lang)} (already loaded)")
                    return@async
                }
                val loaded = runCatching {
                    SeedAssets.reader(context, "translations/$lang.tsv.gz").use { reader ->
                        reader.readLine() // header
                        val batch = ArrayList<TranslationEntity>(2000)
                        while (true) {
                            val line = reader.readLine() ?: break
                            val tab = line.indexOf('\t')
                            if (tab <= 0 || tab == line.lastIndex) continue
                            batch += TranslationEntity(line.substring(0, tab), lang, line.substring(tab + 1))
                            if (batch.size >= 2000) {
                                dao.insertAll(ArrayList(batch))
                                batch.clear()
                            }
                        }
                        if (batch.isNotEmpty()) dao.insertAll(batch)
                    }
                }.isSuccess
                if (loaded) prefs.edit().putInt(key, BUNDLE_VERSION).apply()
                Log.i("WordNest", "translations $lang rows=${dao.count(lang)} bundled=$loaded")
            }
        }.await()
    }

    private val translators = ConcurrentHashMap<String, Translator>()
    private val _states = MutableStateFlow<Map<String, LanguagePackState>>(emptyMap())
    val states: StateFlow<Map<String, LanguagePackState>> = _states.asStateFlow()

    private fun mlKitCode(lang: String): String? =
        if (lang in SUPPORTED) TranslateLanguage.fromLanguageTag(lang) else null

    private companion object {
        val SUPPORTED = setOf("ta", "te", "hi")
        const val PREFS = "wordnest_translations"

        /** Bump when assets/translations changes so installed apps copy it again. */
        const val BUNDLE_VERSION = 1
    }

    private fun translator(lang: String): Translator? {
        val code = mlKitCode(lang) ?: return null
        return translators.getOrPut(lang) {
            Translation.getClient(
                TranslatorOptions.Builder()
                    .setSourceLanguage(TranslateLanguage.ENGLISH)
                    .setTargetLanguage(code)
                    .build()
            )
        }
    }

    private fun setState(lang: String, state: LanguagePackState) {
        _states.value = _states.value + (lang to state)
    }

    suspend fun refreshState(lang: String): LanguagePackState {
        val code = mlKitCode(lang) ?: return LanguagePackState.NOT_NEEDED.also { setState(lang, it) }
        if (_states.value[lang] == LanguagePackState.DOWNLOADING) return LanguagePackState.DOWNLOADING
        val ready = runCatching {
            RemoteModelManager.getInstance().isModelDownloaded(TranslateRemoteModel.Builder(code).build()).await()
        }.getOrDefault(false)
        val state = if (ready) LanguagePackState.READY else LanguagePackState.MISSING
        setState(lang, state)
        return state
    }

    /** Downloads the language pack if needed (any network; the user picked this language). */
    suspend fun ensurePack(lang: String): Boolean {
        val t = translator(lang) ?: return true
        if (refreshState(lang) == LanguagePackState.READY) return true
        setState(lang, LanguagePackState.DOWNLOADING)
        val ok = runCatching { t.downloadModelIfNeeded(DownloadConditions.Builder().build()).await() }.isSuccess
        setState(lang, if (ok) LanguagePackState.READY else LanguagePackState.FAILED)
        return ok
    }

    /** Bundled, cached or freshly translated [text], or null when it is not bundled and the
     *  optional language pack is not on the phone. */
    suspend fun translate(text: String, lang: String): String? {
        if (text.isBlank()) return null
        if (mlKitCode(lang) == null) return text
        ensureBundled(lang)
        dao.get(text, lang)?.let { return it }
        if (_states.value[lang] != LanguagePackState.READY && refreshState(lang) != LanguagePackState.READY) return null
        val out = runCatching { translator(lang)?.translate(text)?.await() }.getOrNull() ?: return null
        dao.insert(TranslationEntity(text, lang, out))
        return out
    }
}
