package com.wordnest.dailyvocabulary.data

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.GZIPInputStream

/**
 * Guards the "no repeats for 10 years" promise: the bundled WordNet pool (plus the 2,540 curated
 * words) must hold at least 10 years of daily words at the largest daily goal (10 a day).
 */
class WordPoolSizeTest {

    private fun asset(): File = listOf(
        "src/main/assets/seed/wordnet_words.tsv.gz",
        "app/src/main/assets/seed/wordnet_words.tsv.gz"
    ).map(::File).first { it.exists() }

    private fun rows(): List<Map<String, String>> {
        val lines = GZIPInputStream(asset().inputStream()).bufferedReader().readLines()
        val header = lines.first().split('\t')
        return lines.drop(1).filter { it.isNotBlank() }.map { line ->
            val f = line.split('\t')
            header.indices.associate { header[it] to f.getOrElse(it) { "" } }
        }
    }

    @Test
    fun dailyWordsLastTenYearsAtTenWordsADay() {
        val learnable = rows().count {
            it["idiom"] == "0" && it["phrasal"] == "0" && it["difficulty"] in setOf("beginner", "intermediate", "advanced")
        }
        val curated = 2_540
        val needed = 3_650 * 10
        assertTrue("only ${learnable + curated} learnable words, need $needed", learnable + curated >= needed)
    }

    @Test
    fun everyRowHasAMeaningAndAValidLevel() {
        val levels = setOf("familiar", "beginner", "intermediate", "advanced")
        rows().forEach {
            assertTrue("no meaning: ${it["word"]}", !it["meaning"].isNullOrBlank())
            assertTrue("bad level ${it["difficulty"]} for ${it["word"]}", it["difficulty"] in levels)
        }
    }

    @Test
    fun idsStartAboveTheCuratedRange() {
        assertTrue(rows().all { (it["id"]?.toIntOrNull() ?: 0) >= 100_000 })
    }
}
