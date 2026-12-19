package com.wordnest.dailyvocabulary.data.local.entity

import androidx.room.Entity

/**
 * Everything the app has ever shown as "new" content: daily words, flashcards, idioms, phrasal
 * verbs and quiz questions. A key is never picked again while unused content is left, which is
 * what keeps the daily content unique for years (see docs/WORDNET_IMPORT_REPORT.md).
 *
 * [kind] is one of [ServedKind]; [itemKey] is a word id, or "TYPE:wordId" for quiz questions.
 */
@Entity(tableName = "served_items", primaryKeys = ["kind", "itemKey"])
data class ServedItemEntity(
    val kind: String,
    val itemKey: String,
    val servedDate: String
)

object ServedKind {
    const val WORD = "WORD"
    const val IDIOM = "IDIOM"
    const val PHRASAL = "PHRASAL"
    const val QUESTION = "QUESTION"
}

/**
 * What a given day shows, fixed the first time that day is opened, so the words and quiz stay the
 * same all day even if the app is closed and reopened.
 */
@Entity(tableName = "daily_plan", primaryKeys = ["dateIso", "slot", "position"])
data class DailyPlanEntity(
    val dateIso: String,
    val slot: String,
    val position: Int,
    val itemKey: String
)

object PlanSlot {
    const val WORDS = "WORDS"
    const val IDIOM = "IDIOM"
    const val PHRASAL = "PHRASAL"
    const val QUIZ = "QUIZ"

    /** Which of a day's words are revision words (every new word of the level was already shown). */
    const val REVIEW = "REVIEW"
}

/** On-device translations, cached so a meaning is translated once per language. */
@Entity(tableName = "translations", primaryKeys = ["sourceText", "lang"])
data class TranslationEntity(
    val sourceText: String,
    val lang: String,
    val translated: String
)
