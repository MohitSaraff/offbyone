package com.example.offbyone.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDataDao {

    @Query("SELECT * FROM user_progress")
    fun observeAllProgress(): Flow<List<UserProgressEntity>>

    @Query("SELECT * FROM user_progress")
    suspend fun getAllProgress(): List<UserProgressEntity>

    @Query("SELECT * FROM user_progress WHERE slug = :slug LIMIT 1")
    fun observeProgress(slug: String): Flow<UserProgressEntity?>

    @Query("SELECT * FROM user_progress WHERE slug = :slug LIMIT 1")
    suspend fun getProgress(slug: String): UserProgressEntity?

    @Query("SELECT * FROM user_progress WHERE isBookmarked = 1 ORDER BY updatedAt DESC")
    fun observeBookmarkedProgress(): Flow<List<UserProgressEntity>>

    @Query("SELECT * FROM user_progress WHERE notesMd != '' ORDER BY updatedAt DESC")
    fun observeNotedProgress(): Flow<List<UserProgressEntity>>

    @Query("SELECT * FROM user_progress WHERE nextReviewAt IS NOT NULL AND nextReviewAt <= :nowMillis ORDER BY nextReviewAt ASC")
    fun observeDueReviews(nowMillis: Long): Flow<List<UserProgressEntity>>

    @Query("SELECT DISTINCT apiId FROM user_progress WHERE status = 'solved' AND apiId IS NOT NULL")
    fun observeSolvedApiIdsDirect(): Flow<List<Int>>

    @Query("SELECT COUNT(*) FROM user_progress WHERE status = 'solved'")
    fun observeSolvedCount(): Flow<Int>

    @Query("SELECT DISTINCT apiId FROM user_progress WHERE status = 'solved' AND apiId IS NOT NULL")
    suspend fun getSolvedApiIdsDirect(): List<Int>

    @Query("UPDATE user_progress SET apiId = :apiId WHERE slug = :slug AND apiId IS NULL")
    suspend fun updateProgressApiId(slug: String, apiId: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: UserProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgressList(items: List<UserProgressEntity>)

    // Code Drafts
    @Query("SELECT * FROM code_drafts WHERE slug = :slug AND language = :language LIMIT 1")
    suspend fun getDraft(slug: String, language: String): CodeDraftEntity?

    @Query("SELECT * FROM code_drafts WHERE slug = :slug AND language = :language LIMIT 1")
    fun observeDraft(slug: String, language: String): Flow<CodeDraftEntity?>

    @Query("SELECT * FROM code_drafts")
    suspend fun getAllDrafts(): List<CodeDraftEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraft(draft: CodeDraftEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDrafts(items: List<CodeDraftEntity>)

    @Query("DELETE FROM code_drafts WHERE slug = :slug AND language = :language")
    suspend fun deleteDraft(slug: String, language: String)

    // Attempt Logs
    @Query("SELECT * FROM attempt_logs ORDER BY createdAt DESC")
    fun observeAllAttempts(): Flow<List<AttemptLogEntity>>

    @Query("SELECT * FROM attempt_logs")
    suspend fun getAllAttempts(): List<AttemptLogEntity>

    @Query("SELECT * FROM attempt_logs WHERE slug = :slug ORDER BY createdAt DESC LIMIT 20")
    fun observeAttemptsForSlug(slug: String): Flow<List<AttemptLogEntity>>

    @Query("SELECT * FROM attempt_logs WHERE epochDay = :epochDay ORDER BY createdAt DESC")
    fun observeAttemptsForDay(epochDay: Long): Flow<List<AttemptLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: AttemptLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempts(items: List<AttemptLogEntity>)

    // Mock Sessions
    @Query("SELECT * FROM mock_sessions ORDER BY startedAt DESC")
    fun observeMockSessions(): Flow<List<MockSessionEntity>>

    @Query("SELECT * FROM mock_sessions")
    suspend fun getAllMockSessions(): List<MockSessionEntity>

    @Query("SELECT * FROM mock_sessions WHERE id = :id LIMIT 1")
    fun observeMockSession(id: Long): Flow<MockSessionEntity?>

    @Query("SELECT * FROM mock_sessions WHERE id = :id LIMIT 1")
    suspend fun getMockSession(id: Long): MockSessionEntity?

    @Query("SELECT * FROM mock_sessions WHERE completedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    fun observeActiveMockSession(): Flow<MockSessionEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMockSession(session: MockSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMockSessions(items: List<MockSessionEntity>)

    @Transaction
    suspend fun importBackupMerge(
        progress: List<UserProgressEntity>,
        drafts: List<CodeDraftEntity>,
        attempts: List<AttemptLogEntity>,
        mocks: List<MockSessionEntity>
    ) {
        if (progress.isNotEmpty()) upsertProgressList(progress)
        if (drafts.isNotEmpty()) upsertDrafts(drafts)
        if (attempts.isNotEmpty()) insertAttempts(attempts)
        if (mocks.isNotEmpty()) insertMockSessions(mocks)
    }
}
