package com.wordnest.dailyvocabulary.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.wordnest.dailyvocabulary.data.local.dao.DailyPlanDao
import com.wordnest.dailyvocabulary.data.local.dao.ServedDao
import com.wordnest.dailyvocabulary.data.local.dao.TranslationDao
import com.wordnest.dailyvocabulary.data.local.entity.DailyPlanEntity
import com.wordnest.dailyvocabulary.data.local.entity.ServedItemEntity
import com.wordnest.dailyvocabulary.data.local.entity.TranslationEntity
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
        WeeklyChallengeEntity::class,
        ServedItemEntity::class,
        DailyPlanEntity::class,
        TranslationEntity::class
    ],
    version = 3,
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
    abstract fun servedDao(): ServedDao
    abstract fun dailyPlanDao(): DailyPlanDao
    abstract fun translationDao(): TranslationDao

    companion object {
        private const val DATABASE_NAME = "wordnest.db"

        /** Version 2 adds the never-repeat history, the per-day plan and the translation cache.
         *  Nothing existing is touched, so streaks, progress and bookmarks survive the update. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `served_items` (`kind` TEXT NOT NULL, `itemKey` TEXT NOT NULL, " +
                        "`servedDate` TEXT NOT NULL, PRIMARY KEY(`kind`, `itemKey`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `daily_plan` (`dateIso` TEXT NOT NULL, `slot` TEXT NOT NULL, " +
                        "`position` INTEGER NOT NULL, `itemKey` TEXT NOT NULL, PRIMARY KEY(`dateIso`, `slot`, `position`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `translations` (`sourceText` TEXT NOT NULL, `lang` TEXT NOT NULL, " +
                        "`translated` TEXT NOT NULL, PRIMARY KEY(`sourceText`, `lang`))"
                )
            }
        }

        /** Version 3 adds a second meaning for idioms and phrasal verbs. One new nullable column;
         *  no row is changed, so history, quiz results and My Words are kept. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `words` ADD COLUMN `meaningAlt` TEXT")
            }
        }

        @Volatile
        private var instance: WordNestDatabase? = null

        fun getInstance(context: Context): WordNestDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    WordNestDatabase::class.java,
                    DATABASE_NAME
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { instance = it }
            }
    }
}
