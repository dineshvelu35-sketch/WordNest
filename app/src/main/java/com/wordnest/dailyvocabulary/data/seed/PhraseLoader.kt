package com.wordnest.dailyvocabulary.data.seed

import android.content.Context
import com.wordnest.dailyvocabulary.data.local.entity.Category
import com.wordnest.dailyvocabulary.data.local.entity.POS_PHRASAL_VERB
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity

/**
 * Loads the idiom and phrasal-verb pool (assets/seed/phrases.tsv.gz, built by
 * tools/phrases/build_phrases.py): about 4,100 idioms and 3,500 phrasal verbs, each with a meaning
 * and an example sentence. Ids start at 200000 and never change between builds.
 */
object PhraseLoader {

    const val ASSET = "seed/phrases.tsv.gz"

    /** Bump when the asset changes so installed apps reload it. */
    const val DATA_VERSION = 4

    fun readAll(context: Context): List<WordEntity> =
        run {
            SeedAssets.reader(context, ASSET).use { reader ->
                val header = reader.readLine()?.split('\t') ?: return emptyList()
                val col = header.withIndex().associate { it.value to it.index }
                reader.lineSequence().filter { it.isNotBlank() }.mapNotNull { parse(it.split('\t'), col) }.toList()
            }
        }

    internal fun parse(f: List<String>, col: Map<String, Int>): WordEntity? {
        fun get(name: String): String = col[name]?.let { f.getOrNull(it) }.orEmpty()
        val id = get("id").toIntOrNull() ?: return null
        val word = get("word").ifBlank { return null }
        val meaning = get("meaning").ifBlank { return null }
        val example = get("example").ifBlank { return null }
        val idiom = get("kind") == "idiom"
        return WordEntity(
            id = id,
            word = word,
            ipa = "",
            // "phrasal verb" or "verb + preposition" (see tools/phrases/build_phrases.py)
            partOfSpeech = if (idiom) "idiom" else get("type").ifBlank { POS_PHRASAL_VERB },
            meaningEnglish = meaning,
            meaningTamil = "",
            meaningTelugu = "",
            meaningHindi = "",
            exampleSimple = example,
            difficulty = get("difficulty"),
            category = if (idiom) Category.IDIOMS else Category.PHRASAL_VERBS,
            isIdiom = idiom,
            isPhrasalVerb = !idiom,
            meaningAlt = get("meaning2").ifBlank { null }
        )
    }
}
