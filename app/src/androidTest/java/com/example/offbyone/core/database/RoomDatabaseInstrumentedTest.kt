package com.example.offbyone.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.offbyone.data.repository.CatalogRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomDatabaseInstrumentedTest {

    private lateinit var db: AppDatabase
    private lateinit var catalogDao: CatalogDao
    private lateinit var userDataDao: UserDataDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .build()
        catalogDao = db.catalogDao()
        userDataDao = db.userDataDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun ftsSearchAndAtomicCatalogReplacementPreservesUserData() = runBlocking {
        // Save user progress before catalog sync
        userDataDao.upsertProgress(
            UserProgressEntity(
                slug = "array-contains-duplicate",
                status = "solved",
                isBookmarked = true,
                notesMd = "Use a hash set",
                fsrsStability = 3.0,
                fsrsDifficulty = 4.0,
                fsrsReps = 1,
                fsrsLapses = 0,
                lastReviewedAt = 1000L,
                nextReviewAt = 2000L,
                lastSolvedAt = 1000L,
                updatedAt = 1000L
            )
        )

        val summaries = listOf(
            ProblemSummaryEntity(
                slug = "array-contains-duplicate",
                id = 1,
                title = "Array Contains Duplicate",
                difficulty = "Easy",
                pattern = "arrays-hashing",
                topicsJson = """["Array","Hash Table"]""",
                topicsSearchable = "Array Hash Table",
                acceptanceRate = 63.1,
                hasPythonJudge = true,
                detailPath = "/data/problems/array-contains-duplicate.json"
            ),
            ProblemSummaryEntity(
                slug = "valid-parentheses",
                id = 2,
                title = "Valid Parentheses",
                difficulty = "Easy",
                pattern = "stack",
                topicsJson = """["String","Stack"]""",
                topicsSearchable = "String Stack",
                acceptanceRate = 40.5,
                hasPythonJudge = true,
                detailPath = "/data/problems/valid-parentheses.json"
            )
        )

        catalogDao.replaceCatalogAtomically(
            manifest = ManifestMetadataEntity(
                version = 1,
                generatedAt = "2026-12-16T19:28:21.373Z",
                totalProblems = 2,
                totalVerifiedPythonJudges = 2,
                totalRoadmaps = 0,
                totalPatternDrills = 0,
                totalParsonsDrills = 0,
                syncedAt = 1000L
            ),
            summaries = summaries,
            roadmaps = emptyList(),
            modules = emptyList(),
            patternDrills = emptyList(),
            parsonsDrills = emptyList()
        )

        val ftsQuery = checkNotNull(CatalogRepository.buildFtsQuery("Duplicate"))
        val hits = catalogDao.searchFilteredProblems(
            ftsQuery = ftsQuery,
            judgeOnly = true,
            difficulty = null,
            pattern = null,
            bookmarkedOnly = false,
            statusFilter = null
        ).first()
        assertEquals(1, hits.size)
        assertEquals("array-contains-duplicate", hits.first().slug)

        // User progress must survive catalog replacement
        val savedProgress = userDataDao.getProgress("array-contains-duplicate")
        assertEquals("solved", savedProgress?.status)
        assertEquals(true, savedProgress?.isBookmarked)
    }
}
