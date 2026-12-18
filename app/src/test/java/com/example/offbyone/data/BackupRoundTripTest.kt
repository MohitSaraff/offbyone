package com.example.offbyone.data

import com.example.offbyone.core.database.AttemptLogEntity
import com.example.offbyone.core.database.CodeDraftEntity
import com.example.offbyone.core.database.MockSessionEntity
import com.example.offbyone.core.database.UserDataDao
import com.example.offbyone.core.database.UserProgressEntity
import com.example.offbyone.core.network.NetworkModule
import com.example.offbyone.data.repository.UserDataRepository
import com.example.offbyone.feature.home.HomeViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BackupRoundTripTest {

    private lateinit var sourceDao: FakeUserDataDao
    private lateinit var targetDao: FakeUserDataDao
    private lateinit var sourceRepo: UserDataRepository
    private lateinit var targetRepo: UserDataRepository
    private val json = NetworkModule.provideJson()

    @Before
    fun setUp() {
        sourceDao = FakeUserDataDao()
        targetDao = FakeUserDataDao()
        sourceRepo = UserDataRepository(sourceDao, json)
        targetRepo = UserDataRepository(targetDao, json)
    }

    @Test
    fun `export and import round trip restores progress drafts attempts and mocks`() = runTest {
        sourceDao.upsertProgress(
            UserProgressEntity(
                slug = "array-contains-duplicate",
                status = "solved",
                isBookmarked = true,
                notesMd = "Use a hash set",
                fsrsStability = 3.173,
                fsrsDifficulty = 5.28,
                fsrsReps = 1,
                fsrsLapses = 0,
                lastReviewedAt = 1_000L,
                nextReviewAt = 260_200_000L,
                lastSolvedAt = 1_000L,
                updatedAt = 2_000L
            )
        )
        sourceDao.upsertDraft(
            CodeDraftEntity(
                slug = "array-contains-duplicate",
                language = "python",
                code = "class Solution:\n    def solve(self, nums):\n        return len(nums) != len(set(nums))",
                updatedAt = 2_500L
            )
        )
        sourceDao.insertAttempt(
            AttemptLogEntity(
                slug = "array-contains-duplicate",
                mode = "submit",
                verdict = "AC",
                passed = 87,
                total = 87,
                runtimeMs = 42L,
                epochDay = 20000L,
                createdAt = 1_500L
            )
        )
        sourceDao.upsertMockSession(
            MockSessionEntity(
                title = "2 Medium · 45 min",
                problemSlugsJson = "[\"array-nesting\",\"container-with-most-water\"]",
                durationMinutes = 45,
                startedAt = 1_000L,
                completedAt = 2_000L,
                solvedCount = 2
            )
        )

        val exported = sourceRepo.exportBackupJson(nowMillis = 5_000L)
        val result = targetRepo.importBackupJson(exported)

        assertTrue(result.isSuccess)
        assertEquals(4, result.getOrNull())

        val restoredProgress = targetDao.getProgress("array-contains-duplicate")
        assertEquals("solved", restoredProgress?.status)
        assertTrue(restoredProgress?.isBookmarked == true)
        assertEquals("Use a hash set", restoredProgress?.notesMd)

        val restoredDraft = targetDao.getDraft("array-contains-duplicate", "python")
        assertTrue(restoredDraft?.code?.contains("set(nums)") == true)

        assertEquals(1, targetDao.getAllAttempts().size)
        assertEquals(1, targetDao.getAllMockSessions().size)
    }

    @Test
    fun `import merges by newest timestamp and keeps newer local records`() = runTest {
        // Older backup record
        sourceDao.upsertProgress(
            UserProgressEntity(
                slug = "power-of-two",
                status = "attempted",
                isBookmarked = false,
                notesMd = "Old note",
                fsrsStability = 0.4,
                fsrsDifficulty = 7.0,
                fsrsReps = 1,
                fsrsLapses = 0,
                lastReviewedAt = 1_000L,
                nextReviewAt = 87_400_000L,
                lastSolvedAt = null,
                updatedAt = 1_000L
            )
        )
        sourceDao.upsertDraft(
            CodeDraftEntity(slug = "power-of-two", language = "python", code = "# old", updatedAt = 1_000L)
        )

        // Newer local record on target
        targetDao.upsertProgress(
            UserProgressEntity(
                slug = "power-of-two",
                status = "solved",
                isBookmarked = true,
                notesMd = "Newer local note",
                fsrsStability = 15.69,
                fsrsDifficulty = 2.0,
                fsrsReps = 2,
                fsrsLapses = 0,
                lastReviewedAt = 9_000L,
                nextReviewAt = 1_000_000_000L,
                lastSolvedAt = 9_000L,
                updatedAt = 9_000L
            )
        )
        targetDao.upsertDraft(
            CodeDraftEntity(slug = "power-of-two", language = "python", code = "# newer local", updatedAt = 9_000L)
        )

        val exported = sourceRepo.exportBackupJson(nowMillis = 10_000L)
        val result = targetRepo.importBackupJson(exported)

        assertTrue(result.isSuccess)
        assertEquals(0, result.getOrNull())
        assertEquals("solved", targetDao.getProgress("power-of-two")?.status)
        assertEquals("Newer local note", targetDao.getProgress("power-of-two")?.notesMd)
        assertEquals("# newer local", targetDao.getDraft("power-of-two", "python")?.code)
    }

    @Test
    fun `import rejects malformed json and unsupported schema version`() = runTest {
        val badJson = targetRepo.importBackupJson("{not valid json")
        assertTrue(badJson.isFailure)

        val badVersion = targetRepo.importBackupJson("""{"schemaVersion":99,"exportedAt":1}""")
        assertTrue(badVersion.isFailure)
    }

    @Test
    fun `streak and today solved count compute accurately`() {
        val today = 20000L
        val attempts = listOf(
            AttemptLogEntity(1, "p1", "submit", "AC", 5, 5, 10, today, 100),
            AttemptLogEntity(2, "p1", "submit", "AC", 5, 5, 10, today, 110), // duplicate slug same day
            AttemptLogEntity(3, "p2", "submit", "WA", 2, 5, 10, today - 1, 90),
            AttemptLogEntity(4, "p3", "submit", "AC", 5, 5, 10, today - 2, 80),
            AttemptLogEntity(5, "p4", "submit", "AC", 5, 5, 10, today - 4, 70) // gap at today - 3
        )
        val (streak, todaySolved) = HomeViewModel.computeStreakAndTodaySolved(attempts, today)
        assertEquals(3, streak)
        assertEquals(1, todaySolved)
    }

    private class FakeUserDataDao : UserDataDao {
        private val progressMap = MutableStateFlow<Map<String, UserProgressEntity>>(emptyMap())
        private val draftMap = MutableStateFlow<Map<Pair<String, String>, CodeDraftEntity>>(emptyMap())
        private val attemptsList = MutableStateFlow<List<AttemptLogEntity>>(emptyList())
        private val mocksList = MutableStateFlow<List<MockSessionEntity>>(emptyList())
        private var nextAttemptId = 1L
        private var nextMockId = 1L

        override fun observeAllProgress(): Flow<List<UserProgressEntity>> =
            progressMap.map { it.values.toList() }

        override suspend fun getAllProgress(): List<UserProgressEntity> = progressMap.value.values.toList()

        override fun observeProgress(slug: String): Flow<UserProgressEntity?> =
            progressMap.map { it[slug] }

        override suspend fun getProgress(slug: String): UserProgressEntity? = progressMap.value[slug]

        override fun observeBookmarkedProgress(): Flow<List<UserProgressEntity>> =
            progressMap.map { m -> m.values.filter { it.isBookmarked } }

        override fun observeNotedProgress(): Flow<List<UserProgressEntity>> =
            progressMap.map { m -> m.values.filter { it.notesMd.isNotEmpty() } }

        override fun observeDueReviews(nowMillis: Long): Flow<List<UserProgressEntity>> =
            progressMap.map { m -> m.values.filter { it.nextReviewAt != null && it.nextReviewAt <= nowMillis } }

        override fun observeSolvedApiIdsDirect(): Flow<List<Int>> =
            progressMap.map { m ->
                m.values.filter { it.status == "solved" && it.apiId != null }.mapNotNull { it.apiId }.distinct()
            }

        override fun observeSolvedCount(): Flow<Int> =
            progressMap.map { m -> m.values.count { it.status == "solved" } }

        override suspend fun getSolvedApiIdsDirect(): List<Int> =
            progressMap.value.values.filter { it.status == "solved" && it.apiId != null }.mapNotNull { it.apiId }.distinct()

        override suspend fun updateProgressApiId(slug: String, apiId: Int) {
            val current = progressMap.value[slug] ?: return
            if (current.apiId == null) {
                progressMap.value = progressMap.value + (slug to current.copy(apiId = apiId))
            }
        }

        override suspend fun upsertProgress(progress: UserProgressEntity) {
            progressMap.value = progressMap.value + (progress.slug to progress)
        }

        override suspend fun upsertProgressList(items: List<UserProgressEntity>) {
            val copy = progressMap.value.toMutableMap()
            items.forEach { copy[it.slug] = it }
            progressMap.value = copy
        }

        override suspend fun getDraft(slug: String, language: String): CodeDraftEntity? =
            draftMap.value[slug to language]

        override fun observeDraft(slug: String, language: String): Flow<CodeDraftEntity?> =
            draftMap.map { it[slug to language] }

        override suspend fun getAllDrafts(): List<CodeDraftEntity> = draftMap.value.values.toList()

        override suspend fun upsertDraft(draft: CodeDraftEntity) {
            draftMap.value = draftMap.value + ((draft.slug to draft.language) to draft)
        }

        override suspend fun upsertDrafts(items: List<CodeDraftEntity>) {
            val copy = draftMap.value.toMutableMap()
            items.forEach { copy[it.slug to it.language] = it }
            draftMap.value = copy
        }

        override suspend fun deleteDraft(slug: String, language: String) {
            draftMap.value = draftMap.value - (slug to language)
        }

        override fun observeAllAttempts(): Flow<List<AttemptLogEntity>> = attemptsList

        override suspend fun getAllAttempts(): List<AttemptLogEntity> = attemptsList.value

        override fun observeAttemptsForSlug(slug: String): Flow<List<AttemptLogEntity>> =
            attemptsList.map { list -> list.filter { it.slug == slug } }

        override fun observeAttemptsForDay(epochDay: Long): Flow<List<AttemptLogEntity>> =
            attemptsList.map { list -> list.filter { it.epochDay == epochDay } }

        override suspend fun insertAttempt(attempt: AttemptLogEntity): Long {
            val id = if (attempt.id == 0L) nextAttemptId++ else attempt.id
            attemptsList.value = attemptsList.value + attempt.copy(id = id)
            return id
        }

        override suspend fun insertAttempts(items: List<AttemptLogEntity>) {
            items.forEach { insertAttempt(it) }
        }

        override fun observeMockSessions(): Flow<List<MockSessionEntity>> = mocksList

        override suspend fun getAllMockSessions(): List<MockSessionEntity> = mocksList.value

        override fun observeMockSession(id: Long): Flow<MockSessionEntity?> =
            mocksList.map { list -> list.firstOrNull { it.id == id } }

        override suspend fun getMockSession(id: Long): MockSessionEntity? =
            mocksList.value.firstOrNull { it.id == id }

        override fun observeActiveMockSession(): Flow<MockSessionEntity?> =
            mocksList.map { list -> list.firstOrNull { it.completedAt == null } }

        override suspend fun upsertMockSession(session: MockSessionEntity): Long {
            val id = if (session.id == 0L) nextMockId++ else session.id
            val updated = session.copy(id = id)
            mocksList.value = mocksList.value.filterNot { it.id == id } + updated
            return id
        }

        override suspend fun insertMockSessions(items: List<MockSessionEntity>) {
            items.forEach { upsertMockSession(it) }
        }
    }
}
