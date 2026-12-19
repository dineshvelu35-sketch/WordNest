package com.wordnest.dailyvocabulary.domain.level

import com.wordnest.dailyvocabulary.data.prefs.EnglishLevel
import org.junit.Assert.assertEquals
import org.junit.Test

/** The learner's level is never widened for words and always comes first for phrases. */
class LevelPolicyTest {

    @Test
    fun wordsUseOnlyTheChosenLevel() {
        assertEquals(listOf("beginner"), LevelPolicy.wordLevels(EnglishLevel.BEGINNER))
        assertEquals(listOf("intermediate"), LevelPolicy.wordLevels(EnglishLevel.INTERMEDIATE))
        assertEquals(listOf("advanced"), LevelPolicy.wordLevels(EnglishLevel.ADVANCED))
    }

    @Test
    fun pictureGamesOnlyForBeginners() {
        assertEquals(true, LevelPolicy.offersPictureGames(EnglishLevel.BEGINNER))
        assertEquals(false, LevelPolicy.offersPictureGames(EnglishLevel.INTERMEDIATE))
        assertEquals(false, LevelPolicy.offersPictureGames(EnglishLevel.ADVANCED))
    }

    @Test
    fun phrasesStartWithTheChosenLevelAndCoverAllThree() {
        EnglishLevel.entries.forEach { level ->
            val order = LevelPolicy.phraseLevelOrder(level)
            assertEquals(LevelPolicy.slugFor(level), order.first())
            assertEquals(setOf("beginner", "intermediate", "advanced"), order.toSet())
        }
        assertEquals("intermediate", LevelPolicy.phraseLevelOrder(EnglishLevel.ADVANCED)[1])
        assertEquals("intermediate", LevelPolicy.phraseLevelOrder(EnglishLevel.BEGINNER)[1])
    }
}
