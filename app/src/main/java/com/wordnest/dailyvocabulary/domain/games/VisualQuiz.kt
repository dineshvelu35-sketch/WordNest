package com.wordnest.dailyvocabulary.domain.games

import kotlin.random.Random

data class VisualItem(val word: String, val emoji: String)

/** One picture question: show [emoji], pick the right word from [options]. */
data class VisualRound(val emoji: String, val options: List<String>, val correctIndex: Int) {
    val answer: String get() = options[correctIndex]
}

object VisualQuiz {
    /** Up to [count] rounds with 4 unique options each; needs at least 4 items. */
    fun build(items: List<VisualItem>, count: Int, random: Random): List<VisualRound> {
        val unique = items.distinctBy { it.word.lowercase() }
        if (unique.size < 4) return emptyList()
        return unique.shuffled(random).take(count).map { item ->
            val others = unique.filter { it.word != item.word && it.emoji != item.emoji }
                .shuffled(random).take(3).map { it.word }
            val options = (others + item.word).shuffled(random)
            VisualRound(item.emoji, options, options.indexOf(item.word))
        }.filter { it.options.size == 4 }
    }
}
