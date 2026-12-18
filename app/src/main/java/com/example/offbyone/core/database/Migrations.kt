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

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE problem_summaries ADD COLUMN apiId INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE problem_summaries ADD COLUMN difficultyScore INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE problem_summaries ADD COLUMN estimatedMinutes INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE problem_summaries ADD COLUMN interviewFrequency INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE problem_summaries ADD COLUMN verificationStatus TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE problem_summaries ADD COLUMN dataQualityStatus TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE problem_summaries ADD COLUMN qualityFlagsJson TEXT NOT NULL DEFAULT '[]'")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_problem_summaries_apiId ON problem_summaries(apiId)")

            db.execSQL("ALTER TABLE problem_details ADD COLUMN apiId INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE problem_details ADD COLUMN difficultyScore INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE problem_details ADD COLUMN estimatedMinutes INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE problem_details ADD COLUMN interviewFrequency INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE problem_details ADD COLUMN verificationStatus TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE problem_details ADD COLUMN dataQualityStatus TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE problem_details ADD COLUMN qualityFlagsJson TEXT NOT NULL DEFAULT '[]'")
            db.execSQL("ALTER TABLE problem_details ADD COLUMN qualityChecksJson TEXT DEFAULT NULL")
            db.execSQL("ALTER TABLE problem_details ADD COLUMN smartContextJson TEXT DEFAULT NULL")

            db.execSQL("ALTER TABLE user_progress ADD COLUMN apiId INTEGER DEFAULT NULL")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_user_progress_nextReviewAt ON user_progress(nextReviewAt)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_user_progress_apiId ON user_progress(apiId)")
        }
    }

    val ALL_MIGRATIONS: Array<Migration> = arrayOf(
        MIGRATION_1_2,
        MIGRATION_2_3,
        MIGRATION_3_4
    )
}
