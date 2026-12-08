package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ShayariEntity::class,
        UserProfileEntity::class,
        PoeticEvaluationEntity::class,
        SemanticSearchLogEntity::class,
        ContentTranslationEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun shayariDao(): ShayariDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE shayari_posts ADD COLUMN category TEXT NOT NULL DEFAULT 'love'")
                db.execSQL("ALTER TABLE shayari_posts ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS poetic_evaluations (
                        id TEXT NOT NULL PRIMARY KEY,
                        shayariId TEXT NOT NULL,
                        excerpt TEXT NOT NULL,
                        language TEXT NOT NULL,
                        publishReady INTEGER NOT NULL,
                        meterValid INTEGER NOT NULL,
                        originalityPass INTEGER NOT NULL,
                        category TEXT NOT NULL,
                        mood TEXT NOT NULL,
                        recommendedStyle TEXT NOT NULL,
                        imageryScore INTEGER NOT NULL,
                        rhythmScore INTEGER NOT NULL,
                        emotionalDepthScore INTEGER NOT NULL,
                        originalityScore INTEGER NOT NULL,
                        overallScore INTEGER NOT NULL,
                        verdict TEXT NOT NULL,
                        rationale TEXT NOT NULL,
                        improvementTipsJoined TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS semantic_search_logs (
                        id TEXT NOT NULL PRIMARY KEY,
                        query TEXT NOT NULL,
                        matchCount INTEGER NOT NULL,
                        topMatchId TEXT NOT NULL,
                        topMatchScore INTEGER NOT NULL,
                        summary TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS content_translations (
                        shayariId TEXT NOT NULL,
                        languageCode TEXT NOT NULL,
                        primaryLanguage TEXT NOT NULL,
                        category TEXT NOT NULL,
                        title TEXT NOT NULL,
                        body TEXT NOT NULL,
                        script TEXT NOT NULL,
                        isMachineTranslated INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        PRIMARY KEY(shayariId, languageCode)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_content_translations_languageCode_category ON content_translations(languageCode, category)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_content_translations_shayariId ON content_translations(shayariId)"
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "shayari_app_database"
                )
                .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
