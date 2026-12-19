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

    // v2
    const val FILL_BLANK = "fill_blank"
    const val TRUE_FALSE = "true_false"
    const val IDIOM_MEANING = "idiom_meaning"
    const val PHRASAL_PARTICLE = "phrasal_particle"
    const val ODD_ONE_OUT = "odd_one_out"
    const val DEFINITION_DUEL = "definition_duel"
    const val PICTURE_WORDS = "picture_words"

    /** Games that run on RoundGameViewModel (one question per round). */
    val ROUND_GAMES = setOf(
        GUESS_THE_WORD, MISSING_LETTERS, SYNONYM_CHALLENGE, ANTONYM_BATTLE, SPELLING_BEE, RAPID_FIRE,
        FILL_BLANK, TRUE_FALSE, IDIOM_MEANING, PHRASAL_PARTICLE, ODD_ONE_OUT, DEFINITION_DUEL
    )
}
