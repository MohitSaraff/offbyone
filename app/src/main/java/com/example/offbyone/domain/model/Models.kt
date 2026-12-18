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
data class HealthInfo(
    val status: String,
    val datasetLoaded: Boolean,
    val datasetVersion: Int,
    val totalProblems: Int,
    val smartContextComplete: Boolean
)

@Immutable
data class ApiManifest(
    val apiVersion: String,
    val datasetVersion: Int,
    val generatedAt: String,
    val totalProblems: Int,
    val difficultyCounts: Map<String, Int>,
    val topicTaxonomy: List<TopicTaxonomyItem>,
    val patternTaxonomy: List<PatternTaxonomyItem>,
    val relatedPatternPairs: List<List<String>>,
    val roadmapSummaries: List<ApiRoadmapSummary>
)

@Immutable
data class TopicTaxonomyItem(
    val name: String,
    val slug: String,
    val problemCount: Int
)

@Immutable
data class PatternTaxonomyItem(
    val id: String,
    val label: String,
    val interviewFrequency: Int,
    val interviewFrequencyBasis: String,
    val problemCount: Int,
    val difficultyCounts: Map<String, Int>
)

@Immutable
data class ApiRoadmapSummary(
    val id: String,
    val title: String,
    val audience: String,
    val modulesCount: Int
)

@Immutable
data class ProblemsPage(
    val total: Int,
    val limit: Int,
    val nextCursor: String?,
    val problems: List<ProblemSummary>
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
    val detailPath: String,
    val apiId: Int? = null,
    val difficultyScore: Int? = null,
    val estimatedMinutes: Int? = null,
    val interviewFrequency: Int? = null,
    val verificationStatus: String = "",
    val dataQualityStatus: String = "",
    val qualityFlags: List<String> = emptyList()
) {
    val effectiveApiId: Int?
        get() = apiId?.takeIf { it > 0 }
}

@Immutable
data class RandomProblemsBatch(
    val totalAvailable: Int,
    val problems: List<ProblemSummary>,
    val isOfflineFallback: Boolean = false
)

@Immutable
@Serializable
data class ProblemQualityChecks(
    val statement: String = "",
    val difficulty: String = "",
    val pattern: String = "",
    val topics: String = "",
    val solution: String = "",
    val complexity: String = "",
    val pythonJudge: String = "",
    val sourceContent: String = ""
)

@Immutable
@Serializable
data class ProblemSmartContext(
    val warmupId: Int? = null,
    val nextHarderIds: List<Int> = emptyList(),
    val smartHint: String? = null,
    val commonTrap: String? = null,
    val patternTags: List<String> = emptyList(),
    val relationBasis: String? = null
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
    val isStale: Boolean = false,
    val apiId: Int? = null,
    val difficultyScore: Int? = null,
    val estimatedMinutes: Int? = null,
    val interviewFrequency: Int? = null,
    val verificationStatus: String = "",
    val dataQualityStatus: String = "",
    val qualityFlags: List<String> = emptyList(),
    val qualityChecks: ProblemQualityChecks? = null,
    val smartContext: ProblemSmartContext? = null
) {
    val effectiveApiId: Int?
        get() = (apiId ?: id).takeIf { it > 0 }
}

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
data class TopicRoadmap(
    val topicId: String,
    val topicLabel: String,
    val learnCore: LearnCoreStage,
    val practiceMedium: PracticeMediumStage,
    val hardGauntlet: HardGauntletStage,
    val bossMix: BossMixStage,
    val masteryPercent: Int,
    val coreComplete: Boolean,
    val hardRemaining: Int
)

@Immutable
data class LearnCoreStage(
    val title: String,
    val problemIds: List<Int>,
    val completed: Int,
    val total: Int,
    val complete: Boolean,
    val guidanceMd: String,
    val keyTemplatesMd: String
)

