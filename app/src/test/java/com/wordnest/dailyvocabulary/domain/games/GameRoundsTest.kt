package com.wordnest.dailyvocabulary.domain.games

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameRoundsTest {

    private val pool = listOf(
        GameWord(1, "Happy", "Feeling pleasure or contentment.", listOf("glad", "joyful"), listOf("sad")),
        GameWord(2, "Brave", "Ready to face danger without fear.", listOf("fearless", "bold"), listOf("cowardly", "timid")),
        GameWord(3, "Rapid", "Happening at great speed.", listOf("swift", "quick"), listOf("slow")),
        GameWord(4, "Silent", "Making no sound at all.", listOf("quiet", "mute"), listOf("noisy")),
        GameWord(5, "Ancient", "Belonging to the very distant past.", listOf("old", "archaic"), listOf("modern")),
        GameWord(6, "Gentle", "Mild and kind in manner.", listOf("tender", "soft"), listOf("harsh")),
        GameWord(7, "Humble", "Not proud or arrogant.", listOf("modest", "meek"), listOf("arrogant"))
    )

    @Test fun maskWordHidesTheTargetAndInflections() {
        val masked = GameRoundFactory.maskWord("To walk quickly; a person who walks is a walker.", "walk")
        assertFalse(masked.contains("walk", ignoreCase = true))
        assertTrue(masked.contains("_"))
    }

    @Test fun guessTheWordGivesLengthAndFirstLetterHint() {
        val round = GameRoundFactory.guessTheWord(pool[0])
        assertEquals("Happy", round.answer)
        assertTrue(round.detail.contains("5 letters"))
        assertTrue(round.detail.contains("H"))
        assertFalse(round.isMultipleChoice)
        assertTrue(round.isCorrect("  happy "))
        assertFalse(round.isCorrect("hapy"))
    }

    @Test fun spellingBeeSpeaksTheWordAndDoesNotRevealIt() {
        val round = GameRoundFactory.spellingBee(pool[1])
        assertTrue(round.speakWord)
        assertFalse(round.prompt.contains("Brave", ignoreCase = true))
        assertFalse(round.detail.contains("Brave", ignoreCase = true))
    }

    @Test fun missingLettersAlwaysHidesAtLeastOneAndKeepsFirstLetter() {
        repeat(200) { seed ->
            for (w in listOf("Rapid", "Silent", "Ancient", "Extraordinary", "Calm")) {
                val p = GameRoundFactory.missingLettersPattern(w, Random(seed))
                assertEquals(w.length, p.length)
                assertEquals(w.first(), p.first())
                val hidden = p.count { it == '_' }
                assertTrue("hidden=$hidden in $p", hidden >= 1)
                assertTrue("too many hidden in $p", p.length - hidden >= 2)
                p.indices.filter { p[it] != '_' }.forEach { i -> assertEquals(w[i], p[i]) }
            }
        }
    }

    @Test fun synonymRoundHasOneCorrectAndUniqueOptions() {
        repeat(100) { seed ->
            val w = pool[seed % pool.size]
            val r = GameRoundFactory.synonymRound(w, pool, Random(seed))
            assertNotNull(r)
            r!!
            assertEquals(4, r.options.size)
            assertEquals(4, r.options.map { it.lowercase() }.toSet().size)
            assertTrue(r.options[r.correctIndex] in w.synonyms)
            val wrong = r.options.filterIndexed { i, _ -> i != r.correctIndex }
            wrong.forEach { assertFalse("$it is a synonym of ${w.word}", it.lowercase() in w.synonyms) }
            wrong.forEach { assertFalse("$it is an antonym", it.lowercase() in w.antonyms) }
        }
    }

    @Test fun antonymRoundCorrectOptionIsAnAntonymAndDistractorsAreNot() {
        repeat(100) { seed ->
            val w = pool[seed % pool.size]
            val r = GameRoundFactory.antonymRound(w, pool, Random(seed))!!
            assertTrue(r.options[r.correctIndex] in w.antonyms)
            r.options.filterIndexed { i, _ -> i != r.correctIndex }.forEach {
                assertFalse(it.lowercase() in w.antonyms)
                assertFalse(it.lowercase() in w.synonyms)
            }
        }
    }

    @Test fun wordsWithoutAntonymsOrWithTinyPoolGiveNoRound() {
        val none = GameWord(9, "Plain", "Simple.", listOf("simple"), emptyList())
        assertNull(GameRoundFactory.antonymRound(none, pool, Random(1)))
        assertNull(GameRoundFactory.rapidFire(pool[0], pool.take(2), Random(1)))
    }

    @Test fun rapidFireCorrectOptionIsTheMeaning() {
        val r = GameRoundFactory.rapidFire(pool[2], pool, Random(7))!!
        assertEquals("Rapid", r.prompt)
        assertEquals(pool[2].meaning, r.options[r.correctIndex])
        assertEquals(4, r.options.toSet().size)
    }

    @Test fun buildSkipsWordsThatCannotFormARound() {
        val withBad = pool + GameWord(99, "Lonely", "Alone.", emptyList(), emptyList())
        val rounds = GameRoundFactory.build(withBad, 5, Random(3)) { w, p -> GameRoundFactory.antonymRound(w, p, Random(3)) }
        assertEquals(5, rounds.size)
        assertTrue(rounds.none { it.wordId == 99 })
        assertEquals(rounds.map { it.wordId }.toSet().size, rounds.size)
    }
}
