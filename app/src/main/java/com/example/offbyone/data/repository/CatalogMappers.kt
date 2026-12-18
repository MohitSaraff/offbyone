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
import com.example.offbyone.core.network.ApiDailyDto
import com.example.offbyone.core.network.ApiDailyProblemDto
import com.example.offbyone.core.network.ApiHardSetProblemDto
import com.example.offbyone.core.network.ApiHardSetResponseDto
import com.example.offbyone.core.network.ApiManifestDto
import com.example.offbyone.core.network.ApiParsonsResponseDto
import com.example.offbyone.core.network.ApiPatternSprintResponseDto
import com.example.offbyone.core.network.ApiProblemListItemDto
import com.example.offbyone.core.network.ApiProblemsPageDto
import com.example.offbyone.core.network.ApiRoadmapTopicDto
import com.example.offbyone.core.network.ApiSmartAnalyzeDto
import com.example.offbyone.core.network.DailyDto
import com.example.offbyone.core.network.HealthDto
import com.example.offbyone.core.network.ManifestDto
import com.example.offbyone.core.network.ParsonsDto
import com.example.offbyone.core.network.PatternSprintDto
import com.example.offbyone.core.network.ProblemDetailDto
import com.example.offbyone.core.network.ProblemSummaryDto
import com.example.offbyone.core.network.RoadmapDto
import com.example.offbyone.core.network.RoadmapModuleDto
import com.example.offbyone.domain.model.ApiManifest
import com.example.offbyone.domain.model.ApiRoadmapSummary
import com.example.offbyone.domain.model.BossMixStage
import com.example.offbyone.domain.model.DailyBonusProblem
import com.example.offbyone.domain.model.DailyChallenge
import com.example.offbyone.domain.model.DynamicParsonsBatch
import com.example.offbyone.domain.model.DynamicParsonsItem
import com.example.offbyone.domain.model.DynamicPatternSprintBatch
import com.example.offbyone.domain.model.DynamicPatternSprintItem
import com.example.offbyone.domain.model.HardGauntletStage
import com.example.offbyone.domain.model.HardSetPage
import com.example.offbyone.domain.model.HardSetProblem
import com.example.offbyone.domain.model.HealthInfo
import com.example.offbyone.domain.model.LearnCoreStage
import com.example.offbyone.domain.model.ManifestInfo
import com.example.offbyone.domain.model.ParsonsBlock
import com.example.offbyone.domain.model.ParsonsDrill
import com.example.offbyone.domain.model.PatternMasteryItem
import com.example.offbyone.domain.model.PatternOption
import com.example.offbyone.domain.model.PatternSprintDrill
import com.example.offbyone.domain.model.PatternTaxonomyItem
import com.example.offbyone.domain.model.PracticeMediumStage
import com.example.offbyone.domain.model.ProblemDetail
import com.example.offbyone.domain.model.ProblemHint
import com.example.offbyone.domain.model.ProblemQualityChecks
import com.example.offbyone.domain.model.ProblemSmartContext
import com.example.offbyone.domain.model.ProblemSolution
import com.example.offbyone.domain.model.ProblemSummary
import com.example.offbyone.domain.model.ProblemsPage
import com.example.offbyone.domain.model.Roadmap
import com.example.offbyone.domain.model.RoadmapModule
import com.example.offbyone.domain.model.RoadmapTopicSession
import com.example.offbyone.domain.model.SmartAnalysis
import com.example.offbyone.domain.model.SmartRecommendation
import com.example.offbyone.domain.model.TestCaseItem
import com.example.offbyone.domain.model.TopicMasteryItem
import com.example.offbyone.domain.model.TopicRoadmap
import com.example.offbyone.domain.model.TopicTaxonomyItem
import com.example.offbyone.domain.model.WeakestPatternItem
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

fun filterVisibleTopics(topics: List<String>): List<String> =
    topics.filter { !it.equals("dataset", ignoreCase = true) && it.isNotBlank() }

