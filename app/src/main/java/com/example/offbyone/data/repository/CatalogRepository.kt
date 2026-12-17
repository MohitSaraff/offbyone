package com.example.offbyone.data.repository

import com.example.offbyone.core.database.CatalogDao
import com.example.offbyone.core.database.ProblemDetailEntity
import com.example.offbyone.core.database.RoadmapTopicSessionEntity
import com.example.offbyone.core.network.DsaApiService
import com.example.offbyone.core.network.IndexStreamParser
import com.example.offbyone.core.network.normalizeRelativePath
import com.example.offbyone.domain.model.DailyChallenge
import com.example.offbyone.domain.model.ManifestInfo
import com.example.offbyone.domain.model.ModuleDownloadProgress
import com.example.offbyone.domain.model.ParsonsDrill
import com.example.offbyone.domain.model.PatternSprintDrill
import com.example.offbyone.domain.model.ProblemDetail
import com.example.offbyone.domain.model.ProblemSummary
import com.example.offbyone.domain.model.RandomProblemsBatch
import com.example.offbyone.domain.model.Roadmap
import com.example.offbyone.domain.model.RoadmapBatchLoadResult
import com.example.offbyone.domain.model.RoadmapTopicSession
import com.example.offbyone.domain.model.SyncState
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

@Singleton
class CatalogRepository @Inject constructor(
    private val api: DsaApiService,
    private val catalogDao: CatalogDao,
    private val indexStreamParser: IndexStreamParser,
    private val json: Json
) {
    private val syncMutex = Mutex()
    private val batchLoadMutex = Mutex()
    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    fun observeManifest(): Flow<ManifestInfo?> =
        catalogDao.observeManifest().map { it?.toDomain() }

    fun observeAllPatterns(): Flow<List<String>> =
        catalogDao.observeAllPatterns()

    fun observeCachedProblemSlugs(): Flow<Set<String>> =
        catalogDao.observeCachedProblemSlugs().map { it.toSet() }

    fun observeRoadmapTopicSessions(): Flow<Map<Pair<String, String>, RoadmapTopicSession>> =
        catalogDao.observeRoadmapTopicSessions().map { list ->
            list.associate { entity ->
                (entity.roadmapId to entity.moduleId) to entity.toDomain(json)
            }
        }

    fun observeProblems(
        query: String,
        judgeOnly: Boolean,
        difficulty: String?,
        pattern: String?,
        bookmarkedOnly: Boolean,
        statusFilter: String?
    ): Flow<List<ProblemSummary>> {
        val ftsQuery = buildFtsQuery(query)
        val source = if (ftsQuery == null) {
            catalogDao.observeFilteredProblems(
                judgeOnly = judgeOnly,
                difficulty = difficulty,
                pattern = pattern,
                bookmarkedOnly = bookmarkedOnly,
                statusFilter = statusFilter
            )
        } else {
            catalogDao.searchFilteredProblems(
                ftsQuery = ftsQuery,
                judgeOnly = judgeOnly,
                difficulty = difficulty,
                pattern = pattern,
                bookmarkedOnly = bookmarkedOnly,
                statusFilter = statusFilter
            )
        }
        return source.map { list -> list.map { it.toDomain(json) } }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun observeRoadmaps(): Flow<List<Roadmap>> =
        catalogDao.observeRoadmaps().flatMapLatest { roadmaps ->
            if (roadmaps.isEmpty()) {
                kotlinx.coroutines.flow.flowOf(emptyList())
            } else {
                combine(
                    roadmaps.map { roadmap ->
                        catalogDao.observeModulesForRoadmap(roadmap.id).map { modules ->
                            Roadmap(
                                id = roadmap.id,
                                title = roadmap.title,
                                audience = roadmap.audience,
                                description = roadmap.description,
                                modules = modules.map { it.toDomain(json) }
                            )
                        }
                    }
                ) { it.toList() }
            }
        }

    fun observePatternDrills(): Flow<List<PatternSprintDrill>> =
        catalogDao.observePatternDrills().map { list -> list.map { it.toDomain(json) } }

    fun observeParsonsDrills(): Flow<List<ParsonsDrill>> =
        catalogDao.observeParsonsDrills().map { list -> list.map { it.toDomain(json) } }

    fun observeProblemDetail(slug: String): Flow<ProblemDetail?> =
        catalogDao.observeProblemDetail(slug).map { entity ->
            if (entity == null) return@map null
            val rawSimilar = runCatching {
                json.decodeFromString<List<String>>(entity.similarSlugsJson)
            }.getOrDefault(emptyList())
            val validSimilar = if (rawSimilar.isEmpty()) {
                emptyList()
            } else {
                rawSimilar.distinct().chunked(500).flatMap { chunk ->
                    catalogDao.filterExistingSlugs(chunk)
                }
            }
            entity.toDomain(json, validSimilar)
        }

    fun observeProblemSummary(slug: String): Flow<ProblemSummary?> =
        catalogDao.observeProblemSummary(slug).map { it?.toDomain(json) }

    suspend fun getProblemsBySlugs(slugs: List<String>): List<ProblemSummary> =
        if (slugs.isEmpty()) {
            emptyList()
        } else {
            slugs.distinct().chunked(500).flatMap { chunk ->
                catalogDao.getProblemsBySlugs(chunk)
            }.map { it.toDomain(json) }
        }

    fun observeDailyChallenge(todayDate: String = LocalDate.now().toString()): Flow<DailyChallenge?> =
        catalogDao.observeLatestDaily().map { latest ->
            if (latest != null) {
                latest.toDomain()
            } else {
                deterministicOfflineDaily(todayDate)
            }
        }

    suspend fun syncIfNeeded(force: Boolean = false): Result<ManifestInfo> = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            val hasCachedCatalog = catalogDao.getProblemCount() > 0
            _syncState.value = SyncState.Syncing("Checking manifest…")
            try {
                val manifest = api.getManifest()
                val localManifest = catalogDao.getManifest()
                val needsCatalogSync = force ||
                    localManifest == null ||
                    manifest.version > localManifest.version ||
                    manifest.generatedAt != localManifest.generatedAt ||
                    catalogDao.getProblemCount() == 0

                if (needsCatalogSync) {
                    _syncState.value = SyncState.Syncing("Downloading catalog…")

                    // Download all catalog files first so a failed sync leaves existing Room data intact
                    val summaryEntities = mutableListOf<com.example.offbyone.core.database.ProblemSummaryEntity>()
                    api.downloadStream(normalizeRelativePath(manifest.files.index))
                        .use { body ->
                            body.byteStream().use { stream ->
                                indexStreamParser.parseIndexStream(stream) { chunk ->
                                    summaryEntities.addAll(chunk.map { it.toEntity(json) })
                                }
                            }
                        }

                    val roadmapsDto = api.getRoadmaps(normalizeRelativePath(manifest.files.roadmaps))
                    val patternDrillsDto = api.getPatternSprint(normalizeRelativePath(manifest.files.patternSprint))
                    val parsonsDrillsDto = api.getParsons(normalizeRelativePath(manifest.files.parsons))

                    val now = System.currentTimeMillis()
                    val roadmapEntities = roadmapsDto.map { it.toEntity() }
                    val moduleEntities = roadmapsDto.flatMap { rm ->
                        rm.modules.map { mod -> mod.toEntity(rm.id, json) }
                    }
                    val patternEntities = patternDrillsDto.map { it.toEntity(json) }
                    val parsonsEntities = parsonsDrillsDto.map { it.toEntity(json) }
                    val manifestEntity = manifest.toEntity(now)

                    _syncState.value = SyncState.Syncing("Saving offline catalog…")
                    catalogDao.replaceCatalogAtomically(
                        manifest = manifestEntity,
                        summaries = summaryEntities,
                        roadmaps = roadmapEntities,
                        modules = moduleEntities,
                        patternDrills = patternEntities,
                        parsonsDrills = parsonsEntities
                    )
                }

                // Refresh daily challenge independently without failing catalog sync
                refreshDailySilently()

                val updatedManifest = catalogDao.getManifest()?.toDomain()
                    ?: manifest.toEntity(System.currentTimeMillis()).toDomain()
                _syncState.value = SyncState.Success(
                    upToDate = !needsCatalogSync,
                    totalProblems = updatedManifest.totalProblems
                )
                Result.success(updatedManifest)
            } catch (e: Throwable) {
                val stillHasCatalog = catalogDao.getProblemCount() > 0
                _syncState.value = SyncState.Error(
                    message = e.message ?: "Unable to sync catalog",
                    hasCachedCatalog = stillHasCatalog
                )
                Result.failure(e)
            }
        }
    }

    suspend fun refreshDailySilently() {
        withContext(Dispatchers.IO) {
            runCatching {
                val dailyDto = api.getDaily()
                if (dailyDto.problemSlug.isNotBlank() && dailyDto.date.isNotBlank()) {
                    catalogDao.upsertDaily(dailyDto.toEntity(System.currentTimeMillis()))
                }
            }
        }
    }

    suspend fun getRandomProblems(
        count: Int = 10,
        audience: String? = null,
        pattern: String? = null,
        difficulty: String? = null,
        judgeOnlyFallback: Boolean = false
    ): Result<RandomProblemsBatch> = withContext(Dispatchers.IO) {
        val safeCount = count.coerceIn(1, 50)
        val cleanPattern = pattern?.trim()?.takeIf { it.isNotEmpty() }
        val cleanDifficulty = difficulty?.trim()?.takeIf { it.isNotEmpty() }
        val cleanAudience = audience?.trim()?.takeIf { it.isNotEmpty() }
        try {
            val response = api.getRandomProblems(
                count = safeCount,
                audience = cleanAudience,
                pattern = cleanPattern,
                difficulty = cleanDifficulty
            )
            val entities = response.problems.map { it.toEntity(json) }
            if (entities.isNotEmpty()) {
                catalogDao.insertSummariesIgnore(entities)
            }
            val domain = response.problems.map { it.toEntity(json).toDomain(json) }
            if (domain.isNotEmpty()) {
                Result.success(
                    RandomProblemsBatch(
                        totalAvailable = response.totalAvailable.coerceAtLeast(domain.size),
                        problems = domain,
                        isOfflineFallback = false
                    )
                )
            } else {
                fallbackRandomProblems(
                    count = safeCount,
                    audience = cleanAudience,
                    pattern = cleanPattern,
                    difficulty = cleanDifficulty,
                    judgeOnly = judgeOnlyFallback,
                    cause = IllegalStateException("Empty random response")
                )
            }
        } catch (e: Throwable) {
            fallbackRandomProblems(
                count = safeCount,
                audience = cleanAudience,
                pattern = cleanPattern,
                difficulty = cleanDifficulty,
                judgeOnly = judgeOnlyFallback,
                cause = e
            )
        }
    }

    private suspend fun fallbackRandomProblems(
        count: Int,
        audience: String?,
        pattern: String?,
        difficulty: String?,
        judgeOnly: Boolean,
        cause: Throwable
    ): Result<RandomProblemsBatch> {
        val difficulties = when {
            difficulty != null -> listOf(difficulty)
            audience.equals("student", ignoreCase = true) -> listOf("Easy", "Medium")
            audience.equals("professional", ignoreCase = true) ||
                audience.equals("pro", ignoreCase = true) -> listOf("Medium", "Hard")
            else -> listOf("Easy", "Medium", "Hard")
        }
        val sampled = catalogDao.getRandomProblems(
            difficulties = difficulties,
            pattern = pattern,
            judgeOnly = judgeOnly,
            limit = count
        )
        return if (sampled.isNotEmpty()) {
            Result.success(
                RandomProblemsBatch(
                    totalAvailable = sampled.size,
                    problems = sampled.map { it.toDomain(json) },
                    isOfflineFallback = true
                )
            )
        } else {
            Result.failure(cause)
        }
    }

    suspend fun getOrFetchProblemDetail(
        slug: String,
        fallbackDetailPath: String? = null,
        preferFallbackPath: Boolean = false
    ): Result<ProblemDetail> = withContext(Dispatchers.IO) {
        val cached = catalogDao.getProblemDetail(slug)
        if (cached != null && !cached.isStale) {
            return@withContext Result.success(toDomainWithValidSimilar(cached))
        }
        try {
            val summary = catalogDao.getProblemSummary(slug)
            val resolvedPath = if (preferFallbackPath && !fallbackDetailPath.isNullOrBlank()) {
                fallbackDetailPath
            } else {
                summary?.detailPath?.takeIf { it.isNotBlank() }
                    ?: fallbackDetailPath?.takeIf { it.isNotBlank() }
                    ?: "data/problems/$slug.json"
            }
            val path = normalizeRelativePath(resolvedPath)
            val dto = api.getProblemDetail(path)
            val entity = dto.toEntity(json, System.currentTimeMillis())
            catalogDao.upsertProblemDetail(entity)
            Result.success(toDomainWithValidSimilar(entity))
        } catch (e: Throwable) {
            if (cached != null) {
                Result.success(toDomainWithValidSimilar(cached))
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun ensureProblemDetailsLoaded(slugs: List<String>): Result<Int> = withContext(Dispatchers.IO) {
        if (slugs.isEmpty()) return@withContext Result.success(0)
        val distinctSlugs = slugs.distinct()
        val summariesBySlug = getProblemsBySlugs(distinctSlugs).associateBy { it.slug }
        val targets = distinctSlugs.map { slug ->
            slug to summariesBySlug[slug]?.detailPath?.takeIf { it.isNotBlank() }
        }
        val failed = prefetchProblemDetailsInternal(targets, preferProvidedPath = false)
        if (failed.isEmpty()) {
            Result.success(targets.size)
        } else {
            Result.failure(
                IllegalStateException("Unable to load ${failed.size} problem detail(s). Check your connection and retry.")
            )
        }
    }

    suspend fun loadNextRoadmapBatch(
        roadmapId: String,
        moduleId: String,
        seedGenerator: () -> String = { kotlin.random.Random.nextInt(100_000_000, 999_999_999).toString() }
    ): Result<RoadmapBatchLoadResult> = batchLoadMutex.withLock {
        withContext(Dispatchers.IO) {
            try {
                val roadmap = catalogDao.getRoadmap(roadmapId)
                    ?: return@withContext Result.failure(IllegalStateException("Roadmap not found"))
                val module = catalogDao.getRoadmapModule(roadmapId, moduleId)
                    ?: return@withContext Result.failure(IllegalStateException("Module not found"))

                val initialSlugs = runCatching {
                    json.decodeFromString<List<String>>(module.problemSlugsJson)
                }.getOrDefault(emptyList())
                val existingSession = catalogDao.getRoadmapTopicSession(roadmapId, moduleId)
                val existingExtraSlugs = existingSession?.let {
                    runCatching { json.decodeFromString<List<String>>(it.extraSlugsJson) }.getOrDefault(emptyList())
                }.orEmpty()

                if (existingSession != null && !existingSession.hasMore) {
                    return@withContext Result.success(
                        RoadmapBatchLoadResult(
                            addedSlugs = emptyList(),
                            allExtraSlugs = existingExtraSlugs,
                            hasMore = false,
                            nextOffset = existingSession.nextOffset
                        )
                    )
                }

                val seed = if (existingSession == null || existingSession.seed.isBlank()) {
                    seedGenerator()
                } else {
                    existingSession.seed
                }
                val offset = if (existingSession == null || existingSession.seed.isBlank()) {
                    0
                } else {
                    existingSession.nextOffset
                }
                val excludeParam = initialSlugs.takeIf { it.isNotEmpty() }?.joinToString(",")
                val count = module.batchSize.coerceAtLeast(1)

                val response = api.getRandomProblems(
                    count = count,
                    audience = roadmap.audience.takeIf { it.isNotBlank() },
                    pattern = module.pattern.takeIf { it.isNotBlank() },
                    exclude = excludeParam,
                    seed = seed,
                    offset = offset
                )

                val seen = (initialSlugs + existingExtraSlugs).toMutableSet()
                val uniqueProblems = response.problems.filter { dto ->
                    dto.slug.isNotBlank() && seen.add(dto.slug)
                }

                if (response.problems.isNotEmpty()) {
                    catalogDao.insertSummariesIgnore(response.problems.map { it.toEntity(json) })
                }

                val failedDetailSlugs = if (uniqueProblems.isNotEmpty()) {
                    prefetchProblemDetailsInternal(
                        uniqueProblems.map { dto ->
                            dto.slug to dto.detailPath.takeIf { it.isNotBlank() }
                        },
                        preferProvidedPath = true
                    )
                } else {
                    emptyList()
                }

                val returnedNoNewProblems = response.problems.isEmpty() || uniqueProblems.isEmpty()
                val nextHasMore = !returnedNoNewProblems && (response.hasMore == true)
                val nextOffsetValue = response.nextOffset ?: (offset + response.problems.size)
                val updatedExtraSlugs = existingExtraSlugs + uniqueProblems.map { it.slug }

                catalogDao.upsertRoadmapTopicSession(
                    RoadmapTopicSessionEntity(
                        roadmapId = roadmapId,
                        moduleId = moduleId,
                        pattern = module.pattern,
                        audience = roadmap.audience,
                        seed = seed,
                        nextOffset = nextOffsetValue,
                        extraSlugsJson = json.encodeToString(updatedExtraSlugs),
                        hasMore = nextHasMore,
                        updatedAt = System.currentTimeMillis()
                    )
                )

                Result.success(
                    RoadmapBatchLoadResult(
                        addedSlugs = uniqueProblems.map { it.slug },
                        allExtraSlugs = updatedExtraSlugs,
                        hasMore = nextHasMore,
                        nextOffset = nextOffsetValue,
                        failedDetailSlugs = failedDetailSlugs
                    )
                )
            } catch (e: Throwable) {
                Result.failure(e)
            }
        }
    }

    private suspend fun prefetchProblemDetailsInternal(
        targets: List<Pair<String, String?>>,
        preferProvidedPath: Boolean
    ): List<String> = coroutineScope {
        if (targets.isEmpty()) return@coroutineScope emptyList()
        val semaphore = Semaphore(3)
        val mutex = Mutex()
        val failed = mutableListOf<String>()
        targets.map { (slug, path) ->
            async(Dispatchers.IO) {
                semaphore.withPermit {
                    val result = getOrFetchProblemDetail(
                        slug = slug,
                        fallbackDetailPath = path,
                        preferFallbackPath = preferProvidedPath
                    )
                    if (result.isFailure) {
                        mutex.withLock { failed.add(slug) }
                    }
                }
            }
        }.awaitAll()
        failed
    }

    fun downloadModuleProblems(roadmapId: String, moduleId: String): Flow<ModuleDownloadProgress> = channelFlow {
        val module = catalogDao.getRoadmapModule(roadmapId, moduleId)
        if (module == null) {
            send(ModuleDownloadProgress(roadmapId, moduleId, 0, 0, isRunning = false, error = "Module not found"))
            return@channelFlow
        }
        val initialSlugs = runCatching { json.decodeFromString<List<String>>(module.problemSlugsJson) }
            .getOrDefault(emptyList())
        val extraSlugs = catalogDao.getRoadmapTopicSession(roadmapId, moduleId)?.let { session ->
            runCatching { json.decodeFromString<List<String>>(session.extraSlugsJson) }
                .getOrDefault(emptyList())
        }.orEmpty()
        val slugs = (initialSlugs + extraSlugs).distinct()
        if (slugs.isEmpty()) {
            send(ModuleDownloadProgress(roadmapId, moduleId, 0, 0, isRunning = false))
            return@channelFlow
        }

        var completed = 0
        var firstError: String? = null
        send(ModuleDownloadProgress(roadmapId, moduleId, 0, slugs.size, isRunning = true))

        val semaphore = Semaphore(3)
        val mutex = Mutex()
        coroutineScope {
            slugs.map { slug ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val result = getOrFetchProblemDetail(slug)
                        mutex.withLock {
                            completed++
                            if (result.isFailure && firstError == null) {
                                firstError = result.exceptionOrNull()?.message ?: "Download failed"
                            }
                            send(
                                ModuleDownloadProgress(
                                    roadmapId = roadmapId,
                                    moduleId = moduleId,
                                    completed = completed,
                                    total = slugs.size,
                                    isRunning = completed < slugs.size,
                                    error = firstError
                                )
                            )
                        }
                    }
                }
            }.awaitAll()
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun deterministicOfflineDaily(dateStr: String): DailyChallenge? {
        val judged = catalogDao.getJudgedProblems()
        if (judged.isEmpty()) return null
        val index = Math.floorMod(dateStr.hashCode(), judged.size)
        val chosen = judged[index]
        return DailyChallenge(
            date = dateStr,
            problemSlug = chosen.slug,
            title = chosen.title,
            difficulty = chosen.difficulty,
            pattern = chosen.pattern,
            isOfflineFallback = true
        )
    }

    private suspend fun toDomainWithValidSimilar(entity: ProblemDetailEntity): ProblemDetail {
        val rawSimilar = runCatching {
            json.decodeFromString<List<String>>(entity.similarSlugsJson)
        }.getOrDefault(emptyList())
        val validSimilar = if (rawSimilar.isEmpty()) {
            emptyList()
        } else {
            catalogDao.filterExistingSlugs(rawSimilar)
        }
        return entity.toDomain(json, validSimilar)
    }

    companion object {
        fun buildFtsQuery(raw: String): String? {
            val tokens = raw.trim()
                .split(Regex("\\s+"))
                .map { token -> token.replace(Regex("[^A-Za-z0-9_]"), "") }
                .filter { it.isNotEmpty() }
            if (tokens.isEmpty()) return null
            return tokens.joinToString(" ") { "$it*" }
        }
    }
}
