package com.wordnest.dailyvocabulary.data.local.entity

import androidx.room.Entity

/**
 * Records which word was featured on which day, so:
 *  - the featured word stays stable all day even after closing the app, and
 *  - it is never repeated until the whole pool has been shown once (section 4).
 */
@Entity(tableName = "word_of_day_history", primaryKeys = ["dateIso"])
data class WordOfDayHistoryEntity(
    val dateIso: String, // yyyy-MM-dd, device-local
    val wordId: Int
)
