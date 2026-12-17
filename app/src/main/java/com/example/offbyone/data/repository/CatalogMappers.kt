package com.example.offbyone.data.repository

import com.example.offbyone.core.database.DailyChallengeEntity
import com.example.offbyone.core.database.ManifestMetadataEntity
import com.example.offbyone.core.database.ParsonsEntity
import com.example.offbyone.core.database.PatternSprintEntity
import com.example.offbyone.core.database.ProblemDetailEntity
import com.example.offbyone.core.database.ProblemSummaryEntity
import com.example.offbyone.core.database.RoadmapEntity
import com.example.offbyone.core.database.RoadmapModuleEntity
import com.example.offbyone.core.database.RoadmapTopicSessionEntity
import com.example.offbyone.core.network.DailyDto
import com.example.offbyone.core.network.ManifestDto
import com.example.offbyone.core.network.ParsonsDto
import com.example.offbyone.core.network.PatternSprintDto
import com.example.offbyone.core.network.ProblemDetailDto
import com.example.offbyone.core.network.ProblemSummaryDto
import com.example.offbyone.core.network.RoadmapDto
import com.example.offbyone.core.network.RoadmapModuleDto
import com.example.offbyone.domain.model.DailyChallenge
import com.example.offbyone.domain.model.ManifestInfo
import com.example.offbyone.domain.model.ParsonsBlock
import com.example.offbyone.domain.model.ParsonsDrill
import com.example.offbyone.domain.model.PatternSprintDrill
import com.example.offbyone.domain.model.ProblemDetail
import com.example.offbyone.domain.model.ProblemHint
import com.example.offbyone.domain.model.ProblemSolution
import com.example.offbyone.domain.model.ProblemSummary
import com.example.offbyone.domain.model.RoadmapModule
import com.example.offbyone.domain.model.RoadmapTopicSession
import com.example.offbyone.domain.model.TestCaseItem
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

fun filterVisibleTopics(topics: List<String>): List<String> =
    topics.filter { !it.equals("dataset", ignoreCase = true) && it.isNotBlank() }

fun normalizeComplexity(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    return if (trimmed.isEmpty() || trimmed.equals("Unknown", ignoreCase = true)) null else trimmed
}

fun ProblemSummaryDto.toEntity(json: Json): ProblemSummaryEntity {
    val cleanedTopics = filterVisibleTopics(topics)
    return ProblemSummaryEntity(
        slug = slug,
        id = id,
        title = title,
        difficulty = difficulty,
        pattern = pattern,
        topicsJson = json.encodeToString(cleanedTopics),
        topicsSearchable = cleanedTopics.joinToString(" "),
        acceptanceRate = acceptanceRate,
        hasPythonJudge = hasPythonJudge,
        detailPath = detailPath
    )
}

fun ProblemSummaryEntity.toDomain(json: Json): ProblemSummary {
    val decodedTopics = runCatching { json.decodeFromString<List<String>>(topicsJson) }.getOrDefault(emptyList())
    return ProblemSummary(
        id = id,
        slug = slug,
        title = title,
        difficulty = difficulty,
        pattern = pattern,
        topics = filterVisibleTopics(decodedTopics),
        acceptanceRate = acceptanceRate,
        hasPythonJudge = hasPythonJudge,
        detailPath = detailPath
    )
}