fun normalizeComplexity(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    return if (trimmed.isEmpty() || trimmed.equals("Unknown", ignoreCase = true)) null else trimmed
}

fun HealthDto.toDomain(): HealthInfo = HealthInfo(
    status = status,
    datasetLoaded = datasetLoaded,
    datasetVersion = effectiveVersion,
    totalProblems = effectiveTotalProblems,
    smartContextComplete = integrity?.smartContextComplete ?: false
)

fun ApiManifestDto.toDomain(): ApiManifest = ApiManifest(
    apiVersion = apiVersion,
    datasetVersion = datasetVersion,
    generatedAt = generatedAt,
    totalProblems = totalProblems,
    difficultyCounts = difficultyCounts,
    topicTaxonomy = topicTaxonomy.map {
        TopicTaxonomyItem(
            name = it.name,
            slug = it.slug,
            problemCount = it.problemCount
        )
    },
    patternTaxonomy = patternTaxonomy.map {
        PatternTaxonomyItem(
            id = it.id,
            label = it.label,
            interviewFrequency = it.interviewFrequency,
            interviewFrequencyBasis = it.interviewFrequencyBasis,
            problemCount = it.problemCount,
            difficultyCounts = it.difficultyCounts
        )
    },
    relatedPatternPairs = relatedPatternPairs,
    roadmapSummaries = roadmapSummaries.map {
        ApiRoadmapSummary(
            id = it.id,
            title = it.title,
            audience = it.audience,
            modulesCount = it.modules
        )
    }
)

fun ApiProblemListItemDto.toDomain(): ProblemSummary = ProblemSummary(
    id = id,
    slug = slug,
    title = title,
    difficulty = difficulty,
    pattern = primaryPattern.ifBlank { pattern },
    topics = filterVisibleTopics(topics),
    acceptanceRate = null,
    hasPythonJudge = hasPythonJudge ?: (verificationStatus == "python-judge-verified"),
    detailPath = if (slug.isNotBlank()) "/data/problems/$slug.json" else "",
    apiId = id.takeIf { it > 0 },
    difficultyScore = difficultyScore,
    estimatedMinutes = estimatedMinutes,
    interviewFrequency = interviewFrequency,
    verificationStatus = verificationStatus.orEmpty(),
    dataQualityStatus = dataQualityStatus.orEmpty(),
    qualityFlags = qualityFlags
)

fun ApiProblemListItemDto.toEntity(
    json: Json,
    existing: ProblemSummaryEntity? = null
): ProblemSummaryEntity {
    val cleanedTopics = if (topics.isNotEmpty()) {
        filterVisibleTopics(topics)
    } else {
        existing?.let {
            runCatching { json.decodeFromString<List<String>>(it.topicsJson) }.getOrDefault(emptyList())
        }.orEmpty()
    }
    val resolvedPattern = primaryPattern.ifBlank { pattern }.ifBlank { existing?.pattern.orEmpty() }
    val resolvedJudge = hasPythonJudge
        ?: existing?.hasPythonJudge
        ?: (verificationStatus == "python-judge-verified")
    return ProblemSummaryEntity(
        slug = slug,
        id = existing?.id ?: id,
        title = title.ifBlank { existing?.title.orEmpty() },
        difficulty = difficulty.ifBlank { existing?.difficulty ?: "Easy" },
        pattern = resolvedPattern,
        topicsJson = json.encodeToString(cleanedTopics),
        topicsSearchable = cleanedTopics.joinToString(" "),
        acceptanceRate = existing?.acceptanceRate,
        hasPythonJudge = resolvedJudge,
        detailPath = existing?.detailPath?.takeIf { it.isNotBlank() } ?: "/data/problems/$slug.json",
        apiId = id.takeIf { it > 0 } ?: existing?.apiId,
        difficultyScore = difficultyScore ?: existing?.difficultyScore,
        estimatedMinutes = estimatedMinutes ?: existing?.estimatedMinutes,
        interviewFrequency = interviewFrequency ?: existing?.interviewFrequency,
        verificationStatus = verificationStatus ?: existing?.verificationStatus.orEmpty(),
        dataQualityStatus = dataQualityStatus ?: existing?.dataQualityStatus.orEmpty(),
        qualityFlagsJson = if (qualityFlags.isNotEmpty()) {
            json.encodeToString(qualityFlags)
        } else {
            existing?.qualityFlagsJson ?: "[]"
        }
    )
}

