package com.example.offbyone.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Immutable
data class ManifestInfo(
    val version: Int,
    val generatedAt: String,
    val totalProblems: Int,
    val totalVerifiedPythonJudges: Int,
    val totalRoadmaps: Int,
    val totalPatternDrills: Int,
    val totalParsonsDrills: Int,
    val syncedAt: Long
)

@Immutable
data class ProblemSummary(
    val id: Int,
    val slug: String,
    val title: String,
    val difficulty: String,
    val pattern: String,
    val topics: List<String>,
    val acceptanceRate: Double?,
    val hasPythonJudge: Boolean,
    val detailPath: String
)

@Immutable
data class RandomProblemsBatch(
    val totalAvailable: Int,
    val problems: List<ProblemSummary>,
    val isOfflineFallback: Boolean = false
)

@Immutable
data class ProblemDetail(
    val id: Int,
    val slug: String,
    val title: String,
    val difficulty: String,
    val pattern: String,
    val topics: List<String>,
    val hasPythonJudge: Boolean,
    val statementMd: String,
    val constraintsMd: String,
    val optimalTimeComplexity: String?, // null when "Unknown" or blank
    val optimalSpaceComplexity: String?, // null when "Unknown" or blank
    val hints: List<ProblemHint>,
    val starterPython: String?,
    val starterJava: String?,
    val starterCpp: String?,
    val exampleTestCases: List<TestCaseItem>,
    val hiddenTestCases: List<TestCaseItem>,
    val solutions: List<ProblemSolution>,
    val similarSlugs: List<String>,
    val isStale: Boolean = false
)

@Immutable
@Serializable
data class ProblemHint(
    val level: Int = 0,
    val label: String = "",
    val text: String = ""
)

@Immutable
@Serializable
data class TestCaseItem(
    val index: Int = 0, // Identified by list position, not API order field
    val stdin: String = "",
    val expectedStdout: String = ""
)

@Immutable
@Serializable
data class ProblemSolution(
    val approach: String = "",
    val language: String = "",
    val code: String = "",
    val timeComplexity: String? = null,
    val spaceComplexity: String? = null,
    val explanationMd: String = ""
)

@Immutable
data class Roadmap(
    val id: String,
    val title: String,
    val audience: String,
    val description: String,
    val modules: List<RoadmapModule>
)

@Immutable
data class RoadmapModule(
    val roadmapId: String,
    val moduleId: String,
    val title: String,
    val pattern: String,
    val order: Int,
    val conceptCardMd: String,
    val keyTemplatesMd: String,
    val problemSlugs: List<String>,
    val batchSize: Int = 8,
    val totalProblemCount: Int = problemSlugs.size,
    val hasMoreProblems: Boolean = false
)

@Immutable
data class RoadmapTopicSession(
    val roadmapId: String,
    val moduleId: String,
    val pattern: String,
    val audience: String,
    val seed: String,
    val nextOffset: Int,
    val extraSlugs: List<String>,
    val hasMore: Boolean,
    val updatedAt: Long = 0L
)

@Immutable
data class RoadmapBatchLoadResult(
    val addedSlugs: List<String>,
    val allExtraSlugs: List<String>,
    val hasMore: Boolean,
    val nextOffset: Int,
    val failedDetailSlugs: List<String> = emptyList()
)

@Immutable
data class PatternSprintDrill(
    val id: String,
    val problemSlug: String,
    val title: String,
    val difficulty: String,
    val promptSummaryMd: String,
    val constraintsMd: String,
    val options: List<String>,
    val correctPattern: String,
    val correctTimeComplexity: String,
    val correctSpaceComplexity: String,
    val explanation: String
)

@Immutable
data class ParsonsDrill(
    val id: String,
    val problemSlug: String,
    val title: String,
    val difficulty: String,
    val pattern: String,
    val language: String,
    val promptSummaryMd: String,
    val blocks: List<ParsonsBlock>,
    val correctOrder: List<String>
)

@Immutable
@Serializable
data class ParsonsBlock(
    val id: String = "",
    val code: String = "",
    val indentLevel: Int = 0
)

@Immutable
data class DailyChallenge(
    val date: String,
    val problemSlug: String,
    val title: String,
    val difficulty: String,
    val pattern: String,
    val isOfflineFallback: Boolean = false
)

enum class ProblemStatus(val storageValue: String) {
    UNSEEN("unseen"),
    ATTEMPTED("attempted"),
    SOLVED("solved");

    companion object {
        fun fromStorage(value: String?): ProblemStatus =
            entries.firstOrNull { it.storageValue == value } ?: UNSEEN
    }
}

@Immutable
data class UserProgress(
    val slug: String,
    val status: ProblemStatus = ProblemStatus.UNSEEN,
    val isBookmarked: Boolean = false,
    val notesMd: String = "",
    val fsrsStability: Double = 0.0,
    val fsrsDifficulty: Double = 0.0,
    val fsrsReps: Int = 0,
    val fsrsLapses: Int = 0,
    val lastReviewedAt: Long? = null,
    val nextReviewAt: Long? = null,
    val lastSolvedAt: Long? = null,
    val updatedAt: Long = 0L
)

sealed interface SyncState {
    data object Idle : SyncState
    data class Syncing(val message: String = "Syncing catalog…") : SyncState
    data class Success(val upToDate: Boolean, val totalProblems: Int) : SyncState
    data class Error(val message: String, val hasCachedCatalog: Boolean) : SyncState
}

@Immutable
data class ModuleDownloadProgress(
    val roadmapId: String,
    val moduleId: String,
    val completed: Int,
    val total: Int,
    val isRunning: Boolean,
    val error: String? = null
)