fun ProblemDetailDto.toEntity(json: Json, fetchedAt: Long): ProblemDetailEntity {
    val cleanedTopics = filterVisibleTopics(topics)
    val hintsList = hints.map { ProblemHint(level = it.level, label = it.label, text = it.text) }
    val exampleCases = exampleTestCases.mapIndexed { idx, tc ->
        TestCaseItem(index = idx, stdin = tc.stdin, expectedStdout = tc.expectedStdout)
    }
    val hiddenCases = hiddenTestCases.mapIndexed { idx, tc ->
        TestCaseItem(index = idx, stdin = tc.stdin, expectedStdout = tc.expectedStdout)
    }
    val solutionList = solutions.map {
        ProblemSolution(
            approach = it.approach,
            language = it.language,
            code = it.code,
            timeComplexity = normalizeComplexity(it.timeComplexity),
            spaceComplexity = normalizeComplexity(it.spaceComplexity),
            explanationMd = it.explanationMd
        )
    }
    return ProblemDetailEntity(
        slug = slug,
        id = id,
        title = title,
        difficulty = difficulty,
        pattern = pattern,
        topicsJson = json.encodeToString(cleanedTopics),
        hasPythonJudge = hasPythonJudge,
        statementMd = statementMd,
        constraintsMd = constraintsMd,
        optimalTimeComplexity = optimalTimeComplexity,
        optimalSpaceComplexity = optimalSpaceComplexity,
        hintsJson = json.encodeToString(hintsList),
        starterPython = starterCodes.python,
        starterJava = starterCodes.java,
        starterCpp = starterCodes.cpp,
        exampleTestCasesJson = json.encodeToString(exampleCases),
        hiddenTestCasesJson = json.encodeToString(hiddenCases),
        solutionsJson = json.encodeToString(solutionList),
        similarSlugsJson = json.encodeToString(similarSlugs),
        isStale = false,
        fetchedAt = fetchedAt
    )
}

fun ProblemDetailEntity.toDomain(json: Json, filteredSimilarSlugs: List<String>? = null): ProblemDetail {
    val topics = runCatching { json.decodeFromString<List<String>>(topicsJson) }.getOrDefault(emptyList())
    val hints = runCatching { json.decodeFromString<List<ProblemHint>>(hintsJson) }.getOrDefault(emptyList())
    val examples = runCatching { json.decodeFromString<List<TestCaseItem>>(exampleTestCasesJson) }.getOrDefault(emptyList())
    val hidden = runCatching { json.decodeFromString<List<TestCaseItem>>(hiddenTestCasesJson) }.getOrDefault(emptyList())
    val solutions = runCatching { json.decodeFromString<List<ProblemSolution>>(solutionsJson) }.getOrDefault(emptyList())
    val similar = filteredSimilarSlugs ?: runCatching { json.decodeFromString<List<String>>(similarSlugsJson) }.getOrDefault(emptyList())
    return ProblemDetail(
        id = id,
        slug = slug,
        title = title,
        difficulty = difficulty,
        pattern = pattern,
        topics = filterVisibleTopics(topics),
        hasPythonJudge = hasPythonJudge,
        statementMd = statementMd,
        constraintsMd = constraintsMd,
        optimalTimeComplexity = normalizeComplexity(optimalTimeComplexity),
        optimalSpaceComplexity = normalizeComplexity(optimalSpaceComplexity),
        hints = hints,
        starterPython = starterPython,
        starterJava = starterJava,
        starterCpp = starterCpp,
        exampleTestCases = examples,
        hiddenTestCases = hidden,
        solutions = solutions,
        similarSlugs = similar,
        isStale = isStale
    )
}

fun RoadmapDto.toEntity(): RoadmapEntity = RoadmapEntity(
    id = id,
    title = title,
    audience = audience,
    description = description
)

fun RoadmapModuleDto.toEntity(roadmapId: String, json: Json): RoadmapModuleEntity = RoadmapModuleEntity(
    roadmapId = roadmapId,
    moduleId = id,
    title = title,
    pattern = pattern,
    orderIndex = order,
    conceptCardMd = conceptCardMd,
    keyTemplatesMd = keyTemplatesMd,
    problemSlugsJson = json.encodeToString(problemSlugs),
    batchSize = (batchSize ?: 8).coerceAtLeast(1),
    totalProblemCount = (totalProblemCount ?: problemSlugs.size).coerceAtLeast(problemSlugs.size),
    hasMoreProblems = hasMoreProblems ?: false
)

fun RoadmapModuleEntity.toDomain(json: Json): RoadmapModule {
    val slugs = runCatching { json.decodeFromString<List<String>>(problemSlugsJson) }.getOrDefault(emptyList())
    return RoadmapModule(
        roadmapId = roadmapId,
        moduleId = moduleId,
        title = title,
        pattern = pattern,
        order = orderIndex,
        conceptCardMd = conceptCardMd,
        keyTemplatesMd = keyTemplatesMd,
        problemSlugs = slugs,
        batchSize = batchSize.coerceAtLeast(1),
        totalProblemCount = totalProblemCount.coerceAtLeast(slugs.size),
        hasMoreProblems = hasMoreProblems
    )
}

