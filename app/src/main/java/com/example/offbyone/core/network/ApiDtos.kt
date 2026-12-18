package com.example.offbyone.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// --- Dynamic /api/* DTOs ---

@Serializable
data class HealthIntegrityDto(
    @SerialName("total_problems") val totalProblems: Int = 0,
    @SerialName("index_count_matches") val indexCountMatches: Boolean = false,
    @SerialName("unique_ids") val uniqueIds: Boolean = false,
    @SerialName("unique_slugs") val uniqueSlugs: Boolean = false,
    @SerialName("smart_context_complete") val smartContextComplete: Boolean = false
)

@Serializable
data class HealthDto(
    val status: String = "",
    @SerialName("dataset_loaded") val datasetLoaded: Boolean = false,
    @SerialName("dataset_version") val datasetVersion: Int = 0,
    @SerialName("total_problems") val totalProblemsSnake: Int = 0,
    val version: Int = 0,
    val totalProblems: Int = 0,
    val integrity: HealthIntegrityDto? = null
) {
    val effectiveTotalProblems: Int
        get() = if (totalProblemsSnake > 0) totalProblemsSnake else totalProblems

    val effectiveVersion: Int
        get() = if (datasetVersion > 0) datasetVersion else version
}

@Serializable
data class ApiManifestDto(
    @SerialName("api_version") val apiVersion: String = "",
    @SerialName("dataset_version") val datasetVersion: Int = 0,
    @SerialName("generated_at") val generatedAt: String = "",
    @SerialName("total_problems") val totalProblems: Int = 0,
    @SerialName("difficulty_counts") val difficultyCounts: Map<String, Int> = emptyMap(),
    @SerialName("topic_taxonomy") val topicTaxonomy: List<TopicTaxonomyDto> = emptyList(),
    @SerialName("pattern_taxonomy") val patternTaxonomy: List<PatternTaxonomyDto> = emptyList(),
    @SerialName("related_pattern_pairs") val relatedPatternPairs: List<List<String>> = emptyList(),
    @SerialName("roadmap_summaries") val roadmapSummaries: List<RoadmapSummaryDto> = emptyList()
)

@Serializable
data class TopicTaxonomyDto(
    val name: String = "",
    val slug: String = "",
    @SerialName("problem_count") val problemCount: Int = 0
)

@Serializable
data class PatternTaxonomyDto(
    val id: String = "",
    val label: String = "",
    @SerialName("interview_frequency") val interviewFrequency: Int = 0,
    @SerialName("interview_frequency_basis") val interviewFrequencyBasis: String = "",
    @SerialName("problem_count") val problemCount: Int = 0,
    @SerialName("difficulty_counts") val difficultyCounts: Map<String, Int> = emptyMap()
)

@Serializable
data class RoadmapSummaryDto(
    val id: String = "",
    val title: String = "",
    val audience: String = "student",
    val modules: Int = 0
)

@Serializable
data class ApiProblemsPageDto(
    val total: Int = 0,
    val limit: Int = 20,
    @SerialName("next_cursor") val nextCursor: String? = null,
    val filters: ApiProblemsFilterEchoDto? = null,
    val problems: List<ApiProblemListItemDto> = emptyList()
)

@Serializable
data class ApiProblemsFilterEchoDto(
    val topic: String? = null,
    val pattern: String? = null,
    val difficulty: String? = null,
    val search: String? = null,
    @SerialName("exclude_solved") val excludeSolved: Boolean = false
)

@Serializable
data class ApiProblemListItemDto(
    val id: Int = 0,
    val slug: String = "",
    val title: String = "",
    val difficulty: String = "Easy",
    @SerialName("primary_pattern") val primaryPattern: String = "",
    val pattern: String = "",
    val topics: List<String> = emptyList(),
    @SerialName("difficulty_score") val difficultyScore: Int? = null,
    @SerialName("estimated_minutes") val estimatedMinutes: Int? = null,
    @SerialName("interview_frequency") val interviewFrequency: Int? = null,
    @SerialName("has_python_judge") val hasPythonJudge: Boolean? = null,
    @SerialName("verification_status") val verificationStatus: String? = null,
    @SerialName("data_quality_status") val dataQualityStatus: String? = null,
    @SerialName("quality_flags") val qualityFlags: List<String> = emptyList()
)

