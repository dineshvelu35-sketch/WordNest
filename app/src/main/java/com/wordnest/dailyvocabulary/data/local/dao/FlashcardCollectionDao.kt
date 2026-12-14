package com.wordnest.dailyvocabulary.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.wordnest.dailyvocabulary.data.local.entity.FlashcardCollectionEntity
import com.wordnest.dailyvocabulary.data.local.entity.FlashcardCollectionWordEntity
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FlashcardCollectionDao {
    @Insert
    suspend fun insertCollection(collection: FlashcardCollectionEntity): Long

    @Delete
    suspend fun deleteCollection(collection: FlashcardCollectionEntity)

    @Query("SELECT * FROM flashcard_collections ORDER BY createdAt DESC")
    fun observeCollections(): Flow<List<FlashcardCollectionEntity>>

    @Insert
    suspend fun addWordToCollection(crossRef: FlashcardCollectionWordEntity)

    @Query("DELETE FROM flashcard_collection_words WHERE collectionId = :collectionId AND wordId = :wordId")
    suspend fun removeWordFromCollection(collectionId: Long, wordId: Int)

    @Query(
        """
        SELECT words.* FROM words
        INNER JOIN flashcard_collection_words ON flashcard_collection_words.wordId = words.id
        WHERE flashcard_collection_words.collectionId = :collectionId
        """
    )
    fun observeWordsInCollection(collectionId: Long): Flow<List<WordEntity>>
}
