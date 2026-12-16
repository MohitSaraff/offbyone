package com.example.offbyone.core.fsrs

import java.time.Clock
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

enum class FsrsRating(val value: Int, val label: String) {
    AGAIN(1, "Again"),
    HARD(2, "Hard"),
    GOOD(3, "Good"),
    EASY(4, "Easy")
}

data class FsrsCardState(
    val stability: Double = 0.0,
    val difficulty: Double = 0.0,
    val reps: Int = 0,
    val lapses: Int = 0,
    val lastReviewedAtMillis: Long? = null
)

data class FsrsScheduleResult(
    val stability: Double,
    val difficulty: Double,
    val reps: Int,
    val lapses: Int,
    val intervalDays: Int,
    val reviewedAtMillis: Long,
    val nextReviewAtMillis: Long
)

/**
 * Pure Kotlin implementation of FSRS-5 using the published default weights
 * from open-spaced-repetition/fsrs4anki.
 */
@Singleton
class FsrsScheduler @Inject constructor(
    private val clock: Clock
) {
    private val w = DEFAULT_WEIGHTS
    private val desiredRetention = 0.9
    private val maximumIntervalDays = 36500

    fun schedule(
        current: FsrsCardState,
        rating: FsrsRating,
        nowMillis: Long = clock.millis()
    ): FsrsScheduleResult {
        val g = rating.value
        val lastMs = current.lastReviewedAtMillis
        val elapsedDays = if (lastMs == null || current.reps == 0) {
            0.0
        } else {
            max(0.0, (nowMillis - lastMs).toDouble() / DAY_MILLIS.toDouble())
        }

        val newStability: Double
        val newDifficulty: Double
        val newReps = current.reps + 1
        val newLapses = if (rating == FsrsRating.AGAIN && current.reps > 0) {
            current.lapses + 1
        } else {
            current.lapses
        }

        if (current.reps == 0 || current.stability <= 0.0) {
            newStability = initStability(g)
            newDifficulty = initDifficulty(g)
        } else if (elapsedDays < 1.0) {
            // FSRS-5 same-day short-term stability update
            newStability = shortTermStability(current.stability, g)
            newDifficulty = nextDifficulty(current.difficulty, g)
        } else {
            val retrievability = forgettingCurve(elapsedDays, current.stability)
            newDifficulty = nextDifficulty(current.difficulty, g)
            newStability = if (rating == FsrsRating.AGAIN) {
                nextForgetStability(current.difficulty, current.stability, retrievability)
            } else {
                nextRecallStability(current.difficulty, current.stability, retrievability, g)
            }
        }

        val intervalDays = nextInterval(newStability)
        val nextReviewAt = nowMillis + intervalDays.toLong() * DAY_MILLIS

        return FsrsScheduleResult(
            stability = newStability,
            difficulty = newDifficulty,
            reps = newReps,
            lapses = newLapses,
            intervalDays = intervalDays,
            reviewedAtMillis = nowMillis,
            nextReviewAtMillis = nextReviewAt
        )
    }

    fun previewIntervals(
        current: FsrsCardState,
        nowMillis: Long = clock.millis()
    ): Map<FsrsRating, Int> = FsrsRating.entries.associateWith { rating ->
        schedule(current, rating, nowMillis).intervalDays
    }

    fun forgettingCurve(elapsedDays: Double, stability: Double): Double {
        if (stability <= 0.0) return 0.0
        return (1.0 + FACTOR * elapsedDays / stability).pow(DECAY)
    }

    private fun initStability(rating: Int): Double = max(0.1, w[rating - 1])

    private fun initDifficulty(rating: Int): Double {
        val raw = w[4] - exp(w[5] * (rating - 1)) + 1.0
        return clampDifficulty(raw)
    }

    private fun nextDifficulty(d: Double, rating: Int): Double {
        val deltaD = -w[6] * (rating - 3)
        val damped = d + deltaD * (10.0 - d) / 9.0
        val initD4 = initDifficulty(4)
        val reverted = w[7] * initD4 + (1.0 - w[7]) * damped
        return clampDifficulty(reverted)
    }

    private fun shortTermStability(s: Double, rating: Int): Double {
        return max(0.1, s * exp(w[17] * (rating - 3 + w[18])))
    }

    private fun nextRecallStability(
        d: Double,
        s: Double,
        r: Double,
        rating: Int
    ): Double {
        val hardPenalty = if (rating == 2) w[15] else 1.0
        val easyBonus = if (rating == 4) w[16] else 1.0
        val growth = exp(w[8]) *
            (11.0 - d) *
            s.pow(-w[9]) *
            (exp(w[10] * (1.0 - r)) - 1.0) *
            hardPenalty *
            easyBonus + 1.0
        return max(0.1, s * growth)
    }

    private fun nextForgetStability(d: Double, s: Double, r: Double): Double {
        val sForget = w[11] *
            d.pow(-w[12]) *
            ((s + 1.0).pow(w[13]) - 1.0) *
            exp(w[14] * (1.0 - r))
        return max(0.1, min(sForget, s))
    }

    private fun nextInterval(stability: Double): Int {
        val raw = (stability / FACTOR) * (desiredRetention.pow(1.0 / DECAY) - 1.0)
        return raw.roundToInt().coerceIn(1, maximumIntervalDays)
    }

    private fun clampDifficulty(value: Double): Double = value.coerceIn(1.0, 10.0)

    companion object {
        private const val DECAY = -0.5
        private const val FACTOR = 19.0 / 81.0
        val DAY_MILLIS = TimeUnit.DAYS.toMillis(1)

        // Official FSRS-5 default 19 weights from open-spaced-repetition
        val DEFAULT_WEIGHTS = doubleArrayOf(
            0.40255, 1.18385, 3.173, 15.69105,
            7.1949, 0.5345, 1.4604, 0.0046,
            1.54575, 0.1192, 1.01925, 1.9395,
            0.11, 0.29605, 2.2698, 0.2315,
            2.9898, 0.51655, 0.6621
        )
    }
}
