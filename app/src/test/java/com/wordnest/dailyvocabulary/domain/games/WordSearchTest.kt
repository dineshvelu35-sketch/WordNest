package com.wordnest.dailyvocabulary.domain.games

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WordSearchTest {

    private val words = listOf("brave", "silent", "ancient", "gentle", "humble")

    @Test fun everyWordIsPlacedAndReadableOnTheGrid() {
        repeat(100) { seed ->
            val p = WordSearchGenerator.generate(words, 9, Random(seed))
            assertEquals(5, p.placements.size)
            p.placements.forEach { pl ->
                val read = pl.cells().joinToString("") { (r, c) -> p.grid[r][c].toString() }
                assertEquals(pl.word, read)
                pl.cells().forEach { (r, c) -> assertTrue(r in 0 until 9 && c in 0 until 9) }
            }
            assertTrue(p.grid.all { row -> row.all { it in 'A'..'Z' } })
        }
    }

    @Test fun selectionMatchesInEitherDirection() {
        val p = WordSearchGenerator.generate(words, 9, Random(42))
        val pl = p.placements.first()
        val cells = pl.cells()
        val fwd = WordSearchGenerator.matchSelection(p, cells.first().first, cells.first().second, cells.last().first, cells.last().second)
        val back = WordSearchGenerator.matchSelection(p, cells.last().first, cells.last().second, cells.first().first, cells.first().second)
        assertEquals(pl.word, fwd?.word)
        assertEquals(pl.word, back?.word)
    }

    @Test fun nonStraightSelectionIsRejected() {
        assertNull(WordSearchGenerator.lineCells(0, 0, 2, 3))
        assertNotNull(WordSearchGenerator.lineCells(0, 0, 3, 3))
        assertEquals(listOf(1 to 1, 1 to 2, 1 to 3), WordSearchGenerator.lineCells(1, 1, 1, 3))
        assertEquals(listOf(2 to 2), WordSearchGenerator.lineCells(2, 2, 2, 2))
    }

    @Test fun invalidWordsAreIgnored() {
        val p = WordSearchGenerator.generate(listOf("a", "two words", "waytoolongword"), 6, Random(1))
        assertTrue(p.placements.isEmpty())
    }
}
