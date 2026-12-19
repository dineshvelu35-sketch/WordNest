package com.wordnest.dailyvocabulary.domain.games

import kotlin.random.Random

/** One picture word: [image] names a bundled picture (assets/pictures/<image>.webp). */
data class VisualItem(
    val word: String,
    val image: String,
    val ta: String = "",
    val te: String = "",
    val hi: String = "",
    val group: String = ""
) {
    fun nameIn(languageCode: String): String? = when (languageCode) {
        "ta" -> ta
        "te" -> te
        "hi" -> hi
        else -> null
    }?.takeIf { it.isNotBlank() }
}

/** One picture question: show [image], pick the right word from [options]. */
data class VisualRound(val image: String, val options: List<String>, val correctIndex: Int) {
    val answer: String get() = options[correctIndex]
}

object VisualQuiz {
    /** Up to [count] rounds with 4 unique options each; needs at least 4 items. */
    fun build(items: List<VisualItem>, count: Int, random: Random): List<VisualRound> {
        val unique = items.distinctBy { it.word.lowercase() }
        if (unique.size < 4) return emptyList()
        return unique.shuffled(random).take(count).map { item ->
            // Wrong answers come from the same group where possible (a fruit among fruits is a real choice).
            val sameGroup = unique.filter { it.word != item.word && it.image != item.image && it.group == item.group }
            val others = (sameGroup.shuffled(random) + unique.filter { it.word != item.word && it.image != item.image && it.group != item.group }.shuffled(random))
                .take(3).map { it.word }
            val options = (others + item.word).shuffled(random)
            VisualRound(item.image, options, options.indexOf(item.word))
        }.filter { it.options.size == 4 }
    }
}