@Serializable
data class ApiSmartContextDto(
    @SerialName("warmup_id") val warmupId: Int? = null,
    @SerialName("next_harder_ids") val nextHarderIds: List<Int> = emptyList(),
    @SerialName("smart_hint") val smartHint: String? = null,
    @SerialName("common_trap") val commonTrap: String? = null,
    @SerialName("pattern_tags") val patternTags: List<String> = emptyList(),
    @SerialName("relation_basis") val relationBasis: String? = null
)

@Serializable
data class ApiQualityChecksDto(
    val statement: String = "",
    val difficulty: String = "",
    val pattern: String = "",
    val topics: String = "",
    val solution: String = "",
    val complexity: String = "",
    val pythonJudge: String = "",
    val sourceContent: String = ""
)

@Serializable
data class ApiDailyDto(
    val date: String = "",
    val problem: ApiDailyProblemDto = ApiDailyProblemDto(),
    @SerialName("hard_bonus") val hardBonus: ApiDailyProblemDto? = null,
    // Legacy flat /daily fields fallback
    val problemSlug: String = "",
    val title: String = "",
    val difficulty: String = "",
    val pattern: String = ""
) {
    val effectiveSlug: String get() = problem.slug.ifBlank { problemSlug }
    val effectiveTitle: String get() = problem.title.ifBlank { title }
    val effectiveDifficulty: String get() = problem.difficulty.ifBlank { difficulty.ifBlank { "Easy" } }
    val effectivePattern: String get() = problem.primaryPattern.ifBlank { pattern }
}

@Serializable
data class ApiDailyProblemDto(
    val id: Int = 0,
    val slug: String = "",
    val title: String = "",
    val difficulty: String = "Easy",
    @SerialName("primary_pattern") val primaryPattern: String = "",
    @SerialName("difficulty_score") val difficultyScore: Int? = null,
    @SerialName("estimated_minutes") val estimatedMinutes: Int? = null
)

@Serializable
data class ApiSmartAnalyzeDto(
    @SerialName("solved_count") val solvedCount: Int = 0,
    @SerialName("topic_mastery") val topicMastery: List<ApiTopicMasteryDto> = emptyList(),
    @SerialName("pattern_mastery") val patternMastery: List<ApiPatternMasteryDto> = emptyList(),
    @SerialName("weakest_patterns") val weakestPatterns: List<ApiWeakestPatternDto> = emptyList(),
    @SerialName("current_readiness_tier") val currentReadinessTier: String = "",
    @SerialName("top_recommendations") val topRecommendations: List<ApiRecommendationDto> = emptyList()
)

@Serializable
data class ApiTopicMasteryDto(
    val topic: String = "",
    @SerialName("mastery_percent") val masteryPercent: Int = 0,
    val solved: Int = 0,
    val total: Int = 0
)

@Serializable
data class ApiPatternMasteryDto(
    val id: String = "",
    val label: String = "",
    @SerialName("mastery_percent") val masteryPercent: Int = 0,
    val solved: Int = 0,
    val total: Int = 0
)

@Serializable
data class ApiWeakestPatternDto(
    val id: String = "",
    val label: String = "",
    @SerialName("mastery_percent") val masteryPercent: Int = 0,
    val solved: Int = 0,
    val total: Int = 0,
    @SerialName("skipped_tiers") val skippedTiers: List<String> = emptyList()
)

@Serializable
data class ApiRecommendationDto(
    val id: Int = 0,
    val slug: String = "",
    val title: String = "",
    val difficulty: String = "Easy",
    @SerialName("primary_pattern") val primaryPattern: String = "",
    @SerialName("difficulty_score") val difficultyScore: Int? = null,
    @SerialName("estimated_minutes") val estimatedMinutes: Int? = null,
    @SerialName("why_recommended") val whyRecommended: String = ""
)

@Serializable
data class ApiPatternRefDto(
    val id: String = "",
    val label: String = ""
)

@Serializable
data class ApiRoadmapTopicDto(
    val topic: ApiPatternRefDto = ApiPatternRefDto(),
    val stages: List<ApiRoadmapStageDto> = emptyList(),
    val progress: ApiRoadmapProgressDto = ApiRoadmapProgressDto()
)

