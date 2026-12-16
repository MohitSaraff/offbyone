package com.example.offbyone.core.judge

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.offbyone.core.network.NetworkModule
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PythonJudgeInstrumentedTest {

    private lateinit var context: Context
    private lateinit var judgeClient: PythonJudgeClient

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        judgeClient = PythonJudgeClient(context, NetworkModule.provideJson())
    }

    @Test
    fun judgeReturnsAcForValidSolutionAndHandlesTypes() = runBlocking {
        assertTrue(judgeClient.warmup())

        val code = """
            class Solution:
                def solve(self, nums: List[int]) -> int:
                    print("debug:", len(nums))
                    return 1 if len(nums) != len(set(nums)) else 0
        """.trimIndent()

        val result = judgeClient.execute(
            code = code,
            cases = listOf(
                JudgeCaseInput(stdin = """{"nums":[1,2,3,1]}""", expectedStdout = "1"),
                JudgeCaseInput(stdin = """{"nums":[1,2,3,4]}""", expectedStdout = "0")
            )
        )
        assertEquals("AC", result.verdict)
        assertEquals(2, result.passed)
        assertEquals(2, result.total)
        assertTrue(result.results.first().stdout.contains("debug: 4"))
    }

    @Test
    fun judgeReturnsWaForWrongAnswer() = runBlocking {
        val code = """
            class Solution:
                def solve(self, nums: list) -> int:
                    return 0
        """.trimIndent()

        val result = judgeClient.execute(
            code = code,
            cases = listOf(
                JudgeCaseInput(stdin = """{"nums":[1,2,3,1]}""", expectedStdout = "1")
            )
        )
        assertEquals("WA", result.verdict)
        assertEquals(0, result.passed)
        assertEquals(1, result.total)
    }

    @Test
    fun judgeReturnsCeForSyntaxError() = runBlocking {
        val code = """
            class Solution:
                def solve(self, nums):
                    return [
        """.trimIndent()

        val result = judgeClient.execute(
            code = code,
            cases = listOf(
                JudgeCaseInput(stdin = """{"nums":[1]}""", expectedStdout = "1")
            )
        )
        assertEquals("CE", result.verdict)
        assertTrue(result.error.isNotBlank())
    }

    @Test
    fun judgeReturnsReForRuntimeException() = runBlocking {
        val code = """
            class Solution:
                def solve(self, nums: list) -> int:
                    return 1 // 0
        """.trimIndent()

        val result = judgeClient.execute(
            code = code,
            cases = listOf(
                JudgeCaseInput(stdin = """{"nums":[1]}""", expectedStdout = "1")
            )
        )
        assertEquals("RE", result.verdict)
        assertTrue(result.results.first().error.contains("ZeroDivisionError"))
    }

    @Test
    fun infiniteLoopReturnsTleWithUiResponsiveAndNextRunWorks() = runBlocking {
        assertTrue(judgeClient.warmup())

        val infiniteCode = """
            class Solution:
                def solve(self, nums: list) -> int:
                    while True:
                        pass
        """.trimIndent()

        val tleResult = judgeClient.execute(
            code = infiniteCode,
            cases = listOf(
                JudgeCaseInput(stdin = """{"nums":[1]}""", expectedStdout = "1")
            ),
            perCaseTimeoutMs = 3_000L,
            totalTimeoutMs = 30_000L
        )
        assertEquals("TLE", tleResult.verdict)
        assertNotNull(tleResult.timedOutCaseIndex)
        assertEquals(0, tleResult.timedOutCaseIndex)

        // Verify main UI looper is completely responsive
        val mainLatch = CountDownLatch(1)
        Handler(Looper.getMainLooper()).post { mainLatch.countDown() }
        assertTrue("Main thread should stay responsive", mainLatch.await(1, TimeUnit.SECONDS))

        // Verify next run lazily rebinds and succeeds
        val goodCode = """
            class Solution:
                def solve(self, nums: list) -> int:
                    return sum(nums)
        """.trimIndent()
        val acResult = judgeClient.execute(
            code = goodCode,
            cases = listOf(
                JudgeCaseInput(stdin = """{"nums":[2,3,5]}""", expectedStdout = "10")
            )
        )
        assertEquals("Expected AC after TLE, got error=${acResult.error}", "AC", acResult.verdict)
        assertEquals(1, acResult.passed)
    }

    @Test
    fun crashedRunnerReportsReViaLinkToDeathAndRecovers() = runBlocking {
        assertTrue(judgeClient.warmup())

        val crashCode = """
            import os
            class Solution:
                def solve(self, nums: list) -> int:
                    os._exit(1)
        """.trimIndent()

        val crashResult = judgeClient.execute(
            code = crashCode,
            cases = listOf(
                JudgeCaseInput(stdin = """{"nums":[1]}""", expectedStdout = "1")
            )
        )
        assertEquals("RE", crashResult.verdict)

        val recoveryCode = """
            class Solution:
                def solve(self, nums: list) -> int:
                    return 42
        """.trimIndent()
        val nextResult = judgeClient.execute(
            code = recoveryCode,
            cases = listOf(
                JudgeCaseInput(stdin = """{"nums":[1]}""", expectedStdout = "42")
            )
        )
        assertEquals("AC", nextResult.verdict)
    }
}
