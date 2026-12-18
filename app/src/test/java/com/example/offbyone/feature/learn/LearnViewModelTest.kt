package com.example.offbyone.feature.learn

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.example.offbyone.core.database.AttemptLogEntity
import com.example.offbyone.core.database.CatalogDao
import com.example.offbyone.core.database.CodeDraftEntity
import com.example.offbyone.core.database.DailyChallengeEntity
import com.example.offbyone.core.database.ManifestMetadataEntity
import com.example.offbyone.core.database.MockSessionEntity
import com.example.offbyone.core.database.ParsonsEntity
import com.example.offbyone.core.database.PatternSprintEntity
import com.example.offbyone.core.database.ProblemDetailEntity
import com.example.offbyone.core.database.ProblemSummaryEntity
import com.example.offbyone.core.database.RoadmapEntity
import com.example.offbyone.core.database.RoadmapModuleEntity
import com.example.offbyone.core.database.RoadmapTopicSessionEntity
import com.example.offbyone.core.database.UserDataDao
import com.example.offbyone.core.database.UserProgressEntity
import com.example.offbyone.core.network.DsaApiService
import com.example.offbyone.core.network.IndexStreamParser
import com.example.offbyone.core.network.NetworkModule
import com.example.offbyone.data.preferences.AppPreferences
import com.example.offbyone.data.repository.CatalogRepository
import com.example.offbyone.data.repository.UserDataRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

@OptIn(ExperimentalCoroutinesApi::class)
class LearnViewModelTest {

    private lateinit var server: MockWebServer
    private lateinit var api: DsaApiService
    private lateinit var catalogDao: LearnFakeCatalogDao
    private lateinit var userDataDao: LearnFakeUserDataDao
    private lateinit var catalogRepository: CatalogRepository
    private lateinit var userDataRepository: UserDataRepository
    private lateinit var appPreferences: AppPreferences
    private val json = NetworkModule.provideJson()
    private val testDispatcher = UnconfinedTestDispatcher()
    private val trackedViewModels = mutableListOf<ViewModel>()

