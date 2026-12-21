package com.wordnest.dailyvocabulary.ui.screens.games

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.data.local.dao.GameHighScoreDao
import com.wordnest.dailyvocabulary.data.local.entity.GameId
import com.wordnest.dailyvocabulary.data.prefs.EnglishLevel
import com.wordnest.dailyvocabulary.data.prefs.UserPreferencesRepository
import com.wordnest.dailyvocabulary.domain.level.LevelPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class GameListEntry(
    val gameId: String,
    val bestScore: Int?
)

/** The 16 games, grouped the way the Games screen shows them. */
val GAME_GROUPS: List<Pair<Int, List<String>>> = listOf(
    com.wordnest.dailyvocabulary.R.string.games_group_meaning to listOf(
        GameId.DEFINITION_DUEL, GameId.TRUE_FALSE, GameId.WORD_MATCH, GameId.SYNONYM_CHALLENGE,
        GameId.ANTONYM_BATTLE, GameId.ODD_ONE_OUT, GameId.FILL_BLANK
    ),
    com.wordnest.dailyvocabulary.R.string.games_group_spelling to listOf(
        GameId.SPELLING_BEE, GameId.MISSING_LETTERS, GameId.WORD_SCRAMBLE, GameId.GUESS_THE_WORD
    ),
    com.wordnest.dailyvocabulary.R.string.games_group_phrases to listOf(
        GameId.IDIOM_MEANING, GameId.PHRASAL_PARTICLE
    ),
    com.wordnest.dailyvocabulary.R.string.games_group_puzzles to listOf(
        GameId.RAPID_FIRE, GameId.WORD_PUZZLE, GameId.PICTURE_WORDS
    )
)

val GAME_DISPLAY_ORDER: List<String> = GAME_GROUPS.flatMap { it.second }

/** Picture words are everyday beginner nouns (apple, bus, dog), so the picture game is only
 *  offered at the Beginner level: games never mix levels. */
fun gamesForLevel(level: EnglishLevel): List<String> =
    if (LevelPolicy.offersPictureGames(level)) GAME_DISPLAY_ORDER else GAME_DISPLAY_ORDER - GameId.PICTURE_WORDS

class GamesViewModel(
    private val gameHighScoreDao: GameHighScoreDao,
    private val preferences: UserPreferencesRepository
) : ViewModel() {

    private val _games = MutableStateFlow(
        emptyList<GameListEntry>()
    )
    val games: StateFlow<List<GameListEntry>> = _games.asStateFlow()

    init {
        viewModelScope.launch {
            val level = preferences.settings.first().englishLevel
            val updated = gamesForLevel(level).map { id ->
                GameListEntry(id, gameHighScoreDao.get(id)?.bestScore)
            }
            _games.value = updated
        }
    }
}
