package com.example.offbyone.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProblemSummaryEntity::class,
        ProblemSummaryFtsEntity::class,
        ProblemDetailEntity::class,
        RoadmapEntity::class,
        RoadmapModuleEntity::class,
        RoadmapTopicSessionEntity::class,
        PatternSprintEntity::class,
        ParsonsEntity::class,
        DailyChallengeEntity::class,
        ManifestMetadataEntity::class,
        UserProgressEntity::class,
        CodeDraftEntity::class,
        AttemptLogEntity::class,
        MockSessionEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun catalogDao(): CatalogDao
    abstract fun userDataDao(): UserDataDao
}
