package com.wordnest.dailyvocabulary.domain.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class NewGamesTest {
    private val pool = listOf(
        GameWord(1, "Happy", "Feeling pleasure.", listOf("glad", "joyful", "cheerful"), listOf("sad"), "She was happy with the result."),
        GameWord(2, "Brave", "Ready to face danger.", listOf("bold", "fearless"), listOf("timid"), "The brave girl climbed the tree."),
        GameWord(3, "Rapid", "Very quick.", listOf("swift", "quick"), listOf("slow"), "The river is rapid here."),
        GameWord(4, "Silent", "Making no sound.", listOf("quiet", "mute"), listOf("noisy"), "The hall was silent."),
        GameWord(5, "Ancient", "Very old.", listOf("old", "archaic"), listOf("modern"), "They visited an ancient temple."),
        GameWord(6, "Gentle", "Mild and kind.", listOf("tender", "soft"), listOf("harsh"), "He has a gentle voice.")
    )

    @Test fun fillBlankHidesTheWordAndOffersIt() {
        val r = GameRoundFactory.fillBlank(pool[0], pool, Random(1))
        assertNotNull(r); r!!
        assertTrue(!r.prompt.contains("happy", ignoreCase = true))
        assertEquals("Happy", r.options[r.correctIndex])
        assertEquals(4, r.options.toSet().size)
    }

    @Test fun trueFalseAnswerMatchesWhatIsShown() {
        repeat(20) { seed ->
            val r = GameRoundFactory.trueFalse(pool[1], pool, Random(seed))!!
            val shownIsTrue = r.detail == pool[1].meaning
            assertEquals(if (shownIsTrue) 0 else 1, r.correctIndex)
        }
    }

    @Test fun oddOneOutIsNotASynonym() {
        val r = GameRoundFactory.oddOneOut(pool[0], pool, Random(3))!!
        val odd = r.options[r.correctIndex]
        assertTrue(odd !in pool[0].synonyms && odd != "Happy")
        assertEquals(4, r.options.size)
    }

    @Test fun phrasalParticleNeedsAParticle() {
        val giveUp = GameWord(10, "Give up", "Stop trying.")
        val r = GameRoundFactory.phrasalParticle(giveUp, Random(2))!!
        assertEquals("up", r.options[r.correctIndex])
        assertTrue(r.prompt.startsWith("Give"))
        assertNull(GameRoundFactory.phrasalParticle(GameWord(11, "Table", "A piece of furniture."), Random(2)))
    }

    @Test fun definitionDuelOffersTheHeadword() {
        val r = GameRoundFactory.definitionDuel(pool[2], pool, Random(5))!!
        assertEquals("Rapid", r.options[r.correctIndex])
    }
}
