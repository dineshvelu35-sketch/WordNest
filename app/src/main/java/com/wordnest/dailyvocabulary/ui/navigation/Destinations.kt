package com.wordnest.dailyvocabulary.ui.navigation

/** Route strings for the whole app. Kept as one flat object rather than a
 *  sealed class hierarchy — with this many destinations and almost no shared
 *  behaviour between them, a sealed class would just add ceremony. */
object Destinations {
    const val ONBOARDING = "onboarding"

    // Bottom nav tabs (section 20).
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val PRACTICE = "practice"
    const val MY_WORDS = "my_words"
    const val PROGRESS = "progress"

    const val SETTINGS = "settings"

    const val WORD_DETAIL = "word_detail/{wordId}"
    fun wordDetail(wordId: Int) = "word_detail/$wordId"

    const val CATEGORY_WORDS = "category_words/{category}"
    fun categoryWords(category: String) = "category_words/$category"

    const val FLASHCARDS = "flashcards?collectionId={collectionId}&mode={mode}"
    fun flashcards(collectionId: Long? = null) =
        if (collectionId == null) "flashcards" else "flashcards?collectionId=$collectionId"
    /** Revision deck: words that are due, with Remembered / Forgot. */
    fun revision() = "flashcards?mode=revision"

    const val QUIZ = "quiz?category={category}"
    fun quiz(category: String? = null) = if (category == null) "quiz" else "quiz?category=$category"

    const val DAILY5 = "daily5"
    const val ROOTS = "roots"
    const val STORY = "story"
    const val VISUAL = "visual"

    const val GAMES_HUB = "games_hub"

    const val GAME = "game/{gameId}"
    fun game(gameId: String) = "game/$gameId"

}
