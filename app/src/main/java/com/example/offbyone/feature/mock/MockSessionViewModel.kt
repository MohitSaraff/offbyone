package com.example.offbyone.feature.mock

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.offbyone.core.database.MockSessionEntity
import com.example.offbyone.data.repository.CatalogRepository
import com.example.offbyone.data.repository.UserDataRepository
import com.example.offbyone.domain.model.ProblemStatus
import com.example.offbyone.domain.model.ProblemSummary
import com.example.offbyone.domain.model.UserProgress
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

@Immutable
data class MockProblemItem(
    val slug: String,
    val summary: ProblemSummary?,
    val progress: UserProgress?
)

@Immutable
data class MockShortfallOffer(
    val title: String,
    val durationMinutes: Int,
    val explanation: String,
    val candidateProblems: List<ProblemSummary>
)

@Immutable
data class MockSessionUiState(
    val isLoading: Boolean = true,
    val mode: String = "STANDARD_2M",
    val session: MockSessionEntity? = null,
    val problems: List<MockProblemItem> = emptyList(),
    val remainingSeconds: Long = 0L,
    val elapsedMinutes: Long = 0L,
    val shortfallOffer: MockShortfallOffer? = null,
    val emptyError: String? = null
)

@HiltViewModel(assistedFactory = MockSessionViewModel.Factory::class)
class MockSessionViewModel @AssistedInject constructor(
    @Assisted private val initialSessionId: Long?,
    @Assisted private val mode: String,
    private val catalogRepository: CatalogRepository,
    private val userDataRepository: UserDataRepository,
    private val json: Json
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(sessionId: Long?, mode: String): MockSessionViewModel
    }

    private val _uiState = MutableStateFlow(MockSessionUiState(mode = mode))
    val uiState: StateFlow<MockSessionUiState> = _uiState.asStateFlow()

    private val activeSessionId = MutableStateFlow(initialSessionId)
    private var timerJob: Job? = null
    private var sessionObserverJob: Job? = null

    init {
        if (initialSessionId != null) {
            attachToSession(initialSessionId)
        } else {
            prepareNewMock(mode)
        }
    }

    private fun prepareNewMock(mode: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, emptyError = null, shortfallOffer = null) }
            val judged = catalogRepository.observeProblems(
                query = "",
                judgeOnly = true,
                difficulty = null,
                pattern = null,
                bookmarkedOnly = false,
                statusFilter = null
            ).first()

            if (judged.isEmpty()) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        emptyError = "No verified Python judge problems synced yet. Sync the catalog first."
                    )
                }
                return@launch
            }

            val allProgress = userDataRepository.observeAllProgress().first()
            val (title, durationMin, requestedCounts) = when (mode) {
                "MIXED_MH" -> Triple("1 Medium + 1 Hard · 60 min", 60, listOf("Medium" to 1, "Hard" to 1))
                else -> Triple("2 Medium · 45 min", 45, listOf("Medium" to 2))
            }

            val selected = mutableListOf<ProblemSummary>()
            val usedSlugs = mutableSetOf<String>()
            val shortfallNotes = mutableListOf<String>()

            for ((diff, countNeeded) in requestedCounts) {
                val pool = judged.filter { it.difficulty.equals(diff, ignoreCase = true) && it.slug !in usedSlugs }
                val unseenPool = pool.filter { (allProgress[it.slug]?.status ?: ProblemStatus.UNSEEN) == ProblemStatus.UNSEEN }
                val seenPool = pool.filter { (allProgress[it.slug]?.status ?: ProblemStatus.UNSEEN) != ProblemStatus.UNSEEN }
                val ordered = unseenPool.shuffled() + seenPool.shuffled()
                val taken = ordered.take(countNeeded)
                selected.addAll(taken)
                usedSlugs.addAll(taken.map { it.slug })
                if (taken.size < countNeeded) {
                    shortfallNotes.add("requested $countNeeded $diff, found ${taken.size} judged")
                }
            }

            if (shortfallNotes.isNotEmpty()) {
                val explanation = buildString {
                    append("Not enough judged problems to build the full \"$title\" set (")
                    append(shortfallNotes.joinToString("; "))
                    append("). ")
                    if (selected.isEmpty()) {
                        val fallback = judged.shuffled().take(2)
                        selected.addAll(fallback)
                        append("Offering ${fallback.size} available judged problem(s) instead.")
                    } else {
                        append("You can start a shorter ${selected.size}-problem mock set below.")
                    }
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        shortfallOffer = MockShortfallOffer(
                            title = "$title (Short Set)",
                            durationMinutes = durationMin,
                            explanation = explanation,
                            candidateProblems = selected
                        )
                    )
                }
            } else {
                val newId = userDataRepository.createMockSession(
                    title = title,
                    problemSlugs = selected.map { it.slug },
                    durationMinutes = durationMin
                )
                activeSessionId.value = newId
                attachToSession(newId)
            }
        }
    }

    fun startOfferedShortSet() {
        val offer = _uiState.value.shortfallOffer ?: return
        if (offer.candidateProblems.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, shortfallOffer = null) }
            val newId = userDataRepository.createMockSession(
                title = offer.title,
                problemSlugs = offer.candidateProblems.map { it.slug },
                durationMinutes = offer.durationMinutes
            )
            activeSessionId.value = newId
            attachToSession(newId)
        }
    }

    fun finishMockNow() {
        val state = _uiState.value
        val session = state.session ?: return
        if (session.completedAt != null) return
        val solved = state.problems.count { it.progress?.status == ProblemStatus.SOLVED }
        viewModelScope.launch {
            userDataRepository.completeMockSession(session.id, solved)
        }
    }

    private fun attachToSession(sessionId: Long) {
        sessionObserverJob?.cancel()
        sessionObserverJob = viewModelScope.launch {
            combine(
                userDataRepository.observeMockSession(sessionId),
                userDataRepository.observeAllProgress()
            ) { session, allProgress ->
                session to allProgress
            }.collectLatest { (session, allProgress) ->
                if (session == null) {
                    _uiState.update {
                        it.copy(isLoading = false, emptyError = "Mock session not found.")
                    }
                    return@collectLatest
                }

                val slugs = runCatching {
                    json.decodeFromString<List<String>>(session.problemSlugsJson)
                }.getOrDefault(emptyList())

                val summaries = catalogRepository.getProblemsBySlugs(slugs).associateBy { it.slug }
                val items = slugs.map { slug ->
                    MockProblemItem(
                        slug = slug,
                        summary = summaries[slug],
                        progress = allProgress[slug]
                    )
                }

                val endAt = session.startedAt + session.durationMinutes * 60_000L
                val completedAt = session.completedAt
                val remSec = if (completedAt != null) {
                    0L
                } else {
                    ((endAt - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
                }
                val elapsedMin = if (completedAt != null) {
                    ((completedAt - session.startedAt) / 60_000L).coerceAtLeast(0L)
                } else {
                    ((System.currentTimeMillis() - session.startedAt) / 60_000L).coerceAtLeast(0L)
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        session = session,
                        problems = items,
                        remainingSeconds = remSec,
                        elapsedMinutes = elapsedMin,
                        shortfallOffer = null,
                        emptyError = null
                    )
                }

                if (completedAt == null) {
                    startCountdown(session, items)
                } else {
                    timerJob?.cancel()
                }
            }
        }
    }

    private fun startCountdown(session: MockSessionEntity, items: List<MockProblemItem>) {
        timerJob?.cancel()
        val endAt = session.startedAt + session.durationMinutes * 60_000L
        timerJob = viewModelScope.launch {
            while (true) {
                val remSec = ((endAt - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
                val elapsedMin = ((System.currentTimeMillis() - session.startedAt) / 60_000L).coerceAtLeast(0L)
                _uiState.update {
                    it.copy(remainingSeconds = remSec, elapsedMinutes = elapsedMin)
                }
                if (remSec <= 0L) {
                    val solved = items.count { it.progress?.status == ProblemStatus.SOLVED }
                    userDataRepository.completeMockSession(session.id, solved)
                    break
                }
                delay(1_000L)
            }
        }
    }
}
