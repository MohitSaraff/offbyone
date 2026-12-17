package com.example.offbyone.core.network

import kotlinx.serialization.Serializable

@Serializable
data class HealthDto(
    val status: String = "",
    val version: Int = 0,
    val totalProblems: Int = 0
)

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
    val detailPath: String = ""
)

@Serializable
data class RandomProblemsResponseDto(
    val totalAvailable: Int = 0,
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
    val similarSlugs: List<String> = emptyList()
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
