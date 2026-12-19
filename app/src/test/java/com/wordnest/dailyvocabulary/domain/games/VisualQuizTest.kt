package com.wordnest.dailyvocabulary.domain.games

import kotlin.random.Random
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

class VisualQuizTest {
    private val items = listOf("a", "b", "c", "d", "e", "f").mapIndexed { i, w -> VisualItem(w, "e$i") }

    @Test fun tooFewItemsGivesNoRounds() =
        assertTrue(VisualQuiz.build(items.take(3), 5, Random(1)).isEmpty())

    @Test fun roundsHaveFourUniqueOptionsIncludingAnswer() {
        val rounds = VisualQuiz.build(items, 6, Random(7))
        assertEquals(6, rounds.size)
        rounds.forEach { r ->
            assertEquals(4, r.options.toSet().size)
            assertEquals(items.first { it.image == r.image }.word, r.answer)
        }
    }
}
