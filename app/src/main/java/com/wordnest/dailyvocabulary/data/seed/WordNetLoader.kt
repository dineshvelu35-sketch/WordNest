package com.wordnest.dailyvocabulary.data.seed

import android.content.Context
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

/**
 * Streams the bundled WordNet pool (assets/seed/wordnet_words.tsv.gz, built by
 * tools/wordnet/build_wordnet.py) in batches, so about 52,000 words load without holding them all
 * in memory. The file is tab-separated with a header line.
 */
object WordNetLoader {

    const val ASSET = "seed/wordnet_words.tsv.gz"

    /** Bump when the asset changes so installed apps reload it. */
    const val DATA_VERSION = 1

    /** The hand-picked Wiktionary words use the same file layout (see tools/wiktionary). */
    const val WIKTIONARY_ASSET = "seed/wiktionary_words.tsv.gz"

    /** Bump when the Wiktionary asset changes. */
    const val WIKTIONARY_DATA_VERSION = 1

    suspend fun forEachBatch(
        context: Context,
        batchSize: Int = 1000,
        asset: String = ASSET,
        onBatch: suspend (List<WordEntity>) -> Unit
    ) {
        context.assets.open(asset).use { raw ->
            BufferedReader(InputStreamReader(GZIPInputStream(raw), Charsets.UTF_8)).use { reader ->
                val header = reader.readLine()?.split('\t') ?: return
                val col = header.withIndex().associate { it.value to it.index }
                val batch = ArrayList<WordEntity>(batchSize)
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isBlank()) continue
                    val f = line.split('\t')
                    parse(f, col)?.let { batch.add(it) }
                    if (batch.size >= batchSize) {
                        onBatch(ArrayList(batch))
                        batch.clear()
                    }
                }
                if (batch.isNotEmpty()) onBatch(batch)
            }
        }
    }

    internal fun parse(f: List<String>, col: Map<String, Int>): WordEntity? {
        fun get(name: String): String = col[name]?.let { f.getOrNull(it) }.orEmpty()
        val id = get("id").toIntOrNull() ?: return null
        val word = get("word").ifBlank { return null }
        val meaning = get("meaning").ifBlank { return null }
        val idiom = get("idiom") == "1"
        val phrasal = get("phrasal") == "1"
        return WordEntity(
            id = id,
            word = word,
            ipa = get("ipa"),
            partOfSpeech = if (phrasal) "phrasal verb" else get("pos"),
            meaningEnglish = meaning,
            meaningTamil = "",
            meaningTelugu = "",
            meaningHindi = "",
            exampleSimple = get("example"),
            synonyms = get("synonyms").ifBlank { null },
            antonyms = get("antonyms").ifBlank { null },
            difficulty = get("difficulty"),
            category = get("category"),
            isIdiom = idiom,
            isPhrasalVerb = phrasal
        )
    }
}