@Serializable
data class ApiRoadmapStageDto(
    val id: String = "",
    val title: String = "",
    @SerialName("problem_ids") val problemIds: List<Int> = emptyList(),
    val completed: Int = 0,
    val total: Int = 0,
    val complete: Boolean? = null,
    val unlocked: Boolean? = null,
    val returned: Int? = null,
    @SerialName("next_offset") val nextOffset: Int? = null,
    @SerialName("remaining_count") val remainingCount: Int? = null,
    val patterns: List<String> = emptyList(),
    @SerialName("guidance_md") val guidanceMd: String? = null,
    @SerialName("key_templates_md") val keyTemplatesMd: String? = null
)

@Serializable
data class ApiRoadmapProgressDto(
    @SerialName("mastery_percent") val masteryPercent: Int = 0,
    @SerialName("core_complete") val coreComplete: Boolean = false,
    @SerialName("hard_remaining") val hardRemaining: Int = 0
)

@Serializable
data class ApiHardSetResponseDto(
    val mode: String = "hard",
    val topic: String = "",
    val patterns: List<ApiPatternRefDto> = emptyList(),
    @SerialName("total_available") val totalAvailable: Int = 0,
    val returned: Int = 0,
    @SerialName("next_offset") val nextOffset: Int? = null,
    val problems: List<ApiHardSetProblemDto> = emptyList()
)

@Serializable
data class ApiHardSetProblemDto(
    val id: Int = 0,
    val slug: String = "",
    val title: String = "",
    val difficulty: String = "Hard",
    @SerialName("primary_pattern") val primaryPattern: String = "",
    @SerialName("difficulty_score") val difficultyScore: Int? = null,
    @SerialName("estimated_minutes") val estimatedMinutes: Int? = null,
    @SerialName("time_target_minutes") val timeTargetMinutes: Int? = null,
    @SerialName("interview_frequency") val interviewFrequency: Int? = null,
    val tier: String? = null,
    @SerialName("pattern_twist") val patternTwist: List<String> = emptyList(),
    @SerialName("why_recommended") val whyRecommended: String? = null
)

@Serializable
data class ApiPatternSprintResponseDto(
    val seed: String = "",
    @SerialName("total_available") val totalAvailable: Int = 0,
    val items: List<ApiPatternSprintItemDto> = emptyList()
)

@Serializable
data class ApiPatternSprintItemDto(
    val id: Int = 0,
    val title: String = "",
    val difficulty: String = "Easy",
    val options: List<ApiPatternRefDto> = emptyList(),
    @SerialName("correct_pattern") val correctPattern: String = ""
)

@Serializable
data class ApiParsonsResponseDto(
    @SerialName("total_available") val totalAvailable: Int = 0,
    val items: List<ApiParsonsItemDto> = emptyList()
)

@Serializable
data class ApiParsonsItemDto(
    val id: String = "",
    @SerialName("problem_id") val problemId: Int = 0,
    val title: String = "",
    val difficulty: String = "Easy",
    val pattern: String = "",
    val language: String = "python",
    @SerialName("prompt_summary_md") val promptSummaryMd: String = "",
    val blocks: List<ParsonsBlockDto> = emptyList(),
    @SerialName("correct_order") val correctOrder: List<String>? = null
)

// --- Static /data/* & shared DTOs ---

@Serializable
data class DailyDto(
    val date: String = "",
    val problemSlug: String = "",
    val title: String = "",
    val difficulty: String = "",
    val pattern: String = ""
)

@Serializable
data class ManifestDto(
    val version: Int = 0,
    val generatedAt: String = "",
    val totalProblems: Int = 0,
    val totalVerifiedPythonJudges: Int = 0,
    val totalRoadmaps: Int = 0,
    val totalPatternDrills: Int = 0,
    val totalParsonsDrills: Int = 0,
    val files: ManifestFilesDto = ManifestFilesDto()
)

@Serializable
data class ManifestFilesDto(
    val index: String = "/data/index.json",
    val roadmaps: String = "/data/roadmaps.json",
    val patternSprint: String = "/data/drills/pattern-sprint.json",
    val parsons: String = "/data/drills/parsons.json"
)

