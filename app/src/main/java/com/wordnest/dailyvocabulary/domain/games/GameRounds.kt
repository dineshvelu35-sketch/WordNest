package com.wordnest.dailyvocabulary.domain.games

import kotlin.random.Random

/** Minimal, Android-free view of a vocabulary entry so game logic is unit-testable on the JVM. */
data class GameWord(
    val id: Int,
    val word: String,
    val meaning: String,
    val synonyms: List<String> = emptyList(),
    val antonyms: List<String> = emptyList()
) {
    /** Single alphabetic word, usable for typed/spelling games. */
    val isSimpleWord: Boolean get() = word.length in 4..14 && word.all { it.isLetter() }
}

/**
 * One round of a text-based game. If [options] is empty the player types the answer,
 * otherwise they pick [options]\[[correctIndex]\].
 */
data class GameRound(
    val wordId: Int,
    val prompt: String,
    val detail: String = "",
    val answer: String,
    val options: List<String> = emptyList(),
    val correctIndex: Int = -1,
    val pattern: String? = null,
    val speakWord: Boolean = false
) {
    val isMultipleChoice: Boolean get() = options.isNotEmpty()

    fun isCorrect(input: String): Boolean = input.trim().equals(answer, ignoreCase = true)
}

object GameRoundFactory {

    /** Replaces occurrences of the target word (and simple inflections) in [text] with underscores. */
    fun maskWord(text: String, word: String): String {
        if (word.isBlank()) return text
        val stem = if (word.length > 4) word.dropLast(1) else word
        return Regex("\\b" + Regex.escape(stem) + "\\w*", RegexOption.IGNORE_CASE)
            .replace(text) { "_".repeat(it.value.length.coerceAtMost(8)) }
    }

    fun guessTheWord(w: GameWord): GameRound = GameRound(
        wordId = w.id,
        prompt = maskWord(w.meaning, w.word),
        detail = "${w.word.length} letters, starts with ${w.word.first().uppercaseChar()}",
        answer = w.word
    )

    fun spellingBee(w: GameWord): GameRound = GameRound(
        wordId = w.id,
        prompt = "",
        detail = maskWord(w.meaning, w.word),
        answer = w.word,
        speakWord = true
    )

    /**
     * Hides roughly 40% of the letters (never the first, always at least 1 and
     * leaving at least 2 visible). Pure function of [random].
     */
    fun missingLettersPattern(word: String, random: Random): String {
        val chars = word.toCharArray()
        val candidates = (1 until chars.size).toMutableList()
        val hideCount = (chars.size * 0.4).toInt().coerceIn(1, (chars.size - 2).coerceAtLeast(1))
        candidates.shuffle(random)
        candidates.take(hideCount).forEach { chars[it] = '_' }
        return chars.concatToString()
    }

    fun missingLetters(w: GameWord, random: Random): GameRound = GameRound(
        wordId = w.id,
        prompt = maskWord(w.meaning, w.word),
        detail = "Fill in the missing letters",
        answer = w.word,
        pattern = missingLettersPattern(w.word, random)
    )

    private fun choiceRound(
        w: GameWord,
        prompt: String,
        detail: String,
        correct: String,
        distractors: List<String>,
        random: Random
    ): GameRound? {
        val unique = distractors.map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals(correct, ignoreCase = true) }
            .distinctBy { it.lowercase() }
        if (unique.size < 3) return null
        val options = (unique.shuffled(random).take(3) + correct).shuffled(random)
        return GameRound(
            wordId = w.id,
            prompt = prompt,
            detail = detail,
            answer = correct,
            options = options,
            correctIndex = options.indexOf(correct)
        )
    }

    /** "Choose the synonym of X": correct = one of X's listed synonyms. */
    fun synonymRound(w: GameWord, pool: List<GameWord>, random: Random): GameRound? {
        val correct = w.synonyms.randomOrNull(random) ?: return null
        val banned = (w.synonyms + w.antonyms + w.word).map { it.lowercase() }.toSet()
        val distractors = pool.asSequence()
            .filter { it.id != w.id }
            .flatMap { sequenceOf(it.word) + it.synonyms.asSequence() }
            .filter { it.lowercase() !in banned }
            .toList()
        return choiceRound(w, w.word, "Which word has the SAME meaning?", correct, distractors, random)
    }

    /** "Choose the antonym of X": correct = one of X's listed antonyms. */
    fun antonymRound(w: GameWord, pool: List<GameWord>, random: Random): GameRound? {
        val correct = w.antonyms.randomOrNull(random) ?: return null
        val banned = (w.synonyms + w.antonyms + w.word).map { it.lowercase() }.toSet()
        val distractors = pool.asSequence()
            .filter { it.id != w.id }
            .flatMap { sequenceOf(it.word) + it.synonyms.asSequence() + it.antonyms.asSequence() }
            .filter { it.lowercase() !in banned }
            .toList()
        return choiceRound(w, w.word, "Which word has the OPPOSITE meaning?", correct, distractors, random)
    }

    /** Rapid Fire: pick the meaning of the word among four meanings. */
    fun rapidFire(w: GameWord, pool: List<GameWord>, random: Random): GameRound? {
        val distractors = pool.filter { it.id != w.id }.map { it.meaning }
        return choiceRound(w, w.word, "Pick the correct meaning", w.meaning, distractors, random)
    }

    /** Builds up to [count] rounds for [gameId]-specific factory; words that cannot form a round are skipped. */
    fun build(
        words: List<GameWord>,
        count: Int,
        random: Random,
        maker: (GameWord, List<GameWord>) -> GameRound?
    ): List<GameRound> {
        val out = ArrayList<GameRound>()
        for (w in words.shuffled(random)) {
            if (out.size >= count) break
            maker(w, words)?.let { out.add(it) }
        }
        return out
    }
}

private fun <T> List<T>.randomOrNull(random: Random): T? = if (isEmpty()) null else this[random.nextInt(size)]
