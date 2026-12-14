package com.wordnest.dailyvocabulary.domain.quiz

import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizGeneratorTest {
    private val names = listOf("Brave", "Silent", "Ancient", "Gentle", "Humble", "Rapid", "Candid", "Frugal", "Lucid", "Vivid", "Stoic", "Eager")

    private fun word(i: Int) = WordEntity(
        id = i, word = names[i], ipa = "/x/", partOfSpeech = "adjective",
        meaningEnglish = "Meaning number $i of ${names[i].lowercase()} quality.",
        meaningTamil = "தமிழ் $i", meaningTelugu = "తెలుగు $i", meaningHindi = "हिंदी $i",
        exampleSimple = "She was very ${names[i].lowercase()} today.",
        synonyms = "syn${i}a|syn${i}b", antonyms = "ant${i}a",
        difficulty = "beginner", category = "everyday_english"
    )

    private val words = names.indices.map(::word)

    @Test fun generatesTenQuestionsWithUniqueOptionsAndOneCorrect() {
        repeat(30) { seed ->
            val qs = QuizGenerator.generate(words, words, "en", 10, Random(seed))
            assertEquals(10, qs.size)
            qs.forEach { q ->
                assertEquals(q.options.size, q.options.map { it.text.lowercase() }.toSet().size)
                assertEquals(1, q.options.count { it.id == q.correctOptionId })
                assertTrue(q.prompt.isNotBlank())
            }
        }
    }

    @Test fun tooSmallPoolGivesNoQuiz() {
        assertTrue(QuizGenerator.generate(words.take(3), words.take(3), "en", 10, Random(1)).isEmpty())
    }
}
