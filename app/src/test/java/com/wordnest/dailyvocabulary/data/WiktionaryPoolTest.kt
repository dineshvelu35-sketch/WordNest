package com.wordnest.dailyvocabulary.data

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.GZIPInputStream

/** The hand-picked Wiktionary words: own id range, an example each, and none already in WordNet. */
class WiktionaryPoolTest {

    private fun lines(name: String): List<List<String>> {
        val f = listOf("src/main/assets/seed/$name", "app/src/main/assets/seed/$name").map(::File).first { it.exists() }
        return GZIPInputStream(f.inputStream()).bufferedReader().readLines().drop(1).filter { it.isNotBlank() }.map { it.split('\t') }
    }

    @Test
    fun wordsAreNewAndComplete() {
        val wordnet = lines("wordnet_words.tsv.gz").map { it[1].lowercase() }.toSet()
        val rows = lines("wiktionary_words.tsv.gz")
        assertTrue(rows.isNotEmpty())
        rows.forEach { r ->
            assertTrue("id out of range: ${r[1]}", r[0].toInt() >= 300_000)
            assertTrue("already in WordNet: ${r[1]}", r[1].lowercase() !in wordnet)
            assertTrue("no meaning: ${r[1]}", r[4].isNotBlank())
            assertTrue("no example: ${r[1]}", r[5].isNotBlank())
            assertTrue("bad level: ${r[1]}", r[8] in setOf("beginner", "intermediate", "advanced"))
        }
    }
}
