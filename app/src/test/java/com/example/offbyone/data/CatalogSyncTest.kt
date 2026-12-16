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
import com.example.offbyone.core.network.DsaApiService
import com.example.offbyone.core.network.IndexStreamParser
import com.example.offbyone.core.network.NetworkModule
import com.example.offbyone.data.repository.CatalogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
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
import okhttp3.MediaType.Companion.toMediaType

class CatalogSyncTest {

    private lateinit var server: MockWebServer
    private lateinit var api: DsaApiService
    private lateinit var dao: FakeCatalogDao
    private lateinit var repository: CatalogRepository
    private val json = NetworkModule.provideJson()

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
        dao = FakeCatalogDao()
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

    private fun readFixture(path: String): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream("fixtures/$path"))
            .bufferedReader().use { it.readText() }

    @Test
    fun `sync downloads all catalog files and matches manifest counts`() = runTest {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when (request.path) {
                    "/data/manifest.json" -> MockResponse().setBody(readFixture("manifest.json"))
                    "/data/index.json" -> MockResponse().setBody(readFixture("index.json"))
                    "/data/roadmaps.json" -> MockResponse().setBody(readFixture("roadmaps.json"))
                    "/data/drills/pattern-sprint.json" -> MockResponse().setBody(readFixture("pattern-sprint.json"))
                    "/data/drills/parsons.json" -> MockResponse().setBody(readFixture("parsons.json"))
                    "/daily" -> MockResponse().setBody(readFixture("daily.json"))
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val result = repository.syncIfNeeded()
        assertTrue(result.isSuccess)
        val manifest = result.getOrThrow()
        assertEquals(3907, manifest.totalProblems)
        assertEquals(3907, dao.getProblemCount())
        assertEquals(27, dao.getJudgedProblemCount())

        // Offline daily is cached under server-returned date
        val daily = repository.observeDailyChallenge("2026-12-17").first()
        assertNotNull(daily)
        assertEquals("2026-12-16", daily?.date)
        assertEquals("array-partition", daily?.problemSlug)

        // Second sync with same manifest should be a no-op
        val requestCountBefore = server.requestCount
        val second = repository.syncIfNeeded()
        assertTrue(second.isSuccess)
        // Only manifest + daily checked, not index/roadmaps/drills
        assertEquals(requestCountBefore + 2, server.requestCount)
    }

    @Test
    fun `failed sync leaves previous catalog intact`() = runTest {
        // Initial successful sync
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when (request.path) {
                    "/data/manifest.json" -> MockResponse().setBody(readFixture("manifest.json"))
                    "/data/index.json" -> MockResponse().setBody(readFixture("index.json"))
                    "/data/roadmaps.json" -> MockResponse().setBody(readFixture("roadmaps.json"))
                    "/data/drills/pattern-sprint.json" -> MockResponse().setBody(readFixture("pattern-sprint.json"))
                    "/data/drills/parsons.json" -> MockResponse().setBody(readFixture("parsons.json"))
                    "/daily" -> MockResponse().setBody(readFixture("daily.json"))
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }
        assertTrue(repository.syncIfNeeded().isSuccess)
        assertEquals(3907, dao.getProblemCount())

        // Bump manifest version, but fail roadmaps.json -> old data must survive
        val bumpedManifest = readFixture("manifest.json").replace("\"version\": 1", "\"version\": 2")
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when (request.path) {
                    "/data/manifest.json" -> MockResponse().setBody(bumpedManifest)
                    "/data/index.json" -> MockResponse().setBody(readFixture("index.json"))
                    "/data/roadmaps.json" -> MockResponse().setResponseCode(500)
                    else -> MockResponse().setResponseCode(500)
                }
            }
        }

        val failed = repository.syncIfNeeded()
        assertTrue(failed.isFailure)
        assertEquals(3907, dao.getProblemCount())
        assertEquals(1, dao.getManifest()?.version)
    }

    @Test
    fun `airplane mode preserves catalog and computes deterministic fallback daily`() = runTest {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when (request.path) {
                    "/data/manifest.json" -> MockResponse().setBody(readFixture("manifest.json"))
                    "/data/index.json" -> MockResponse().setBody(readFixture("index.json"))
                    "/data/roadmaps.json" -> MockResponse().setBody(readFixture("roadmaps.json"))
                    "/data/drills/pattern-sprint.json" -> MockResponse().setBody(readFixture("pattern-sprint.json"))
                    "/data/drills/parsons.json" -> MockResponse().setBody(readFixture("parsons.json"))
                    "/daily" -> MockResponse().setResponseCode(503) // offline for daily
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        assertTrue(repository.syncIfNeeded().isSuccess)
        server.shutdown()

        val fallbackA = repository.observeDailyChallenge("2026-12-17").first()
        val fallbackB = repository.observeDailyChallenge("2026-12-17").first()
        assertNotNull(fallbackA)
        assertTrue(fallbackA!!.isOfflineFallback)
        assertEquals(fallbackA.problemSlug, fallbackB?.problemSlug)
        assertFalse(repository.observeProblems("", true, null, null, false, null).first().isEmpty())
    }
}

