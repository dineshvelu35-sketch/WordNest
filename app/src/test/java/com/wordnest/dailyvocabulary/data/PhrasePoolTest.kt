package com.wordnest.dailyvocabulary.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.GZIPInputStream

/**
 * Guards the idiom and phrasal-verb promise: each with a meaning and an example sentence that uses
 * it, no duplicates, and ids in their own range so user history keeps pointing at the right row.
 */
class PhrasePoolTest {

    private fun file(name: String): File = listOf("src/main/assets/seed/$name", "app/src/main/assets/seed/$name")
        .map(::File).first { it.exists() }

    private fun rows(): List<Map<String, String>> {
        val lines = GZIPInputStream(file("phrases.tsv.gz").inputStream()).bufferedReader().readLines()
        val header = lines.first().split('\t')
        return lines.drop(1).filter { it.isNotBlank() }.map { line ->
            val f = line.split('\t')
            header.indices.associate { header[it] to f.getOrElse(it) { "" } }
        }
    }

    /** Hand-written idioms and phrasal verbs in the curated seed file. */
    private fun curated(field: String): List<String> {
        val json = file("seed_words.json").readText()
        val entry = Regex("""\{[^{}]*?"word"\s*:\s*"([^"]+)"[^{}]*?"$field"\s*:\s*true""")
        return entry.findAll(json).map { it.groupValues[1] }.toList()
    }

    private fun key(s: String): String = s.lowercase().replace('-', ' ').replace(Regex("[^a-z' ]"), "")
        .split(' ').filter { it.isNotBlank() && it !in PLACEHOLDERS }
        .joinToString(" ") { if (it == "round") "around" else it }

    /** Pool sizes after MIDAS text was removed (no licence): only content with a clear licence ships. */
    @Test
    fun poolSizes() {
        val all = rows()
        val idioms = all.count { it["kind"] == "idiom" } + curated("isIdiom").size
        val phrasal = all.count { it["kind"] == "phrasal" } + curated("isPhrasalVerb").size
        assertTrue("only $idioms idioms", idioms >= 600)
        assertTrue("only $phrasal phrasal verbs and verb + preposition pairs", phrasal >= 3_300)
        val genuine = all.count { it["type"] == "phrasal verb" }
        assertTrue("only $genuine genuine phrasal verbs", genuine >= 2_000)
    }

    /** Every shipped meaning and example comes from WordNet (CC BY 4.0) or was written for WordNest. */
    @Test
    fun onlyLicensedSources() {
        val f = listOf("../docs/PHRASES_SOURCES.tsv", "docs/PHRASES_SOURCES.tsv").map(::File).first { it.exists() }
        val allowed = setOf("wordnet", "supplement", "")
        f.readLines().drop(1).filter { it.isNotBlank() }.forEach { line ->
            val c = line.split('\t')
            (2..4).forEach { i -> assertTrue("source ${c.getOrNull(i)} in: $line", c.getOrElse(i) { "" } in allowed) }
        }
    }

    /** Genuine phrasal verbs and plain verb + preposition pairs are told apart. */
    @Test
    fun phrasalVerbsAreSeparatedFromVerbPlusPreposition() {
        val all = rows().filter { it["kind"] == "phrasal" }
        val type = all.associate { it["word"]!!.lowercase() to it["type"]!! }
        all.forEach { assertTrue("bad type for ${it["word"]}", it["type"] in setOf("phrasal verb", "verb + preposition")) }
        // An adverb particle always makes a phrasal verb.
        val adverbOnly = setOf("up", "down", "out", "away", "back", "apart", "aside", "together", "forward", "ahead")
        all.filter { it["type"] == "verb + preposition" }.forEach {
            val particles = it["word"]!!.lowercase().split(' ').drop(1)
            assertTrue("${it["word"]} has an adverb particle", particles.none { p -> p in adverbOnly })
        }
        mapOf(
            "believe in" to "verb + preposition", "apply to" to "verb + preposition",
            "insist on" to "verb + preposition", "consist of" to "verb + preposition",
            "take after" to "phrasal verb", "bear with" to "phrasal verb", "fall for" to "phrasal verb",
            "go off" to "phrasal verb", "put across" to "phrasal verb"
        ).forEach { (word, expected) ->
            type[word]?.let { assertEquals("type of $word", expected, it) }
        }
    }

    @Test
    fun noDuplicateExpressions() {
        val keys = rows().map { key(it["word"]!!) } + (curated("isIdiom") + curated("isPhrasalVerb")).map(::key)
        val dupes = keys.groupingBy { it }.eachCount().filter { it.value > 1 }.keys
        assertTrue("duplicates: ${dupes.take(10)}", dupes.isEmpty())
    }

    @Test
    fun everyRowHasMeaningExampleLevelAndId() {
        val levels = setOf("beginner", "intermediate", "advanced")
        rows().forEach {
            val word = it["word"]!!
            assertTrue("no meaning: $word", it["meaning"]!!.length >= 6)
            val example = it["example"]!!
            assertTrue("no example: $word", example.split(' ').size >= 4)
            assertTrue("example should be one sentence: $word", example.first().isUpperCase() && example.last() in ".!?")
            assertTrue("bad level for $word", it["difficulty"] in levels)
            val id = it["id"]!!.toInt()
            assertTrue("id out of range for $word", id in 200_000 until 300_000)
        }
    }

    @Test
    fun idsAreUnique() {
        val ids = rows().map { it["id"] }
        assertEquals(ids.size, ids.toSet().size)
    }

    private companion object {
        val PLACEHOLDERS = setOf("someone", "somebody", "something", "one's", "someone's", "oneself", "one", "sb", "sth")
    }
}