fun ApiProblemsPageDto.toDomain(): ProblemsPage = ProblemsPage(
    total = total,
    limit = limit,
    nextCursor = nextCursor,
    problems = problems.map { it.toDomain() }
)

fun ApiDailyProblemDto.toBonusDomain(): DailyBonusProblem = DailyBonusProblem(
    apiId = id,
    slug = slug,
    title = title,
    difficulty = difficulty,
    primaryPattern = primaryPattern,
    difficultyScore = difficultyScore,
    estimatedMinutes = estimatedMinutes
)

fun ApiDailyDto.toDomain(): DailyChallenge = DailyChallenge(
    date = date,
    problemSlug = effectiveSlug,
    title = effectiveTitle,
    difficulty = effectiveDifficulty,
    pattern = effectivePattern,
    isOfflineFallback = false,
    apiId = problem.id.takeIf { it > 0 },
    difficultyScore = problem.difficultyScore,
    estimatedMinutes = problem.estimatedMinutes,
    hardBonus = hardBonus?.takeIf { it.slug.isNotBlank() }?.toBonusDomain()
)

fun ApiDailyDto.toEntity(cachedAt: Long): DailyChallengeEntity = DailyChallengeEntity(
    date = date,
    problemSlug = effectiveSlug,
    title = effectiveTitle,
    difficulty = effectiveDifficulty,
    pattern = effectivePattern,
    cachedAt = cachedAt
)

fun ApiSmartAnalyzeDto.toDomain(): SmartAnalysis = SmartAnalysis(
    solvedCount = solvedCount,
    topicMastery = topicMastery.map {
        TopicMasteryItem(
            topic = it.topic,
            masteryPercent = it.masteryPercent,
            solved = it.solved,
            total = it.total
        )
    },
    patternMastery = patternMastery.map {
        PatternMasteryItem(
            id = it.id,
            label = it.label,
            masteryPercent = it.masteryPercent,
            solved = it.solved,
            total = it.total
        )
    },
    weakestPatterns = weakestPatterns.map {
        WeakestPatternItem(
            id = it.id,
            label = it.label,
            masteryPercent = it.masteryPercent,
            solved = it.solved,
            total = it.total,
            skippedTiers = it.skippedTiers
        )
    },
    currentReadinessTier = currentReadinessTier,
    topRecommendations = topRecommendations.map {
        SmartRecommendation(
            id = it.id,
            slug = it.slug,
            title = it.title,
            difficulty = it.difficulty,
            primaryPattern = it.primaryPattern,
            difficultyScore = it.difficultyScore,
            estimatedMinutes = it.estimatedMinutes,
            whyRecommended = it.whyRecommended
        )
    }
)

