package com.example.offbyone.fsrs

import com.example.offbyone.core.fsrs.FsrsCardState
import com.example.offbyone.core.fsrs.FsrsRating
import com.example.offbyone.core.fsrs.FsrsScheduler
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FsrsSchedulerTest {

    private val baseTime = Instant.parse("2026-12-17T00:00:00Z")
    private val fixedClock = Clock.fixed(baseTime, ZoneOffset.UTC)
    private val scheduler = FsrsScheduler(fixedClock)

    @Test
    fun `initial ratings match FSRS-5 default weights`() {
        val empty = FsrsCardState()

        val again = scheduler.schedule(empty, FsrsRating.AGAIN)
        assertEquals(0.40255, again.stability, 1e-5)
        assertEquals(7.1949, again.difficulty, 1e-4)
        assertEquals(1, again.intervalDays)
        assertEquals(1, again.reps)

        val good = scheduler.schedule(empty, FsrsRating.GOOD)
        assertEquals(3.173, good.stability, 1e-5)
        // D0(3) = 7.1949 - exp(0.5345 * 2) + 1 = 5.28243
        assertEquals(5.28243, good.difficulty, 1e-4)
        assertEquals(3, good.intervalDays)

        val easy = scheduler.schedule(empty, FsrsRating.EASY)
        assertEquals(15.69105, easy.stability, 1e-5)
        assertEquals(16, easy.intervalDays)
    }

    @Test
    fun `multi-step FSRS-5 review sequence increases stability on recall and resets on lapse`() {
        // Step 1: First review Good at t=0
        val r1 = scheduler.schedule(FsrsCardState(), FsrsRating.GOOD, nowMillis = 0L)
        assertEquals(3, r1.intervalDays)

        // Step 2: Review Good after 3 days
        val t2 = TimeUnit.DAYS.toMillis(3)
        val state1 = FsrsCardState(
            stability = r1.stability,
            difficulty = r1.difficulty,
            reps = r1.reps,
            lapses = r1.lapses,
            lastReviewedAtMillis = r1.reviewedAtMillis
        )
        val r2 = scheduler.schedule(state1, FsrsRating.GOOD, nowMillis = t2)
        assertTrue("Stability should grow on recall", r2.stability > r1.stability)
        assertTrue("Interval should grow on recall", r2.intervalDays > r1.intervalDays)
        assertEquals(2, r2.reps)
        assertEquals(0, r2.lapses)

        // Step 3: Lapse (Again) after r2.intervalDays
        val t3 = t2 + TimeUnit.DAYS.toMillis(r2.intervalDays.toLong())
        val state2 = FsrsCardState(
            stability = r2.stability,
            difficulty = r2.difficulty,
            reps = r2.reps,
            lapses = r2.lapses,
            lastReviewedAtMillis = r2.reviewedAtMillis
        )
        val r3 = scheduler.schedule(state2, FsrsRating.AGAIN, nowMillis = t3)
        assertTrue("Stability should drop on lapse", r3.stability < r2.stability)
        assertTrue("Difficulty should increase on lapse", r3.difficulty > r2.difficulty)
        assertEquals(1, r3.lapses)
    }

    @Test
    fun `forgetting curve evaluates to 0_9 at elapsed equals stability`() {
        val r = scheduler.forgettingCurve(elapsedDays = 10.0, stability = 10.0)
        assertEquals(0.9, r, 1e-6)
    }

    @Test
    fun `same-day review applies short-term FSRS-5 update`() {
        val initial = scheduler.schedule(FsrsCardState(), FsrsRating.GOOD, nowMillis = 0L)
        val state = FsrsCardState(
            stability = initial.stability,
            difficulty = initial.difficulty,
            reps = initial.reps,
            lapses = initial.lapses,
            lastReviewedAtMillis = 0L
        )
        val twoHoursLater = TimeUnit.HOURS.toMillis(2)
        val sameDayEasy = scheduler.schedule(state, FsrsRating.EASY, nowMillis = twoHoursLater)
        assertTrue(sameDayEasy.stability > initial.stability)
    }
}
