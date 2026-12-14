package com.wordnest.dailyvocabulary.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.wordnest.dailyvocabulary.data.local.dao.AchievementDao
import com.wordnest.dailyvocabulary.data.local.dao.ActivityDao
import com.wordnest.dailyvocabulary.data.local.dao.BookmarkDao
import com.wordnest.dailyvocabulary.data.local.dao.CustomWordDao
import com.wordnest.dailyvocabulary.data.local.dao.FlashcardCollectionDao
import com.wordnest.dailyvocabulary.data.local.dao.GameHighScoreDao
import com.wordnest.dailyvocabulary.data.local.dao.MistakeDao
import com.wordnest.dailyvocabulary.data.local.dao.ProgressDao
import com.wordnest.dailyvocabulary.data.local.dao.QuizDao
import com.wordnest.dailyvocabulary.data.local.dao.WeeklyChallengeDao
import com.wordnest.dailyvocabulary.data.local.dao.WordDao
import com.wordnest.dailyvocabulary.data.local.dao.WordOfDayDao
import com.wordnest.dailyvocabulary.data.local.entity.AchievementEntity
import com.wordnest.dailyvocabulary.data.local.entity.BookmarkEntity
import com.wordnest.dailyvocabulary.data.local.entity.CustomWordEntity
import com.wordnest.dailyvocabulary.data.local.entity.DailyActivityEntity
import com.wordnest.dailyvocabulary.data.local.entity.FlashcardCollectionEntity
import com.wordnest.dailyvocabulary.data.local.entity.FlashcardCollectionWordEntity
import com.wordnest.dailyvocabulary.data.local.entity.GameHighScoreEntity
import com.wordnest.dailyvocabulary.data.local.entity.MistakeEntity
import com.wordnest.dailyvocabulary.data.local.entity.QuizAttemptEntity
import com.wordnest.dailyvocabulary.data.local.entity.UserWordProgressEntity
import com.wordnest.dailyvocabulary.data.local.entity.WeeklyChallengeEntity
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.data.local.entity.WordOfDayHistoryEntity

/**
 * Single Room database for the whole app. All content is local (section 24:
 * no cloud database, no mandatory accounts) and Auto Backup is allowed
 * (see res/xml/backup_rules.xml) since there is nothing sensitive to exclude.
 *
 * Schema history is exported to app/schemas/ (configured in app/build.gradle.kts)
 * for the migration tests referenced in docs/DATABASE_VALIDATION_REPORT.md.
 * Bump [version] and add a Migration whenever an entity shape changes —
 * never use fallbackToDestructiveMigration in a released build, since that
 * would silently wipe a learner's streak and progress.
 */
@Database(
    entities = [
        WordEntity::class,
        UserWordProgressEntity::class,
        BookmarkEntity::class,
        CustomWordEntity::class,
        MistakeEntity::class,
        QuizAttemptEntity::class,
        AchievementEntity::class,
        DailyActivityEntity::class,
        WordOfDayHistoryEntity::class,
        FlashcardCollectionEntity::class,
        FlashcardCollectionWordEntity::class,
        GameHighScoreEntity::class,
        WeeklyChallengeEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class WordNestDatabase : RoomDatabase() {
    abstract fun wordDao(): WordDao
    abstract fun progressDao(): ProgressDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun customWordDao(): CustomWordDao
    abstract fun mistakeDao(): MistakeDao
    abstract fun quizDao(): QuizDao
    abstract fun achievementDao(): AchievementDao
    abstract fun activityDao(): ActivityDao
    abstract fun wordOfDayDao(): WordOfDayDao
    abstract fun flashcardCollectionDao(): FlashcardCollectionDao
    abstract fun gameHighScoreDao(): GameHighScoreDao
    abstract fun weeklyChallengeDao(): WeeklyChallengeDao

    companion object {
        private const val DATABASE_NAME = "wordnest.db"

        @Volatile
        private var instance: WordNestDatabase? = null

        fun getInstance(context: Context): WordNestDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    WordNestDatabase::class.java,
                    DATABASE_NAME
                ).build().also { instance = it }
            }
    }
}
