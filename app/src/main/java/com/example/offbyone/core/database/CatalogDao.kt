package com.example.offbyone.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogDao {

    data class DifficultyJudgeCountTuple(
        val difficulty: String,
        val total: Int
    )

    data class SlugMetaTuple(
        val slug: String,
        val difficulty: String,
        val pattern: String
    )

    @Query("SELECT * FROM manifest_metadata WHERE id = 1")
    fun observeManifest(): Flow<ManifestMetadataEntity?>

    @Query("SELECT * FROM manifest_metadata WHERE id = 1")
    suspend fun getManifest(): ManifestMetadataEntity?

    @Query("SELECT COUNT(*) FROM problem_summaries")
    suspend fun getProblemCount(): Int

    @Query("SELECT COUNT(*) FROM problem_summaries WHERE hasPythonJudge = 1")
    suspend fun getJudgedProblemCount(): Int

    @Query("SELECT COUNT(*) FROM problem_summaries WHERE hasPythonJudge = 1")
    fun observeJudgedProblemCount(): Flow<Int>

    @Query(
        """
        SELECT difficulty, COUNT(*) AS total
        FROM problem_summaries
        WHERE hasPythonJudge = 1
        GROUP BY difficulty
        """
    )
    fun observeJudgedDifficultyCounts(): Flow<List<DifficultyJudgeCountTuple>>

    @Query("SELECT slug, difficulty, pattern FROM problem_summaries WHERE slug IN (:slugs)")
    suspend fun getProblemMetaBySlugs(slugs: List<String>): List<SlugMetaTuple>

    @Query(
        """
        SELECT ps.slug FROM problem_summaries ps
        LEFT JOIN user_progress up ON ps.slug = up.slug
        WHERE ps.hasPythonJudge = 1
          AND COALESCE(up.status, 'unseen') != 'solved'
          AND (:excludedSlug IS NULL OR ps.slug != :excludedSlug)
        ORDER BY RANDOM()
        LIMIT 1
        """
    )
    suspend fun getRandomUnsolvedJudgedSlug(excludedSlug: String?): String?

    @Query(
        """
        SELECT slug FROM problem_summaries
        WHERE hasPythonJudge = 1
          AND (:excludedSlug IS NULL OR slug != :excludedSlug)
        ORDER BY RANDOM()
        LIMIT 1
        """
    )
    suspend fun getRandomJudgedSlug(excludedSlug: String?): String?

    @Query("SELECT * FROM problem_summaries WHERE slug IN (:slugs)")
    suspend fun getProblemsBySlugs(slugs: List<String>): List<ProblemSummaryEntity>

    @Query("SELECT * FROM problem_summaries WHERE apiId = :apiId LIMIT 1")
    suspend fun getProblemByApiId(apiId: Int): ProblemSummaryEntity?

    @Query("SELECT * FROM problem_summaries WHERE apiId IN (:apiIds)")
    suspend fun getProblemsByApiIds(apiIds: List<Int>): List<ProblemSummaryEntity>

    @Query("SELECT * FROM problem_summaries WHERE slug = :slug LIMIT 1")
    suspend fun getProblemSummary(slug: String): ProblemSummaryEntity?

    @Query("SELECT * FROM problem_summaries WHERE slug = :slug LIMIT 1")
    fun observeProblemSummary(slug: String): Flow<ProblemSummaryEntity?>

    @Query(
        """
        SELECT DISTINCT COALESCE(up.apiId, ps.apiId) FROM user_progress up
        LEFT JOIN problem_summaries ps ON up.slug = ps.slug
        WHERE up.status = 'solved' AND COALESCE(up.apiId, ps.apiId) IS NOT NULL
        """
    )
    fun observeSolvedApiIds(): Flow<List<Int>>

    @Query("SELECT slug FROM problem_summaries WHERE slug IN (:slugs)")
    suspend fun filterExistingSlugs(slugs: List<String>): List<String>

    @Query("SELECT DISTINCT pattern FROM problem_summaries WHERE pattern != '' ORDER BY pattern ASC")
    fun observeAllPatterns(): Flow<List<String>>

    @Query("SELECT * FROM problem_summaries WHERE hasPythonJudge = 1 ORDER BY id ASC")
    suspend fun getJudgedProblems(): List<ProblemSummaryEntity>

    @Query("SELECT * FROM problem_summaries ORDER BY id ASC")
    fun observeAllProblems(): Flow<List<ProblemSummaryEntity>>

    @Query(
        """
        SELECT ps.* FROM problem_summaries ps
        LEFT JOIN user_progress up ON ps.slug = up.slug
        WHERE (:judgeOnly = 0 OR ps.hasPythonJudge = 1)
          AND (:difficulty IS NULL OR ps.difficulty = :difficulty)
          AND (:pattern IS NULL OR ps.pattern = :pattern)
          AND (:bookmarkedOnly = 0 OR COALESCE(up.isBookmarked, 0) = 1)
          AND (:statusFilter IS NULL OR COALESCE(up.status, 'unseen') = :statusFilter)
        ORDER BY ps.id ASC
        """
    )
    fun observeFilteredProblems(
        judgeOnly: Boolean,
        difficulty: String?,
        pattern: String?,
        bookmarkedOnly: Boolean,
        statusFilter: String?
    ): Flow<List<ProblemSummaryEntity>>

    @Query(
        """
        SELECT ps.* FROM problem_summaries ps
        JOIN problem_summaries_fts fts ON ps.rowid = fts.rowid
        LEFT JOIN user_progress up ON ps.slug = up.slug
        WHERE problem_summaries_fts MATCH :ftsQuery
          AND (:judgeOnly = 0 OR ps.hasPythonJudge = 1)
          AND (:difficulty IS NULL OR ps.difficulty = :difficulty)
          AND (:pattern IS NULL OR ps.pattern = :pattern)
          AND (:bookmarkedOnly = 0 OR COALESCE(up.isBookmarked, 0) = 1)
          AND (:statusFilter IS NULL OR COALESCE(up.status, 'unseen') = :statusFilter)
        ORDER BY ps.id ASC
        """
    )
    fun searchFilteredProblems(
        ftsQuery: String,
        judgeOnly: Boolean,
        difficulty: String?,
        pattern: String?,
        bookmarkedOnly: Boolean,
        statusFilter: String?
    ): Flow<List<ProblemSummaryEntity>>

    @Query("SELECT * FROM problem_details WHERE slug = :slug LIMIT 1")
    fun observeProblemDetail(slug: String): Flow<ProblemDetailEntity?>

    @Query("SELECT * FROM problem_details WHERE slug = :slug LIMIT 1")
    suspend fun getProblemDetail(slug: String): ProblemDetailEntity?

    @Query("SELECT * FROM problem_details WHERE apiId = :apiId LIMIT 1")
    suspend fun getProblemDetailByApiId(apiId: Int): ProblemDetailEntity?

    @Query("SELECT slug FROM problem_details WHERE isStale = 0")
    fun observeCachedProblemSlugs(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProblemDetail(detail: ProblemDetailEntity)

    @Query("SELECT * FROM roadmaps ORDER BY id ASC")
    fun observeRoadmaps(): Flow<List<RoadmapEntity>>

    @Query("SELECT * FROM roadmaps WHERE id = :roadmapId LIMIT 1")
    suspend fun getRoadmap(roadmapId: String): RoadmapEntity?

    @Query("SELECT * FROM roadmap_modules WHERE roadmapId = :roadmapId ORDER BY orderIndex ASC")
    fun observeModulesForRoadmap(roadmapId: String): Flow<List<RoadmapModuleEntity>>

    @Query("SELECT * FROM roadmap_modules WHERE roadmapId = :roadmapId AND moduleId = :moduleId LIMIT 1")
    suspend fun getRoadmapModule(roadmapId: String, moduleId: String): RoadmapModuleEntity?

    @Query("SELECT * FROM roadmap_topic_sessions")
    fun observeRoadmapTopicSessions(): Flow<List<RoadmapTopicSessionEntity>>

    @Query("SELECT * FROM roadmap_topic_sessions WHERE roadmapId = :roadmapId AND moduleId = :moduleId LIMIT 1")
    suspend fun getRoadmapTopicSession(roadmapId: String, moduleId: String): RoadmapTopicSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoadmapTopicSession(session: RoadmapTopicSessionEntity)

    @Query("DELETE FROM roadmap_topic_sessions WHERE roadmapId = :roadmapId AND moduleId = :moduleId")
    suspend fun deleteRoadmapTopicSession(roadmapId: String, moduleId: String)

    @Query("SELECT * FROM pattern_drills ORDER BY id ASC")
    fun observePatternDrills(): Flow<List<PatternSprintEntity>>

    @Query("SELECT * FROM pattern_drills WHERE id = :id LIMIT 1")
    suspend fun getPatternDrill(id: String): PatternSprintEntity?

    @Query("SELECT * FROM parsons_drills ORDER BY id ASC")
    fun observeParsonsDrills(): Flow<List<ParsonsEntity>>

    @Query("SELECT * FROM parsons_drills WHERE id = :id LIMIT 1")
    suspend fun getParsonsDrill(id: String): ParsonsEntity?

    @Query("SELECT * FROM daily_challenges WHERE date = :date LIMIT 1")
    fun observeDailyForDate(date: String): Flow<DailyChallengeEntity?>

    @Query("SELECT * FROM daily_challenges ORDER BY date DESC LIMIT 1")
    fun observeLatestDaily(): Flow<DailyChallengeEntity?>

    @Query("SELECT * FROM daily_challenges WHERE date = :date LIMIT 1")
    suspend fun getDailyForDate(date: String): DailyChallengeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDaily(daily: DailyChallengeEntity)

    @Query("DELETE FROM problem_summaries")
    suspend fun deleteAllSummaries()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSummaries(items: List<ProblemSummaryEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSummariesIgnore(items: List<ProblemSummaryEntity>)

    @Query(
        """
        SELECT * FROM problem_summaries
        WHERE (:judgeOnly = 0 OR hasPythonJudge = 1)
          AND (:pattern IS NULL OR pattern = :pattern)
          AND difficulty IN (:difficulties)
        ORDER BY RANDOM()
        LIMIT :limit
        """
    )
    suspend fun getRandomProblems(
        difficulties: List<String>,
        pattern: String?,
        judgeOnly: Boolean,
        limit: Int
    ): List<ProblemSummaryEntity>

    @Query("DELETE FROM roadmaps")
    suspend fun deleteAllRoadmaps()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoadmaps(items: List<RoadmapEntity>)

    @Query("DELETE FROM roadmap_modules")
    suspend fun deleteAllRoadmapModules()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoadmapModules(items: List<RoadmapModuleEntity>)

    @Query("DELETE FROM pattern_drills")
    suspend fun deleteAllPatternDrills()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPatternDrills(items: List<PatternSprintEntity>)

    @Query("DELETE FROM parsons_drills")
    suspend fun deleteAllParsonsDrills()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParsonsDrills(items: List<ParsonsEntity>)

    @Query("UPDATE problem_details SET isStale = 1")
    suspend fun markAllProblemDetailsStale()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertManifest(manifest: ManifestMetadataEntity)

    @Transaction
    suspend fun replaceCatalogAtomically(
        manifest: ManifestMetadataEntity,
        summaries: List<ProblemSummaryEntity>,
        roadmaps: List<RoadmapEntity>,
        modules: List<RoadmapModuleEntity>,
        patternDrills: List<PatternSprintEntity>,
        parsonsDrills: List<ParsonsEntity>
    ) {
        deleteAllSummaries()
        summaries.chunked(500).forEach { chunk ->
            insertSummaries(chunk)
        }
        deleteAllRoadmaps()
        insertRoadmaps(roadmaps)
        deleteAllRoadmapModules()
        insertRoadmapModules(modules)
        deleteAllPatternDrills()
        insertPatternDrills(patternDrills)
        deleteAllParsonsDrills()
        insertParsonsDrills(parsonsDrills)
        markAllProblemDetailsStale()
        upsertManifest(manifest)
    }
}
