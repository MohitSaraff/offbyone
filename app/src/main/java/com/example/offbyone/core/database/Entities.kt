package com.example.offbyone.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "problem_summaries",
    indices = [
        Index(value = ["difficulty"]),
        Index(value = ["pattern"]),
        Index(value = ["hasPythonJudge"]),
        Index(value = ["id"]),
        Index(value = ["apiId"])
    ]
)
data class ProblemSummaryEntity(
    @PrimaryKey val slug: String,
    val id: Int,
    val title: String,
    val difficulty: String,
    val pattern: String,
    val topicsJson: String,
    val topicsSearchable: String,
    val acceptanceRate: Double?,
    val hasPythonJudge: Boolean,
    val detailPath: String,
    @ColumnInfo(defaultValue = "NULL")
    val apiId: Int? = null,
    @ColumnInfo(defaultValue = "NULL")
    val difficultyScore: Int? = null,
    @ColumnInfo(defaultValue = "NULL")
    val estimatedMinutes: Int? = null,
    @ColumnInfo(defaultValue = "NULL")
    val interviewFrequency: Int? = null,
    @ColumnInfo(defaultValue = "''")
    val verificationStatus: String = "",
    @ColumnInfo(defaultValue = "''")
    val dataQualityStatus: String = "",
    @ColumnInfo(defaultValue = "'[]'")
    val qualityFlagsJson: String = "[]"
)

@Fts4(contentEntity = ProblemSummaryEntity::class)
@Entity(tableName = "problem_summaries_fts")
data class ProblemSummaryFtsEntity(
    val title: String,
    val pattern: String,
    val topicsSearchable: String
)

@Entity(tableName = "problem_details")
data class ProblemDetailEntity(
    @PrimaryKey val slug: String,
    val id: Int,
    val title: String,
    val difficulty: String,
    val pattern: String,
    val topicsJson: String,
    val hasPythonJudge: Boolean,
    val statementMd: String,
    val constraintsMd: String,
    val optimalTimeComplexity: String,
    val optimalSpaceComplexity: String,
    val hintsJson: String,
    val starterPython: String?,
    val starterJava: String?,
    val starterCpp: String?,
    val exampleTestCasesJson: String,
    val hiddenTestCasesJson: String,
    val solutionsJson: String,
    val similarSlugsJson: String,
    val isStale: Boolean,
    val fetchedAt: Long,
    @ColumnInfo(defaultValue = "NULL")
    val apiId: Int? = null,
    @ColumnInfo(defaultValue = "NULL")
    val difficultyScore: Int? = null,
    @ColumnInfo(defaultValue = "NULL")
    val estimatedMinutes: Int? = null,
    @ColumnInfo(defaultValue = "NULL")
    val interviewFrequency: Int? = null,
    @ColumnInfo(defaultValue = "''")
    val verificationStatus: String = "",
    @ColumnInfo(defaultValue = "''")
    val dataQualityStatus: String = "",
    @ColumnInfo(defaultValue = "'[]'")
    val qualityFlagsJson: String = "[]",
    @ColumnInfo(defaultValue = "NULL")
    val qualityChecksJson: String? = null,
    @ColumnInfo(defaultValue = "NULL")
    val smartContextJson: String? = null
)

@Entity(tableName = "roadmaps")
data class RoadmapEntity(
    @PrimaryKey val id: String,
    val title: String,
    val audience: String,
    val description: String
)

@Entity(
    tableName = "roadmap_modules",
    primaryKeys = ["roadmapId", "moduleId"],
    indices = [Index(value = ["roadmapId", "orderIndex"])]
)
data class RoadmapModuleEntity(
    val roadmapId: String,
    val moduleId: String,
    val title: String,
    val pattern: String,
    val orderIndex: Int,
    val conceptCardMd: String,
    val keyTemplatesMd: String,
    val problemSlugsJson: String,
    @ColumnInfo(defaultValue = "8")
    val batchSize: Int = 8,
    @ColumnInfo(defaultValue = "0")
    val totalProblemCount: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val hasMoreProblems: Boolean = false
)

@Entity(
    tableName = "roadmap_topic_sessions",
    primaryKeys = ["roadmapId", "moduleId"]
)
data class RoadmapTopicSessionEntity(
    val roadmapId: String,
    val moduleId: String,
    val pattern: String,
    val audience: String,
    val seed: String,
    val nextOffset: Int,
    val extraSlugsJson: String,
    val hasMore: Boolean,
    val updatedAt: Long
)

@Entity(tableName = "pattern_drills")
data class PatternSprintEntity(
    @PrimaryKey val id: String,
    val problemSlug: String,
    val title: String,
    val difficulty: String,
    val promptSummaryMd: String,
    val constraintsMd: String,
    val optionsJson: String,
    val correctPattern: String,
    val correctTimeComplexity: String,
    val correctSpaceComplexity: String,
    val explanation: String
)

@Entity(tableName = "parsons_drills")
data class ParsonsEntity(
    @PrimaryKey val id: String,
    val problemSlug: String,
    val title: String,
    val difficulty: String,
    val pattern: String,
    val language: String,
    val promptSummaryMd: String,
    val blocksJson: String,
    val correctOrderJson: String
)

@Entity(tableName = "daily_challenges")
data class DailyChallengeEntity(
    @PrimaryKey val date: String,
    val problemSlug: String,
    val title: String,
    val difficulty: String,
    val pattern: String,
    val cachedAt: Long
)

@Entity(tableName = "manifest_metadata")
data class ManifestMetadataEntity(
    @PrimaryKey val id: Int = 1,
    val version: Int,
    val generatedAt: String,
    val totalProblems: Int,
    val totalVerifiedPythonJudges: Int,
    val totalRoadmaps: Int,
    val totalPatternDrills: Int,
    val totalParsonsDrills: Int,
    val syncedAt: Long
)

@Entity(
    tableName = "user_progress",
    indices = [
        Index(value = ["nextReviewAt"]),
        Index(value = ["apiId"])
    ]
)
data class UserProgressEntity(
    @PrimaryKey val slug: String,
    val status: String, // "unseen", "attempted", "solved"
    val isBookmarked: Boolean,
    val notesMd: String,
    val fsrsStability: Double,
    val fsrsDifficulty: Double,
    val fsrsReps: Int,
    val fsrsLapses: Int,
    val lastReviewedAt: Long?,
    val nextReviewAt: Long?,
    val lastSolvedAt: Long?,
    @ColumnInfo(defaultValue = "0")
    val updatedAt: Long = 0L,
    @ColumnInfo(defaultValue = "NULL")
    val apiId: Int? = null
)

@Entity(
    tableName = "code_drafts",
    primaryKeys = ["slug", "language"]
)
data class CodeDraftEntity(
    val slug: String,
    val language: String,
    val code: String,
    val updatedAt: Long
)

@Entity(
    tableName = "attempt_logs",
    indices = [Index(value = ["slug"]), Index(value = ["epochDay"])]
)
data class AttemptLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val slug: String,
    val mode: String, // "run", "submit", "mock", "practice_mark"
    val verdict: String, // "AC", "WA", "TLE", "RE", "CE", "RUN"
    val passed: Int,
    val total: Int,
    val runtimeMs: Long,
    val epochDay: Long,
    val createdAt: Long
)

@Entity(tableName = "mock_sessions")
data class MockSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val problemSlugsJson: String,
    val durationMinutes: Int,
    val startedAt: Long,
    val completedAt: Long?,
    val solvedCount: Int
)
