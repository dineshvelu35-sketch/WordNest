package com.wordnest.dailyvocabulary.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.wordnest.dailyvocabulary.data.local.entity.BookmarkEntity
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
    @Upsert
    suspend fun upsert(bookmark: BookmarkEntity)

    @Delete
    suspend fun delete(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE wordId = :wordId")
    suspend fun deleteByWordId(wordId: Int)

    @Query("SELECT * FROM bookmarks WHERE wordId = :wordId")
    suspend fun get(wordId: Int): BookmarkEntity?

    @Query("SELECT * FROM bookmarks")
    suspend fun getAllOnce(): List<BookmarkEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE wordId = :wordId)")
    fun observeIsBookmarked(wordId: Int): Flow<Boolean>

    @Query(
        """
        SELECT words.* FROM words
        INNER JOIN bookmarks ON bookmarks.wordId = words.id
        ORDER BY bookmarks.addedAt DESC
        """
    )
    fun observeBookmarkedWords(): Flow<List<WordEntity>>

    @Query(
        """
        SELECT words.* FROM words
        INNER JOIN bookmarks ON bookmarks.wordId = words.id
        WHERE bookmarks.isFavourite = 1
        ORDER BY bookmarks.addedAt DESC
        """
    )
    fun observeFavouriteWords(): Flow<List<WordEntity>>
}