@Immutable
data class PracticeMediumStage(
    val title: String,
    val problemIds: List<Int>,
    val completed: Int,
    val total: Int,
    val returned: Int,
    val nextOffset: Int?
)

@Immutable
data class HardGauntletStage(
    val title: String,
    val unlocked: Boolean,
    val problemIds: List<Int>,
    val completed: Int,
    val total: Int,
    val remainingCount: Int
)

@Immutable
data class BossMixStage(
    val title: String,
    val unlocked: Boolean,
    val patterns: List<String>,
    val problemIds: List<Int>,
    val completed: Int,
    val total: Int,
    val remainingCount: Int
)

@Immutable
data class HardSetPage(
    val mode: String,
    val topic: String,
    val patterns: List<PatternOption>,
    val totalAvailable: Int,
    val returned: Int,
    val nextOffset: Int?,
    val problems: List<HardSetProblem>
)

@Immutable
data class HardSetProblem(
    val id: Int,
    val slug: String,
    val title: String,
    val difficulty: String,
    val primaryPattern: String,
    val difficultyScore: Int?,
    val estimatedMinutes: Int?,
    val timeTargetMinutes: Int?,
    val interviewFrequency: Int?,
    val tier: String?,
    val patternTwist: List<String>,
    val whyRecommended: String?
)

@Immutable
data class SmartAnalysis(
    val solvedCount: Int,
    val topicMastery: List<TopicMasteryItem>,
    val patternMastery: List<PatternMasteryItem>,
    val weakestPatterns: List<WeakestPatternItem>,
    val currentReadinessTier: String,
    val topRecommendations: List<SmartRecommendation>
)

@Immutable
data class TopicMasteryItem(
    val topic: String,
    val masteryPercent: Int,
    val solved: Int,
    val total: Int
)

@Immutable
data class PatternMasteryItem(
    val id: String,
    val label: String,
    val masteryPercent: Int,
    val solved: Int,
    val total: Int
)

@Immutable
data class WeakestPatternItem(
    val id: String,
    val label: String,
    val masteryPercent: Int,
    val solved: Int,
    val total: Int,
    val skippedTiers: List<String>
)

@Immutable
data class SmartRecommendation(
    val id: Int,
    val slug: String,
    val title: String,
    val difficulty: String,
    val primaryPattern: String,
    val difficultyScore: Int?,
    val estimatedMinutes: Int?,
    val whyRecommended: String
)

@Immutable
data class PatternOption(
    val id: String,
    val label: String
)

@Immutable
data class DynamicPatternSprintBatch(
    val seed: String,
    val totalAvailable: Int,
    val items: List<DynamicPatternSprintItem>
)

@Immutable
data class DynamicPatternSprintItem(
    val id: Int,
    val title: String,
    val difficulty: String,
    val options: List<PatternOption>,
    val correctPattern: String
)

@Immutable
data class DynamicParsonsBatch(
    val totalAvailable: Int,
    val items: List<DynamicParsonsItem>
)

@Immutable
data class DynamicParsonsItem(
    val id: String,
    val problemId: Int,
    val title: String,
    val difficulty: String,
    val pattern: String,
    val language: String,
    val promptSummaryMd: String,
    val blocks: List<ParsonsBlock>,
    val correctOrder: List<String>? = null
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
data class DailyBonusProblem(
    val apiId: Int,
    val slug: String,
    val title: String,
    val difficulty: String,
    val primaryPattern: String,
    val difficultyScore: Int? = null,
    val estimatedMinutes: Int? = null
)

@Immutable
data class DailyChallenge(
    val date: String,
    val problemSlug: String,
    val title: String,
    val difficulty: String,
    val pattern: String,
    val isOfflineFallback: Boolean = false,
    val apiId: Int? = null,
    val difficultyScore: Int? = null,
    val estimatedMinutes: Int? = null,
    val hardBonus: DailyBonusProblem? = null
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
    val apiId: Int? = null,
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