    private fun <T : ViewModel> track(vm: T): T = vm.also { trackedViewModels.add(it) }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(DsaApiService::class.java)
        catalogDao = LearnFakeCatalogDao()
        userDataDao = LearnFakeUserDataDao()
        catalogRepository = CatalogRepository(
            api = api,
            catalogDao = catalogDao,
            indexStreamParser = IndexStreamParser(json),
            json = json
        )
        userDataRepository = UserDataRepository(userDataDao, json)
        appPreferences = AppPreferences(InMemoryPreferencesDataStore())
    }

    @After
    fun tearDown() {
        runBlocking {
            trackedViewModels.forEach { vm ->
                vm.viewModelScope.coroutineContext[Job]?.cancelAndJoin()
            }
            trackedViewModels.clear()
        }
        server.shutdown()
        Dispatchers.resetMain()
    }

    @Test
    fun `switching Student and Pro audience selects corresponding roadmap and falls back offline for topics`() = runBlocking {
        catalogDao.insertRoadmaps(
            listOf(
                RoadmapEntity(
                    id = "student-foundations",
                    title = "DSA Foundations",
                    audience = "student",
                    description = "Core patterns for students"
                ),
                RoadmapEntity(
                    id = "pro-interview-sprint",
                    title = "Pro Interview Sprint",
                    audience = "professional",
                    description = "High-yield interview track"
                )
            )
        )
        catalogDao.insertRoadmapModules(
            listOf(
                RoadmapModuleEntity(
                    roadmapId = "student-foundations",
                    moduleId = "stu-mod-1",
                    orderIndex = 0,
                    title = "Arrays Basics",
                    conceptCardMd = "Use hash maps.",
                    pattern = "Arrays & Hashing",
                    keyTemplatesMd = "seen = {}",
                    problemSlugsJson = """["two-sum"]""",
                    batchSize = 8,
                    totalProblemCount = 1,
                    hasMoreProblems = false
                ),
                RoadmapModuleEntity(
                    roadmapId = "pro-interview-sprint",
                    moduleId = "pro-mod-1",
                    orderIndex = 0,
                    title = "Sliding Window Sprint",
                    conceptCardMd = "Maintain invariant.",
                    pattern = "Sliding Window",
                    keyTemplatesMd = "l = 0",
                    problemSlugsJson = """["min-window"]""",
                    batchSize = 8,
                    totalProblemCount = 1,
                    hasMoreProblems = false
                )
            )
        )
        catalogDao.insertSummaries(
            listOf(
                ProblemSummaryEntity(
                    id = 1,
                    slug = "two-sum",
                    title = "Two Sum",
                    difficulty = "Easy",
                    pattern = "Arrays & Hashing",
                    topicsJson = """["Array"]""",
                    topicsSearchable = "Array",
                    acceptanceRate = 52.0,
                    hasPythonJudge = true,
                    detailPath = "/data/problems/two-sum.json",
                    apiId = 1
                ),
                ProblemSummaryEntity(
                    id = 2,
                    slug = "min-window",
                    title = "Minimum Window Substring",
                    difficulty = "Hard",
                    pattern = "Sliding Window",
                    topicsJson = """["String"]""",
                    topicsSearchable = "String",
                    acceptanceRate = 41.0,
                    hasPythonJudge = true,
                    detailPath = "/data/problems/min-window.json",
                    apiId = 2
                )
            )
        )

        // Dynamic API fails (offline simulation)
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                MockResponse().setResponseCode(500).setBody("""{"ok":false,"error":{"code":"OFFLINE","message":"Offline"}}""")
        }

        val vm = track(
            LearnViewModel(
                catalogRepository = catalogRepository,
                userDataRepository = userDataRepository,
                appPreferences = appPreferences
            )
        )

        val initial = withTimeout(5_000) {
            vm.uiState.first { it.activeRoadmap != null }
        }
        assertEquals("student", initial.selectedAudience)
        assertEquals("student-foundations", initial.activeRoadmap?.id)
        assertEquals(1, initial.studyPlanModules.size)
        assertEquals("stu-mod-1", initial.studyPlanModules.first().module.moduleId)

        // Switch to Pro track
        vm.setAudience("professional")
        val proState = withTimeout(5_000) {
            vm.uiState.first { it.selectedAudience == "professional" && it.activeRoadmap?.id == "pro-interview-sprint" }
        }
        assertEquals("Pro Interview Sprint", proState.activeRoadmap?.title)
        assertEquals("pro-mod-1", proState.studyPlanModules.first().module.moduleId)

        // Switch to Topic Tracks and verify offline Room fallback populates while topicError stays visible
        vm.setMode(LearnMode.TOPIC_TRACKS)
        val topicState = withTimeout(5_000) {
            vm.uiState.first {
                it.mode == LearnMode.TOPIC_TRACKS &&
                    !it.isTopicLoading &&
                    it.offlineFallbackProblems.isNotEmpty()
            }
        }
        assertTrue(topicState.isOfflineTopicFallback)
        assertTrue(!topicState.topicError.isNullOrBlank())
        assertEquals(listOf("two-sum"), topicState.offlineFallbackProblems.map { it.slug })
    }
}

private class InMemoryPreferencesDataStore : DataStore<Preferences> {
    private val state = MutableStateFlow(emptyPreferences())
    override val data: Flow<Preferences> = state
    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        val updated = transform(state.value)
        state.value = updated
        return updated
    }
}

private class LearnFakeCatalogDao : CatalogDao {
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
    override fun observeJudgedProblemCount(): Flow<Int> = summaries.map { l -> l.count { it.hasPythonJudge } }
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
    override suspend fun getRandomUnsolvedJudgedSlug(excludedSlug: String?): String? = null
    override suspend fun getRandomJudgedSlug(excludedSlug: String?): String? = null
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
    override suspend fun getJudgedProblems(): List<ProblemSummaryEntity> = summaries.value.filter { it.hasPythonJudge }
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
    ): Flow<List<ProblemSummaryEntity>> = summaries
    override fun observeProblemDetail(slug: String): Flow<ProblemDetailEntity?> = details.map { it[slug] }
    override suspend fun getProblemDetail(slug: String): ProblemDetailEntity? = details.value[slug]
    override suspend fun getProblemDetailByApiId(apiId: Int): ProblemDetailEntity? = null
    override fun observeCachedProblemSlugs(): Flow<List<String>> =
        details.map { map -> map.values.filter { !it.isStale }.map { it.slug } }
    override suspend fun upsertProblemDetail(detail: ProblemDetailEntity) {
        details.update { it + (detail.slug to detail) }
    }
    override fun observeRoadmaps(): Flow<List<RoadmapEntity>> = roadmaps
    override suspend fun getRoadmap(roadmapId: String): RoadmapEntity? = roadmaps.value.firstOrNull { it.id == roadmapId }
    override fun observeModulesForRoadmap(roadmapId: String): Flow<List<RoadmapModuleEntity>> =
        modules.map { list -> list.filter { it.roadmapId == roadmapId } }
    override suspend fun getRoadmapModule(roadmapId: String, moduleId: String): RoadmapModuleEntity? =
        modules.value.firstOrNull { it.roadmapId == roadmapId && it.moduleId == moduleId }
    override fun observeRoadmapTopicSessions(): Flow<List<RoadmapTopicSessionEntity>> =
        topicSessions.map { it.values.toList() }
    override suspend fun getRoadmapTopicSession(roadmapId: String, moduleId: String): RoadmapTopicSessionEntity? =
        topicSessions.value[roadmapId to moduleId]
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
    override suspend fun upsertDaily(daily: DailyChallengeEntity) { dailies.value = dailies.value + (daily.date to daily) }
    override suspend fun deleteAllSummaries() { summaries.value = emptyList() }
    override suspend fun insertSummaries(items: List<ProblemSummaryEntity>) { summaries.value = summaries.value + items }
    override suspend fun insertSummariesIgnore(items: List<ProblemSummaryEntity>) {}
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
    override suspend fun markAllProblemDetailsStale() {}
    override suspend fun upsertManifest(manifest: ManifestMetadataEntity) { this.manifest.value = manifest }
}

