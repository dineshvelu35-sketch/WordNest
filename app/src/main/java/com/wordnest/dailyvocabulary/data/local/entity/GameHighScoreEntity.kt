package com.wordnest.dailyvocabulary.data.local.entity

import androidx.room.Entity

@Entity(tableName = "game_high_scores", primaryKeys = ["gameId"])
data class GameHighScoreEntity(
    val gameId: String,
    val bestScore: Int,
    val updatedAt: Long
)

/** Stable ids for the nine games in section 12 — used as [GameHighScoreEntity.gameId]. */
object GameId {
    const val WORD_SCRAMBLE = "word_scramble"
    const val WORD_MATCH = "word_match"
    const val GUESS_THE_WORD = "guess_the_word"
    const val MISSING_LETTERS = "missing_letters"
    const val WORD_PUZZLE = "word_puzzle"
    const val SYNONYM_CHALLENGE = "synonym_challenge"
    const val ANTONYM_BATTLE = "antonym_battle"
    const val SPELLING_BEE = "spelling_bee"
    const val RAPID_FIRE = "rapid_fire"

    /** Fully playable in this first pass — see docs/TESTING_REPORT.md. */
    val IMPLEMENTED = setOf(WORD_SCRAMBLE, WORD_MATCH)
}