fun ApiRoadmapTopicDto.toDomain(): TopicRoadmap {
    val byId = stages.associateBy { it.id }
    val learn = byId["learn_core"]
    val practice = byId["practice_medium"]
    val hard = byId["hard_gauntlet"]
    val boss = byId["boss_mix"]
    return TopicRoadmap(
        topicId = topic.id,
        topicLabel = topic.label,
        learnCore = LearnCoreStage(
            title = learn?.title ?: "Learn (Core)",
            problemIds = learn?.problemIds.orEmpty(),
            completed = learn?.completed ?: 0,
            total = learn?.total ?: 0,
            complete = learn?.complete ?: false,
            guidanceMd = learn?.guidanceMd.orEmpty(),
            keyTemplatesMd = learn?.keyTemplatesMd.orEmpty()
        ),
        practiceMedium = PracticeMediumStage(
            title = practice?.title ?: "Practice (Medium)",
            problemIds = practice?.problemIds.orEmpty(),
            completed = practice?.completed ?: 0,
            total = practice?.total ?: 0,
            returned = practice?.returned ?: 0,
            nextOffset = practice?.nextOffset
        ),
        hardGauntlet = HardGauntletStage(
            title = hard?.title ?: "Hard Gauntlet (Post-Learn)",
            unlocked = hard?.unlocked ?: false,
            problemIds = hard?.problemIds.orEmpty(),
            completed = hard?.completed ?: 0,
            total = hard?.total ?: 0,
            remainingCount = hard?.remainingCount ?: 0
        ),
        bossMix = BossMixStage(
            title = boss?.title ?: "Boss Mix (Multi-Pattern Hard)",
            unlocked = boss?.unlocked ?: false,
            patterns = boss?.patterns.orEmpty(),
            problemIds = boss?.problemIds.orEmpty(),
            completed = boss?.completed ?: 0,
            total = boss?.total ?: 0,
            remainingCount = boss?.remainingCount ?: 0
        ),
        masteryPercent = progress.masteryPercent,
        coreComplete = progress.coreComplete,
        hardRemaining = progress.hardRemaining
    )
}

fun ApiHardSetProblemDto.toDomain(): HardSetProblem = HardSetProblem(
    id = id,
    slug = slug,
    title = title,
    difficulty = difficulty,
    primaryPattern = primaryPattern,
    difficultyScore = difficultyScore,
    estimatedMinutes = estimatedMinutes,
    timeTargetMinutes = timeTargetMinutes,
    interviewFrequency = interviewFrequency,
    tier = tier,
    patternTwist = patternTwist,
    whyRecommended = whyRecommended
)

fun ApiHardSetResponseDto.toDomain(): HardSetPage = HardSetPage(
    mode = mode,
    topic = topic,
    patterns = patterns.map { PatternOption(id = it.id, label = it.label) },
    totalAvailable = totalAvailable,
    returned = returned,
    nextOffset = nextOffset,
    problems = problems.map { it.toDomain() }
)

fun ApiPatternSprintResponseDto.toDomain(): DynamicPatternSprintBatch = DynamicPatternSprintBatch(
    seed = seed,
    totalAvailable = totalAvailable,
    items = items.map { item ->
        DynamicPatternSprintItem(
            id = item.id,
            title = item.title,
            difficulty = item.difficulty,
            options = item.options.map { PatternOption(id = it.id, label = it.label) },
            correctPattern = item.correctPattern
        )
    }
)

fun ApiParsonsResponseDto.toDomain(): DynamicParsonsBatch = DynamicParsonsBatch(
    totalAvailable = totalAvailable,
    items = items.map { item ->
        DynamicParsonsItem(
            id = item.id,
            problemId = item.problemId,
            title = item.title,
            difficulty = item.difficulty,
            pattern = item.pattern,
            language = item.language,
            promptSummaryMd = item.promptSummaryMd,
            blocks = item.blocks.map { ParsonsBlock(it.id, it.code, it.indentLevel) },
            correctOrder = item.correctOrder
        )
    }
)

// --- Existing /data/* and Room entity mappers ---

fun ProblemSummaryDto.toEntity(json: Json, fromDynamicEndpoint: Boolean = false): ProblemSummaryEntity {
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
        detailPath = detailPath,
        apiId = if (fromDynamicEndpoint && id > 0) id else null,
        verificationStatus = verificationStatus.orEmpty(),
        dataQualityStatus = dataQualityStatus.orEmpty(),
        qualityFlagsJson = json.encodeToString(qualityFlags)
    )
}

fun ProblemSummaryEntity.toDomain(json: Json): ProblemSummary {
    val decodedTopics = runCatching { json.decodeFromString<List<String>>(topicsJson) }.getOrDefault(emptyList())
    val flags = runCatching { json.decodeFromString<List<String>>(qualityFlagsJson) }.getOrDefault(emptyList())
    return ProblemSummary(
        id = id,
        slug = slug,
        title = title,
        difficulty = difficulty,
        pattern = pattern,
        topics = filterVisibleTopics(decodedTopics),
        acceptanceRate = acceptanceRate,
        hasPythonJudge = hasPythonJudge,
        detailPath = detailPath,
        apiId = apiId,
        difficultyScore = difficultyScore,
        estimatedMinutes = estimatedMinutes,
        interviewFrequency = interviewFrequency,
        verificationStatus = verificationStatus,
        dataQualityStatus = dataQualityStatus,
        qualityFlags = flags
    )
}

