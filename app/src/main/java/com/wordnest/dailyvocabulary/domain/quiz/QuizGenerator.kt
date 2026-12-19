package com.wordnest.dailyvocabulary.domain.quiz

import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import kotlin.random.Random

/**
 * Builds a quiz (section 9 of the master spec: 10 questions, mixing all ten
 * question types, randomized options, no duplicate/ambiguous options) from a
 * pool of candidate words — the caller (QuizRepository) decides which pool
 * (recently learned + due-for-revision words, per section 9) and passes the
 * whole app vocabulary as [distractorPool] for building wrong answers.
 *
 * This is deliberately a pure function of its inputs plus an injected
 * [Random], so quiz generation itself is unit-testable without a database.
 */
object QuizGenerator {

    private const val OPTIONS_PER_QUESTION = 4

    fun generate(
        candidateWords: List<WordEntity>,
        distractorPool: List<WordEntity>,
        languageCode: String,
        questionCount: Int = 10,
        random: Random = Random.Default
    ): List<QuizQuestion> {
        if (candidateWords.isEmpty() || distractorPool.size < OPTIONS_PER_QUESTION) return emptyList()

        val shuffledCandidates = candidateWords.shuffled(random)
        val typesInOrder = QuizQuestionType.entries.shuffled(random)
        val usedWordIds = mutableSetOf<Int>()
        val questions = mutableListOf<QuizQuestion>()

        var candidateCursor = 0
        var typeCursor = 0
        var attemptsWithoutProgress = 0

        while (questions.size < questionCount && attemptsWithoutProgress < candidateWords.size * typesInOrder.size + 1) {
            val word = shuffledCandidates[candidateCursor % shuffledCandidates.size]
            val type = typesInOrder[typeCursor % typesInOrder.size]
            candidateCursor++
            typeCursor++

            val question = buildQuestion(type, word, distractorPool, languageCode, random)
                // Every word supports CHOOSE_MEANING, so this is a safe fallback
                // when a word doesn't have enough data for the rolled type
                // (e.g. no antonyms) — keeps the quiz at a full 10 questions.
                ?: buildQuestion(QuizQuestionType.CHOOSE_MEANING, word, distractorPool, languageCode, random)

            if (question != null && word.id !in usedWordIds) {
                questions += question
                usedWordIds += word.id
                attemptsWithoutProgress = 0
            } else {
                attemptsWithoutProgress++
            }
        }

        return questions
    }

    /** Builds one question of [type] about [word], or null when the word lacks what it needs. */
    fun buildFor(
        type: QuizQuestionType,
        word: WordEntity,
        pool: List<WordEntity>,
        languageCode: String,
        random: Random
    ): QuizQuestion? = buildQuestion(type, word, pool.distinctBy { it.id }, languageCode, random)

