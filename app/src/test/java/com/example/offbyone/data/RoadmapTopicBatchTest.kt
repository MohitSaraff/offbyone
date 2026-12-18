package com.example.offbyone.data

import com.example.offbyone.core.database.CatalogDao
import com.example.offbyone.core.database.DailyChallengeEntity
import com.example.offbyone.core.database.ManifestMetadataEntity
import com.example.offbyone.core.database.ParsonsEntity
import com.example.offbyone.core.database.PatternSprintEntity
import com.example.offbyone.core.database.ProblemDetailEntity
import com.example.offbyone.core.database.ProblemSummaryEntity
import com.example.offbyone.core.database.RoadmapEntity
import com.example.offbyone.core.database.RoadmapModuleEntity
import com.example.offbyone.core.database.RoadmapTopicSessionEntity
import com.example.offbyone.core.network.DsaApiService
import com.example.offbyone.core.network.IndexStreamParser
import com.example.offbyone.core.network.NetworkModule
import com.example.offbyone.data.repository.CatalogRepository
import com.example.offbyone.domain.model.ProblemStatus
import com.example.offbyone.domain.model.RoadmapModule
import com.example.offbyone.domain.model.UserProgress
import com.example.offbyone.feature.learn.computeModuleBatchUiState
import java.net.URLDecoder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class RoadmapTopicBatchTest {

    private lateinit var server: MockWebServer
    private lateinit var api: DsaApiService
    private lateinit var dao: InMemoryBatchCatalogDao
    private lateinit var repository: CatalogRepository
    private val json = NetworkModule.provideJson()

    private val initialSlugs = (1..8).map { "p-init-$it" }
    private val batch2Slugs = (9..16).map { "p-extra-$it" }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(DsaApiService::class.java)
        dao = InMemoryBatchCatalogDao()
        repository = CatalogRepository(
            api = api,
            catalogDao = dao,
            indexStreamParser = IndexStreamParser(json),
            json = json
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun manifestV2Json(): String = """
        {
          "version": 2,
          "generatedAt": "2026-12-17T00:00:00.000Z",
          "totalProblems": 20,
          "totalVerifiedPythonJudges": 20,
          "totalRoadmaps": 1,
          "totalPatternDrills": 0,
          "totalParsonsDrills": 0,
          "files": {
            "index": "/data/index.json",
            "roadmaps": "/data/roadmaps.json",
            "patternSprint": "/data/drills/pattern-sprint.json",
            "parsons": "/data/drills/parsons.json"
          }
        }
    """.trimIndent()

    private fun indexJson(): String {
        val entries = (initialSlugs + batch2Slugs).mapIndexed { idx, slug ->
            """
            {
              "id": ${idx + 1},
              "slug": "$slug",
              "title": "Problem $slug",
              "difficulty": "Easy",
              "pattern": "Hashing",
              "topics": ["Array"],
              "acceptanceRate": 50.0,
              "hasPythonJudge": true,
              "detailPath": "/data/problems/$slug.json"
            }
            """.trimIndent()
        }
        return "[${entries.joinToString(",")}]"
    }

    private fun roadmapsV2Json(hasMoreProblems: Boolean = true): String {
        val slugsJson = initialSlugs.joinToString(",") { "\"$it\"" }
        return """
            [
              {
                "id": "student-roadmap",
                "title": "Student Prep",
                "audience": "student",
                "description": "Structured batches",
                "modules": [
                  {
                    "id": "mod-hashing",
                    "title": "Arrays & Hashing",
                    "pattern": "Hashing",
                    "order": 1,
                    "conceptCardMd": "Concept",
                    "keyTemplatesMd": "Template",
                    "problemSlugs": [$slugsJson],
                    "batchSize": 8,
                    "totalProblemCount": 20,
                    "hasMoreProblems": $hasMoreProblems
                  }
                ]
              }
            ]
        """.trimIndent()
    }

    private fun problemDetailJson(slug: String): String = """
        {
          "id": 1,
          "slug": "$slug",
          "title": "Problem $slug",
          "difficulty": "Easy",
          "pattern": "Hashing",
          "topics": ["Array"],
          "hasPythonJudge": true,
          "statementMd": "Statement for $slug",
          "constraintsMd": "1 <= n <= 100",
          "optimalTimeComplexity": "O(n)",
          "optimalSpaceComplexity": "O(n)",
          "hints": [],
          "starterCodes": { "python": "class Solution:\\n    pass" },
          "exampleTestCases": [],
          "hiddenTestCases": [],
          "solutions": [],
          "similarSlugs": []
        }
    """.trimIndent()

    private fun randomBatchResponse(
        slugs: List<String>,
        hasMore: Boolean,
        nextOffset: Int,
        customPathPrefix: String = "/custom/problems/"
    ): String {
        val problemsJson = slugs.mapIndexed { idx, slug ->
            """
            {
              "id": ${100 + idx},
              "slug": "$slug",
              "title": "Problem $slug",
              "difficulty": "Medium",
              "pattern": "Hashing",
              "topics": ["Hash Table"],
              "acceptanceRate": 55.0,
              "hasPythonJudge": true,
              "detailPath": "$customPathPrefix$slug.json"
            }
            """.trimIndent()
        }.joinToString(",")
        return """
            {
              "ok": true,
              "data": {
                "totalAvailable": 20,
                "returned": ${slugs.size},
                "problems": [$problemsJson],
                "hasMore": $hasMore,
                "nextOffset": $nextOffset
              }
            }
        """.trimIndent()
    }

    @Test
    fun `initial module shows only 8 initial slugs and fetches their full details`() = runTest {
        val detailRequests = java.util.Collections.synchronizedList(mutableListOf<String>())
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/data/manifest.json" -> MockResponse().setBody(manifestV2Json())
                    path == "/data/index.json" -> MockResponse().setBody(indexJson())
                    path == "/data/roadmaps.json" -> MockResponse().setBody(roadmapsV2Json())
                    path == "/data/drills/pattern-sprint.json" -> MockResponse().setBody("[]")
                    path == "/data/drills/parsons.json" -> MockResponse().setBody("[]")
                    path == "/daily" -> MockResponse().setResponseCode(404)
                    path.startsWith("/data/problems/") -> {
                        detailRequests.add(path)
                        val slug = path.removePrefix("/data/problems/").removeSuffix(".json")
                        MockResponse().setBody(problemDetailJson(slug))
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        assertTrue(repository.syncIfNeeded().isSuccess)
        val roadmaps = repository.observeRoadmaps().first()
        val module = roadmaps.single().modules.single()

        assertEquals(8, module.problemSlugs.size)
        assertEquals(initialSlugs, module.problemSlugs)
        assertEquals(8, module.batchSize)
        assertEquals(20, module.totalProblemCount)
        assertTrue(module.hasMoreProblems)

        val detailFetchResult = repository.ensureProblemDetailsLoaded(module.problemSlugs)
        assertTrue(
            "Expected detail fetch success, got: ${detailFetchResult.exceptionOrNull()?.stackTraceToString()}",
            detailFetchResult.isSuccess
        )
        assertEquals(8, detailRequests.size)
        initialSlugs.forEach { slug ->
            assertNotNull(dao.getProblemDetail(slug))
        }
    }

    @Test
    fun `load 8 more button is strictly gated on current batch completion`() {
        val module = RoadmapModule(
            roadmapId = "student-roadmap",
            moduleId = "mod-hashing",
            title = "Arrays & Hashing",
            pattern = "Hashing",
            order = 1,
            conceptCardMd = "",
            keyTemplatesMd = "",
            problemSlugs = initialSlugs,
            batchSize = 8,
            totalProblemCount = 20,
            hasMoreProblems = true
        )

        // 7 of 8 solved -> button hidden/disabled
        val partialProgress = initialSlugs.dropLast(1).associateWith {
            UserProgress(slug = it, status = ProblemStatus.SOLVED)
        } + (initialSlugs.last() to UserProgress(slug = initialSlugs.last(), status = ProblemStatus.ATTEMPTED))

        val incompleteState = computeModuleBatchUiState(
            module = module,
            session = null,
            progressMap = partialProgress,
            cachedSlugs = initialSlugs.toSet()
        )
        assertEquals(8, incompleteState.displaySlugs.size)
        assertEquals(7, incompleteState.stats.solvedCount)
        assertFalse(incompleteState.stats.isCurrentBatchComplete)
        assertFalse(incompleteState.stats.canLoadMore)

        // 8 of 8 solved -> button appears
        val completeProgress = initialSlugs.associateWith {
            UserProgress(slug = it, status = ProblemStatus.SOLVED)
        }
        val completeState = computeModuleBatchUiState(
            module = module,
            session = null,
            progressMap = completeProgress,
            cachedSlugs = initialSlugs.toSet()
        )
        assertEquals(8, completeState.stats.solvedCount)
        assertTrue(completeState.stats.isCurrentBatchComplete)
        assertTrue(completeState.stats.canLoadMore)
    }

    @Test
    fun `loadNextRoadmapBatch reuses seed and initial exclude list, deduplicates, fetches detailPath, and persists across restarts`() = runTest {
        val recordedRandomUrls = java.util.Collections.synchronizedList(mutableListOf<String>())
        val recordedDetailPaths = java.util.Collections.synchronizedList(mutableListOf<String>())
        val batch3Slugs = listOf("p-extra-16", "p-extra-17", "p-extra-18") // overlaps p-extra-16 intentionally

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/data/manifest.json" -> MockResponse().setBody(manifestV2Json())
                    path == "/data/index.json" -> MockResponse().setBody(indexJson())
                    path == "/data/roadmaps.json" -> MockResponse().setBody(roadmapsV2Json())
                    path == "/data/drills/pattern-sprint.json" -> MockResponse().setBody("[]")
                    path == "/data/drills/parsons.json" -> MockResponse().setBody("[]")
                    path == "/daily" -> MockResponse().setResponseCode(404)
                    path.startsWith("/random") -> {
                        recordedRandomUrls.add(path)
                        if (path.contains("offset=0")) {
                            MockResponse().setBody(
                                randomBatchResponse(
                                    slugs = batch2Slugs,
                                    hasMore = true,
                                    nextOffset = 8
                                )
                            )
                        } else {
                            MockResponse().setBody(
                                randomBatchResponse(
                                    slugs = batch3Slugs,
                                    hasMore = false,
                                    nextOffset = 11
                                )
                            )
                        }
                    }
                    path.startsWith("/custom/problems/") -> {
                        recordedDetailPaths.add(path)
                        val slug = path.removePrefix("/custom/problems/").removeSuffix(".json")
                        MockResponse().setBody(problemDetailJson(slug))
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        assertTrue(repository.syncIfNeeded().isSuccess)

        // First refresh: offset=0, saves seed, excludes initialSlugs
        val firstResult = repository.loadNextRoadmapBatch(
            roadmapId = "student-roadmap",
            moduleId = "mod-hashing",
            seedGenerator = { "seed-42" }
        )
        assertTrue(firstResult.isSuccess)
        val firstBatch = firstResult.getOrThrow()
        assertEquals(batch2Slugs, firstBatch.addedSlugs)
        assertTrue(firstBatch.hasMore)
        assertEquals(8, firstBatch.nextOffset)
        assertEquals(8, recordedDetailPaths.size)
        assertTrue(recordedDetailPaths.all { it.startsWith("/custom/problems/") })

        val firstQuery = URLDecoder.decode(recordedRandomUrls[0], "UTF-8")
        assertTrue(firstQuery.contains("count=8"))
        assertTrue(firstQuery.contains("pattern=Hashing"))
        assertTrue(firstQuery.contains("audience=student"))
        assertTrue(firstQuery.contains("seed=seed-42"))
        assertTrue(firstQuery.contains("offset=0"))
        assertTrue(firstQuery.contains("exclude=${initialSlugs.joinToString(",")}"))

        // Simulate app restart by creating a new repository backed by the same persisted DAO
        val restartedRepo = CatalogRepository(
            api = api,
            catalogDao = dao,
            indexStreamParser = IndexStreamParser(json),
            json = json
        )
        val persistedSession = restartedRepo.observeRoadmapTopicSessions().first()["student-roadmap" to "mod-hashing"]
        assertNotNull(persistedSession)
        assertEquals("seed-42", persistedSession?.seed)
        assertEquals(8, persistedSession?.nextOffset)
        assertEquals(batch2Slugs, persistedSession?.extraSlugs)

        // Second refresh: reuses SAME seed-42, SAME initial exclude list, passes offset=8, deduplicates p-extra-16
        val secondResult = restartedRepo.loadNextRoadmapBatch(
            roadmapId = "student-roadmap",
            moduleId = "mod-hashing",
            seedGenerator = { "should-not-be-used" }
        )
        assertTrue(secondResult.isSuccess)
        val secondBatch = secondResult.getOrThrow()
        assertEquals(listOf("p-extra-17", "p-extra-18"), secondBatch.addedSlugs)
        assertFalse(secondBatch.hasMore)
        assertEquals(11, secondBatch.nextOffset)

        val secondQuery = URLDecoder.decode(recordedRandomUrls[1], "UTF-8")
        assertTrue(secondQuery.contains("seed=seed-42"))
        assertTrue(secondQuery.contains("offset=8"))
        assertTrue(secondQuery.contains("exclude=${initialSlugs.joinToString(",")}"))
        assertFalse(secondQuery.contains("p-extra-9"))

        // Calling again when hasMore=false must not hit /random
        val thirdResult = restartedRepo.loadNextRoadmapBatch("student-roadmap", "mod-hashing")
        assertTrue(thirdResult.isSuccess)
        assertEquals(2, recordedRandomUrls.size)
        assertFalse(thirdResult.getOrThrow().hasMore)
    }

    @Test
    fun `empty random response or api error behaves cleanly without sample fallback`() = runTest {
        var returnEmpty = false
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/data/manifest.json" -> MockResponse().setBody(manifestV2Json())
                    path == "/data/index.json" -> MockResponse().setBody(indexJson())
                    path == "/data/roadmaps.json" -> MockResponse().setBody(roadmapsV2Json())
                    path == "/data/drills/pattern-sprint.json" -> MockResponse().setBody("[]")
                    path == "/data/drills/parsons.json" -> MockResponse().setBody("[]")
                    path == "/daily" -> MockResponse().setResponseCode(404)
                    path.startsWith("/random") -> {
                        if (returnEmpty) {
                            MockResponse().setBody(
                                """{"ok":true,"data":{"totalAvailable":8,"returned":0,"problems":[],"hasMore":true,"nextOffset":0}}"""
                            )
                        } else {
                            MockResponse().setResponseCode(500)
                        }
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        assertTrue(repository.syncIfNeeded().isSuccess)

        // HTTP 500 must surface failure and NOT insert fallback problems or create a completed session
        val failed = repository.loadNextRoadmapBatch("student-roadmap", "mod-hashing")
        assertTrue(failed.isFailure)
        assertEquals(null, dao.getRoadmapTopicSession("student-roadmap", "mod-hashing"))

        // Empty list returned even with hasMore=true stops further refreshes cleanly
        returnEmpty = true
        val emptyResult = repository.loadNextRoadmapBatch("student-roadmap", "mod-hashing")
        assertTrue(emptyResult.isSuccess)
        assertFalse(emptyResult.getOrThrow().hasMore)
        assertTrue(emptyResult.getOrThrow().addedSlugs.isEmpty())

        val module = repository.observeRoadmaps().first().single().modules.single()
        val session = repository.observeRoadmapTopicSessions().first()["student-roadmap" to "mod-hashing"]
        val solvedAll = initialSlugs.associateWith { UserProgress(slug = it, status = ProblemStatus.SOLVED) }
        val uiState = computeModuleBatchUiState(
            module = module,
            session = session,
            progressMap = solvedAll,
            cachedSlugs = initialSlugs.toSet()
        )
        assertFalse(uiState.stats.canLoadMore)
        assertTrue(uiState.stats.isExhausted)
    }
}

private class InMemoryBatchCatalogDao : CatalogDao {
    private val manifest = MutableStateFlow<ManifestMetadataEntity?>(null)
    private val summaries = MutableStateFlow<List<ProblemSummaryEntity>>(emptyList())
    private val details = MutableStateFlow<Map<String, ProblemDetailEntity>>(emptyMap())
    private val roadmaps = MutableStateFlow<List<RoadmapEntity>>(emptyList())
    private val modules = MutableStateFlow<List<RoadmapModuleEntity>>(emptyList())
    private val topicSessions = MutableStateFlow<Map<Pair<String, String>, RoadmapTopicSessionEntity>>(emptyMap())
    private val patternDrills = MutableStateFlow<List<PatternSprintEntity>>(emptyList())
    private val parsonsDrills = MutableStateFlow<List<ParsonsEntity>>(emptyList())
    private val dailies = MutableStateFlow<Map<String, DailyChallengeEntity>>(emptyMap())

    override fun observeManifest(): Flow<ManifestMetadataEntity?> = manifest
    override suspend fun getManifest(): ManifestMetadataEntity? = manifest.value
    override suspend fun getProblemCount(): Int = summaries.value.size
    override suspend fun getJudgedProblemCount(): Int = summaries.value.count { it.hasPythonJudge }
    override fun observeJudgedProblemCount(): Flow<Int> =
        summaries.map { list -> list.count { it.hasPythonJudge } }
    override fun observeJudgedDifficultyCounts(): Flow<List<CatalogDao.DifficultyJudgeCountTuple>> =
        summaries.map { list ->
            list.filter { it.hasPythonJudge }
                .groupingBy { it.difficulty }
                .eachCount()
                .map { (d, t) -> CatalogDao.DifficultyJudgeCountTuple(d, t) }
        }
    override suspend fun getProblemMetaBySlugs(slugs: List<String>): List<CatalogDao.SlugMetaTuple> =
        summaries.value.filter { it.slug in slugs }
            .map { CatalogDao.SlugMetaTuple(it.slug, it.difficulty, it.pattern) }
    override suspend fun getRandomUnsolvedJudgedSlug(excludedSlug: String?): String? =
        summaries.value.firstOrNull { it.hasPythonJudge && it.slug != excludedSlug }?.slug
    override suspend fun getRandomJudgedSlug(excludedSlug: String?): String? =
        summaries.value.firstOrNull { it.hasPythonJudge && it.slug != excludedSlug }?.slug
    override suspend fun getProblemsBySlugs(slugs: List<String>): List<ProblemSummaryEntity> =
        summaries.value.filter { it.slug in slugs }
    override suspend fun getProblemByApiId(apiId: Int): ProblemSummaryEntity? =
        summaries.value.firstOrNull { it.apiId == apiId }
    override suspend fun getProblemsByApiIds(apiIds: List<Int>): List<ProblemSummaryEntity> =
        summaries.value.filter { it.apiId != null && it.apiId in apiIds }
    override suspend fun getProblemSummary(slug: String): ProblemSummaryEntity? =
        summaries.value.firstOrNull { it.slug == slug }
    override fun observeProblemSummary(slug: String): Flow<ProblemSummaryEntity?> =
        summaries.map { list -> list.firstOrNull { it.slug == slug } }
    override fun observeSolvedApiIds(): Flow<List<Int>> = MutableStateFlow(emptyList())
    override suspend fun filterExistingSlugs(slugs: List<String>): List<String> =
        summaries.value.map { it.slug }.let { existing -> slugs.filter { it in existing } }
    override fun observeAllPatterns(): Flow<List<String>> =
        summaries.map { list -> list.map { it.pattern }.filter { it.isNotEmpty() }.distinct().sorted() }
    override suspend fun getJudgedProblems(): List<ProblemSummaryEntity> =
        summaries.value.filter { it.hasPythonJudge }
    override fun observeAllProblems(): Flow<List<ProblemSummaryEntity>> = summaries
    override fun observeFilteredProblems(
        judgeOnly: Boolean,
        difficulty: String?,
        pattern: String?,
        bookmarkedOnly: Boolean,
        statusFilter: String?
    ): Flow<List<ProblemSummaryEntity>> = summaries
    override fun searchFilteredProblems(
        ftsQuery: String,
        judgeOnly: Boolean,
        difficulty: String?,
        pattern: String?,
        bookmarkedOnly: Boolean,
        statusFilter: String?
    ): Flow<List<ProblemSummaryEntity>> = summaries
    override fun observeProblemDetail(slug: String): Flow<ProblemDetailEntity?> =
        details.map { it[slug] }
    override suspend fun getProblemDetail(slug: String): ProblemDetailEntity? = details.value[slug]
    override suspend fun getProblemDetailByApiId(apiId: Int): ProblemDetailEntity? =
        details.value.values.firstOrNull { it.apiId == apiId }
    override fun observeCachedProblemSlugs(): Flow<List<String>> =
        details.map { map -> map.values.filter { !it.isStale }.map { it.slug } }
    override suspend fun upsertProblemDetail(detail: ProblemDetailEntity) {
        details.update { it + (detail.slug to detail) }
    }
    override fun observeRoadmaps(): Flow<List<RoadmapEntity>> = roadmaps
    override suspend fun getRoadmap(roadmapId: String): RoadmapEntity? =
        roadmaps.value.firstOrNull { it.id == roadmapId }
    override fun observeModulesForRoadmap(roadmapId: String): Flow<List<RoadmapModuleEntity>> =
        modules.map { list -> list.filter { it.roadmapId == roadmapId } }
    override suspend fun getRoadmapModule(roadmapId: String, moduleId: String): RoadmapModuleEntity? =
        modules.value.firstOrNull { it.roadmapId == roadmapId && it.moduleId == moduleId }
    override fun observeRoadmapTopicSessions(): Flow<List<RoadmapTopicSessionEntity>> =
        topicSessions.map { it.values.toList() }
    override suspend fun getRoadmapTopicSession(
        roadmapId: String,
        moduleId: String
    ): RoadmapTopicSessionEntity? = topicSessions.value[roadmapId to moduleId]
    override suspend fun upsertRoadmapTopicSession(session: RoadmapTopicSessionEntity) {
        topicSessions.update { it + ((session.roadmapId to session.moduleId) to session) }
    }
    override suspend fun deleteRoadmapTopicSession(roadmapId: String, moduleId: String) {
        topicSessions.update { it - (roadmapId to moduleId) }
    }
    override fun observePatternDrills(): Flow<List<PatternSprintEntity>> = patternDrills
    override suspend fun getPatternDrill(id: String): PatternSprintEntity? = null
    override fun observeParsonsDrills(): Flow<List<ParsonsEntity>> = parsonsDrills
    override suspend fun getParsonsDrill(id: String): ParsonsEntity? = null
    override fun observeDailyForDate(date: String): Flow<DailyChallengeEntity?> = dailies.map { it[date] }
    override fun observeLatestDaily(): Flow<DailyChallengeEntity?> = dailies.map { it.values.maxByOrNull { d -> d.date } }
    override suspend fun getDailyForDate(date: String): DailyChallengeEntity? = dailies.value[date]
    override suspend fun upsertDaily(daily: DailyChallengeEntity) {
        dailies.value = dailies.value + (daily.date to daily)
    }
    override suspend fun deleteAllSummaries() { summaries.value = emptyList() }
    override suspend fun insertSummaries(items: List<ProblemSummaryEntity>) {
        summaries.value = summaries.value + items
    }
    override suspend fun insertSummariesIgnore(items: List<ProblemSummaryEntity>) {
        val existing = summaries.value.map { it.slug }.toSet()
        summaries.value = summaries.value + items.filter { it.slug !in existing }
    }
    override suspend fun getRandomProblems(
        difficulties: List<String>,
        pattern: String?,
        judgeOnly: Boolean,
        limit: Int
    ): List<ProblemSummaryEntity> = emptyList()
    override suspend fun deleteAllRoadmaps() { roadmaps.value = emptyList() }
    override suspend fun insertRoadmaps(items: List<RoadmapEntity>) { roadmaps.value = items }
    override suspend fun deleteAllRoadmapModules() { modules.value = emptyList() }
    override suspend fun insertRoadmapModules(items: List<RoadmapModuleEntity>) { modules.value = items }
    override suspend fun deleteAllPatternDrills() { patternDrills.value = emptyList() }
    override suspend fun insertPatternDrills(items: List<PatternSprintEntity>) { patternDrills.value = items }
    override suspend fun deleteAllParsonsDrills() { parsonsDrills.value = emptyList() }
    override suspend fun insertParsonsDrills(items: List<ParsonsEntity>) { parsonsDrills.value = items }
    override suspend fun markAllProblemDetailsStale() {
        details.value = details.value.mapValues { (_, v) -> v.copy(isStale = true) }
    }
    override suspend fun upsertManifest(manifest: ManifestMetadataEntity) {
        this.manifest.value = manifest
    }
}