private class FakeCatalogDao : CatalogDao {
    private val manifest = MutableStateFlow<ManifestMetadataEntity?>(null)
    private val summaries = MutableStateFlow<List<ProblemSummaryEntity>>(emptyList())
    private val details = MutableStateFlow<Map<String, ProblemDetailEntity>>(emptyMap())
    private val roadmaps = MutableStateFlow<List<RoadmapEntity>>(emptyList())
    private val modules = MutableStateFlow<List<RoadmapModuleEntity>>(emptyList())
    private val patternDrills = MutableStateFlow<List<PatternSprintEntity>>(emptyList())
    private val parsonsDrills = MutableStateFlow<List<ParsonsEntity>>(emptyList())
    private val dailies = MutableStateFlow<Map<String, DailyChallengeEntity>>(emptyMap())

    override fun observeManifest(): Flow<ManifestMetadataEntity?> = manifest
    override suspend fun getManifest(): ManifestMetadataEntity? = manifest.value
    override suspend fun getProblemCount(): Int = summaries.value.size
    override suspend fun getJudgedProblemCount(): Int = summaries.value.count { it.hasPythonJudge }
    override suspend fun getProblemsBySlugs(slugs: List<String>): List<ProblemSummaryEntity> =
        summaries.value.filter { it.slug in slugs }

    override suspend fun getProblemSummary(slug: String): ProblemSummaryEntity? =
        summaries.value.firstOrNull { it.slug == slug }

    override fun observeProblemSummary(slug: String): Flow<ProblemSummaryEntity?> =
        summaries.map { list -> list.firstOrNull { it.slug == slug } }

    override suspend fun filterExistingSlugs(slugs: List<String>): List<String> {
        val all = summaries.value.map { it.slug }.toSet()
        return slugs.filter { it in all }
    }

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
    ): Flow<List<ProblemSummaryEntity>> = summaries.map { list ->
        list.filter {
            (!judgeOnly || it.hasPythonJudge) &&
                (difficulty == null || it.difficulty == difficulty) &&
                (pattern == null || it.pattern == pattern)
        }
    }

    override fun searchFilteredProblems(
        ftsQuery: String,
        judgeOnly: Boolean,
        difficulty: String?,
        pattern: String?,
        bookmarkedOnly: Boolean,
        statusFilter: String?
    ): Flow<List<ProblemSummaryEntity>> = observeFilteredProblems(
        judgeOnly, difficulty, pattern, bookmarkedOnly, statusFilter
    )

    override fun observeProblemDetail(slug: String): Flow<ProblemDetailEntity?> =
        details.map { it[slug] }

    override suspend fun getProblemDetail(slug: String): ProblemDetailEntity? = details.value[slug]

    override fun observeCachedProblemSlugs(): Flow<List<String>> =
        details.map { map -> map.values.filter { !it.isStale }.map { it.slug } }

    override suspend fun upsertProblemDetail(detail: ProblemDetailEntity) {
        details.value = details.value + (detail.slug to detail)
    }

    override fun observeRoadmaps(): Flow<List<RoadmapEntity>> = roadmaps
    override fun observeModulesForRoadmap(roadmapId: String): Flow<List<RoadmapModuleEntity>> =
        modules.map { list -> list.filter { it.roadmapId == roadmapId } }

    override suspend fun getRoadmapModule(roadmapId: String, moduleId: String): RoadmapModuleEntity? =
        modules.value.firstOrNull { it.roadmapId == roadmapId && it.moduleId == moduleId }

    override fun observePatternDrills(): Flow<List<PatternSprintEntity>> = patternDrills
    override suspend fun getPatternDrill(id: String): PatternSprintEntity? =
        patternDrills.value.firstOrNull { it.id == id }

    override fun observeParsonsDrills(): Flow<List<ParsonsEntity>> = parsonsDrills
    override suspend fun getParsonsDrill(id: String): ParsonsEntity? =
        parsonsDrills.value.firstOrNull { it.id == id }

    override fun observeDailyForDate(date: String): Flow<DailyChallengeEntity?> =
        dailies.map { it[date] }

    override fun observeLatestDaily(): Flow<DailyChallengeEntity?> =
        dailies.map { it.values.maxByOrNull { d -> d.date } }

    override suspend fun getDailyForDate(date: String): DailyChallengeEntity? = dailies.value[date]

    override suspend fun upsertDaily(daily: DailyChallengeEntity) {
        dailies.value = dailies.value + (daily.date to daily)
    }

    override suspend fun deleteAllSummaries() {
        summaries.value = emptyList()
    }

    override suspend fun insertSummaries(items: List<ProblemSummaryEntity>) {
        summaries.value = summaries.value + items
    }

    override suspend fun deleteAllRoadmaps() {
        roadmaps.value = emptyList()
    }

    override suspend fun insertRoadmaps(items: List<RoadmapEntity>) {
        roadmaps.value = items
    }

    override suspend fun deleteAllRoadmapModules() {
        modules.value = emptyList()
    }

    override suspend fun insertRoadmapModules(items: List<RoadmapModuleEntity>) {
        modules.value = items
    }

    override suspend fun deleteAllPatternDrills() {
        patternDrills.value = emptyList()
    }

    override suspend fun insertPatternDrills(items: List<PatternSprintEntity>) {
        patternDrills.value = items
    }

    override suspend fun deleteAllParsonsDrills() {
        parsonsDrills.value = emptyList()
    }

    override suspend fun insertParsonsDrills(items: List<ParsonsEntity>) {
        parsonsDrills.value = items
    }

    override suspend fun markAllProblemDetailsStale() {
        details.value = details.value.mapValues { (_, v) -> v.copy(isStale = true) }
    }

    override suspend fun upsertManifest(manifest: ManifestMetadataEntity) {
        this.manifest.value = manifest
    }
}