    private fun buildQuestion(
        type: QuizQuestionType,
        word: WordEntity,
        pool: List<WordEntity>,
        requestedLanguage: String,
        random: Random
    ): QuizQuestion? {
        // Meanings are shown in the learner's language only when this word (and the wrong answers)
        // have a hand-written translation; otherwise every option is in English, never a mix.
        val languageCode = if (requestedLanguage != "en" && word.hasRegional(requestedLanguage)) requestedLanguage else "en"
        val otherWords = pool.filter {
            it.id != word.id && !it.word.equals(word.word, ignoreCase = true) &&
                (languageCode == "en" || it.hasRegional(languageCode))
        }
        if (otherWords.size < OPTIONS_PER_QUESTION - 1) return null

        return when (type) {
            QuizQuestionType.CHOOSE_MEANING -> {
                val correct = word.meaningFor(languageCode)
                val distractors = otherWords.map { it.meaningFor(languageCode) }
                    .filter { it != correct }.distinct().shuffled(random).take(3)
                if (distractors.size < 3) return null
                mcq(
                    word, type,
                    prompt = "What does \"${word.word}\" mean?",
                    correctText = correct,
                    distractorTexts = distractors,
                    explanation = "\"${word.word}\" means: $correct",
                    random = random
                )
            }

            QuizQuestionType.IDENTIFY_WORD_FROM_MEANING -> {
                val correct = word.word
                val distractors = otherWords.map { it.word }.distinct().shuffled(random).take(3)
                if (distractors.size < 3) return null
                mcq(
                    word, type,
                    prompt = "Which word means: \"${word.meaningFor(languageCode)}\"?",
                    correctText = correct,
                    distractorTexts = distractors,
                    explanation = "\"${word.word}\" means: ${word.meaningFor(languageCode)}",
                    random = random
                )
            }

            QuizQuestionType.FIND_SYNONYM -> {
                val synonym = word.synonymList.randomOrNull(random) ?: return null
                val distractors = otherWords.flatMap { it.synonymList.ifEmpty { listOf(it.word) } }
                    .filter { it != synonym }.distinct().shuffled(random).take(3)
                if (distractors.size < 3) return null
                mcq(
                    word, type,
                    prompt = "Which word is a synonym of \"${word.word}\"?",
                    correctText = synonym,
                    distractorTexts = distractors,
                    explanation = "\"$synonym\" is a synonym of \"${word.word}\".",
                    random = random
                )
            }

            QuizQuestionType.FIND_ANTONYM -> {
                val antonym = word.antonymList.randomOrNull(random) ?: return null
                val distractors = otherWords.flatMap { it.antonymList.ifEmpty { listOf(it.word) } }
                    .filter { it != antonym }.distinct().shuffled(random).take(3)
                if (distractors.size < 3) return null
                mcq(
                    word, type,
                    prompt = "Which word is an antonym of \"${word.word}\"?",
                    correctText = antonym,
                    distractorTexts = distractors,
                    explanation = "\"$antonym\" is an antonym of \"${word.word}\".",
                    random = random
                )
            }

            QuizQuestionType.FILL_IN_BLANK -> {
                if (!word.hasExample) return null
                val blanked = blankOutWord(word.exampleSimple, word.word) ?: return null
                val distractors = otherWords.map { it.word }.distinct().shuffled(random).take(3)
                if (distractors.size < 3) return null
                mcq(
                    word, type,
                    prompt = "Fill in the blank: $blanked",
                    correctText = word.word,
                    distractorTexts = distractors,
                    explanation = "The complete sentence is: ${word.exampleSimple}",
                    random = random
                )
            }

            QuizQuestionType.IDENTIFY_SPELLING -> {
                if (word.word.contains(' ')) return null
                val misspellings = misspellingsOf(word.word, random).take(3)
                if (misspellings.size < 3) return null
                mcq(
                    word, type,
                    prompt = "Which spelling is correct?",
                    correctText = word.word,
                    distractorTexts = misspellings,
                    explanation = "The correct spelling is \"${word.word}\".",
                    random = random
                )
            }

            QuizQuestionType.MATCH_WORD_MEANING -> {
                val correct = word.meaningFor(languageCode)
                val distractors = otherWords.map { it.meaningFor(languageCode) }
                    .filter { it != correct }.distinct().shuffled(random).take(3)
                if (distractors.size < 3) return null
                mcq(
                    word, type,
                    prompt = "Match \"${word.word}\" with its correct meaning.",
                    correctText = correct,
                    distractorTexts = distractors,
                    explanation = "\"${word.word}\" matches: $correct",
                    random = random
                )
            }

            QuizQuestionType.IDENTIFY_PART_OF_SPEECH -> {
                val correct = word.partOfSpeech
                val distractors = (otherWords.map { it.partOfSpeech } + FALLBACK_PARTS_OF_SPEECH)
                    .filter { it != correct }.distinct().shuffled(random).take(3)
                if (distractors.size < 3) return null
                mcq(
                    word, type,
                    prompt = "What part of speech is \"${word.word}\"?",
                    correctText = correct,
                    distractorTexts = distractors,
                    explanation = "\"${word.word}\" is a $correct.",
                    random = random
                )
            }

            QuizQuestionType.CHOOSE_CORRECT_SENTENCE -> {
                // Simplification (documented in docs/TESTING_REPORT.md): instead of
                // generating plausible *misuses* of the target word, the distractor
                // sentences are other words' correct sentences, which simply don't
                // contain the target word — still a genuine, unambiguous discrimination task.
                if (!word.hasExample) return null
                val correct = word.exampleSimple
                val distractors = otherWords.map { it.exampleSimple }
                    .filter { it.isNotBlank() && it != correct && !it.contains(word.word, ignoreCase = true) }
                    .distinct().shuffled(random).take(3)
                if (distractors.size < 3) return null
                mcq(
                    word, type,
                    prompt = "Which sentence correctly uses the word \"${word.word}\"?",
                    correctText = correct,
                    distractorTexts = distractors,
                    explanation = correct,
                    random = random
                )
            }

            QuizQuestionType.TRANSLATE_MEANING -> {
                val targetLanguage = if (languageCode == "en") "ta" else languageCode
                if (!word.hasRegional(targetLanguage)) return null
                val correct = word.meaningFor(targetLanguage)
                val distractors = otherWords.filter { it.hasRegional(targetLanguage) }.map { it.meaningFor(targetLanguage) }
                    .filter { it != correct }.distinct().shuffled(random).take(3)
                if (distractors.size < 3) return null
                mcq(
                    word, type,
                    prompt = "Translate the meaning of \"${word.word}\".",
                    correctText = correct,
                    distractorTexts = distractors,
                    explanation = "\"${word.word}\" translates to: $correct",
                    random = random
                )
            }
        }
    }

