package com.wordnest.dailyvocabulary.data.repository

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import com.wordnest.dailyvocabulary.data.local.dao.TranslationDao
import com.wordnest.dailyvocabulary.data.local.entity.TranslationEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

enum class LanguagePackState { NOT_NEEDED, MISSING, DOWNLOADING, READY, FAILED }

/**
 * English to Tamil / Telugu / Hindi translation for the words that have no hand-written
 * translation (the WordNet pool) and for quiz explanations.
 *
 * Uses Google ML Kit on-device translation: each language pack (about 30 MB) downloads once, then
 * every translation runs on the phone, works offline and is cached in the translations table.
 * Machine translation of a dictionary definition is usually understandable but not always
 * natural, which is why the screens label it "Auto-translated".
 */
class TranslationRepository(private val dao: TranslationDao) {

    private val translators = ConcurrentHashMap<String, Translator>()
    private val _states = MutableStateFlow<Map<String, LanguagePackState>>(emptyMap())
    val states: StateFlow<Map<String, LanguagePackState>> = _states.asStateFlow()

    private fun mlKitCode(lang: String): String? =
        if (lang in SUPPORTED) TranslateLanguage.fromLanguageTag(lang) else null

    private companion object {
        val SUPPORTED = setOf("ta", "te", "hi")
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

    /** Cached or freshly translated [text], or null when the language pack is not on the phone yet. */
    suspend fun translate(text: String, lang: String): String? {
        if (text.isBlank()) return null
        if (mlKitCode(lang) == null) return text
        dao.get(text, lang)?.let { return it }
        if (_states.value[lang] != LanguagePackState.READY && refreshState(lang) != LanguagePackState.READY) return null
        val out = runCatching { translator(lang)?.translate(text)?.await() }.getOrNull() ?: return null
        dao.insert(TranslationEntity(text, lang, out))
        return out
    }
}
