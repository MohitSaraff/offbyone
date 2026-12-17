package com.example.offbyone.feature.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.offbyone.core.database.AttemptLogEntity
import com.example.offbyone.data.preferences.AppPreferences
import com.example.offbyone.data.repository.CatalogRepository
import com.example.offbyone.data.repository.UserDataRepository
import com.example.offbyone.domain.model.DailyChallenge
import com.example.offbyone.domain.model.ManifestInfo
import com.example.offbyone.domain.model.ProblemStatus
import com.example.offbyone.domain.model.ProblemSummary
import com.example.offbyone.domain.model.SyncState
import com.example.offbyone.domain.model.UserProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class DueReviewItem(
    val progress: UserProgress,
    val summary: ProblemSummary?
)

@Immutable
data class HomeUiState(
    val selectedAudience: String = "student",
    val dailyGoal: Int = 3,
    val todaySolvedCount: Int = 0,
    val solvedTotalCount: Int = 0,
    val streakDays: Int = 0,
    val dailyChallenge: DailyChallenge? = null,
    val continueProblem: ProblemSummary? = null,
    val continueProgress: UserProgress? = null,
    val dueReviews: List<DueReviewItem> = emptyList(),
    val judgedCandidateSlugs: List<String> = emptyList(),
    val manifest: ManifestInfo? = null,
    val syncState: SyncState = SyncState.Idle
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    userDataRepository: UserDataRepository,
    private val appPreferences: AppPreferences,
    private val clock: Clock
) : ViewModel() {

    private val continueProblemFlow = appPreferences.lastOpenedSlug.flatMapLatest { slug ->
        if (slug.isNullOrBlank()) {
            flowOf(null to null)
        } else {
            combine(
                catalogRepository.observeProblemSummary(slug),
                userDataRepository.observeProgress(slug)
            ) { summary, progress -> summary to progress }
        }
    }

    private val dueReviewItemsFlow = userDataRepository.observeDueReviews().map { dueList ->
        val summaries = catalogRepository.getProblemsBySlugs(dueList.map { it.slug })
            .associateBy { it.slug }
        dueList.map { progress ->
            DueReviewItem(
                progress = progress,
                summary = summaries[progress.slug]
            )
        }
    }

    private val prefsFlow = combine(
        appPreferences.selectedAudience,
        appPreferences.dailyGoal,
        continueProblemFlow
    ) { audience, goal, continuePair ->
        Triple(audience, goal, continuePair)
    }

    private val catalogFlow = combine(
        catalogRepository.observeManifest(),
        catalogRepository.observeDailyChallenge(),
        catalogRepository.syncState
    ) { manifest, daily, syncState ->
        Triple(manifest, daily, syncState)
    }

    private val judgedCandidatesFlow = combine(
        catalogRepository.observeProblems(
            query = "",
            judgeOnly = true,
            difficulty = null,
            pattern = null,
            bookmarkedOnly = false,
            statusFilter = null
        ),
        userDataRepository.observeAllProgress()
    ) { judgedProblems, progressMap ->
        val solvedTotal = progressMap.values.count { it.status == ProblemStatus.SOLVED }
        val unsolved = judgedProblems
            .filter { progressMap[it.slug]?.status != ProblemStatus.SOLVED }
            .map { it.slug }
        val candidates = if (unsolved.isNotEmpty()) unsolved else judgedProblems.map { it.slug }
        solvedTotal to candidates
    }

    val uiState: StateFlow<HomeUiState> = combine(
        prefsFlow,
        catalogFlow,
        dueReviewItemsFlow,
        userDataRepository.observeAllAttempts(),
        judgedCandidatesFlow
    ) { prefs, catalog, dueReviews, attempts, solvedAndCandidates ->
        val todayEpochDay = Instant.ofEpochMilli(clock.millis())
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .toEpochDay()
        val (streak, todaySolved) = computeStreakAndTodaySolved(attempts, todayEpochDay)

        HomeUiState(
            selectedAudience = prefs.first,
            dailyGoal = prefs.second,
            todaySolvedCount = todaySolved,
            solvedTotalCount = solvedAndCandidates.first,
            streakDays = streak,
            dailyChallenge = catalog.second,
            continueProblem = prefs.third.first,
            continueProgress = prefs.third.second,
            dueReviews = dueReviews,
            judgedCandidateSlugs = solvedAndCandidates.second,
            manifest = catalog.first,
            syncState = catalog.third
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState()
        )

    fun pickRandomJudgedSlug(): String? {
        val candidates = uiState.value.judgedCandidateSlugs
        if (candidates.isEmpty()) return null
        val currentSlug = uiState.value.continueProblem?.slug
        val filtered = candidates.filter { it != currentSlug }
        return (if (filtered.isNotEmpty()) filtered else candidates).random()
    }

    fun setAudience(audience: String) {
        viewModelScope.launch {
            appPreferences.setSelectedAudience(audience)
        }
    }

    fun refreshCatalog() {
        viewModelScope.launch {
            catalogRepository.syncIfNeeded(force = true)
        }
    }

    companion object {
        fun computeStreakAndTodaySolved(
            attempts: List<AttemptLogEntity>,
            todayEpochDay: Long
        ): Pair<Int, Int> {
            val solvedAttempts = attempts.filter { it.verdict == "AC" }
            val todaySolved = solvedAttempts
                .filter { it.epochDay == todayEpochDay }
                .map { it.slug }
                .distinct()
                .size

            val activeDays = attempts
                .filter { it.mode != "run" || it.verdict == "AC" }
                .map { it.epochDay }
                .toHashSet()

            var cursor = when {
                todayEpochDay in activeDays -> todayEpochDay
                (todayEpochDay - 1) in activeDays -> todayEpochDay - 1
                else -> return 0 to todaySolved
            }
            var streak = 0
            while (cursor in activeDays) {
                streak++
                cursor--
            }
            return streak to todaySolved
        }
    }
}