    private fun mcq(
        word: WordEntity,
        type: QuizQuestionType,
        prompt: String,
        correctText: String,
        distractorTexts: List<String>,
        explanation: String,
        random: Random
    ): QuizQuestion {
        val correctOption = QuizOption(id = "correct", text = correctText)
        val distractorOptions = distractorTexts.mapIndexed { index, text ->
            QuizOption(id = "distractor_$index", text = text)
        }
        val options = (listOf(correctOption) + distractorOptions).shuffled(random)
        return QuizQuestion(
            wordId = word.id,
            type = type,
            prompt = prompt,
            options = options,
            correctOptionId = correctOption.id,
            explanation = explanation,
            source = word
        )
    }

    /** Replaces the first occurrence of [word] in [sentence] with a blank, case-insensitively. */
    private fun blankOutWord(sentence: String, word: String): String? {
        val index = sentence.indexOf(word, ignoreCase = true)
        if (index < 0) return null
        return sentence.substring(0, index) + "_____" + sentence.substring(index + word.length)
    }

    /** Generates up to a handful of plausible wrong spellings: a swapped pair of
     *  adjacent letters, a doubled letter, and a dropped letter — enough variety
     *  that they don't repeat and don't look identical to the correct spelling. */
    private fun misspellingsOf(word: String, random: Random): List<String> {
        if (word.length < 3) return emptyList()
        val results = linkedSetOf<String>()

        // Swap two adjacent letters.
        (0 until word.length - 1).shuffled(random).forEach { i ->
            if (results.size >= 5) return@forEach
            val chars = word.toCharArray()
            val tmp = chars[i]; chars[i] = chars[i + 1]; chars[i + 1] = tmp
            results += String(chars)
        }
        // Double a letter.
        (0 until word.length).shuffled(random).forEach { i ->
            if (results.size >= 5) return@forEach
            results += word.substring(0, i + 1) + word[i] + word.substring(i + 1)
        }
        // Drop a letter.
        (0 until word.length).shuffled(random).forEach { i ->
            if (results.size >= 5) return@forEach
            results += word.substring(0, i) + word.substring(i + 1)
        }

        return results.filter { it != word && it.isNotBlank() }.toList()
    }

    private val FALLBACK_PARTS_OF_SPEECH =
        listOf("noun", "verb", "adjective", "adverb", "preposition", "idiom", "phrasal verb")
}

private fun <T> List<T>.randomOrNull(random: Random): T? = if (isEmpty()) null else this[random.nextInt(size)]
