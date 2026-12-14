package com.wordnest.dailyvocabulary.ui.screens.games

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.data.local.dao.GameHighScoreDao
import com.wordnest.dailyvocabulary.data.local.entity.GameId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class GameListEntry(
    val gameId: String,
    val isImplemented: Boolean,
    val bestScore: Int?
)

/** The nine games in a fixed display order (section 12 of the master spec). */
val GAME_DISPLAY_ORDER = listOf(
    GameId.WORD_SCRAMBLE, GameId.WORD_MATCH, GameId.GUESS_THE_WORD,
    GameId.MISSING_LETTERS, GameId.WORD_PUZZLE, GameId.SYNONYM_CHALLENGE,
    GameId.ANTONYM_BATTLE, GameId.SPELLING_BEE, GameId.RAPID_FIRE
)

class GamesViewModel(private val gameHighScoreDao: GameHighScoreDao) : ViewModel() {

    private val _games = MutableStateFlow(
        GAME_DISPLAY_ORDER.map { GameListEntry(it, it in GameId.IMPLEMENTED, bestScore = null) }
    )
    val games: StateFlow<List<GameListEntry>> = _games.asStateFlow()

    init {
        viewModelScope.launch {
            val updated = GAME_DISPLAY_ORDER.map { id ->
                GameListEntry(id, id in GameId.IMPLEMENTED, gameHighScoreDao.get(id)?.bestScore)
            }
            _games.value = updated
        }
    }
}