@Serializable
data class ProblemSummaryDto(
    val id: Int = 0,
    val slug: String = "",
    val title: String = "",
    val difficulty: String = "Easy",
    val pattern: String = "",
    val topics: List<String> = emptyList(),
    val acceptanceRate: Double? = null,
    val hasPythonJudge: Boolean = false,
    val detailPath: String = "",
    val verificationStatus: String? = null,
    val dataQualityStatus: String? = null,
    val qualityFlags: List<String> = emptyList()
)

@Serializable
data class RandomProblemsResponseDto(
    val totalAvailable: Int = 0,
    val remaining: Int? = null,
    val returned: Int = 0,
    val problems: List<ProblemSummaryDto> = emptyList(),
    val hasMore: Boolean? = null,
    val nextOffset: Int? = null
)

@Serializable
data class RoadmapDto(
    val id: String = "",
    val title: String = "",
    val audience: String = "student",
    val description: String = "",
    val modules: List<RoadmapModuleDto> = emptyList()
)

@Serializable
data class RoadmapModuleDto(
    val id: String = "",
    val title: String = "",
    val pattern: String = "",
    val order: Int = 0,
    val conceptCardMd: String = "",
    val keyTemplatesMd: String = "",
    val problemSlugs: List<String> = emptyList(),
    val batchSize: Int? = null,
    val totalProblemCount: Int? = null,
    val hasMoreProblems: Boolean? = null
)

@Serializable
data class ProblemDetailDto(
    val id: Int = 0,
    val slug: String = "",
    val title: String = "",
    val difficulty: String = "Easy",
    val pattern: String = "",
    val topics: List<String> = emptyList(),
    val hasPythonJudge: Boolean = false,
    val statementMd: String = "",
    val constraintsMd: String = "",
    val optimalTimeComplexity: String = "",
    val optimalSpaceComplexity: String = "",
    val hints: List<HintDto> = emptyList(),
    val starterCodes: StarterCodesDto = StarterCodesDto(),
    val exampleTestCases: List<TestCaseDto> = emptyList(),
    val hiddenTestCases: List<TestCaseDto> = emptyList(),
    val solutions: List<SolutionDto> = emptyList(),
    val similarSlugs: List<String> = emptyList(),
    val verificationStatus: String? = null,
    val dataQualityStatus: String? = null,
    val qualityFlags: List<String> = emptyList(),
    val qualityChecks: ApiQualityChecksDto? = null,
    @SerialName("source_id") val sourceId: Int? = null,
    @SerialName("primary_pattern") val primaryPattern: String? = null,
    @SerialName("sub_patterns") val subPatterns: List<String> = emptyList(),
    @SerialName("difficulty_score") val difficultyScore: Int? = null,
    @SerialName("estimated_minutes") val estimatedMinutes: Int? = null,
    @SerialName("interview_frequency") val interviewFrequency: Int? = null,
    @SerialName("smart_context") val smartContext: ApiSmartContextDto? = null
)

@Serializable
data class HintDto(
    val level: Int = 0,
    val label: String = "",
    val text: String = ""
)

@Serializable
data class StarterCodesDto(
    val python: String? = null,
    val java: String? = null,
    val cpp: String? = null
)

@Serializable
data class TestCaseDto(
    val order: Int = 0,
    val stdin: String = "",
    val expectedStdout: String = ""
)

@Serializable
data class SolutionDto(
    val approach: String = "",
    val language: String = "",
    val code: String = "",
    val timeComplexity: String? = null,
    val spaceComplexity: String? = null,
    val explanationMd: String = ""
)

@Serializable
data class PatternSprintDto(
    val id: String = "",
    val problemSlug: String = "",
    val title: String = "",
    val difficulty: String = "Easy",
    val promptSummaryMd: String = "",
    val constraintsMd: String = "",
    val options: List<String> = emptyList(),
    val correctPattern: String = "",
    val correctTimeComplexity: String = "",
    val correctSpaceComplexity: String = "",
    val explanation: String = ""
)

@Serializable
data class ParsonsDto(
    val id: String = "",
    val problemSlug: String = "",
    val title: String = "",
    val difficulty: String = "Easy",
    val pattern: String = "",
    val language: String = "python",
    val promptSummaryMd: String = "",
    val blocks: List<ParsonsBlockDto> = emptyList(),
    val correctOrder: List<String> = emptyList()
)

@Serializable
data class ParsonsBlockDto(
    val id: String = "",
    val code: String = "",
    val indentLevel: Int = 0
)
