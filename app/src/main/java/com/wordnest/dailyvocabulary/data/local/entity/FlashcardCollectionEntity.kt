package com.wordnest.dailyvocabulary.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "flashcard_collections")
data class FlashcardCollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long
)

@Entity(tableName = "flashcard_collection_words", primaryKeys = ["collectionId", "wordId"])
data class FlashcardCollectionWordEntity(
    val collectionId: Long,
    val wordId: Int
)
