package com.example.offbyone.data

import com.example.offbyone.core.network.DailyDto
import com.example.offbyone.core.network.HealthDto
import com.example.offbyone.core.network.IndexStreamParser
import com.example.offbyone.core.network.ManifestDto
import com.example.offbyone.core.network.NetworkModule
import com.example.offbyone.core.network.ParsonsDto
import com.example.offbyone.core.network.PatternSprintDto
import com.example.offbyone.core.network.ProblemDetailDto
import com.example.offbyone.core.network.RandomProblemsResponseDto
import com.example.offbyone.core.network.RoadmapDto
import com.example.offbyone.data.repository.filterVisibleTopics
import com.example.offbyone.data.repository.normalizeComplexity
import com.example.offbyone.data.repository.toEntity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FixtureParsingTest {

    private val json = NetworkModule.provideJson()
    private val indexParser = IndexStreamParser(json)

    private fun readFixture(path: String): String {
        val stream = checkNotNull(javaClass.classLoader?.getResourceAsStream("fixtures/$path")) {
            "Missing fixture: fixtures/$path"
        }
        return stream.bufferedReader().use { it.readText() }
    }

    @Test
    fun `parses manifest and health and daily fixtures`() {
        val health = json.decodeFromString<HealthDto>(readFixture("health.json"))
        assertEquals("ok", health.status)
        assertEquals(3907, health.totalProblems)

        val daily = json.decodeFromString<DailyDto>(readFixture("daily.json"))
        assertEquals("2026-12-16", daily.date)
        assertEquals("array-partition", daily.problemSlug)

        val manifest = json.decodeFromString<ManifestDto>(readFixture("manifest.json"))
        assertEquals(1, manifest.version)
        assertEquals(3907, manifest.totalProblems)
        assertEquals(27, manifest.totalVerifiedPythonJudges)
        assertEquals(2, manifest.totalRoadmaps)
        assertEquals(27, manifest.totalPatternDrills)
        assertEquals(1, manifest.totalParsonsDrills)
    }

    @Test
    fun `streams full index fixture matching manifest counts`() = runTest {
        val manifest = json.decodeFromString<ManifestDto>(readFixture("manifest.json"))
        val stream = checkNotNull(javaClass.classLoader?.getResourceAsStream("fixtures/index.json"))
        val parsed = mutableListOf<com.example.offbyone.core.network.ProblemSummaryDto>()
        val count = indexParser.parseIndexStream(stream, batchSize = 500) { batch ->
            parsed.addAll(batch)
        }
        assertEquals(manifest.totalProblems, count)
        assertEquals(manifest.totalProblems, parsed.size)
        assertEquals(manifest.totalVerifiedPythonJudges, parsed.count { it.hasPythonJudge })

        val unjudgedWithDataset = parsed.first { it.slug == "array-contains-element-recursive" }
        assertFalse(unjudgedWithDataset.hasPythonJudge)
        assertNull(unjudgedWithDataset.acceptanceRate)
        assertTrue("dataset" in unjudgedWithDataset.topics)
        assertFalse("dataset" in filterVisibleTopics(unjudgedWithDataset.topics))
    }

    @Test
    fun `parses roadmaps and drills fixtures`() {
        val roadmaps = json.decodeFromString<List<RoadmapDto>>(readFixture("roadmaps.json"))
        assertEquals(2, roadmaps.size)
        assertEquals(setOf("student", "professional"), roadmaps.map { it.audience }.toSet())

        // Both roadmaps share module IDs so key must be (roadmapId, moduleId)
        val firstIds = roadmaps[0].modules.map { it.id }.toSet()
        val secondIds = roadmaps[1].modules.map { it.id }.toSet()
        assertTrue((firstIds intersect secondIds).isNotEmpty())

        val patternDrills = json.decodeFromString<List<PatternSprintDto>>(readFixture("pattern-sprint.json"))
        assertEquals(27, patternDrills.size)

        val parsonsDrills = json.decodeFromString<List<ParsonsDto>>(readFixture("parsons.json"))
        assertEquals(1, parsonsDrills.size)
        assertEquals(listOf("b1", "b2", "b3", "b4"), parsonsDrills.first().correctOrder)
    }

    @Test
    fun `parses judged and unjudged problem detail fixtures`() {
        val judged = json.decodeFromString<ProblemDetailDto>(
            readFixture("problems/array-contains-duplicate.json")
        )
        assertTrue(judged.hasPythonJudge)
        assertNotNull(judged.starterCodes.python)
        assertTrue(judged.exampleTestCases.isNotEmpty())
        assertTrue(judged.hiddenTestCases.isNotEmpty())
        assertNull(normalizeComplexity(judged.optimalTimeComplexity))

        val entity = judged.toEntity(json, fetchedAt = 1000L)
        assertFalse(entity.isStale)

        val unjudged = json.decodeFromString<ProblemDetailDto>(
            readFixture("problems/array-contains-element-recursive.json")
        )
        assertFalse(unjudged.hasPythonJudge)
        assertFalse("dataset" in filterVisibleTopics(unjudged.topics))
    }

    @Test
    fun `parses random endpoint fixture`() {
        val random = json.decodeFromString<RandomProblemsResponseDto>(readFixture("random.json"))
        assertEquals(3031, random.totalAvailable)
        assertEquals(2, random.returned)
        assertEquals(2, random.problems.size)
        assertEquals("/data/problems/array-contains-duplicate.json", random.problems[0].detailPath)
        assertTrue(random.problems[0].hasPythonJudge)
        assertFalse(random.problems[1].hasPythonJudge)
    }
}
