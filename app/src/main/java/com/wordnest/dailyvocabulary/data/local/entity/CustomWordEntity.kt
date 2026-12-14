package com.wordnest.dailyvocabulary.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A word the user added themselves (section 16: Personal vocabulary notebook). */
@Entity(tableName = "custom_words")
data class CustomWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val word: String,
    val meaningEnglish: String,
    val meaningRegional: String? = null,
    val note: String? = null,
    val createdAt: Long
)