fun RoadmapTopicSessionEntity.toDomain(json: Json): RoadmapTopicSession = RoadmapTopicSession(
    roadmapId = roadmapId,
    moduleId = moduleId,
    pattern = pattern,
    audience = audience,
    seed = seed,
    nextOffset = nextOffset,
    extraSlugs = runCatching { json.decodeFromString<List<String>>(extraSlugsJson) }.getOrDefault(emptyList()),
    hasMore = hasMore,
    updatedAt = updatedAt
)

fun PatternSprintDto.toEntity(json: Json): PatternSprintEntity = PatternSprintEntity(
    id = id,
    problemSlug = problemSlug,
    title = title,
    difficulty = difficulty,
    promptSummaryMd = promptSummaryMd,
    constraintsMd = constraintsMd,
    optionsJson = json.encodeToString(options),
    correctPattern = correctPattern,
    correctTimeComplexity = correctTimeComplexity,
    correctSpaceComplexity = correctSpaceComplexity,
    explanation = explanation
)

fun PatternSprintEntity.toDomain(json: Json): PatternSprintDrill = PatternSprintDrill(
    id = id,
    problemSlug = problemSlug,
    title = title,
    difficulty = difficulty,
    promptSummaryMd = promptSummaryMd,
    constraintsMd = constraintsMd,
    options = runCatching { json.decodeFromString<List<String>>(optionsJson) }.getOrDefault(emptyList()),
    correctPattern = correctPattern,
    correctTimeComplexity = correctTimeComplexity,
    correctSpaceComplexity = correctSpaceComplexity,
    explanation = explanation
)

fun ParsonsDto.toEntity(json: Json): ParsonsEntity = ParsonsEntity(
    id = id,
    problemSlug = problemSlug,
    title = title,
    difficulty = difficulty,
    pattern = pattern,
    language = language,
    promptSummaryMd = promptSummaryMd,
    blocksJson = json.encodeToString(blocks.map { ParsonsBlock(it.id, it.code, it.indentLevel) }),
    correctOrderJson = json.encodeToString(correctOrder)
)

fun ParsonsEntity.toDomain(json: Json): ParsonsDrill = ParsonsDrill(
    id = id,
    problemSlug = problemSlug,
    title = title,
    difficulty = difficulty,
    pattern = pattern,
    language = language,
    promptSummaryMd = promptSummaryMd,
    blocks = runCatching { json.decodeFromString<List<ParsonsBlock>>(blocksJson) }.getOrDefault(emptyList()),
    correctOrder = runCatching { json.decodeFromString<List<String>>(correctOrderJson) }.getOrDefault(emptyList())
)

fun ManifestDto.toEntity(syncedAt: Long): ManifestMetadataEntity = ManifestMetadataEntity(
    id = 1,
    version = version,
    generatedAt = generatedAt,
    totalProblems = totalProblems,
    totalVerifiedPythonJudges = totalVerifiedPythonJudges,
    totalRoadmaps = totalRoadmaps,
    totalPatternDrills = totalPatternDrills,
    totalParsonsDrills = totalParsonsDrills,
    syncedAt = syncedAt
)

fun ManifestMetadataEntity.toDomain(): ManifestInfo = ManifestInfo(
    version = version,
    generatedAt = generatedAt,
    totalProblems = totalProblems,
    totalVerifiedPythonJudges = totalVerifiedPythonJudges,
    totalRoadmaps = totalRoadmaps,
    totalPatternDrills = totalPatternDrills,
    totalParsonsDrills = totalParsonsDrills,
    syncedAt = syncedAt
)

fun DailyDto.toEntity(cachedAt: Long): DailyChallengeEntity = DailyChallengeEntity(
    date = date,
    problemSlug = problemSlug,
    title = title,
    difficulty = difficulty,
    pattern = pattern,
    cachedAt = cachedAt
)

fun DailyChallengeEntity.toDomain(): DailyChallenge = DailyChallenge(
    date = date,
    problemSlug = problemSlug,
    title = title,
    difficulty = difficulty,
    pattern = pattern,
    isOfflineFallback = false
)
