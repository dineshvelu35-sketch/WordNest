package com.wordnest.dailyvocabulary.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val wordId: Int,
    val note: String? = null,
    val isFavourite: Boolean = false,
    val addedAt: Long
)
