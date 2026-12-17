package com.example.offbyone.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object DatabaseMigrations {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_user_progress_nextReviewAt ON user_progress(nextReviewAt)"
            )
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE roadmap_modules ADD COLUMN batchSize INTEGER NOT NULL DEFAULT 8"
            )
            db.execSQL(
                "ALTER TABLE roadmap_modules ADD COLUMN totalProblemCount INTEGER NOT NULL DEFAULT 0"
            )
            db.execSQL(
                "ALTER TABLE roadmap_modules ADD COLUMN hasMoreProblems INTEGER NOT NULL DEFAULT 0"
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `roadmap_topic_sessions` (
                    `roadmapId` TEXT NOT NULL,
                    `moduleId` TEXT NOT NULL,
                    `pattern` TEXT NOT NULL,
                    `audience` TEXT NOT NULL,
                    `seed` TEXT NOT NULL,
                    `nextOffset` INTEGER NOT NULL,
                    `extraSlugsJson` TEXT NOT NULL,
                    `hasMore` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`roadmapId`, `moduleId`)
                )
                """.trimIndent()
            )
        }
    }

    val ALL_MIGRATIONS: Array<Migration> = arrayOf(
        MIGRATION_1_2,
        MIGRATION_2_3
    )
}
