package com.example.offbyone.data.repository

import com.example.offbyone.core.database.AttemptLogEntity
import com.example.offbyone.core.database.CodeDraftEntity
import com.example.offbyone.core.database.MockSessionEntity
import com.example.offbyone.core.database.UserDataDao
import com.example.offbyone.core.database.UserProgressEntity
import com.example.offbyone.domain.model.ProblemStatus
import com.example.offbyone.domain.model.UserProgress
import com.example.offbyone.domain.util.SolvedBitmaskCodec
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupBundle(
    val schemaVersion: Int = 1,
    val exportedAt: Long = 0L,
    val progress: List<BackupProgress> = emptyList(),
    val drafts: List<BackupDraft> = emptyList(),
    val attempts: List<BackupAttempt> = emptyList(),
    val mockSessions: List<BackupMockSession> = emptyList()
)

@Serializable
data class BackupProgress(
    val slug: String,
    val status: String,
    val isBookmarked: Boolean,
    val notesMd: String,
    val fsrsStability: Double,
    val fsrsDifficulty: Double,
    val fsrsReps: Int,
    val fsrsLapses: Int,
    val lastReviewedAt: Long?,
    val nextReviewAt: Long?,
    val lastSolvedAt: Long?,
    val updatedAt: Long,
    val apiId: Int? = null
)

@Serializable
data class BackupDraft(
    val slug: String,
    val language: String,
    val code: String,
    val updatedAt: Long
)

@Serializable
data class BackupAttempt(
    val slug: String,
    val mode: String,
    val verdict: String,
    val passed: Int,
    val total: Int,
    val runtimeMs: Long,
    val epochDay: Long,
    val createdAt: Long
)

@Serializable
data class BackupMockSession(
    val title: String,
    val problemSlugs: List<String>,
    val durationMinutes: Int,
    val startedAt: Long,
    val completedAt: Long?,
    val solvedCount: Int
)