private class LearnFakeUserDataDao : UserDataDao {
    private val progressMap = MutableStateFlow<Map<String, UserProgressEntity>>(emptyMap())
    override fun observeAllProgress(): Flow<List<UserProgressEntity>> = progressMap.map { it.values.toList() }
    override suspend fun getAllProgress(): List<UserProgressEntity> = progressMap.value.values.toList()
    override fun observeProgress(slug: String): Flow<UserProgressEntity?> = progressMap.map { it[slug] }
    override suspend fun getProgress(slug: String): UserProgressEntity? = progressMap.value[slug]
    override fun observeBookmarkedProgress(): Flow<List<UserProgressEntity>> = MutableStateFlow(emptyList())
    override fun observeNotedProgress(): Flow<List<UserProgressEntity>> = MutableStateFlow(emptyList())
    override fun observeDueReviews(nowMillis: Long): Flow<List<UserProgressEntity>> = MutableStateFlow(emptyList())
    override fun observeSolvedApiIdsDirect(): Flow<List<Int>> = MutableStateFlow(emptyList())
    override fun observeSolvedCount(): Flow<Int> = MutableStateFlow(0)
    override suspend fun getSolvedApiIdsDirect(): List<Int> = emptyList()
    override suspend fun updateProgressApiId(slug: String, apiId: Int) {}
    override suspend fun upsertProgress(progress: UserProgressEntity) {
        progressMap.update { it + (progress.slug to progress) }
    }
    override suspend fun upsertProgressList(items: List<UserProgressEntity>) {}
    override suspend fun getDraft(slug: String, language: String): CodeDraftEntity? = null
    override fun observeDraft(slug: String, language: String): Flow<CodeDraftEntity?> = MutableStateFlow(null)
    override suspend fun getAllDrafts(): List<CodeDraftEntity> = emptyList()
    override suspend fun upsertDraft(draft: CodeDraftEntity) {}
    override suspend fun upsertDrafts(items: List<CodeDraftEntity>) {}
    override suspend fun deleteDraft(slug: String, language: String) {}
    override fun observeAllAttempts(): Flow<List<AttemptLogEntity>> = MutableStateFlow(emptyList())
    override suspend fun getAllAttempts(): List<AttemptLogEntity> = emptyList()
    override fun observeAttemptsForSlug(slug: String): Flow<List<AttemptLogEntity>> = MutableStateFlow(emptyList())
    override fun observeAttemptsForDay(epochDay: Long): Flow<List<AttemptLogEntity>> = MutableStateFlow(emptyList())
    override suspend fun insertAttempt(attempt: AttemptLogEntity): Long = 1L
    override suspend fun insertAttempts(items: List<AttemptLogEntity>) {}
    override fun observeMockSessions(): Flow<List<MockSessionEntity>> = MutableStateFlow(emptyList())
    override suspend fun getAllMockSessions(): List<MockSessionEntity> = emptyList()
    override fun observeMockSession(id: Long): Flow<MockSessionEntity?> = MutableStateFlow(null)
    override suspend fun getMockSession(id: Long): MockSessionEntity? = null
    override fun observeActiveMockSession(): Flow<MockSessionEntity?> = MutableStateFlow(null)
    override suspend fun upsertMockSession(session: MockSessionEntity): Long = 1L
    override suspend fun insertMockSessions(items: List<MockSessionEntity>) {}
}
