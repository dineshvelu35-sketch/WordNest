package com.wordnest.dailyvocabulary.ui.util

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.data.local.entity.GameId

@StringRes
fun gameLabelRes(gameId: String): Int = when (gameId) {
    GameId.WORD_SCRAMBLE -> R.string.game_word_scramble
    GameId.WORD_MATCH -> R.string.game_word_match
    GameId.GUESS_THE_WORD -> R.string.game_guess_the_word
    GameId.MISSING_LETTERS -> R.string.game_missing_letters
    GameId.WORD_PUZZLE -> R.string.game_word_puzzle
    GameId.SYNONYM_CHALLENGE -> R.string.game_synonym_challenge
    GameId.ANTONYM_BATTLE -> R.string.game_antonym_battle
    GameId.SPELLING_BEE -> R.string.game_spelling_bee
    GameId.RAPID_FIRE -> R.string.game_rapid_fire
    GameId.FILL_BLANK -> R.string.game_fill_blank
    GameId.TRUE_FALSE -> R.string.game_true_false
    GameId.IDIOM_MEANING -> R.string.game_idiom_meaning
    GameId.PHRASAL_PARTICLE -> R.string.game_phrasal_particle
    GameId.ODD_ONE_OUT -> R.string.game_odd_one_out
    GameId.DEFINITION_DUEL -> R.string.game_definition_duel
    GameId.PICTURE_WORDS -> R.string.game_picture_words
    else -> R.string.game_word_scramble
}

@Composable
fun gameLabel(gameId: String): String = stringResource(gameLabelRes(gameId))
