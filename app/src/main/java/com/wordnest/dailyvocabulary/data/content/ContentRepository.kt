package com.wordnest.dailyvocabulary.data.content

import android.content.Context
import com.wordnest.dailyvocabulary.domain.games.VisualItem
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

data class RootEntry(
    val pattern: String,
    val origin: String,
    val meaningEn: String,
    val meaningTa: String,
    val meaningTe: String,
    val meaningHi: String,
    val excludes: Set<String>
) {
    /** Human-readable root, e.g. "scrib / script". */
    val display: String get() = pattern.replace("^", "").replace("$", "").replace("|", " / ")

    fun meaningFor(languageCode: String): String = when (languageCode) {
        "ta" -> meaningTa
        "te" -> meaningTe
        "hi" -> meaningHi
        else -> meaningEn
    }
}

data class StoryEntry(val title: String, val text: String, val words: List<String>)

/**
 * Bundled, hand-written content that lives next to the word database: word roots,
 * daily mini stories and picture (emoji) vocabulary. Everything is read from assets/content,
 * so it works offline. The files are cross-checked against the dictionary in CI
 * (tools/seed/build_seed_dataset.py).
 */
class ContentRepository(private val context: Context) {

    private var roots: List<RootEntry>? = null
    private var stories: List<StoryEntry>? = null
    private var visuals: List<VisualItem>? = null

    private fun readAsset(name: String): String =
        context.assets.open("content/$name").use { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() }

    suspend fun roots(): List<RootEntry> = roots ?: withContext(Dispatchers.IO) {
        val arr = JSONArray(readAsset("roots.json"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val ex = o.optJSONArray("excludes")
            RootEntry(
                pattern = o.getString("root"),
                origin = o.getString("origin"),
                meaningEn = o.getString("meaningEn"),
                meaningTa = o.getString("meaningTa"),
                meaningTe = o.getString("meaningTe"),
                meaningHi = o.getString("meaningHi"),
                excludes = ex?.let { a -> List(a.length()) { a.getString(it) }.toSet() } ?: emptySet()
            )
        }
    }.also { roots = it }

    suspend fun stories(): List<StoryEntry> = stories ?: withContext(Dispatchers.IO) {
        val arr = JSONArray(readAsset("stories.json"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val w = o.getJSONArray("words")
            StoryEntry(o.getString("title"), o.getString("text"), List(w.length()) { w.getString(it) })
        }
    }.also { stories = it }

    suspend fun visuals(): List<VisualItem> = visuals ?: withContext(Dispatchers.IO) {
        val arr = JSONArray(readAsset("visual_words.json"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            VisualItem(
                word = o.getString("word"),
                image = o.getString("image"),
                ta = o.optString("ta"),
                te = o.optString("te"),
                hi = o.optString("hi"),
                group = o.optString("group")
            )
        }
    }.also { visuals = it }
}