fun ProblemDetailDto.toEntity(
    json: Json,
    fetchedAt: Long,
    isDynamicApiId: Boolean = false
): ProblemDetailEntity {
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
    val resolvedApiId = if (isDynamicApiId || sourceId != null || smartContext != null) {
        id.takeIf { it > 0 }
    } else {
        null
    }
    val qualityChecksObj = qualityChecks?.let {
        ProblemQualityChecks(
            statement = it.statement,
            difficulty = it.difficulty,
            pattern = it.pattern,
            topics = it.topics,
            solution = it.solution,
            complexity = it.complexity,
            pythonJudge = it.pythonJudge,
            sourceContent = it.sourceContent
        )
    }
    val smartContextObj = smartContext?.let {
        ProblemSmartContext(
            warmupId = it.warmupId,
            nextHarderIds = it.nextHarderIds,
            smartHint = it.smartHint,
            commonTrap = it.commonTrap,
            patternTags = it.patternTags,
            relationBasis = it.relationBasis
        )
    }
    return ProblemDetailEntity(
        slug = slug,
        id = id,
        title = title,
        difficulty = difficulty,
        pattern = primaryPattern?.takeIf { it.isNotBlank() } ?: pattern,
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
        fetchedAt = fetchedAt,
        apiId = resolvedApiId,
        difficultyScore = difficultyScore,
        estimatedMinutes = estimatedMinutes,
        interviewFrequency = interviewFrequency,
        verificationStatus = verificationStatus.orEmpty(),
        dataQualityStatus = dataQualityStatus.orEmpty(),
        qualityFlagsJson = json.encodeToString(qualityFlags),
        qualityChecksJson = qualityChecksObj?.let { json.encodeToString(it) },
        smartContextJson = smartContextObj?.let { json.encodeToString(it) }
    )
}

fun ProblemDetailEntity.toDomain(json: Json, filteredSimilarSlugs: List<String>? = null): ProblemDetail {
    val topics = runCatching { json.decodeFromString<List<String>>(topicsJson) }.getOrDefault(emptyList())
    val hints = runCatching { json.decodeFromString<List<ProblemHint>>(hintsJson) }.getOrDefault(emptyList())
    val examples = runCatching { json.decodeFromString<List<TestCaseItem>>(exampleTestCasesJson) }.getOrDefault(emptyList())
    val hidden = runCatching { json.decodeFromString<List<TestCaseItem>>(hiddenTestCasesJson) }.getOrDefault(emptyList())
    val solutions = runCatching { json.decodeFromString<List<ProblemSolution>>(solutionsJson) }.getOrDefault(emptyList())
    val similar = filteredSimilarSlugs ?: runCatching { json.decodeFromString<List<String>>(similarSlugsJson) }.getOrDefault(emptyList())
    val flags = runCatching { json.decodeFromString<List<String>>(qualityFlagsJson) }.getOrDefault(emptyList())
    val checks = qualityChecksJson?.let {
        runCatching { json.decodeFromString<ProblemQualityChecks>(it) }.getOrNull()
    }
    val smart = smartContextJson?.let {
        runCatching { json.decodeFromString<ProblemSmartContext>(it) }.getOrNull()
    }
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
        isStale = isStale,
        apiId = apiId,
        difficultyScore = difficultyScore,
        estimatedMinutes = estimatedMinutes,
        interviewFrequency = interviewFrequency,
        verificationStatus = verificationStatus,
        dataQualityStatus = dataQualityStatus,
        qualityFlags = flags,
        qualityChecks = checks,
        smartContext = smart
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
