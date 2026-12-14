package com.wordnest.dailyvocabulary.domain.games

import kotlin.random.Random

data class Placement(val word: String, val row: Int, val col: Int, val dRow: Int, val dCol: Int) {
    fun cells(): List<Pair<Int, Int>> = word.indices.map { (row + it * dRow) to (col + it * dCol) }
}

data class WordSearchPuzzle(val size: Int, val grid: List<List<Char>>, val placements: List<Placement>)

object WordSearchGenerator {

    // right, down, down-right, up-right
    private val DIRECTIONS = listOf(0 to 1, 1 to 0, 1 to 1, -1 to 1)

    /**
     * Places every word (uppercased, letters only, length <= [size]) on a [size]x[size] grid
     * and fills the rest with random letters. Words that cannot be placed after many
     * attempts are dropped, so check [WordSearchPuzzle.placements].
     */
    fun generate(words: List<String>, size: Int, random: Random): WordSearchPuzzle {
        val grid = Array(size) { CharArray(size) { ' ' } }
        val placements = ArrayList<Placement>()
        for (raw in words.map { it.uppercase() }.filter { it.length in 2..size && it.all(Char::isLetter) }.sortedByDescending { it.length }) {
            var placed = false
            var attempts = 0
            while (!placed && attempts < 300) {
                attempts++
                val (dr, dc) = DIRECTIONS[random.nextInt(DIRECTIONS.size)]
                val row = random.nextInt(size)
                val col = random.nextInt(size)
                val endRow = row + dr * (raw.length - 1)
                val endCol = col + dc * (raw.length - 1)
                if (endRow !in 0 until size || endCol !in 0 until size) continue
                val fits = raw.indices.all { i ->
                    val ch = grid[row + i * dr][col + i * dc]
                    ch == ' ' || ch == raw[i]
                }
                if (!fits) continue
                raw.indices.forEach { i -> grid[row + i * dr][col + i * dc] = raw[i] }
                placements.add(Placement(raw, row, col, dr, dc))
                placed = true
            }
        }
        for (r in 0 until size) for (c in 0 until size) {
            if (grid[r][c] == ' ') grid[r][c] = ('A' + random.nextInt(26))
        }
        return WordSearchPuzzle(size, grid.map { it.toList() }, placements)
    }

    /** Cells on the straight line from (r1,c1) to (r2,c2) inclusive, or null if not a row, column or diagonal. */
    fun lineCells(r1: Int, c1: Int, r2: Int, c2: Int): List<Pair<Int, Int>>? {
        val dr = r2 - r1
        val dc = c2 - c1
        if (dr == 0 && dc == 0) return listOf(r1 to c1)
        if (dr != 0 && dc != 0 && kotlin.math.abs(dr) != kotlin.math.abs(dc)) return null
        val steps = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc))
        val sr = dr.sign()
        val sc = dc.sign()
        return (0..steps).map { (r1 + it * sr) to (c1 + it * sc) }
    }

    /** The placement matched by the selected line (either direction), or null. */
    fun matchSelection(puzzle: WordSearchPuzzle, r1: Int, c1: Int, r2: Int, c2: Int): Placement? {
        val line = lineCells(r1, c1, r2, c2) ?: return null
        val text = line.map { (r, c) -> puzzle.grid[r][c] }.joinToString("")
        return puzzle.placements.firstOrNull { it.word == text || it.word == text.reversed() }
    }
}

private fun Int.sign(): Int = if (this > 0) 1 else if (this < 0) -1 else 0