@Singleton
class UserDataRepository @Inject constructor(
    private val userDataDao: UserDataDao,
    private val json: Json
) {
    fun observeAllProgress(): Flow<Map<String, UserProgress>> =
        userDataDao.observeAllProgress().map { list ->
            list.associate { it.slug to it.toDomain() }
        }

    fun observeProgress(slug: String): Flow<UserProgress> =
        userDataDao.observeProgress(slug).map { it?.toDomain() ?: UserProgress(slug = slug) }

    fun observeBookmarkedSlugs(): Flow<List<UserProgress>> =
        userDataDao.observeBookmarkedProgress().map { list -> list.map { it.toDomain() } }

    fun observeNotedProgress(): Flow<List<UserProgress>> =
        userDataDao.observeNotedProgress().map { list -> list.map { it.toDomain() } }

    fun observeDueReviews(nowMillis: Long = System.currentTimeMillis()): Flow<List<UserProgress>> =
        userDataDao.observeDueReviews(nowMillis).map { list -> list.map { it.toDomain() } }

    fun observeAllAttempts(): Flow<List<AttemptLogEntity>> =
        userDataDao.observeAllAttempts()

    fun observeAttemptsForSlug(slug: String): Flow<List<AttemptLogEntity>> =
        userDataDao.observeAttemptsForSlug(slug)

    fun observeMockSessions(): Flow<List<MockSessionEntity>> =
        userDataDao.observeMockSessions()

    fun observeMockSession(id: Long): Flow<MockSessionEntity?> =
        userDataDao.observeMockSession(id)

    fun observeActiveMockSession(): Flow<MockSessionEntity?> =
        userDataDao.observeActiveMockSession()

    fun observeSolvedApiIdsDirect(): Flow<Set<Int>> =
        userDataDao.observeSolvedApiIdsDirect().map { it.toSet() }

    fun observeSolvedCount(): Flow<Int> =
        userDataDao.observeSolvedCount()

    fun observeSolvedBitsDirect(): Flow<String> =
        userDataDao.observeSolvedApiIdsDirect().map { SolvedBitmaskCodec.encode(it) }

    suspend fun getDraft(slug: String, language: String = "python"): String? =
        userDataDao.getDraft(slug, language)?.code

    suspend fun saveDraft(slug: String, code: String, language: String = "python") {
        userDataDao.upsertDraft(
            CodeDraftEntity(
                slug = slug,
                language = language,
                code = code,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteDraft(slug: String, language: String = "python") {
        userDataDao.deleteDraft(slug, language)
    }

    suspend fun toggleBookmark(slug: String, apiId: Int? = null) {
        val now = System.currentTimeMillis()
        val current = userDataDao.getProgress(slug) ?: defaultProgressEntity(slug, now, apiId)
        userDataDao.upsertProgress(
            current.copy(
                isBookmarked = !current.isBookmarked,
                apiId = apiId ?: current.apiId,
                updatedAt = now
            )
        )
    }

    suspend fun saveNotes(slug: String, notesMd: String, apiId: Int? = null) {
        val now = System.currentTimeMillis()
        val current = userDataDao.getProgress(slug) ?: defaultProgressEntity(slug, now, apiId)
        userDataDao.upsertProgress(
            current.copy(
                notesMd = notesMd,
                apiId = apiId ?: current.apiId,
                updatedAt = now
            )
        )
    }

    suspend fun linkApiIdIfMissing(slug: String, apiId: Int) {
        if (apiId > 0 && slug.isNotBlank()) {
            userDataDao.updateProgressApiId(slug, apiId)
        }
    }

    suspend fun setProblemSolved(
        slug: String,
        solved: Boolean,
        apiId: Int? = null,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val current = userDataDao.getProgress(slug) ?: defaultProgressEntity(slug, nowMillis, apiId)
        val resolvedApiId = apiId ?: current.apiId
        if (solved) {
            userDataDao.upsertProgress(
                current.copy(
                    status = ProblemStatus.SOLVED.storageValue,
                    lastSolvedAt = current.lastSolvedAt ?: nowMillis,
                    updatedAt = nowMillis,
                    apiId = resolvedApiId
                )
            )
        } else {
            userDataDao.upsertProgress(
                current.copy(
                    status = ProblemStatus.ATTEMPTED.storageValue,
                    updatedAt = nowMillis,
                    apiId = resolvedApiId
                )
            )
        }
    }

    suspend fun recordAttempt(
        slug: String,
        mode: String,
        verdict: String,
        passed: Int,
        total: Int,
        runtimeMs: Long,
        nowMillis: Long = System.currentTimeMillis(),
        apiId: Int? = null
    ) {
        val epochDay = Instant.ofEpochMilli(nowMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .toEpochDay()
        userDataDao.insertAttempt(
            AttemptLogEntity(
                slug = slug,
                mode = mode,
                verdict = verdict,
                passed = passed,
                total = total,
                runtimeMs = runtimeMs,
                epochDay = epochDay,
                createdAt = nowMillis
            )
        )
        if (mode == "submit" || mode == "mock" || mode == "practice_mark") {
            val current = userDataDao.getProgress(slug) ?: defaultProgressEntity(slug, nowMillis, apiId)
            val isAc = verdict == "AC"
            val newStatus = when {
                isAc -> ProblemStatus.SOLVED.storageValue
                current.status == ProblemStatus.SOLVED.storageValue -> ProblemStatus.SOLVED.storageValue
                else -> ProblemStatus.ATTEMPTED.storageValue
            }
            userDataDao.upsertProgress(
                current.copy(
                    status = newStatus,
                    lastSolvedAt = if (isAc) nowMillis else current.lastSolvedAt,
                    updatedAt = nowMillis,
                    apiId = apiId ?: current.apiId
                )
            )
        }
    }

    suspend fun updateFsrsSchedule(
        slug: String,
        stability: Double,
        difficulty: Double,
        reps: Int,
        lapses: Int,
        reviewedAt: Long,
        nextReviewAt: Long
    ) {
        val current = userDataDao.getProgress(slug) ?: defaultProgressEntity(slug, reviewedAt)
        userDataDao.upsertProgress(
            current.copy(
                status = if (current.status == ProblemStatus.UNSEEN.storageValue) {
                    ProblemStatus.SOLVED.storageValue
                } else {
                    current.status
                },
                fsrsStability = stability,
                fsrsDifficulty = difficulty,
                fsrsReps = reps,
                fsrsLapses = lapses,
                lastReviewedAt = reviewedAt,
                nextReviewAt = nextReviewAt,
                updatedAt = reviewedAt
            )
        )
    }

    suspend fun createMockSession(
        title: String,
        problemSlugs: List<String>,
        durationMinutes: Int
    ): Long {
        val now = System.currentTimeMillis()
        return userDataDao.upsertMockSession(
            MockSessionEntity(
                title = title,
                problemSlugsJson = json.encodeToString(problemSlugs),
                durationMinutes = durationMinutes,
                startedAt = now,
                completedAt = null,
                solvedCount = 0
            )
        )
    }

    suspend fun completeMockSession(sessionId: Long, solvedCount: Int) {
        val existing = userDataDao.getMockSession(sessionId) ?: return
        userDataDao.upsertMockSession(
            existing.copy(
                completedAt = System.currentTimeMillis(),
                solvedCount = solvedCount
            )
        )
    }

    suspend fun refreshMockSolvedCount(sessionId: Long) {
        val existing = userDataDao.getMockSession(sessionId) ?: return
        val slugs = runCatching {
            json.decodeFromString<List<String>>(existing.problemSlugsJson)
        }.getOrDefault(emptyList())
        if (slugs.isEmpty()) return
        val solved = slugs.count { slug ->
            userDataDao.getProgress(slug)?.status == ProblemStatus.SOLVED.storageValue
        }
        userDataDao.upsertMockSession(existing.copy(solvedCount = solved))
    }

    suspend fun exportBackupJson(nowMillis: Long = System.currentTimeMillis()): String =
        withContext(Dispatchers.IO) {
            val bundle = BackupBundle(
                schemaVersion = 1,
                exportedAt = nowMillis,
                progress = userDataDao.getAllProgress().map {
                    BackupProgress(
                        slug = it.slug,
                        status = it.status,
                        isBookmarked = it.isBookmarked,
                        notesMd = it.notesMd,
                        fsrsStability = it.fsrsStability,
                        fsrsDifficulty = it.fsrsDifficulty,
                        fsrsReps = it.fsrsReps,
                        fsrsLapses = it.fsrsLapses,
                        lastReviewedAt = it.lastReviewedAt,
                        nextReviewAt = it.nextReviewAt,
                        lastSolvedAt = it.lastSolvedAt,
                        updatedAt = it.updatedAt,
                        apiId = it.apiId
                    )
                },
                drafts = userDataDao.getAllDrafts().map {
                    BackupDraft(
                        slug = it.slug,
                        language = it.language,
                        code = it.code,
                        updatedAt = it.updatedAt
                    )
                },
                attempts = userDataDao.getAllAttempts().map {
                    BackupAttempt(
                        slug = it.slug,
                        mode = it.mode,
                        verdict = it.verdict,
                        passed = it.passed,
                        total = it.total,
                        runtimeMs = it.runtimeMs,
                        epochDay = it.epochDay,
                        createdAt = it.createdAt
                    )
                },
                mockSessions = userDataDao.getAllMockSessions().map {
                    BackupMockSession(
                        title = it.title,
                        problemSlugs = runCatching {
                            json.decodeFromString<List<String>>(it.problemSlugsJson)
                        }.getOrDefault(emptyList()),
                        durationMinutes = it.durationMinutes,
                        startedAt = it.startedAt,
                        completedAt = it.completedAt,
                        solvedCount = it.solvedCount
                    )
                }
            )
            json.encodeToString(bundle)
        }

    suspend fun importBackupJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val bundle = json.decodeFromString<BackupBundle>(rawJson)
            if (bundle.schemaVersion !in 1..1) {
                return@withContext Result.failure(
                    IllegalArgumentException("Unsupported backup version: ${bundle.schemaVersion}")
                )
            }

            val existingProgress = userDataDao.getAllProgress().associateBy { it.slug }
            val mergedProgress = bundle.progress.mapNotNull { incoming ->
                if (incoming.slug.isBlank()) return@mapNotNull null
                val local = existingProgress[incoming.slug]
                val incomingTime = maxOf(incoming.updatedAt, incoming.lastReviewedAt ?: 0L, incoming.lastSolvedAt ?: 0L)
                val localTime = local?.let { maxOf(it.updatedAt, it.lastReviewedAt ?: 0L, it.lastSolvedAt ?: 0L) } ?: -1L
                if (local == null || incomingTime >= localTime) {
                    UserProgressEntity(
                        slug = incoming.slug,
                        status = incoming.status,
                        isBookmarked = incoming.isBookmarked,
                        notesMd = incoming.notesMd,
                        fsrsStability = incoming.fsrsStability,
                        fsrsDifficulty = incoming.fsrsDifficulty,
                        fsrsReps = incoming.fsrsReps,
                        fsrsLapses = incoming.fsrsLapses,
                        lastReviewedAt = incoming.lastReviewedAt,
                        nextReviewAt = incoming.nextReviewAt,
                        lastSolvedAt = incoming.lastSolvedAt,
                        updatedAt = incomingTime.coerceAtLeast(0L),
                        apiId = incoming.apiId ?: local?.apiId
                    )
                } else {
                    null
                }
            }

            val existingDrafts = userDataDao.getAllDrafts().associateBy { it.slug to it.language }
            val mergedDrafts = bundle.drafts.mapNotNull { incoming ->
                if (incoming.slug.isBlank() || incoming.language.isBlank()) return@mapNotNull null
                val local = existingDrafts[incoming.slug to incoming.language]
                if (local == null || incoming.updatedAt >= local.updatedAt) {
                    CodeDraftEntity(
                        slug = incoming.slug,
                        language = incoming.language,
                        code = incoming.code,
                        updatedAt = incoming.updatedAt
                    )
                } else {
                    null
                }
            }

            val existingAttempts = userDataDao.getAllAttempts()
                .map { Triple(it.slug, it.createdAt, it.verdict) }
                .toSet()
            val newAttempts = bundle.attempts.filter {
                it.slug.isNotBlank() && Triple(it.slug, it.createdAt, it.verdict) !in existingAttempts
            }.map {
                AttemptLogEntity(
                    slug = it.slug,
                    mode = it.mode,
                    verdict = it.verdict,
                    passed = it.passed,
                    total = it.total,
                    runtimeMs = it.runtimeMs,
                    epochDay = it.epochDay,
                    createdAt = it.createdAt
                )
            }

            val existingMocks = userDataDao.getAllMockSessions()
                .map { it.title to it.startedAt }
                .toSet()
            val newMocks = bundle.mockSessions.filter {
                it.title.isNotBlank() && (it.title to it.startedAt) !in existingMocks
            }.map {
                MockSessionEntity(
                    title = it.title,
                    problemSlugsJson = json.encodeToString(it.problemSlugs),
                    durationMinutes = it.durationMinutes,
                    startedAt = it.startedAt,
                    completedAt = it.completedAt,
                    solvedCount = it.solvedCount
                )
            }

            userDataDao.importBackupMerge(
                progress = mergedProgress,
                drafts = mergedDrafts,
                attempts = newAttempts,
                mocks = newMocks
            )
            Result.success(mergedProgress.size + mergedDrafts.size + newAttempts.size + newMocks.size)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    private fun defaultProgressEntity(slug: String, now: Long, apiId: Int? = null) = UserProgressEntity(
        slug = slug,
        status = ProblemStatus.UNSEEN.storageValue,
        isBookmarked = false,
        notesMd = "",
        fsrsStability = 0.0,
        fsrsDifficulty = 0.0,
        fsrsReps = 0,
        fsrsLapses = 0,
        lastReviewedAt = null,
        nextReviewAt = null,
        lastSolvedAt = null,
        updatedAt = now,
        apiId = apiId
    )

    private fun UserProgressEntity.toDomain() = UserProgress(
        slug = slug,
        apiId = apiId,
        status = ProblemStatus.fromStorage(status),
        isBookmarked = isBookmarked,
        notesMd = notesMd,
        fsrsStability = fsrsStability,
        fsrsDifficulty = fsrsDifficulty,
        fsrsReps = fsrsReps,
        fsrsLapses = fsrsLapses,
        lastReviewedAt = lastReviewedAt,
        nextReviewAt = nextReviewAt,
        lastSolvedAt = lastSolvedAt,
        updatedAt = updatedAt
    )
}
